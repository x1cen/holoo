<div align="center">
  <img src="docs/assets/app-icon.svg" width="128" height="128" alt="Holoo Plus App Icon" />
  <h1>Holoo Plus</h1>
  <p><strong>A modern, smarter, 100% offline next-generation version of Holoo for Android</strong></p>
  <p>Redesigned from the ground up in Kotlin &amp; Jetpack Compose — crafted for speed, true Persian RTL polish, crystal-clear financial insights, and effortless everyday money management.</p>

  <p>
    <a href="https://github.com/x1cen/holoo/releases"><img src="https://img.shields.io/badge/Pre--Release-v1.0.0--beta.1-F97316?style=flat-square" alt="v1.0.0-beta.1 Pre-Release" /></a>
    <img src="https://img.shields.io/badge/Android-8.0%2B-34A853?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Material%203-Native%20RTL-0F766E?style=flat-square" alt="Material 3 Native RTL" />
    <img src="https://img.shields.io/badge/Mode-100%25%20Offline-064E46?style=flat-square" alt="100% Offline" />
    <img src="https://img.shields.io/badge/License-MIT-2563EB?style=flat-square" alt="MIT License" />
  </p>

  <p>
    <a href="#-download-beta-v100-beta1"><strong>Download Beta</strong></a> &bull;
    <a href="#-why-holoo-plus"><strong>Features</strong></a> &bull;
    <a href="#-holoo-54-vs-holoo-plus"><strong>Comparison</strong></a> &bull;
    <a href="#-migrating-from-holoo-54"><strong>Migration</strong></a>
  </p>
</div>

---

## ✨ Why Holoo Plus?

| | |
|---|---|
| **📊 Smart Financial Dashboard**<br/>Net worth hero card, monthly income & expense summary, **Safe-to-Spend Daily** guidance, balance privacy toggle (`••••••`), 14-day check shortage alerts, quick actions (`Expense`, `Income`, `Transfer`, `SMS`), and brand-colored Iranian bank cards. | **⚡ Lightning Entry Keypad**<br/>Built-in calculator keypad (`+ − × ÷`) with a `000` speed key and live **Rial / Toman / Persian words** readout so you never enter an extra or missing zero again. |
| **📩 Offline Bank SMS Inbox**<br/>Automatically detects transactions from **25+ Iranian banks & neobanks**, ignores OTP/promo messages, prevents duplicates, supports one-tap & bulk approval, keyword auto-categorization rules, and a zero-permission paste-text sandbox. | **🧾 Sayad Checks & Loan Engine**<br/>Track payable & receivable checks (`Pending / Passed / Bounced / Returned / Deposited`), generate daily/weekly/monthly Jalali loan schedules (Esfand 29/30 aware), and compute exact cross-year late fines. |
| **🎯 Budgets, Goals & People**<br/>Set monthly category budgets with warning bars, track savings goals, automate recurring bills/income, and settle shared debts with friends or customers in one tap. | **📈 Charts & Modern Exports**<br/>Interactive 6-month cashflow bars and category donut charts — export right-to-left **Excel (`.xlsx`)**, clean **PDF** with Vazirmatn, and **CSV** directly through Android Share Sheet. |
| **🔒 Local Privacy Vault**<br/>**Zero internet permission** — all records stay strictly on your device. Protected with PIN + biometric app lock, auto-relock on background, private lock-screen reminders, and encrypted backups. | **🧩 Home Screen Widget & Themes**<br/>Modern glanceable balance widget, Light/Dark/System themes, Material You dynamic colors, and a bespoke adaptive + Android 13+ monochrome icon. |

---

## ⚖️ Holoo 5.4 vs. Holoo Plus

| Feature | Holoo 5.4 | Holoo Plus |
|---|---|---|
| **Design & RTL Layout** | Classic Android Views UI | Modern **Material 3** with native RTL, smooth transitions, custom pill controls & Dark Mode |
| **Persian Typography** | Legacy text rendering | Crisp **Vazirmatn** font with aligned tabular Persian numerals |
| **Offline & Privacy** | Requires internet access | **100% offline** — zero internet permission, balance masking & private notifications |
| **Transaction Entry** | Standard numeric field | Built-in calculator keypad (`+ − × ÷`), `000` quick key & live **Rial / Toman / words** preview |
| **Currency Switching** | Modifies stored amounts | Instant, lossless switching between **Rial** and **Toman** anytime |
| **Bank SMS Inbox** | Limited legacy templates | Offline detection for **25+ banks & neobanks**, OTP filtering, rules & bulk approve |
| **Checks & Loans** | Basic tracking with date-boundary glitches | Full Sayad check lifecycle, shortage warnings, accurate cross-year late fines & Jalali clamping |
| **Financial Planning** | Not available | Monthly budgets, **Safe-to-Spend Daily**, savings goals, recurring bills & debt settlement |
| **Reports & Exports** | Basic tables & `.xls` | Interactive charts + RTL **Excel (`.xlsx`)**, **PDF**, and **CSV** export |
| **App Lock & Backups** | Basic password & plain backups | Biometric + PIN app lock, encrypted backups & direct **`.hdb` import** from Holoo 5.4 |
| **Home Screen Widget** | Classic widget | Modern Material 3 home-screen summary widget |
| **Releases & ABIs** | Single legacy APK | Multi-architecture releases (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`, `universal` & `.aab`) |

---

<details>
<summary><strong>🏦 Supported Iranian Banks, Neobanks & Wallets (26+ Bank Signatures / 35 Card Themes)</strong></summary>

- **Neobanks:** Blu Bank (`بلوبانک`), Wepod (`ویپاد`), Bankino (`بانکینو`)
- **Traditional Banks:** Melli (`ملی`), Mellat (`ملت`), Saderat (`صادرات`), Tejarat (`تجارت`), Saman (`سامان`), Pasargad (`پاسارگاد`), Keshavarzi (`کشاورزی`), Maskan (`مسکن`), Sepah (`سپه`), Refah (`رفاه`), Parsian (`پارسیان`), Shahr (`شهر`), Eghtesad Novin (`اقتصاد نوین`), Resalat (`رسالت`), Mehr Iran (`مهر ایران`), Gardeshgari (`گردشگری`), Sina (`سینا`), Sarmaye (`سرمایه`), Dey (`دی`), Ayandeh (`آینده`), Karafarin (`کارآفرین`), Post Bank (`پست بانک`), Iran Zamin (`ایران زمین`), Middle East (`خاورمیانه`), Tose'e Ta'avon (`توسعه تعاون`), Export Development (`توسعه صادرات`), Industry & Mine (`صنعت و معدن`), legacy Ghavamin/Ansar/Hekmat
- **Wallets:** Cash / Wallet (`نقدی / کیف پول`), Gold & Reserve (`طلا و اندوخته`)

</details>

---

## 📦 Download Beta (`v1.0.0-beta.1`)

Visit the [**Releases page**](https://github.com/x1cen/holoo/releases) to download the latest beta build:

| File | Architecture | Recommended For |
|---|---|---|
| `holoo-plus-release-arm64-v8a.apk` | `arm64-v8a` | Most modern Android phones & tablets *(smallest & recommended)* |
| `holoo-plus-release-armeabi-v7a.apk` | `armeabi-v7a` | Older 32-bit ARM Android devices |
| `holoo-plus-release-x86_64.apk` | `x86_64` | 64-bit emulators, Chromebooks & desktop subsystems |
| `holoo-plus-release-x86.apk` | `x86` | Legacy 32-bit emulators |
| `holoo-plus-release-universal.apk` | Universal | Single APK compatible with all Android 8.0+ devices |
| `holoo-plus-release.aab` | App Bundle | Play Store distribution |

Checksum verification (`SHA256SUMS-release.txt`) is attached to every release.

---

## 🚚 Migrating from Holoo 5.4

1. Export your backup file (`.hdb`) from Holoo 5.4.
2. In **Holoo Plus**, open **More → Settings & Privacy Vault → Import Legacy Holoo 5.4 (`.hdb`)**.
3. Choose whether your old file stored amounts in **Toman** or **Rial** and tap **Start Import** — your accounts, hierarchical categories, people, transactions, checks, loans, and installments are imported safely in read-only mode.

---

## 🛠 Tech Stack

- **Language & UI:** Kotlin 2.2, Jetpack Compose, Material 3, Native RTL
- **Persistence & State:** Room, DataStore Preferences, Kotlin Coroutines & Flow, WorkManager
- **Exports & Extras:** Jetpack Glance Widget, Android `PdfDocument`, native RTL OOXML `.xlsx`, UTF-8 BOM `.csv`, Android BiometricPrompt

---

## 📄 License

Distributed under the [MIT License](LICENSE). The bundled **Vazirmatn** typeface is licensed under the SIL Open Font License 1.1.
