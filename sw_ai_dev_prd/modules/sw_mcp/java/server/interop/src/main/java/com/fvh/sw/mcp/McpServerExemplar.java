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

@MagikExemplar(@Name(value = "mcp_server", pkg = "user"))
@MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
@MagikDocumentation(documentation = "Controls a loopback-only MCP example server.")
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
