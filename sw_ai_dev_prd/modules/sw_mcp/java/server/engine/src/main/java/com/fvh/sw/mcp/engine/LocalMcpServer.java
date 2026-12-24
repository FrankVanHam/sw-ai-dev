package com.fvh.sw.mcp.engine;

import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.json.schema.jackson3.DefaultJsonSchemaValidator;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpStatelessServerFeatures;
import io.modelcontextprotocol.server.McpStatelessSyncServer;
import io.modelcontextprotocol.server.transport.DefaultServerTransportSecurityValidator;
import io.modelcontextprotocol.server.transport.HttpServletStatelessServerTransport;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import io.modelcontextprotocol.spec.McpSchema.Tool;

import java.io.IOException;
import java.util.List;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;

import tools.jackson.databind.json.JsonMapper;

public final class LocalMcpServer {
    private static final String ENDPOINT = "/mcp";
    private final int requestedPort;
    private Server server;
    private ServerConnector connector;
    private McpStatelessSyncServer mcp;

    public LocalMcpServer(int port) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535");
        }
        requestedPort = port;
    }

    public synchronized void start() throws Exception {
        if (server != null) {
            throw new IllegalStateException("MCP server is already running");
        }

        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try {
            // Jetty workers must inherit the engine's private dependency classpath.
            thread.setContextClassLoader(LocalMcpServer.class.getClassLoader());
            var mapper = new JacksonMcpJsonMapper(JsonMapper.shared());
            var transport = createTransport(mapper);
            mcp = createMcpServer(transport, mapper);
            createServerAndContext(transport);
            server.start();
        } catch (Exception | Error failure) {
            try {
                stop();
            } catch (Exception cleanupFailure) {
                failure.addSuppressed(cleanupFailure);
            }
            throw failure;
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    private void createServerAndContext(HttpServletStatelessServerTransport transport) {
        server = new Server();
        server.setStopAtShutdown(true);
        connector = new ServerConnector(server);
        connector.setHost("127.0.0.1");
        connector.setPort(requestedPort);
        server.addConnector(connector);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.NO_SESSIONS);
        context.setContextPath("/");

        // 4. Register the servlet synchronously (no async configuration needed)
        context.addServlet(new ServletHolder(transport), ENDPOINT);

        server.setHandler(context);
    }

    private HttpServletStatelessServerTransport createTransport(JacksonMcpJsonMapper mapper) {
        var validator = DefaultServerTransportSecurityValidator.builder()
                .allowedHost("127.0.0.1:*")
                .allowedHost("localhost:*")
                .build();
        return HttpServletStatelessServerTransport.builder()
                .jsonMapper(mapper)
                .messageEndpoint(ENDPOINT)
                .securityValidator(validator)
                .build();
    }

    private McpStatelessSyncServer createMcpServer(
            HttpServletStatelessServerTransport transport, JacksonMcpJsonMapper mapper) throws IOException {
        
        McpStatelessSyncServer syncServer = McpServer.sync(transport)
        .jsonMapper(mapper)
        .jsonSchemaValidator(new DefaultJsonSchemaValidator(mapper.getJsonMapper()))
        .serverInfo("sw-mcp-server", "1.0.0")
        .capabilities(ServerCapabilities.builder()
            .tools(true) // Enable tool support with list changes
            .build())
        .build();

        McpStatelessServerFeatures.SyncToolSpecification toolSpec = this.createDemoToolSpec(mapper);
        syncServer.addTool(toolSpec);
        return syncServer;
    }

    private McpStatelessServerFeatures.SyncToolSpecification createDemoToolSpec(JacksonMcpJsonMapper mapper) throws IOException {
        // 1. Define the tool metadata and JSON input schema
        String jsonString = """
            {
            "type": "object",
            "properties": {
                "expression": { "type": "string", "description": "Math expression to evaluate in Smallworld magik style" }
            },
            "required": ["expression"]
            }
            """;
        McpSchema.JsonSchema jsonSchema = mapper.readValue(jsonString, McpSchema.JsonSchema.class);

        Tool tool = Tool.builder()
            .name("calculator")
            .description("Performs Smallworld magik style mathematical calculations")
            .inputSchema(jsonSchema)
            .build();

        // 2. Build the stateless SyncToolSpecification
        McpStatelessServerFeatures.SyncToolSpecification toolSpec =
            McpStatelessServerFeatures.SyncToolSpecification.builder()
                .tool(tool)
                .callHandler((exchange, request) -> {
                    // Access arguments via request.arguments()
                    String expression = (String) request.arguments().get("expression");
                    // Tool implementation
                    String result = "????";
                    return CallToolResult.builder()
                        .content(List.of(new McpSchema.TextContent("Result: " + result)))
                        .build();
                    })
                .build();

        return toolSpec;
    }



    public synchronized int port() {
        if (server == null) {
            throw new IllegalStateException("MCP server is not running");
        }
        return connector.getLocalPort();
    }

    public synchronized void stop() throws Exception {
        if (server != null) {
            server.stop();
            server = null;
            connector = null;
        }
        if (mcp != null) {
            mcp.close();
            mcp = null;
        }
    }
}
