package com.fvh.sw.mcp.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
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
            sendFrame(bridge.port(), "{invalid JSON");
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

    @Test(timeout = 15000)
    public void queuesExactly32WaitingCallsAndRejectsOverflowWhileMagikIsBusy() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService callers = Executors.newFixedThreadPool(34);
        try {
            Future<MagikBridge.Response> active = callers.submit(() -> bridge.call("active", Map.of(), 10));
            Map<?, ?> activeRequest = JSON.readValue(bridge.acceptRequest(), Map.class);
            var completed = new ExecutorCompletionService<MagikBridge.Response>(callers);
            for (int i = 0; i < 33; i++) {
                String toolId = "queued-" + i;
                completed.submit(() -> bridge.call(toolId, Map.of(), 10));
            }

            Future<MagikBridge.Response> overflow = completed.poll(5, TimeUnit.SECONDS);
            assertNotNull("A full queue must reject a call without waiting for Magik", overflow);
            MagikBridge.Response rejected = overflow.get();
            assertFalse(rejected.success());
            assertEquals("Server busy: Magik request queue is full (32 waiting requests)", rejected.text());
            assertNull("Only the overflow call should have completed", completed.poll(100, TimeUnit.MILLISECONDS));

            assertTrue(reply(bridge, activeRequest, "active"));
            assertEquals("active", active.get(5, TimeUnit.SECONDS).text());
            Set<String> dispatched = new HashSet<>();
            for (int i = 0; i < 32; i++) {
                Map<?, ?> request = JSON.readValue(bridge.acceptRequest(), Map.class);
                String toolId = (String) request.get("tool_id");
                assertTrue("A request must not be dispatched twice", dispatched.add(toolId));
                assertTrue(reply(bridge, request, toolId));
                Future<MagikBridge.Response> response = completed.poll(5, TimeUnit.SECONDS);
                assertNotNull(response);
                MagikBridge.Response result = response.get();
                assertTrue(result.success());
                assertEquals(toolId, result.text());
            }
            assertEquals(32, dispatched.size());
            assertNull(completed.poll());
        } finally {
            bridge.stop();
            callers.shutdownNow();
        }
    }

    @Test(timeout = 10000)
    public void expiresQueuedCallsWithoutDispatchAndReclaimsTheirCapacity() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService callers = Executors.newFixedThreadPool(32);
        try {
            List<Future<MagikBridge.Response>> expired = new ArrayList<>();
            for (int i = 0; i < 32; i++) {
                expired.add(callers.submit(() -> bridge.call("expired", Map.of(), 1)));
            }
            for (Future<MagikBridge.Response> call : expired) {
                ExecutionException failure = assertThrows(
                        ExecutionException.class, () -> call.get(5, TimeUnit.SECONDS));
                assertTrue(failure.getCause() instanceof MagikBridge.BridgeTimeoutException);
                var timeout = (MagikBridge.BridgeTimeoutException) failure.getCause();
                assertTrue(bridge.wasTimedOut(timeout.requestId()));
            }

            Future<MagikBridge.Response> live = callers.submit(() -> bridge.call("live", Map.of(), 5));
            Map<?, ?> next = JSON.readValue(bridge.acceptRequest(), Map.class);
            assertEquals("live", next.get("tool_id"));
            assertTrue(reply(bridge, next, "still available"));
            assertEquals("still available", live.get(5, TimeUnit.SECONDS).text());
        } finally {
            bridge.stop();
            callers.shutdownNow();
        }
    }

    @Test(timeout = 10000)
    public void usesOneTimeoutBudgetForEncodingQueueingAndExecution() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService callers = Executors.newFixedThreadPool(2);
        CountDownLatch serializing = new CountDownLatch(1);
        CountDownLatch releaseEncoding = new CountDownLatch(1);
        try {
            Future<MagikBridge.Response> active = callers.submit(() -> bridge.call("active", Map.of(), 5));
            Map<?, ?> activeRequest = JSON.readValue(bridge.acceptRequest(), Map.class);
            Map<String, Object> arguments = new AbstractMap<>() {
                @Override
                public Set<Map.Entry<String, Object>> entrySet() {
                    serializing.countDown();
                    try {
                        assertTrue(releaseEncoding.await(5, TimeUnit.SECONDS));
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(interrupted);
                    }
                    return Map.<String, Object>of("value", "request").entrySet();
                }
            };
            Future<MagikBridge.Response> queued = callers.submit(() -> bridge.call("queued", arguments, 3));
            assertTrue(serializing.await(5, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> queued.get(1600, TimeUnit.MILLISECONDS));
            releaseEncoding.countDown();
            assertThrows(TimeoutException.class, () -> queued.get(400, TimeUnit.MILLISECONDS));
            assertTrue(reply(bridge, activeRequest, "done"));
            assertTrue(active.get(5, TimeUnit.SECONDS).success());

            Map<?, ?> queuedRequest = JSON.readValue(bridge.acceptRequest(), Map.class);
            assertEquals("queued", queuedRequest.get("tool_id"));
            ExecutionException failure = assertThrows(
                    ExecutionException.class, () -> queued.get(1500, TimeUnit.MILLISECONDS));
            assertTrue(failure.getCause() instanceof MagikBridge.BridgeTimeoutException);
            assertFalse(reply(bridge, queuedRequest, "late"));
        } finally {
            releaseEncoding.countDown();
            bridge.stop();
            callers.shutdownNow();
        }
    }

    @Test(timeout = 10000)
    public void doesNotDispatchAnotherCallUntilTimedOutExecutionResponds() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<MagikBridge.Response> active = workers.submit(() -> bridge.call("active", Map.of(), 1));
            Map<?, ?> activeRequest = JSON.readValue(bridge.acceptRequest(), Map.class);
            ExecutionException timeout = assertThrows(
                    ExecutionException.class, () -> active.get(5, TimeUnit.SECONDS));
            assertTrue(timeout.getCause() instanceof MagikBridge.BridgeTimeoutException);

            Future<MagikBridge.Response> queued = workers.submit(() -> bridge.call("next", Map.of(), 5));
            Future<String> nextRequest = workers.submit(bridge::acceptRequest);
            assertThrows(TimeoutException.class, () -> nextRequest.get(100, TimeUnit.MILLISECONDS));
            assertFalse(reply(bridge, activeRequest, "too late"));
            Map<?, ?> request = JSON.readValue(nextRequest.get(5, TimeUnit.SECONDS), Map.class);
            assertEquals("next", request.get("tool_id"));
            assertTrue(reply(bridge, request, "next result"));
            assertEquals("next result", queued.get(5, TimeUnit.SECONDS).text());
        } finally {
            bridge.stop();
            workers.shutdownNow();
        }
    }

    @Test(timeout = 10000)
    public void stopsPendingCallsAndKeepsRestartedRequestsSeparate() throws Exception {
        MagikBridge bridge = new MagikBridge();
        bridge.start();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<MagikBridge.Response> oldCall = workers.submit(() -> bridge.call("old", Map.of(), 0));
            Map<?, ?> oldRequest = JSON.readValue(bridge.acceptRequest(), Map.class);
            CountDownLatch waiting = new CountDownLatch(1);
            Future<String> oldConsumer = workers.submit(() -> {
                waiting.countDown();
                return bridge.acceptRequest();
            });
            assertTrue(waiting.await(5, TimeUnit.SECONDS));
            assertThrows(TimeoutException.class, () -> oldConsumer.get(100, TimeUnit.MILLISECONDS));

            bridge.stop();
            bridge.start();
            assertNull(oldConsumer.get(5, TimeUnit.SECONDS));
            ExecutionException stopped = assertThrows(
                    ExecutionException.class, () -> oldCall.get(5, TimeUnit.SECONDS));
            assertTrue(stopped.getCause() instanceof IOException);
            assertFalse(stopped.getCause() instanceof MagikBridge.BridgeTimeoutException);

            Future<MagikBridge.Response> newCall = workers.submit(() -> bridge.call("new", Map.of(), 5));
            Map<?, ?> newRequest = JSON.readValue(bridge.acceptRequest(), Map.class);
            assertEquals("new", newRequest.get("tool_id"));
            assertFalse(reply(bridge, oldRequest, "stale"));
            assertTrue(reply(bridge, newRequest, "new result"));
            assertEquals("new result", newCall.get(5, TimeUnit.SECONDS).text());
        } finally {
            bridge.stop();
            workers.shutdownNow();
        }
    }

    private static boolean reply(MagikBridge bridge, Map<?, ?> request, String text) throws IOException {
        String id = (String) request.get("id");
        return bridge.respond(id, JSON.writeValueAsString(Map.of("id", id, "success", true, "text", text)));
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
