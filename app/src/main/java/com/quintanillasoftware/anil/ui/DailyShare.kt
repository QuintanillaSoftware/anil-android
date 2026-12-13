package com.quintanillasoftware.anil.ui

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.google.android.play.core.review.ReviewManagerFactory
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.Outcome
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.core.Achievements
import com.quintanillasoftware.anil.core.Order
import java.io.File

/**
 * Compartir el Encargo del día (v0.7.0): una imagen de la tela teñida con el
 * número del encargo, las movidas y las estrellas, más un texto con cuadritos
 * (⬜🟦🟪⬛) que se puede pegar en cualquier chat, como los juegos diarios.
 */
object DailyShare {
    const val PLAY_URL = "https://play.google.com/store/apps/details?id=com.quintanillasoftware.anil"

    fun text(ctx: Context, vm: GameViewModel, o: Order, r: Outcome): String {
        val num = Achievements.dailyNumber(vm.today())
        val stars = "★".repeat(r.stars) + "☆".repeat(3 - r.stars)
        return buildString {
            append(ctx.getString(R.string.share_head, num, stars)).append('\n')
            append(ctx.getString(R.string.share_moves, r.moves, r.par))
            if (vm.data.streak > 1) append(" · ").append(ctx.getString(R.string.share_streak, vm.data.streak))
            append("\n\n").append(Achievements.emojiGrid(r.mine, o.n)).append("\n\n").append(PLAY_URL)
        }
    }

    /** Dibuja la tarjeta (1080×1350) y la deja en cache/compartir. */
    fun image(ctx: Context, vm: GameViewModel, o: Order, r: Outcome): File {
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Workshop.BgTop.toArgb(), Workshop.BgBottom.toArgb(), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null
        val bold = runCatching { ResourcesCompat.getFont(ctx, R.font.lexend_600) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        val regular = runCatching { ResourcesCompat.getFont(ctx, R.font.lexend_400) }.getOrNull() ?: Typeface.DEFAULT
        val num = Achievements.dailyNumber(vm.today())
        p.textAlign = Paint.Align.CENTER

        p.typeface = bold; p.textSize = 110f; p.color = Workshop.Text.toArgb()
        c.drawText(ctx.getString(R.string.app_name), w / 2f, 170f, p)
        p.typeface = regular; p.textSize = 48f; p.color = Workshop.Gold.toArgb()
        c.drawText(ctx.getString(R.string.share_img_title, num), w / 2f, 250f, p)

        // La tela: cuadros con la trama del algodón, marco de madera y sombra.
        val side = 660f
        val left = (w - side) / 2f; val top = 320f
        p.color = 0x55000000
        c.drawRoundRect(RectF(left + 14f, top + 18f, left + side + 14f, top + side + 18f), 24f, 24f, p)
        p.color = Workshop.Wood.toArgb()
        c.drawRoundRect(RectF(left - 18f, top - 18f, left + side + 18f, top + side + 18f), 28f, 28f, p)
        val z = side / o.n
        for (i in r.mine.indices) {
            val x = left + (i % o.n) * z; val y = top + (i / o.n) * z
            p.color = Indigo.shades[r.mine[i].coerceIn(0, 3)].toArgb()
            c.drawRect(x, y, x + z + 0.5f, y + z + 0.5f, p)
            p.color = 0x1A3C2814; p.strokeWidth = 1.5f
            var k = z / 5
            while (k < z) { c.drawLine(x, y + k, x + z, y + k, p); c.drawLine(x + k, y, x + k, y + z, p); k += z / 5 }
        }

        // Estrellas.
        p.typeface = bold; p.textSize = 120f
        val sx = w / 2f - 140f
        for (i in 0 until 3) {
            p.color = if (i < r.stars) Workshop.Gold.toArgb() else Workshop.Mist.copy(alpha = 0.45f).toArgb()
            c.drawText(if (i < r.stars) "★" else "☆", sx + i * 140f, top + side + 160f, p)
        }
        p.typeface = regular; p.textSize = 50f; p.color = Workshop.Text.toArgb()
        c.drawText(ctx.getString(R.string.share_img_moves, r.moves, r.par), w / 2f, top + side + 240f, p)
        p.textSize = 34f; p.color = Workshop.Mist.toArgb()
        c.drawText(ctx.getString(R.string.share_img_foot), w / 2f, h - 50f, p)

        val dir = File(ctx.cacheDir, "compartir").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val f = File(dir, "anil-encargo-$num.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return f
    }

    fun share(ctx: Context, vm: GameViewModel, o: Order, r: Outcome) {
        val txt = text(ctx, vm, o, r)
        if (com.quintanillasoftware.anil.BuildConfig.DEBUG) android.util.Log.d("AnilShare", txt)
        val send = Intent(Intent.ACTION_SEND).apply { putExtra(Intent.EXTRA_TEXT, txt) }
        val file = runCatching { image(ctx, vm, o, r) }.getOrNull()
        if (file != null) {
            val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".compartir", file)
            send.type = "image/png"
            send.putExtra(Intent.EXTRA_STREAM, uri)
            send.clipData = ClipData.newRawUri("", uri)
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else send.type = "text/plain"
        val chooser = Intent.createChooser(send, ctx.getString(R.string.share_title))
        if (ctx !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(chooser) }
    }
}

/** Reseña de Google Play dentro del juego (In-App Review). Si no se puede, no pasa nada. */
object ReviewAsk {
    fun launch(act: Activity) {
        runCatching {
            val m = ReviewManagerFactory.create(act)
            m.requestReviewFlow().addOnCompleteListener { t ->
                if (t.isSuccessful) runCatching { m.launchReviewFlow(act, t.result) }
            }
        }
    }
}
