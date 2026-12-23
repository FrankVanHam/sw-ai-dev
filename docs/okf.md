# OKF support (incomplete)

`sw_okf` contains an initial bundle writer and concept document builder.

Read [Wiring](./okf_wiring.md) to figure out how to wire a generated OKF bundle into you AI agent.

`okf_bundle.new(title, description)` creates a bundle. Add directories and
concepts through `root_directory`, request indexes with `generate_index()`,
and call `write_new(path)` for a destination that does not already exist.
All Markdown files are written through `sw_markdown`. Only the root index
contains bundle metadata; nested indexes are ordinary Markdown.

Filename components are currently limited to ASCII letters, digits, spaces,
underscores, hyphens and internal dots. Names beginning with a dot or ending
in a space or dot, Windows device names, `index.md` and `log.md` are rejected.
Collisions are checked case-insensitively on every platform.

For example, after loading the module:

```magik
_block
    _local bundle << okf_bundle.new("Network", "Network assets")
    _local root << bundle.root_directory
    _local assets << root.add_directory("assets")
    _local body << md_document.new()
    _local heading << md_heading.new()
    heading.set_level(1)
    heading.append_child(md_text.new("Line"))
    body.append_child(heading)
    assets.add_concept("line.md", okf_concept.new("asset", body))
    root.generate_index()
    assets.generate_index()
    bundle.write_new("C:\temp\network-okf")
_endblock
$
```

`okf_concept.new(type, body)` accepts a concept type and a standalone
`md_document` containing the body nodes. Existing front-matter blocks are
rejected. Ownership of the document transfers to the concept; it is not
copied, and the caller must not modify or pass it to another concept after
transfer.
`put_metadata(key, value)` adds a distinct key. `as_document()` returns the
same document with refreshed front matter prepended to the body; callers must
not modify the returned document. Front-matter entries are raw nodes, not
`md_yaml_front_matter_node` objects. Scalars render as quoted strings and
lists in flow style; rendering may otherwise normalize formatting.

Keys must match `[A-Za-z_][A-Za-z0-9_-]*`. Values may be strings or simple
vectors of strings, including empty and singleton lists. Values are copied
when stored. `put_metadata_mapping(key, names, values, sequence?)` on a concept
adds a string-valued mapping, optionally inside a single-element list. It
copies its vectors and rejects invalid or duplicate keys. This is a limited
structured metadata API, not a general-purpose YAML object model.

The front-matter block provides `append_scalar()`, `append_sequence()` and
`append_mapping()` for typed YAML output, and `utc_now()` for a UTC timestamp.
The Markdown renderer's usual front-matter nodes remain available; use the
typed operations when YAML string and list types must be preserved.

The module depends on `sw_markdown` and its Java bundle. Module loading,
MUnit execution, rendered YAML, and runtime behavior have not been verified.
The writer assumes ordinary directories. Windows junctions and symbolic links
are unsupported and are not detected; the caller must ensure none are present
in the destination path or tree. Writing is not thread-safe, and the caller
must ensure exclusive use of the destination. A concurrent creator could cause
files to be overwritten. On error, a partial tree can remain.

## Condition generator

`okf_condition_generator` builds an OKF bundle from the conditions registered
in the current application. Supply a new destination directory:

```magik
okf_condition_generator.new("C:\temp\conditions-okf").generate()
```

The bundle contains `errors.md`, `warnings.md`, and `information.md`, each
with a table of condition name, direct parent, associated data elements, and
reported message text. Rows are sorted by condition name within each concept;
the order does not imply taxonomy hierarchy. System-category conditions are
included in the errors concept so that every registered condition appears in
the bundle.
Message arguments are represented by named placeholders such as `{value}`;
reports that use custom reporter procedures are evaluated with representative
placeholder values. Message line breaks are flattened to spaces so each report
remains in one Markdown table cell. Localized messages reflect the active
language and loaded message resources at generation time.

## Datamodel generator

`sw_okf_generator` requires `sw_okf` and uses its transitive `sw_markdown`
dependency. After the updated Markdown Java bundle is built and the module is
loaded in an application session, create a bundle in a new directory:

```magik
okf_datamodel_generator.new({:dataset_name}, "C:\temp\datamodel-okf").generate()
```

Replace the example symbol and path with an open dataset and an appropriate
destination. The generator resolves datasets through
`gis_program_manager.cached_dataset()`, which checks the current context and
can fall back to the central cache. Applications with multiple datasets of the
same name must select the correct context. Missing datasets and metadata
errors are reported; records are not scanned.

The root index links to one concept per dataset/user collection pair, using
`user_tables()` to exclude internal collections. Each concept includes the
collection's record exemplar ancestry, captured from `print_ancestry()` in a
fenced block before its field table. A missing record exemplar raises an error.
The table contains internal and external field names and field categories:
`geometry`, `join`, `derived`, or `alpha` (physical non-geometry attributes,
including numeric fields, and text joins). The `Type details` column gives the
Magik value-class name for alpha and derived fields, with the length in
parentheses for character strings; join result cardinality and homogeneity; or
the geometry category. Text joins instead report `text (unbounded; text join)`:
unbounded means no declared field-length limit, not infinite storage. Unavailable details
are shown as `unknown`, including an unspecified string length. The `Relation`
column lists the internal names of collections returned by a non-text join,
sorted and separated by commas. If there are more than six, only the first six
are shown, followed by `...`. It is empty for other fields. If the target
collections cannot be resolved, the column shows `unknown`. Non-physical
view fields are classified by their source when needed; unsupported categories
raise an error. Names and fields are sorted for deterministic output. Filenames
combine the dataset and collection names, removing characters unsupported by
the OKF writer before system filename validation. Case-insensitive collisions
raise an error.

The field table omits names containing `!`, `meatball`, `rwo_id`, text-join
storage keys, and non-primary source keys used by equality joins in simple
follow fields or single-result first-stage joins, including heterogeneous-join
table identifiers. Primary keys used by
ordinary joins are retained; text-join storage keys are omitted even if they
are primary keys. Geometry fields mapped to by another field are omitted
unless they are themselves mapping fields. View fields are checked against
their source descriptors. Missing join or geometry-mapping metadata needed
for filtering raises an error rather than silently including a field.
Concepts include
the dataset and collection in their descriptions, a source scope and generated
timestamp. The generator assumes exclusive access to an ordinary destination
path. It does not handle concurrent writers or detect symbolic links or
Windows junctions. The destination must not already exist, and a failure can
leave a partial tree.

