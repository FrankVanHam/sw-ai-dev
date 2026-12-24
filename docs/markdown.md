# sw-markdown
A Smallworld product to read and write markdown files

`md_heading.new()` creates a heading; call `heading.set_level(2)` to set its level using a Magik integer.

`md_text.new(text)` creates a text node; `text_node.get_literal()` returns its literal content as a Magik string.

`md_document.new()` creates a document. Call `document.append_child(heading)` to append an existing wrapped Markdown node; an appended node is moved from its previous parent.

The Java wrappers for CommonMark's concrete node types extend `MDNode`.
Each wrapper explicitly declares final, annotated navigation and
editing overrides for Magik discovery and delegates to `super`. The shared
implementation remains in `MDNode`, operating on the CommonMark node returned
by `getNode()`:

- Navigation: `get_next()`, `get_previous()`, `get_first_child()`,
  `get_last_child()`, and `get_parent()`. Missing nodes return `_unset`.
  Results use type-specific wrappers for built-in, supported GitHub and YAML front matter extension
  nodes; other extension nodes use a generic `md_node` wrapper.
  Wrappers reference the existing nodes, not copies; navigation may create a
  new wrapper for the same underlying node.
- Editing: `append_child(node)`, `prepend_child(node)`, `insert_after(node)`,
  `insert_before(node)`, and `unlink()`. Insertion moves the supplied node from
  its previous parent. Invalid arguments and cycles are rejected. Sibling
  insertion requires the receiver to have a parent; `unlink()` is safe to repeat.

Other exemplars are `md_block_quote`, `md_bullet_list`, `md_code`,
`md_emphasis`, `md_fenced_code_block`, `md_hard_line_break`, `md_html_block`,
`md_html_inline`, `md_image`, `md_indented_code_block`, `md_link`,
`md_link_reference_definition`, `md_list_item`, `md_ordered_list`,
`md_paragraph`, `md_soft_line_break`, `md_strong_emphasis`, and
`md_thematic_break`. Construct them with `new()` and use their public
CommonMark property accessors with snake-case names, such as `get_literal()`,
`set_literal(value)`, or `is_tight()`. Nullable string and integer properties
accept and return `_unset`. Deprecated Java `char` accessors use one-character
Magik strings, including a NUL character for CommonMark's unset marker.
`to_string()` returns the Java node's descriptive string.

Visitors and source spans are not exposed.

`md_parser.new().parse(markdown)` parses a Magik string into an `md_document`.
`md_markdown_renderer.new().render(document)` renders an `md_document` as a Magik string.
Rendering produces equivalent Markdown but may normalize its formatting.

The parser and renderer enable the CommonMark GitHub preset by default:
tables, strikethrough, autolinks, task-list items, alerts, and footnotes.
Autolinks are represented by `md_link`. Footnote references and definitions
are enabled; inline-footnote parsing is not enabled by this preset.

Extension exemplars are `md_table_block`, `md_table_head`, `md_table_body`,
`md_table_row`, `md_table_cell`, `md_strikethrough`,
`md_task_list_item_marker`, `md_alert`, `md_alert_title`,
`md_footnote_definition`, `md_footnote_reference`, and `md_inline_footnote`.
Use `new()` except for `md_strikethrough.new(delimiter)`,
`md_task_list_item_marker.new(checked)`, `md_alert.new(type)`, and
the footnote definition and reference `new(label)` constructors.
Their public properties use the same snake-case convention as core nodes.
Table cell alignment accepts and returns `:left`, `:center`, `:right`, or
`_unset`; other values are rejected.

The parser and renderer also enable the YAML front matter extension by default.
It supports CommonMark's YAML-like subset, not arbitrary YAML. A parsed
`md_yaml_front_matter_block` contains `md_yaml_front_matter_node` children.
Construct these with `md_yaml_front_matter_block.new()` and
`md_yaml_front_matter_node.new(key, values)`, where `key` is a string and
`values` is a simple vector of strings. Nodes provide `get_key()`,
`set_key(key)`, `get_values()`, and `set_values(values)`. Value vectors are
copied; an empty vector represents a key with no values. Invalid keys or
vectors are rejected.

`md_yaml_front_matter_block` also provides `append_scalar(key, value)`,
`append_sequence(key, values)` and
`append_mapping(key, names, values, sequence?)` for writing YAML strings,
lists, and string-valued mappings without losing their YAML types. A true
`sequence?` wraps the mapping in a one-element list. Keys use the restricted
identifier syntax `[A-Za-z_][A-Za-z0-9_-]*`. `utc_now()` returns an RFC 3339
UTC timestamp string.

Load the `sw_markdown` Magik module to read and write files:

- `md_markdown.read_document_file(filename)` reads a UTF-8 text file and returns an `md_document`.
- `md_markdown.write_document_file(filename, document)` renders an `md_document` and writes UTF-8 text.

The module requires the `com.fvh.sw.markdown.markdown` Java bundle, which provides
the parser, document, and renderer exemplars. Its CommonMark, GitHub extension,
YAML front matter extension, and autolink dependency bundles must also be available in the product's `libs`
directory for OSGi resolution.

## Magik unit tests

The separate `sw_markdown_test` module lives in
`sw_markdown_prd/tests/modules/sw_markdown_test`. The product's `tests` and
production `modules` directories are siblings. It requires `sw_markdown` and MUnit's
`munit_base` module. Register this product and make the MUnit product available
in the Smallworld session, then load the test module:

```magik
sw_module_manager.load_module(:sw_markdown_test)
```

In the MUnit Test Runner, select `md_markdown_test` and run its test
methods. The module also declares the `munit` framework and `markdown` topic
for automated test discovery.

The tests independently check reading and writing, then verify a round trip
using node types, block order, heading levels 1 and 6, and literal text.
They include UTF-8 text and input without a final newline, plus GitHub extension
properties and parsing/rendering. File tests close streams before removing
their temporary files, including on failure.


# building the Java product
- Install the exact java version required for the Smallworld product you are planning to support
    - Update the maven.compiler.source and target accordingly
- Make sure JAVA_HOME is set and java is executable for the prompt
- Make sure Maven is installed. This product is created with maven 3.10.3 but other version should work too
- Make sure mvn is executable from the prompt
- Install the Smallworld interop java file in the local maven repository. As example:
'''mvn install:install-file -Dfile=C:\Applications\Smallworld\5.3.6.1\electric_office\core\libs\com.gesmallworld.magik.interop-5.3.6.1-80.jar -DgroupId=sw.magik.local -DartifactId=interop -Dversion=5.3.6.1-80 -Dpackaging=jar'''
- Install the Smallworld common java file in the local maven repository. As example:
'''mvn install:install-file -Dfile=C:\Applications\Smallworld\5.3.6.1\electric_office\core\libs\com.gesmallworld.magik.commons-5.3.6.1-80.jar -DgroupId=sw.magik.local -DartifactId=commons -Dversion=5.3.6.1-80 -Dpackaging=jar'''
- Keep the trailing `*` in the bundle plugin's `Import-Package` instruction so required Java package imports are also detected automatically.
- Smallworld supplies `commons` and `interop` at runtime. Both use Maven's `provided` scope and are not copied into the product.
- Run `mvn package` in `sw_ai_dev_prd\modules\sw_markdown\java\markdown` to build the JAR and copy it and the CommonMark and autolink runtime dependency JARs into `sw_ai_dev_prd\libs`.
