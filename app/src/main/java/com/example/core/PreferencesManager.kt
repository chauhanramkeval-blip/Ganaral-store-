package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.dataStore by preferencesDataStore(name = "kiranapro_prefs")

data class ShopSettings(
    val language: AppLang = AppLang.EN,
    val adminPinHash: String = PreferencesManager.sha256("1234"),
    val shopName: String = "Chauhan Ganaral store",
    val shopNameHi: String = "चौहान जनरल स्टोर",
    val shopPhone: String = "9876543210",
    val shopAddress: String = "Main Bazaar Road, Sector 14",
    val gstin: String = "07AABCU9603R1ZM",
    val defaultGstEnabled: Boolean = true,
    val printerAddress: String = "",
    val printerName: String = "",
    val loggedInUid: String = "",
    val loggedInEmail: String = "",
    val loggedInMobile: String = "",
    val loggedInRole: String = "",
    val stockViewMode: String = "LIST"
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val LANG = stringPreferencesKey("app_lang")
        val PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val SHOP_NAME = stringPreferencesKey("shop_name")
        val SHOP_NAME_HI = stringPreferencesKey("shop_name_hi")
        val SHOP_PHONE = stringPreferencesKey("shop_phone")
        val SHOP_ADDRESS = stringPreferencesKey("shop_address")
        val GSTIN = stringPreferencesKey("gstin")
        val DEFAULT_GST = booleanPreferencesKey("default_gst")
        val PRINTER_MAC = stringPreferencesKey("printer_mac")
        val PRINTER_NAME = stringPreferencesKey("printer_name")
        val LOGGED_IN_UID = stringPreferencesKey("logged_in_uid")
        val LOGGED_IN_EMAIL = stringPreferencesKey("logged_in_email")
        val LOGGED_IN_MOBILE = stringPreferencesKey("logged_in_mobile")
        val LOGGED_IN_ROLE = stringPreferencesKey("logged_in_role")
        val STOCK_VIEW_MODE = stringPreferencesKey("stock_view_mode")
    }

    val settingsFlow: Flow<ShopSettings> = context.dataStore.data.map { prefs ->
        ShopSettings(
            language = if (prefs[Keys.LANG] == AppLang.HI.code) AppLang.HI else AppLang.EN,
            adminPinHash = prefs[Keys.PIN_HASH] ?: sha256("1234"),
            shopName = prefs[Keys.SHOP_NAME] ?: "Chauhan Ganaral store",
            shopNameHi = prefs[Keys.SHOP_NAME_HI] ?: "चौहान जनरल स्टोर",
            shopPhone = prefs[Keys.SHOP_PHONE] ?: "9876543210",
            shopAddress = prefs[Keys.SHOP_ADDRESS] ?: "Main Bazaar Road, Sector 14",
            gstin = prefs[Keys.GSTIN] ?: "07AABCU9603R1ZM",
            defaultGstEnabled = prefs[Keys.DEFAULT_GST] ?: true,
            printerAddress = prefs[Keys.PRINTER_MAC] ?: "",
            printerName = prefs[Keys.PRINTER_NAME] ?: "",
            loggedInUid = prefs[Keys.LOGGED_IN_UID] ?: "",
            loggedInEmail = prefs[Keys.LOGGED_IN_EMAIL] ?: "",
            loggedInMobile = prefs[Keys.LOGGED_IN_MOBILE] ?: "",
            loggedInRole = prefs[Keys.LOGGED_IN_ROLE] ?: "",
            stockViewMode = if (prefs[Keys.STOCK_VIEW_MODE] == "GRID") "GRID" else "LIST"
        )
    }

    suspend fun setLanguage(lang: AppLang) {
        context.dataStore.edit { it[Keys.LANG] = lang.code }
    }

    suspend fun setStockViewMode(mode: String) {
        context.dataStore.edit { it[Keys.STOCK_VIEW_MODE] = if (mode == "GRID") "GRID" else "LIST" }
    }

    suspend fun updatePin(newPin: String) {
        context.dataStore.edit { it[Keys.PIN_HASH] = sha256(newPin) }
    }

    suspend fun updateShopInfo(
        name: String,
        nameHi: String,
        phone: String,
        address: String,
        gstin: String,
        defaultGst: Boolean
    ) {
        context.dataStore.edit {
            it[Keys.SHOP_NAME] = name.trim().ifBlank { "Chauhan Ganaral store" }
            it[Keys.SHOP_NAME_HI] = nameHi.trim().ifBlank { name.trim() }
            it[Keys.SHOP_PHONE] = phone.trim()
            it[Keys.SHOP_ADDRESS] = address.trim()
            it[Keys.GSTIN] = gstin.trim()
            it[Keys.DEFAULT_GST] = defaultGst
        }
    }

    suspend fun savePrinter(address: String, name: String) {
        context.dataStore.edit {
            it[Keys.PRINTER_MAC] = address
            it[Keys.PRINTER_NAME] = name
        }
    }

    suspend fun saveSession(uid: String, mobile: String, role: String, email: String = "") {
        context.dataStore.edit {
            it[Keys.LOGGED_IN_UID] = uid
            it[Keys.LOGGED_IN_EMAIL] = email.trim().lowercase()
            it[Keys.LOGGED_IN_MOBILE] = mobile
            it[Keys.LOGGED_IN_ROLE] = role
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit {
            it.remove(Keys.LOGGED_IN_UID)
            it.remove(Keys.LOGGED_IN_EMAIL)
            it.remove(Keys.LOGGED_IN_MOBILE)
            it.remove(Keys.LOGGED_IN_ROLE)
        }
    }

    fun verifyPin(entered: String, storedHash: String): Boolean =
        sha256(entered) == storedHash

    companion object {
        fun sha256(input: String): String {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
            return bytes.joinToString("") { "%02x".format(it) }
        }
    }
}
