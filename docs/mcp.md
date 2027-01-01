# Smallworld MCP server

`mcp` hosts the MCP Java SDK 1.1.5 stateless Streamable HTTP server inside
the Smallworld JVM. Synchronous Java tool handlers forward requests over an
authenticated, loopback-only TCP bridge. A Magik listener thread accepts each
request and executes its registered pure-Magik tool executor.

A typical way to start the server is:
```
_package user
$

smallworld_product.add_product("D:\munit-5.3.0")
$
smallworld_product.add_product("D:\SW5361\core\sw_core\modules\sw_dev_tools")
$
smallworld_product.add_product("C:\Users\frnkv\Documents\GitHub\sw-ai-dev\ai_dev_prd")
$
sw_module_manager.load_module("mcp")
$
_global s << magik_mcp_server.new(8000)
$
s.start()
$
```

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

## Tools
The MCP server exposes five tools that let developers work on Smallworld
Magik directly in a running session:

### magik_load_product_or_modules
`magik_load_product_or_modules` Load or reloads product and modules. If the product 
is not loaded yet it first attempts to add it by name from the Magik (Smallworld)
registry. If the registry does not provide it, the product is added from the
optional `product_directory` argument, whose `product.def` must define
`product_name`. The directory is ignored for products that are already loaded.
Any errors will be report to the VS Code so it can iterate on the Magik code until 
it loads correctly.

### magik_remove_exemplar
`magik_remove_exemplar` removes apackage-qualified exemplar. This is typical required
when the agent makes a patch adding a slot to an exemplar and it required a redefinition of the exemplar.

### magik_run_unit_tests
`magik_run_unit_tests` loads and executesan MUnit test module and returns its 
XML report. It accepts the same optional `product_directory` argument as
`magik_load_product_or_modules`.

### magik_evaluate
`magik_evaluate` executes the Magik source in its `code` argument and returns
what the code writes to `!output!`. Separate top-level chunks with a line
containing only `$`; each chunk is run with `magik_text.unsafe_evaluate()` and
starts in the `user` package. Wrap multiple statements in
`_block ... _endblock`.

This tool allows arbitrary code execution in the session, and the HTTP
endpoint does not authenticate callers (see [Security](#security)).

### magik_class_browser

`magik_class_browser` searches loaded, discoverable exemplars and their
methods. Its optional arguments are:

| Argument | Default | Meaning |
|---|---|---|
| `exemplar_name` | `"*"` | Case-insensitive full-name glob. Use `package:exemplar` to match a qualified name, or an unqualified exemplar name. |
| `method_name` | `"*"` | Case-insensitive full-selector glob, including punctuation such as `()`. |
| `local_only` | `true` | If false, include effective inherited methods, excluding overridden ancestor definitions. |
| `include_comments` | `false` | Include available public exemplar and method comments. |
| `max_results` | `100` | Maximum number of matching methods, from 1 to 1000. |

Globs support `*` and `?`; other characters are literal. The result is a JSON
object with `methods` and `truncated` fields. Each method includes `exemplar`,
`method`, `defined_on`, `module`, `private`, `classification`, and `arguments`.
When comments are requested, records also include `exemplar_comment` and
`comment`. Unavailable text metadata is empty; an unknown defining exemplar is
`null`, and an unmappable module is `unmapped`. Comments obtained from the
method finder can be unavailable, and method-comment line breaks are flattened.
Without comments, classification comes from runtime metadata only; with
comments enabled, the collector can also consult the method finder.

The limit applies to methods, not exemplars. `truncated` is true only when an
additional match was found. Results follow runtime discovery order, which is
not stable; there is no paging. Narrow patterns are recommended: finding no
matches or establishing that a result is complete can still scan the loaded
image, and comment lookups may be slow. A timeout does not cancel a running
search. Discovery traverses the `sw` package and its children and deduplicates
exemplar aliases, so anonymous, unloaded, unreachable, and alternative alias
names may be absent. Generated/internal prefixes and shared variables and
constants are excluded, as in the OKF method generator.

Together, these tools let MCP-capable development agents update structural definitions, activate source
changes, and verify behavior without leaving the live Smallworld environment.

The Magik registry supports runtime tool additions and removals. These changes
are visible through `tools/list`; the server does not send MCP
`tools/list_changed` notifications.

## Agent discovery

The MCP initialization response includes server instructions describing its
scope: development operations inside a running Smallworld Magik session, not
source-file editing. The instructions also explain live-session side effects,
XML test reports, error tracebacks, and non-cancelling timeouts.

`tools/list` supplies each tool's usage description and input schema. Built-in
descriptions explain when to use the tool, its output, and its effects on the
running session. A completed test-tool call can still report failing tests in
its XML; agents must inspect that report.

## Tool failures

Errors reaching the shared Magik dispatcher are returned as MCP tool results
with `isError: true` and one text content item containing the condition report
and a `Traceback:` section. A local condition handler captures the stack before
unwinding, so it includes the original tool failure frames. Stack argument
values are omitted; condition reports can still contain operation-specific
data. Successful results retain their existing text or JSON encoding.

The product/module loading tool also treats a false return from Module Manager
as a failure rather than reporting success. Errors handled entirely inside
another operation are not automatically captured by the dispatcher. Ordinary
console output is not forwarded.

## Concurrent calls and timeouts

A dedicated Java receiver accepts and authenticates bridge requests while Magik
is busy. Valid requests enter a FIFO queue of **32 waiting requests**, excluding
the single dispatched request. Magik still executes tools serially; increasing
client concurrency does not make Magik operations run in parallel. FIFO order
is the order in which the receiver validates requests, not their HTTP arrival
order.

When the queue is full, the new call returns an MCP tool result with
`isError: true` and text
`Server busy: Magik request queue is full (32 waiting requests)`.

The registered tool timeout is one total budget covering bridge connection,
request/response I/O, queue waiting and execution. Expired queued requests are
removed and never dispatched, freeing their queue slots. A request already
dispatched to Magik is **not cancelled**: its caller receives a timeout error,
its eventual response is discarded, and the next request waits until that
execution finishes. A timeout alone therefore does not make it safe to retry
a state-changing tool.

Stopping closes queued and active bridge connections, wakes waiting consumers,
and stops the Java receiver and deadline worker. Restart creates an isolated
queue and a fresh token. Stop also does not cancel Magik code already dispatched;
let that code finish before restarting if it could conflict with new operations.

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
port after startup. Built-in tool files register their definitions when the
module loads. `start()` starts the separate ephemeral TCP bridge and exposes
the registry's current tools. `stop()` shuts down both servers and the
Magik listener. Stop every running instance explicitly before unloading the
module or ending the session.

The built-in MCP tools are:

- `magik_remove_exemplar`
- `magik_load_product_or_modules`
- `magik_run_unit_tests`
- `magik_evaluate`
- `magik_class_browser`

Use `magik_mcp_server.register_tool(tool)` and
`magik_mcp_server.remove_tool(tool_id)` to change the active registry. The Java
MCP server is updated at runtime; clients can rediscover the current tools with
`tools/list`.

## Adding a tool

Each built-in has its own file and exemplar under
`ai_dev_prd/modules/mcp/source/tools/`. There is no central tool dispatcher
or built-in registration list.

1. Define an exemplar in the `user` package with `execute(arguments)`.
   It receives the decoded argument object and returns a string or another
   JSON-compatible result. Errors propagate to the common MCP error handler.
2. Define `definition()` to return a `magik_mcp_tool` containing its stable ID,
   MCP name, description, JSON input schema, timeout in seconds, and `_self`
   as the executor.
3. End the file with a registration chunk:

   ```magik
   mcp_tool_registry.register(my_tool.definition(), _true)
   $
   ```

4. Add the file name without its extension to `source/tools/load_list.txt`.
   Load dependencies before their consumers; the test-running tool reuses
   `mcp_load_product_tool.execute()` for product and module loading.

The registry is loaded before the tool files. Registration also updates an
already running MCP server, so tool files in other modules can register with
the same registry when their modules load. Those modules must require `mcp`.

`register(tool)` remains strict: duplicate IDs or MCP names are errors.
The explicit second argument `_true` allows registration or replacement of
the same ID and MCP name, so reloading a built-in file refreshes its definition.
Replacing a tool cannot rename it or take another tool's name. Executors must
implement `execute(arguments)`. When the server is active, Java validates the
replacement specification before updating it, and the Magik registry commits
the replacement only after that succeeds. Replacement does not cancel an
execution already in progress.

After upgrading from the former selector-based executor model, restart
Smallworld and load the rebuilt bundles and module in a fresh session; existing
registry instances may still contain selector executors and the old slot layout.

Start the Smallworld server first, then start the server connection in VS Code.
See the [VS Code MCP configuration reference](https://code.visualstudio.com/docs/agents/reference/mcp-configuration).

## Tool logs

Each server session writes a separate timestamped file per dispatched tool in
`FVH_MCP_LOG_DIR`, or in the Smallworld temporary directory when the variable
is unset or empty. The directory is created if needed. Subsequent calls to
the same tool append to that session's file; restarting the server creates
new files.

Logs are UTF-8 JSON Lines. Each timestamped request record contains the
arguments and a bridge request ID; the corresponding response record contains
the same ID, success status, and returned text, including tool errors. Requests
are written before execution, so a hanging call can have no response record.
Concurrent writes are synchronized. Calls rejected or expired before Magik
dispatch, including bridge-level timeouts, are not logged there; a dispatched
call that times out may still produce its eventual response record.

Logging is mandatory: a request-log failure prevents execution, and a
response-log failure returns an error even if the tool already ran. Logs can
contain sensitive arguments, results, and error reports. Protect the directory,
manage its retention, and do not send secrets to tools.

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

`mvn clean verify` builds both bundles and runs the Java bridge protocol and queue tests
and the Apache Felix bundle integration test, including tool discovery, dynamic
registration/removal, validated replacement, a bridged tool call, and shutdown.
Queue tests cover the 32-waiter limit, explicit overload errors, queued expiry,
the shared timeout budget, serial dispatch after a running timeout, and restart
isolation. These tests do not run
the Smallworld activator or execute Magik.

After replacing the bundles, restart Smallworld and check
`osgi_bundle_manager.all_bundles()` for both symbolic names if loading fails.
In a compatible Smallworld session, load `mcp_test` and run its MUnit tests
with the installation's normal runner. Its tests cover built-in self-registration,
executor-object dispatch, and strict versus explicit replacement registration.
Magik module loading, MUnit execution,
and VS Code connectivity require a live Smallworld session.
