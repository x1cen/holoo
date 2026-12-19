package ir.holoonext.app.data.local

import androidx.room.withTransaction
import ir.holoonext.app.core.sms.SmsDirection
import ir.holoonext.app.data.local.entity.AccountEntity
import ir.holoonext.app.data.local.entity.AccountType
import ir.holoonext.app.data.local.entity.AutoRuleEntity
import ir.holoonext.app.data.local.entity.BankEntity
import ir.holoonext.app.data.local.entity.CategoryEntity
import ir.holoonext.app.data.local.entity.CategoryType

/**
 * Clean-room initial seed catalog covering:
 * - 35 Iranian banks, neobanks & wallets with brand gradients and SMS sender numbers
 * - Hierarchical Persian categories matching Holoo 5.4 parity + modern digital categories
 * - Default personal account and 12 smart Persian SMS auto-categorization rules
 */
object SeedData {

    val BANKS: List<BankEntity> = listOf(
        BankEntity(code = "blu", persianName = "بلوبانک", shortLabel = "بلو", brandHexStart = "#1E88E5", brandHexEnd = "#0D47A1", smsNumbersCsv = "blubank,982000", isNeobank = true),
        BankEntity(code = "wepod", persianName = "ویپاد", shortLabel = "ویپاد", brandHexStart = "#00897B", brandHexEnd = "#004D40", smsNumbersCsv = "wepod,2000500", isNeobank = true),
        BankEntity(code = "bankino", persianName = "بانکینو", shortLabel = "بانکینو", brandHexStart = "#7C3AED", brandHexEnd = "#4C1D95", smsNumbersCsv = "bankino", isNeobank = true),
        BankEntity(code = "melli", persianName = "ملی", shortLabel = "ملی", brandHexStart = "#1565C0", brandHexEnd = "#0B2E59", smsNumbersCsv = "300017"),
        BankEntity(code = "mellat", persianName = "ملت", shortLabel = "ملت", brandHexStart = "#C62828", brandHexEnd = "#7F1D1D", smsNumbersCsv = "200033,20003304,20003305"),
        BankEntity(code = "saderat", persianName = "صادرات", shortLabel = "صادرات", brandHexStart = "#1D4ED8", brandHexEnd = "#1E3A8A", smsNumbersCsv = "200060,20004008"),
        BankEntity(code = "tejarat", persianName = "تجارت", shortLabel = "تجارت", brandHexStart = "#0284C7", brandHexEnd = "#0C4A6E", smsNumbersCsv = "200070"),
        BankEntity(code = "saman", persianName = "سامان", shortLabel = "سامان", brandHexStart = "#0369A1", brandHexEnd = "#1E293B", smsNumbersCsv = "20000"),
        BankEntity(code = "pasargad", persianName = "پاسارگاد", shortLabel = "پاسارگاد", brandHexStart = "#B45309", brandHexEnd = "#451A03", smsNumbersCsv = "1000900,500019000"),
        BankEntity(code = "keshavarzi", persianName = "کشاورزی", shortLabel = "کشاورزی", brandHexStart = "#15803D", brandHexEnd = "#14532D", smsNumbersCsv = "2000911,300081301"),
        BankEntity(code = "maskan", persianName = "مسکن", shortLabel = "مسکن", brandHexStart = "#EA580C", brandHexEnd = "#7C2D12", smsNumbersCsv = "300014"),
        BankEntity(code = "sepah", persianName = "سپه", shortLabel = "سپه", brandHexStart = "#334155", brandHexEnd = "#0F172A", smsNumbersCsv = "200020,200021,200022"),
        BankEntity(code = "refah", persianName = "رفاه", shortLabel = "رفاه", brandHexStart = "#0F766E", brandHexEnd = "#134E4A", smsNumbersCsv = "300066,300044"),
        BankEntity(code = "parsian", persianName = "پارسیان", shortLabel = "پارسیان", brandHexStart = "#A16207", brandHexEnd = "#422006", smsNumbersCsv = "300055,30007,50001099"),
        BankEntity(code = "shahr", persianName = "شهر", shortLabel = "شهر", brandHexStart = "#BE123C", brandHexEnd = "#4C0519", smsNumbersCsv = "200035"),
        BankEntity(code = "enbank", persianName = "اقتصاد نوین", shortLabel = "اقتصاد نوین", brandHexStart = "#6D28D9", brandHexEnd = "#2E1065", smsNumbersCsv = "200050"),
        BankEntity(code = "resalat", persianName = "رسالت", shortLabel = "رسالت", brandHexStart = "#0891B2", brandHexEnd = "#164E63", smsNumbersCsv = "2000800"),
        BankEntity(code = "mehriran", persianName = "مهر ایران", shortLabel = "مهر ایران", brandHexStart = "#059669", brandHexEnd = "#064E3B", smsNumbersCsv = "2000999"),
        BankEntity(code = "gardeshgari", persianName = "گردشگری", shortLabel = "گردشگری", brandHexStart = "#D97706", brandHexEnd = "#78350F", smsNumbersCsv = "2000300"),
        BankEntity(code = "sina", persianName = "سینا", shortLabel = "سینا", brandHexStart = "#2563EB", brandHexEnd = "#1E3A8A", smsNumbersCsv = "200038"),
        BankEntity(code = "sarmaye", persianName = "سرمایه", shortLabel = "سرمایه", brandHexStart = "#4338CA", brandHexEnd = "#1E1B4B", smsNumbersCsv = "100088"),
        BankEntity(code = "dey", persianName = "دی", shortLabel = "دی", brandHexStart = "#0D9488", brandHexEnd = "#115E59"),
        BankEntity(code = "ayandeh", persianName = "آینده", shortLabel = "آینده", brandHexStart = "#9A3412", brandHexEnd = "#431407"),
        BankEntity(code = "karafarin", persianName = "کارآفرین", shortLabel = "کارآفرین", brandHexStart = "#166534", brandHexEnd = "#052E16"),
        BankEntity(code = "postbank", persianName = "پست بانک", shortLabel = "پست", brandHexStart = "#15803D", brandHexEnd = "#064E3B"),
        BankEntity(code = "iranzamin", persianName = "ایران زمین", shortLabel = "ایران زمین", brandHexStart = "#6B21A8", brandHexEnd = "#3B0764"),
        BankEntity(code = "khavarmiane", persianName = "خاورمیانه", shortLabel = "خاورمیانه", brandHexStart = "#B91C1C", brandHexEnd = "#450A0A"),
        BankEntity(code = "tosee", persianName = "توسعه تعاون", shortLabel = "توسعه", brandHexStart = "#047857", brandHexEnd = "#022C22"),
        BankEntity(code = "tosee_saderat", persianName = "توسعه صادرات", shortLabel = "ت.صادرات", brandHexStart = "#1E40AF", brandHexEnd = "#172554"),
        BankEntity(code = "sanat", persianName = "صنعت و معدن", shortLabel = "صنعت", brandHexStart = "#475569", brandHexEnd = "#1E293B"),
        BankEntity(code = "ghavamin", persianName = "قوامین (سابق)", shortLabel = "قوامین", brandHexStart = "#475569", brandHexEnd = "#0F172A", smsNumbersCsv = "1000222"),
        BankEntity(code = "ansar", persianName = "انصار (سابق)", shortLabel = "انصار", brandHexStart = "#57534E", brandHexEnd = "#1C1917"),
        BankEntity(code = "hekmat", persianName = "حکمت (سابق)", shortLabel = "حکمت", brandHexStart = "#52525B", brandHexEnd = "#18181B"),
        BankEntity(code = "cash", persianName = "نقدی / کیف پول", shortLabel = "نقدی", brandHexStart = "#0F766E", brandHexEnd = "#134E4A"),
        BankEntity(code = "gold", persianName = "طلا و اندوخته", shortLabel = "طلا", brandHexStart = "#D4A017", brandHexEnd = "#78530A"),
    )

    suspend fun ensureSeeded(db: HolooDatabase) {
        if (db.bankDao().getAll().isNotEmpty()) return
        db.withTransaction {
            db.bankDao().insertAll(BANKS)
            val walletBank = db.bankDao().findByCode("cash")
            if (db.accountDao().getAll().isEmpty()) {
                db.accountDao().insert(
                    AccountEntity(
                        title = "حساب شخصی",
                        bankId = walletBank?.id,
                        accountType = AccountType.CASH,
                        openingBalanceRials = 0L,
                        colorHex = "#0F766E",
                        sortOrder = 0,
                    )
                )
            }

            if (db.categoryDao().getAll().isEmpty()) {
                val catDao = db.categoryDao()
                suspend fun parent(title: String, type: CategoryType, icon: String, color: String, sort: Int): Long =
                    catDao.insert(CategoryEntity(title = title, parentId = null, type = type, iconKey = icon, colorHex = color, sortOrder = sort))

                suspend fun child(parentId: Long, title: String, type: CategoryType, icon: String, color: String, sort: Int): Long =
                    catDao.insert(CategoryEntity(title = title, parentId = parentId, type = type, iconKey = icon, colorHex = color, sortOrder = sort))

                // Income categories
                val salary = parent("حقوق", CategoryType.INCOME, "work", "#059669", 1)
                child(salary, "عمومی", CategoryType.INCOME, "work", "#059669", 1)
                child(salary, "عیدی", CategoryType.INCOME, "gift", "#059669", 2)
                child(salary, "پاداش", CategoryType.INCOME, "star", "#059669", 3)

                val sales = parent("فروش", CategoryType.INCOME, "store", "#0D9488", 2)
                child(sales, "مسکن", CategoryType.INCOME, "home", "#0D9488", 1)
                child(sales, "اتومبیل", CategoryType.INCOME, "car", "#0D9488", 2)
                child(sales, "لوازم", CategoryType.INCOME, "shopping", "#0D9488", 3)
                child(sales, "اوراق مشارکت", CategoryType.INCOME, "trending", "#0D9488", 4)
                child(sales, "سهام", CategoryType.INCOME, "trending", "#0D9488", 5)

                val rentIn = parent("اجاره دریافتی", CategoryType.INCOME, "home", "#10B981", 3)
                child(rentIn, "خانه", CategoryType.INCOME, "home", "#10B981", 1)
                child(rentIn, "شرکت", CategoryType.INCOME, "business", "#10B981", 2)
                child(rentIn, "مغازه", CategoryType.INCOME, "store", "#10B981", 3)

                val subsidy = parent("یارانه", CategoryType.INCOME, "savings", "#047857", 4)
                parent("بدهکاران به من", CategoryType.INCOME, "people", "#14B8A6", 5)
                parent("سود سپرده", CategoryType.INCOME, "trending", "#059669", 6)

                // Expense categories
                val car = parent("اتومبیل", CategoryType.EXPENSE, "car", "#DC2626", 1)
                val fuelId = child(car, "بنزین", CategoryType.EXPENSE, "fuel", "#DC2626", 1)
                child(car, "بیمه", CategoryType.EXPENSE, "shield", "#DC2626", 2)
                child(car, "جریمه", CategoryType.EXPENSE, "warning", "#DC2626", 3)
                child(car, "تعمیرگاه", CategoryType.EXPENSE, "build", "#DC2626", 4)

                val rentOut = parent("اجاره", CategoryType.EXPENSE, "home", "#EA580C", 2)
                child(rentOut, "خانه", CategoryType.EXPENSE, "home", "#EA580C", 1)
                child(rentOut, "شرکت", CategoryType.EXPENSE, "business", "#EA580C", 2)
                child(rentOut, "مغازه", CategoryType.EXPENSE, "store", "#EA580C", 3)

                val shopping = parent("خرید", CategoryType.EXPENSE, "shopping", "#D97706", 3)
                child(shopping, "لباس", CategoryType.EXPENSE, "shopping", "#D97706", 1)
                child(shopping, "لوازم بهداشتی", CategoryType.EXPENSE, "health", "#D97706", 2)
                child(shopping, "هدیه", CategoryType.EXPENSE, "gift", "#D97706", 3)
                child(shopping, "نشریات و کتاب", CategoryType.EXPENSE, "book", "#D97706", 4)
                val onlineShopId = child(shopping, "خرید اینترنتی", CategoryType.EXPENSE, "shopping", "#D97706", 5)

                val commute = parent("رفت و آمد", CategoryType.EXPENSE, "transit", "#2563EB", 4)
                child(commute, "اتوبوس", CategoryType.EXPENSE, "transit", "#2563EB", 1)
                val taxiId = child(commute, "تاکسی و اسنپ", CategoryType.EXPENSE, "car", "#2563EB", 2)
                child(commute, "مترو", CategoryType.EXPENSE, "transit", "#2563EB", 3)
                child(commute, "آژانس", CategoryType.EXPENSE, "car", "#2563EB", 4)

                val food = parent("غذا", CategoryType.EXPENSE, "food", "#E11D48", 5)
                val restaurantId = child(food, "رستوران", CategoryType.EXPENSE, "food", "#E11D48", 1)
                child(food, "کافی‌شاپ", CategoryType.EXPENSE, "coffee", "#E11D48", 2)
                child(food, "سوپرمارکت", CategoryType.EXPENSE, "shopping", "#E11D48", 3)

                val bills = parent("قبوض", CategoryType.EXPENSE, "receipt", "#7C3AED", 6)
                child(bills, "برق و گاز و آب", CategoryType.EXPENSE, "bolt", "#7C3AED", 1)
                child(bills, "تلفن ثابت", CategoryType.EXPENSE, "phone", "#7C3AED", 2)
                val mobileId = child(bills, "موبایل و اینترنت", CategoryType.EXPENSE, "wifi", "#7C3AED", 3)

                val health = parent("درمانی", CategoryType.EXPENSE, "health", "#0891B2", 7)
                child(health, "ویزیت پزشک", CategoryType.EXPENSE, "health", "#0891B2", 1)
                val pharmacyId = child(health, "دارو", CategoryType.EXPENSE, "health", "#0891B2", 2)
                child(health, "آزمایش", CategoryType.EXPENSE, "health", "#0891B2", 3)

                val funCat = parent("سرگرمی", CategoryType.EXPENSE, "movie", "#DB2777", 8)
                child(funCat, "سینما", CategoryType.EXPENSE, "movie", "#DB2777", 1)
                child(funCat, "تئاتر", CategoryType.EXPENSE, "movie", "#DB2777", 2)
                val subId = child(funCat, "اشتراک‌ها", CategoryType.EXPENSE, "star", "#DB2777", 3)

                parent("طلبکاران از من", CategoryType.EXPENSE, "people", "#64748B", 9)
                val bankFeeId = parent("کارمزد بانکی", CategoryType.EXPENSE, "bank", "#64748B", 10)

                // Loan categories
                parent("وام مسکن", CategoryType.LOAN, "home", "#0F766E", 1)
                parent("وام خودرو", CategoryType.LOAN, "car", "#0F766E", 2)
                parent("وام خانگی", CategoryType.LOAN, "people", "#0F766E", 3)

                // Smart default auto-categorization rules
                db.planningDao().insertAutoRules(
                    listOf(
                        AutoRuleEntity(keyword = "اسنپ|تپسی|ماکسیم", categoryId = taxiId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "اسنپ فود|رستوران|فست فود|کافه|اکبر جوجه", categoryId = restaurantId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "دیجی کالا|دیجی‌کالا|باسلام|ترب", categoryId = onlineShopId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "قبض|برق|گاز|آب|مخابرات", categoryId = bills, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "ایرانسل|همراه اول|رایتل|شاتل|مبین نت|آسیاتک", categoryId = mobileId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "پمپ بنزین|سوخت|جایگاه", categoryId = fuelId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "داروخانه|پزشک|درمانگاه|بیمارستان", categoryId = pharmacyId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "کارمزد", categoryId = bankFeeId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "فیلیمو|نماوا|اسپاتیفای|تلگرام", categoryId = subId, directionFilter = SmsDirection.EXPENSE),
                        AutoRuleEntity(keyword = "حقوق|دستمزد", categoryId = salary, directionFilter = SmsDirection.INCOME),
                        AutoRuleEntity(keyword = "یارانه", categoryId = subsidy, directionFilter = SmsDirection.INCOME),
                    )
                )
            }
        }
    }
}
