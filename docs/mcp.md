# Smallworld MCP server scaffold

`sw_mcp` starts an embedded Java server inside the Smallworld JVM. It uses
the MCP Java SDK 1.1.5 legacy server API, stateless Streamable HTTP and
synchronous Java handlers, with embedded Jetty rather than Spring Boot.
The server supports tools only. The `calculator` example accepts an `expression`
string but returns a placeholder rather than evaluating it.

This is not yet a general bridge for registering or executing Magik tool
callbacks. The example handler is Java-only; a supported, thread-safe
way to call Magik from request handlers still needs to be designed and verified.
The example tool exposes no application data.

## Build and load

Use Java 17 and Maven. The build requires the local Smallworld 5.3.6.1-80
`sw.magik.local:commons` and `sw.magik.local:interop` Maven artifacts; see the
[Markdown build instructions](markdown.md#building-the-java-product) for their
installation. Use artifacts matching the target Smallworld installation and
adjust the versions in the POM if necessary.

From the repository root:

```powershell
mvn -f sw_ai_dev_prd\modules\sw_mcp\java\server\pom.xml verify
```

Build from the parent POM so Maven builds the engine before the interoperability
bundle. The `package` phase copies both bundles to `sw_ai_dev_prd\libs`:

- `mcp-1.0-SNAPSHOT.jar` (`com.fvh.sw.mcp`) contains only the Magik exemplar.
  This is the only bundle named in `requires_java`.
- `mcp-engine-1.0-SNAPSHOT.jar` (`com.fvh.sw.mcp.engine`) exports the Java
  server API and embeds the SDK, Jetty and their runtime dependencies. It has
  no Magik activator, so the Magik class scan does not see the dependencies'
  `module-info.class` descriptors.

Deploy both bundles together. `copy-dependencies` places separate copies in
`engine\target\dependency`, outside Smallworld's bundle scan.
Do not deploy those copies to product `libs`: Smallworld tries to start standalone
SLF4J, which requires the `osgi.serviceloader.processor` extender. Smallworld supplies
`commons` and `interop` at runtime, so both use Maven's `provided` scope.

Register the product using the installation's normal setup and load the module, for example:

```magik
smallworld_product.add_product("C:\path\to\sw_ai_dev_prd")
$
sw_module_manager.load_module(:sw_mcp)
$
```

## Start and stop

Retain the server instance so that it can be stopped before unloading the
module or ending the session. Choose an available port:

```magik
_global mcp_example << user:mcp_server.new(8765)
$
mcp_example.start()
$
write(mcp_example.port())
$
# When finished:
mcp_example.stop()
$
```

`new(0)` requests an available port; `port()` returns the actual port after
`start()`. `start()` on a running instance raises an error, and `stop()` on a
stopped instance has no effect. Java exceptions, including bind failures, are
reported to Magik as `java_error`. There is no automatic shutdown on module
unload; stop every running instance explicitly.

## Connect VS Code

For the fixed port in the example, configure an HTTP server in VS Code's
`.vscode/mcp.json`:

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
If using port zero, substitute the value returned by `port()` in the URL.
See the [VS Code MCP configuration reference](https://code.visualstudio.com/docs/agents/reference/mcp-configuration).

## Security

The server binds only to IPv4 loopback. Its MCP POST endpoint accepts only
local Host headers and rejects nonblank Origin headers.
These checks do **not** authenticate callers: other processes running locally
can access the endpoint. Do not expose confidential data or privileged
operations without an authorization design, and do not forward this port to
other machines. The client must be able to reach the same loopback interface.

## Validation

`mvn verify` resolves both product bundles in Apache Felix, checks the recursive
local class scan, and exercises startup, HTTP tool discovery and shutdown through
the Java wrapper. It does not run the Smallworld activator.

After replacing the bundles, restart Smallworld and check
`osgi_bundle_manager.all_bundles()` for both symbolic names if loading fails.
In a compatible
Smallworld session, load `sw_mcp_test` and run its MUnit test with the
installation's normal runner. VS Code connectivity also requires a live
Smallworld session.
