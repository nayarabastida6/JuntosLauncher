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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Utilidades locales de preferencias (PIN, contactos, medicinas, emisoras de radio
 * y apps aprobadas en SharedPreferences) y accesos seguros a acciones del sistema.
 */
object LauncherPreferences {

    private const val PREFS_NAME = "juntos_launcher_prefs"
    private const val KEY_ADMIN_PIN = "admin_pin"
    private const val KEY_CONTACTS_JSON = "contacts_json"
    private const val KEY_MEDICINES_ENABLED = "medicines_enabled"
    private const val KEY_MEDICINES_JSON = "medicines_json"
    private const val KEY_RADIO_STATIONS_JSON = "radio_stations_json"
    private const val KEY_APPROVED_PACKAGES_JSON = "approved_packages_json"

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
    // EMISORAS DE RADIO (FASE 3)
    // -------------------------------------------------------------------------

    /**
     * Devuelve todas las emisoras guardadas localmente.
     * Si es la primera vez que se consulta, devuelve las emisoras españolas precargadas.
     */
    fun getRadioStations(context: Context): List<RadioStation> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_RADIO_STATIONS_JSON, null)
            ?: return LauncherSampleData.defaultRadioStations

        val result = mutableListOf<RadioStation>()
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id")
                val name = obj.optString("name")
                val streamUrl = obj.optString("streamUrl")
                if (id.isBlank() || name.isBlank() || streamUrl.isBlank()) continue
                result.add(
                    RadioStation(
                        id = id,
                        name = name,
                        streamUrl = streamUrl,
                        subtitle = obj.optString("subtitle", ""),
                        isEnabled = obj.optBoolean("isEnabled", true)
                    )
                )
            }
        } catch (_: Exception) {
            return LauncherSampleData.defaultRadioStations
        }

        return result
    }

    /**
     * Devuelve únicamente las emisoras activas para mostrar en la pantalla RADIO.
     */
    fun getActiveRadioStations(context: Context): List<RadioStation> {
        return getRadioStations(context).filter { it.isEnabled }
    }

    fun saveRadioStations(context: Context, stations: List<RadioStation>) {
        val array = JSONArray()
        stations.forEach { station ->
            val obj = JSONObject().apply {
                put("id", station.id)
                put("name", station.name)
                put("streamUrl", station.streamUrl)
                put("subtitle", station.subtitle)
                put("isEnabled", station.isEnabled)
            }
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_RADIO_STATIONS_JSON, array.toString()).apply()
    }

    fun upsertRadioStation(context: Context, station: RadioStation): List<RadioStation> {
        val current = getRadioStations(context).toMutableList()
        val index = current.indexOfFirst { it.id == station.id }
        if (index >= 0) {
            current[index] = station
        } else {
            current.add(station)
        }
        saveRadioStations(context, current)
        return current
    }

    fun deleteRadioStation(context: Context, stationId: String): List<RadioStation> {
        val updated = getRadioStations(context).filterNot { it.id == stationId }
        saveRadioStations(context, updated)
        return updated
    }

    // -------------------------------------------------------------------------
    // APLICACIONES Y JUEGOS APROBADOS EN MÁS COSAS (FASE 3)
    // -------------------------------------------------------------------------

    /**
     * Devuelve el conjunto de nombres de paquete aprobados por el administrador.
     */
    fun getApprovedAppPackages(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_APPROVED_PACKAGES_JSON, null) ?: return emptySet()

        val result = linkedSetOf<String>()
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val pkg = array.optString(i)
                if (pkg.isNotBlank()) {
                    result.add(pkg)
                }
            }
        } catch (_: Exception) {
            return emptySet()
        }
        return result
    }

    fun saveApprovedAppPackages(context: Context, packages: Set<String>) {
        val array = JSONArray()
        packages.forEach { pkg -> array.put(pkg) }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_APPROVED_PACKAGES_JSON, array.toString()).apply()
    }

    fun setAppApproved(context: Context, packageName: String, approved: Boolean): Set<String> {
        val updated = getApprovedAppPackages(context).toMutableSet()
        if (approved) {
            updated.add(packageName)
        } else {
            updated.remove(packageName)
        }
        saveApprovedAppPackages(context, updated)
        return updated
    }

    /**
     * Consulta todas las aplicaciones lanzables instaladas en el dispositivo (excluyendo JuntosLauncher),
     * cargando su icono real y ordenándolas alfabéticamente.
     */
    fun loadLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, 0)
        }

        val seenPackages = HashSet<String>()
        val apps = mutableListOf<InstalledAppInfo>()

        for (info in resolveInfos) {
            val packageName = info.activityInfo?.packageName ?: continue
            if (packageName == context.packageName) continue
            if (!seenPackages.add(packageName)) continue

            val label = info.loadLabel(pm)?.toString()?.trim()?.ifBlank { packageName }
                ?: packageName
            val iconBitmap = try {
                info.loadIcon(pm).toBitmap(width = 112, height = 112).asImageBitmap()
            } catch (_: Exception) {
                null
            }

            apps.add(
                InstalledAppInfo(
                    packageName = packageName,
                    label = label,
                    icon = iconBitmap
                )
            )
        }

        val localeEs = Locale("es", "ES")
        return apps.sortedBy { it.label.lowercase(localeEs) }
    }

    /**
     * Devuelve únicamente las aplicaciones aprobadas que siguen instaladas en el dispositivo.
     */
    fun loadApprovedLaunchableApps(context: Context): List<InstalledAppInfo> {
        val approved = getApprovedAppPackages(context)
        if (approved.isEmpty()) return emptyList()
        return loadLaunchableApps(context).filter { it.packageName in approved }
    }

    /**
     * Abre una aplicación instalada por su [packageName] de forma segura.
     * Si fue desinstalada o falla al abrir, avisa con un Toast amigable sin cerrar el lanzador.
     */
    fun launchExternalApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            Toast.makeText(
                context,
                "Esta aplicación ya no está instalada en el dispositivo.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir esta aplicación.",
                Toast.LENGTH_LONG
            ).show()
            false
        }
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