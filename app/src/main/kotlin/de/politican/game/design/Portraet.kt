package de.politican.game.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.politican.sim.*

private val HAUT = listOf(0xFFF6D7C3, 0xFFEFC4A6, 0xFFE2AE8B, 0xFFCB9068, 0xFFA76F4B, 0xFF7A4B30, 0xFF573423).map { Color(it) }
private val HAAR = listOf(0xFF2A211C, 0xFF46332A, 0xFF6B4A34, 0xFF8E6540, 0xFFB98B54, 0xFFD6B27A, 0xFF8C3F25, 0xFF1A1A1F).map { Color(it) }
private val STOFF = listOf(0xFF22324F, 0xFF3C4657, 0xFF5A3A44, 0xFF2F5B52, 0xFF7A6A55, 0xFF454B6B, 0xFF8A4B3A, 0xFF33404A).map { Color(it) }
private val GRUND = listOf(0xFFC9D6E6, 0xFFD5E1D8, 0xFFE4D9CD, 0xFFD9D3E3, 0xFFCFDFE2, 0xFFE3D3D3).map { Color(it) }

/** Merkmale eines fiktiven Porträts; aus einer Zahl ableitbar und im Editor einstellbar. */
class Aussehen(val haut: Int, val frisur: Int, val haar: Int, val brille: Int, val stoff: Int, val bart: Int, val gesicht: Int, val grund: Int) {
    fun code() = haut + 7 * (frisur + 12 * (haar + 8 * (brille + 4 * (stoff + 8 * (bart + 4 * (gesicht + 3 * grund))))))
    companion object {
        fun aus(n: Int): Aussehen { var x = Math.floorMod(n, 7 * 12 * 8 * 4 * 8 * 4 * 3 * 6); fun z(m: Int): Int { val r = x % m; x /= m; return r }; return Aussehen(z(7), z(12), z(8), z(4), z(8), z(4), z(3), z(6)) }
        /** Zufallszahl der Simulation in ein stimmiges Aussehen übersetzen. */
        fun npc(n: Int, g: Geschlecht): Aussehen { var h = n.toLong() and 0x7fffffff; fun z(m: Int): Int { h = (h * 1103515245 + 12345) and 0x7fffffff; return ((h shr 12) % m).toInt() }; val hautR = z(100); val haut = if (hautR < 34) 0 else if (hautR < 62) 1 else if (hautR < 78) 2 else if (hautR < 87) 3 else if (hautR < 93) 4 else if (hautR < 97) 5 else 6
            val haar = if (haut >= 3) listOf(0, 7, 1, 0)[z(4)] else z(8); val fr = when (g) { Geschlecht.W -> 6 + z(6); Geschlecht.M -> z(6); else -> z(12) }; return Aussehen(haut, fr, haar, if (z(10) < 6) 0 else 1 + z(3), z(8), if (g == Geschlecht.M && z(10) < 5) 1 + z(3) else 0, z(3), z(6)) }
    }
}
val FRISUREN = listOf("Kurz", "Seitenscheitel", "Stoppeln", "Locken kurz", "Zurückgekämmt", "Lichtes Haar", "Bob", "Lang glatt", "Lang wellig", "Dutt", "Pixie", "Locken lang")

@Composable
fun Portraet(p: Person, groesse: Dp = 44.dp, tag: Tag? = null, modifier: Modifier = Modifier, farbe: Long? = null) {
    val context = LocalContext.current
    val pfad = "portraits/${p.id.removePrefix("r_")}.webp"
    val lokal = remember(context, p.id, p.real) {
        p.real && runCatching { context.assets.open(pfad).use { true } }.getOrDefault(false)
    }
    val form = if (p.real) RoundedCornerShape(groesse * 0.24f) else CircleShape
    Box(modifier.size(groesse).clip(form).semantics { contentDescription = p.name }, Alignment.Center) {
        if (p.foto != null) DateiBild(p.foto!!, Modifier.fillMaxSize())
        else if (p.real) { Monogramm(p, groesse, farbe); if (lokal) AssetBild(pfad, Modifier.fillMaxSize(), text = p.name) }
        else { val a = if (p.id == ICH || p.look < 1_000_000) Aussehen.aus(p.look) else Aussehen.npc(p.look, p.geschlecht); val alter = tag?.let { p.alter(it) } ?: 45; Canvas(Modifier.fillMaxSize()) { zeichne(a, alter) } }
    }
}
@Composable
private fun Monogramm(p: Person, g: Dp, farbe: Long?) { val c = farbe?.let { parteifarbe(it) } ?: f.marine; Box(Modifier.fillMaxSize().background(f.flaeche2), Alignment.Center) { Box(Modifier.fillMaxSize().background(c.copy(alpha = if (f.dunkel) 0.30f else 0.16f))); T(p.vor.take(1) + p.nach.split(" ").last().take(1), Schrift.titel.copy(fontSize = Schrift.titel.fontSize * (g.value / 52f), lineHeight = Schrift.titel.lineHeight * (g.value / 52f)), f.tinte); Box(Modifier.align(Alignment.BottomCenter).size(g, (g.value * 0.09f).dp).background(c)) } }
@Composable fun AussehenBild(a: Aussehen, alter: Int, groesse: Dp, modifier: Modifier = Modifier) = Canvas(modifier.size(groesse).clip(CircleShape)) { zeichne(a, alter) }

private fun DrawScope.zeichne(a: Aussehen, alter: Int) = scale(size.width / 100f, size.height / 100f, Offset.Zero) {
    val haut = HAUT[a.haut]; val schatten = lerp(haut, Color(0xFF3A1D12), 0.20f); val licht = lerp(haut, Color.White, 0.16f)
    val grau = ((alter - 42) / 30f).coerceIn(0f, 1f) * (if (a.haar % 3 == 0) 0.75f else 1f); val haar = lerp(HAAR[a.haar], Color(0xFFC9CBD0), grau); val haarD = lerp(haar, Color.Black, 0.22f); val stoff = STOFF[a.stoff]
    drawRect(GRUND[a.grund], size = Size(100f, 100f)); drawCircle(Color.White.copy(alpha = 0.28f), 40f, Offset(30f, 24f))
    val breite = floatArrayOf(19.5f, 21f, 20.2f)[a.gesicht]; val kinn = floatArrayOf(66f, 64.5f, 67f)[a.gesicht]
    // Haar hinter dem Kopf
    when (a.frisur) {
        6 -> drawRoundRect(haarD, Offset(27f, 22f), Size(46f, 41f), androidx.compose.ui.geometry.CornerRadius(20f))
        7 -> drawPath(Path().apply { moveTo(28f, 42f); cubicTo(25f, 14f, 75f, 14f, 72f, 42f); lineTo(75f, 84f); lineTo(25f, 84f); close() }, haarD)
        8 -> drawPath(Path().apply { moveTo(27f, 42f); cubicTo(22f, 12f, 78f, 12f, 73f, 42f); cubicTo(80f, 52f, 72f, 60f, 79f, 70f); cubicTo(82f, 80f, 72f, 86f, 68f, 82f); lineTo(32f, 82f); cubicTo(28f, 86f, 18f, 80f, 21f, 70f); cubicTo(28f, 60f, 20f, 52f, 27f, 42f); close() }, haarD)
        9 -> { drawCircle(haarD, 9f, Offset(50f, 15f)); drawCircle(haarD, 23f, Offset(50f, 38f)) }
        11 -> for (i in 0..11) { val w = Math.PI * (0.92 + i * 1.16 / 11); drawCircle(haarD, 10.5f, Offset(50f + (27 * kotlin.math.cos(w)).toFloat(), 46f + (27 * kotlin.math.sin(w)).toFloat())) }
    }
    if (a.frisur == 11) { drawCircle(haarD, 9f, Offset(24f, 62f)); drawCircle(haarD, 9f, Offset(76f, 62f)) }
    // Schultern und Kleidung
    drawPath(Path().apply { moveTo(41f, 60f); lineTo(59f, 60f); lineTo(60f, 80f); lineTo(40f, 80f); close() }, schatten)
    drawPath(Path().apply { moveTo(9f, 101f); cubicTo(11f, 82f, 25f, 78f, 40f, 74f); lineTo(60f, 74f); cubicTo(75f, 78f, 89f, 82f, 91f, 101f); close() }, stoff)
    val hemd = if (a.stoff % 2 == 0) Color(0xFFF4F6F9) else lerp(stoff, Color.White, 0.55f)
    drawPath(Path().apply { moveTo(40f, 73.5f); lineTo(50f, 92f); lineTo(60f, 73.5f); lineTo(62f, 78f); lineTo(52f, 101f); lineTo(48f, 101f); lineTo(38f, 78f); close() }, hemd)
    drawPath(Path().apply { moveTo(40.5f, 70f); quadraticTo(50f, 82f, 59.5f, 70f); lineTo(59.5f, 74f); quadraticTo(50f, 87f, 40.5f, 74f); close() }, haut)
    if (a.stoff % 3 == 0 && a.frisur < 6) drawPath(Path().apply { moveTo(48f, 83f); lineTo(52f, 83f); lineTo(53.6f, 101f); lineTo(46.4f, 101f); close() }, lerp(STOFF[(a.stoff + 2) % 8], Color.Red, 0.18f))
    drawLine(lerp(stoff, Color.Black, 0.25f), Offset(38.5f, 77f), Offset(47.5f, 100f), 1.1f); drawLine(lerp(stoff, Color.Black, 0.25f), Offset(61.5f, 77f), Offset(52.5f, 100f), 1.1f)
    // Ohren und Gesicht
    drawOval(schatten, Offset(50f - breite - 3.2f, 41f), Size(6.5f, 10f)); drawOval(schatten, Offset(50f + breite - 3.3f, 41f), Size(6.5f, 10f))
    val gesicht = Path().apply { moveTo(50f - breite, 40f); cubicTo(50f - breite, 14f, 50f + breite, 14f, 50f + breite, 40f); cubicTo(50f + breite, 55f, 50f + breite * 0.55f, kinn, 50f, kinn + 1.5f); cubicTo(50f - breite * 0.55f, kinn, 50f - breite, 55f, 50f - breite, 40f); close() }
    drawPath(gesicht, haut); drawPath(gesicht, Brush.horizontalGradient(listOf(licht.copy(alpha = 0.55f), Color.Transparent, schatten.copy(alpha = 0.45f)), 30f, 70f))
    // Bart
    if (a.bart == 1) drawPath(Path().apply { moveTo(50f - breite + 0.6f, 46f); cubicTo(50f - breite + 1, 58f, 50f - breite * 0.55f, kinn + 1, 50f, kinn + 2.4f); cubicTo(50f + breite * 0.55f, kinn + 1, 50f + breite - 1, 58f, 50f + breite - 0.6f, 46f); cubicTo(63f, 54f, 58f, 53.5f, 50f, 53.5f); cubicTo(42f, 53.5f, 37f, 54f, 50f - breite + 0.6f, 46f); close() }, haarD.copy(alpha = 0.92f))
    if (a.bart == 2) drawPath(Path().apply { moveTo(43f, 54.6f); quadraticTo(50f, 51.6f, 57f, 54.6f); quadraticTo(50f, 56.2f, 43f, 54.6f); close() }, haarD)
    if (a.bart == 3) drawPath(gesicht, Brush.verticalGradient(listOf(Color.Transparent, haarD.copy(alpha = 0.34f)), 47f, 62f))
    // Augen, Brauen, Nase, Mund
    val tinte = Color(0xFF2A1B17); for (x in floatArrayOf(41.6f, 58.4f)) { drawOval(Color(0xFFFDFDFD), Offset(x - 3.5f, 40.2f), Size(7f, 4.5f)); drawCircle(lerp(Color(0xFF4A3527), Color(0xFF45657E), if (a.haut < 3 && a.haar in 3..5) 0.8f else 0f), 2.05f, Offset(x, 42.4f)); drawCircle(Color(0xFF15100E), 1.05f, Offset(x, 42.4f)); drawLine(tinte.copy(alpha = 0.8f), Offset(x - 3.7f, 40.7f), Offset(x + 3.7f, 40.7f), 0.95f, StrokeCap.Round); drawPath(Path().apply { moveTo(x - 4.6f, 36.6f); quadraticTo(x, 34.4f, x + 4.6f, 36.4f) }, haarD, style = Stroke(1.7f, cap = StrokeCap.Round)) }
    drawPath(Path().apply { moveTo(50.4f, 42.5f); lineTo(47.7f, 50f); quadraticTo(50f, 51.3f, 52.2f, 50.2f) }, schatten, style = Stroke(1.25f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val lippe = lerp(haut, Color(0xFF9B2F35), if (a.frisur >= 6) 0.55f else 0.36f); drawPath(Path().apply { moveTo(44f, 56.6f); quadraticTo(50f, 60.4f, 56f, 56.6f); quadraticTo(50f, 58.2f, 44f, 56.6f); close() }, lippe); drawPath(Path().apply { moveTo(43.6f, 56.5f); quadraticTo(50f, 59f, 56.4f, 56.5f) }, lerp(lippe, Color.Black, 0.25f), style = Stroke(0.9f, cap = StrokeCap.Round))
    if (alter > 50) { val fa = schatten.copy(alpha = ((alter - 50) / 30f).coerceIn(0.15f, 0.8f)); for (y in floatArrayOf(28.5f, 31.3f)) drawPath(Path().apply { moveTo(42f, y); quadraticTo(50f, y - 1.4f, 58f, y) }, fa, style = Stroke(0.8f)); for (m in floatArrayOf(-1f, 1f)) { drawPath(Path().apply { moveTo(50f + m * 5.6f, 50f); quadraticTo(50f + m * 9f, 53f, 50f + m * 8.6f, 57f) }, fa, style = Stroke(0.85f)); drawLine(fa, Offset(50f + m * 13f, 41f), Offset(50f + m * 16f, 39.5f), 0.7f); drawLine(fa, Offset(50f + m * 13f, 43f), Offset(50f + m * 16f, 43.8f), 0.7f) } }
    // Haar vorn
    val l = 50f - breite; val r = 50f + breite
    when (a.frisur) {
        0 -> drawPath(Path().apply { moveTo(l - 1, 40f); cubicTo(l - 4, 12f, r + 4, 10f, r + 1, 40f); cubicTo(r - 1, 32f, r - 4, 28f, 60f, 26.5f); cubicTo(52f, 25f, 42f, 28f, 37f, 28f); cubicTo(33f, 30f, l + 1, 34f, l - 1, 40f); close() }, haar)
        1 -> drawPath(Path().apply { moveTo(l - 1, 40f); cubicTo(l - 5, 11f, r + 5, 7f, r + 1.4f, 41f); cubicTo(r - 1, 31f, r - 2, 27f, 62f, 24f); cubicTo(54f, 30f, 42f, 30f, 35f, 25f); cubicTo(32f, 30f, l + 1, 34f, l - 1, 40f); close() }, haar)
        2 -> drawPath(Path().apply { moveTo(l, 37f); cubicTo(l - 1, 15f, r + 1, 15f, r, 37f); cubicTo(r - 3, 27f, 60f, 24.5f, 50f, 24.5f); cubicTo(40f, 24.5f, l + 3, 27f, l, 37f); close() }, haar.copy(alpha = 0.82f))
        3 -> { for (i in 0..8) { val w = Math.PI * (1.03 + i * 0.94 / 8); drawCircle(if (i % 2 == 0) haar else haarD, 7.6f, Offset(50f + (21 * kotlin.math.cos(w)).toFloat(), 34f + (17 * kotlin.math.sin(w)).toFloat())) }; drawOval(haar, Offset(33f, 15f), Size(34f, 14f)) }
        4 -> drawPath(Path().apply { moveTo(l - 0.6f, 39f); cubicTo(l - 4, 8f, r + 4, 8f, r + 0.6f, 39f); cubicTo(r - 2, 28f, 60f, 21f, 50f, 21f); cubicTo(40f, 21f, l + 2, 28f, l - 0.6f, 39f); close() }, haar)
        5 -> for (m in floatArrayOf(-1f, 1f)) drawPath(Path().apply { moveTo(50f + m * (breite + 0.8f), 43f); cubicTo(50f + m * (breite + 3), 33f, 50f + m * (breite + 1), 27f, 50f + m * (breite - 3), 25.5f); cubicTo(50f + m * (breite - 2), 32f, 50f + m * (breite - 1.6f), 36f, 50f + m * (breite + 0.8f), 43f); close() }, haar)
        6 -> drawPath(Path().apply { moveTo(l - 3, 58f); cubicTo(l - 8, 10f, r + 8, 10f, r + 3, 58f); cubicTo(r + 1, 44f, r - 1, 36f, 62f, 29f); cubicTo(54f, 27f, 42f, 27f, 36f, 30f); cubicTo(l + 1, 36f, l - 1, 46f, l - 3, 58f); close() }, haar)
        7 -> drawPath(Path().apply { moveTo(l - 4, 66f); cubicTo(l - 8, 8f, r + 8, 8f, r + 4, 66f); cubicTo(r + 1, 48f, r - 1, 34f, 53f, 23f); cubicTo(42f, 32f, l + 1, 36f, l - 4, 66f); close() }, haar)
        8 -> drawPath(Path().apply { moveTo(l - 4, 62f); cubicTo(l - 9, 8f, r + 9, 6f, r + 4, 62f); cubicTo(r + 3, 46f, r, 33f, 58f, 24f); cubicTo(48f, 31f, 38f, 30f, l + 1, 38f); cubicTo(l - 1, 46f, l - 2, 52f, l - 4, 62f); close() }, haar)
        9 -> drawPath(Path().apply { moveTo(l - 1, 41f); cubicTo(l - 5, 11f, r + 5, 11f, r + 1, 41f); cubicTo(r - 1, 30f, 60f, 24f, 50f, 24f); cubicTo(40f, 24f, l + 1, 30f, l - 1, 41f); close() }, haar)
        10 -> drawPath(Path().apply { moveTo(l - 1.6f, 44f); cubicTo(l - 6, 9f, r + 6, 9f, r + 1.6f, 42f); cubicTo(r, 34f, r - 2, 31f, 64f, 29f); cubicTo(56f, 33f, 40f, 32f, 33f, 26f); cubicTo(33f, 32f, l, 36f, l - 1.6f, 44f); close() }, haar)
        else -> for (i in 0..9) { val w = Math.PI * (0.98 + i * 1.04 / 9); drawCircle(if (i % 2 == 0) haar else haarD, 8.4f, Offset(50f + (23 * kotlin.math.cos(w)).toFloat(), 36f + (18 * kotlin.math.sin(w)).toFloat())) }
    }
    if (a.brille > 0) { val c = listOf(Color(0xFF1E2230), Color(0xFF6A4630), Color(0xFF8C97A8))[a.brille - 1]; for (x in floatArrayOf(41.6f, 58.4f)) if (a.brille == 2) drawCircle(c, 6f, Offset(x, 42.6f), style = Stroke(1.35f)) else drawRoundRect(c, Offset(x - 6.4f, 37.8f), Size(12.8f, 9.4f), androidx.compose.ui.geometry.CornerRadius(3f), style = Stroke(1.45f)); drawLine(c, Offset(48f, 41.8f), Offset(52f, 41.8f), 1.35f); drawLine(c, Offset(35.2f, 41.4f), Offset(l + 0.4f, 40.6f), 1.2f); drawLine(c, Offset(64.8f, 41.4f), Offset(r - 0.4f, 40.6f), 1.2f) }
}
