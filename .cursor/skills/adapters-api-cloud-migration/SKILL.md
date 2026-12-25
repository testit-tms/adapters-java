---
name: adapters-api-cloud-migration
description: >-
  Regenerate adapters OpenAPI clients from a new cloud swagger, copy into
  language adapters, validate wrappers, open generator + adapter MRs.
  Use when the user mentions cloud swagger, adapters-api migration,
  gen-adapters-api-*, last cloud support, or adapters-swagger-cloud-*.json.
---

# Adapters API cloud migration

## When

New `adapters-swagger-cloud-*.json` (or equivalent) must land in:

1. `gen-adapters-api-<lang>` → regenerate client → MR
2. `adapters-<lang>` → drop generated `src` into commons → fix **wrappers only** → bump version from last **cloud/main** release → MR

Checklist of schema breaks: `adapters-api-cloud-migration.md` (Python-authored). Prefer that over rediscovering diffs.
**Do not commit** that checklist into generator/adapter PRs — keep it local (e.g. `adapters-swift/.user/` or workspace notes).

## Paths (local)

Root: `C:\Windows.old\Users\taipoxin\Desktop\testit\github`

| Lang | gen | adapters | api-client | examples |
|------|-----|----------|------------|----------|
| Java | `java/gen-adapters-api-java` | `java/adapters-java` | `java/api-client-java` | `java/java-examples` |
| Python | `python/gen-adapters-api-python` | `python/adapters-python` | `python/api-client-python` | `python/python-examples` |
| .NET | `dotnet/gen-adapters-api-dotnet` | `dotnet/adapters-dotnet` | `dotnet/api-client-dotnet` | `dotnet/dotnet-examples` |
| JS | `js/gen-adapters-api-js` | `js/adapters-js` | `js/api-client-js` | `js/js-examples` |
| Kotlin | `kotlin/gen-adapters-api-kotlin` | `kotlin/adapters-kotlin` | `kotlin/api-client-kotlin` | `kotlin/kotlin-examples` |
| Go | `golang/gen-adapters-api-golang` | `golang/adapters-go` | `golang/api-client-golang` | `golang/go-examples` |
| Flutter | `flutter/gen-adapters-api-dart` | `flutter/adapters-flutter` | `flutter/api-client-dart` | — |
| Swift | `swift/gen-adapters-api-swift` | `swift/adapters-swift` | `swift/api-client-swift` | — |

Full table: `java/adapters-java/repositories.md`.

**Line:** cloud = `main` (no `-TMS-*` suffix). On-prem 6.0 = `feat/*-TMS-6.0` / tags `*-TMS-6.0` — do **not** mix unless asked.

## Procedure (per language)

### A. Generator

1. `git fetch && checkout -B feat/last-cloud-swagger origin/main` (or ticket name if given).
2. Copy swagger into `.swagger/`:
   - keep dated copy: `adapters-swagger-cloud-<dd-mm>.json`
   - **overwrite** `adapters-swagger-actual.json` (this is what `run.sh` reads via `FILE_NAME`).
3. Run `./run.sh` (Git Bash on Windows: `"C:\Program Files\Git\bin\bash.exe" -lc './run.sh'`). Needs JDK 11+.
4. Confirm: `new/` ignored; `src/` + docs updated; reserved `ApiClient`/`Configuration` re-applied by script (Java).
5. Commit swagger + generated `src` (+ docs/README if script touches them). Push + `gh pr create` → base `main`.

### B. Adapters

1. Branch from **latest cloud release tip** = `origin/main` (e.g. Java `4.2.8` → bump `4.2.9`). Prefer same ticket as Python if shared (`TMS-43732`).
2. Replace vendored client package only:
   - Java: `testit-java-commons/.../ru/testit/adaptersapi/` ← gen `src/main/java/ru/testit/adaptersapi/`
   - Python: `testit-python-commons/src/adapters_api/` ← gen `src/adapters_api/`
   - .NET: `TestIT.AdaptersApi/{Api,Client,Model}/` ← gen `src/TestIT.AdaptersApi/` (keep adapters `.csproj`)
   - JS: `testit-js-commons/src/adapters-api/src/` + `index.d.ts` ← gen `src/` + `index.d.ts` (keep adapters-api `package.json`). After copy, restore reserved `ApiClient.js`: `authentications.PrivateToken` (not `Bearer or PrivateToken`) and `if (!auth) return` in `applyAuthToRequest` — adapters call `authentications["PrivateToken"]`.
   - Go: `adaptersapi/*.go` ← gen `*.go` (keep `adaptersapi/layer_api_test.go`). `resetLayer` is no longer a constructor arg — keep `SetResetLayer(false)` on update.
3. **Do not hand-edit generated client** unless generator bug; fix **wrappers** (`TmsApiClient`, converters, listeners).
4. Grep wrappers (exclude generated package) for:
   - `adaptersAutoTestsGet` / `GET /adapters/autoTests` → use search POST
   - `AutoTestCaseApiModel` → `RelatedTestCaseApiModel` (id) vs `AutoTestCaseModel` (globalId) — not a rename
   - `IterationApiResult` / `ParameterShortApiResult` / `WorkItemShortApiResult.getIterations`
5. Compile / unit tests for commons (+ affected adapters).
6. Version bump all modules like prior cloud release. Commit, push, PR → `main`.
7. Do **not** add `adapters-api-cloud-migration.md` / swagger JSON / `.user/` notes to the adapter commit.

### C. Validate quality

- New APIs present: `TestPlansApi`, `TestPointsApi`, `ProjectTestPlanAttributesApi`, WI PUT, Configuration by id.
- Removed: `GET /adapters/autoTests`; WI short without `iterations`.
- Typical run path (create/update autotest + layer, send results) should still compile without wrapper changes (Python reference).

## Reference

- Breaking-field checklist: [reference.md](reference.md)
- Python exemplar PRs: adapters `#328` (`feat/TMS-43732-support-cloud`), gen commit `feat: last cloud swagger support` on `gen-adapters-api-python` main.
- Hard rule: never finalize test outcome via `PUT /testResults/{id}` — send-test-result / Work X only (unrelated to this bump, but do not “fix” status that way while touching clients).

## Ask if unclear

- Ticket id / branch name
- Target line if not cloud `main` (e.g. TMS-6.0)
- Whether api-client-* repos also need a bump (usually **no** — only adapters vendored client)
