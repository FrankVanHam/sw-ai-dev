package com.fvh.sw.mcp.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.DataOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.Test;
import tools.jackson.databind.json.JsonMapper;

public class MagikBridgeTest {
    private static final JsonMapper JSON = JsonMapper.shared();

    @Test
    public void exchangesCorrelatedRequestAndResponse() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService listener = Executors.newSingleThreadExecutor();
        try {
            Future<?> response = listener.submit(() -> {
                try {
                    Map<?, ?> request = JSON.readValue(bridge.acceptRequest(), Map.class);
                    String id = (String) request.get("id");
                    String body = JSON.writeValueAsString(
                            Map.of("id", id, "success", true, "text", "Magik result"));
                    assertTrue(bridge.respond(id, body));
                } catch (Exception failure) {
                    throw new AssertionError(failure);
                }
            });

            MagikBridge.Response result = bridge.call("tool", Map.of("value", "request"), 5);
            response.get();
            assertTrue(result.success());
            assertEquals("Magik result", result.text());
        } finally {
            bridge.stop();
            listener.shutdownNow();
        }
    }

    @Test
    public void ignoresRequestsWithoutThePerInstanceToken() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService listener = Executors.newSingleThreadExecutor();
        try {
            sendFrame(
                    bridge.port(),
                    JSON.writeValueAsString(Map.of(
                            "protocol_version", 1,
                            "id", "invalid-token-id",
                            "tool_id", "tool",
                            "arguments", Map.of(),
                            "token", "incorrect")));
            Future<?> response = listener.submit(() -> {
                try {
                    Map<?, ?> request = JSON.readValue(bridge.acceptRequest(), Map.class);
                    String id = (String) request.get("id");
                    String body = JSON.writeValueAsString(
                            Map.of("id", id, "success", true, "text", "accepted"));
                    assertTrue(bridge.respond(id, body));
                } catch (Exception failure) {
                    throw new AssertionError(failure);
                }
            });

            MagikBridge.Response result = bridge.call("tool", Map.of(), 5);
            response.get();
            assertEquals("accepted", result.text());
        } finally {
            bridge.stop();
            listener.shutdownNow();
        }
    }

    @Test
    public void preservesAnEmptyTextResult() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService listener = Executors.newSingleThreadExecutor();
        try {
            Future<?> response = listener.submit(() -> {
                try {
                    Map<?, ?> request = JSON.readValue(bridge.acceptRequest(), Map.class);
                    String id = (String) request.get("id");
                    String body = JSON.writeValueAsString(
                            Map.of("id", id, "success", true, "text", ""));
                    assertTrue(bridge.respond(id, body));
                } catch (Exception failure) {
                    throw new AssertionError(failure);
                }
            });

            MagikBridge.Response result = bridge.call("empty_text_tool", Map.of(), 5);
            response.get();
            assertEquals("", result.text());
        } finally {
            bridge.stop();
            listener.shutdownNow();
        }
    }

    @Test
    public void recordsRequestsThatExceedTheirTimeout() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService listener = Executors.newSingleThreadExecutor();
        try {
            Future<String> acceptedRequest = listener.submit(bridge::acceptRequest);
            try {
                bridge.call("slow_tool", Map.of(), 1);
                fail("Expected bridge request to time out");
            } catch (MagikBridge.BridgeTimeoutException timeout) {
                assertTrue(bridge.wasTimedOut(timeout.requestId()));
                Map<?, ?> request = JSON.readValue(acceptedRequest.get(), Map.class);
                String response = JSON.writeValueAsString(
                        Map.of("id", timeout.requestId(), "success", true, "text", "late result"));
                assertFalse(bridge.respond(timeout.requestId(), response));
            }
        } finally {
            bridge.stop();
            listener.shutdownNow();
        }
    }

    private static void sendFrame(int port, String json) throws Exception {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            output.writeInt(bytes.length);
            output.write(bytes);
            output.flush();
        }
    }
}
