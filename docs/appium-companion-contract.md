# Appium companion contract (cross-language)

Appium integrations are **companion packages**, not replacements for framework adapters
and not modules inside commons.

## Roles

| Layer | Responsibility |
|-------|----------------|
| Framework adapter (JUnit, Pytest, Mocha, XUnit, …) | Lifecycle, adapterMode 0/1/2, sync-storage, metadata, test run |
| Language commons / Core | TMS client, attachments/steps API, strategies |
| Appium companion | Session artifacts on FAIL + optional UI steps |

## Shared toggles

| Concept | Java | Python | JS (WDIO) | .NET |
|---------|------|--------|-----------|------|
| Screenshots on fail | `saveScreenshots(true)` | `save_screenshots(True)` | `saveScreenshots: true` | `SaveScreenshots(true)` |
| Page/XML source on fail | `savePageSource(true)` | `save_page_source(True)` | `savePageSource: true` | `SavePageSource(true)` |
| Driver logs on fail | `saveLogs(LogType, Level)` | `save_logs('driver')` | `saveLogs: ['driver']` | `SaveLogs("driver")` |
| Optional UI steps | `includeAppiumSteps(true)` | `include_appium_steps(True)` | `includeAppiumSteps` | `IncludeAppiumSteps(true)` |
| Bind session | `setDriver(driver)` / `AppiumDriverHolder` | `set_driver` / `AppiumDriverHolder` | WDIO `browser` / `setDriver` | `SetDriver` / `AppiumDriverHolder` |
| Capture on fail | `onFail()` | `on_fail()` (pytest hook) | `afterTest` service | `OnFail()` |

UI steps require an explicit `beforeCommand` / `afterCommand` (or language equivalent). The toggle alone does not intercept driver commands. Framework-adapter steps (`@Step`, `testit.step`, `[Step]`, Mocha `addSteps`) remain available and can wrap Appium UI steps.

## Packages

| Language | Package |
|----------|---------|
| Java | `testit-adapter-appium` |
| Python | `testit-adapter-appium` |
| JavaScript | `testit-adapter-wdio` |
| .NET | `TestIT.Adapter.Appium` (`Tms.Adapter.Appium`) |

## Non-goals

Companions must **not** implement adapter modes, sync-storage startup, test-run create/filter,
or annotation/metadata parsing. Those remain in the framework adapter + commons.
