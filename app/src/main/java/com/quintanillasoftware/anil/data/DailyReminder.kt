package com.quintanillasoftware.anil.data

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.quintanillasoftware.anil.MainActivity
import com.quintanillasoftware.anil.R
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * v0.9.0: aviso diario del Encargo del día. Viene apagado; se enciende en Ajustes.
 *
 * Una alarma no exacta (no pide el permiso de alarmas exactas) suena cerca de la
 * hora elegida. Desde la v0.13.0 solo suena si los avisos del taller ([WorkshopNotices])
 * están apagados. Si ese día ya se resolvió el encargo, no avisa. Se vuelve a
 * programar al abrir el juego, al reiniciar el teléfono y después de cada aviso.
 */
object DailyReminder {
    private const val CHANNEL = "encargo_del_dia"
    private const val NOTIF_ID = 31

    fun schedule(ctx: Context, d: SaveData) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val pi = pending(ctx)
        am.cancel(pi)
        if (!d.remind || d.notices) return // los avisos del taller ya lo cuentan
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atTime(d.remindHour, 0)
        if (!at.isAfter(now)) at = at.plusDays(1)
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Ventana de 15 minutos: Android la agrupa con otras alarmas y ahorra batería.
        am.setWindow(AlarmManager.RTC_WAKEUP, ms, 15 * 60_000L, pi)
    }

    private fun pending(ctx: Context): PendingIntent = PendingIntent.getBroadcast(
        ctx, 0, Intent(ctx, ReminderReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** ¿Falta el permiso de notificaciones? (solo Android 13+). */
    fun needsPermission(ctx: Context) = Build.VERSION.SDK_INT >= 33 &&
        ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

    internal fun notifyNow(base: Context) {
        val ctx = Language.wrap(base)
        if (needsPermission(ctx)) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, ctx.getString(R.string.remind_channel), NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        val open = PendingIntent.getActivity(
            ctx, 0, Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) android.app.Notification.Builder(ctx, CHANNEL) else android.app.Notification.Builder(ctx)
        val n = b.setSmallIcon(R.drawable.ic_stat_michi)
            .setContentTitle(ctx.getString(R.string.remind_title))
            .setContentText(ctx.getString(R.string.remind_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID, n)
    }

    fun today(): Int = LocalDate.now().let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth }
}

/**
 * Suena la alarma: avisa si hace falta y programa la siguiente. También llega aquí cuando se
 * reinicia el teléfono, se actualiza el juego o cambia la zona horaria: solo se vuelve a programar todo.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val d = SaveStore(ctx).load()
        val alarm = intent.action == null
        if (alarm && d.remind && !d.notices && d.lastDaily != DailyReminder.today()) DailyReminder.notifyNow(ctx)
        Alerts.schedule(ctx, d)
    }
}
