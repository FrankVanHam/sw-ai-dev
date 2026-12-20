# Plan: Smallworld OKF generator

## Scope

Create a Smallworld Magik module, `sw_okf_generator`, for generating Open
Knowledge Format (OKF) bundles about application topics. The first
implementation covers datamodels only. Condition structures and other topics
are future work.

The `okf_datamodel_generator` exemplar accepts a list of dataset-name symbols
and an output directory. It generates:

- A root `index.md` with a direct link to one concept for each user collection in
  each requested dataset. Each link description includes the dataset and
  collection names.
- One concept per dataset/user collection pair. Its schema table lists every
  field's internal name, external name and category, including logical fields.

## Implementation

1. **Module structure.** Add `sw_okf_generator` under the product's modules,
   with its module definition and load lists. Require `sw_okf`, which already
   requires `sw_markdown`. Add a separate MUnit test module.
2. **Generator interface.** Define `okf_datamodel_generator` using the
   repository's Magik conventions. Document input types, output path
   requirements, side effects and errors. Assume the user has exclusive access
   to the output directory; do not implement concurrent-access handling.
   Document this restriction in the generation method's header comment.
   Resolve each named dataset through the active application's established
   session APIs. Report unavailable datasets explicitly rather than generating
   an incomplete bundle silently.
3. **Metadata extraction.** Enumerate user collections in each resolved dataset
   with `user_tables()`, excluding internal collections, and obtain fields and
   names from their descriptors. Include physical and
   logical fields; do not scan records. Preserve the actual internal and
   external names and report metadata that cannot be read.
4. **Bundle construction.** Build a concept for each dataset/user collection pair
   with a `# Schema` table and the field name and category columns. Add each concept
   directly to the root index with a description containing both names.
   Generate deterministic, collision-safe filenames and valid relative links,
   including for names with special characters.
5. **OKF support.** Use the existing `sw_okf` bundle and concept APIs. Extend
   them as needed to serialize arbitrary names as valid YAML and to support
   the selected frontmatter. Preserve the existing writer's safety contract:
   `write_new()` requires a destination that does not already exist. Document
   any changed behavior in [OKF support](okf.md).
6. **Documentation and validation.** Document module loading, generator usage,
   output, limitations and failure behavior. Add focused MUnit tests for later
   execution and perform static validation as described below.

## Optional frontmatter

The following assessment is based on the
[OKF v0.3 specification](https://raw.githubusercontent.com/open-knowledge-format/open-knowledge-format/main/SPEC.md).
Every concept also requires a descriptive `type`.

| Field | Plan |
| --- | --- |
| `title` | Derive a display title from the dataset and collection names. |
| `description` | Derive a one-line description identifying the dataset and collection. |
| `tags` | Generate consistent dataset and datamodel tags. |
| `resource` | Include only if a stable canonical URI for the collection exists. |
| `sources` | Identify the source dataset or model where possible; requires structured YAML support. |
| `generated` | Record the generator identity and generation time; requires structured YAML support. |
| `verified` | Omit unless an actual verification has occurred. |
| `status`, `stale_after`, `superseded_by` | Omit unless reliable lifecycle or review information exists. |
| `usage_window` | Omit unless supported by real usage information. |
| `timestamp` | Legacy field; prefer `generated`. |

The root index can contain `okf_version`, `title` and `description`; include
`license` only when known. The existing `sw_okf` implementation rejects
`okf_version` and does not yet support structured metadata. Add and test the
necessary serialization before emitting these fields, and add tests for it.

## Validation

- Perform static Magik validation only; do not start Smallworld, load modules,
  execute Magik or run MUnit.
- Statically check module dependencies, source load order and MUnit discovery
  metadata.
- Add tests for multiple datasets, duplicate collection names across datasets,
  special characters, empty collections, missing datasets and existing output
  paths. Include checks that independently parse generated YAML and Markdown
  and verify every index link and schema row.
- Report the tests and generated output as unverified at runtime; execute those
  tests only in a future task where the restriction has been lifted.
