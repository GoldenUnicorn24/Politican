package de.politican.game.design

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.politican.sim.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class Reihe(val name: String, val werte: List<Double>, val farbe: Color)

/** Liniendiagramm mit beschrifteten Randwerten; optional Prognoseband. */
@Composable
fun Liniendiagramm(reihen: List<Reihe>, von: String, bis: String, modifier: Modifier = Modifier, hoehe: Dp = 150.dp, einheit: String = "", nachkomma: Int = 1, band: Double = 0.0) {
    val alle = reihen.flatMap { it.werte }; if (alle.size < 2) { T("Noch zu wenige Messpunkte.", Schrift.klein, f.tinte2); return }
    val lo = alle.min(); val hi = alle.max(); val sp = (hi - lo).coerceAtLeast(0.5); val a = lo - sp * 0.1; val b = hi + sp * 0.1; val l = f.linie; val t2 = f.tinte2
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = reihen.joinToString { "${it.name}: ${it.werte.last().zahl(nachkomma)} $einheit" } }) {
        Row { Column(Modifier.width(46.dp).height(hoehe), Arrangement.SpaceBetween) { for (v in listOf(b, (a + b) / 2, a)) T(v.zahl(nachkomma), Schrift.marke, t2, zeilen = 1) }
            Canvas(Modifier.weight(1f).height(hoehe).padding(vertical = 7.dp)) {
                for (i in 0..2) drawLine(l, Offset(0f, size.height * i / 2), Offset(size.width, size.height * i / 2), 1.dp.toPx())
                fun y(v: Double) = ((b - v) / (b - a) * size.height).toFloat()
                for (r in reihen) { if (r.werte.size < 2) continue; val dx = size.width * (if (band > 0) 0.86f else 1f) / (r.werte.size - 1); val p = Path(); r.werte.forEachIndexed { i, v -> if (i == 0) p.moveTo(0f, y(v)) else p.lineTo(i * dx, y(v)) }
                    if (reihen.size == 1) { val fl = Path().apply { addPath(p); lineTo((r.werte.size - 1) * dx, size.height); lineTo(0f, size.height); close() }; drawPath(fl, Brush.verticalGradient(listOf(r.farbe.copy(alpha = 0.20f), Color.Transparent))) }
                    if (band > 0) { val x0 = (r.werte.size - 1) * dx; val y0 = r.werte.last(); drawPath(Path().apply { moveTo(x0, y(y0)); lineTo(size.width, y(y0 + band).coerceAtLeast(0f)); lineTo(size.width, y(y0 - band).coerceAtMost(size.height)); close() }, r.farbe.copy(alpha = 0.22f)) }
                    drawPath(p, r.farbe, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)); drawCircle(r.farbe, 3.6.dp.toPx(), Offset((r.werte.size - 1) * dx, y(r.werte.last()))) } } }
        Row(Modifier.padding(start = 46.dp)) { T(von, Schrift.marke, t2, Modifier.weight(1f)); T(bis, Schrift.marke, t2) }
        if (reihen.size > 1) Chips(Modifier.padding(top = 8.dp)) { for (r in reihen) Legende(r.name + " " + r.werte.last().zahl(nachkomma), r.farbe) }
    }
}
@Composable fun Legende(text: String, farbe: Color) = Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(10.dp).clip(CircleShape).background(farbe)); Spacer(Modifier.width(5.dp)); T(text, Schrift.marke, f.tinte2) }

private val LAGE = listOf("lin", "slb", "bsw", "vfg", "ssw", "nfw", "gru", "oek", "spd", "sda", "eigene", "son", "fdp", "lfd", "fw", "kwg", "cdu", "bvp", "csu", "avu", "afd", "nsf")
fun sitzordnung(p: Collection<String>) = p.sortedBy { LAGE.indexOf(it).let { i -> if (i < 0) LAGE.indexOf("eigene") else i } }

/** Halbkreis der Sitze mit Mehrheitslinie. */
@Composable
fun Halbkreis(sitze: Map<String, Int>, farbe: @Composable (String) -> Color, modifier: Modifier = Modifier, mitte: String = "", markiert: Set<String> = emptySet()) {
    val ges = sitze.values.sum(); if (ges == 0) return; val ord = sitzordnung(sitze.keys); val farben = ord.associateWith { farbe(it) }; val tinte = f.tinte; val matt = f.flaeche2
    val punkte = remember(ges) { val reihen = when { ges > 500 -> 13; ges > 250 -> 10; ges > 120 -> 8; ges > 60 -> 6; else -> 4 }; val rad = (0 until reihen).map { 0.42 + 0.56 * it / (reihen - 1) }; val s = rad.sum(); val n = rad.map { (it / s * ges).toInt() }.toMutableList(); var i = reihen - 1; while (n.sum() < ges) { n[i]++; i = if (i == 0) reihen - 1 else i - 1 }
        rad.indices.flatMap { r -> (0 until n[r]).map { k -> val w = PI - PI * (if (n[r] == 1) 0.5 else k.toDouble() / (n[r] - 1)); Triple(w, rad[r], reihen) } }.sortedByDescending { it.first } }
    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = ord.joinToString { "$it ${sitze[it]} Sitze" } }) {
        val b = maxWidth.coerceAtMost(460.dp); Canvas(Modifier.width(b).height(b / 2 + 12.dp).align(Alignment.Center)) {
            val r = size.width / 2 * 0.97f; val c = Offset(size.width / 2, size.height - 8.dp.toPx()); val pr = (r * 0.56f / punkte[0].third * 0.40f); var i = 0
            for (p in ord) repeat(sitze.getValue(p)) { val (w, q, _) = punkte[i++]; val an = markiert.isEmpty() || p in markiert; drawCircle(if (an) farben.getValue(p) else matt, pr, Offset(c.x + (r * q * cos(w)).toFloat(), c.y - (r * q * sin(w)).toFloat())) }
            drawLine(tinte, Offset(c.x, c.y - r * 1.02f), Offset(c.x, c.y - r * 0.36f), 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f)))
        }
        if (mitte.isNotEmpty()) Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) { T(mitte, Schrift.zahl) ; T("Mehrheit ${ges / 2 + 1}", Schrift.marke, f.tinte2) }
    }
}

/** Säulen für Wahlergebnisse mit Vorergebnis als heller Schatten. */
@Composable
fun Wahlsaeulen(werte: List<Triple<String, Double, Color>>, vor: Map<String, Double> = emptyMap(), modifier: Modifier = Modifier, namen: (String) -> String = { it }, hoehe: Dp = 190.dp) {
    val max = (werte.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(vor.values.maxOrNull() ?: 0.0) * 1.05; val an = remember { Animatable(if (synchronLaden) 1f else 0f) }; val ruhig = LocalRuhig.current
    LaunchedEffect(Unit) { if (ruhig) an.snapTo(1f) else an.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp), Alignment.Bottom) { for ((id, v, c) in werte) Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
        Passend(v.zahl(1), Schrift.zahlKlein, f.tinte); val alt = vor[id]; val spur = f.flaeche2
        Canvas(Modifier.padding(top = 3.dp).fillMaxWidth().height(hoehe)) { if (alt != null) { val h = (size.height * alt / max).toFloat(); drawRoundRect(spur, Offset(0f, size.height - h), Size(size.width * 0.46f, h), androidx.compose.ui.geometry.CornerRadius(5f)) }; val h = (size.height * v / max).toFloat() * an.value; val x = if (alt != null) size.width * 0.30f else size.width * 0.12f; drawRoundRect(c, Offset(x, size.height - h), Size(size.width - x - (if (alt != null) 0f else size.width * 0.12f), h), androidx.compose.ui.geometry.CornerRadius(5f)) }
        Spacer(Modifier.height(5.dp)); Passend(namen(id), Schrift.marke, f.tinte); if (vor.isNotEmpty()) { val d = v - (alt ?: 0.0); Passend(d.vz(1), Schrift.marke, if (d >= 0) f.gut else f.schlecht) } } }
}

// ---------------------------------------------------------------------- Karten
private class Flaechen(val b: Int, val h: Int, val teile: Map<String, List<FloatArray>>) {
    val pfade: Map<String, Path> = teile.mapValues { (_, r) -> Path().apply { fillType = PathFillType.EvenOdd; for (a in r) { moveTo(a[0], a[1]); var i = 2; while (i < a.size) { lineTo(a[i], a[i + 1]); i += 2 }; close() } } }
    fun treffer(x: Float, y: Float): String? { for ((k, r) in teile) { var in_ = false; for (a in r) { var j = a.size - 2; var i = 0; while (i < a.size) { if ((a[i + 1] > y) != (a[j + 1] > y) && x < (a[j] - a[i]) * (y - a[i + 1]) / (a[j + 1] - a[i + 1]) + a[i]) in_ = !in_; j = i; i += 2 } }; if (in_) return k }; return null }
}
private fun lies(m: Map<String, List<String>>) = m.mapValues { (_, l) -> l.map { s -> val t = s.split(' ', ','); FloatArray(t.size) { t[it].toFloat() } } }
private val deWk by lazy { Inhalt.karteDe.let { Flaechen(it.w, it.h, lies(it.wahlkreise)) } }
private val deLand by lazy { Inhalt.karteDe.let { Flaechen(it.w, it.h, lies(it.laender)) } }
private val welt by lazy { Inhalt.karteWelt.let { Flaechen(it.w, it.h, lies(it.laender)) } }
enum class KartenArt { WAHLKREISE, LAENDER, WELT }

/** Zoom- und verschiebbare Offline-Karte. Antippen liefert die Gebiets-ID. */
@Composable
fun Karte(art: KartenArt, fuellung: (String) -> Color, modifier: Modifier = Modifier, gewaehlt: String? = null, beschreibung: String = "Karte", startZoom: Float = 1f, startMitte: Offset? = null, onTipp: (String) -> Unit) {
    val k = when (art) { KartenArt.WAHLKREISE -> deWk; KartenArt.LAENDER -> deLand; else -> welt }; var zoom by remember(art) { mutableFloatStateOf(startZoom) }; var weg by remember(art) { mutableStateOf<Offset?>(null) }
    val grenze = f.papier; val rahmen = f.tinte; val land = if (art == KartenArt.WAHLKREISE) deLand else null
    var letzte by remember { mutableStateOf(IntSize(800, 800)) }
    Box(modifier.clipToBounds().onSizeChanged { letzte = it }) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = beschreibung }
            .pointerInput(art) { detectTransformGestures { mitte, pan, z, _ -> val alt = zoom; zoom = (zoom * z).coerceIn(1f, 14f); val w = weg ?: Offset.Zero; val fz = zoom / alt; val basis = minOf(size.width / k.b.toFloat(), size.height / k.h.toFloat()); val n = (w - mitte) * fz + mitte + pan; val br = k.b * basis * zoom; val ho = k.h * basis * zoom; weg = Offset(n.x.coerceIn(minOf(size.width - br, 0f) - 60f, maxOf(size.width - br, 0f) + 60f), n.y.coerceIn(minOf(size.height - ho, 0f) - 60f, maxOf(size.height - ho, 0f) + 60f)) } }
            .pointerInput(art) { detectTapGestures { o -> val basis = minOf(size.width / k.b.toFloat(), size.height / k.h.toFloat()) * zoom; val w = weg ?: Offset.Zero; k.treffer((o.x - w.x) / basis, (o.y - w.y) / basis)?.let(onTipp) } }) {
            val basis = minOf(size.width / k.b, size.height / k.h); if (weg == null) weg = if (startMitte != null) Offset(size.width / 2 - startMitte.x * k.b * basis * zoom, size.height / 2 - startMitte.y * k.h * basis * zoom) else Offset((size.width - k.b * basis * zoom) / 2, (size.height - k.h * basis * zoom) / 2)
            val s = basis * zoom; withTransform({ translate(weg!!.x, weg!!.y); scale(s, s, Offset.Zero) }) { for ((id, p) in k.pfade) { drawPath(p, fuellung(id)); drawPath(p, grenze, style = Stroke((if (art == KartenArt.WAHLKREISE) 0.5.dp else 0.8.dp).toPx() / s)) }; land?.pfade?.values?.forEach { drawPath(it, rahmen.copy(alpha = 0.55f), style = Stroke(0.9.dp.toPx() / s)) }; gewaehlt?.let { k.pfade[it] }?.let { drawPath(it, rahmen, style = Stroke(2.2.dp.toPx() / s)) } }
        }
        Column(Modifier.align(Alignment.BottomEnd).padding(6.dp).clip(RundKlein).background(f.flaeche.copy(alpha = 0.92f))) { fun z(fz: Float, b: Int, h: Int) { val alt = zoom; zoom = (zoom * fz).coerceIn(1f, 14f); val w = weg ?: Offset.Zero; val m = Offset(b / 2f, h / 2f); weg = if (zoom == 1f) null else (w - m) * (zoom / alt) + m }; SymbolKnopf(Sym.Plus, "Vergrößern") { z(1.7f, letzte.width, letzte.height) }; SymbolKnopf(Sym.Minus, "Verkleinern") { z(1 / 1.7f, letzte.width, letzte.height) } }
    }
}
