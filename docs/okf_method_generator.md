# Method generator

Load `okf_generator` in the application session. It requires `okf` and
`method_metadata`, which requires `method_finder`, as well as the `markdown`
Java bundle.

`okf_method_generator` creates an OKF bundle of locally defined methods in the
current application. The optional second argument filters the exemplar
products; if omitted, all products are included:

```magik
okf_method_generator.new("C:\temp\methods-okf", {"sw_core_libs"}).generate()
```

The bundle groups concepts under product and module directories, with one
concept per exemplar. Concept filenames use the sanitised package-qualified
exemplar name, for example `user-okf_method_generator.md` for
`user:okf_method_generator`, without an `exemplar-` prefix. Existing external
links using the old prefix must be updated. Each concept includes the
exemplar's public class comment, class hierarchy, and an alphabetically sorted
table of locally defined methods.
The module index also includes each available class comment alongside the
exemplar's link. Line breaks in comments are flattened to spaces.
The root index includes available product descriptions, and each product
index includes available module descriptions. These are taken from registered
product and module metadata; unavailable or empty descriptions are omitted.
The table contains method name, defining module, private status (`true` or `false`),
classification, arguments, and public comment. A method's defining module may
differ from the exemplar's module. Exemplar and mixin discovery traverses the
`sw` package and its child packages, deduplicating aliases. Local methods include
private methods but exclude shared constants, variables, and methods whose
names start with `$` or `queued_work!`. Arguments come from runtime method metadata;
unavailable metadata is left blank. Unmappable
exemplars are grouped under `unmapped/unmapped`; an unmappable method's
defining-module cell contains `unmapped`.
Slot access procedures use the exemplar's module and have blank
classification, arguments and comment cells.
When a product filter is supplied, exemplars whose source product cannot be
resolved are excluded.

The generator delegates discovery, product filtering and method metadata
collection to the internal `okf_method_collector` in the shared
`method_metadata` module, also used by the MCP class browser. It uses `method_finder`
for public comments and, when runtime classification is unavailable,
classification metadata. It does not use the finder to discover exemplars or
enumerate methods. A `user_error` while looking up class or method comments
omits the comment, and a `user_error` while looking up method classification
leaves the classification blank. Other errors propagate before bundle writing
begins.
