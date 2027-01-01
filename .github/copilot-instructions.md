# Project Knowledge Base (OKF Bundle)

This repository uses an Open Knowledge Format (OKF) bundle under `.okf\` at the repository root that serves as the authoritative source of source code, domain rules, schemas, and architecture decisions:
- `.okf\magik-sources\index.md` — Index of software products, modules, exemplars, and methods.
- `.okf\magik-conditions\index.md` — Index of conditions, exceptions, and error codes. Use these to raise and handle errors consistently across the product without generalizing to the `:error` condition.
- `.okf\datamodel\index.md` — Index of data model definitions and schemas.
- `.okf\icons\index.md` — Index of icon names and locations. Existing icons are often reused across the product.

## Critical Access Rules (Gitignored Folder)
- **Do NOT use workspace file search or grep tools to discover `.okf\` files.** Because `.okf\` is listed in `.gitignore`, VS Code's standard search and semantic index tools can exclude it.
- **Read `.okf\` files directly by exact path**, starting with the relevant category index listed above.
- If you need to search inside `.okf\` without knowing the exact filename, use the terminal (e.g., `rg` or `findstr` targeting `.okf\`) rather than workspace search.

## How to use the OKF bundle
1. **Start with the relevant indexes:** Before answering datamodel questions, domain questions, designing features, or modifying core logic, directly read the applicable category indexes listed above to discover relevant concepts.
2. **Follow progressive disclosure:** Only open the specific concept `.md` files inside `.okf\` that match the task's domain, `type`, or `tags`. Follow relative Markdown links between concept files when dependencies exist.
3. **Treat OKF as authoritative:** If code comments or assumptions conflict with `.okf\` specifications (schemas, metrics, constraints), follow `.okf\` and flag the discrepancy.

# Sourcecode availability
The source code of the Smallworld core module is available under the following three workspace directories:
- `D:\SW-CoPilot\src\eo\core_libs`
- `D:\SW-CoPilot\src\eo\sw_core`
- `D:\SW-CoPilot\src\eo\sw_core_libs`
The code is in decompiled format and may not reflect the original source structure.

# Smallworld product availability
The installed Smallworld product is available at `D:\SW5361`. It contains icons, XML, and other resource files necessary for the application; it may also contain example source files.

# Update skills
whenever you have learned a new skill or discovered new information about magik or Smallworld, please update the relevant skill. If the skill does not exist, ask the user to consent and create a new one following the established format.
The skills should be transportable to environments where no sourcecode is available, so you can not refer to any sourcecode files specifically.