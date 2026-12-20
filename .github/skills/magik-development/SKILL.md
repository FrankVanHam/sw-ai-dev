---
name: magik-development
description: Develop, refactor, review, and statically validate GE Smallworld Magik source code, exemplars, methods, and streams using the repository's conventions and local language documentation.
---

# Magik development

Use this skill for GE Smallworld Magik coding, debugging, and refactoring.
The supplied references cover Smallworld 5.3 and later; check the target
release and existing code before assuming an API or syntax is available.
Locate the documentation supplied with the task rather than assuming a `doc`
directory exists in this repository. For module or product structure, dependencies,
load lists, and resources, also follow
[sw-product-module](../sw-product-module/SKILL.md) when available.
For Java-backed exemplars, conversions, and OSGi packaging, follow
[magik-java-interoperability](../magik-java-interoperability/SKILL.md).
For MUnit test development, fixtures, test modules, discovery, and execution,
follow [magik-munit-development](../magik-munit-development/SKILL.md).

## Start with the actual code and requirements

- Inspect the relevant product, module, source, load lists, neighboring
  exemplars, and tests. Search for established implementations before adding
  helpers. Follow the existing package and coding conventions.
- Resolve material behavioral or scope ambiguities with the user. For a file
  format, distinguish the requested subset from full standard compliance,
  decide how unsupported syntax is handled, and test the actual required
  structures and round trips rather than just the resulting text.
- Do not infer permanent preferences from instructions limited to one task.
  For example, `restricted` and topics `stream, markdown` were explicitly
  requested for the Markdown module; choose classification and topics for
  other code based on its interface and the user's requirements.

## Files, exemplars, and load order

- Prefer one exemplar's implementation per appropriately named `.magik` file.
  A large exemplar may use more than one file. Group related source files in
  subdirectories when useful; preserve existing local organization when
  modifying code.
- A source file's `_package` statement affects that file, not neighboring
  files. Use the package expected by the owning module, not a new package per
  class. Put one package statement near the top of the file, after its
  encoding header. The package must already exist.
- Preserve the file's actual encoding, line endings, and encoding declaration.
  A first line such as `#% text_encoding = iso8859_1` must match the saved
  encoding. Add authorship or AI-attribution comments only when requested or
  required by the project, without displacing the encoding declaration.
- Definitions and source paths must be reachable through the module's
  `load_list.txt` files. A nested directory is typically listed as
  `elements/`, with its own `load_list.txt`. Preserve load order, especially
  parents before subclasses and dependencies before their consumers.
- When splitting or moving files, preserve each definition and its associated
  methods, pragmas, comments, and package declaration. Update all affected load
  lists and check for stale paths; do not discard unrelated edits.
- Keep definitions at the outer level and indent their bodies consistently.
  Align compound-statement keywords and separate logical sections with blank
  lines. Prefer guard clauses or extracted methods over deeply nested code.
- Use Module Manager loading for delivered code so dependencies and resources
  are available. `load_file()` and `load_file_list()` are development tools,
  not substitutes for module integration. Loading code executes top-level
  chunks and can replace existing methods; inspect redefinition warnings.
  Compiled Magik module JARs produced by the Module Manager are distinct from
  Java interoperability bundles built with Maven.

## Variables, literals, and packages

- Assignment (`<<`) stores an object reference, not a copy. Aliases share
  mutable objects. Uninitialised local variables have value `_unset`.
  `_constant` prevents reassignment of a binding, not mutation of its object.
- Prefer explicit `_local` declarations. Their scope extends from the
  declaration to the end of the enclosing block body. Arguments are local
  to the routine. Declarations do not return results.
- Avoid accidental globals: an undeclared assigned variable is inferred as
  local; a free name surrounded by `!` is inferred as a dynamic import;
  other free names resolve as globals. `!global_auto_declare?!` determines
  whether missing globals are created, queried interactively, or rejected.
- A top-level `_global` declaration defines storage; `_global` inside a
  routine accesses an existing global. `_import` in a nested procedure
  explicitly captures an enclosing local binding, including updates to it.
  Do not assume JavaScript-style implicit lexical capture.
- `_dynamic !name!` creates a dynamically scoped binding, initially taking
  the outer value unless explicitly initialised. `_dynamic _import !name!`
  accesses the current dynamic binding. Ordinary `_import` cannot capture a
  dynamic variable. Use temporary dynamic bindings instead of permanently
  changing session defaults.
- Magik identifiers are canonicalised unless escaped. Symbols such as
  `:name` are interned read-only values; use `:|method()|` or other escaped
  forms for selectors containing punctuation. String-to-symbol conversion
  preserves case, unlike an unescaped symbol literal.
- Use double-quoted string literals and character literals such as `%tab`,
  `%newline`, or `%u000A` for non-printing characters. Magik strings have no
  C/Python-style `\t` or `\n` escape notation and cannot span source lines.
  For example, `"a" + %tab + "b"` includes a tab.
- `{a, b}` constructs a simple vector, not a map. Indexed objects have fixed
  size; choose an extensible collection such as a rope or `char16_string`
  when growth is required.
- Package visibility follows the package's `:uses` hierarchy, not directory
  layout. Qualify globals as `package:name` to resolve shadowing. Use
  `def_package(:name, :uses, {...})` for idempotent package creation when
  required; `package.new()` raises an error if the package already exists.
  Custom Magik code should use the `user` package. Reserve `sw` for code
  developed by GE Smallworld, the product development company. Do not change a
  package's parents casually.

## Language and classification

- `def_slotted_exemplar(:name, slots, parent)` defines a slotted exemplar;
  slots are specified as vectors such as `{{:value, _unset}}`. Follow local
  constructor and initialization patterns, including `_clone` where used.
  Prefer slot accessors to direct inherited-slot access when defining a
  subclassable interface.
- Place `_pragma` immediately before each exemplar and method definition,
  before `_private` or `_iter` when present; documentation comments may
  appear between the pragma and definition. Also classify generated slot
  access methods, shared variables/constants, and global procedures where
  applicable. Use the appropriate level and topic for each interface.

```magik
_pragma(classify_level=restricted, topic={example})
## Stores a value for use by example operations.
def_slotted_exemplar(:example_node, {{:value, _unset}})
$

_pragma(classify_level=restricted, topic={example})
example_node.define_slot_access(:value, :readable)
$

_pragma(classify_level=restricted, topic={example})
_method example_node.new(value)
    ## Returns a new example_node initialised with VALUE.
    _return _clone.init(value)
_endmethod
$

_pragma(classify_level=restricted, topic={example})
_private _method example_node.init(value)
    # Initialises the stored value and returns _self.
    .value << value
    _return _self
_endmethod
$
```

- Classification describes the intended interface, not just visibility:
  `basic`, `advanced`, `restricted`, `debug`, and `deprecated` have different
  meanings. Specify one level and one or more topics; use `usage` only when
  appropriate. Do not mark an interface `subclassable` or `subclass` without
  supporting its compatibility contract. `restricted` classification is not
  access control; `_private` enforces private sends.
- Parentheses are part of a method selector: `foo` and `foo()` are different.
  Follow existing slot-like access conventions and use `?` for Boolean
  predicates. Inspect the actual method definition before calling it.
- Standard indexed collections are normally one-based. `subseq(start,
  length)` takes a length, while `slice(start, end)` takes an end index.
  Guard boundaries and `_unset` before indexing or invoking methods.
- Use the documented `_if`/`_endif`, `_loop`/`_endloop`, `_return`,
  `_protect`/`_protection`/`_endprotect`, and `$` source conventions; do not
  assume syntax from another language.
- Separate multiple statements on the same source line with `;`. For example,
  `_if index = limit _then index +<< 1; _leave _endif` increments `index` and
  then exits the loop. Prefer separate lines when that improves clarity.
  The `$` chunk delimiter is not a substitute for a statement separator.

## Object model, methods, and results

- A class exemplar is an instance, not a separate class object. Methods
  defined on it are available to all instances. Mixins contribute behaviour
  without structure; multiple exemplar parents must have compatible formats.
  Resolve inherited method conflicts explicitly in the subclass.
- `_self` is the current receiver; `_super` uses superclass method lookup on
  that same receiver. Use `_super(parent)` to resolve a particular parent.
  Preserve superclass initialisation and lifecycle calls when extending them.
  Prefer one initialisation method so subclasses have one extension point.
- `_clone` makes a shallow copy of the current receiver. Allocate fresh
  mutable slot values during initialisation when they must not be shared
  with the exemplar or other instances. `copy()` defaults to `shallow_copy()`
  but may be overridden; `deep_copy()` recursively copies referenced objects
  and can be costly. Check class-specific copying contracts.
- Private methods can be sent only through the permitted special receivers
  within class/subclass methods. Use `!` in names for internal/friend methods
  which cannot be private. Do not use debug `sys!slot()` or `sys!perform()`
  protocols to bypass encapsulation in production code.
- Declare abstract methods with `_abstract` before `_private` or `_iter`,
  with an empty body and a documented contract. An unimplemented call raises
  `subclass_should_implement`.
- Pair slot-like getters with their `name<<` setters. Use `?` for Boolean
  results and `??` for Kleenean results. Filesystem queries and operations
  are not slot-like; their results may change independently of the receiver.
  A slow implementation alone does not justify adding parentheses.
- `_optional` makes all following ordinary arguments optional; omitted
  values are `_unset`. Distinguish `_false` from omission when applying
  defaults. Treat required arguments as read-only bindings where practical.
- `_gather` is allowed only on the last argument and collects remaining
  arguments into a simple vector, possibly empty. `_scatter` expands a
  collection responding to `for_scatter()` and must be last in the argument
  tuple. Indexing methods have a fixed number of arguments.
- `_return` exits the routine; `>>` exits only the current block body and
  must be its last statement. A nested conditional's `>>` does not
  automatically return from the enclosing method. Prefer explicit returns
  over complicated nested result expressions.
- Document and preserve the number of results. Multiple results are not a
  vector: use `(first, second) << routine()` or `_allresults routine()` to
  capture them. Ordinary expression contexts normally retain only the first.
  Use `_scatter _allresults routine()` to forward all results as arguments.
  Missing tuple values become `_unset`; excess values are ignored.
- `^<<` assigns a new value and returns the old one. Operator assignments
  such as `+<<` evaluate a complex target once. Do not depend on tuple
  evaluation order or side effects between argument expressions.
- Use `=` for numeric and string value equality, and `_is` for identity
  tests such as `_unset` or symbols. Numeric identity is unsafe for bignums.
  Integer `/` can produce a rational; use `_div` for integer division or
  coerce to float when floating-point division is intended.
- `_andif` and `_orif` short-circuit; `_and` and `_or` evaluate both operands
  and also have integer bitwise meanings. Use short-circuit operators for
  boundary and `_unset` guards. Conditions require Boolean results, not
  Python-style truthiness.
- For dynamic dispatch, use `perform()` with the exact selector symbol and
  its arguments; iterator dispatch requires the corresponding iterator
  protocol. Prefer direct sends when the selector is known.

## Loops, conditions, and resource safety

- Controlled iteration has the form `_for value _over collection.elements()`
  followed by `_loop ... _endloop`. Iterate key/value pairs with
  `keys_and_elements()` instead of repeatedly indexing the collection.
  `_while condition _loop ... _endloop` is also supported.
- Loop variables exist in the loop body, not the iterator or `_finally`.
  Do not redeclare them with `_local`. `_finally` runs on normal iterator
  completion, not as guaranteed cleanup when a loop is exited early.
- `_leave` exits the enclosing loop or block; `_continue` advances one loop
  iteration. Labels `@name` disambiguate nested targets; `_with` supplies
  results. `_catch tag` / `_throw tag` transfer control dynamically across
  routine calls, unlike lexical `_leave`.
- Define iterators with `_iter` and yield through `_loopbody(...)`; consume
  them through `_over`, not as ordinary value-returning methods. The loop
  body and iterator have separate dynamic contexts; do not expect dynamic
  bindings or catch tags in one to be visible in the other.
- Put cleanup in `_protection`, not `_finally`. Establish protection as soon
  as a resource is acquired, before further operations that may fail. Do not
  `_return` or `_leave` from protection code. Garbage collection and
  `post_mortem()` are not predictable substitutes for explicit `close()`.
- Use `_try ... _when ... _endtry` for recovery from named conditions.
  `_handling names _with procedure` declarations belong together at the
  beginning of a block body and run in the context where the condition is
  raised. `continue_handling()` is available there, not in an unwound `_when`
  branch. Handle only conditions the operation can meaningfully recover from.
- Use `_lock object ... _endlock` for shared-state synchronization.
  `_protect _locking object` retains the lock during cleanup. Do not treat
  protection or disabled interrupts as a general lock or run lengthy,
  potentially unbounded work with interrupts disabled. Check target-runtime
  scheduling behavior before changing concurrency-sensitive code.

## Comments and API documentation

- Document exemplars and methods. Use `##` for public documentation comments;
  ordinary `#` comments describe internal implementation details.
- Give each exemplar a public comment explaining its purpose and role.
  Start with a brief paragraph, followed by a `##` separator and details
  when needed. Place class comments between the pragma and creation expression.
- Public methods classified `basic` or `advanced` need more than a one-line
  summary: describe the operation, each input parameter's meaning and expected
  type, and the returned value and type (including `_unset` when applicable).
  Explain relevant defaults, side effects such as overwriting files, encoding
  requirements, and error behavior when they affect callers.
- A short one-line comment is sufficient for a private method. Avoid
  narrating obvious implementation steps.
- Put routine public comments at the beginning of the method/procedure body,
  indented with the code, so the Class Browser associates them with that
  routine. For generated accessors, shared values, and similar definitions,
  put comments between the pragma and the end of the defining expression,
  never after the completed definition.
- Write precise sentences starting with a capital letter. Capitalise argument
  names in prose, refer to the receiver as `_self`, and retain underscores
  on Magik keywords. Avoid personal pronouns, jokes, and unexplained jargon
  in public API documentation.
- Keep comments consistent with actual behavior. Do not promise validation,
  error recovery, or runtime guarantees the implementation does not provide.

## Regular expressions

- Prefer the explicit `sw_regexp.new(pattern)` form in this project, as
  requested during the Markdown work. Patterns use Java `java.util.regex`
  syntax, not Python-specific regex semantics. The local 5.3 documentation
  also describes `/pattern/flags` as valid Magik compact syntax; do not
  describe it as Python syntax or assume it is unsupported by every release.
- `matches?(text)` tests the entire input; `find(text)` finds the first
  matching subsequence. `replace_first(text, replacement)` and
  `replace_all(text, replacement)` return the modified string. For example:

```magik
_local pattern << "(^[ " + %tab + "]+)|([ " + %tab + "]+$)"
_local whitespace << sw_regexp.new(pattern)
_return whitespace.replace_all(text, "")
```

  This removes leading and trailing spaces and tabs, not internal whitespace.
  Magik string literals and Java regex patterns have different escaping rules:
  consult the local language and regex documentation rather than assuming
  Python string escapes. Constructor flags are symbols, such as
  `:case_insensitive`.
- `matches?(text, _true)` can additionally return a full-info vector. Its
  first entry describes the whole match, and subsequent entries describe
  capture groups; each entry contains the substring and its start and end
  indexes. Magik collections are one-based. `match()` is an iterator and
  must be used in a `_for` loop. Check the API before using group indexes,
  replacement backreferences, or pattern escaping.

## Streams and conditions

- Choose the intended encoding explicitly for file streams when required.
  `external_text_input_stream.get_line()` returns a line without its newline
  and normally returns `_unset` at end of file; output streams support
  `write()` and `close()`. `internal_text_output_stream` provides a `string`
  for formatted in-memory output.
- Close owned external streams in `_protect`/`_protection` blocks, including
  error paths. Propagate or explicitly report errors using the project's
  condition and message conventions; do not silently turn failures into
  successful results. Production user-facing messages should use the
  project's localization/message facilities.
- Preserve line endings when required: `get_line()` removes its newline,
  so adding a newline after every returned line changes files with no final
  newline. Prefer verified buffered/high-level stream protocols for bulk
  input over per-character `get()` when they preserve the required content.
- The default file encoding comes from `!text_encoding!` or
  `system.os_text_encoding`. An explicit format overrides it. Text output on
  Windows normally adds CR conversion unless `no_windows_cr?` is true; choose
  this deliberately when exact output line endings matter.

## Common protocols and efficient implementation

- Prefer protocol-based design over unnecessary exact-type checks. When
  necessary, `thing.is_class_of?(exemplar)` tests exact class identity;
  `thing.is_kind_of?(ancestor)` includes subclasses. `responds_to?()` tests
  a selector. Never type-check by comparing `class_name`, which need not be
  unique. `check_type()` may coerce, so it is not just a Boolean type test.
- `show_on(stream)` is a brief developer description and must remain safe
  even for partially initialised objects. `write_on(stream)` is user-facing;
  `print_on(stream)` describes externally visible state in more detail.
  Avoid recursive printing and respect `!print_length!` for collections.
  Write directly to streams instead of creating intermediate display strings.
- Observers register per instance with `add_dependent()` and receive
  `note_change(who_changed, aspect, ...)` after the controller calls
  `changed(...)`. Dependencies use weak references: retain objects elsewhere
  if they must stay alive, and remove subscriptions when no longer wanted.
- Use built-in high-level methods before handwritten character/index loops.
  Cache stable repeated slot/global/dynamic lookups in locals, but do not
  change behavior by caching values that can change during the operation.
- Avoid repeated `+` concatenation while building long strings. Use
  `char16_string`, `internal_text_output_stream`, or verified concatenation
  helpers. `stream.write(part1, part2)` avoids an intermediate combined string.
- Choose collections by required behavior: fixed vectors, growable ropes,
  sets for membership, and equality-based tables for string keys. Do not
  repeatedly intern strings merely to use identity-keyed tables. Consider
  streams/iterators instead of materialising large collections, especially
  detached records; check algorithmic growth and unnecessary deep copies.

## Components, XML, and graphics

- Use the existing component architecture when extending components.
  `sw_component` exposes properties, methods, and events through signatures
  and named interfaces; `component_framework` contains components and is
  itself a component. Prefer composition/forwarding to subclassing specialist
  components.
- Define the usual `:standard` interface with `define_interface()` and inherit
  the relevant superclass interface. Released interfaces are immutable:
  retain old interfaces and version incompatible replacements. Signatures
  and interface membership must match the implemented API.
- `def_property()` creates property accessors plus a signature.
  `define_property_signature()` creates only metadata: implement accessors
  and default handling separately. Avoid names already used by base methods
  such as `name`. Preserve validation when overriding generated setters.
- Declare event signatures and connect handlers through framework/component
  APIs. Events are synchronous, multicast by default, and handler ordering
  is unspecified. Handler errors propagate, unlike protected dependency
  notifications. Events requiring a result should be unicast and must still
  allow for `_unset` when unhandled.
- Use `component_installation_data` and `component_connection_data` when
  exposing contained component APIs. Forward lifecycle overrides to `_super`:
  loading hooks run once; activation hooks run each activation. Preserve
  superclass deactivation and termination so children are managed correctly.
- Use component message groups for user-visible text, including
  `external_name` and `component_description`. Follow existing action/databus
  APIs instead of coupling components directly to particular GUI controls.
- For XML input, prefer the `simple_xml` SAX parser; XML DOM / `swdom` is
  deprecated in the supplied release. `xml_output` handles structured output
  and templates; `urn_manager` provides URNs. Consult the specific API before
  choosing stream and parser details rather than inventing XML processing.
- Graphics targets such as `canvas`, `memory_canvas`, and `plot_window`
  share `drawing_surface_mixin` protocols. Reuse style-based drawing APIs;
  distinguish pixel and world coordinates. Consult `memory_canvas` /
  `raster_image` APIs and supported raster formats before exporting images.

## Validation and honest reporting

- Check source/load-list correspondence, exemplar and method ownership,
  parent-before-child order, pragma placement, encoding headers, and relevant
  API metadata. A diagnostics result with no errors is not proof that a Magik
  language provider analyzed the files.
- If the user prohibits running Magik or no compatible environment is
  available, still implement the requested work where feasible.
  Perform static validation only, do not execute the Magik code, and
  explicitly report that runtime loading remains unverified. Do not treat
  unavailable runtime verification as a reason to
  abandon an otherwise feasible implementation.
- When execution is permitted and available, use the project's established
  Smallworld loading workflow and report what actually ran. Do not claim that a
  module loaded without observing it. MUnit validation and execution are
  covered by [magik-munit-development](../magik-munit-development/SKILL.md).

## Source references

The supplied documents are in `G:\CopySource\EO_ACC\EO\doc` on this machine,
not in this repository. Locate equivalent documentation for other installations.
Each title below has the filename prefix
`Smallworld Geo Network Management - ` and suffix `.md`. This skill summarises
practical guidance rather than reproducing every API; consult the appropriate
reference for exact syntax, signatures, and release-specific details.

- Language and scope: *Variables, literals, assignments and symbols in Magik*;
  *Packages in Magik*; *Expressions and operators in Magik*;
  *Arguments and return values in Magik code*.
- Language reference: *Magik language reference - variable declarations*;
  *Magik language reference - syntactic elements*;
  *Magik language reference - special characters and keywords*;
  *Magik language reference - expressions, assignment and invocation*;
  *Magik language reference - defining procedures and methods*;
  *Magik language reference - compound statements*.
- Control flow: *Simple and compound statements in Magik*; *Loops in Magik*.
- Object design: *Object-oriented programming in Magik*;
  *Magik objects and classes*; *Behaviour common to all Magik classes*;
  *Magik components and component frameworks*.
- Delivery and style: *Organisation of Magik source code*;
  *Loading Magik code into a session*; *Naming conventions in Magik*;
  *Classification of Magik methods and classes*; *Designing efficient Magik code*.
- Specialist topics: *Reading and writing XML in Magik*; *Magik scripting*;
  *Introduction to graphics output in Magik*; *Magik–Java interoperability*.

Additional references for the existing stream, collection, and regex guidance:
*Creating a slotted exemplar*; *Input streams*; *Output streams*;
*Regular expressions*; *Conditions and condition handling*;
*Indexed collection classes*.
