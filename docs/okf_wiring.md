# Wiring OKT
Put your OKF bundle in .okf/ at the root of your repository, and tell Copilot how to traverse it via .github/copilot-instructions.md

##Where to place the files
Copy your bundle into a dedicated folder at the repo root so relative cross-links (./concept.md or ../other/concept.md) stay intact:

```
your-repo/
├── .github/
│   └── copilot-instructions.md   <-- Teaches Copilot how to read the bundle
├── .okf/                         <-- Your OKF bundle directory (or docs/knowledge/)
│   └── datamodel/                <-- Bundle for the datamodel
    │   ├── index.md              <-- Entry-point catalog for progressive disclosure
    │   ├── log.md                <-- Optional changelog
    │   └── *.md                  <-- Your concept .md files (or flat at .okf/)
│   └── architecture/             <-- Bundle for the architecture
    │   ├── index.md              <-- Entry-point catalog for progressive disclosure
    │   ├── log.md                <-- Optional changelog
    │   └── *.md                  <-- Your concept .md files (or flat at .okf/)
└── src/
```

## Instructions to add to .github/copilot-instructions.md
Create .github/copilot-instructions.md in your repo root and paste this template (adjusting .okf/ to match your folder path):
```
# Project Knowledge Base (OKF Bundle)

This repository uses two Open Knowledge Format (OKF) bundles under `.okf/` that serves as the authoritative source of domain rules, schemas, and architecture decisions.:
- `.okf/datamodel/` — Authoritative database schemas, entities, relationships, and field constraints.
- `.okf/architecture/` — Authoritative system design, service boundaries, API contracts, and ADRs.


## How to use the OKF bundle
1. **Start with the index:** Before answering datamodel questions, domain questions, designing features, or modifying core logic, read `index.md` to discover relevant concepts.
2. **Follow progressive disclosure:** Only open the specific concept `.md` files in  that match the task's domain, `type`, or `tags`. Follow relative Markdown links between concept files when dependencies exist.
3. **Treat OKF as authoritative:** If code comments or assumptions conflict with `.okf/` specifications (schemas, metrics, constraints), follow `.okf/` and flag the discrepancy.

```
