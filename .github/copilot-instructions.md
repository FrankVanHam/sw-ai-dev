# Project Knowledge Base (OKF Bundle)

This repository uses one Open Knowledge Format (OKF) bundle under `.okf/` that serves as the authoritative source of sourcecode, domain rules, schemas, and architecture decisions.:
- `.okf/magik-sources/`    — Authoritative software products, modules, exemplars and methods.
- `.okf/magik-conditions/` — Authoritative list of conditions, exceptions, and error codes. Use these to raise and handle errors and specific consistently across the product with generalising to the :error condition.


## How to use the OKF bundle
1. **Start with the index:** Before answering datamodel questions, domain questions, designing features, or modifying core logic, read `index.md` to discover relevant concepts.
2. **Follow progressive disclosure:** Only open the specific concept `.md` files in  that match the task's domain, `type`, or `tags`. Follow relative Markdown links between concept files when dependencies exist.
3. **Treat OKF as authoritative:** If code comments or assumptions conflict with `.okf/` specifications (schemas, metrics, constraints), follow `.okf/` and flag the discrepancy.