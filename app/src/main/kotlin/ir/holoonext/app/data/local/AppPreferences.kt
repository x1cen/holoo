package ir.holoonext.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import ir.holoonext.app.core.money.CurrencyUnit
import ir.holoonext.app.core.security.PinCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "holoo_prefs")

enum class ThemeMode(val labelFa: String) {
    SYSTEM("هماهنگ با سیستم"),
    LIGHT("روشن"),
    DARK("تاریک"),
}

data class UserPreferences(
    val currencyUnit: CurrencyUnit = CurrencyUnit.TOMAN,
    val persianDigits: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hideBalances: Boolean = false,
    val pinEnabled: Boolean = false,
    val pinSalt: String = "",
    val pinHash: String = "",
    val pinIterations: Int = 120_000,
    val pinFailedAttempts: Int = 0,
    val pinLockoutUntilMillis: Long = 0L,
    val biometricEnabled: Boolean = false,
    val screenshotProtection: Boolean = false,
    val remindersEnabled: Boolean = true,
    val dynamicColors: Boolean = false,
) {
    fun toPinRecord(): PinCrypto.PinRecord? =
        if (pinEnabled && pinSalt.isNotBlank() && pinHash.isNotBlank()) {
            PinCrypto.PinRecord(pinSalt, pinHash, pinIterations)
        } else null
}

class AppPreferences(private val context: Context) {
    private object Keys {
        val CURRENCY = stringPreferencesKey("currency_unit")
        val PERSIAN_DIGITS = booleanPreferencesKey("persian_digits")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIDE_BALANCES = booleanPreferencesKey("hide_balances")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_ITER = intPreferencesKey("pin_iter")
        val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
        val PIN_LOCKOUT_UNTIL = longPreferencesKey("pin_lockout_until")
        val BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        val FLAG_SECURE = booleanPreferencesKey("screenshot_protection")
        val REMINDERS = booleanPreferencesKey("reminders_enabled")
        val DYNAMIC_COLORS = booleanPreferencesKey("dynamic_colors")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            currencyUnit = p[Keys.CURRENCY]?.let { runCatching { CurrencyUnit.valueOf(it) }.getOrNull() } ?: CurrencyUnit.TOMAN,
            persianDigits = p[Keys.PERSIAN_DIGITS] ?: true,
            themeMode = p[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            hideBalances = p[Keys.HIDE_BALANCES] ?: false,
            pinEnabled = p[Keys.PIN_ENABLED] ?: false,
            pinSalt = p[Keys.PIN_SALT] ?: "",
            pinHash = p[Keys.PIN_HASH] ?: "",
            pinIterations = p[Keys.PIN_ITER] ?: 120_000,
            pinFailedAttempts = p[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
            pinLockoutUntilMillis = p[Keys.PIN_LOCKOUT_UNTIL] ?: 0L,
            biometricEnabled = p[Keys.BIOMETRIC] ?: false,
            screenshotProtection = p[Keys.FLAG_SECURE] ?: false,
            remindersEnabled = p[Keys.REMINDERS] ?: true,
            dynamicColors = p[Keys.DYNAMIC_COLORS] ?: false,
        )
    }

    suspend fun setCurrencyUnit(unit: CurrencyUnit) {
        context.dataStore.edit { it[Keys.CURRENCY] = unit.name }
    }

    suspend fun setPersianDigits(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSIAN_DIGITS] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun toggleHideBalances(hide: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_BALANCES] = hide }
    }

    suspend fun setPin(record: PinCrypto.PinRecord?) {
        context.dataStore.edit { p ->
            if (record == null) {
                p[Keys.PIN_ENABLED] = false
                p[Keys.PIN_SALT] = ""
                p[Keys.PIN_HASH] = ""
                p[Keys.BIOMETRIC] = false
            } else {
                p[Keys.PIN_ENABLED] = true
                p[Keys.PIN_SALT] = record.saltBase64
                p[Keys.PIN_HASH] = record.hashBase64
                p[Keys.PIN_ITER] = record.iterations
            }
            p[Keys.PIN_FAILED_ATTEMPTS] = 0
            p[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun recordPinFailure(attempts: Int, lockoutUntilMillis: Long) {
        context.dataStore.edit { p ->
            p[Keys.PIN_FAILED_ATTEMPTS] = attempts
            p[Keys.PIN_LOCKOUT_UNTIL] = lockoutUntilMillis
        }
    }

    suspend fun clearPinFailures() {
        context.dataStore.edit { p ->
            p[Keys.PIN_FAILED_ATTEMPTS] = 0
            p[Keys.PIN_LOCKOUT_UNTIL] = 0L
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BIOMETRIC] = enabled }
    }

    suspend fun setScreenshotProtection(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLAG_SECURE] = enabled }
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMINDERS] = enabled }
    }

    suspend fun setDynamicColors(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLORS] = enabled }
    }
}
