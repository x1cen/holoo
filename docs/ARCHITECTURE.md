# معماری نرم‌افزار هلو پلاس (Holoo Plus)

اپلیکیشن حسابداری شخصی و کسب‌وکارهای کوچک **آفلاین، امن و RTL-بومی** ساخته‌شده با **Kotlin 2.2**، **Jetpack Compose (Material 3 Expressive)** و **Room 2.7**.

## ساختار پکیج‌ها

```text
ir.holoonext.app
├── core/
│   ├── jalali/        # تقویم شمسی خالص (تبدیل بی‌افت ۱۳۶۰–۱۴۳۰، leap year، plusMonthsClamped)
│   ├── money/         # قالب‌بندی ریال/تومان با Long + تبدیل عدد به حروف + ماشین‌حساب بازگشتی امن
│   ├── loan/          # تولید جدول اقساط شمسی + محاسبه دقیق جریمه دیرکرد بین سال و ماه
│   ├── sms/           # پارسر آفلاین پیامک بیش از ۲۵ بانک ایرانی (بدون eval) + دسته‌بندی خودکار
│   ├── security/      # PBKDF2-HMAC-SHA256 برای رمز ورود + AES-256-GCM برای فایل پشتیبان .hplus
│   ├── export/        # تولید CSV (UTF-8 BOM)، OOXML XLSX (rightToLeft="1")، و PDF با Vazirmatn
│   ├── backup/        # پشتیبان‌گیری/بازیابی JSON/AES-GCM و درون‌ریزی فایل .hdb هلو ۵.۴
│   └── notification/  # WorkManager یادآور چک، اقساط وام و تراکنش‌های دوره‌ای + BootReceiver
├── data/
│   ├── local/         # Room Database (15 موجودیت)، DAOها، SeedData (۳۵ بانک و دسته‌بندی سلسله‌مراتبی)، DataStore
│   └── repository/    # FinanceRepository (تراکنش‌های اتمیک withTransaction) و ReportAnalytics
├── ui/
│   ├── theme/         # پالت Emerald-Teal (روشن/تاریک)، فونت Vazirmatn (tnum, ss01)، MotionScheme.expressive
│   ├── components/    # BankCardView، AmountKeypadSheet، JalaliDatePickerDialog، Canvas Charts، PinLockOverlay
│   └── screens/       # خانه، تراکنش‌ها، صندوق پیامک، چک و وام، گزارش‌ها، بودجه و اهداف، اشخاص، تنظیمات
└── widget/            # Jetpack Glance AppWidget با نمایش موجودی و ثبت سریع
```

## توکن‌های طراحی (Material 3 Expressive + RTL)
- **رنگ اصلی (Emerald-Teal):** روشن `#0F766E` / تاریک `#5EEAD4`؛ سطوح تاریک ملایم `#0B0F0E` / `#121817` / `#17201E` / `#1E2927` (بدون مشکی مطلق `#000000`).
- **رنگ‌های معنایی:** درآمد `#059669 / #34D399`، هزینه `#DC2626 / #F87171`، انتقال `#2563EB / #60A5FA`، هشدار `#D97706 / #FBBF24`.
- **تایپوگرافی:** فونت متن‌باز `Vazirmatn` در ۴ وزن (`Regular`, `Medium`, `SemiBold`, `Bold`) با ویژگی OpenType `fontFeatureSettings = "tnum, ss01"` برای اعداد هم‌عرض فارسی و نمایش LTR فقط برای شماره کارت/شبا و عبارات ریاضی.
- **انیمیشن فیزیکی (M3 Expressive Springs):**
  - `FastSpatial`: `damping = 0.6f, stiffness = 800f`
  - `DefaultSpatial`: `damping = 0.8f, stiffness = 380f`
  - `FastEffects`: `damping = 1.0f, stiffness = 3800f`
  - `StandardDefaultSpatial`: `damping = 0.9f, stiffness = 700f`
- **دسترسی‌پذیری:** حداقل ناحیه لمس `48dp` (کلیدهای ماشین‌حساب `52dp+`)، نسبت کنتراست WCAG ≥ `4.5:1` برای متن عادی.

## اصول امنیتی و حریم خصوصی
- **بدون مجوز `INTERNET`:** هیچ داده مالی یا متن پیامک از دستگاه خارج نمی‌شود.
- **بدون `eval` یا موتور اسکریپت‌نویسی:** پارسر پیامک و ماشین‌حساب کاملاً ایستا و امن هستند.
- **انبارداده امن:** `allowBackup="false"`، رمز ورود هش‌شده با PBKDF2، پشتیبانی اختیاری از `FLAG_SECURE` برای جلوگیری از اسکرین‌شات، و رمزگذاری AES-256-GCM برای فایل‌های پشتیبان.
