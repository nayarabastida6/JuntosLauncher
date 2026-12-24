package com.nayarabastida.juntoslauncher

import android.Manifest
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.util.Base64
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.Collator
import java.util.Locale

enum class TextScaleOption(
    val storageKey: String,
    val label: String,
    val scaleFactor: Float
) {
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Grande", 1.12f),
    EXTRA_LARGE("extra_large", "Muy grande", 1.24f);

    companion object {
        fun fromStorageKey(key: String?): TextScaleOption {
            return entries.firstOrNull { it.storageKey == key } ?: NORMAL
        }
    }
}

private data class SystemContactMeta(
    val isFavorite: Boolean? = null,
    val relation: String = "",
    val customPhotoPath: String? = null
)

object LauncherPreferences {

    private const val PREFS_NAME = "juntos_launcher_prefs"

    private const val KEY_LEGACY_ADMIN_PIN = "admin_pin"
    private const val KEY_ADMIN_PIN_HASH = "admin_pin_hash"
    private const val KEY_ADMIN_PIN_SALT = "admin_pin_salt"

    private const val KEY_TEXT_SCALE = "accessibility_text_scale"
    private const val KEY_HIGH_CONTRAST = "accessibility_high_contrast"

    private const val KEY_CONTACTS_JSON = "contacts_json"
    private const val KEY_SYSTEM_CONTACT_META_JSON = "system_contact_meta_json"
    private const val KEY_MEDICINES_ENABLED = "medicines_enabled"
    private const val KEY_MEDICINES_JSON = "medicines_json"
    private const val KEY_RADIO_STATIONS_JSON = "radio_stations_json"
    private const val KEY_APPROVED_PACKAGES_JSON = "approved_packages_json"

    const val DEFAULT_PIN = "1234"
    private const val SPAIN_PHONE_PREFIX = "34"
    private const val WHATSAPP_PACKAGE = "com.whatsapp"
    private const val MEET_PACKAGE = "com.google.android.apps.tachyon"
    private const val WHATSAPP_VIDEO_MIME = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
    private const val MEET_VIDEO_MIME = "vnd.android.cursor.item/com.google.android.apps.tachyon.video"

    // -------------------------------------------------------------------------
    // SEGURIDAD DEL PIN (SHA-256 + SALT + MIGRACIÓN AUTOMÁTICA)
    // -------------------------------------------------------------------------

    private fun ensurePinMigrated(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val hasHash = !prefs.getString(KEY_ADMIN_PIN_HASH, null).isNullOrBlank()
        val hasSalt = !prefs.getString(KEY_ADMIN_PIN_SALT, null).isNullOrBlank()
        if (hasHash && hasSalt) return

        val legacyPlainPin = prefs.getString(KEY_LEGACY_ADMIN_PIN, null)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_PIN

        saveAdminPin(context, legacyPlainPin)
    }

    fun verifyAdminPin(context: Context, inputPin: String): Boolean {
        ensurePinMigrated(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saltBase64 = prefs.getString(KEY_ADMIN_PIN_SALT, null) ?: return false
        val hashBase64 = prefs.getString(KEY_ADMIN_PIN_HASH, null) ?: return false

        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(hashBase64, Base64.NO_WRAP)
            val actualHash = sha256WithSalt(salt, inputPin)
            MessageDigest.isEqual(expectedHash, actualHash)
        } catch (_: Exception) {
            false
        }
    }

    fun saveAdminPin(context: Context, newPin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = sha256WithSalt(salt, newPin)

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ADMIN_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_ADMIN_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .remove(KEY_LEGACY_ADMIN_PIN)
            .apply()
    }

    fun isUsingDefaultPin(context: Context): Boolean {
        return verifyAdminPin(context, DEFAULT_PIN)
    }

    private fun sha256WithSalt(salt: ByteArray, pin: String): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        digest.update(":".toByteArray(Charsets.UTF_8))
        digest.update(pin.toByteArray(Charsets.UTF_8))
        return digest.digest()
    }

    // -------------------------------------------------------------------------
    // ACCESIBILIDAD VISUAL
    // -------------------------------------------------------------------------

    fun getTextScaleOption(context: Context): TextScaleOption {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return TextScaleOption.fromStorageKey(prefs.getString(KEY_TEXT_SCALE, null))
    }

    fun setTextScaleOption(context: Context, option: TextScaleOption) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TEXT_SCALE, option.storageKey).apply()
    }

    fun isHighContrastEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_HIGH_CONTRAST, false)
    }

    fun setHighContrastEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()
    }

    // -------------------------------------------------------------------------
    // CONTACTOS SINCRONIZADOS CON ANDROID + FAVORITOS Y FOTOS EN filesDir
    // -------------------------------------------------------------------------

    fun hasReadContactsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun getContacts(context: Context): List<FavoriteContact> {
        return if (hasReadContactsPermission(context)) {
            querySystemContacts(context)
        } else {
            getLocalFallbackContacts(context)
        }
    }

    fun getFavoriteContactsForHome(context: Context): List<FavoriteContact> {
        return getContacts(context).filter { it.isFavorite }.take(3)
    }

    private fun querySystemContacts(context: Context): List<FavoriteContact> {
        val metaMap = getSystemContactMetaMap(context)
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone.STARRED
        )

        data class RawSystemContact(
            val contactId: Long,
            val name: String,
            val phone: String,
            val phoneType: Int,
            val photoUri: String?,
            val starred: Boolean
        )

        val byContactId = LinkedHashMap<Long, RawSystemContact>()

        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} COLLATE NOCASE ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_URI)
                val thumbIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val starredIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (cursor.moveToNext()) {
                    if (idIdx < 0 || numIdx < 0) continue
                    val contactId = cursor.getLong(idIdx)
                    val rawNumber = cursor.getString(numIdx)?.trim().orEmpty()
                    if (rawNumber.isBlank()) continue

                    val displayName = if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.trim().orEmpty().ifBlank { rawNumber }
                    } else {
                        rawNumber
                    }
                    val phoneType = if (typeIdx >= 0) cursor.getInt(typeIdx) else 0
                    val photoUri = (if (photoIdx >= 0) cursor.getString(photoIdx) else null)
                        ?: (if (thumbIdx >= 0) cursor.getString(thumbIdx) else null)
                    val starred = starredIdx >= 0 && cursor.getInt(starredIdx) == 1

                    val existing = byContactId[contactId]
                    if (existing == null ||
                        (existing.phoneType != ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE &&
                                phoneType == ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE)
                    ) {
                        byContactId[contactId] = RawSystemContact(
                            contactId = contactId,
                            name = displayName,
                            phone = rawNumber,
                            phoneType = phoneType,
                            photoUri = photoUri,
                            starred = starred
                        )
                    }
                }
            }
        } catch (_: SecurityException) {
            return getLocalFallbackContacts(context)
        } catch (_: Exception) {
            return emptyList()
        }

        val collator = Collator.getInstance(Locale("es", "ES")).apply {
            strength = Collator.PRIMARY
        }

        return byContactId.values
            .sortedWith { a, b -> collator.compare(a.name, b.name) }
            .mapIndexed { index, raw ->
                val key = systemContactKey(raw.contactId)
                val meta = metaMap[key]
                val (bgColor, inkColor) = pickAvatarColors(raw.contactId.toInt() + index)
                val customPath = meta?.customPhotoPath?.takeIf { File(it).exists() }

                FavoriteContact(
                    id = key,
                    name = raw.name,
                    phoneNumber = raw.phone,
                    avatarBg = bgColor,
                    avatarInk = inkColor,
                    relation = meta?.relation.orEmpty(),
                    isFavorite = meta?.isFavorite ?: raw.starred,
                    systemContactId = raw.contactId,
                    systemPhotoUri = raw.photoUri,
                    customPhotoPath = customPath
                )
            }
    }

    private fun systemContactKey(contactId: Long): String = "sys_$contactId"

    private fun getSystemContactMetaMap(context: Context): Map<String, SystemContactMeta> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_SYSTEM_CONTACT_META_JSON, null) ?: return emptyMap()

        val result = HashMap<String, SystemContactMeta>()
        try {
            val root = JSONObject(rawJson)
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                val fav = if (obj.has("isFavorite") && !obj.isNull("isFavorite")) {
                    obj.optBoolean("isFavorite")
                } else {
                    null
                }
                result[key] = SystemContactMeta(
                    isFavorite = fav,
                    relation = obj.optString("relation", ""),
                    customPhotoPath = obj.optString("customPhotoPath", "").ifBlank { null }
                )
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        return result
    }

    private fun saveSystemContactMetaMap(context: Context, map: Map<String, SystemContactMeta>) {
        val root = JSONObject()
        map.forEach { (key, meta) ->
            val obj = JSONObject().apply {
                if (meta.isFavorite != null) put("isFavorite", meta.isFavorite)
                put("relation", meta.relation)
                if (!meta.customPhotoPath.isNullOrBlank()) put("customPhotoPath", meta.customPhotoPath)
            }
            root.put(key, obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SYSTEM_CONTACT_META_JSON, root.toString()).apply()
    }

    fun getLocalFallbackContacts(context: Context): List<FavoriteContact> {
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
                val customPath = obj.optString("customPhotoPath", "")
                    .ifBlank { null }
                    ?.takeIf { File(it).exists() }

                result.add(
                    FavoriteContact(
                        id = id,
                        name = name,
                        phoneNumber = phone,
                        avatarBg = bgColor,
                        avatarInk = inkColor,
                        relation = obj.optString("relation", ""),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        customPhotoPath = customPath,
                        photoRes = samplePhotoRes
                    )
                )
            }
        } catch (_: Exception) {
            return LauncherSampleData.phoneBookContacts
        }

        return result
    }

    fun saveLocalFallbackContacts(context: Context, contacts: List<FavoriteContact>) {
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
                if (!contact.customPhotoPath.isNullOrBlank()) {
                    put("customPhotoPath", contact.customPhotoPath)
                }
            }
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_CONTACTS_JSON, array.toString()).apply()
    }

    fun upsertLocalContact(context: Context, contact: FavoriteContact): List<FavoriteContact> {
        val current = getLocalFallbackContacts(context).toMutableList()
        val index = current.indexOfFirst { it.id == contact.id }
        if (index >= 0) current[index] = contact else current.add(contact)
        saveLocalFallbackContacts(context, current)
        return current
    }

    fun deleteLocalContact(context: Context, contactId: String): List<FavoriteContact> {
        val existing = getLocalFallbackContacts(context).firstOrNull { it.id == contactId }
        deletePhotoFileIfExists(existing?.customPhotoPath)
        val updated = getLocalFallbackContacts(context).filterNot { it.id == contactId }
        saveLocalFallbackContacts(context, updated)
        return updated
    }

    fun setContactFavorite(
        context: Context,
        contact: FavoriteContact,
        isFavorite: Boolean
    ): List<FavoriteContact> {
        if (contact.systemContactId != null) {
            val map = getSystemContactMetaMap(context).toMutableMap()
            val current = map[contact.id] ?: SystemContactMeta()
            map[contact.id] = current.copy(isFavorite = isFavorite)
            saveSystemContactMetaMap(context, map)
        } else {
            upsertLocalContact(context, contact.copy(isFavorite = isFavorite))
        }
        return getContacts(context)
    }

    fun updateContactRelation(
        context: Context,
        contact: FavoriteContact,
        relation: String
    ): List<FavoriteContact> {
        val cleanRelation = relation.trim()
        if (contact.systemContactId != null) {
            val map = getSystemContactMetaMap(context).toMutableMap()
            val current = map[contact.id] ?: SystemContactMeta(isFavorite = contact.isFavorite)
            map[contact.id] = current.copy(relation = cleanRelation)
            saveSystemContactMetaMap(context, map)
        } else {
            upsertLocalContact(context, contact.copy(relation = cleanRelation))
        }
        return getContacts(context)
    }

    fun saveContactCustomPhoto(
        context: Context,
        contact: FavoriteContact,
        sourceUri: Uri
    ): List<FavoriteContact> {
        val savedPath = copyAndScaleImageToFilesDir(context, contact.id, sourceUri)
        if (savedPath == null) {
            Toast.makeText(context, "No se pudo guardar la foto seleccionada.", Toast.LENGTH_LONG).show()
            return getContacts(context)
        }

        if (contact.customPhotoPath != null && contact.customPhotoPath != savedPath) {
            deletePhotoFileIfExists(contact.customPhotoPath)
        }

        if (contact.systemContactId != null) {
            val map = getSystemContactMetaMap(context).toMutableMap()
            val current = map[contact.id] ?: SystemContactMeta(isFavorite = contact.isFavorite)
            map[contact.id] = current.copy(customPhotoPath = savedPath)
            saveSystemContactMetaMap(context, map)
        } else {
            upsertLocalContact(context, contact.copy(customPhotoPath = savedPath))
        }
        return getContacts(context)
    }

    fun removeContactCustomPhoto(context: Context, contact: FavoriteContact): List<FavoriteContact> {
        deletePhotoFileIfExists(contact.customPhotoPath)
        if (contact.systemContactId != null) {
            val map = getSystemContactMetaMap(context).toMutableMap()
            val current = map[contact.id] ?: SystemContactMeta(isFavorite = contact.isFavorite)
            map[contact.id] = current.copy(customPhotoPath = null)
            saveSystemContactMetaMap(context, map)
        } else {
            upsertLocalContact(context, contact.copy(customPhotoPath = null))
        }
        return getContacts(context)
    }

    private fun copyAndScaleImageToFilesDir(
        context: Context,
        contactId: String,
        sourceUri: Uri
    ): String? {
        return try {
            val maxSizePx = 512
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    val maxDim = maxOf(info.size.width, info.size.height)
                    if (maxDim > maxSizePx && maxDim > 0) {
                        val ratio = maxSizePx.toFloat() / maxDim.toFloat()
                        decoder.setTargetSize(
                            (info.size.width * ratio).toInt().coerceAtLeast(1),
                            (info.size.height * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > maxSizePx ||
                    bounds.outHeight / sampleSize > maxSizePx
                ) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            } ?: return null

            val photosDir = File(context.filesDir, "contact_photos").apply { mkdirs() }
            val safeName = contactId.replace(Regex("[^A-Za-z0-9_-]"), "_")
            val targetFile = File(photosDir, "photo_${safeName}_${System.currentTimeMillis()}.jpg")

            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            targetFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun deletePhotoFileIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }

    fun pickAvatarColors(indexHint: Int): Pair<Color, Color> {
        val palette = LauncherSampleData.contactAvatarPalette
        val safeIndex = (indexHint and 0x7FFFFFFF) % palette.size
        return palette[safeIndex]
    }

    fun openSystemContactsApp(context: Context) {
        val contactsIntent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(contactsIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir la aplicación de Contactos del sistema.", Toast.LENGTH_LONG).show()
        }
    }

    // -------------------------------------------------------------------------
    // GALERÍA AUTOMÁTICA DEL DISPOSITIVO (MediaStore)
    // -------------------------------------------------------------------------

    fun requiredImagesPermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun hasImagesAccess(context: Context): Boolean {
        val fullGranted = ContextCompat.checkSelfPermission(
            context,
            requiredImagesPermission()
        ) == PackageManager.PERMISSION_GRANTED

        val partialGranted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
                ) == PackageManager.PERMISSION_GRANTED

        return fullGranted || partialGranted
    }

    fun hasOnlyPartialImagesAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        val fullGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_IMAGES
        ) == PackageManager.PERMISSION_GRANTED
        val partialGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        ) == PackageManager.PERMISSION_GRANTED
        return !fullGranted && partialGranted
    }

    fun loadAllDevicePhotos(context: Context): List<DevicePhotoItem> {
        if (!hasImagesAccess(context)) return emptyList()

        val result = mutableListOf<DevicePhotoItem>()
        val projection = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
        val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC, ${MediaStore.Images.Media._ID} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                val nameCol = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)

                while (cursor.moveToNext()) {
                    if (idCol < 0) continue
                    val id = cursor.getLong(idCol)
                    val displayName = if (nameCol >= 0) {
                        cursor.getString(nameCol).orEmpty().ifBlank { "Foto" }
                    } else "Foto"
                    val contentUri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    result.add(DevicePhotoItem(id = id, uri = contentUri, displayName = displayName))
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        } catch (_: Exception) {
            return emptyList()
        }

        return result
    }

    // -------------------------------------------------------------------------
    // MÓDULO DE RECORDATORIOS DE MEDICINAS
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
        if (index >= 0) current[index] = medicine else current.add(medicine)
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
    // EMISORAS DE RADIO
    // -------------------------------------------------------------------------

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
        if (index >= 0) current[index] = station else current.add(station)
        saveRadioStations(context, current)
        return current
    }

    fun deleteRadioStation(context: Context, stationId: String): List<RadioStation> {
        val updated = getRadioStations(context).filterNot { it.id == stationId }
        saveRadioStations(context, updated)
        return updated
    }

    // -------------------------------------------------------------------------
    // APLICACIONES Y JUEGOS APROBADOS EN MÁS COSAS
    // -------------------------------------------------------------------------

    fun getApprovedAppPackages(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawJson = prefs.getString(KEY_APPROVED_PACKAGES_JSON, null) ?: return emptySet()

        val result = linkedSetOf<String>()
        try {
            val array = JSONArray(rawJson)
            for (i in 0 until array.length()) {
                val pkg = array.optString(i)
                if (pkg.isNotBlank()) result.add(pkg)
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
        if (approved) updated.add(packageName) else updated.remove(packageName)
        saveApprovedAppPackages(context, updated)
        return updated
    }

    fun loadLaunchableApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }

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

            val label = info.loadLabel(pm)?.toString()?.trim()?.ifBlank { packageName } ?: packageName
            val iconBitmap = try {
                info.loadIcon(pm).toBitmap(width = 112, height = 112).asImageBitmap()
            } catch (_: Exception) {
                null
            }

            apps.add(InstalledAppInfo(packageName = packageName, label = label, icon = iconBitmap))
        }

        val localeEs = Locale("es", "ES")
        return apps.sortedBy { it.label.lowercase(localeEs) }
    }

    fun loadApprovedLaunchableApps(context: Context): List<InstalledAppInfo> {
        val approved = getApprovedAppPackages(context)
        if (approved.isEmpty()) return emptyList()
        return loadLaunchableApps(context).filter { it.packageName in approved }
    }

    fun launchExternalApp(context: Context, packageName: String): Boolean {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent == null) {
            Toast.makeText(context, "Esta aplicación ya no está instalada en el dispositivo.", Toast.LENGTH_LONG).show()
            return false
        }

        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(launchIntent)
            true
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir esta aplicación.", Toast.LENGTH_LONG).show()
            false
        }
    }

    // -------------------------------------------------------------------------
    // LLAMADA DIRECTA (ACTION_CALL) Y VIDEOLLAMADAS DIRECTAS (WHATSAPP / MEET)
    // -------------------------------------------------------------------------

    fun placeDirectVoiceCall(context: Context, phoneNumber: String) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPermission) {
            dialPhoneNumber(context, phoneNumber)
            return
        }

        val callIntent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:$phoneNumber")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(callIntent)
        } catch (_: Exception) {
            dialPhoneNumber(context, phoneNumber)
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
            Toast.makeText(context, "Este dispositivo no tiene aplicación de teléfono instalada.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir el marcador de llamadas.", Toast.LENGTH_LONG).show()
        }
    }

    fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun isGoogleMeetInstalled(context: Context): Boolean = isPackageInstalled(context, MEET_PACKAGE)

    fun startWhatsAppVideoCall(context: Context, contact: FavoriteContact) {
        if (!isPackageInstalled(context, WHATSAPP_PACKAGE)) {
            Toast.makeText(context, "WhatsApp no está instalado en este dispositivo.", Toast.LENGTH_LONG).show()
            return
        }

        val videoDataId = findContactDataRowId(
            context = context,
            mimeType = WHATSAPP_VIDEO_MIME,
            systemContactId = contact.systemContactId,
            phoneNumber = contact.phoneNumber
        )

        if (videoDataId != null) {
            val directIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse("content://com.android.contacts/data/$videoDataId"), WHATSAPP_VIDEO_MIME)
                setPackage(WHATSAPP_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(directIntent)
                return
            } catch (_: Exception) {
            }
        }

        openWhatsAppChat(context, contact.phoneNumber)
    }

    fun openWhatsAppChat(context: Context, phoneNumber: String) {
        val phoneWithPrefix = formatSpainPhoneWithPrefix(phoneNumber)
        if (phoneWithPrefix == null) {
            Toast.makeText(context, "Este contacto no tiene un número de teléfono válido.", Toast.LENGTH_LONG).show()
            return
        }

        val whatsappIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://api.whatsapp.com/send?phone=$phoneWithPrefix")
            setPackage(WHATSAPP_PACKAGE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "WhatsApp no está instalado en este dispositivo.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir WhatsApp para este contacto.", Toast.LENGTH_LONG).show()
        }
    }

    fun startGoogleMeetVideoCall(context: Context, contact: FavoriteContact) {
        if (!isGoogleMeetInstalled(context)) {
            Toast.makeText(context, "Google Meet no está instalado en este dispositivo.", Toast.LENGTH_LONG).show()
            return
        }

        val meetDataId = findContactDataRowId(
            context = context,
            mimeType = MEET_VIDEO_MIME,
            systemContactId = contact.systemContactId,
            phoneNumber = contact.phoneNumber
        )

        if (meetDataId != null) {
            val directIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse("content://com.android.contacts/data/$meetDataId"), MEET_VIDEO_MIME)
                setPackage(MEET_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(directIntent)
                return
            } catch (_: Exception) {
            }
        }

        val phoneWithPrefix = formatSpainPhoneWithPrefix(contact.phoneNumber)
        if (phoneWithPrefix != null) {
            val callIntent = Intent("com.google.android.apps.tachyon.action.CALL").apply {
                data = Uri.parse("tel:+$phoneWithPrefix")
                setPackage(MEET_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(callIntent)
                return
            } catch (_: Exception) {
            }
        }

        Toast.makeText(
            context,
            "No se pudo iniciar la videollamada directa con ${contact.name} en Meet; abriendo Google Meet.",
            Toast.LENGTH_LONG
        ).show()
        launchExternalApp(context, MEET_PACKAGE)
    }

    private fun findContactDataRowId(
        context: Context,
        mimeType: String,
        systemContactId: Long?,
        phoneNumber: String
    ): Long? {
        if (!hasReadContactsPermission(context)) return null

        val targetDigits = phoneNumber.filter { it.isDigit() }
        val targetSuffix = if (targetDigits.length >= 9) targetDigits.takeLast(9) else targetDigits
        val projection = arrayOf(
            ContactsContract.Data._ID,
            ContactsContract.Data.CONTACT_ID,
            ContactsContract.Data.DATA1,
            ContactsContract.Data.DATA3
        )

        return try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                "${ContactsContract.Data.MIMETYPE} = ?",
                arrayOf(mimeType),
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.Data._ID)
                val contactIdIdx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                val data1Idx = cursor.getColumnIndex(ContactsContract.Data.DATA1)
                val data3Idx = cursor.getColumnIndex(ContactsContract.Data.DATA3)

                var fallbackByPhone: Long? = null
                while (cursor.moveToNext()) {
                    if (idIdx < 0) continue
                    val rowId = cursor.getLong(idIdx)
                    val rowContactId = if (contactIdIdx >= 0) cursor.getLong(contactIdIdx) else -1L
                    if (systemContactId != null && rowContactId == systemContactId) return rowId

                    if (fallbackByPhone == null && targetSuffix.isNotEmpty()) {
                        val d1 = if (data1Idx >= 0) cursor.getString(data1Idx)?.filter { it.isDigit() }.orEmpty() else ""
                        val d3 = if (data3Idx >= 0) cursor.getString(data3Idx)?.filter { it.isDigit() }.orEmpty() else ""
                        if (d1.endsWith(targetSuffix) || d3.endsWith(targetSuffix)) fallbackByPhone = rowId
                    }
                }
                fallbackByPhone
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun formatSpainPhoneWithPrefix(phoneNumber: String): String? {
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        if (digitsOnly.isEmpty()) return null
        return if (digitsOnly.startsWith(SPAIN_PHONE_PREFIX) && digitsOnly.length > 9) {
            digitsOnly
        } else {
            "$SPAIN_PHONE_PREFIX$digitsOnly"
        }
    }

    // -------------------------------------------------------------------------
    // LANZADOR PREDETERMINADO (RoleManager + respaldo), BATERÍA Y AJUSTES
    // -------------------------------------------------------------------------

    /**
     * En Android 10+ (API 29+) usa RoleManager.isRoleHeld(ROLE_HOME), que consulta
     * directamente al sistema sin verse afectado por filtros de visibilidad de paquetes.
     * En API 26–28 hace respaldo con PackageManager.resolveActivity + CATEGORY_HOME.
     */
    fun isDefaultLauncher(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }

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

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun openBatterySettings(context: Context) {
        val batteryOptIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(batteryOptIntent)
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }

    fun openAppDetailsSettings(context: Context) {
        val detailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(detailsIntent)
        } catch (_: Exception) {
            openGeneralSettings(context)
        }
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
            Toast.makeText(context, "No se pudieron abrir los Ajustes en este dispositivo.", Toast.LENGTH_LONG).show()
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
            openAppDetailsSettings(context)
        }
    }
}