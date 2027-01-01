# OKF support

`okf` contains an initial bundle writer and concept document builder.

Read [Wiring](./okf_wiring.md) to figure out how to wire a generated OKF bundle into you AI agent.

`okf_bundle.new(title, description)` creates a bundle. Add directories and
concepts through `root_directory`, request indexes with `generate_index()`,
and call `write_new(path)` for a destination that does not already exist.
All Markdown files are written through `markdown`. Only the root index
contains bundle metadata; nested indexes are ordinary Markdown.
`add_directory(name, description)` optionally supplies a description displayed
beside that directory's link in its parent index.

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

The module depends on `markdown` and its Java bundle. Module loading,
MUnit execution, rendered YAML, and runtime behavior have not been verified.
The writer assumes ordinary directories. Windows junctions and symbolic links
are unsupported and are not detected; the caller must ensure none are present
in the destination path or tree. Writing is not thread-safe, and the caller
must ensure exclusive use of the destination. A concurrent creator could cause
files to be overwritten. On error, a partial tree can remain.

## Generators

See the [condition generator](okf_condition_generator.md),
[method generator](okf_method_generator.md),
[datamodel generator](okf_datamodel_generator.md), and
[icon generator](okf_icon_generator.md) references.

