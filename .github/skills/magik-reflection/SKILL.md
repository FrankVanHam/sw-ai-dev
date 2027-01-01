---
name: magik-reflection
description: Inspect GE Smallworld Magik runtime packages, exemplars, mixins, methods, source metadata, and conditions using reflection and related discovery APIs.
---

# Magik reflection

Use this skill to inspect or report the structure of a running Smallworld
Magik application: its packages, globals, exemplars, mixins, methods, source
metadata, and registered conditions. Follow
[magik-development](../magik-development/SKILL.md) for language and coding
conventions, [magik-condition](../magik-condition/SKILL.md) for condition
handling, and [sw-data-dictionary](../sw-data-dictionary/SKILL.md) for
application data models.

The patterns below were investigated against a Core Spatial Technology 5.3
environment. Verify selectors, visibility, metadata availability, and behavior
in the target release. A runtime inventory describes the currently loaded
image, not all source code or every possible application configuration.

## Plan an inventory

1. Establish the target application and loaded products, the package roots,
   and whether the question concerns local methods, inherited methods, public
   methods, or all accessible definitions. These are different inventories.
2. Prefer public runtime protocols and the Class Browser. Inspect the target
   implementation before relying on undocumented or restricted APIs. Avoid
   bypassing private access with debug facilities.
3. Keep object identity, names, aliases, and source ownership distinct.
   Preserve unknown metadata as unknown and report discovery or lookup
   failures rather than silently presenting an incomplete result as complete.
4. Reflection can invoke application code. Avoid mutating state or invoking
   arbitrary methods merely to inspect them, especially in a shared or
   production image.

## Package lookup and scoped operations

- Package names in `!current_package!.all_packages` are symbols. Convert an
  input package-name string with `as_symbol()` and check
  `!current_package!.all_packages.includes_key?(package_name)` before looking
  it up with `package(package_name)`. Raise an explicit error for an unknown
  package.
- A qualified input such as `"user:example"` must be split into its package
  and exemplar names when calling a package-sensitive procedure.
  `remove_exemplar()` accepts an unqualified exemplar symbol and operates in
  the current package; do not concatenate the package and exemplar into a
  `"package!exemplar"` symbol.
- For an intentional package-sensitive operation, bind `!current_package!`
  dynamically inside `_block ... _endblock`. Keep only the operation requiring
  that package inside the block. The binding is unwound when the block exits,
  including on an error; do not permanently assign the session's current
  package.

For example, after validating and splitting the qualified input:

```magik
_local package_name << parts[1].as_symbol()
_if _not !current_package!.all_packages.includes_key?(package_name)
_then
    condition.raise(:error, :string, write_string("Unknown package: ", parts[1]))
_endif

_local exemplar_name << parts[2].as_symbol()
_block
    _dynamic !current_package! << package(package_name)
    remove_exemplar(exemplar_name)
_endblock
```

This example mutates the selected package; use it only for requested removal,
not for read-only discovery.

## Discover exemplars and mixins

- Start with a known package, for example `sw:package(:sw)`, and traverse
  `children()` with `_for ... _over`. In the inspected implementation children
  derive from package use relationships, not filesystem directories. Treat the
  structure as a graph and track visited packages to avoid revisiting nodes.
  The chosen root reaches only its descendants; do not claim a complete image
  inventory without checking package coverage.
- `a_package.fast_keys_and_elements()` yields global names and their values.
  Guard `_unset` and check `responds_to?(:exemplar)` before inspecting a value.
  In this application's discovery pattern, a class exemplar satisfies
  `value _is value.exemplar`; mixins are additionally detected by
  `value.exemplar _is sw:mixin`. Verify these tests against the target runtime
  and relevant object kinds before assuming they cover every kind of exemplar.
- Use an identity-keyed `hash_table` to deduplicate values when the same object
  is available through multiple globals. Decide whether to retain all aliases
  or only one; iteration order should not be assumed stable. Keep the package
  and global key when a qualified name is needed. `a_package.global_at(name)`
  provides the global object, whose `package` and `key` can identify the
  binding.
- Package scanning inspects globals, not every object in memory. An anonymous
  or unbound exemplar, a package outside the traversed graph, or an unloaded
  module may be absent. Handle changes to globals or packages during a scan
  according to the application's concurrency requirements.

For example, this inspects the globals of one known package only; a full
package-tree scan must also traverse and deduplicate its children:

```magik
_local pkg << sw:package(:sw)
_for name, value _over pkg.fast_keys_and_elements()
_loop
    _if value _isnt _unset _andif value.responds_to?(:exemplar) _andif
        (value _is value.exemplar _orif value.exemplar _is sw:mixin)
    _then
        write(pkg.name, ":", name, %newline)
    _endif
_endloop
```

`sw:print_ancestry(exemplar)` prints a hierarchy. To capture diagnostic output
without changing the session-wide stream, bind `sw:!output!` dynamically to an
`internal_text_output_stream` in a limited scope and read its `string`.

## Inspect methods and arguments

- `exemplar.define_method_target.local_methods(_true)` is an iterator of
  methods defined on that target, including private methods in the inspected
  release. `exemplar.method_table` also exposes method-table operations such
  as `method_at(selector)`. Local methods are not the same as inherited or
  effectively callable methods; choose a different, verified API when those
  are required.
- In the inspected release, `define_method_target.elements()` is used by
  `object.apropos()` to enumerate the receiver's method table, and
  `local_methods()` filters those entries by `method.owner`. In a running 5.3
  image, a single-parent fixture yielded an inherited method and only the
  child definition of an overridden method. This does not establish behavior
  for multiple-inheritance conflicts; verify those in the target runtime.
  `method.owner.meta_at(:exemplar_global)` can identify the defining global
  but may be `_unset`.
- A method entry supplies `name`, `private?`, `owner`, and `value` in the
  inspected implementation. `shared_variable?` and `shared_constant?` allow
  inventories of callable methods to exclude shared-variable and constant
  entries when appropriate. Keep the exact selector, including parentheses
  and punctuation: `:foo` and `:|foo()|` are different names.
- Some generated/internal names begin with `$` or `queued_work!`. Excluding
  those prefixes is useful for user-facing documentation, but it is a
  reporting policy, not a complete list of internal methods or a rule for
  every reflection task. Test prefixes rather than excluding the same text
  appearing elsewhere in a name.
- Inspect `method_object.value` before assuming it is a procedure. Generated
  slot accessors can be detected with
  `sw:slot_access_procedure.is_class_of?(method_object.value)`. They need
  not provide normal procedure argument, classification, or comment
  metadata. An inventory may attribute generated accessors to the exemplar's
  module and leave those fields unknown; label this as a reporting convention,
  not proof that all slot accessors lack such metadata.
- For a value that is a `procedure`, inspect `basic_arglist`,
  `num_mandatory_args`, and `gather_arg?` to reconstruct a display signature.
  The first optional position is `num_mandatory_args + 1`, and the last
  argument is gathered when `gather_arg?` is true. Check the target formatter
  for the distinction between an optional argument and a gather-only
  position, and for setter and indexing selectors. Compiler metadata can be
  absent: an empty `basic_arglist` alone does not establish that a procedure
  has no arguments. Verify results against known methods.
- Classification may be available from a procedure value's `classify_level`;
  check `responds_to?(:classify_level)` and guard missing values. If runtime
  metadata is missing, a source-based lookup may help, but unavailable is not
  the same as unclassified.

## Source ownership and comments

- Where available, inspect `source_module` and then its `product` and `name`
  for an exemplar's method target or method entry. A method can be defined in
  a different module from its exemplar. Guard `_unset` and preserve the
  distinction between the two ownership questions.
- `source_file` can help when module metadata is missing, but deriving product
  and module names from a path is a layout-dependent heuristic. Paths may
  contain environment variables, different separators, generated code, or no
  meaningful source location. Resolve only known layouts; report an unmapped
  result rather than inventing ownership.
- When available, `sw:method_finder.get_method_public_comments(method_name,
  class_name)`, `get_class_public_comments(class_name)`, and
  `get_method_info(method_name, class_name)` can provide source comments or
  other metadata. The finder may start a separate service, depend on available
  source, raise lookup errors, or differ between installations. Check its
  implementation and results in the target application; do not assume it
  discovers every runtime exemplar or returns complete metadata. One
  inspected implementation of `get_class_info()` returns an uninitialised
  local despite building a result, so verify this method rather than relying
  on its intended return alone.
- Comments can contain newlines and output-format metacharacters. Preserve
  them where possible, or apply the output format's proper escaping and state
  any lossy normalization.

## Inspect registered conditions

- `condition.print_hierarchy()` prints the currently registered condition
  names to `sw:!output!`. Capture the stream with a temporary dynamic binding
  if structured enumeration is needed and no suitable public iterator exists.
  In the inspected release it prints tab-indented names; parsing printed
  output is release-dependent, so verify formatting and do not request the
  optional argument display when parsing names alone. Do not access the private
  `condition.template_map` from application code.
- Use `condition.condition_exists?(name)` before trusting an externally
  supplied name. `condition.new(name)` constructs a condition without raising
  it; inspect `name`, `category`, `taxonomy`, and `data_name_list`. In the
  inspected implementation `taxonomy` is ordered from root to the condition,
  so the direct parent is the penultimate entry when the size is greater
  than one. Data names are condition-specific, not inherited automatically.
- `report_contents_string` is a slot-like selector, not
  `report_contents_string()`. A condition report can depend on localized
  resources, actual data types, and custom reporter procedures. Rendering a
  report may execute application code; placeholder values can fail or produce
  misleading text and must not be presented as the exact raised message.
- `condition_instance.perform(:|format_message()|, condition_instance.name,
  _scatter args)` forwards the individual values to the message formatter.
  The bare `_scatter` must be the last argument: `(_scatter args)` instead
  passes one vector. `format_message()` formats the message resource; it
  does not necessarily execute a custom condition reporter. Use the actual
  reporting protocol when reporter behavior is required, with safe,
  appropriately typed data.

## Validate and report

- Test against known public and private methods, inherited versus local
  methods, an ordinary instance, an exemplar, a mixin, an alias, a generated
  slot accessor, and missing metadata as relevant. Check package reachability
  and compare counts or known entries with the Class Browser.
- For condition inspection, check a root and a child, associated data,
  localization, and a custom reporter if reports are needed. Do not assume a
  message formatter and a condition reporter are interchangeable.
- `sorted_collection` comparators must return their `_cf` result. When using
  `>>` with nested `_if` expressions, each enclosing block must return its
  selected expression; alternatively use explicit `_return` in each branch.
- State what was actually checked in a running image. Static source inspection
  and successful editor diagnostics do not prove that reflection, loading,
  or runtime enumeration worked.
