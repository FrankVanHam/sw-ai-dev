package com.fvh.sw.mcp.engine;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;

/**
 * Exchanges authenticated tool requests and responses with a Magik listener
 * over an ephemeral IPv4 loopback socket.
 *
 * <p>Each call uses a separate connection and exchanges length-prefixed UTF-8
 * JSON frames, limited to 8 MiB each. A new capability token is generated on
 * each start; it must be kept private. The listener accepts requests and later
 * responds using their correlation IDs. Timeouts do not cancel Magik execution.
 */
public final class MagikBridge {
    private static final int PROTOCOL_VERSION = 1;
    private static final int MAX_FRAME_BYTES = 8 * 1024 * 1024;
    private static final int REQUEST_READ_TIMEOUT_MILLIS = 5000;
    private static final int MAX_RECORDED_TIMEOUTS = 1024;
    private static final JsonMapper JSON = JsonMapper.shared();

    private final Map<String, Socket> pendingResponses = new LinkedHashMap<>();
    private final LinkedHashMap<String, Long> timedOutRequests = new LinkedHashMap<>();
    private ServerSocket listener;
    private volatile boolean running;
    private String token;

    /**
     * Binds the listener to an ephemeral loopback port and creates a new token.
     *
     * @throws IllegalStateException if the bridge is already running
     * @throws IOException if the listener cannot be opened or bound
     */
    public synchronized void start() throws IOException {
        if (running) {
            throw new IllegalStateException("Magik bridge is already running");
        }

        ServerSocket newListener = new ServerSocket();
        try {
            newListener.setReuseAddress(false);
            newListener.bind(new InetSocketAddress(
                    InetAddress.getByAddress(new byte[] {127, 0, 0, 1}), 0));
        } catch (IOException | RuntimeException failure) {
            newListener.close();
            throw failure;
        }
        listener = newListener;
        token = newToken();
        running = true;
    }

    /**
     * Returns the listener port assigned when the bridge started.
     *
     * @return the loopback listener port
     * @throws IllegalStateException if the bridge is not running
     */
    public synchronized int port() {
        if (!running) {
            throw new IllegalStateException("Magik bridge is not running");
        }
        return listener.getLocalPort();
    }

    /**
     * Returns the capability token for the current bridge instance.
     *
     * @return the secret token generated at startup
     * @throws IllegalStateException if the bridge is not running
     */
    public synchronized String token() {
        if (!running) {
            throw new IllegalStateException("Magik bridge is not running");
        }
        return token;
    }

    /**
     * Reports whether the bridge is running.
     *
     * @return {@code true} while the listener is running
     */
    public boolean isRunning() {
        return running;
    }

    /**
     * Waits for a valid authenticated request, discarding malformed,
     * unauthorized, or duplicate-ID connections.
     *
     * @return the accepted JSON request, including its ID and token, or
     *     {@code null} if the bridge has stopped
     * @throws IOException if accepting a connection fails while the bridge is running
     */
    public String acceptRequest() throws IOException {
        while (true) {
            ServerSocket currentListener = listener;
            if (!running || currentListener == null) {
                return null;
            }

            Socket socket;
            try {
                socket = currentListener.accept();
            } catch (SocketException failure) {
                if (!running) {
                    return null;
                }
                throw failure;
            }

            try {
                socket.setSoTimeout(REQUEST_READ_TIMEOUT_MILLIS);
                String requestJson = readFrame(socket);
                Map<?, ?> request = parseObject(requestJson);
                String id = stringField(request, "id");
                String requestToken = stringField(request, "token");
                if (!validRequest(request, requestToken)) {
                    socket.close();
                    continue;
                }
                synchronized (this) {
                    if (!running || pendingResponses.containsKey(id)) {
                        socket.close();
                        continue;
                    }
                    pendingResponses.put(id, socket);
                }
                socket.setSoTimeout(0);
                return requestJson;
            } catch (IOException | IllegalArgumentException invalidRequest) {
                closeQuietly(socket);
            }
        }
    }

    /**
     * Writes a response to an accepted request and closes its connection.
     *
     * @param requestId correlation ID of the accepted request
     * @param responseJson JSON object with a matching {@code id}; callers of
     *     {@link #call} expect Boolean {@code success} and string {@code text} fields
     * @return {@code true} if the response was written; {@code false} if the ID
     *     is unknown, the request timed out, or the connection was closed
     * @throws NullPointerException if either argument is {@code null}
     * @throws IllegalArgumentException if the response ID does not match
     * @throws IOException if the JSON is invalid or writing the response fails
     */
    public boolean respond(String requestId, String responseJson) throws IOException {
        Objects.requireNonNull(requestId, "Request ID");
        Objects.requireNonNull(responseJson, "Response JSON");
        Map<?, ?> response = parseObject(responseJson);
        if (!requestId.equals(stringField(response, "id"))) {
            throw new IllegalArgumentException("Response correlation ID does not match request");
        }

        Socket socket;
        synchronized (this) {
            socket = pendingResponses.remove(requestId);
            if (timedOutRequests.containsKey(requestId)) {
                if (socket != null) {
                    closeQuietly(socket);
                }
                return false;
            }
        }
        if (socket == null) {
            return false;
        }

        try (socket) {
            try {
                writeFrame(socket, responseJson);
                return true;
            } catch (SocketException closedByCaller) {
                return false;
            }
        }
    }

    /**
     * Sends a tool request and waits for its correlated response.
     *
     * @param toolId non-blank ID of the tool to execute
     * @param arguments JSON-serializable object containing the tool arguments
     * @param timeoutSeconds connection and socket read timeout in seconds;
     *     zero means no timeout, and a timeout does not cancel execution on
     *     the listener
     * @return the response's success flag and text
     * @throws BridgeTimeoutException if connecting or reading the response times out
     * @throws IOException if the bridge is unavailable, the exchange fails, or
     *     the response has invalid or mismatched fields
     * @throws ArithmeticException if the timeout cannot be converted to milliseconds
     * @throws IllegalArgumentException if the socket timeout is negative
     */
    public Response call(String toolId, Map<String, Object> arguments, int timeoutSeconds) throws IOException {
        if (!running) {
            throw new IOException("Magik bridge is not running");
        }
        String requestId = UUID.randomUUID().toString();
        int timeoutMillis = Math.multiplyExact(timeoutSeconds, 1000);
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("protocol_version", PROTOCOL_VERSION);
        request.put("id", requestId);
        request.put("tool_id", toolId);
        request.put("arguments", arguments);
        request.put("token", token);
        String requestJson = JSON.writeValueAsString(request);

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port()), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            writeFrame(socket, requestJson);
            Map<?, ?> response = parseObject(readFrame(socket));
            if (!requestId.equals(stringField(response, "id"))) {
                throw new IOException("Magik bridge response correlation ID does not match request");
            }
            Object successValue = response.get("success");
            if (!(successValue instanceof Boolean success)) {
                throw new IOException("Magik bridge response has no Boolean success field");
            }
            return new Response(success, textField(response));
        } catch (SocketTimeoutException timeout) {
            recordTimeout(requestId);
            throw new BridgeTimeoutException(requestId, timeout);
        }
    }

    /**
     * Checks whether a request ID is among the bounded set of recorded timeouts.
     *
     * @param requestId correlation ID to look up
     * @return {@code true} if its timeout is still recorded
     */
    public synchronized boolean wasTimedOut(String requestId) {
        return timedOutRequests.containsKey(requestId);
    }

    /**
     * Stops the listener and closes pending accepted connections.
     * Calling this on a stopped bridge has no effect.
     *
     * @throws IOException if closing the listener fails
     */
    public void stop() throws IOException {
        ServerSocket currentListener;
        synchronized (this) {
            if (!running && listener == null) {
                return;
            }
            running = false;
            token = null;
            currentListener = listener;
            listener = null;
            for (Socket socket : pendingResponses.values()) {
                closeQuietly(socket);
            }
            pendingResponses.clear();
        }
        if (currentListener != null) {
            currentListener.close();
        }
    }

    /** Checks the protocol version, request fields, and capability token. */
    private boolean validRequest(Map<?, ?> request, String requestToken) {
        Object version = request.get("protocol_version");
        Object toolId = request.get("tool_id");
        Object arguments = request.get("arguments");
        String currentToken = token;
        return running
                && version instanceof Number number
                && number.doubleValue() == PROTOCOL_VERSION
                && toolId instanceof String id
                && !id.isBlank()
                && arguments instanceof Map<?, ?>
                && currentToken != null
                && MessageDigest.isEqual(
                        currentToken.getBytes(StandardCharsets.UTF_8),
                        requestToken.getBytes(StandardCharsets.UTF_8));
    }

    /** Records a timeout, evicting the oldest entries when the limit is exceeded. */
    private synchronized void recordTimeout(String requestId) {
        timedOutRequests.put(requestId, System.currentTimeMillis());
        while (timedOutRequests.size() > MAX_RECORDED_TIMEOUTS) {
            timedOutRequests.remove(timedOutRequests.keySet().iterator().next());
        }
    }

    /** Generates a random URL-safe capability token. */
    private static String newToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Parses a JSON frame as an object. */
    private static Map<?, ?> parseObject(String json) throws IOException {
        try {
            Object value = JSON.readValue(json, Map.class);
            if (value instanceof Map<?, ?> object) {
                return object;
            }
            throw new IOException("Bridge frame must contain a JSON object");
        } catch (IllegalArgumentException failure) {
            throw new IOException("Invalid bridge JSON object", failure);
        }
    }

    /** Reads a required non-blank string field. */
    private static String stringField(Map<?, ?> object, String field) throws IOException {
        Object value = object.get(field);
        if (!(value instanceof String text) || text.isBlank()) {
            throw new IOException("Bridge JSON object requires a non-blank string field: " + field);
        }
        return text;
    }

    /** Reads the required response text, allowing an empty string. */
    private static String textField(Map<?, ?> object) throws IOException {
        Object value = object.get("text");
        if (!(value instanceof String text)) {
            throw new IOException("Bridge JSON object requires a string field: text");
        }
        return text;
    }

    /** Reads a bounded length-prefixed frame and decodes it as strict UTF-8. */
    private static String readFrame(Socket socket) throws IOException {
        DataInputStream input = new DataInputStream(socket.getInputStream());
        int length = input.readInt();
        if (length < 1 || length > MAX_FRAME_BYTES) {
            throw new IOException("Invalid bridge frame length: " + length);
        }
        byte[] bytes = new byte[length];
        input.readFully(bytes);
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException failure) {
            throw new IOException("Bridge frame is not valid UTF-8", failure);
        }
    }

    /** Writes a bounded length-prefixed UTF-8 JSON frame. */
    private static void writeFrame(Socket socket, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 1 || bytes.length > MAX_FRAME_BYTES) {
            throw new IOException("Invalid bridge frame length: " + bytes.length);
        }
        DataOutputStream output = new DataOutputStream(socket.getOutputStream());
        output.writeInt(bytes.length);
        output.write(bytes);
        output.flush();
    }

    /** Closes an unusable connection without propagating close failures. */
    private static void closeQuietly(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignored) {
            // A rejected or expired connection is already unusable.
        }
    }

    /**
     * Holds the result of a bridge call.
     *
     * @param success whether the Magik tool reported success
     * @param text tool result or error text
     */
    public record Response(boolean success, String text) {}

    /** Indicates that a bridge connection or response read timed out. */
    public static final class BridgeTimeoutException extends SocketTimeoutException {
        private final String requestId;

        /** Creates a timeout exception associated with a request ID. */
        BridgeTimeoutException(String requestId, SocketTimeoutException cause) {
            super("Timed out waiting for Magik response for request " + requestId);
            this.requestId = requestId;
            initCause(cause);
        }

        /**
         * Returns the correlation ID of the timed-out request.
         *
         * @return the request ID
         */
        public String requestId() {
            return requestId;
        }
    }
}
