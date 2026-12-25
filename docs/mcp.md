# Smallworld MCP server

`sw_mcp` hosts the MCP Java SDK 1.1.5 stateless Streamable HTTP server inside
the Smallworld JVM. Synchronous Java tool handlers forward requests over an
authenticated, loopback-only TCP bridge. A Magik listener thread accepts each
request and executes its registered pure-Magik tool executor.

The Magik registry supports runtime tool additions and removals. These changes
are visible through `tools/list`; the server does not send MCP
`tools/list_changed` notifications. Bridge framing, payload limits, lifecycle,
timeouts, and the three built-in tool contracts are specified in
[mcp-server-next-steps.md](mcp-server-next-steps.md).

## Build and load

Use Java 17 and Maven. The build requires the local Smallworld 5.3.6.1-80
`sw.magik.local:commons` and `sw.magik.local:interop` Maven artifacts; see the
[Markdown build instructions](markdown.md#building-the-java-product) for their
installation. Use artifacts matching the target Smallworld installation and
adjust the versions in the POM if necessary.

From the repository root:

```powershell
mvn -f sw_ai_dev_prd\modules\sw_mcp\java\server\pom.xml clean verify
```

Build from the parent POM so Maven builds the engine before the interoperability
bundle. The `package` phase copies both bundles to `sw_ai_dev_prd\libs`:

- `mcp-1.0-SNAPSHOT.jar` (`com.fvh.sw.mcp`) contains the Magik-facing Java
  exemplar. This is the only bundle named in `requires_java`.
- `mcp-engine-1.0-SNAPSHOT.jar` (`com.fvh.sw.mcp.engine`) exports the Java
  server API and embeds the SDK, Jetty and their runtime dependencies. It has
  no Magik activator, so the Magik class scan does not see the dependencies'
  `module-info.class` descriptors.

Deploy both bundles together. `copy-dependencies` places separate copies in
`engine\target\dependency`, outside Smallworld's bundle scan. Do not deploy
those copies to product `libs`: Smallworld tries to start standalone SLF4J,
which requires the `osgi.serviceloader.processor` extender. Smallworld supplies
`commons` and `interop` at runtime, so both use Maven's `provided` scope.

Register the product using the installation's normal setup and load the module:

```magik
smallworld_product.add_product("C:\path\to\sw_ai_dev_prd")
$
sw_module_manager.load_module(:sw_mcp)
$
```

## Start and stop

Retain the server instance so it can be stopped before unloading the module or
ending the session. The HTTP port may be fixed or selected dynamically:

```magik
_global mcp_server_instance << user:magik_mcp_server.new(0)
$
mcp_server_instance.start()
$
write(mcp_server_instance.port())
$
# When finished:
mcp_server_instance.stop()
$
```

`new(0)` requests an available HTTP port; `port()` returns the actual HTTP
port after startup. `start()` also starts the separate ephemeral TCP bridge
and registers the built-in tools. `stop()` shuts down both servers and the
Magik listener. Stop every running instance explicitly before unloading the
module or ending the session.

The built-in MCP tools are:

- `magik_remove_exemplar`
- `magik_load_product_or_modules`
- `magik_run_unit_tests`

Use `magik_mcp_server.register_tool(tool)` and
`magik_mcp_server.remove_tool(tool_id)` to change the active registry. The Java
MCP server is updated at runtime; clients can rediscover the current tools with
`tools/list`.

## Connect VS Code

Configure an HTTP server in VS Code's `.vscode/mcp.json` using the HTTP port
printed by `port()`:

```json
{
  "servers": {
    "smallworld": {
      "type": "http",
      "url": "http://127.0.0.1:8765/mcp"
    }
  }
}
```

Start the Smallworld server first, then start the server connection in VS Code.
See the [VS Code MCP configuration reference](https://code.visualstudio.com/docs/agents/reference/mcp-configuration).

## Security

Both listeners bind only to IPv4 loopback. The MCP HTTP endpoint accepts only
local Host headers and rejects nonblank Origin headers, but does not authenticate
callers: other local processes can access it. The internal TCP bridge also uses
a fresh random capability token per server instance, so an unauthenticated local
process cannot submit bridge requests merely by discovering its ephemeral port.
The token remains inside the Java bridge and is not exposed as an MCP tool or
Magik-facing value.

The token is not a strong boundary against a hostile process running as the same
user that can inspect the Smallworld JVM or its memory. Do not forward either
port to other machines or expose privileged operations without an appropriate
authorization design.

## Validation

`mvn clean verify` builds both bundles and runs the Java bridge protocol tests
and the Apache Felix bundle integration test, including tool discovery, dynamic
registration/removal, a bridged tool call, and shutdown. These tests do not run
the Smallworld activator or execute Magik.

After replacing the bundles, restart Smallworld and check
`osgi_bundle_manager.all_bundles()` for both symbolic names if loading fails.
In a compatible Smallworld session, load `sw_mcp_test` and run its MUnit tests
with the installation's normal runner. Magik module loading, MUnit execution,
and VS Code connectivity require a live Smallworld session.
