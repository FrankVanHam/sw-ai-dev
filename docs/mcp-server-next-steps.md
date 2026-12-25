Now the next phase in the Smallworld Magik-Java MCP implementation is to build a general bridge that supports AI Agent development in VS Code.

The complexity is that MCP tool requests arrive through the Java API, but they must execute in Magik. The current Magik-Java interoperability primarily permits communication initiated by Magik, so the bridge must establish a controlled request/response path from Java back into the live Magik session.

# Communication design

The bridge transport is TCP bound to `127.0.0.1`, using an ephemeral port:

* A listener thread in Smallworld Magik repeatedly invokes a blocking bridge
  accept operation and dispatches each request to the registered executor.
* Java MCP call handlers forward tool requests over the TCP connection.
* A dedicated Java receiver accepts and authenticates requests independently of
  Magik execution, placing them in a bounded FIFO queue.
* The Magik listener resolves the requested tool and executes its tool executor.
* The Magik listener returns the result over the same connection.

Use one TCP connection per tool call. Each request and response is a UTF-8 JSON
message preceded by a 4-byte, network-byte-order length prefix. The request
envelope contains `protocol_version`, request correlation ID `id`, tool ID
`tool_id`, JSON `arguments`, and a per-server random capability token `token`.
The response carries `id`, a Boolean `success`, and result/error text in `text`.
Reject frames larger than 8 MiB, malformed messages, unknown protocol versions,
and invalid tokens.
The token blocks unauthenticated local connections but is not a strong security
boundary against a hostile process running as the same user that can inspect
the Smallworld JVM or its memory.

The Java interop wrapper owns the listener socket, binds it only to loopback,
and validates the capability token before returning a request to the Magik
listener thread. Keep the ephemeral port and token inside the Java bridge; do
not expose the token through MCP. Execute Magik tool operations serially on the
listener thread; do not call Magik directly from Java MCP handler threads.
Direct Magik-Java callbacks can be considered only after a thread-safety proof
shows that they are reliable; they are not established by the current scaffold.

The application queue holds at most **32 waiting requests**, excluding the one
currently dispatched to Magik. FIFO order follows completed request validation.
A full queue rejects the new call immediately with `success: false` and text
`Server busy: Magik request queue is full (32 waiting requests)`; the MCP result
has `isError: true`. This queue, rather than only the operating system's TCP
backlog, buffers bursts while Magik executes a tool.

# Tool and executor model

A tool definition is created in Magik and contains:

* A JSON string or JSON-compatible representation of its input schema.
* A name that is clear and stable for AI agents.
* A description that helps an AI agent choose the tool.
* A timeout in seconds.
* A unique tool ID.

After creation, the tool definition is registered in a Magik registry together with a pure-Magik tool executor. The executor is responsible for executing the requested operation and returning the Magik result.
Each tool has its own source file and exemplar under `source/tools/`, owning
its metadata in `definition()` and its behavior in `execute(arguments)`.
The definition stores the executor object, not a selector on a central
operations exemplar. The file's final chunk registers the definition during
module loading, after the registry has loaded. New tools require only their
file and a load-list entry; no central dispatcher changes are needed.
String results are returned as MCP text unchanged; other JSON-compatible Magik
results are JSON-encoded as MCP text. A tool executor error is returned as an
explicit MCP tool error. The common dispatcher captures the traceback through
a local error handler before unwinding and appends it to the condition report
in the response text. Stack argument values are omitted. The handler passes
the condition onward to the local recovery clause, which returns
`success: false`; Java maps this to `isError: true` with one MCP text content item.
The product/module loading tool also raises an error when Module Manager
returns false instead of successfully loading a module.

The registry will support runtime add and remove operations. Duplicate tool IDs or names must be rejected. Registry changes do not send MCP `tools/list_changed` notifications; clients will rediscover tools through `tools/list`.
Registration is strict by default. Tool files explicitly use
`register(definition, _true)` to allow registration or replacement on reload,
preserving the existing ID and MCP name. Rejected replacements leave the
old registration intact. The running Java server validates the replacement
before the Magik registry commits it.

Wrap the `mcp_server` Java exemplar with a pure-Magik server object such as `magik_mcp_server`.

* `magik_mcp_server` starts `mcp_server`.
* It registers tool definitions and executors from the Magik registry.
* It starts the authenticated Java-backed bridge endpoint and the Magik
  listener thread. The Java wrapper keeps the ephemeral port and per-instance
  token private.
* Java exposes one MCP call handler for each registered tool.
* Stopping `magik_mcp_server` stops both the Java MCP server and Magik
  listener. The listener must also stop if startup fails, and must not be left
  running after the server is stopped.

Java enforces one total timeout per tool call, covering bridge connection,
request/response I/O, queue waiting, and execution. The budget is not reset when
Magik dequeues the request. Expired queued requests are removed, freeing their
slots, and are checked again before dispatch; they must never execute merely
because Magik later becomes available. Active expiration state must not depend
on the bounded history of recent timeout IDs.

When a call expires, Java returns a timeout result to the MCP caller and records
the request as timed out. An already dispatched operation may continue in the
Magik listener, but it must remain distinguishable from a successfully completed request.
Late responses to timed-out requests must not be reported as successful results.
The timeout does not imply cancellation of an operation already executing in
Magik. Keep a bounded record of recent timed-out request IDs.
Do not dispatch the next request until the preceding execution responds, even
when its caller has timed out. Stopping closes pending connections, wakes blocked
consumers, and stops the Java receiver and deadline worker. Restart isolates the
new queue and token from the old bridge generation; it does not cancel Magik code
that was already dispatched.

# Tools to create

Create the following tools together with the generic dynamic registration bridge:

* **Remove exemplar**
  * MCP tool name: `magik_remove_exemplar`; registry tool ID: `remove_exemplar`.
  * Removes a Magik exemplar before reloading a changed source file.
  * Input is the package and exemplar name as one qualified string in `package:exemplar` format, for example `user:example_exemplar`.
  * Executes `remove_exemplar(<exemplar name>)`.
  * Rejects unknown packages. During removal, binds `!current_package!`
    dynamically to the requested package within a `_block`, passing only the
    unqualified exemplar symbol and leaving the caller's package unchanged.
  * Timeout: 30 seconds.

* **Load product or modules**
  * MCP tool name: `magik_load_product_or_modules`; registry tool ID: `load_product_or_modules`.
  * Reloads changed products or modules and reports load errors.
  * Input fields are `product_name` and optional `module_names` (a list).
  * If the product is not loaded, load it.
  * If the product is loaded, reinitialise it to capture new modules.
  * If a module is not loaded, load it.
  * If a module is loaded, reload it and all of its direct required modules.
  * A forced module reload can use
    `sw_module_manager.load_module(:module_name, _unset, :force_reload?, _true)`.
  * Timeout: 120 seconds.

* **Run unit tests**
  * MCP tool name: `magik_run_unit_tests`; registry tool ID: `run_unit_tests`.
  * Runs tests for a test module in a product.
  * Input fields are `product_name` and `module_name`.
  * If the product is not loaded, load it.
  * If the product is loaded, reinitialise it to capture new modules.
  * If the module is not loaded, load it.
  * If the module is loaded, reload it and all of its direct required modules.
  * Use `xml_test_runner` so the result retains a structured XML representation.
  * Use `run_in_foreground()` so tests execute in the current Magik thread.
  * Return the raw XML as a single MCP text content item.
  * Timeout: 1800 seconds.

# Sources

* The MUnit sources are available at `G:\CopySource\EO_ACC\EO\third_party\OpenSmallworld\munit`, part of the workspace
* The OKF bundle for Magik sources is available at `.okf/magik-sources/`.
* Read '.github/copilot-instructions.md' for repository instructions.
* The Smallworld core sources are available in the `Z:\core` directory, part of the workspace

# Validation and runtime boundary

Implement the bridge and all three tools. Resolve minor implementation details
using existing repository conventions and the actual Smallworld APIs and
sources. Validate with the Java build/package checks and focused automated
tests that do not require a live Smallworld session. The Smallworld runtime is
not available for this work, so Magik runtime behavior, OSGi loading, and
end-to-end MCP-to-Magik execution must be reported as unverified rather than
claimed as tested.

The Java bundle build and tests are run with:

```powershell
mvn -f sw_ai_dev_prd\modules\sw_mcp\java\server\pom.xml clean verify
```

The MCP bridge unit and bundle integration tests passed. Magik source and
load-list changes were reviewed statically; MUnit execution and live
Smallworld/OSGi validation remain unverified because the runtime is unavailable.