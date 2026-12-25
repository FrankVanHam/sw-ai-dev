package com.fvh.sw.mcp;

import com.fvh.sw.mcp.engine.LocalMcpServer;
import com.gesmallworld.magik.commons.interop.annotations.ExemplarInstance;
import com.gesmallworld.magik.commons.interop.annotations.MagikDocumentation;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.MagikPragma;
import com.gesmallworld.magik.commons.interop.annotations.MagikPragma.ClassifyLevel;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import com.gesmallworld.magik.interop.MagikInteropUtils;
import java.io.IOException;

@MagikExemplar(@Name(value = "mcp_server", pkg = "user"))
@MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
@MagikDocumentation(documentation = "Controls the loopback MCP server and its Magik request bridge.")
public class McpServerExemplar {
    private final LocalMcpServer server;

    private McpServerExemplar(int port) {
        server = new LocalMcpServer(port);
    }

    @ExemplarInstance
    public static McpServerExemplar initialiseExemplar() {
        return new McpServerExemplar(0);
    }

    @MagikMethod("new()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Creates a server for PORT; zero selects an available port.")
    public static McpServerExemplar create(Object self, Object port) {
        return new McpServerExemplar(MagikInteropUtils.fromMagikInteger(port));
    }

    @MagikMethod("start_bridge()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Starts the authenticated loopback bridge listener.")
    public final void startBridge() throws IOException {
        server.startBridge();
    }

    @MagikMethod("accept_bridge_request()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Waits for the next non-expired queued bridge request. "
            + "Requests execute serially; respond after execution even when the caller has timed out. "
            + "Returns request JSON, or unset when the bridge stops.")
    public final Object acceptBridgeRequest() throws IOException {
        String request = server.acceptBridgeRequest();
        return request == null ? null : MagikInteropUtils.toMagikString(request);
    }

    @MagikMethod("respond_bridge_request()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Returns a JSON response for a correlated bridge request.")
    public final Object respondBridgeRequest(Object requestId, Object responseJson) throws IOException {
        boolean sent = server.respondToBridgeRequest(
                MagikInteropUtils.fromMagikString(requestId),
                MagikInteropUtils.fromMagikString(responseJson));
        return MagikInteropUtils.toMagikBoolean(sent);
    }

    @MagikMethod("register_tool()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Registers a Magik tool definition with the MCP server.")
    public final void registerTool(
            Object id, Object name, Object description, Object inputSchemaJson, Object timeoutSeconds)
            throws IOException {
        server.registerTool(
                MagikInteropUtils.fromMagikString(id),
                MagikInteropUtils.fromMagikString(name),
                MagikInteropUtils.fromMagikString(description),
                MagikInteropUtils.fromMagikString(inputSchemaJson),
                MagikInteropUtils.fromMagikInteger(timeoutSeconds));
    }

    /**
     * Replaces the metadata of an existing tool while preserving its ID and name.
     *
     * @param id Magik string containing the registered tool ID
     * @param name Magik string containing the unchanged MCP tool name
     * @param description Magik string describing the tool
     * @param inputSchemaJson Magik string containing the input JSON schema
     * @param timeoutSeconds Magik integer timeout from 1 to 86400 seconds
     * @throws IllegalArgumentException if conversion or registration validation fails
     * @throws IOException if the replacement schema cannot be parsed
     */
    @MagikMethod("replace_tool()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Replaces tool ID's metadata. NAME must remain unchanged; DESCRIPTION, "
            + "INPUT_SCHEMA_JSON and TIMEOUT_SECONDS define the replacement. Returns no value. "
            + "Invalid definitions raise a Java error.")
    public final void replaceTool(
            Object id, Object name, Object description, Object inputSchemaJson, Object timeoutSeconds)
            throws IOException {
        server.replaceTool(
                MagikInteropUtils.fromMagikString(id),
                MagikInteropUtils.fromMagikString(name),
                MagikInteropUtils.fromMagikString(description),
                MagikInteropUtils.fromMagikString(inputSchemaJson),
                MagikInteropUtils.fromMagikInteger(timeoutSeconds));
    }

    @MagikMethod("remove_tool()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Removes a registered MCP tool by its unique ID.")
    public final void removeTool(Object id) {
        server.removeTool(MagikInteropUtils.fromMagikString(id));
    }

    @MagikMethod("start()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Starts the server. An already running server raises an error.")
    public final void start() throws Exception {
        server.start();
    }

    @MagikMethod("port()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Returns the bound port of the running server.")
    public final Object port() {
        return MagikInteropUtils.toMagikInteger(server.port());
    }

    @MagikMethod("stop()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Stops the server. Stopping an already stopped server has no effect.")
    public final void stop() throws Exception {
        server.stop();
    }
}
