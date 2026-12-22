package de.politican.game.design

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.politican.sim.*

val Rund = RoundedCornerShape(14.dp); val RundKlein = RoundedCornerShape(9.dp)

@Composable fun T(text: String, stil: TextStyle = Schrift.text, farbe: Color = f.tinte, modifier: Modifier = Modifier, zeilen: Int = Int.MAX_VALUE, mitte: Boolean = false) = Text(text, modifier, color = farbe, style = stil, maxLines = zeilen, overflow = TextOverflow.Ellipsis, textAlign = if (mitte) TextAlign.Center else null)
@Composable fun Icon(v: ImageVector, farbe: Color = f.tinte, groesse: Dp = 22.dp, text: String? = null, modifier: Modifier = Modifier) = androidx.compose.material3.Icon(v, text, modifier.size(groesse), tint = farbe)

/** Zusammenhängender Block mit Haarlinien statt vieler Einzelkarten. */
@Composable fun Block(modifier: Modifier = Modifier, innen: Dp = 0.dp, inhalt: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().clip(Rund).background(f.flaeche).padding(innen), content = inhalt)
@Composable fun Linie(einzug: Dp = 16.dp) = Box(Modifier.fillMaxWidth().padding(start = einzug).height(1.dp).background(f.linie.copy(alpha = 0.7f)))

@Composable fun Abschnitt(titel: String, aktion: String? = null, onAktion: () -> Unit = {}, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
    T(titel, Schrift.kopf, modifier = Modifier.weight(1f).semantics { heading() })
    if (aktion != null) T(aktion, Schrift.zeile, f.akzent, Modifier.clip(RundKlein).clickable(role = Role.Button, onClick = onAktion).padding(horizontal = 8.dp, vertical = 6.dp))
}

@Composable
fun Zeile(titel: String, unter: String? = null, modifier: Modifier = Modifier, vorn: (@Composable () -> Unit)? = null, hinten: (@Composable () -> Unit)? = null, wert: String? = null, wertFarbe: Color = f.tinte, pfeil: Boolean = false, aktiv: Boolean = true, zeilen: Int = 2, onClick: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (vorn != null) { vorn(); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) { T(titel, Schrift.zeile, if (aktiv) f.tinte else f.tinte2, zeilen = zeilen); if (!unter.isNullOrBlank()) T(unter, Schrift.klein, f.tinte2, Modifier.padding(top = 1.dp), zeilen = 4) }
        if (wert != null) { Spacer(Modifier.width(10.dp)); T(wert, Schrift.zahlKlein, wertFarbe) }
        if (hinten != null) { Spacer(Modifier.width(10.dp)); hinten() }
        if (pfeil) { Spacer(Modifier.width(6.dp)); Icon(Sym.Rechts, f.tinte2, 16.dp) }
    }
}

@Composable
fun Knopf(text: String, modifier: Modifier = Modifier, art: String = "voll", symbol: ImageVector? = null, aktiv: Boolean = true, onClick: () -> Unit) {
    val bg = when { !aktiv -> f.flaeche2; art == "voll" -> f.akzent; art == "ruhig" -> f.flaeche2; art == "gefahr" -> f.schlecht.copy(alpha = if (f.dunkel) 0.22f else 0.12f); else -> Color.Transparent }
    val fg = when { !aktiv -> f.tinte2; art == "voll" -> f.aufAkzent; art == "gefahr" -> f.schlecht; art == "text" -> f.akzent; else -> f.tinte }
    Row(modifier.clip(RoundedCornerShape(12.dp)).background(bg).clickable(enabled = aktiv, role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 12.dp), Arrangement.Center, Alignment.CenterVertically) {
        if (symbol != null) { Icon(symbol, fg, 19.dp); Spacer(Modifier.width(8.dp)) }
        T(text, Schrift.zeile, fg, zeilen = 2, mitte = true)
    }
}
@Composable fun SymbolKnopf(v: ImageVector, text: String, modifier: Modifier = Modifier, farbe: Color = f.tinte, punkt: Int = 0, onClick: () -> Unit) = Box(modifier.size(46.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = if (punkt > 0) "$text, $punkt neu" else text }, Alignment.Center) {
    Icon(v, farbe, 23.dp)
    if (punkt > 0) Box(Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 3.dp).defaultMinSize(17.dp, 17.dp).clip(CircleShape).background(f.schlecht).padding(horizontal = 4.dp), Alignment.Center) { T(if (punkt > 99) "99+" else "$punkt", Schrift.marke.copy(fontSize = Schrift.marke.fontSize * 0.83f), if (f.dunkel) Color(0xFF2A0B08) else Color.White) }
}

@Composable
fun Segmente(namen: List<String>, wahl: Int, modifier: Modifier = Modifier, onWahl: (Int) -> Unit) { val roll = rememberScrollState(); val lage = remember { mutableStateMapOf<Int, Pair<Int, Int>>() }; var breite by remember { mutableIntStateOf(0) }
  LaunchedEffect(wahl, breite, lage[wahl]) { lage[wahl]?.let { (x, b) -> if (breite > 0) roll.scrollTo((x + b / 2 - breite / 2).coerceAtLeast(0)) } }
  Row(modifier.fillMaxWidth().onSizeChanged { breite = it.width }.horizontalScroll(roll)) {
    namen.forEachIndexed { i, n ->
        val a = i == wahl; val c = f.akzent
        Box(Modifier.onGloballyPositioned { val p = it.positionInParent().x.toInt() to it.size.width; if (lage[i] != p) lage[i] = p }.clickable(role = Role.Tab) { onWahl(i) }.semantics { selected = a }.drawBehind { if (a) drawRect(c, Offset(size.width * 0.12f, size.height - 3.dp.toPx()), Size(size.width * 0.76f, 3.dp.toPx())) }.padding(horizontal = 8.dp).heightIn(min = 46.dp), Alignment.Center) { T(n, Schrift.zeile, if (a) f.tinte else f.tinte2, zeilen = 1) }
    }
  }
}
/** Filterchips in einer waagerecht rollbaren Zeile. */
@Composable fun ChipReihe(modifier: Modifier = Modifier, inhalt: @Composable RowScope.() -> Unit) = Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), content = inhalt)
@Composable fun Chip(text: String, an: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) { val b by animateColorAsState(if (an) f.akzent else f.flaeche2, label = ""); Row(modifier.clip(RoundedCornerShape(20.dp)).background(b).clickable(role = Role.Checkbox, onClick = onClick).semantics { selected = an }.heightIn(min = 40.dp).padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { if (an) { Icon(Sym.Haken, f.aufAkzent, 14.dp); Spacer(Modifier.width(6.dp)) }; T(text, Schrift.zeile, if (an) f.aufAkzent else f.tinte) } }
@OptIn(ExperimentalLayoutApi::class) @Composable fun Chips(modifier: Modifier = Modifier, inhalt: @Composable FlowRowScope.() -> Unit) = FlowRow(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(8.dp), content = inhalt)

/** Messbalken; der Zahlenwert steht immer daneben, damit Farbe nie allein Bedeutung trägt. */
@Composable
fun Messbalken(name: String, wert: Double, modifier: Modifier = Modifier, max: Double = 100.0, umgekehrt: Boolean = false, text: String? = null, farbe: Color? = null, soll: Double? = null) {
    val anteil = (wert / max).coerceIn(0.0, 1.0).toFloat(); val a by animateFloatAsState(anteil, if (LocalRuhig.current) snap() else tween(500), label = ""); val g = if (umgekehrt) 1 - anteil else anteil
    val c = farbe ?: if (g > 0.58f) f.gut else if (g > 0.36f) f.warn else f.schlecht; val spur = f.flaeche2; val t = f.tinte
    Column(modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {}) {
        Row(verticalAlignment = Alignment.CenterVertically) { T(name, Schrift.klein, f.tinte2, Modifier.weight(1f), zeilen = 1); T(text ?: wert.zahl(0), Schrift.zahlKlein) }
        Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(6.dp).clip(CircleShape).background(spur).drawBehind { drawRect(c, size = Size(size.width * a, size.height)); if (soll != null) drawRect(t, Offset((size.width * (soll / max)).toFloat() - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height)) })
    }
}
/** Einzeiler, der sich verkleinert, statt abgeschnitten zu werden. */
@Composable fun Passend(t: String, stil: TextStyle, farbe: Color) = Box(Modifier.height(with(LocalDensity.current) { stil.lineHeight.toDp() }), Alignment.Center) { BasicText(t, style = stil.copy(color = farbe), maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(8.sp, stil.fontSize, 0.5.sp)) }
/** Zahl mit kleiner gesetzter Einheit; verkleinert sich, statt abgeschnitten zu werden. */
@Composable fun Kennzahl(name: String, wert: String, modifier: Modifier = Modifier, zusatz: String? = null, zusatzFarbe: Color = f.tinte2) = Column(modifier.semantics(mergeDescendants = true) {}) {
    BasicText(name, style = Schrift.klein.copy(color = f.tinte2), maxLines = 1, autoSize = TextAutoSize.StepBased(9.sp, Schrift.klein.fontSize, 0.5.sp))
    val i = wert.indexOf(' '); BasicText(buildAnnotatedString { append(if (i < 0) wert else wert.take(i)); if (i >= 0) { pushStyle(SpanStyle(fontSize = 0.66.em)); append("\u00A0" + wert.drop(i + 1).replace(' ', '\u00A0')); pop() } }, style = Schrift.zahl.copy(color = f.tinte), maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(11.sp, Schrift.zahl.fontSize, 0.5.sp))
    if (zusatz != null) T(zusatz, Schrift.klein, zusatzFarbe, zeilen = 2)
}

@Composable
fun Eingabe(wert: String, onWert: (String) -> Unit, name: String, modifier: Modifier = Modifier, hinweis: String = "", zahl: Boolean = false, mehrzeilig: Boolean = false, max: Int = 60, onFertig: (() -> Unit)? = null) {
    val q = remember { MutableInteractionSource() }
    Column(modifier.fillMaxWidth()) {
        if (name.isNotEmpty()) T(name, Schrift.klein, f.tinte2, Modifier.padding(start = 2.dp, bottom = 5.dp))
        BasicTextField(wert, { if (it.length <= max) onWert(it) }, Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(f.flaeche).border(1.dp, f.linie, RoundedCornerShape(11.dp)).heightIn(min = if (mehrzeilig) 92.dp else 50.dp).padding(horizontal = 14.dp, vertical = 14.dp).semantics { contentDescription = name.ifEmpty { hinweis } }, textStyle = Schrift.text.copy(color = f.tinte), singleLine = !mehrzeilig, cursorBrush = SolidColor(f.akzent), interactionSource = q,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, keyboardType = if (zahl) KeyboardType.Number else KeyboardType.Text, imeAction = if (onFertig != null) androidx.compose.ui.text.input.ImeAction.Send else androidx.compose.ui.text.input.ImeAction.Default), keyboardActions = KeyboardActions(onSend = { onFertig?.invoke() }),
            decorationBox = { innen -> Box { if (wert.isEmpty()) T(hinweis, Schrift.text, f.tinte2.copy(alpha = 0.75f)); innen() } })
    }
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Regler(name: String, wert: Int, onWert: (Int) -> Unit, modifier: Modifier = Modifier, von: Int = 0, bis: Int = 100, links: String? = null, rechts: String? = null, text: String? = null, schritt: Int = 1) = Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
    Row { T(name, Schrift.zeile, modifier = Modifier.weight(1f)); T(text ?: "$wert", Schrift.zahlKlein, f.akzent) }
    Slider(wert.toFloat(), { onWert((Math.round(it / schritt) * schritt).coerceIn(von, bis)) }, Modifier.fillMaxWidth().height(40.dp).semantics { contentDescription = name }, valueRange = von.toFloat()..bis.toFloat(), colors = SliderDefaults.colors(thumbColor = f.akzent, activeTrackColor = f.akzent, inactiveTrackColor = f.flaeche2, activeTickColor = Color.Transparent, inactiveTickColor = Color.Transparent))
    if (links != null) Row { T(links, Schrift.klein, f.tinte2, Modifier.weight(1f)); T(rechts ?: "", Schrift.klein, f.tinte2) }
}
@Composable fun Schalter(name: String, an: Boolean, unter: String? = null, onAn: (Boolean) -> Unit) = Row(Modifier.fillMaxWidth().toggleableZeile(an) { onAn(!an) }.heightIn(min = 54.dp).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { T(name, Schrift.zeile); if (unter != null) T(unter, Schrift.klein, f.tinte2) }; Spacer(Modifier.width(12.dp)); Switch(an, null, colors = SwitchDefaults.colors(checkedTrackColor = f.akzent, checkedThumbColor = f.aufAkzent, uncheckedTrackColor = f.flaeche2, uncheckedThumbColor = f.tinte2, uncheckedBorderColor = f.linie)) }
private fun Modifier.toggleableZeile(an: Boolean, onClick: () -> Unit) = this.clickable(role = Role.Switch, onClick = onClick).semantics { toggleableState = if (an) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }

@Composable
fun Kopfbild(bild: String, titel: String, unter: String? = null, modifier: Modifier = Modifier, hoehe: Dp = 184.dp, oben: @Composable (BoxScope.() -> Unit) = {}) = Box(modifier.fillMaxWidth().heightIn(min = hoehe).clip(RoundedCornerShape(18.dp)).background(f.marine)) {
    AssetBild("img/$bild.webp", Modifier.matchParentSize(), ContentScale.Crop)
    Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color(0x33081020), 0.45f to Color(0x33081020), 1f to Color(0xE6081020))))
    Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) { T(titel, Schrift.titel, Color.White, Modifier.semantics { heading() }); if (unter != null) T(unter, Schrift.klein, Color(0xFFD9E1EE)) }
    oben()
}
@Composable fun Leer(symbol: ImageVector, titel: String, text: String, aktion: String? = null, onAktion: () -> Unit = {}) = Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 34.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(symbol, f.tinte2, 34.dp); Spacer(Modifier.height(10.dp)); T(titel, Schrift.kopf, mitte = true); T(text, Schrift.klein, f.tinte2, Modifier.padding(top = 4.dp), mitte = true); if (aktion != null) { Spacer(Modifier.height(14.dp)); Knopf(aktion, onClick = onAktion) } }
@Composable fun Hinweis(text: String, symbol: ImageVector = Sym.Info, farbe: Color = f.tinte2, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth().clip(RundKlein).background(f.flaeche2.copy(alpha = 0.65f)).padding(12.dp)) { Icon(symbol, farbe, 18.dp, modifier = Modifier.padding(top = 1.dp)); Spacer(Modifier.width(9.dp)); T(text, Schrift.klein, f.tinte) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Blatt(onZu: () -> Unit, titel: String? = null, inhalt: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onZu, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = f.papier, contentColor = f.tinte, dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(38.dp, 4.dp).clip(CircleShape).background(f.linie)) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).padding(bottom = 26.dp).imePadding()) { if (titel != null) T(titel, Schrift.titel, modifier = Modifier.padding(bottom = 10.dp).semantics { heading() }); inhalt() }
    }
}
@Composable fun Faktorenliste(l: List<Faktor>, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth()) { for (x in l) Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (x.wert >= 0) Sym.Hoch else Sym.Runter, if (x.wert >= 0) f.gut else f.schlecht, 14.dp); Spacer(Modifier.width(8.dp)); T(x.name, Schrift.klein, modifier = Modifier.weight(1f)); T((if (x.wert >= 0) "+" else "−") + kotlin.math.abs(x.wert), Schrift.zahlKlein, if (x.wert >= 0) f.gut else f.schlecht) } }

fun Long.farbe() = Color(this.toInt())
/** Parteifarbe für dunkle Flächen aufhellen, damit Balken und Karten lesbar bleiben. */
@Composable fun parteifarbe(l: Long): Color { val c = l.farbe(); return if (f.dunkel && c.luminance() < 0.05f) Color(0xFF8A94A8) else c }
fun aufFarbe(c: Color) = if (c.luminance() > 0.42f) Color(0xFF14203A) else Color.White

/** Kurzform für enge Stellen wie Marken und Säulen. */
val Partei.marke get() = when (id) { "lin" -> "LINKE"; "fw" -> "FW"; else -> kurz }
@Composable
fun ParteiMarke(p: Partei, groesse: Dp = 40.dp, modifier: Modifier = Modifier) {
    val c = parteifarbe(p.farbe); val t = aufFarbe(c)
    Box(modifier.size(groesse).clip(RoundedCornerShape(groesse * 0.24f)).background(c).semantics { contentDescription = p.name }, Alignment.Center) {
        if (p.logo != null) DateiBild(p.logo!!, Modifier.size(groesse), ContentScale.Crop)
        else if (p.eigene) Icon(wappen(p.wappen), t, groesse * 0.6f)
        else T(p.marke, Schrift.marke.copy(fontSize = Schrift.marke.fontSize * (groesse.value / 40f) * (if (p.marke.length > 5) 0.66f else if (p.marke.length > 4) 0.78f else if (p.marke.length > 3) 0.92f else 1.05f)), t, zeilen = 1)
    }
}
val WAPPEN: List<ImageVector> by lazy { listOf(Sym.Banner, Sym.Handschlag, Sym.Blatt, Sym.Waage, Sym.Birne, Sym.Stern, Sym.Buch, Sym.Schild, Sym.Baum, Sym.Megafon, Sym.Ring, Sym.Daemmerung) }
fun wappen(i: Int) = WAPPEN[Math.floorMod(i, WAPPEN.size)]
