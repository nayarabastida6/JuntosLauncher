package com.nayarabastida.juntoslauncher

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.json.JSONArray
import org.json.JSONObject

/**
 * Utilidades locales de preferencias (PIN, contactos y módulo de medicinas en SharedPreferences)
 * y accesos seguros a acciones del sistema (marcador telefónico, WhatsApp y ajustes).
 */
object LauncherPreferences {

    private const val PREFS_NAME = "juntos_launcher_prefs"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_CONTACTS_JSON = "contacts_json"
    private const val KEY_MEDICINES_ENABLED = "medicines_enabled"
    private const val KEY_MEDICINES_JSON = "medicines_json"

    const val DEFAULT_PIN = "1234"
    private const val SPAIN_PHONE_PREFIX = "34"
    private const val WHATSAPP_PACKAGE = "com.whatsapp"

    // -------------------------------------------------------------------------
    // PIN DE ADMINISTRACIÓN
    // -------------------------------------------------------------------------

    fun getAdminPin(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ADMIN_PIN, DEFAULT_PIN) ?: DEFAULT_PIN
    }

    fun verifyAdminPin(context: Context, inputPin: String): Boolean {
        return inputPin == getAdminPin(context)
    }

    fun saveAdminPin(context: Context, newPin: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ADMIN_PIN, newPin).apply()
    }

    // -------------------------------------------------------------------------
    // CONTACTOS Y FAVORITOS (SharedPreferences + org.json)
    // -------------------------------------------------------------------------

    /**
     * Obtiene la lista completa de contactos guardados localmente.
     * Si es el primer arranque (aún no existe la clave en SharedPreferences),
     * carga los contactos iniciales por defecto (Ana, Mirella, Enfermero, etc.).
     */
    fun getContacts(context: Context): List<FavoriteContact> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_CONTACTS_JSON, null)
            ?: return LauncherSampleData.phoneBookContacts

        val result = mutableListOf<FavoriteContact>()
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                val phone = obj.optString("phoneNumber")
                if (id.isBlank() || name.isBlank() || phone.isBlank()) continue

                val fallbackPalette = LauncherSampleData.contactAvatarPalette[
                    i % LauncherSampleData.contactAvatarPalette.size
                ]
                val bgColor = if (obj.has("avatarBgArgb")) {
                    Color(obj.optInt("avatarBgArgb", fallbackPalette.first.toArgb()))
                } else {
                    fallbackPalette.first
                }
                val inkColor = if (obj.has("avatarInkArgb")) {
                    Color(obj.optInt("avatarInkArgb", fallbackPalette.second.toArgb()))
                } else {
                    fallbackPalette.second
                }
                val samplePhotoRes = LauncherSampleData.phoneBookContacts
                    .firstOrNull { it.id == id }
                    ?.photoRes

                result.add(
                    FavoriteContact(
                        id = id,
                        name = name,
                        phoneNumber = phone,
                        avatarBg = bgColor,
                        avatarInk = inkColor,
                        relation = obj.optString("relation", ""),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        photoRes = samplePhotoRes
                    )
                )
            }
        } catch (_: Exception) {
            return LauncherSampleData.phoneBookContacts
        }

        return result
    }

    /**
     * Devuelve los primeros 3 contactos marcados como favoritos para mostrar en HomeScreen.
     */
    fun getFavoriteContactsForHome(context: Context): List<FavoriteContact> {
        return getContacts(context).filter { it.isFavorite }.take(3)
    }

    /**
     * Guarda la lista completa de contactos en SharedPreferences en formato JSON.
     */
    fun saveContacts(context: Context, contacts: List<FavoriteContact>) {
        val array = JSONArray()
        contacts.forEach { contact ->
            val obj = JSONObject().apply {
                put("id", contact.id)
                put("name", contact.name)
                put("phoneNumber", contact.phoneNumber)
                put("relation", contact.relation)
                put("isFavorite", contact.isFavorite)
                put("avatarBgArgb", contact.avatarBg.toArgb())
                put("avatarInkArgb", contact.avatarInk.toArgb())
            }
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CONTACTS_JSON, array.toString()).apply()
    }

    /**
     * Añade un contacto nuevo o actualiza uno existente manteniendo su posición.
     */
    fun upsertContact(context: Context, contact: FavoriteContact): List<FavoriteContact> {
        val current = getContacts(context).toMutableList()
        val index = current.indexOfFirst { it.id == contact.id }
        if (index >= 0) {
            current[index] = contact
        } else {
            current.add(contact)
        }
        saveContacts(context, current)
        return current
    }

    /**
     * Elimina un contacto por su [contactId] y devuelve la lista actualizada.
     */
    fun deleteContact(context: Context, contactId: String): List<FavoriteContact> {
        val updated = getContacts(context).filterNot { it.id == contactId }
        saveContacts(context, updated)
        return updated
    }

    /**
     * Asigna un par de colores legible para el avatar según la cantidad actual de contactos.
     */
    fun pickAvatarColors(indexHint: Int): Pair<Color, Color> {
        val palette = LauncherSampleData.contactAvatarPalette
        val safeIndex = (indexHint and 0x7FFFFFFF) % palette.size
        return palette[safeIndex]
    }

    // -------------------------------------------------------------------------
    // MÓDULO DE RECORDATORIOS DE MEDICINAS (DESACTIVADO POR DEFECTO)
    // -------------------------------------------------------------------------

    fun isMedicinesEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_MEDICINES_ENABLED, false)
    }

    fun setMedicinesEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_MEDICINES_ENABLED, enabled).apply()
    }

    fun getMedicines(context: Context): List<MedicineReminder> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_MEDICINES_JSON, null) ?: return emptyList()

        val result = mutableListOf<MedicineReminder>()
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isBlank() || name.isBlank()) continue
                result.add(
                    MedicineReminder(
                        id = id,
                        name = name,
                        hour = obj.optInt("hour", 9).coerceIn(0, 23),
                        minute = obj.optInt("minute", 0).coerceIn(0, 59),
                        note = obj.optString("note", ""),
                        isEnabled = obj.optBoolean("isEnabled", true)
                    )
                )
            }
        } catch (_: Exception) {
            return emptyList()
        }

        return result.sortedWith(compareBy<MedicineReminder> { it.hour }.thenBy { it.minute })
    }

    fun saveMedicines(context: Context, medicines: List<MedicineReminder>) {
        val sorted = medicines.sortedWith(compareBy<MedicineReminder> { it.hour }.thenBy { it.minute })
        val array = JSONArray()
        sorted.forEach { med ->
            val obj = JSONObject().apply {
                put("id", med.id)
                put("name", med.name)
                put("hour", med.hour)
                put("minute", med.minute)
                put("note", med.note)
                put("isEnabled", med.isEnabled)
            }
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MEDICINES_JSON, array.toString()).apply()
    }

    fun upsertMedicine(context: Context, medicine: MedicineReminder): List<MedicineReminder> {
        val current = getMedicines(context).toMutableList()
        val index = current.indexOfFirst { it.id == medicine.id }
        if (index >= 0) {
            current[index] = medicine
        } else {
            current.add(medicine)
        }
        saveMedicines(context, current)
        return getMedicines(context)
    }

    fun deleteMedicine(context: Context, medicineId: String): List<MedicineReminder> {
        val updated = getMedicines(context).filterNot { it.id == medicineId }
        saveMedicines(context, updated)
        return updated
    }

    fun getMedicineById(context: Context, medicineId: String): MedicineReminder? {
        return getMedicines(context).firstOrNull { it.id == medicineId }
    }

    // -------------------------------------------------------------------------
    // LANZADOR, TELÉFONO, WHATSAPP Y AJUSTES DEL SISTEMA
    // -------------------------------------------------------------------------

    fun isDefaultLauncher(context: Context): Boolean {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName == context.packageName
    }

    fun openHomeLauncherSettings(context: Context) {
        val homeSettingsIntent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(homeSettingsIntent)
        } catch (_: ActivityNotFoundException) {
            openGeneralSettings(context)
        } catch (_: Exception) {
            openGeneralSettings(context)
        }
    }

    fun openGeneralSettings(context: Context) {
        val settingsIntent = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(settingsIntent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudieron abrir los Ajustes en este dispositivo.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Respaldo a Ajustes generales si el fabricante no abre la pantalla directa
            }
        }
        openGeneralSettings(context)
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openGeneralSettings(context)
        }
    }

    fun dialPhoneNumber(context: Context, phoneNumber: String) {
        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phoneNumber")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(dialIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Este dispositivo no tiene aplicación de teléfono instalada.",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir el marcador de llamadas.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun openWhatsAppChat(context: Context, phoneNumber: String) {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) {
            Toast.makeText(
                context,
                "Este contacto no tiene un número de teléfono válido.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val phoneWithPrefix = if (digitsOnly.startsWith(SPAIN_PHONE_PREFIX) && digitsOnly.length > 9) {
            digitsOnly
        } else {
            "$SPAIN_PHONE_PREFIX$digitsOnly"
        }

        val whatsappIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://api.whatsapp.com/send?phone=$phoneWithPrefix")
            setPackage(WHATSAPP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "WhatsApp no está instalado en este dispositivo.",
                Toast.LENGTH_LONG
            ).show()
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir WhatsApp para este contacto.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}