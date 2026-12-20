---
name: magik-munit-development
description: Create, refactor, review, and validate GE Smallworld Magik MUnit tests and test modules, including test_case exemplars, assertions, fixtures, temporary files, tests_modules metadata, discovery, execution, and honest reporting.
---

# Magik MUnit development

Use this skill for Smallworld MUnit test development, test-module organisation,
test discovery, and test execution. It is the central source for these tasks.
Check the target Smallworld release and its installed MUnit implementation
before assuming a runner API or command is available.

## Boundaries and related skills

- Follow [magik-development](../magik-development/SKILL.md) for Magik syntax,
  packages, classification, documentation, encoding, and resource-safety rules.
  Custom test source uses the `user` package; `sw` is reserved for GE Smallworld.
- Follow [sw-product-module](../sw-product-module/SKILL.md) for general product
  registration, module definitions, dependencies, and load-list mechanics.
  Test-specific placement and metadata belong in this skill.
- Follow [magik-java-interoperability](../magik-java-interoperability/SKILL.md)
  for Java wrapper implementation, annotations, conversions, OSGi packaging,
  and Java/JUnit tests. MUnit tests exercise the Magik-facing API; passing Java
  tests is not a substitute for them.

## Inspect before adding tests

1. Read the production module and its public API, relevant load lists, and
   existing tests. Reuse the nearest suitable test module and helpers.
2. Locate actual MUnit examples and the framework used by the target
   installation. The local examples use `munit_base` and `test_case`.
   Do not assume the framework module is named `munit`.
3. Identify the required behavior and a small set of cases that would fail
   without the implementation or fix. Include relevant boundaries and errors;
   avoid tests of constants, trivial accessors, or language behavior alone.
4. Keep code-only tests independent of databases and GUI applications unless
   the behavior genuinely requires those facilities.

## Test-module layout

Place test modules under `<product>/tests/modules/`. The `tests` folder is a
sibling of the product's production `modules` folder:

```text
<product>/
    product.def
    modules/
        example_feature/
    tests/
        modules/
            example_feature_test/
                module.def
                load_list.txt
                source/
                    load_list.txt
                    example_feature_test.magik
```

- Do not place test modules in the production `modules` tree or add test-only
  dependencies to the production module.
- Keep the test module's root `load_list.txt`, even when empty. When source is
  present, it normally contains `source/`; the source load list names each
  Magik file without its extension. Preserve dependency and parent-before-child
  load order.
- Inspect the installation's test-product registration and discovery setup.
  A `tests/modules` directory alone does not establish that Module Manager can
  find it. Preserve an existing nested test-product arrangement when present;
  do not invent product definitions or assume registration from directory names.

## Dependencies and test metadata

The following follows the local Markdown test-module pattern. Substitute the
real production module, test exemplar, topics, and runner-supported arguments:

```text
example_feature_test 1

description
    Tests the example feature.
end

requires
    example_feature
    munit_base
end

tests_modules
    example_feature
end

test
    name example_feature
    topics munit,feature
    framework munit
    args example_feature_test
end
```

- `requires` includes the tested functionality and the actual framework module.
  Add other direct dependencies only when the tests need them.
- `tests_modules` names production modules under test, not test exemplars.
- In the documented metadata, `name` identifies the module to test and
  `topics` is a comma-separated selection of test tags.
- `framework` selects the runner. If omitted, the default is Magik, not MUnit.
  `args` is runner-specific: the local MUnit example supplies a test exemplar.
  Verify that convention against the target runner before relying on it.
- An `args` value is one string from the first to the last non-space character;
  the keyword may occur more than once. For the default Magik framework,
  `args` is the complete Magik command to evaluate.

## Test cases, fixtures, and assertions

- Define a test exemplar inheriting from `test_case`, or an established
  project-specific subclass when its extra facilities are actually needed.
  Name test methods `test_...` and keep helpers private where appropriate.
- Use the framework's assertions, including `assert_equals(expected, actual)`,
  `assert_true(...)`, `assert_unset(...)`, and `assert_not_unset(...)` as
  supported by the target installation. Check that results exist before
  navigating or dereferencing them.
- Do not make assertions conditional on results being present: an unexpected
  `_unset` must fail rather than skip the check. Let unexpected conditions
  propagate to MUnit instead of catching them and returning success.
- Allocate fresh mutable fixture state for each test. When overriding
  `set_up()` or `tear_down()`, preserve the superclass lifecycle.
- Compare structures and attributes as well as text. For document trees, check
  node types, order, heading levels, literal content, child counts, and end
  boundaries. Do not compare `class_name` strings as a substitute for type
  protocols.
- Wrapper navigation may return a new wrapper around the same underlying
  node. Do not assume Magik wrapper identity is stable across navigation.
- The `magikscript` module's `simple_obj`, `simple_spy`, and `simple_fake`
  helpers are test-only facilities. Consult their class comments before using
  `obj()`, `spy()`, or `fake()`; do not use them in production code.

## File tests and round trips

- Use the established temporary-file facility. The local examples use
  `system.create_temp_file("descriptive-name.md")`; do not replace it with a
  shared fixed path.
- Protect the temporary file immediately after acquisition and remove that
  exact path with `system.unlink(path)` in the outer `_protection` block.
  Protect each owned stream with a nested `_protect`/`_protection` block and
  close it before file deletion, including on assertion failures.
- Specify the intended stream encoding, such as `:utf8`. Include meaningful
  non-ASCII content when testing encoding; Magik character literals such as
  `%u00E9` and `%u4E2D` allow an ASCII-only source fixture.
- Test readers with independently written input, not only output from the
  matching writer. Test writers by inspecting the output independently of the
  matching reader. Add a structural round trip as a separate test so reader
  and writer defects cannot simply cancel each other out.
- Cover relevant format boundaries, including input without a final newline.
  `get_line()` is useful for logical-line checks but cannot establish exact
  newline bytes or the presence of a final newline. Use an appropriate exact
  comparison only when those properties are part of the requirement.
- Avoid unnecessary production APIs solely for constructing fixtures. A test
  can obtain nodes through an existing parser when that suits the scenario.

## Discovery, execution, and honest validation

1. Statically check module names, dependencies, metadata blocks, source/load-list
   correspondence, package declarations, encoding headers, pragma placement,
   method ownership, and resource cleanup. Check for stale paths after moves.
2. A diagnostics result with no errors is not proof that a Magik language
   provider analyzed the files, nor that any MUnit tests ran.
3. When execution is permitted and the compatible products are available,
   register the products and load the test module through Module Manager.
   For this repository, the load command is:

   ```magik
   sw_module_manager.load_module(:sw_markdown_test)
   ```

4. Run the relevant test selection with the installation's established MUnit
   runner. Loading the module alone is not test execution. Do not invent a
   command-line runner invocation from a guessed API.
5. For Java-backed functionality, use the rebuilt bundle and exercise the
   actual Magik selectors, including generic-wrapper navigation. Follow the
   interoperability skill for the annotation-discovery failure and its fix.
6. If execution is prohibited or a compatible environment is unavailable,
   implement the tests and perform static validation. Explicitly report that
   module loading and MUnit execution remain unverified. Never claim that tests
   passed without observing their execution and results.

## Repository examples and lessons

- [Markdown test module](../../../sw_markdown_prd/tests/modules/sw_markdown_test/module.def):
  separate test dependencies, `tests_modules`, and MUnit runner metadata.
- [Markdown test source](../../../sw_markdown_prd/tests/modules/sw_markdown_test/source/md_markdown_test.magik):
  independent reader/writer tests and a structural round trip for heading
  levels 1 and 6, plain text, UTF-8 content, and input without a final newline.
- The test module was moved out of the production modules tree into
  `sw_markdown_prd/tests/modules/sw_markdown_test`; retain that separation for
  future tests.
- When introduced, these Magik tests were statically checked without an
  observed MUnit run. Treat them as implementation examples; verify discovery
  and execution in the target installation rather than assuming they pass.
