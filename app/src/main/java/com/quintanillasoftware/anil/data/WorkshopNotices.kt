package com.quintanillasoftware.anil.data

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.text.format.DateFormat
import android.util.Log
import com.quintanillasoftware.anil.BuildConfig
import com.quintanillasoftware.anil.MainActivity
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.core.Orders
import com.quintanillasoftware.anil.core.Rewards
import com.quintanillasoftware.anil.core.notify.Notice
import com.quintanillasoftware.anil.core.notify.NoticeClock
import com.quintanillasoftware.anil.core.notify.NoticeContext
import com.quintanillasoftware.anil.core.notify.Notices
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

/** Programa todos los avisos según los ajustes. Con los del taller encendidos, el del Encargo del día calla. */
object Alerts {
    fun schedule(ctx: Context, d: SaveData) {
        // Los del taller ya hablan del Encargo del día: juntos pasarían de 3 al día.
        runCatching { DailyReminder.schedule(ctx, d) }
        runCatching { WorkshopNotices.schedule(ctx, d.notices) }
    }
}

/**
 * Avisos del taller (v0.13.0): hasta tres al día, a una hora sorpresa de la mañana, la tarde y la
 * noche. Las horas salen de [NoticeClock] y los textos de [Notices]; aquí solo se habla con Android.
 *
 * Sin servidores ni internet. Lo que hay que recordar (semilla de este teléfono, último aviso y
 * textos ya usados) va en sus propias preferencias, para no tocar save.json con el juego abierto.
 */
object WorkshopNotices {
    private const val CHANNEL = "avisos_del_taller"
    private const val PREFS = "anil_notices"
    private const val REQ = 41
    private const val REQ_IDLE = 42
    private const val REQ_OPEN = 43
    private const val NOTIF_ID = 41
    private const val HISTORY_MAX = 1100 // un año de avisos
    private const val TAG = "AnilAvisos"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun pending(ctx: Context, req: Int): PendingIntent = PendingIntent.getBroadcast(
        ctx, req, Intent(ctx, NoticeReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Cada teléfono tiene su semilla: así no suenan todos a la misma hora. */
    private fun seed(ctx: Context): Long {
        val p = prefs(ctx)
        if (!p.contains("seed")) p.edit().putLong("seed", Random.nextInt().toLong()).commit()
        return p.getLong("seed", 0L)
    }

    /** Se abrió el juego (para el aviso de "hace días que no te vemos"). */
    fun opened(ctx: Context) { prefs(ctx).edit().putLong("lastOpen", System.currentTimeMillis()).apply() }

    /** Programa (o cancela) el próximo aviso. */
    @Synchronized
    fun schedule(ctx: Context, on: Boolean) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val main = pending(ctx, REQ); val idle = pending(ctx, REQ_IDLE)
        am.cancel(main); am.cancel(idle)
        if (!on) return
        val p = prefs(ctx)
        val at = NoticeClock.next(System.currentTimeMillis(), seed(ctx), p.getLong("lastShown", 0L), p.getInt("lastToken", 0), TimeZone.getDefault())
        if (at == 0L) return
        if (BuildConfig.DEBUG) Log.i(TAG, "proximo=$at")
        val window = NoticeClock.WINDOW_MIN * 60_000L
        runCatching { am.setWindow(AlarmManager.RTC_WAKEUP, at, window, main) }
        // Con el teléfono dormido la anterior puede esperar horas; esta sí lo despierta. La que llegue segunda no hace nada.
        runCatching { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at + window, idle) }
    }

    /** Suena la alarma: muestra el aviso si toca y programa el siguiente. */
    @Synchronized
    fun fire(ctx: Context) {
        val d = SaveStore(ctx).load()
        if (!d.notices) return
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        val c = Calendar.getInstance()
        val slot = NoticeClock.slotAt(NoticeClock.minuteOf(c))
        val token = NoticeClock.token(NoticeClock.dayKey(c), slot)
        val tooSoon = now - p.getLong("lastShown", 0L) in 0 until NoticeClock.MIN_GAP_MIN * 60_000L
        if (slot >= 0 && token != p.getInt("lastToken", 0) && !tooSoon) {
            // El siguiente queda programado antes de mostrar este: si Android cierra la app a medias, la cadena sigue.
            p.edit().putInt("lastToken", token).commit()
            schedule(ctx, true)
            // Con el juego en pantalla no hace falta invitar a jugar: ese aviso se salta.
            if (!MainActivity.visible && canNotify(ctx)) {
                show(ctx, slot, d)
                p.edit().putLong("lastShown", now).commit()
            }
        }
        schedule(ctx, true)
    }

    private fun canNotify(ctx: Context) = !DailyReminder.needsPermission(ctx) &&
        ctx.getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true

    /** Elige el texto para esta franja y lo muestra. */
    fun show(base: Context, slot: Int, d: SaveData) {
        val ctx = Language.wrap(base)
        val p = prefs(ctx)
        val now = System.currentTimeMillis()
        val today = NoticeClock.dayKey(Calendar.getInstance())
        val yesterday = NoticeClock.dayKey(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) })
        val dailySolved = d.lastDaily == today
        val page = d.nextLevel / Orders.PAGE
        val history = p.getString("history", "").orEmpty().split('\n').filter { it.isNotEmpty() }
        val notice = Notices.pick(
            NoticeContext(
                now = now, zone = TimeZone.getDefault(), slot = slot, lang = Language.shown(ctx),
                streak = if (d.lastDaily == today || d.lastDaily == yesterday) d.streak else 0,
                dailySolved = dailySolved,
                levelsToRank = Orders.PAGE - d.nextLevel % Orders.PAGE,
                nextRank = ctx.resources.getStringArray(R.array.tiers).getOrNull(page + 1).orEmpty(),
                starsToReward = (Rewards.at(d.rewardsClaimed).stars - d.totalStars).let { if (it in 1..6) it else 0 },
                lastOpenAt = p.getLong("lastOpen", 0L),
                hourText = { t, z -> hourText(ctx, t, z) },
            ),
            history, Random.Default,
        )
        p.edit().putString("history", (history + notice.id).takeLast(HISTORY_MAX).joinToString("\n")).commit()

        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, ctx.getString(R.string.set_notices), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = ctx.getString(R.string.set_notices_d)
                },
            )
        }
        val intent = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (!dailySolved) intent.putExtra(MainActivity.EXTRA_DAILY, true) // lleva directo al Encargo del día
        val open = PendingIntent.getActivity(ctx, REQ_OPEN, intent, PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        @Suppress("DEPRECATION")
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(ctx, CHANNEL) else Notification.Builder(ctx)
        val n = b.setSmallIcon(R.drawable.ic_stat_michi)
            .setLargeIcon(runCatching { NoticeArt.draw(ctx, notice) }.getOrNull())
            .setContentTitle(notice.title)
            .setContentText(notice.text)
            .setStyle(Notification.BigTextStyle().bigText(notice.text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setColor(0xFF4D72B9.toInt())
            .build()
        runCatching { nm.notify(NOTIF_ID, n) }
        if (BuildConfig.DEBUG) Log.i(TAG, "mostrado=$now id=${notice.id}")
    }

    /** Hora en punto ("23:00" u "11:00 p. m."), como la muestra el teléfono. */
    private fun hourText(ctx: Context, epochMs: Long, zone: TimeZone): String {
        val c = Calendar.getInstance(zone).apply { timeInMillis = epochMs; set(Calendar.MINUTE, 0) }
        return DateFormat.getTimeFormat(ctx).apply { timeZone = zone }.format(c.time)
    }
}

/** Suena la alarma de un aviso del taller. */
class NoticeReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pr = goAsync()
        Thread {
            runCatching { WorkshopNotices.fire(ctx) }
                .onFailure { runCatching { WorkshopNotices.schedule(ctx, true) } } // que un fallo no corte la cadena
            pr.finish()
        }.start()
    }
}

/** Icono grande del aviso: una tela teñida distinta cada vez (diseños del juego) o el Michi. */
private object NoticeArt {
    private const val SIDE = 256
    private val SHADES = intArrayOf(0xFFF1E9D8.toInt(), 0xFF93B6DE.toInt(), 0xFF4D72B9.toInt(), 0xFF223A80.toInt())

    fun draw(ctx: Context, notice: Notice): Bitmap {
        val bmp = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val s = SIDE.toFloat()
        cv.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, s, s), s * 0.2f, s * 0.2f, Path.Direction.CW) })
        if (notice.id.startsWith("michi:") || notice.id.startsWith("date:0808")) {
            ctx.getDrawable(R.drawable.logo_anil)?.let { it.setBounds(0, 0, SIDE, SIDE); it.draw(cv); return bmp }
        }
        val order = Orders.level(6 + Math.floorMod(notice.id.hashCode(), 80))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val z = s / order.n
        order.target.forEachIndexed { i, shade ->
            p.color = SHADES[shade]
            cv.drawRect(i % order.n * z, i / order.n * z, (i % order.n + 1) * z + 0.5f, (i / order.n + 1) * z + 0.5f, p)
        }
        // Costura dorada en el borde, como las muestras del cuaderno.
        p.color = 0xFFF0B43C.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = s * 0.022f
        p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(s * 0.06f, s * 0.04f), 0f)
        val m = s * 0.045f
        cv.drawRoundRect(RectF(m, m, s - m, s - m), s * 0.16f, s * 0.16f, p)
        return bmp
    }
}
