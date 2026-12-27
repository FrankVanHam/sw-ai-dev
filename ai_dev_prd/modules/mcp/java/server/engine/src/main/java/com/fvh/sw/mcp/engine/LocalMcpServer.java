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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.eclipse.jetty.ee10.servlet.ServletContextHandler;
import org.eclipse.jetty.ee10.servlet.ServletHolder;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import tools.jackson.databind.json.JsonMapper;

/**
 * Hosts a stateless MCP endpoint on loopback and forwards registered tool calls
 * to a Magik listener through a local bridge.
 *
 * <p>Start the bridge before starting the MCP endpoint, and arrange for a
 * listener to accept and answer bridge requests. Registrations can be changed
 * while the endpoint is running. Stopping the server also stops the bridge and
 * clears the registrations.
 */
public final class LocalMcpServer {
    private static final String ENDPOINT = "/mcp";
    private final int requestedPort;
    private final MagikBridge bridge = new MagikBridge();
    private final Map<String, ToolRegistration> toolsById = new LinkedHashMap<>();
    private Server server;
    private ServerConnector connector;
    private McpStatelessSyncServer mcp;

    /**
     * Creates a server configured to listen on the specified loopback port.
     *
     * @param port HTTP port from 0 to 65535; 0 selects an available port
     * @throws IllegalArgumentException if the port is outside the valid range
     */
    public LocalMcpServer(int port) {
        if (port < 0 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 0 and 65535");
        }
        requestedPort = port;
    }

    /**
     * Starts the bridge on an ephemeral loopback port.
     *
     * @throws IllegalStateException if the MCP server or bridge is already running
     * @throws IOException if the bridge socket cannot be opened or bound
     */
    public synchronized void startBridge() throws IOException {
        if (server != null) {
            throw new IllegalStateException("MCP server is already running");
        }
        bridge.start();
    }

    /**
     * Waits for the next non-expired authenticated request in the bridge queue.
     * Requests are dispatched serially and each must receive a response,
     * including after a caller timeout.
     *
     * @return the request JSON, including its correlation ID and capability
     *     token, or {@code null} if the bridge has stopped
     * @throws IOException if the bridge receiver fails or waiting is interrupted
     */
    public String acceptBridgeRequest() throws IOException {
        return bridge.acceptRequest();
    }

    /**
     * Sends a JSON response to a previously accepted bridge request.
     *
     * @param requestId correlation ID of the accepted request
     * @param responseJson response JSON object whose {@code id} matches
     *     {@code requestId}; tool calls expect Boolean {@code success} and
     *     string {@code text} fields
     * @return {@code true} if the response was written; {@code false} if the
     *     request is unknown, has timed out, or its connection was closed
     * @throws NullPointerException if either argument is {@code null}
     * @throws IllegalArgumentException if the response ID does not match
     * @throws IOException if the JSON is invalid or writing the response fails
     */
    public boolean respondToBridgeRequest(String requestId, String responseJson) throws IOException {
        return bridge.respond(requestId, responseJson);
    }

    /**
     * Registers a tool for discovery and dispatch, including on a running server.
     *
     * @param id non-blank internal ID sent to the Magik listener
     * @param name non-blank MCP tool name
     * @param description non-null description presented to MCP clients
     * @param inputSchemaJson non-null JSON schema for tool arguments; parsed
     *     when the running server adds the tool or when the server starts
     * @param timeoutSeconds total bridge timeout in seconds, including queueing
     *     and execution, between 1 and 86400 inclusive; a timeout does not cancel
     *     execution already dispatched to Magik
     * @throws NullPointerException if a string argument is {@code null}
     * @throws IllegalArgumentException if an ID or name is blank or duplicated,
     *     or the timeout is outside the valid range
     * @throws IOException if the schema cannot be parsed when adding a running tool
     */
    public synchronized void registerTool(
            String id, String name, String description, String inputSchemaJson, int timeoutSeconds)
            throws IOException {
        ToolRegistration registration = createRegistration(id, name, description, inputSchemaJson, timeoutSeconds);
        if (toolsById.containsKey(registration.id())) {
            throw new IllegalArgumentException("Duplicate tool ID: " + registration.id());
        }
        if (toolsById.values().stream().anyMatch(tool -> tool.name().equals(registration.name()))) {
            throw new IllegalArgumentException("Duplicate tool name: " + registration.name());
        }

        if (mcp != null) {
            mcp.addTool(createToolSpecification(registration));
        }
        toolsById.put(registration.id(), registration);
    }

    /**
     * Replaces an existing tool definition without changing its ID or MCP name.
     * The new specification is built before updating the running server or registry.
     *
     * @param id non-blank internal ID of an existing tool
     * @param name unchanged MCP name of the existing tool
     * @param description non-null description presented to MCP clients
     * @param inputSchemaJson non-null JSON schema for tool arguments
     * @param timeoutSeconds total bridge timeout, including queueing and execution,
     *     from 1 to 86400 seconds
     * @throws NullPointerException if a string argument is {@code null}
     * @throws IllegalArgumentException if the ID is unknown, the name changes,
     *     or a registration field is invalid
     * @throws IOException if the replacement schema cannot be parsed
     */
    public synchronized void replaceTool(
            String id, String name, String description, String inputSchemaJson, int timeoutSeconds)
            throws IOException {
        ToolRegistration registration = createRegistration(id, name, description, inputSchemaJson, timeoutSeconds);
        ToolRegistration previous = toolsById.get(registration.id());
        if (previous == null) {
            throw new IllegalArgumentException("Unknown tool ID: " + registration.id());
        }
        if (!previous.name().equals(registration.name())) {
            throw new IllegalArgumentException("Replacing a tool must preserve its MCP name");
        }
        var specification = createToolSpecification(registration);
        if (mcp != null) {
            mcp.addTool(specification);
        }
        toolsById.put(registration.id(), registration);
    }

    /** Validates registration fields shared by initial registration and replacement. */
    private static ToolRegistration createRegistration(
            String id, String name, String description, String inputSchemaJson, int timeoutSeconds) {
        ToolRegistration registration = new ToolRegistration(
                requireText(id, "Tool ID"),
                requireText(name, "Tool name"),
                Objects.requireNonNull(description, "Tool description"),
                Objects.requireNonNull(inputSchemaJson, "Tool input schema"),
                timeoutSeconds);
        if (timeoutSeconds < 1 || timeoutSeconds > 86400) {
            throw new IllegalArgumentException("Tool timeout must be between 1 and 86400 seconds");
        }
        return registration;
    }

    /**
     * Removes a registered tool, also removing it from a running MCP server.
     *
     * @param id internal ID of the tool to remove
     * @throws IllegalArgumentException if no tool is registered with the ID
     */
    public synchronized void removeTool(String id) {
        ToolRegistration registration = toolsById.remove(id);
        if (registration == null) {
            throw new IllegalArgumentException("Unknown tool ID: " + id);
        }
        if (mcp != null) {
            mcp.removeTool(registration.name());
        }
    }

    /**
     * Starts the loopback MCP endpoint using the current tool registrations.
     * The bridge must already be running. A startup failure triggers cleanup,
     * including stopping the bridge and clearing registrations.
     *
     * @throws IllegalStateException if the endpoint is already running or the
     *     bridge has not been started
     * @throws Exception if the endpoint or a registered tool cannot be initialized
     */
    public synchronized void start() throws Exception {
        if (server != null) {
            throw new IllegalStateException("MCP server is already running");
        }
        if (!bridge.isRunning()) {
            throw new IllegalStateException("Magik bridge must be started before the MCP server");
        }

        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        try {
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

    /** Configures the loopback HTTP server and MCP servlet. */
    private void createServerAndContext(HttpServletStatelessServerTransport transport) {
        server = new Server();
        server.setStopAtShutdown(true);
        connector = new ServerConnector(server);
        connector.setHost("127.0.0.1");
        connector.setPort(requestedPort);
        server.addConnector(connector);

        ServletContextHandler context = new ServletContextHandler(ServletContextHandler.NO_SESSIONS);
        context.setContextPath("/");
        context.addServlet(new ServletHolder(transport), ENDPOINT);
        server.setHandler(context);
    }

    /** Creates the stateless transport with loopback host validation. */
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

    /** Creates the MCP server and adds the current tool registrations. */
    private McpStatelessSyncServer createMcpServer(
            HttpServletStatelessServerTransport transport, JacksonMcpJsonMapper mapper) throws IOException {
        McpStatelessSyncServer syncServer = McpServer.sync(transport)
                .jsonMapper(mapper)
                .jsonSchemaValidator(new DefaultJsonSchemaValidator(mapper.getJsonMapper()))
                .serverInfo("sw-mcp-server", "1.0.0")
                .instructions("Provides development operations inside a running GE Smallworld Magik session. "
                        + "Use these tools to load or reload registered products and modules, remove exemplars "
                        + "before structural redefinition, and execute MUnit tests. These operations affect "
                        + "the live session; they do not edit source files. Module loading can execute code "
                        + "and change session state. Tool failures return condition reports and tracebacks; "
                        + "test execution returns XML. Inspect the XML for test failures even when the tool "
                        + "call succeeds. Tools execute serially, with room for 32 waiting requests; "
                        + "a full queue returns a server-busy tool error. Each tool's timeout includes "
                        + "queue waiting and execution. Expired queued requests are not dispatched. "
                        + "A tool timeout does not cancel an operation already executing in Magik.")
                .capabilities(ServerCapabilities.builder().tools(false).build())
                .build();

        for (ToolRegistration registration : new ArrayList<>(toolsById.values())) {
            syncServer.addTool(createToolSpecification(registration));
        }
        return syncServer;
    }

    /** Converts a registration into an MCP tool and its bridge call handler. */
    private McpStatelessServerFeatures.SyncToolSpecification createToolSpecification(
            ToolRegistration registration) throws IOException {
        var mapper = JsonMapper.shared();
        McpSchema.JsonSchema jsonSchema =
                mapper.readValue(registration.inputSchemaJson(), McpSchema.JsonSchema.class);
        Tool tool = Tool.builder()
                .name(registration.name())
                .description(registration.description())
                .inputSchema(jsonSchema)
                .build();

        return McpStatelessServerFeatures.SyncToolSpecification.builder()
                .tool(tool)
                .callHandler((exchange, request) -> callMagikTool(registration, request.arguments()))
                .build();
    }

    /** Forwards a tool call and maps its response or bridge failure to MCP. */
    private CallToolResult callMagikTool(ToolRegistration tool, Map<String, Object> arguments) {
        try {
            MagikBridge.Response response = bridge.call(tool.id(), arguments, tool.timeoutSeconds());
            return CallToolResult.builder()
                    .addTextContent(response.text())
                    .isError(!response.success())
                    .build();
        } catch (MagikBridge.BridgeTimeoutException timeout) {
            return toolError("Timed out after " + tool.timeoutSeconds() + " seconds");
        } catch (IOException failure) {
            return toolError("Magik bridge request failed: " + failure.getMessage());
        }
    }

    /** Creates an MCP tool result containing an error message. */
    private static CallToolResult toolError(String message) {
        return CallToolResult.builder().addTextContent(message).isError(true).build();
    }

    /** Requires a non-null, non-blank string. */
    private static String requireText(String value, String label) {
        Objects.requireNonNull(value, label);
        if (value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
        return value;
    }

    /**
     * Returns the actual HTTP port assigned to the running MCP endpoint.
     *
     * @return the loopback HTTP port
     * @throws IllegalStateException if the MCP server is not running
     */
    public synchronized int port() {
        if (server == null) {
            throw new IllegalStateException("MCP server is not running");
        }
        return connector.getLocalPort();
    }

    /**
     * Stops the MCP endpoint and bridge and clears all tool registrations.
     * Cleanup is attempted for each component even if an earlier step fails.
     *
     * @throws Exception if stopping or closing a component fails; additional
     *     cleanup failures are attached as suppressed exceptions
     */
    public synchronized void stop() throws Exception {
        Exception failure = null;
        if (server != null) {
            try {
                server.stop();
            } catch (Exception stopFailure) {
                failure = stopFailure;
            } finally {
                server = null;
                connector = null;
            }
        }
        if (mcp != null) {
            try {
                mcp.close();
            } catch (RuntimeException closeFailure) {
                if (failure == null) {
                    failure = new Exception("Failed to close MCP server", closeFailure);
                } else {
                    failure.addSuppressed(closeFailure);
                }
            } finally {
                mcp = null;
            }
        }
        try {
            bridge.stop();
        } catch (IOException bridgeFailure) {
            if (failure == null) {
                failure = bridgeFailure;
            } else {
                failure.addSuppressed(bridgeFailure);
            }
        } finally {
            toolsById.clear();
        }
        if (failure != null) {
            throw failure;
        }
    }

    /** Stores the metadata and timeout used to expose and dispatch a tool. */
    private record ToolRegistration(
            String id, String name, String description, String inputSchemaJson, int timeoutSeconds) {}
}
