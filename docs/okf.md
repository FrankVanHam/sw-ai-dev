# OKF support (incomplete)

`sw_okf` contains an initial bundle writer and concept document builder.
The source and verification builders, logs, and the complete metadata subset
in the approved plan are not yet implemented.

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
not modify the returned document. Rendering may normalize formatting.

For now, keys must match `[A-Za-z_][A-Za-z0-9_-]*`. Scalar values must match
`[A-Za-z](?:[A-Za-z0-9 _./-]*[A-Za-z0-9_./-])?` and must not be `true`,
`false`, or `null` in any case. Lists must be simple vectors of at least two such strings; empty
and singleton lists are rejected because the current front-matter renderer
would change their YAML types. Unsupported values raise an error rather than
being silently converted. Metadata values are copied when stored.

The module depends on `sw_markdown` and its Java bundle. Module loading,
MUnit execution, rendered YAML, and runtime behavior have not been verified.
The writer assumes ordinary directories. Windows junctions and symbolic links
are unsupported and are not detected; the caller must ensure none are present
in the destination path or tree. Writing is not thread-safe, and the caller
must ensure exclusive use of the destination. A concurrent creator could cause
files to be overwritten. On error, a partial tree can remain.
