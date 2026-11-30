# JSON-Schema-Test-Suite

The conformance tests of kaml-schema run the official
[JSON-Schema-Test-Suite](https://github.com/json-schema-org/JSON-Schema-Test-Suite) on the JVM and on Wasm under
Node.js, pinned at the tag `Test-JSON-Schema-Acceptance-1.039`.

## What is included

- every required test file of `tests/draft7`, `tests/draft2019-09` and `tests/draft2020-12`;
- from `tests/<draft>/optional/format`: `date`, `date-time`, `duration`, `ecmascript-regex`, `email`, `hostname`,
  `ipv4`, `ipv6`, `json-pointer`, `regex`, `relative-json-pointer`, `time`, `unknown`, `uri`, `uri-reference` and
  `uuid`, run with format assertion on;
- every file of `remotes`, served at `http://localhost:1234/` by the loader of the tests;
- the meta-schemas of draft 7, 2019-09 and 2020-12 from
  [json-schema-org/json-schema-spec](https://github.com/json-schema-org/json-schema-spec), served at their own URIs
  by the same loader, because kaml-schema bundles no meta-schema.

The formats `idn-email`, `idn-hostname`, `iri`, `iri-reference` and `uri-template` are not implemented, so their
optional files are left out; kaml-schema treats them as annotations. The other optional files of the suite, such as
`bignum` and `non-bmp-regex`, are not part of the pinned copy.

## Where the data lives

So that the same data runs on both targets without reading files, the documents are kept as Kotlin sources in
`kaml-schema/src/commonUnitTest/kotlin/com/davils/kaml/schema/conformance/fixture`: `Draft7Cases.kt`,
`Draft201909Cases.kt` and `Draft202012Cases.kt` hold the test files by their path below the draft folder,
`RemoteDocuments.kt` the remotes by their URI and `MetaSchemaDocuments.kt` the meta-schemas by their `$id`. Each
document is the JSON of the original file re-encoded on one line with `json.dumps(document, ensure_ascii=True,
separators=(", ", ": "))`; its content is unchanged. `JsonSchemaTestSuiteTest` checks the number of cases of each
draft against the pinned copy: 1,504 for draft 7, 1,917 for 2019-09 and 1,957 for 2020-12.

Cases that kaml-schema cannot pass by design would be listed in `Skipped.kt` with a reason each; the list is empty.

## Licenses

The test suite is published under the MIT license in [LICENSE](LICENSE). The meta-schemas are published by the JSON
Schema project under the Revised BSD License; both are reproduced in `THIRDPARTY.md` at the root of the repository.
