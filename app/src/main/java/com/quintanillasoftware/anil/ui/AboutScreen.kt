package com.quintanillasoftware.anil.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.BuildConfig
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.ads.AdService
import kotlin.math.sin

/**
 * Identidad comercial (Kit de marca QS v1.2). Un solo lugar para los datos del
 * estudio: si cambia el correo o la web, se cambia aquí.
 */
object Studio {
    const val NAME = "Quintanilla Software"
    const val TAGLINE = "Ideas que cobran vida."
    const val FOUNDER = "Aldo Moisés Quintanilla Quintanilla"
    const val YEAR = "2026"
    const val EMAIL = "quintanillasoftware@gmail.com"
    const val WEB = "https://quintanillasoftware.github.io"
    const val PRIVACY_URL = "https://quintanillasoftware.github.io/anil/privacidad.html"

    // Paleta funcional QS
    val AzulPulso = Color(0xFF3458F5)
    val LimaVector = Color(0xFFD1F53A)
    val GrafitoNucleo = Color(0xFF101827)
    val BlancoNiebla = Color(0xFFF4F7FC)
}

private fun android.content.Context.openUrl(url: String) =
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }

/** "Acerca de": el juego, el estudio, soporte, privacidad y licencias. */
@Composable
fun AboutScreen(vm: GameViewModel, ads: AdService, scroll: ScrollState) {
    BackHandler { vm.screen = Screen.HOME }
    val ctx = LocalContext.current
    val activity = ctx.findActivity()
    // Estado que Google ya guardó al preparar los videos: aquí no se contacta a nadie.
    val privacyButton = remember { ads.privacyOptionsRequired }
    val clock = rememberFrameClock()
    var licenses by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.about_title)) { vm.screen = Screen.HOME }
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // --- El juego: un paño que se mece con un cordón y su franja blanca.
            Canvas(Modifier.size(84.dp)) {
                val t = clock.value / 1000f
                val s = size.width * 0.62f
                val tl = Offset((size.width - s) / 2 + sin(t * 1.3f) * 2f, (size.height - s) / 2)
                for (i in 0 until 4) for (j in 0 until 4) {
                    val shade = if (j == 1) 0 else if ((i + j) % 2 == 0) 3 else 2
                    drawRect(Indigo.shades[shade], tl + Offset(i * s / 4, j * s / 4), Size(s / 4 + 0.5f, s / 4 + 0.5f))
                }
                drawLine(Workshop.Cord, tl + Offset(-6f, s * 0.375f), tl + Offset(s + 6f, s * 0.375f), 7f)
                drawLine(Workshop.CordLight, tl + Offset(-6f, s * 0.375f), tl + Offset(s + 6f, s * 0.375f), 2f)
            }
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, color = Color.White, fontSize = 44.sp)
            Text(stringResource(R.string.tagline), color = Workshop.Gold, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), color = Workshop.Mist, fontSize = 14.sp)
            Text(
                stringResource(R.string.about_game_desc), color = Workshop.Text, fontSize = 15.sp,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp),
            )

            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.about_by), color = Workshop.Mist, fontSize = 12.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(8.dp))

            // --- La ficha del estudio, con su paleta y tipografía: fondo grafito, acento lima.
            Column(
                Modifier.fillMaxWidth().background(Studio.GrafitoNucleo, RoundedCornerShape(16.dp))
                    .border(1.dp, Studio.AzulPulso.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painterResource(R.drawable.qs_logo), contentDescription = "Quintanilla Software (QS)",
                    contentScale = ContentScale.Fit, modifier = Modifier.widthIn(max = 300.dp).fillMaxWidth().aspectRatio(1000f / 330f),
                )
                Spacer(Modifier.height(10.dp))
                Box(Modifier.width(36.dp).height(3.dp).background(Studio.LimaVector))
                Spacer(Modifier.height(10.dp))
                Text(Studio.TAGLINE, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = Studio.LimaVector)
                BrandText(stringResource(R.string.about_studio_line), Modifier.padding(top = 6.dp))
                BrandText(stringResource(R.string.about_country), alpha = 0.75f)
                Spacer(Modifier.height(12.dp))
                BrandLabel(stringResource(R.string.about_design))
                Text(Studio.FOUNDER, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Studio.BlancoNiebla, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                BrandLabel(stringResource(R.string.about_support))
                BrandText(stringResource(R.string.about_support_hint), alpha = 0.75f)
                BrandLink(Studio.EMAIL) {
                    ctx.openUrl("mailto:${Studio.EMAIL}?subject=" + Uri.encode("Añil ${BuildConfig.VERSION_NAME}"))
                }
                Spacer(Modifier.height(6.dp))
                BrandLabel(stringResource(R.string.about_web))
                BrandLink(Studio.WEB.removePrefix("https://")) { ctx.openUrl(Studio.WEB) }
            }

            // --- Privacidad
            Section(stringResource(R.string.about_privacy_head))
            Para(stringResource(R.string.about_privacy_1))
            Para(stringResource(R.string.about_privacy_2))
            Spacer(Modifier.height(6.dp))
            Pill(stringResource(R.string.about_privacy_full), Modifier.fillMaxWidth(), solid = true) { vm.screen = Screen.PRIVACY }
            Spacer(Modifier.height(8.dp))
            Pill(stringResource(R.string.about_privacy_web), Modifier.fillMaxWidth(), solid = true) { ctx.openUrl(Studio.PRIVACY_URL) }
            if (privacyButton && activity != null) {
                Spacer(Modifier.height(8.dp))
                Pill(stringResource(R.string.about_privacy_options), Modifier.fillMaxWidth(), solid = true) { ads.showPrivacyOptions(activity) }
            }

            // --- Créditos y licencias
            Section(stringResource(R.string.about_credits_head))
            val what = stringArrayResource(R.array.credit_what)
            val who = stringArrayResource(R.array.credit_who)
            for (i in what.indices) Credit(what[i], who.getOrElse(i) { "" })
            Spacer(Modifier.height(6.dp))
            Pill(stringResource(if (licenses) R.string.about_licenses_hide else R.string.about_licenses_show), Modifier.fillMaxWidth(), solid = true) { licenses = !licenses }
            if (licenses) {
                val texts = remember {
                    listOf("Lexend" to "OFL-lexend.txt", "Inter" to "OFL-inter.txt").map { (name, file) ->
                        name to (runCatching { ctx.assets.open(file).bufferedReader().use { it.readText() } }.getOrNull() ?: "")
                    }
                }
                for ((name, txt) in texts) {
                    Text(name, color = Workshop.Gold, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp))
                    Text(
                        txt, color = Workshop.Mist, fontSize = 11.sp, fontFamily = FontFamily.Monospace, lineHeight = 14.sp,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Workshop.Surface).padding(10.dp),
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Workshop.Line))
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.about_rights, Studio.YEAR, Studio.NAME), color = Workshop.Mist, fontSize = 13.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** Política de privacidad completa dentro del juego (Google Play pide que esté en la app y en una página pública). */
@Composable
fun PrivacyScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.ABOUT }
    val ctx = LocalContext.current
    val titles = stringArrayResource(R.array.privacy_titles)
    val bodies = stringArrayResource(R.array.privacy_bodies)
    Column(Modifier.fillMaxSize()) {
        Header(stringResource(R.string.privacy_title)) { vm.screen = Screen.ABOUT }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
            Text(stringResource(R.string.privacy_app, Studio.NAME), color = Workshop.Mist, fontSize = 14.sp)
            Text(stringResource(R.string.privacy_updated), color = Workshop.Mist, fontSize = 14.sp)
            for (i in titles.indices) {
                Section(titles[i])
                bodies.getOrElse(i) { "" }.split("\n\n").forEach { Para(it.trim()) }
            }
            Spacer(Modifier.height(12.dp))
            Para(stringResource(R.string.privacy_contact))
            Pill(Studio.EMAIL, Modifier.fillMaxWidth(), solid = true) {
                ctx.openUrl("mailto:${Studio.EMAIL}?subject=" + Uri.encode("Añil: privacidad"))
            }
            Spacer(Modifier.height(8.dp))
            Pill(stringResource(R.string.about_privacy_web), Modifier.fillMaxWidth(), solid = true) { ctx.openUrl(Studio.PRIVACY_URL) }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Header(title: String, back: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Pill(stringResource(R.string.back), solid = true, onClick = back)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun BrandLabel(text: String) {
    Text(text.uppercase(), fontFamily = Inter, fontSize = 12.sp, letterSpacing = 1.5.sp, color = Studio.BlancoNiebla.copy(alpha = 0.65f))
}

@Composable
private fun BrandText(text: String, modifier: Modifier = Modifier, alpha: Float = 1f) {
    Text(text, fontFamily = Inter, fontSize = 14.sp, color = Studio.BlancoNiebla.copy(alpha = alpha), textAlign = TextAlign.Center, modifier = modifier)
}

@Composable
private fun BrandLink(text: String, onClick: () -> Unit) {
    Text(
        text, fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Studio.LimaVector, textAlign = TextAlign.Center,
        modifier = Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(horizontal = 4.dp, vertical = 12.dp),
    )
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(20.dp))
    Text(title, color = Workshop.Gold, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun Para(text: String) {
    Text(text, color = Workshop.Text, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp))
}

@Composable
private fun Credit(what: String, who: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(what, color = Workshop.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(who, color = Workshop.Mist, fontSize = 14.sp)
    }
}
