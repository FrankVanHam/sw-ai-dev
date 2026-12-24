package com.fvh.sw.mcp;

import static org.junit.Assert.*;

import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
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
            try {
                type.getMethod("start").invoke(server);
                int port = MagikInteropUtils.fromMagikInteger(type.getMethod("port").invoke(server));
                HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"tools/list\",\"params\":{}}"))
                        .build();
                var response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
                assertEquals(response.body(), 200, response.statusCode());
                assertTrue(response.body(), response.body().contains("\"calculator\""));
            } finally {
                type.getMethod("stop").invoke(server);
            }
        } finally {
            framework.stop();
            framework.waitForStop(5000);
        }
    }
}
