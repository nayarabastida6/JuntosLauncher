package com.nayarabastida.juntoslauncher

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Receptor de alarmas de medicinas:
 * - Si el dispositivo se reinicia (BOOT_COMPLETED), reprograma las tomas activas.
 * - Cuando salta una alarma, reprograma la toma del día siguiente, publica una notificación
 *   de máxima prioridad con FullScreenIntent e intenta abrir MedicineAlertActivity.
 */
class MedicineAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return

        // Reprogramación automática tras reinicio o actualización de la app
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            if (LauncherPreferences.isMedicinesEnabled(context)) {
                MedicineAlarmScheduler.rescheduleAllActiveMedicines(context)
            }
            return
        }

        if (action != ACTION_TRIGGER_MEDICINE_ALARM) return

        // Si el módulo fue desactivado mientras tanto, no mostramos ningún aviso
        if (!LauncherPreferences.isMedicinesEnabled(context)) return

        val medicineId = intent.getStringExtra(EXTRA_MEDICINE_ID).orEmpty()
        val medicineName = intent.getStringExtra(EXTRA_MEDICINE_NAME).orEmpty()
        val medicineNote = intent.getStringExtra(EXTRA_MEDICINE_NOTE).orEmpty()
        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)

        if (medicineName.isBlank()) return

        // Si es la toma diaria normal, dejamos ya programada la de mañana
        if (!isSnooze && medicineId.isNotBlank()) {
            val saved = LauncherPreferences.getMedicineById(context, medicineId)
            if (saved != null && saved.isEnabled) {
                MedicineAlarmScheduler.scheduleMedicine(context, saved)
            }
        }

        ensureAlarmNotificationChannel(context)

        val notificationId = notificationIdFor(medicineId)
        val alertIntent = Intent(context, MedicineAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_MEDICINE_ID, medicineId)
            putExtra(EXTRA_MEDICINE_NAME, medicineName)
            putExtra(EXTRA_MEDICINE_NOTE, medicineNote)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            alertIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = if (medicineNote.isNotBlank()) {
            "Es hora de tomar $medicineName ($medicineNote)"
        } else {
            "Es hora de tomar $medicineName"
        }

        val notification = NotificationCompat.Builder(context, MEDICINE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Hora de tu medicina")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        // En Android 13–16 comprobamos de forma segura por si no se concedió POST_NOTIFICATIONS
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Si falta permiso de notificaciones, intentamos igualmente abrir la actividad en primer plano
        }

        // Si JuntosLauncher está activo en primer plano, abrimos la alerta directamente
        try {
            context.startActivity(alertIntent)
        } catch (_: Exception) {
            // En Android 14+ con otra app abierta, la notificación FullScreen/Heads-Up avisará al usuario
        }
    }

    private fun ensureAlarmNotificationChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(MEDICINE_CHANNEL_ID) != null) return

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val channel = NotificationChannel(
            MEDICINE_CHANNEL_ID,
            "Recordatorios de medicinas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisos importantes a la hora de tomar tus medicinas."
            enableVibration(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            setSound(alarmSound, audioAttributes)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_TRIGGER_MEDICINE_ALARM =
            "com.nayarabastida.juntoslauncher.ACTION_TRIGGER_MEDICINE_ALARM"
        const val EXTRA_MEDICINE_ID = "extra_medicine_id"
        const val EXTRA_MEDICINE_NAME = "extra_medicine_name"
        const val EXTRA_MEDICINE_NOTE = "extra_medicine_note"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

        private const val MEDICINE_CHANNEL_ID = "juntos_medicine_alarms"

        fun notificationIdFor(medicineId: String): Int {
            return (medicineId.hashCode() and 0x0FFFFFFF) + 5000
        }
    }
}