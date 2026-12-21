# Cloud adapters swagger checklist (short)

Source of truth: regenerate from swagger. This mirrors `adapters-api-cloud-migration.md`.

## High

| Change | Action |
|--------|--------|
| Removed `GET /adapters/autoTests` | Use `POST /adapters/autoTests/search` |
| `WorkItemShortApiResult.iterations` removed | Drop mapping |
| `AutoTestCaseApiModel` split | `RelatedTestCaseApiModel` (`id`) vs `AutoTestCaseModel` (`globalId`) |
| `IterationApiResult` → `IterationModel` | Rename usages |
| `ParameterShortApiResult` → `ParameterShortModel` | + required `isDeleted` |

## Medium (new)

- `TestPlansApi`, `TestPointsApi`, `ProjectTestPlanAttributesApi`
- WI `PUT`, WI test-results history, Configuration by id
- Filters: `layers`, `layerSources`; WI `externalId`; entity `AutoTestCases`
- Autotest model: `autoTestCase`, `layer`

## Low

- `resetLayer` nullable on update
- `ParameterShortModel.isDeleted` required

## Usually no wrapper edits

Create/update autotest + send results models stay compatible if adapters already use search + layer create payload.

## Go wrappers

- `NewAutoTestUpdateApiModel` dropped required `resetLayer`; call `SetResetLayer(false)` to keep previous update payload.
- Keep `adaptersapi/layer_api_test.go` when replacing generated files.

## JS reserved ApiClient

After copying generated `src`, restore:
- `authentications.PrivateToken` (generator emits `'Bearer or PrivateToken'`)
- `applyAuthToRequest`: skip missing auth (`Cookies` is listed but not registered)

Without this, `BaseService` throws `Cannot set properties of undefined (setting 'apiKeyPrefix')` and every adapter e2e fails.
