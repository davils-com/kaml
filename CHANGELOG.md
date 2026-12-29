# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## 1.3.0 - 2026-12-29

### Added

- **`YamlSource.encoding` tells the encoding of a source.** It is the `YamlEncoding` detected from the bytes of the
  source, and `null` for a source created from text ([#4](https://github.com/davils-com/kaml/issues/4)).
- **`YamlViolationCodes.INVALID_FORMAT_OPTION`** is the code of an option `yamlFormatOptions` refuses. The code itself,
  `kaml.format.invalid-option`, is unchanged ([#3](https://github.com/davils-com/kaml/issues/3)).

### Changed

- **kaml builds on Kore 3.5.0, Kreate 5.12.2 and the pipeline of kotlin-workflow 2.2.0.**
  The JVM variants of every module now declare `org.gradle.jvm.version` 25, so Gradle refuses kaml on an older JDK when
  it resolves the dependencies and not at run time.
- **A failure of the platform passes through a predicate.** An `InterruptedException` that a key predicate of a redaction
  or a check of a custom tag throws on the JVM is thrown on and leaves the thread interrupted, instead of counting as
  a failure of the predicate. Every other exception is handled as before.

### Fixed

- **A `YamlDecodingException` shows a position only where it knows one.** The message for a node, whose text the format
  never sees, and for a text too long to index named line 1 and column 1 for every problem; it now leaves the position
  out. The ranges in `diagnostics` are unchanged ([#2](https://github.com/davils-com/kaml/issues/2)).
- **The documentation says what kaml does.** The KDoc of `YamlMerged.originOf` says that it never returns `null`, and
  the entries of 1.0.0 and 1.0.1 below are corrected ([#5](https://github.com/davils-com/kaml/issues/5)).

## 1.2.1 - 2026-12-17

### Fixed

- **Deep values no longer overflow the stack of a thread on Kotlin/Native** (#6). The walks over trees whose depth
  grows with the input keep their state on the heap through `DeepRecursiveFunction`, so a value within the hard limits
  is handled on every thread of every target, a worker of `Dispatchers.Default` with 512 KiB of stack included: the
  representer and the block and flow writers of the emitter of `kaml-core`; `toJsonElement` and `toYamlNode` of
  `kaml-serialization`; the layered merge, the diff, the redaction of a graph, JSON Merge Patch on a graph and on a
  syntax tree, the parser and the evaluator of JSONPath and the parsers and the compiler of I-Regexp and ECMAScript
  patterns of `kaml-document`; the reading of the typed model, the index, the evaluator and the canonical form behind
  `uniqueItems` of `kaml-schema`. Tests run each of these walks at its hard limit on a worker thread. What stays on
  the call stack is the encoding and decoding of a recursive serializable type by `kaml-serialization`, which runs
  through the serializers of kotlinx.serialization once per level; at the default `maximumDepth` of 256 it fits a
  worker thread of 512 KiB, and SECURITY.md names what a deeper value needs. The test of such a type at the hard limit
  needs about 2 MiB, so the test binary of `mingwX64` still reserves the 8 MiB that Linux and macOS give their main
  thread. The API is the one of 1.2.0.

## 1.2.0 - 2026-12-11

### Added

- **kaml runs on Kotlin/Native.** Every module is published for `linuxX64`, `macosArm64` and `mingwX64` beside `jvm`
  and `wasmJs`, with the same API and behaviour as on the other targets. A redaction tells nodes apart by their
  identity through buckets of the identity hash code of Kotlin/Native, compared by reference, as the `IdentityHashMap`
  of the JVM does. The general categories of Unicode that a `\p{…}` class of JSONPath and JSON Schema patterns reads
  come from runs of code points generated from JDK 25, which a test on the JVM compares with `Character.getType` for
  every code point. The Kotest specs of `commonUnitTest` run on the native target of the host, the
  JSON-Schema-Test-Suite included, and the tests of texts longer than a line map indexes now run on every target
  instead of the JVM only.
- **The Kotlin/Native toolchain is verified.** Kreate resolves LLVM, the sysroots, libffi and lldb for all three hosts
  through the repository of its settings plugin, checks them against `gradle/verification-metadata.xml` and installs
  them before the compiler runs, which never downloads anything itself. The locks and the verification metadata are
  the same on Linux, macOS and Windows.

### Changed

- **kaml builds with Kotlin 2.5.0 (Kotlin 2.5 language, API 2.4) on Kore 3.4.1, Kreate 5.10.0 and Gradle 9.9.4**, and
  its pipeline runs on kotlin-workflow 2.0.3, which checks `develop` on macOS as well, the only host whose tests reach
  `macosArm64`. The API stays at 2.4 because only the fallback of an exhaustive `when` at API 2.4 is filtered by the
  coverage engine. The Wasm tests run on Node.js 24.22.1, the version of the Kotlin Gradle plugin 2.5.0, with 4 GiB of
  heap. A floor lifts the OpenTelemetry API that the Swift export tool of `macosArm64` brings along to 1.67.0. Nothing
  kaml reads, writes or refuses changes, and the API of `kaml-core`, `kaml-document`, `kaml-serialization` and
  `kaml-schema` on the JVM and on Wasm is the one of 1.1.2.
- **kaml takes part in local development with Kreate.** While local mode is on, a build of Kore installed by
  `kreateLocalPublish` takes the place of the released one; the pipeline never uses one.
- **Deep values need a larger stack on Kotlin/Native.** At `YamlLimits.HARD_DEPTH` the encoding and decoding of
  `kaml-serialization` need between 1 and 2 MiB of stack in an optimised binary, the emitter of `kaml-core` up to
  768 KiB; the debug test binary needs up to 2 MiB for both. Windows reserves less for the main thread of an
  executable, so the test binary of `mingwX64` reserves 8 MiB, as Linux and macOS give their main thread. The default
  depth of 256 stays well within 1 MiB. SECURITY.md names the stack a deeper value needs.

## 1.1.2 - 2026-12-03

### Changed

- **kaml builds on Kore 3.0.0.** Kore 3.0.0 removes `contained`, which kaml never called; nothing kaml reads, writes
  or refuses changes, and the API of `kaml-core`, `kaml-document`, `kaml-serialization` and `kaml-schema` is the one
  of 1.1.1.
- **The entries of the version catalog are grouped and commented** after the layout of Kore.

## 1.1.1 - 2026-12-02

### Changed

- **kaml builds on Kore 2.5.2, Kreate 5.6.3 and Gradle 9.9.3**, and its pipeline runs on kotlin-workflow 1.1.4. Kore
  2.5.2 has the same API and behaviour as 2.5.0; nothing kaml reads, writes or refuses changes.
- **The code is free of IDE inspection warnings.** Values are declared in the constructor, collections are built with
  list builders and range checks use `in`; the API and the behaviour of `kaml-core`, `kaml-document`,
  `kaml-serialization` and `kaml-schema` are unchanged from 1.1.0.

## 1.1.0 - 2026-11-30

### Added

- **kaml-schema**, JSON Schema for kaml, built on kaml-core, kaml-document and kaml-serialization:
  - `jsonSchemaOf` derives a schema in draft 2020-12 from a `SerialDescriptor`: definitions in `$defs` by serial
    name, `null` through `anyOf`, enums, lists, maps with string or enum keys, the ranges of every number type,
    unsigned ones included, sealed and registered polymorphic types after the polymorphism of the `YamlFormat`, the
    names of `@YamlNames` and the lines of `@YamlComment` as `description`; `JsonSchemaExtension` adds keywords from
    the annotations of a property or a class.
  - The typed model `JsonSchemaNode`, `JsonSchemaObject` and `JsonSchemaBoolean`, with exact `JsonSchemaNumber`s,
    read from a node or text with `JsonSchemaNode.of` and `JsonSchemaNode.parse`, and built with `jsonSchema { }`.
  - `JsonSchemaRegistry` and `jsonSchemaRegistry { }` compile schemas of drafts 2020-12, 2019-09 and 7 to a
    `JsonSchema`, with resources and a `JsonSchemaLoader` for the documents a reference needs, never the network.
  - Validation with `unevaluatedItems`, `unevaluatedProperties`, `$dynamicRef` and `$recursiveRef`, exact
    arithmetic for numbers, patterns in linear time and the formats `date-time`, `date`, `time`, `duration`,
    `email`, `hostname` with IDNA A-labels, `ipv4`, `ipv6`, `uri`, `uri-reference`, `uuid`, `json-pointer`,
    `relative-json-pointer` and `regex`; results with typed `JsonSchemaErrorCode`s and the flag, basic and detailed
    output formats, `JsonSchemaDiagnostic`s on the syntax tree and `JsonSchemaHint`s for editors.
  - `JsonSchemaLimits` bound the nodes and depth of a schema, its documents, the depth, reference hops and steps of
    a validation, the errors of a result, patterns and the length of numbers, each with a hard ceiling.
  - `JsonSchemaAssociations` choose a schema by glob or by a `yaml-language-server` modeline.
  - The official JSON-Schema-Test-Suite runs on the JVM and on Wasm with an empty skip list.
- **The regular-expression engine of kaml-document reads the regular subset of ECMA-262** as well as I-Regexp:
  anchors, word boundaries, class escapes, non-capturing and named groups, lazy quantifiers and the escapes of the
  `u` flag, still in linear time. `LinearRegexp`, `RegexpSyntax` and `RegexpCompilation` in
  `com.davils.kaml.document.regexp` share it with the other Davils libraries as `@DavilsInternal` API; back
  references and lookaround are reported as unsupported and never run. JSONPath is unchanged.

## 1.0.1 - 2026-11-26

### Changed

- **kaml builds on Kore 2.5.0, Kreate 5.5.2 and Gradle 9.9.2**, the versions every Davils library of this round shares, so
  an application that uses several of them resolves a single Kore. Nothing kaml reads, writes or refuses changes.
- **kaml uses the structures of Kore**, since Kore 2.3.1 on the way to this release. The structures keyed by input, the work budget of `kaml-document` and the shortest
  text of a float now come from Kore: `OrderedIndex`, `OrderedMap` and `OrderedSet` find keys by comparison and never
  by hash code, `WorkBudget` counts the steps of a query, a merge, a diff, a patch or a redaction, and
  `ShortestDecimal` gives the digits of a float alike on the JVM and on Wasm. kaml drops its own copies of them; what
  it reads, writes and refuses is unchanged, and an excess still ends with a `YamlDocumentLimitException` that names
  the limit.

## 1.0.0 - 2026-11-20

The first version of kaml: the YAML library of Davils as an open source library under the Apache License 2.0, for
Kotlin on the JVM and on `wasmJs`, built with Kreate 5.3.0 on Kore 2.1.1 and published to `https://repo.davils.com`.
The code comes from the YAML stack of an internal Davils project and is hardened for use with untrusted input on the
way.

### Added

- **The build** of kaml with Kreate 5.3.0: one convention plugin per concern, strict dependency locking and
  verification, Detekt with every rule, Kover at 97 %, the API and semver check, Trivy and the assurance gate.
- **The YAML model.** Tags, anchors that refuse names YAML does not allow, versions, tag directives and the styles
  of scalars and collections.
- **The node model.** Immutable scalars, sequences, mappings, documents and streams whose depth is bounded, mappings
  without duplicate keys, typed accessors that return `null` on overflow and builders.
- **Tag resolution** with the failsafe, JSON, core and YAML 1.1 schemas and custom schemas, by hand-written linear
  scanners instead of regular expressions.
- **The event stream** of the YAML specification.
- **The emitter** for nodes and events, with comments, whose output parses back to the same graph and cannot be
  injected, within an output limit.
- **The `Yaml` facade** that reads YAML 1.2 and 1.1 from strictly decoded UTF-8, UTF-16 or UTF-32 through a
  lossless, stack-safe parser and a composer that charges every budget while it works, so a billion laughs document
  fails at its budget.
- **The lossless syntax tree** with incremental reparsing and a typed view, which no limit can be bypassed through.
- **The editor**, which changes values, keys and comments of a document as text edits that keep the rest of it and
  what its aliases refer to, and cannot inject YAML.
- **The formatter**, which refuses every change that would change the meaning of a document or make it longer than
  the output limit.
- **`YamlFormat` for kotlinx.serialization** with its configuration and DSL, naming strategies, polymorphism by
  property, local tag or wrapper through the public structure protocol and a closed registry of serializers, the
  annotations `YamlComment`, `YamlFlow`, `YamlNames` and `YamlStyle`, and positioned diagnostics through
  `decodeOrFailure` and `decodeAll`. Decoding applies `YamlLimits` to every node graph, also one built in code,
  refuses names that collide and keys given twice, checks every number against the range of its type, and never
  echoes input or the message of a serializer: a refused value is shown in a message only when `isValueQuoted` asks
  for it.
- **Conversion between `YamlNode` and `JsonElement`** of kotlinx.serialization.json, within `YamlLimits`, refusing
  keys that are not strings or are given twice.
- **JSON Pointer** (RFC 6901) on the node graph and on the syntax tree, where a duplicate key resolves to
  its first occurrence, with a length limit, `YamlLimits.maximumPointerLength`.
- **A linear-time I-Regexp engine** (RFC 9485) for `match` and `search` of JSONPath, with bounded patterns,
  programs and steps.
- **JSONPath** (RFC 9535) with nesting, step and result budgets; a query beyond a budget fails instead of
  answering in part.
- **JSON Patch** (RFC 6902) and **JSON Merge Patch** (RFC 7396) on the node graph and in place on the syntax tree, and
  diffs on the node graph, within an operation limit and the node budget.
- **Layered merges** with the origin of every value, merging sequences by key through an ordered index that
  colliding hash codes cannot slow down.
- **Redaction that fails closed**: broken documents are refused, targets behind aliases, merge keys and
  duplicates are redacted, the replacement is literal and no secret reaches a message.
- **Limits and diagnostics.** `YamlLimits` bounds the input, the depth, the nodes, the alias expansion, the anchors,
  scalars, collections, documents, numbers, diagnostics and the output, each with a hard ceiling; `YamlDiagnostic`
  carries a code, a range, a severity and an escaped message.

### Security

- **An independent security audit** of the parser and composer, the emitter, the syntax tree, the editor and the
  formatter, `kaml-document`, `kaml-serialization` and the build found 60 problems before the first release; every
  one is fixed, mitigated within a limit or named under Known Limitations in `SECURITY.md`, and every fix ships with
  a test that reproduces the problem.
- **No input decides the complexity.** Long lines, comment runs, mapping keys, merge keys, anchor names and tag
  handles with colliding hash codes, nested repeats of an I-Regexp, filters, huge numbers, wide patches, merges and
  diffs are linear or O(n log n), and every step of a query, a patch and a redaction is charged to a budget.
- **Redaction fails closed** also for duplicates the composer drops, secrets reused as keys through anchors, keys
  that are collections, comments on the lines of a redacted entry and aliases to anchored keys.
- **Emitted and edited YAML cannot be injected**, also not through a flow scalar that starts with `?` or `:`, a
  comment, a tag or an anchor, and an incremental reparse always gives the same tree as a full parse.
- **Fail closed** on malformed tags, a byte order mark inside a document, U+FFFE and U+FFFF from escapes, a float
  too large for a double and a throwing callback of a custom schema; values, limits and options built from Java
  are validated in their constructors.
- **The build** resolves only released, signed artifacts of Kore and only the `kotlin-dsl` plugin from the Gradle
  Plugin Portal, asks no key server, and its sources hold no invisible or right-to-left characters.
