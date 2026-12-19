# Improvement & Hardening Index (`shadcn/improve`)

Tracks high-leverage security, performance, reliability, and release-engineering improvements executed against Holoo Plus (`ir.holoonext.app`).

| ID | Category | Title | Priority | Status | Verification |
|---|---|---|---|---|---|
| **SEC-01** | Security | App lock cold-start gate, 30s background re-lock, `FLAG_SECURE` while locked, `BIOMETRIC_STRONG`, off-main PBKDF2 & persistent lockout | P0 | DONE | GitHub Actions `build-and-test` |
| **SEC-02** | Security | `BackupCrypto` `HPLUS2` full-header GCM AAD, 210k iterations & key buffer zeroing | P0 | DONE | `CryptoAndExportTest.aesGcmHeaderTamperingIsRejected` |
| **SEC-03** | Security | Bounded backup/HDB reads, pre-wipe validation, SQLite magic check, table allowlist & stale export cache cleanup | P0 | DONE | GitHub Actions `build-and-test` |
| **SEC-04** | Security | Private lock-screen notifications (`VISIBILITY_PRIVATE` + `publicVersion`), singleton DB reuse & `EXTRA_IS_SENSITIVE` clipboard | P1 | DONE | GitHub Actions `build-and-test` |
| **SEC-05** | Security | CSV formula-injection neutralization preserving numeric amounts | P1 | DONE | `CryptoAndExportTest.csvNeutralizesFormulaInjectionWhileKeepingNumbers` |
| **SEC-06** | Security | `MathExpressionEvaluator` length (128) and recursion depth (32) caps | P1 | DONE | `MathExpressionEvaluatorTest.rejectsDeepNestingAndOversizedExpressionsWithoutCrash` |
| **SEC-07** | Supply Chain | Least-privilege CI permissions, `persist-credentials: false`, step-scoped signing env, keystore cleanup & `apksigner verify` | P0 | DONE | GitHub Actions `release-build` |
| **IMP-01** | Performance | Memoize `associateBy`/`groupBy` lookup maps in Compose screens (`DashboardScreen`, `ChecksLoansScreen`, `MoreAndPlanningScreens`, `LedgerAndEntryScreens`, `SmsTriageScreen`) to remove O(N²) per-item scans | P1 | DONE | GitHub Actions `build-and-test` + `android-lint` |
| **IMP-02** | Reliability | Configuration-cache-safe `providers.environmentVariable` & `providers.gradleProperty` in `app/build.gradle.kts` | P1 | DONE | GitHub Actions `release-build` |
| **IMP-03** | Release | Signed multi-ABI APK splits (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, `universal`) + Play AAB with v1/v2/v3 signatures | P0 | DONE | GitHub Actions `release-build` artifacts |

See [docs/SECURITY_AUDIT.md](../docs/SECURITY_AUDIT.md) for detailed findings, evidence, and residual `needs_validation` items.
