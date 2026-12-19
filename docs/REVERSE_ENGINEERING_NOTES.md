# یادداشت‌های مهندسی معکوس هلو ۵.۴ (REA 7.2.0)

این پروژه (**هلو پلاس / Holoo Plus**) به‌صورت **Clean-Room** و با زبان Kotlin و Jetpack Compose بازطراحی شده است؛ هیچ دارایی گرافیکی، فونت اختصاصی یا کد دیکامپایل‌شده از فایل APK اصلی کپی نشده است.

## مشخصات نمونه بررسی‌شده
- نام فایل: `Holoo.5.4_Soft98.iR.apk` (`7,133,711` بایت)
- `SHA-256`: `c1e6fe03262e5b5be43023990026fe46c8cf1363797438e92e61d1a9c533897f`
- شناسه بسته: `com.sunway.holoo` (`versionName = "5.4"`, `versionCode = 27`, `minSdk = 14`, `targetSdk = 26`)
- ابزار تحلیل ایستا: `rea-agents 7.2.0` + `jadx-headless-mcp 0.8.0` + `Apktool 3.0.3` (APK هرگز اجرا نشد)
- تعداد کلاس‌های یکتا: `2,647` کلاس (`189` کلاس غیر-لامبدا در `com.sunway.holoo.*`)

## یافته‌های کلیدی و مهاجرت‌های دیتابیس (`res/raw/holoo.hdb`)
- دیتابیس اولیه با `DBVersion = 14` عرضه می‌شود و در زمان اجرا تا نسخه `21` ارتقا می‌یابد:
  - **V15:** جدول قدیمی `BankSMSFormula` (۶۳ قانون خط/بخش) حذف شده و جداول `BankSMSPattern` و `UnknownMessage` ایجاد می‌شوند.
  - **V18:** ستون `Checks.Serial` اضافه می‌شود.
  - **V19:** ستون‌های `Loans.duedatepoint`، `Categories.fullcattitle`، `Banks.icondata` و `UnknownMessage.smsid` اضافه می‌شوند.
  - **V20:** جدول `SMSBankAccount` برای نگاشت شماره حساب پیامک به حساب هلو اضافه می‌شود.
- **نگاشت‌های دقیق بررسی‌شده در کد:**
  - `AccountDetails.TargetType`: `1` عادی، `2` چک پاس‌شده، `3` موجودی اولیه، `4` انتقال وجه (جفت‌شده با `RelatedTarget`)، `5` قسط وام.
  - `Checks.CheckType`: `0` پرداختی، `1` دریافتی.
  - `Checks.CheckStatus`: `0` در انتظار، `1` پاس‌شده، `2` برگشتی، `3` عودت‌شده، `4` واگذارشده به حساب.
  - `Loans.RefundType`: `0` روزانه، `1` هفتگی، `2` ماهانه (مقید به روز شمسی).
- **کدهای بلااستفاده (`ir.torfe.tncFramework`):** صفحاتی مانند `fragment_portable_invoice`، `fragment_printer_settings`، `DEConnectSetting`، `DialogPing` و `PartySync` ارجاعی در `com.sunway.holoo` ندارند و باقی‌مانده کتابخانه مشترک هستند.

## اشکالات و ضعف‌های امنیتی هلو ۵.۴ که در «هلو پلاس» برطرف شدند
1. **ریسک اجرای کد از راه دور (RCE) در `SMSParser.java`:** هلو ۵.۴ اسکریپت‌های Base64-شده BeanShell (`bsh.Interpreter.eval`) را از سرور دریافت و اجرا می‌کرد. در هلو پلاس این سازوکار کاملاً حذف شده و یک موتور **Declarative Kotlin Regex** کاملاً آفلاین و بدون مجوز `INTERNET` جایگزین شده است.
2. **باگ محاسبه جریمه دیرکرد وام بین دو سال (`PaymentAccount.java`):** تفریق `getDayOfYear()` در گذر از اسفند به فروردین یا دسامبر به ژانویه نتیجه منفی/غلط می‌داد. در هلو پلاس از `ChronoUnit.DAYS.between(due, pay)` روی `LocalDate` استفاده می‌شود.
3. **باگ تأخیر اقساط بین دو ماه (`DBPaymentDataService.java`):** استفاده از `strftime('%d', ...)` فقط روز ماه را مقایسه می‌کرد؛ کاملاً با محاسبه epoch-day اصلاح شد.
4. **ذخیره رمز عبور به صورت متن ساده (`GlobalSetting.Password`):** جایگزین شد با `PBKDF2WithHmacSHA256` (۱۲۰,۰۰۰ دور + Salt تصادفی + مقایسه Constant-Time) + قفل بیومتریک.
5. **پشتیبان‌گیری غیررمزگذاری‌شده و دسترسی قدیمی حافظه:** جایگزین شد با پشتیبان‌گیری رمزگذاری‌شده `AES-256-GCM` (`.hplus`) از طریق SAF + قابلیت درون‌ریزی مستقیم فایل `.hdb` هلو ۵.۴.
6. **تبدیل تخریبی ریال/تومان (`* 10` / `/ 10` با `double`):** در هلو پلاس تمام مبالغ به‌صورت **`Long` ریال** ذخیره می‌شوند و تغییر واحد ریال/تومان فقط در لایه نمایش انجام می‌شود (صفر خطای گردکرد).
7. **عدم پشتیبانی واقعی از RTL (`supportsRtl="false"` و `PersianReshapeHoloo`):** جایگزین شد با RTL واقعی Jetpack Compose و فونت متن‌باز **Vazirmatn** با ویژگی‌های OpenType `tnum, ss01`.
8. **خطاهای جزئی دیتابیس و Manifest:** `DBBankSMSPatternDataService.addList` (۲ ستون با ۳ پارامتر `?`)، بازنویسی اشتباه `BankName` با `duedatepoint` در `DBLoanDataService.Read_BankIcon`، الزام اشتباه سخت‌افزار GPS در Manifest، و گیرنده‌های اعلان `exported="true"` همگی برطرف شدند.
