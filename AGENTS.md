# AGENTS.md

## Repository purpose

This repository provides AI-development support for Smallworld Magik:

- Markdown parsing and rendering.
- A local MCP server and live-session tool bridge.
- OKF bundle creation and concept metadata.
- OKF datamodel, condition, and method generation.

## Repository structure

- `ai_dev_prd/`: Smallworld layered product.
- `ai_dev_prd/modules/`: production Magik modules.
- `ai_dev_prd/modules/*/source/`: Magik source; source load order is controlled
  by `source/load_list.txt` files.
- `ai_dev_prd/modules/*/java/`: Maven/OSGi Java projects.
- `ai_dev_prd/libs/`: deployed JARs.
- `ai_dev_prd/tests/modules/`: MUnit test modules.
- `docs/`: module and generator documentation.
- `.github/skills/`: Magik-specific agent skills.
- `.github/copilot-instructions.md`: repository knowledge-base rules.
- `.okf/`: generated knowledge metadata; ignored by Git.

Production modules: `markdown`, `mcp`, `okf`, and `okf_generator`.

## Required behavior

- Make Magik changes in `ai_dev_prd/modules/*/source/` and add every new source
  file to the module's `source/load_list.txt` or nested load list.
- Make Java changes in `ai_dev_prd/modules/*/java/*/src/main/java/`.
- Add or update focused MUnit tests under `ai_dev_prd/tests/modules/` for
  behavioral changes.
- Keep Java bundles and Magik module dependencies synchronized:
  `module.def`, `requires_java`, Java POMs, and deployed JARs.
- Preserve existing `_package`, `$`, package-qualified names, and load-order
  conventions unless the task explicitly changes them.
- Do not commit `target/`, `.class`, or generated `.okf/` content.
- Do not edit copied JARs in `ai_dev_prd/libs/`; edit Java or Magik source and
  rebuild.
- Validate the smallest relevant surface before widening validation.

## OKF knowledge

Consult `.okf/` before domain, schema, condition, or core Magik changes:

- `.okf/magik-sources/`: authoritative products, modules, exemplars, and methods.
- `.okf/magik-conditions/`: authoritative conditions and error codes.

Treat OKF metadata as authoritative if it conflicts with source comments or
assumptions. Do not silently replace it with conflicting behavior. Use existing
Magik conditions consistently; do not generalize specific failures to `:error`
when a specific condition exists.

Use the applicable skill under `.github/skills/` for Magik development,
conditions, MUnit, Java interop, reflection, data dictionaries, modules, or
message translation.

## Build and validation

Java targets Java 17. The POMs use Smallworld local artifacts
`sw.magik.local:commons` and `sw.magik.local:interop` version `5.3.6.1-80`.

Markdown:

```powershell
mvn -f ai_dev_prd\modules\markdown\java\markdown\pom.xml clean install
```

MCP:

```powershell
mvn -f ai_dev_prd\modules\mcp\java\server\pom.xml clean verify
```

The MCP build must run from the parent POM so the engine builds before the
interoperability bundle.

For Magik changes:

- Load the relevant product and module in a compatible Smallworld session.
- Load and run the smallest relevant test module:
  `markdown_test`, `mcp_test`, `okf_test`, or `okf_generator_test`.
- Use `load.magik` only for this checkout's machine-specific live-session setup;
  do not copy its absolute paths into source or tests.

Passing Java tests do not validate live Smallworld module loading or Java-to-
Magik interop.

Close Smallworld sessions that use rebuilt Java bundles before replacing and
reloading them.

## MCP constraints

- MCP HTTP and TCP listeners bind to loopback only.
- MCP Magik execution is serial.
- Stop `mcp_server_instance` before unloading `mcp` or ending the session.
- Built-in tool implementations are under
  `ai_dev_prd/modules/mcp/source/tools/`.
- For a new tool, define `execute(arguments)` and `definition()`, returning
  `magik_mcp_tool`; register it; and add it to
  `source/tools/load_list.txt`.
- Preserve a tool's stable ID and MCP name when replacing a definition.
- MCP calls can load products, remove exemplars, and run tests. Treat them as
  live-session operations that may mutate state.

See [MCP documentation](docs/mcp.md) for server, bridge, timeout, and registry
behavior.

## OKF constraints

- `okf` constructs and writes bundles, directories, concepts, metadata, indexes,
  and Markdown files.
- `okf_generator` collects datamodel fields, conditions, and methods and
  generates OKF documents.
- Reuse `okf_bundle`, `okf_directory`, `okf_concept`, and `okf_metadata`;
  do not duplicate bundle-writing logic.
- Preserve filename restrictions and case-insensitive collision checks.
- Generated bundles require exclusive destination ownership. The writer does
  not support symbolic links or junctions and is not thread-safe.

## Security

- Never add credentials, tokens, connection strings, secrets, tenant-specific
  values, or environment-specific endpoints to source or tests.
- Do not expose MCP ports outside loopback.
- Keep exception reports and logs free of credential material and sensitive
  configuration.

## Domain and condition rules
- Consult `.okf/` before making domain or core Magik changes.
- The developer should have generated Open Knowledge Format files for the sourcecode and conditions in the `.okf/` directory using the [sw-ai-dev](https://github.com/FrankVanHam/sw-ai-dev) product. This will substantially speedup AI agent development.
- Read `.okf/magik-sources/index.md` for source metadata and `.okf/magik-conditions/index.md` for condition categories.
- If repository code conflicts with `.okf/`, treat `.okf/` as authoritative and surface the discrepancy.
- The developer should have copied the magik skills from [sw-ai-dev](https://github.com/FrankVanHam/sw-ai-dev) product in the `.github/` directory.
- Use existing Magik conditions consistently instead of raising generic `:error`.