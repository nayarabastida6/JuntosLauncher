package com.nayarabastida.juntoslauncher

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.ZonedDateTime

/**
 * Gestor de programación y cancelación de alarmas de medicinas con AlarmManager.
 * Comprueba canScheduleExactAlarms() en Android 12–16 y utiliza setAndAllowWhileIdle
 * como respaldo seguro si el permiso exacto no ha sido concedido todavía.
 */
object MedicineAlarmScheduler {

    /**
     * Comprueba si la app tiene permiso para programar alarmas exactas en este dispositivo.
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    /**
     * Programa la próxima toma diaria de un medicamento concreto (solo si el módulo y la toma están activos).
     */
    fun scheduleMedicine(context: Context, medicine: MedicineReminder) {
        if (!LauncherPreferences.isMedicinesEnabled(context) || !medicine.isEnabled) {
            cancelMedicine(context, medicine.id)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val now = ZonedDateTime.now()
        var nextTrigger = now
            .withHour(medicine.hour)
            .withMinute(medicine.minute)
            .withSecond(0)
            .withNano(0)

        // Si la hora de hoy ya pasó, programamos para mañana a la misma hora
        if (!nextTrigger.isAfter(now)) {
            nextTrigger = nextTrigger.plusDays(1)
        }

        val pendingIntent = buildPendingIntent(
            context = context,
            medicineId = medicine.id,
            medicineName = medicine.name,
            medicineNote = medicine.note,
            isSnooze = false
        )

        scheduleAtMillis(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = nextTrigger.toInstant().toEpochMilli(),
            pendingIntent = pendingIntent
        )
    }

    /**
     * Programa un recordatorio puntual dentro de 10 minutos sin sobrescribir la alarma diaria.
     */
    fun scheduleSnooze10Minutes(
        context: Context,
        medicineId: String,
        medicineName: String,
        medicineNote: String
    ) {
        if (!LauncherPreferences.isMedicinesEnabled(context)) return
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val triggerAtMillis = System.currentTimeMillis() + (10 * 60 * 1000L)
        val pendingIntent = buildPendingIntent(
            context = context,
            medicineId = medicineId,
            medicineName = medicineName,
            medicineNote = medicineNote,
            isSnooze = true
        )

        scheduleAtMillis(
            context = context,
            alarmManager = alarmManager,
            triggerAtMillis = triggerAtMillis,
            pendingIntent = pendingIntent
        )
    }

    /**
     * Cancela tanto la alarma diaria como cualquier aplazamiento pendiente de una medicina.
     */
    fun cancelMedicine(context: Context, medicineId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        listOf(false, true).forEach { isSnooze ->
            val intent = Intent(context, MedicineAlarmReceiver::class.java).apply {
                action = MedicineAlarmReceiver.ACTION_TRIGGER_MEDICINE_ALARM
            }
            val existing = PendingIntent.getBroadcast(
                context,
                requestCodeFor(medicineId, isSnooze),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }

    /**
     * Cancela todas las alarmas programadas (usado al desactivar el interruptor global en Admin).
     */
    fun cancelAllMedicines(context: Context) {
        val medicines = LauncherPreferences.getMedicines(context)
        medicines.forEach { medicine ->
            cancelMedicine(context, medicine.id)
        }
    }

    /**
     * Reprograma todas las tomas activas si el módulo está habilitado; si no, las cancela todas.
     */
    fun rescheduleAllActiveMedicines(context: Context) {
        cancelAllMedicines(context)
        if (!LauncherPreferences.isMedicinesEnabled(context)) return

        LauncherPreferences.getMedicines(context).forEach { medicine ->
            if (medicine.isEnabled) {
                scheduleMedicine(context, medicine)
            }
        }
    }

    private fun scheduleAtMillis(
        context: Context,
        alarmManager: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        if (canScheduleExactAlarms(context)) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
                return
            } catch (_: SecurityException) {
                // Respaldo seguro si el sistema revocó el permiso exacto justo antes de programar
            }
        }

        // Respaldo amigable que no requiere SCHEDULE_EXACT_ALARM
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun buildPendingIntent(
        context: Context,
        medicineId: String,
        medicineName: String,
        medicineNote: String,
        isSnooze: Boolean
    ): PendingIntent {
        val intent = Intent(context, MedicineAlarmReceiver::class.java).apply {
            action = MedicineAlarmReceiver.ACTION_TRIGGER_MEDICINE_ALARM
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_ID, medicineId)
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NAME, medicineName)
            putExtra(MedicineAlarmReceiver.EXTRA_MEDICINE_NOTE, medicineNote)
            putExtra(MedicineAlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
        }

        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(medicineId, isSnooze),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(medicineId: String, isSnooze: Boolean): Int {
        val base = medicineId.hashCode() and 0x0FFFFFFF
        return if (isSnooze) base + 100_000_000 else base
    }
}