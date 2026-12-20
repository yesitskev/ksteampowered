# Contributing to ksteampowered

Most of this client was machine-generated, and its models have been checked against only a small sample of live
responses. That shapes what is useful to contribute and what a contribution has to prove.

## What the project needs most

1. **Recorded fixtures.** Those under `src/test/resources/documented/` are hand-written. Replace one with a real
   response, moved to `recorded/`, and fix whatever the strict decoding then rejects.
2. **Wrong or missing response fields.**
3. **More endpoints.** [`.sources/steam-supported-api-list.json`](.sources/steam-supported-api-list.json) lists those
   Steam offers without a key; calling `getSupportedApiList` with one lists the rest.

## Rules

### 1. Always add tests

- A changed or added **response field** needs a fixture and an assertion on the mapped value.
- A changed **behaviour** needs a test that fails before your change and passes after.

Group tests with `@Nested` classes, name them in backticks, and separate arrange, act and assert with blank lines rather
than comments. Use `MutableClock` for anything time-dependent. Only `SteamPoweredLiveTest`,
which is skipped without an API key, may call the live API: everything else serves a fixture from `MockWebServer`.

```bash
make server-test-class TEST_CLASS=io.github.yesitskev.ksteampowered.RateLimiterTest
```

### 2. Prove a model change against a live response

Quote the endpoint and the fragment of JSON in the pull request. **Remove your API key, and any personal details of
other players, from everything you paste or commit.**

`SteamPoweredClient.DEFAULT_JSON` ignores unknown keys, because Valve adds fields without notice. The cost is that a
field missing from a model is dropped in silence, so `SteamPoweredResponsesTest` decodes every fixture with
`ignoreUnknownKeys = false`.

### 3. Disclose AI assistance

Name the model and version you used, in the pull request or in an `Assisted-by:` trailer. Do not present generated
output as hand-verified.

### 4. Leave `docs/` alone

It is Dokka output and is replaced on each run. Change the KDoc, or [`dokka/module.md`](dokka/module.md), and run
`make server-docs`.

### 5. Match the surrounding code

- Run `make server-format`. `make server-lint` is part of the build.
- KDoc on every public declaration, with `@property` rather than `@param` for a `val` constructor parameter.
- Name a JSON key with `@SerialName`; the Kotlin property is camel-cased.
- Every response property is nullable with a `null` default.

### 6. No claim of affiliation

This project is not affiliated with Valve Corporation. Do not add branding or wording that implies otherwise.

## Licence of contributions

By contributing you agree your contribution is licensed under the
[GNU General Public License v3.0](LICENSE.md).
