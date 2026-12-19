# Security Audit Report — Holoo Plus (`ir.holoonext.app`)

Methodology: source-first static review grounded in [`cloudflare/security-audit-skill`](https://github.com/cloudflare/security-audit-skill) (`DESKTOP-MOBILE-AND-LOCAL-IPC`, `DATA-ISOLATION-AND-LIFECYCLE`, `SUPPLY-CHAIN-AND-RELEASE`, `RESOURCE-EXHAUSTION-AND-AVAILABILITY`).

## Threat Model Assumptions
- **Platform:** Fully offline Android app (`minSdk 26`, `targetSdk 35`) with **zero `INTERNET` permission** and `android:allowBackup="false"`.
- **Untrusted inputs:** User-selected `.hplus`/`.json` backups, legacy Holoo 5.4 `.hdb` SQLite files, incoming bank SMS bodies, calculator arithmetic strings, and exported CSV/XLSX/PDF files opened in external spreadsheet viewers.
- **Lower-trust local principals:** Physical bystander during lock/backgrounding, other apps reading unredacted lock-screen notifications or clipboard previews, and untrusted workflow contributors in CI.

## Confirmed Findings & Applied Fixes

| ID | Severity | Area | Source Location | Fix Applied |
|---|---|---|---|---|
| **SEC-01** | High | App Lock Lifecycle, Cold-Start Race & Brute-Force | `MainActivity.kt`, `PinLockOverlay.kt`, `AppPreferences.kt`, `MainViewModel.kt` | Added `prefsLoaded` cold-start gate (never renders app before DataStore loads); added `ON_STOP`/`ON_START` re-lock after 30s grace; forced `FLAG_SECURE` while locked; required `BIOMETRIC_STRONG`; moved PBKDF2 verification off the main thread (`Dispatchers.Default`); persisted failed attempts and escalating cooldown lockout (30s / 60s / 300s) in DataStore. |
| **SEC-02** | Medium | Backup Cryptography Header Integrity | `core/security/BackupCrypto.kt` | Upgraded format to `HPLUS2` (210,000 PBKDF2-HMAC-SHA256 iterations) authenticating the **entire 38-byte header** (`magic \|\| iterations \|\| salt \|\| iv`) via GCM AAD while retaining read-only `HPLUS1` compatibility; zeroed intermediate derived key bytes in `finally`. |
| **SEC-03** | Medium | Unbounded Restore/HDB Reads, Destructive Pre-Validation & Cache Hygiene | `core/backup/JsonBackupManager.kt`, `core/backup/LegacyHdbImporter.kt`, `MainViewModel.kt`, `HolooApplication.kt` | Enforced 25 MB cap on JSON/HPLUS reads (`readBoundedBytes`), 200,000 records/table cap, and full enum/amount pre-validation **before** wiping Room tables. Enforced 50 MB cap, `SQLite format 3\0` magic check, `ALLOWED_TABLES` allowlist, `NO_LOCALIZED_COLLATORS`, and `-wal/-shm/-journal` cleanup in `LegacyHdbImporter`. Added automatic stale cache cleanup (`exports/` & `backups/` > 1 hour). |
| **SEC-04** | Low–Medium | Notification Lock-Screen & Clipboard Exposure | `core/notification/ReminderWorker.kt`, `ui/components/BankCardView.kt` | Reused singleton `HolooDatabase` in `ReminderWorker`, respected `hideBalances`, marked notifications `VISIBILITY_PRIVATE` with redacted `publicVersion`, and set `ClipDescription.EXTRA_IS_SENSITIVE` on copied card/SHEBA numbers. |
| **SEC-05** | Medium | CSV Formula Injection | `core/export/CsvExporter.kt` | Neutralized spreadsheet formula prefixes (`=`, `+`, `-`, `@`, `\t`, `\r`) with a leading apostrophe while preserving pure numeric values (including Persian digits and signed amounts). |
| **SEC-06** | Low | Arithmetic Parser Resource Exhaustion | `core/money/MathExpressionEvaluator.kt` | Added `MAX_EXPR_LENGTH = 128` and recursive nesting limit `MAX_DEPTH = 32` to prevent stack overflow or excessive `BigDecimal` work. |
| **SEC-07** | Medium | CI/CD Least Privilege & Secret Scoping | `.github/workflows/android-ci.yml`, `app/build.gradle.kts` | Lowered default workflow permissions to `contents: read` (`contents: write` scoped strictly to `release-build`), set `persist-credentials: false` on all checkouts, eliminated `$GITHUB_ENV` secret propagation (step-level `env:` only), added `if: always()` keystore deletion on runners, and enforced `apksigner verify --print-certs` on all 5 ABI APKs. |

## Verification & Regression Tests
- `CryptoAndExportTest`: added `aesGcmHeaderTamperingIsRejected` and `csvNeutralizesFormulaInjectionWhileKeepingNumbers`.
- `MathExpressionEvaluatorTest`: added `rejectsDeepNestingAndOversizedExpressionsWithoutCrash`.
- CI gate: GitHub Actions `Android CI & Release` (`build-and-test`, `release-build` across all ABIs + AAB, `android-lint`).

## Residual Items (`needs_validation`)
- **Physical device BiometricPrompt / `FLAG_SECURE` check:** Verify `BIOMETRIC_STRONG` enrollment invalidation and app-switcher redaction on Android 12–15 hardware.
- **Release keystore backup:** The RSA-4096 PKCS12 keystore is stored in GitHub Actions Secrets (`SIGNING_*`) and locally outside the repository (`/root/.holoo-signing/`). Back it up to an offline password manager so future updates stay signature-compatible.
- **Dependency advisories:** Periodically update AGP, Kotlin, Room, Compose BOM, and GitHub Actions tags.
