package com.quintanillasoftware.anil.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Las redes del estudio. Un solo lugar para los enlaces: si cambia una cuenta, se cambia aquí.
 * Cada red se tiñe con un tinte natural parecido a su color: nogal (TikTok), cochinilla
 * (Instagram), añil (Facebook) y achiote (YouTube).
 */
object Social {
    data class Red(val name: String, val user: String, val url: String, val icon: Int, val dye: Color, val dyeDark: Color, val edge: Color? = null)

    val REDES = listOf(
        Red("TikTok", "@quintanilla.softw", "https://www.tiktok.com/@quintanilla.softw", R.drawable.ic_red_tiktok, Color(0xFF3A2A22), Color(0xFF16100C), Color(0xFF25F4EE)),
        Red("Instagram", "@quintanillasoftware", "https://www.instagram.com/quintanillasoftware/", R.drawable.ic_red_instagram, Color(0xFFD03A78), Color(0xFF7A1A56)),
        Red("Facebook", "Quintanilla Software", "https://www.facebook.com/profile.php?id=61597620839382", R.drawable.ic_red_facebook, Color(0xFF4D72B9), Color(0xFF223A80)),
        Red("YouTube", "@QuintanillaSoftware", "https://www.youtube.com/@QuintanillaSoftware", R.drawable.ic_red_youtube, Color(0xFFE0562E), Color(0xFF9E2A14)),
    )
}

private fun android.content.Context.openSocial(url: String) =
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

/**
 * «Síguenos en el tendedero»: un cordel con cuatro pañuelos teñidos, uno por red, que se
 * mecen con el viento del taller. Al tocar uno, el pañuelo se sacude y se abre la red.
 */
@Composable
fun SocialClothesline(modifier: Modifier = Modifier, clothW: Dp = 62.dp, showTitle: Boolean = true) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clock = rememberFrameClock()
    val kicks = remember { Social.REDES.map { Animatable(0f) } }
    val clothH = clothW * 1.2f
    val sag = 10.dp
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (showTitle) {
            Text(stringResource(R.string.follow_title), color = Workshop.Gold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(stringResource(R.string.follow_hint), color = Workshop.Mist, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // El cordel, con su comba, de un palo al otro.
            Canvas(Modifier.fillMaxWidth().height(clothH + sag + 40.dp)) {
                val y0 = 14.dp.toPx()
                val s = sag.toPx() * 2f
                val p = Path().apply { moveTo(0f, y0); quadraticTo(size.width / 2, y0 + s, size.width, y0) }
                drawPath(p, Workshop.CordLight.copy(alpha = 0.85f), style = Stroke(2.2.dp.toPx()))
                drawRoundRect(Workshop.Wood, Offset(-2f, y0 - 10.dp.toPx()), Size(6.dp.toPx(), 26.dp.toPx()), CornerRadius(3f))
                drawRoundRect(Workshop.Wood, Offset(size.width - 4.dp.toPx(), y0 - 10.dp.toPx()), Size(6.dp.toPx(), 26.dp.toPx()), CornerRadius(3f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Social.REDES.forEachIndexed { i, red ->
                    val fx = (i + 0.5f) / Social.REDES.size * 2f - 1f
                    val drop = sag * (1f - fx * fx)
                    val user = red.user
                    Column(
                        Modifier.offset(y = drop + 8.dp)
                            .graphicsLayer {
                                val t = clock.value / 1000f
                                val amp = if (Prefs.reduceMotion) 0.6f else 4f
                                rotationZ = sin(t * 1.4f + i * 0.9f) * amp + kicks[i].value
                                transformOrigin = TransformOrigin(0.5f, 0f)
                            }
                            .semantics(mergeDescendants = true) { contentDescription = "${red.name}: $user"; role = Role.Button }
                            .clickable(remember { MutableInteractionSource() }, indication = null) {
                                scope.launch {
                                    kicks[i].snapTo(if (Prefs.reduceMotion) 6f else 26f)
                                    kicks[i].animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 90f))
                                }
                                scope.launch { delay(380); ctx.openSocial(red.url) }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Kerchief(red, painterResource(red.icon), clothW, clothH)
                        Spacer(Modifier.height(4.dp))
                        Text(red.name, color = Workshop.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

/** Un pañuelo teñido con amarre (anillos de shibori), su pinza de madera y el ícono estampado. */
@Composable
private fun Kerchief(red: Social.Red, icon: Painter, w: Dp, h: Dp) {
    Box(Modifier.width(w).height(h + 8.dp)) {
        Canvas(Modifier.size(w, h + 8.dp)) {
            val top = 8.dp.toPx()
            val cw = size.width
            val ch = size.height - top
            val fringe = 6.dp.toPx()
            // La tela, con el borde de abajo en picos (fleco).
            val cloth = Path().apply {
                moveTo(0f, top); lineTo(cw, top); lineTo(cw, top + ch - fringe)
                val n = 6
                for (k in n downTo 1) {
                    val x0 = cw * k / n
                    lineTo(x0 - cw / n / 2, top + ch); lineTo(x0 - cw / n, top + ch - fringe)
                }
                close()
            }
            drawPath(cloth, Brush.verticalGradient(listOf(red.dye, red.dyeDark), startY = top, endY = top + ch))
            // Anillos claros del amarre: donde el cordel no dejó pasar el tinte.
            val c = Offset(cw / 2, top + ch * 0.46f)
            for (r in listOf(0.46f, 0.36f)) drawCircle(Color.White.copy(alpha = 0.13f), cw * r, c, style = Stroke(2.dp.toPx()))
            for (k in 0 until 8) {
                val a = k * PI.toFloat() / 4f
                drawCircle(Color.White.copy(alpha = 0.16f), 1.6.dp.toPx(), Offset(c.x + kotlin.math.cos(a) * cw * 0.41f, c.y + sin(a) * cw * 0.41f))
            }
            red.edge?.let { drawLine(it.copy(alpha = 0.7f), Offset(2f, top), Offset(2f, top + ch - fringe), 2.dp.toPx()) }
            // El ícono estampado al centro.
            val s = cw * 0.40f
            translate(c.x - s / 2, c.y - s / 2) { with(icon) { draw(Size(s, s), colorFilter = ColorFilter.tint(Color(0xFFFFF8E8))) } }
            // La pinza de madera.
            drawRoundRect(Workshop.WoodLight, Offset(cw / 2 - 4.dp.toPx(), 0f), Size(8.dp.toPx(), 16.dp.toPx()), CornerRadius(2.dp.toPx()))
            drawLine(Workshop.Cord, Offset(cw / 2, 1.dp.toPx()), Offset(cw / 2, 15.dp.toPx()), 1.dp.toPx())
        }
    }
}
