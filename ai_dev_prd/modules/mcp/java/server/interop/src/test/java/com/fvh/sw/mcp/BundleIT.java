package com.fvh.sw.mcp;

import static org.junit.Assert.*;

import com.gesmallworld.magik.interop.MagikInteropUtils;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.List;
import java.util.Map;
import org.apache.felix.framework.FrameworkFactory;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.osgi.framework.Bundle;
import org.osgi.framework.Constants;
import org.osgi.framework.launch.Framework;
import org.osgi.framework.wiring.BundleWiring;
import org.osgi.framework.wiring.FrameworkWiring;

public class BundleIT {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test(timeout = 30000)
    public void magikScanSeesOnlyExemplarAndCanReachEngine() throws Exception {
        Framework framework = new FrameworkFactory().newFramework(Map.of(
                Constants.FRAMEWORK_STORAGE, temporaryFolder.newFolder().getAbsolutePath(),
                Constants.FRAMEWORK_SYSTEMPACKAGES_EXTRA,
                "com.gesmallworld.magik.interop;version=1.0.0,"
                        + "com.gesmallworld.magik.commons.interop.annotations;version=1.0.0"));
        framework.start();
        try {
            Path libs = Path.of("..", "..", "..", "..", "..", "libs").toRealPath();
            String suffix = "-" + System.getProperty("bundleVersion") + ".jar";
            Bundle engine = framework.getBundleContext().installBundle(libs.resolve("mcp-engine" + suffix).toUri().toString());
            Bundle interop = framework.getBundleContext().installBundle(libs.resolve("mcp" + suffix).toUri().toString());
            assertNull(engine.getHeaders().get(Constants.BUNDLE_ACTIVATOR));
            assertEquals("com.gesmallworld.magik.interop.JavaToMagikActivator",
                    interop.getHeaders().get(Constants.BUNDLE_ACTIVATOR));
            assertTrue(framework.adapt(FrameworkWiring.class).resolveBundles(List.of(engine, interop)));

            // Match JavaToMagikActivator's recursive, local-only scan without starting Magik.
            BundleWiring wiring = interop.adapt(BundleWiring.class);
            var classes = wiring.listResources("/", "*.class",
                    BundleWiring.LISTRESOURCES_LOCAL | BundleWiring.LISTRESOURCES_RECURSE);
            assertEquals(List.of("com/fvh/sw/mcp/McpServerExemplar.class"), List.copyOf(classes));
            Class<?> type = Class.forName("com.fvh.sw.mcp.McpServerExemplar", false, wiring.getClassLoader());
            Object server = type.getMethod("create", Object.class, Object.class)
                    .invoke(null, null, MagikInteropUtils.toMagikInteger(0));
            ExecutorService listener = Executors.newSingleThreadExecutor();
            try {
                type.getMethod("startBridge").invoke(server);
                type.getMethod(
                                "registerTool",
                                Object.class,
                                Object.class,
                                Object.class,
                                Object.class,
                                Object.class)
                        .invoke(
                                server,
                                MagikInteropUtils.toMagikString("bundle_test_tool"),
                                MagikInteropUtils.toMagikString("bridge_tool"),
                                MagikInteropUtils.toMagikString("Tool used by the bundle integration test"),
                                MagikInteropUtils.toMagikString(
                                        "{\"type\":\"object\",\"properties\":{\"value\":{\"type\":\"string\"}}}"),
                                MagikInteropUtils.toMagikInteger(5));
                type.getMethod("start").invoke(server);
                int port = MagikInteropUtils.fromMagikInteger(type.getMethod("port").invoke(server));
                HttpRequest listRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}"))
                        .build();
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest initializeRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":6,\"method\":\"initialize\",\"params\":"
                                        + "{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{},"
                                        + "\"clientInfo\":{\"name\":\"bundle-test\",\"version\":\"1.0\"}}}"))
                        .build();
                var initializeResponse = client.send(initializeRequest, HttpResponse.BodyHandlers.ofString());
                assertEquals(initializeResponse.body(), 200, initializeResponse.statusCode());
                assertTrue(initializeResponse.body(), initializeResponse.body().contains("\"instructions\":"));
                assertTrue(initializeResponse.body(), initializeResponse.body().contains("GE Smallworld Magik session"));
                assertTrue(initializeResponse.body(), initializeResponse.body().contains("they do not edit source files"));
                var listResponse = client.send(listRequest, HttpResponse.BodyHandlers.ofString());
                assertEquals(listResponse.body(), 200, listResponse.statusCode());
                assertTrue(listResponse.body(), listResponse.body().contains("\"bridge_tool\""));

                var replaceMethod = type.getDeclaredMethod(
                        "replaceTool", Object.class, Object.class, Object.class, Object.class, Object.class);
                assertEquals("replace_tool()", replaceMethod.getAnnotation(MagikMethod.class).value());
                assertTrue(Modifier.isPublic(replaceMethod.getModifiers()));
                assertTrue(Modifier.isFinal(replaceMethod.getModifiers()));
                assertThrows(InvocationTargetException.class, () -> replaceMethod.invoke(
                        server,
                        MagikInteropUtils.toMagikString("bundle_test_tool"),
                        MagikInteropUtils.toMagikString("bridge_tool"),
                        MagikInteropUtils.toMagikString("Invalid replacement"),
                        MagikInteropUtils.toMagikString("{"),
                        MagikInteropUtils.toMagikInteger(5)));
                var unchangedResponse = client.send(listRequest, HttpResponse.BodyHandlers.ofString());
                assertTrue(unchangedResponse.body(),
                        unchangedResponse.body().contains("Tool used by the bundle integration test"));
                assertFalse(unchangedResponse.body(), unchangedResponse.body().contains("Invalid replacement"));

                replaceMethod.invoke(
                        server,
                        MagikInteropUtils.toMagikString("bundle_test_tool"),
                        MagikInteropUtils.toMagikString("bridge_tool"),
                        MagikInteropUtils.toMagikString("Replacement bridge tool"),
                        MagikInteropUtils.toMagikString(
                                "{\"type\":\"object\",\"properties\":{\"value\":{\"type\":\"string\"}}}"),
                        MagikInteropUtils.toMagikInteger(6));
                var replacedResponse = client.send(listRequest, HttpResponse.BodyHandlers.ofString());
                assertTrue(replacedResponse.body(), replacedResponse.body().contains("Replacement bridge tool"));
                assertFalse(replacedResponse.body(),
                        replacedResponse.body().contains("Tool used by the bundle integration test"));

                type.getMethod(
                                "registerTool",
                                Object.class,
                                Object.class,
                                Object.class,
                                Object.class,
                                Object.class)
                        .invoke(
                                server,
                                MagikInteropUtils.toMagikString("runtime_tool_id"),
                                MagikInteropUtils.toMagikString("runtime_tool"),
                                MagikInteropUtils.toMagikString("Dynamically registered test tool"),
                                MagikInteropUtils.toMagikString("{\"type\":\"object\"}"),
                                MagikInteropUtils.toMagikInteger(5));
                HttpRequest runtimeListRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/list\",\"params\":{}}"))
                        .build();
                var runtimeListResponse = client.send(runtimeListRequest, HttpResponse.BodyHandlers.ofString());
                assertTrue(runtimeListResponse.body(), runtimeListResponse.body().contains("\"runtime_tool\""));
                type.getMethod("removeTool", Object.class)
                        .invoke(server, MagikInteropUtils.toMagikString("runtime_tool_id"));
                HttpRequest removedListRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":4,\"method\":\"tools/list\",\"params\":{}}"))
                        .build();
                var removedListResponse = client.send(removedListRequest, HttpResponse.BodyHandlers.ofString());
                assertFalse(removedListResponse.body(), removedListResponse.body().contains("\"runtime_tool\""));

                var listenerResponse = listener.submit(() -> {
                    try {
                        Object magikRequest = type.getMethod("acceptBridgeRequest").invoke(server);
                        String requestJson = MagikInteropUtils.fromMagikString(magikRequest);
                        java.util.regex.Matcher matcher =
                                java.util.regex.Pattern.compile("\"id\":\"([^\"]+)\"").matcher(requestJson);
                        assertTrue("Bridge request must contain a correlation ID", matcher.find());
                        String responseJson = "{\"id\":\""
                                + matcher.group(1)
                                + "\",\"success\":true,\"text\":\"bridge result\"}";
                        type.getMethod("respondBridgeRequest", Object.class, Object.class)
                                .invoke(
                                        server,
                                        MagikInteropUtils.toMagikString(matcher.group(1)),
                                        MagikInteropUtils.toMagikString(responseJson));
                    } catch (Exception failure) {
                        throw new AssertionError(failure);
                    }
                });
                HttpRequest callRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(10))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":"
                                        + "{\"name\":\"bridge_tool\",\"arguments\":{\"value\":\"input\"}}}"))
                        .build();
                var callResponse = client.send(callRequest, HttpResponse.BodyHandlers.ofString());
                assertEquals(callResponse.body(), 200, callResponse.statusCode());
                assertTrue(callResponse.body(), callResponse.body().contains("bridge result"));
                listenerResponse.get(10, TimeUnit.SECONDS);

                type.getMethod("stop").invoke(server);
                type.getMethod("startBridge").invoke(server);
                type.getMethod(
                                "registerTool",
                                Object.class,
                                Object.class,
                                Object.class,
                                Object.class,
                                Object.class)
                        .invoke(
                                server,
                                MagikInteropUtils.toMagikString("bundle_test_tool"),
                                MagikInteropUtils.toMagikString("bridge_tool"),
                                MagikInteropUtils.toMagikString("Tool used by the bundle integration test"),
                                MagikInteropUtils.toMagikString(
                                        "{\"type\":\"object\",\"properties\":{\"value\":{\"type\":\"string\"}}}"),
                                MagikInteropUtils.toMagikInteger(5));
                type.getMethod("start").invoke(server);
                int restartedPort = MagikInteropUtils.fromMagikInteger(type.getMethod("port").invoke(server));
                HttpRequest restartedList = HttpRequest.newBuilder(
                                URI.create("http://127.0.0.1:" + restartedPort + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":5,\"method\":\"tools/list\",\"params\":{}}"))
                        .build();
                var restartedResponse = client.send(restartedList, HttpResponse.BodyHandlers.ofString());
                assertTrue(restartedResponse.body(), restartedResponse.body().contains("\"bridge_tool\""));
            } finally {
                type.getMethod("stop").invoke(server);
                listener.shutdownNow();
            }
        } finally {
            framework.stop();
            framework.waitForStop(5000);
        }
    }
}
