package com.quintanillasoftware.anil.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Ajustes de accesibilidad que leen los dibujos (v0.7.0). Los pone el
 * GameViewModel desde el guardado; por defecto todo se ve como siempre.
 */
object Prefs {
    var reduceMotion by mutableStateOf(false)
    var highContrast by mutableStateOf(false)
    var haptics by mutableStateOf(true)
    // v0.9.0
    var leftHanded by mutableStateOf(false)
    var fastVat by mutableStateOf(false)
    var keepAwake by mutableStateOf(false)
}

/**
 * Alto contraste: 1, 2 o 3 puntos sobre cada cuadro según sus inmersiones,
 * para distinguir los tonos de azul sin depender del color.
 */
fun DrawScope.drawShadeMark(shade: Int, tl: Offset, z: Float) {
    if (shade <= 0 || z < 6f) return
    val ink = if (shade == 1) Color(0xFF14204F) else Color(0xFFFFF8E8)
    val r = (z * 0.085f).coerceAtLeast(1.6f)
    val c = Offset(tl.x + z / 2, tl.y + z / 2)
    val d = z * 0.24f
    val pts = when (shade) {
        1 -> listOf(c)
        2 -> listOf(Offset(c.x - d, c.y + d), Offset(c.x + d, c.y - d))
        else -> listOf(Offset(c.x - d, c.y + d), c, Offset(c.x + d, c.y - d))
    }
    for (p in pts) {
        drawCircle(Color(0x73000000), r * 1.35f, p)
        drawCircle(ink, r, p)
    }
}
