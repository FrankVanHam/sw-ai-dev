---
name: magik-java-interoperability
description: Design, implement, package, and validate Java libraries exposed to GE Smallworld Magik through the supported Magik-Java interoperability APIs and OSGi.
---

# Magik–Java interoperability

Use this skill when exposing Java code or third-party Java libraries to a
Smallworld Magik session, or when debugging their annotations, conversions,
OSGi packaging, or module loading. This guidance follows the Smallworld
Magik–Java interoperability documentation for Core Spatial Technology 5.3 and
later. Verify behavior against the actual target installation and its
`com.gesmallworld.magik.commons` and `com.gesmallworld.magik.interop` JARs;
do not assume every release has identical APIs.

For Magik implementation, source organization, and module loading, also follow
the repository's [Magik development](../magik-development/SKILL.md) and
[Smallworld product and module](../sw-product-module/SKILL.md) guidance.
For Magik-side MUnit tests, test-module layout, fixtures, discovery, and
execution, follow
[magik-munit-development](../magik-munit-development/SKILL.md).
Java/JUnit wrapper tests remain covered by this skill.

## Core model

- Java interoperability lets Magik call annotated Java procedures and methods
  in the same address space. Use the supported annotations and conversion
  helpers rather than relying on undocumented Java/Magik representation
  details.
- A `@MagikExemplar` class becomes a Magik exemplar. Annotated methods become
  its Magik methods. Java fields are not directly accessible from Magik; expose
  the required state through methods.
- Magik/Java conversion helpers support documented primitive-like values and
  vectors, not arbitrary Magik objects with slots. Convert components such as
  ropes or slotted exemplars into supported basic values before passing them
  to Java.
- An arbitrary Java object can be returned to Magik and passed to other Java
  methods, but Magik does not thereby gain direct access to that object's Java
  methods. Provide a Magik exemplar wrapper when Magik needs an explicit API.
- Exemplars created with `@MagikExemplar` cannot be cloned with Magik's
  `_clone`. For stateful instances, provide an explicit Magik `new()` method.

## Annotations and method signatures

Interop annotation types are in
`com.gesmallworld.magik.commons.interop.annotations`:

- `@MagikProc(@Name("name"))` exposes a procedure. Its Java method must be
  `public static`. The first `Object` argument represents the procedure;
  subsequent `Object` arguments are the Magik arguments.
- `@MagikExemplar(@Name("name"))` exposes a class as an exemplar. `@Name` can
  specify `pkg`; it defaults to `sw`. Specify `pkg` explicitly when exposing
  into a non-default package.
- `@ExemplarInstance` nominates the public static method that returns the
  exemplar's initial Java-backed instance. It is called once when the class is
  loaded.
- `@MagikMethod("selector()")` exposes a method on the exemplar. The Java
  method must be `static` or `final`. A static Magik method receives the
  exemplar as its first argument. A final instance method does not receive a
  `self` argument. Prefer final instance methods for operations on a wrapper's
  own Java state.
- Do not rely on inherited Java methods being discovered on a Magik exemplar.
  Declare an annotated final override on each concrete exemplar class and
  delegate to `super` to keep shared logic in the base class. The corresponding
  base method must be non-final and unannotated.
- `@Optional` marks optional Magik arguments. An omitted argument is received
  as Java `null`; handle that explicitly according to the method contract.

The `@Name` string on `@MagikMethod` is the Magik selector. Preserve
parentheses, for example `"new()"`, `"parse()"`, or `"set_level()"`, and use
the intended Magik spelling rather than assuming Java camel-case names are
exposed automatically.

### Magik classification and documentation

Use `@MagikPragma` and `@MagikDocumentation` on Java-backed exemplars and
Magik-facing methods to supply their Magik classification and documentation.
Choose the classification level and topics for the actual interface, following
the Magik development skill; `restricted` is a classification, not access control.
For public `basic` or `advanced` methods, describe the operation, inputs,
return value, and relevant side effects and errors. Keep the text consistent
with the implementation. JavaDoc alone does not supply these annotations.

These annotations provide metadata; `@MagikExemplar` and `@MagikMethod` still
define the Magik-facing exemplar and selector. For example, the MCP wrapper
uses the following pattern:

```java
import com.gesmallworld.magik.commons.interop.annotations.MagikDocumentation;
import com.gesmallworld.magik.commons.interop.annotations.MagikExemplar;
import com.gesmallworld.magik.commons.interop.annotations.MagikMethod;
import com.gesmallworld.magik.commons.interop.annotations.MagikPragma;
import com.gesmallworld.magik.commons.interop.annotations.MagikPragma.ClassifyLevel;
import com.gesmallworld.magik.commons.interop.annotations.Name;
import java.io.IOException;

@MagikExemplar(@Name(value = "mcp_server", pkg = "user"))
@MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
@MagikDocumentation(documentation = "Controls the loopback MCP server.")
public class McpServerExemplar {
    @MagikMethod("start_bridge()")
    @MagikPragma(classifyLevel = ClassifyLevel.RESTRICTED, topics = {"mcp"})
    @MagikDocumentation(documentation = "Starts the authenticated loopback bridge listener.")
    public final void startBridge() throws IOException {
        server.startBridge();
    }
}
```

The method body is illustrative; the real wrapper owns `server` and declares
its initializer and constructor selector. Verify annotation support and
metadata discovery against the target installation and loaded bundle.

Typical wrapper pattern:

```java
@MagikExemplar(@Name("example"))
public class Example {
    private final SomeJavaType _value;

    public Example(SomeJavaType value) {
        _value = value;
    }

    @ExemplarInstance
    public static Example initialiseExemplar() {
        return new Example(createInitialValue());
    }

    @MagikMethod("new()")
    public static Example _new(Object self) {
        return new Example(createInitialValue());
    }

    @MagikMethod("update()")
    public final void update(Object argument) {
        String value = MagikInteropUtils.fromMagikString(argument);
        // Use the converted value through the wrapped Java API.
    }
}
```

Keep the exemplar instance initializer and explicit constructor method
consistent with the object's lifecycle. The initializer provides the exemplar
object; `new()` creates an independent instance when the Magik caller needs
state. The sample's Java helper is illustrative and must be replaced with a
real API.

### Java inheritance and Magik method discovery

Java inheritance does not automatically expose superclass methods on a
Java-backed Magik exemplar. This was observed when `MDDocument` inherited
`MDNode.getNext()`: Java callers could invoke it, but Magik callers could not
invoke `get_next()` on `md_document`.

- Keep the implementation and validation in the shared Java base class.
  Its overridable methods must be non-final and unannotated.
- On every concrete `@MagikExemplar` subclass, explicitly declare each shared
  Magik operation with `@Override`, the exact `@MagikMethod` selector, and
  `public final`. Delegate directly to the corresponding `super` method,
  returning its result when applicable. Do not copy the implementation.
- Include generic/fallback wrappers, not just named node types. In this
  repository, all shared navigation, editing, and `to_string()` operations must
  be declared on every concrete Markdown node wrapper, including `MDGenericNode`.
- Keep Java-only implementation accessors such as `getNode()` unannotated.
  They supply the wrapped library object; Magik-facing navigation returns
  annotated wrappers rather than raw CommonMark nodes.

For example, the implementation stays in `MDNode`:

```java
public MDNode getNext() {
    return wrap(getNode().getNext());
}
```

Each concrete wrapper declares the forwarding entry point:

```java
@Override
@MagikMethod("get_next()")
public final MDNode getNext() {
    return super.getNext();
}
```

Adding a shared operation requires updating every concrete exemplar's
forwarders, not only the base class. These declarations are required interop
entry points, not redundant code to remove during refactoring.

## Conversion, results, and errors

Use `com.gesmallworld.magik.interop.MagikInteropUtils` at the Magik boundary:

- `fromMagikBoolean`, `fromMagikInteger`, `fromMagikLong`,
  `fromMagikBignum`, `fromMagikDouble`, and `fromMagikString` convert inputs.
  The documented overloads with a non-null default value accept `null` and
  return that default; the overloads without defaults reject null and
  incompatible types with `IllegalArgumentException`.
- Passing Magik `_unset` to Java arrives as `null`. Do not accidentally treat
  that as a valid string, integer, or other required value.
- Convert return values when their Magik type matters:
  `toMagikBoolean`, `toMagikInteger`, `toMagikDouble`, `toMagikBignum`,
  `toMagikString`, or `toMagikSymbol`. String, symbol, and bignum conversions
  reject a null result.
- Use `toMultipleResults` when a procedure or method must return multiple
  Magik values; convert each result first.
- For vectors, use `MagikVectorUtils.getByteArray`, `getShortArray`,
  `getIntArray`, `getLongArray`, `getFloatArray`, `getDoubleArray`, or
  `getObjectArray`. Convert each entry of an object vector with the relevant
  `MagikInteropUtils` helper. `createMagikVector` creates a new Magik vector
  from a supported Java array. The documented array APIs do not support
  Magik unsigned `byte_vector`, `short_vector`, or `integer_vector`.
- Conversion failures and other Java exceptions surface in Magik as
  `java_error`, with `:exception_type` and `:message` pseudo-slots. Preserve
  useful Java exceptions; do not silently catch conversion or library errors
  or return success-shaped fallback values. Translate them into a project
  condition only when the Magik API calls for that behavior.

For parameters that intentionally accept multiple Magik types, try supported
conversions in a deliberate order and catch only `IllegalArgumentException`
to distinguish a type mismatch. Do not use this pattern to hide unrelated
failures.

## OSGi and Smallworld loading

Magik interoperability libraries are OSGi bundles. The bundle manifest needs
appropriate values for:

- `Bundle-Name`
- `Bundle-SymbolicName`
- `Bundle-Activator:
  com.gesmallworld.magik.interop.JavaToMagikActivator`
- `Import-Package`, including the versioned interoperability annotation and
  runtime packages
- `Export-Package`, for the Java package(s) the bundle makes available

Check the generated JAR manifest; do not assume that compiling Java or
creating a plain JAR makes the library loadable by Smallworld.

The Felix warning that `JavaToMagikActivator` is imported rather than contained
in the bundle is expected for this Smallworld interop setup and can be ignored
when the matching interop bundle supplies the imported package at runtime.
It does not confirm that the bundle resolves or loads successfully.

Place the interoperability JAR and required third-party OSGi bundles in the
layered product's `libs` directory. Add external packages used by the Java
code to the interoperability bundle's imports, and ensure the corresponding
provider bundles are available. Third-party JARs that are not already
OSGi-compatible can be wrapped with `bnd.jar`; assign a distinct bundle
symbolic name to each wrapped bundle.

Associate the bundle with the Magik module using `requires_java` in that
module's `module.def`, naming the bundle's `Bundle-SymbolicName`. Loading the
module loads the Java library and registers its procedures/exemplars. The
interop library cannot be loaded directly from the Magik command line.
`osgi_bundle_manager.all_bundles()` can help confirm bundle discovery and
registration. Follow the normal product/module installation and loading
workflow as well; bundle presence alone does not establish that the module
loaded successfully.

## This repository's Java project

The Markdown integration in this repository is under
`ai_dev_prd/modules/markdown/java/markdown`:

- Maven coordinates are `com.fvh.sw.markdown:markdown`, and Java sources use
  package `com.fvh.sw.markdown`.
- The current POM targets Java 17 and depends on the locally installed
  Smallworld 5.3.6.1-80 `commons` and `interop` artifacts, plus CommonMark
  0.33.0. Check the target Smallworld Java version before changing the compiler
  target or dependency versions.
- The Felix Maven Bundle Plugin configures the Smallworld interop activator,
  exported application package, and interop package imports. When adding a
  Java dependency, verify its packages are available as OSGi bundles and that
  the generated manifest imports them; declaring a Maven dependency alone
  does not guarantee OSGi runtime resolution.
- The `package` phase copies `${project.build.finalName}.jar`, CommonMark and
  GitHub extension JARs, and the autolink runtime dependency into
  `ai_dev_prd/libs`. Build from the project directory with `mvn package`.
- If Maven cannot resolve the Smallworld artifacts, install the matching
  `com.gesmallworld.magik.commons` and `com.gesmallworld.magik.interop` JARs
  from the target installation into the local Maven repository. Follow the
  repository README's `mvn install:install-file` examples and keep artifact
  versions aligned with the installation.

Follow current wrapper conventions, but inspect neighboring code before
assuming every wrapper has the same API:

- Keep the CommonMark object in a private final field and accept it through a
  Java constructor. Expose a narrow `getNode()` or equivalent only when
  another wrapper must compose or render that object.
- `MDNode` is the shared base for the concrete CommonMark node wrappers and the
  generic `MDGenericNode` (`md_node`) wrapper. Each concrete wrapper declares
  final, annotated overrides delegating to the unannotated, non-final base
  methods. Navigation returns typed wrappers for built-in and supported GitHub
  extension nodes, generic wrappers for other node types, or null (Magik
  `_unset`) for absent nodes.
  Editing methods validate the wrapper type and reject cycles before delegating
  through `getNode()`.
  CommonMark moves inserted nodes from their previous parent. Sibling insertion
  requires a parent. Visitors and source spans are not exposed. Nullable
  properties preserve null as Magik `_unset`; deprecated Java `char` accessors
  use one-character Magik strings.
- `MDParser.parse()` converts a Magik string using `fromMagikString` and
  returns an `MDDocument`. `MDMarkdownRenderer.render()` validates the
  document wrapper and converts the rendered Java string with `toMagikString`.
  Both enable the GitHub preset by default. Markdown rendering may normalize
  source formatting; the preset does not enable inline-footnote parsing.
- `MDHeading.set_level()` converts its argument with `fromMagikInteger`.
  CommonMark itself accepts the resulting integer; add range validation only
  when the exposed API explicitly requires a level range.

Use Java unit tests for wrapper behavior: valid conversions, invalid or null
arguments, returned wrapper types, tree structure, and meaningful parser /
renderer behavior. Test the actual Magik conversion helpers when the
Smallworld dependency is available.

For shared wrapper APIs, add a reflection-based regression test using
`getDeclaredMethod()` on every concrete exemplar class. Check that each
operation is declared there, has the correct `@MagikMethod` selector, and is
public and final. `getMethod()` or successful Java calls alone cannot detect
this discovery failure because they include inherited methods. Retain behavioral
tests for delegation results and validation.

Run the narrow Maven test selection while
iterating and `mvn package` before relying on the product JAR; verify it was
created in the product `libs` directory and matches the built JAR. Java unit tests do not verify
Smallworld's OSGi resolution, Magik annotation discovery, or module loading.
After rebuilding and loading the updated bundle in Smallworld, exercise the
selectors on each exemplar, including navigation through generic wrappers.
Report those runtime checks as unverified unless they were actually performed
in a compatible Smallworld session.

## Reference

The interoperability rules above summarize the supplied Smallworld document,
*Smallworld Geo Network Management – Magik–Java interoperability*, Core
Spatial Technology 5.3 and later, last updated 10 October 2022. Consult the
installed Smallworld release's documentation and API JARs for authoritative
signatures and version-specific behavior.
