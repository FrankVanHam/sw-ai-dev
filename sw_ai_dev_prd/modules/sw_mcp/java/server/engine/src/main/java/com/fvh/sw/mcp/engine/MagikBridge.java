package com.fvh.sw.mcp.engine;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InterruptedIOException;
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
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Exchanges authenticated tool requests and responses with a Magik listener
 * over an ephemeral IPv4 loopback socket.
 *
 * <p>Each call uses a separate connection and exchanges length-prefixed UTF-8
 * JSON frames, limited to 8 MiB each. A new capability token is generated on
 * each start; it must be kept private. A Java receiver queues up to 32 waiting
 * requests independently of the serial Magik consumer. Calls exceeding that
 * capacity receive a server-busy error. One timeout budget covers connection,
 * queueing and execution; expired queued requests are never dispatched.
 * Timeouts do not cancel requests already dispatched to Magik.
 */
public final class MagikBridge {
    private static final int PROTOCOL_VERSION = 1;
    private static final int MAX_FRAME_BYTES = 8 * 1024 * 1024;
    private static final int REQUEST_READ_TIMEOUT_MILLIS = 5000;
    private static final int MAX_RECORDED_TIMEOUTS = 1024;
    private static final int QUEUE_CAPACITY = 32;
    private static final int SHUTDOWN_TIMEOUT_MILLIS = 5000;
    private static final JsonMapper JSON = JsonMapper.shared();
    private static final Logger LOGGER = LoggerFactory.getLogger(MagikBridge.class);

    private final LinkedHashMap<String, Long> timedOutRequests = new LinkedHashMap<>();
    private volatile Session session;

    /**
     * Binds the listener to an ephemeral loopback port, creates a new token,
     * and starts the Java request receiver.
     *
     * @throws IllegalStateException if the bridge is already running
     * @throws IOException if the listener cannot be opened or bound
     */
    public synchronized void start() throws IOException {
        if (session != null) {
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
        Session started = new Session(newListener, newToken());
        started.receiver = new Thread(() -> receiveRequests(started),
                "sw-mcp-bridge-receiver-" + newListener.getLocalPort());
        started.receiver.setDaemon(true);
        session = started;
        started.receiver.start();
    }

    /**
     * Returns the listener port assigned when the bridge started.
     *
     * @return the loopback listener port
     * @throws IllegalStateException if the bridge is not running
     */
    public synchronized int port() {
        Session current = session;
        if (current == null || !current.running) {
            throw new IllegalStateException("Magik bridge is not running");
        }
        return current.listener.getLocalPort();
    }

    /**
     * Returns the capability token for the current bridge instance.
     *
     * @return the secret token generated at startup
     * @throws IllegalStateException if the bridge is not running
     */
    public synchronized String token() {
        Session current = session;
        if (current == null || !current.running) {
            throw new IllegalStateException("Magik bridge is not running");
        }
        return current.token;
    }

    /**
     * Reports whether the bridge is running.
     *
     * @return {@code true} while the listener is running
     */
    public boolean isRunning() {
        Session current = session;
        return current != null && current.running;
    }

    /**
     * Waits for the next queued request whose deadline has not expired.
     * Only one request may be dispatched at a time; the consumer must call
     * {@link #respond} after execution, including for a timed-out request.
     *
     * @return the accepted JSON request, including its ID and token, or
     *     {@code null} if the bridge has stopped
     * @throws IOException if the receiver fails or the waiting thread is interrupted
     */
    public String acceptRequest() throws IOException {
        Session current = session;
        if (current == null) {
            return null;
        }
        synchronized (current) {
            while (current.running) {
                if (current.active == null && !current.waiting.isEmpty()) {
                    Call next = current.waiting.removeFirst();
                    next.queued = false;
                    if (next.finished || next.expired) {
                        continue;
                    }
                    if (deadlineExceeded(next)) {
                        expireCall(current, next);
                        continue;
                    }
                    current.active = next;
                    return next.requestJson;
                }
                try {
                    current.wait();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw interrupted("Interrupted waiting for a Magik bridge request", interrupted);
                }
            }
            if (current.failure != null) {
                throw new IOException("Magik bridge receiver failed", current.failure);
            }
            return null;
        }
    }

    /**
     * Writes a response and releases the serial dispatch slot, even if the
     * caller has already timed out. A late response is discarded.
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

        Session current = session;
        if (current == null) {
            return false;
        }
        Call call;
        synchronized (current) {
            call = current.active;
            if (call == null || !requestId.equals(call.id)) {
                return false;
            }
        }

        try {
            if (call.expired || call.finished || deadlineExceeded(call)) {
                return false;
            }
            try {
                writeFrame(call.serverSocket, responseJson);
                if (deadlineExceeded(call)) {
                    expireCall(current, call);
                    return false;
                }
                return true;
            } catch (SocketException closedByCaller) {
                return false;
            }
        } finally {
            closeQuietly(call.serverSocket);
            synchronized (current) {
                if (current.active == call) {
                    current.active = null;
                }
                current.notifyAll();
            }
        }
    }

    /**
     * Sends a tool request and waits for its correlated response.
     *
     * @param toolId non-blank ID of the tool to execute
     * @param arguments JSON-serializable object containing the tool arguments
     * @param timeoutSeconds total timeout in seconds, including connection,
     *     queueing and execution; zero means no timeout. Expired queued calls
     *     are removed, but already dispatched execution is not cancelled
     * @return the response's success flag and text, or an unsuccessful
     *     server-busy response if 32 requests are already waiting
     * @throws BridgeTimeoutException if the total timeout expires
     * @throws IOException if the bridge is unavailable, the exchange fails, or
     *     the response has invalid or mismatched fields
     * @throws ArithmeticException if the timeout cannot be converted to milliseconds
     * @throws IllegalArgumentException if the timeout is negative
     */
    public Response call(String toolId, Map<String, Object> arguments, int timeoutSeconds) throws IOException {
        if (timeoutSeconds < 0) {
            throw new IllegalArgumentException("Tool timeout must not be negative");
        }
        int timeoutMillis = Math.multiplyExact(timeoutSeconds, 1000);
        long deadlineNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
        Session current = session;
        if (current == null || !current.running) {
            throw new IOException("Magik bridge is not running");
        }
        String requestId = UUID.randomUUID().toString();
        Call call = new Call(requestId, new Socket(), timeoutMillis > 0, deadlineNanos);
        try {
            synchronized (current) {
                if (!current.running) {
                    throw new IOException("Magik bridge is not running");
                }
                current.calls.put(requestId, call);
                if (call.hasDeadline) {
                    call.expiry = current.deadlines.schedule(
                            () -> expireCall(current, call),
                            Math.max(0, deadlineNanos - System.nanoTime()),
                            TimeUnit.NANOSECONDS);
                }
            }
            Map<String, Object> request = new LinkedHashMap<>();
            request.put("protocol_version", PROTOCOL_VERSION);
            request.put("id", requestId);
            request.put("tool_id", toolId);
            request.put("arguments", arguments);
            request.put("token", current.token);
            String requestJson = JSON.writeValueAsString(request);

            call.clientSocket.connect(
                    new InetSocketAddress("127.0.0.1", current.listener.getLocalPort()), remainingMillis(call));
            call.clientSocket.setSoTimeout(remainingMillis(call));
            writeFrame(call.clientSocket, requestJson);
            Map<?, ?> response = parseObject(readFrame(call.clientSocket));
            if (call.expired || deadlineExceeded(call)) {
                throw new SocketTimeoutException("Magik bridge deadline exceeded");
            }
            if (!requestId.equals(stringField(response, "id"))) {
                throw new IOException("Magik bridge response correlation ID does not match request");
            }
            Object successValue = response.get("success");
            if (!(successValue instanceof Boolean success)) {
                throw new IOException("Magik bridge response has no Boolean success field");
            }
            return new Response(success, textField(response));
        } catch (IOException failure) {
            if (failure instanceof SocketTimeoutException || call.expired || deadlineExceeded(call)) {
                expireCall(current, call);
                throw new BridgeTimeoutException(requestId, failure);
            }
            throw failure;
        } finally {
            finishCall(current, call);
        }
    }

    /**
     * Checks whether a request ID is among the bounded set of recorded timeouts.
     *
     * @param requestId correlation ID to look up
     * @return {@code true} if its timeout is still recorded
     */
    public boolean wasTimedOut(String requestId) {
        synchronized (timedOutRequests) {
            return timedOutRequests.containsKey(requestId);
        }
    }

    /**
     * Stops and joins the Java receiver and deadline worker, closes pending
     * connections, and wakes waiting consumers. Dispatched Magik execution
     * is not cancelled.
     * Calling this on a stopped bridge has no effect.
     *
     * @throws IOException if closing the listener or stopping a worker fails
     */
    public synchronized void stop() throws IOException {
        Session current = session;
        if (current == null) {
            return;
        }
        try {
            try {
                closeSession(current);
            } finally {
                awaitWorkers(current);
            }
        } finally {
            session = null;
        }
    }

    /** Accepts and validates connections independently of Magik execution. */
    private void receiveRequests(Session current) {
        try {
            while (current.running) {
                Socket socket = current.listener.accept();
                synchronized (current) {
                    if (!current.running) {
                        closeQuietly(socket);
                        return;
                    }
                    current.readingSocket = socket;
                }
                receiveRequest(current, socket);
            }
        } catch (IOException failure) {
            synchronized (current) {
                if (!current.running) {
                    return;
                }
                current.failure = failure;
            }
            LOGGER.error("Magik bridge receiver failed", failure);
            try {
                closeSession(current);
            } catch (IOException cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
        }
    }

    /** Queues an authenticated local call or returns an explicit overload error. */
    private void receiveRequest(Session current, Socket socket) {
        boolean retained = false;
        try {
            socket.setSoTimeout(REQUEST_READ_TIMEOUT_MILLIS);
            String requestJson = readFrame(socket);
            Map<?, ?> request = parseObject(requestJson);
            String id = stringField(request, "id");
            if (!validRequest(current, request, stringField(request, "token"))) {
                return;
            }
            synchronized (current) {
                Call call = current.calls.get(id);
                if (!current.running || call == null || call.queued || current.active == call
                        || call.finished || call.expired) {
                    return;
                }
                call.serverSocket = socket;
                if (deadlineExceeded(call)) {
                    expireCall(current, call);
                    return;
                }
                for (Call queued : new ArrayList<>(current.waiting)) {
                    if (deadlineExceeded(queued)) {
                        expireCall(current, queued);
                    }
                }
                if (current.waiting.size() < QUEUE_CAPACITY) {
                    call.requestJson = requestJson;
                    call.queued = true;
                    current.waiting.addLast(call);
                    retained = true;
                    current.notifyAll();
                }
            }
            if (!retained) {
                writeFrame(socket, JSON.writeValueAsString(Map.of(
                        "id", id,
                        "success", false,
                        "text", "Server busy: Magik request queue is full (32 waiting requests)")));
            }
        } catch (IOException | IllegalArgumentException invalidRequest) {
            LOGGER.debug("Rejected or closed bridge connection ({})", invalidRequest.getClass().getSimpleName());
        } finally {
            synchronized (current) {
                if (current.readingSocket == socket) {
                    current.readingSocket = null;
                }
            }
            if (!retained) {
                closeQuietly(socket);
            }
        }
    }

    /** Checks the protocol version, request fields, and capability token. */
    private boolean validRequest(Session current, Map<?, ?> request, String requestToken) {
        Object version = request.get("protocol_version");
        Object toolId = request.get("tool_id");
        Object arguments = request.get("arguments");
        return current.running
                && version instanceof Number number
                && number.doubleValue() == PROTOCOL_VERSION
                && toolId instanceof String id
                && !id.isBlank()
                && arguments instanceof Map<?, ?>
                && MessageDigest.isEqual(
                        current.token.getBytes(StandardCharsets.UTF_8),
                        requestToken.getBytes(StandardCharsets.UTF_8));
    }

    /** Expires a call and removes queued work without cancelling dispatched execution. */
    private void expireCall(Session current, Call call) {
        synchronized (current) {
            if (call.finished) {
                return;
            }
            call.expired = true;
            if (call.queued) {
                current.waiting.remove(call);
                call.queued = false;
            }
            current.notifyAll();
        }
        recordTimeout(call.id);
        closeQuietly(call.clientSocket);
        closeQuietly(call.serverSocket);
    }

    /** Releases call resources when its Java caller completes or disconnects. */
    private static void finishCall(Session current, Call call) {
        synchronized (current) {
            call.finished = true;
            current.calls.remove(call.id);
            if (call.queued) {
                current.waiting.remove(call);
                call.queued = false;
            }
            if (call.expiry != null) {
                call.expiry.cancel(false);
            }
            current.notifyAll();
        }
        closeQuietly(call.clientSocket);
        closeQuietly(call.serverSocket);
    }

    /** Checks a monotonic deadline without extending it for later processing stages. */
    private static boolean deadlineExceeded(Call call) {
        return call.hasDeadline && System.nanoTime() - call.deadlineNanos >= 0;
    }

    /** Returns the remaining socket timeout, with zero reserved for unlimited calls. */
    private static int remainingMillis(Call call) throws SocketTimeoutException {
        if (!call.hasDeadline) {
            return 0;
        }
        long remaining = call.deadlineNanos - System.nanoTime();
        if (remaining <= 0) {
            throw new SocketTimeoutException("Magik bridge deadline exceeded");
        }
        return (int) Math.min(Integer.MAX_VALUE, (remaining + 999999) / 1000000);
    }

    /** Closes one bridge generation and wakes its waiters without affecting a later start. */
    private static void closeSession(Session current) throws IOException {
        ArrayList<Call> calls;
        Socket reading;
        synchronized (current) {
            current.running = false;
            reading = current.readingSocket;
            calls = new ArrayList<>(current.calls.values());
            current.waiting.clear();
            current.calls.clear();
            current.active = null;
            current.notifyAll();
        }
        current.deadlines.shutdownNow();
        closeQuietly(reading);
        for (Call call : calls) {
            closeQuietly(call.clientSocket);
            closeQuietly(call.serverSocket);
        }
        current.listener.close();
    }

    /** Waits for the receiver and deadline worker to release their resources. */
    private static void awaitWorkers(Session current) throws IOException {
        try {
            current.receiver.join(SHUTDOWN_TIMEOUT_MILLIS);
            if (current.receiver.isAlive()) {
                throw new IOException("Magik bridge receiver did not stop");
            }
            if (!current.deadlines.awaitTermination(SHUTDOWN_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
                throw new IOException("Magik bridge deadline worker did not stop");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw interrupted("Interrupted stopping Magik bridge workers", interrupted);
        }
    }

    /** Preserves interruption as an I/O failure for the bridge API. */
    private static InterruptedIOException interrupted(String message, InterruptedException cause) {
        InterruptedIOException failure = new InterruptedIOException(message);
        failure.initCause(cause);
        return failure;
    }

    /** Records a timeout, evicting the oldest entries when the limit is exceeded. */
    private void recordTimeout(String requestId) {
        synchronized (timedOutRequests) {
            timedOutRequests.put(requestId, System.currentTimeMillis());
            while (timedOutRequests.size() > MAX_RECORDED_TIMEOUTS) {
                timedOutRequests.remove(timedOutRequests.keySet().iterator().next());
            }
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
        } catch (JacksonException | IllegalArgumentException failure) {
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
        if (socket == null) {
            return;
        }
        try {
            socket.close();
        } catch (IOException ignored) {
            LOGGER.debug("Failed to close a completed or unusable bridge connection", ignored);
        }
    }

    /**
     * Holds the result of a bridge call.
     *
     * @param success whether the Magik tool reported success
     * @param text tool result or error text
     */
    public record Response(boolean success, String text) {}

    /** Holds the queue, connections and workers belonging to one bridge start. */
    private static final class Session {
        private final ServerSocket listener;
        private final String token;
        private final ArrayDeque<Call> waiting = new ArrayDeque<>();
        private final Map<String, Call> calls = new LinkedHashMap<>();
        private final ScheduledThreadPoolExecutor deadlines;
        private volatile boolean running = true;
        private Thread receiver;
        private Socket readingSocket;
        private Call active;
        private IOException failure;

        /** Creates isolated state for one listener generation. */
        private Session(ServerSocket listener, String token) {
            this.listener = listener;
            this.token = token;
            deadlines = new ScheduledThreadPoolExecutor(1, task -> {
                Thread thread = new Thread(task, "sw-mcp-bridge-deadlines-" + listener.getLocalPort());
                thread.setDaemon(true);
                return thread;
            });
            deadlines.setRemoveOnCancelPolicy(true);
        }
    }

    /** Tracks a call from connection setup through queueing, dispatch and completion. */
    private static final class Call {
        private final String id;
        private final Socket clientSocket;
        private final boolean hasDeadline;
        private final long deadlineNanos;
        private volatile Socket serverSocket;
        private ScheduledFuture<?> expiry;
        private String requestJson;
        private boolean queued;
        private volatile boolean expired;
        private volatile boolean finished;

        /** Creates the client-side state before connecting to the receiver. */
        private Call(String id, Socket clientSocket, boolean hasDeadline, long deadlineNanos) {
            this.id = id;
            this.clientSocket = clientSocket;
            this.hasDeadline = hasDeadline;
            this.deadlineNanos = deadlineNanos;
        }
    }

    /** Indicates that a bridge call exceeded its total deadline. */
    public static final class BridgeTimeoutException extends SocketTimeoutException {
        private final String requestId;

        /** Creates a timeout exception associated with a request ID. */
        BridgeTimeoutException(String requestId, IOException cause) {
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
