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
| **UX-01** | UI / Contrast | Upgrade `LightSemanticColors` (`income`/`expense`/`transfer`/`warning`) to WCAG AA (>=4.5:1), strengthen `outlineVariant` borders, and fix `HolooSegmentedControl` dark-mode active ink via luminance check (1.5:1 -> 6.8–12.8:1) | P0 | DONE | WCAG script + GitHub Actions `build-and-test` |
| **UX-02** | UX / A11y | Raise touch targets to >=48dp (`HolooSegmentedControl`, `DashboardScreen` & `ReportsScreen` month switchers), add `selectableGroup`/`Role.Tab` semantics & haptics, safe-area padding & animated dots in `PinLockOverlay`, and stable `key` in `LedgerScreen` filter row | P1 | DONE | GitHub Actions `build-and-test` + `android-lint` |
| **UX-03** | Visual / Motion | Move `DashboardScreen` hero card colors into `HolooSemanticColors` tokens, add 160ms `Crossfade` route transitions in `MainActivity`, and ship Classic Accounting Ledger & Gold Coin app icon (adaptive + monochrome + `docs/assets/app-icon.svg`) | P1 | DONE | GitHub Actions `build-and-test` + `release-build` |

See [docs/SECURITY_AUDIT.md](../docs/SECURITY_AUDIT.md) for detailed findings, evidence, and residual `needs_validation` items.
