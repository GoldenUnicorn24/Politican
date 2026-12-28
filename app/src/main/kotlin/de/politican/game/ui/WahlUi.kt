package de.politican.game.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*
import kotlinx.coroutines.delay

@Composable fun pf(s: Spielstand, id: String): Color = parteifarbe(s.parteien[id]?.farbe ?: 0xFF8A93A3)
fun kurz(s: Spielstand, e: Wahlergebnis?, id: String): String = if (id == "son") "Sonst." else s.parteien[id]?.marke ?: e?.personen?.get(id) ?: s.personen[id]?.nach ?: id
@Composable private fun farbeIm(s: Spielstand, e: Wahlergebnis, id: String): Color = s.parteien[id]?.let { parteifarbe(it.farbe) } ?: e.personen["p:$id"]?.let { pf(s, it) } ?: Color(0xFF8A93A3)

fun LazyListScope.wahlenBereich(ui: Ui) { val s = ui.s
    val k = s.kandidaturen.filter { !it.art.startsWith("P:") && it.status in setOf("angemeldet", "aufgestellt") }
    if (k.isNotEmpty()) item { Abschnitt("Deine Kandidatur"); Block { k.forEachIndexed { i, x -> if (i > 0) Linie(50.dp); val w = s.wahltermine.firstOrNull { it.id == x.wahltermin }
        Zeile(w?.titel ?: "Wahl", if (x.status == "angemeldet") "Aufstellung am ${x.entscheidung.kurz()}" else listOfNotNull(if (x.listenplatz > 0) "Listenplatz ${x.listenplatz}" else null, if (x.direkt) (if (w?.art == "BT") "direkt im Wahlkreis ${x.wk}" else "Direktbewerbung") else null).joinToString(", ").ifBlank { "Aufgestellt" }, vorn = { Icon(Sym.Urne, f.akzent) }, hinten = { Knopf("Rückzug", art = "text") { ui.tu(Befehl.ZieheZurueck(x.id)) } }) } } 
        if (s.kampagne != null) { Spacer(Modifier.height(10.dp)); Knopf("Wahlkampf führen", Modifier.fillMaxWidth(), symbol = Sym.Megafon) { ui.zu(Ziel.Kampagne) } } }
    item { WahlListe(ui) }
    item { Abschnitt("Mehr"); Block { Zeile("Umfragen", "Bund und Länder", vorn = { Icon(Sym.Kurve, f.akzent) }, pfeil = true) { ui.zu(Ziel.Umfragen) }; Linie(50.dp); Zeile("Wahlarchiv", "${s.wahlen.size} Ergebnisse", vorn = { Icon(Sym.Archiv, f.akzent) }, pfeil = true) { ui.zu(Ziel.Wahlarchiv) }; Linie(50.dp); Zeile("Wahlrecht", "${s.wahlrecht.sitze} Sitze, ${s.wahlrecht.huerde.zahl(0)}-Prozent-Hürde, ${s.wahlrecht.grundmandate} Grundmandate", vorn = { Icon(Sym.Waage, f.akzent) }) { ui.zu(Ziel.Glossar) } } }
}

@Composable
private fun WahlListe(ui: Ui) { val s = ui.s; var alle by rememberSaveable { mutableStateOf(false) }; var wahl by remember { mutableStateOf<Wahltermin?>(null) }
    val l = s.wahltermine.filter { !it.erledigt }.sortedBy { it.tag }; fun nah(w: Wahltermin) = w.art in setOf("BT", "EP") || w.ref == "LT-${s.spieler.land}" || w.ref.endsWith(s.ich.gemeinde)
    Abschnitt("Kommende Wahlen", if (alle) "Nur deine" else "Alle anzeigen", { alle = !alle })
    Block { l.filter { alle || nah(it) }.take(30).forEachIndexed { i, w -> if (i > 0) Linie(50.dp); val h = Wahlen.kannKandidieren(s, w); Zeile(w.titel, "${w.tag.text()} · ${tageText(w.tag - s.tag)}", vorn = { Icon(Sym.Urne, if (h == null) f.akzent else f.tinte2) }, wert = if (h == null) "möglich" else null, wertFarbe = f.akzent, pfeil = true) { wahl = w } } }
    wahl?.let { w -> Blatt({ wahl = null }, w.titel) { val h = Wahlen.kannKandidieren(s, w); var wk by remember { mutableIntStateOf(s.gemeinden[s.ich.gemeinde]?.wk ?: 0) }; var such by remember { mutableStateOf(false) }
        T("${w.tag.mitWochentag()}, ${tageText(w.tag - s.tag)}", farbe = f.tinte2); if (w.aufstellung > s.tag) T("Aufstellung der Parteien: ${w.aufstellung.text()}", Schrift.klein, f.tinte2); Spacer(Modifier.height(12.dp))
        val um = s.umfragen.firstOrNull { it.ebene == (if (w.art == "LT") w.ref.drop(3) else "BT") }; if (w.art in setOf("BT", "LT") && um != null) { Umfragebalken(ui, um); Spacer(Modifier.height(12.dp)) }
        if (h != null) Hinweis(h, Sym.Info) else {
            T("So stehen deine Chancen bei der Aufstellung", Schrift.zeile); Faktorenliste(Parteiwesen.rueckhalt(s, ICH, if (w.art == "BT" || w.art == "EP") Ebene.BUND else if (w.art == "LT") Ebene.LAND else Ebene.KOMMUNE))
            if (w.art == "BT") { Spacer(Modifier.height(10.dp)); Block { Zeile("Wahlkreis $wk", Inhalt.wkNachNr[wk]?.name, vorn = { Icon(Sym.Pin, f.akzent) }, hinten = { Icon(if (such) Sym.Hoch else Sym.Runter, f.tinte2, 18.dp) }) { such = !such }; if (such) for (x in Inhalt.wahlkreise.filter { it.land == s.spieler.land }) { Linie(); Zeile("${x.nr} ${x.name}", wert = if (x.nr == wk) "gewählt" else null) { wk = x.nr; such = false } } } }
            Spacer(Modifier.height(14.dp)); Knopf("Bewerbung einreichen", Modifier.fillMaxWidth()) { ui.tu(Befehl.Kandidiere(w.id, wk)); wahl = null }
        } } }
}

@Composable
fun WahlarchivSeite(ui: Ui) { val s = ui.s; var art by rememberSaveable { mutableIntStateOf(0) }
    Seite(ui.m, "Wahlarchiv") { item { Segmente(listOf("Alle", "Bund", "Länder", "Kommune", "Deine"), art) { art = it }; Spacer(Modifier.height(10.dp)) }
        val l = s.wahlen.filter { when (art) { 1 -> it.parlament in setOf("BT", "EP", "BP"); 2 -> it.parlament.startsWith("LT"); 3 -> !it.parlament.startsWith("LT") && it.parlament !in setOf("BT", "EP", "BP"); 4 -> it.ich != null; else -> true } }.sortedByDescending { it.tag }
        if (l.isEmpty()) item { Leer(Sym.Urne, "Noch keine Ergebnisse", "Nach dem nächsten Wahltag findest du sie hier.") }
        items(l.size, { l[it].id }) { i -> val e = l[i]; Zeile(e.titel, "${e.tag.text()}${if (e.real) " · amtliches Ergebnis" else ""}" + "\n" + e.prozent.entries.sortedByDescending { it.value }.take(3).joinToString("  ") { "${kurz(s, e, it.key)} ${it.value.zahl()}" }, pfeil = true) { ui.zu(Ziel.Wahl(e.id)) }; Linie() } }
}

@Composable
fun WahlSeite(ui: Ui, id: String) { val s = ui.s; val e = s.wahlen.firstOrNull { it.id == id }; if (e == null) { Seite(ui.m, "Wahl") { item { Leer(Sym.Urne, "Nicht im Archiv", "Dieses Ergebnis ist nicht mehr gespeichert.") } }; return }
    var wk by remember { mutableStateOf<String?>(null) }; val ord = e.prozent.entries.filter { it.key != "son" }.sortedByDescending { it.value }.filter { it.value >= 1.8 || e.sitze[it.key] != null || it.key == s.spieler.partei }.take(9); val sp = e.parlament !in setOf("BP") && e.sitze.values.sum() > 1
    Seite(ui.m, e.titel, e.tag.mitWochentag()) {
        e.ich?.let { x -> item { Block(Modifier.padding(bottom = 12.dp), 16.dp) { Row(verticalAlignment = Alignment.CenterVertically) { Icon(if (x.gewaehlt) Sym.KreisHaken else Sym.Info, if (x.gewaehlt) f.gut else f.tinte2); Spacer(Modifier.width(10.dp)); T(if (x.gewaehlt) "Du bist gewählt" else "Es hat nicht gereicht", Schrift.kopf) }; T(x.text, modifier = Modifier.padding(top = 6.dp)) } } }
        item { Block(innen = 16.dp) { Wahlsaeulen(ord.take(7).map { Triple(it.key, it.value, farbeIm(s, e, it.key)) }, e.vorProzent.filterKeys { k -> ord.take(7).any { it.key == k } }, namen = { kurz(s, e, it) }); Spacer(Modifier.height(10.dp)); T((if (e.beteiligung > 0) listOf("Wahlbeteiligung ${e.beteiligung.zahl()} %") else emptyList()).plus(ord.drop(7).map { "${kurz(s, e, it.key)} ${it.value.zahl()} %" }).plus(listOfNotNull(e.prozent["son"]?.let { "Sonstige ${it.zahl()} %" })).joinToString(" · "), Schrift.klein, f.tinte2); if (e.vorProzent.isNotEmpty()) T("Helle Säulen: vorheriges Ergebnis", Schrift.marke, f.tinte2) } }
        if (e.stichwahl.isNotEmpty()) item { Abschnitt("Stichwahl"); Block(innen = 14.dp) { for ((p, v) in e.stichwahl.entries.sortedByDescending { it.value }) Messbalken(kurz(s, e, p), v, text = "${v.zahl()} %", farbe = farbeIm(s, e, p)) } }
        if (sp) item { Abschnitt("Sitzverteilung"); Block(innen = 14.dp) { Halbkreis(e.sitze, { farbeIm(s, e, it) }, mitte = "${e.sitze.values.sum()} Sitze"); Spacer(Modifier.height(10.dp)); Chips { for (p in sitzordnung(e.sitze.keys)) { val d = e.sitze.getValue(p) - (e.vorSitze[p] ?: 0); Legende("${kurz(s, e, p)} ${e.sitze[p]}" + if (e.vorSitze.isNotEmpty()) " (${if (d >= 0) "+" else "−"}${kotlin.math.abs(d)})" else "", farbeIm(s, e, p)) } } } }
        if (sp && e.parlament != "EP" && s.parlamente[e.parlament]?.gewaehlt == e.tag) item { val pl = s.parlamente.getValue(e.parlament); val ko = Regieren.koalitionen(s, pl).take(6); if (ko.isNotEmpty()) { Abschnitt("Mögliche Mehrheiten"); Block { ko.forEachIndexed { i, (ps, _) -> if (i > 0) Linie(); val n = ps.sumOf { pl.sitze[it] ?: 0 }; Zeile(ps.joinToString(" + ") { s.parteien[it]?.kurz ?: it }, wert = "$n von ${pl.gesamt}") } } } }
        if (e.wahlkreise.isNotEmpty()) item {
            Abschnitt("Wahlkreise"); val nach = e.wahlkreise.associateBy { it.nr }; val farben = (s.parteien.keys).associateWith { pf(s, it) }; val leer = f.flaeche2
            Block { Karte(KartenArt.WAHLKREISE, { k -> nach[k.toIntOrNull() ?: 0]?.let { w -> lerp(leer, farben[w.sieger] ?: leer, (0.45f + (w.vorsprung / 28).toFloat()).coerceIn(0.45f, 1f)) } ?: leer }, Modifier.fillMaxWidth().height(430.dp), wk, "Karte der Wahlkreise mit stärkster Erststimmenpartei") { wk = it }
                Column(Modifier.padding(14.dp)) { val w = wk?.toIntOrNull()?.let { nach[it] }; if (w == null) T("Tippe auf einen Wahlkreis. Kräftige Farben zeigen einen großen Vorsprung.", Schrift.klein, f.tinte2) else { T("${w.nr} ${Inhalt.wkNachNr[w.nr]?.name}", Schrift.kopf); T("Vorn: ${kurz(s, e, w.sieger)} mit ${w.vorsprung.zahl()} Punkten" + (if (!w.mandat) ". Kein Mandat, weil der Sitz nicht durch Zweitstimmen gedeckt ist." else ""), Schrift.klein, f.tinte2); for ((n, m) in listOf("Erststimmen" to w.erst, "Zweitstimmen" to w.zweit)) { T(n, Schrift.zeile, modifier = Modifier.padding(top = 8.dp)); T(m.entries.sortedByDescending { it.value }.take(6).joinToString("   ") { "${kurz(s, e, it.key)} ${it.value.zahl()}" }, Schrift.klein) } } } }
        }
        if (e.laender.isNotEmpty()) item { Abschnitt("Länder"); Block { e.laender.entries.sortedBy { landname(it.key) }.forEachIndexed { i, (l, m) -> if (i > 0) Linie(); Zeile(landname(l), m.entries.filter { it.key != "son" }.sortedByDescending { it.value }.take(4).joinToString("   ") { "${kurz(s, e, it.key)} ${it.value.zahl()}" }) } } }
        if (e.hinweis.isNotBlank()) item { Spacer(Modifier.height(14.dp)); Hinweis(e.hinweis) }
        if (e.stufen.isNotEmpty()) item { Spacer(Modifier.height(12.dp)); Knopf("Wahlabend noch einmal ansehen", Modifier.fillMaxWidth(), "ruhig", Sym.Start) { ui.zu(Ziel.Wahlabend(id)) } }
    }
}

/** Ablauf des Wahlabends: Prognose, Hochrechnungen, Endergebnis. Jederzeit überspringbar. */
@Composable
fun WahlabendSeite(ui: Ui, id: String) { val s = ui.s; val e = s.wahlen.firstOrNull { it.id == id }; if (e == null || e.stufen.isEmpty()) { WahlSeite(ui, id); return }
    var i by rememberSaveable(id) { mutableIntStateOf(0) }; var laeuft by rememberSaveable(id) { mutableStateOf(true) }; val ruhig = LocalRuhig.current; val st = e.stufen[i]; val ende = i == e.stufen.lastIndex
    LaunchedEffect(i, laeuft) { if (laeuft && !ende && !ruhig && !synchronLaden) { delay(3200); i++ } }
    val ord = e.prozent.entries.filter { it.key != "son" }.sortedByDescending { it.value }.filter { it.value >= 2.5 || it.key == s.spieler.partei }.take(8).map { it.key }; val mx = ((e.stufen.flatMap { x -> ord.map { x.prozent[it] ?: 0.0 } }.maxOrNull() ?: 30.0) * 1.08).toFloat()
    CompositionLocalProvider(LocalFarben provides Dunkel) { Box(Modifier.fillMaxSize().background(Dunkel.papier)) {
        AssetBild("img/${if (e.parlament == "BT") "bundestag" else if (e.parlament.startsWith("LT-")) "landtag_${e.parlament.drop(3)}" else if (e.parlament == "EP") "eu_parlament" else "rathaus"}.webp", Modifier.fillMaxWidth().height(250.dp)); Box(Modifier.fillMaxWidth().height(251.dp).background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0x770B1322), Dunkel.papier))))
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.Schliessen, "Wahlabend verlassen") { ui.m.zurueck() }; Spacer(Modifier.weight(1f)); if (!ende) Knopf("Zum Endergebnis", art = "text") { i = e.stufen.lastIndex } }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                T(e.titel, Schrift.gross); Row(Modifier.padding(top = 6.dp, bottom = 16.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) { T(st.name, Schrift.kopf, f.akzent, Modifier.weight(1f)); T(st.zeit, Schrift.zahl) }
                Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), Arrangement.spacedBy(4.dp)) { e.stufen.indices.forEach { k -> Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (k <= i) f.akzent else f.flaeche2)) } }
                for (p in ord.sortedByDescending { st.prozent[it] ?: 0.0 }) key(p) { val v = st.prozent[p] ?: 0.0; val an by animateFloatAsState(v.toFloat(), tween(if (ruhig || synchronLaden) 0 else 1100), label = ""); val vor = e.vorProzent[p]
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) { T(kurz(s, e, p), Schrift.zeile, modifier = Modifier.width(76.dp), zeilen = 1); Box(Modifier.weight(1f).height(30.dp).clip(RundKlein).background(f.flaeche)) { Box(Modifier.fillMaxHeight().fillMaxWidth((an / mx).coerceIn(0.004f, 1f)).clip(RundKlein).background(farbeIm(s, e, p))) }; Column(Modifier.width(64.dp), horizontalAlignment = Alignment.End) { T(an.toDouble().zahl(), Schrift.zahlKlein); if (vor != null) T((v - vor).vz(), Schrift.marke, if (v >= vor) f.gut else f.schlecht) } } }
                if (e.sitze.size > 1 && i > 0 && e.parlament != "BP") { val wahlr = e.sitze; Spacer(Modifier.height(16.dp)); if (ende) Halbkreis(wahlr, { farbeIm(s, e, it) }, mitte = "${wahlr.values.sum()} Sitze") else T("Die Sitzverteilung folgt mit dem Endergebnis.", Schrift.klein, f.tinte2) }
                if (ende) e.ich?.let { x -> Spacer(Modifier.height(14.dp)); Block(innen = 16.dp) { T(if (x.gewaehlt) "Du bist gewählt" else "Es hat nicht gereicht", Schrift.titel, if (x.gewaehlt) f.gut else f.tinte); T(x.text, modifier = Modifier.padding(top = 4.dp)) } }
                T("Simulierte Wahl in einer alternativen Zeitlinie.", Schrift.marke, f.tinte2, Modifier.padding(vertical = 14.dp))
            }
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.spacedBy(10.dp)) { if (ende) { Knopf("Schließen", art = "ruhig") { ui.m.zurueck() }; Knopf("Ergebnis im Detail", Modifier.weight(1f)) { ui.m.zurueck(); ui.zu(Ziel.Wahl(id)) } } else { SymbolKnopf(if (laeuft) Sym.Pause else Sym.Start, if (laeuft) "Anhalten" else "Fortsetzen") { laeuft = !laeuft }; Knopf("Nächste Zahlen", Modifier.weight(1f)) { i++ } } }
        } } }
}

@Composable
fun UmfragenSeite(ui: Ui) { val s = ui.s; var eb by rememberSaveable { mutableStateOf("BT") }; val l = s.umfragen.filter { it.ebene == eb }.sortedBy { it.tag }
    Seite(ui.m, "Umfragen") { item { Chips(Modifier.padding(bottom = 10.dp)) { Chip("Bund", eb == "BT") { eb = "BT" }; for (x in s.umfragen.map { it.ebene }.filter { it != "BT" }.distinct().sortedBy { landname(it) }) Chip(landname(x), eb == x) { eb = x } } }
        val u = l.lastOrNull(); if (u == null) { item { Leer(Sym.Kurve, "Noch keine Umfrage", "Die Institute melden sich in den nächsten Wochen.") }; return@Seite }
        item { Block(innen = 16.dp) { Umfragebalken(ui, u) } }
        if (l.size > 2) item { Abschnitt("Verlauf"); Block(innen = 14.dp) { val ps = u.werte.entries.sortedByDescending { it.value }.map { it.key }.filter { it != "son" }.let { x -> (x.take(6) + listOfNotNull(s.spieler.partei)).distinct() }; val z = l.takeLast(60); Liniendiagramm(ps.map { p -> Reihe(s.parteien[p]?.kurz ?: p, z.map { it.werte[p] ?: 0.0 }, pf(s, p)) }, z.first().tag.kurz(), z.last().tag.kurz(), hoehe = 220.dp, einheit = "%", nachkomma = 0) } }
        item { Abschnitt("Warum bewegt sich das?"); T("Größte Einflüsse je Partei in den letzten Monaten.", Schrift.klein, f.tinte2, Modifier.padding(bottom = 6.dp)) }
        for (p in sichtbareParteien(s).take(7)) { val e = Waehler.erklaerung(s, p.id); if (e.isNotEmpty()) item(p.id) { Block(Modifier.padding(bottom = 10.dp), 14.dp) { Row(verticalAlignment = Alignment.CenterVertically) { ParteiMarke(p, 28.dp); Spacer(Modifier.width(10.dp)); T(p.kurz, Schrift.zeile) }; Faktorenliste(e.take(4)) } } }
        item { Abschnitt("Frühere Umfragen"); Block { l.reversed().take(12).forEachIndexed { i, x -> if (i > 0) Linie(); Zeile(x.institut, "${x.tag.kurz()} · ${x.werte.entries.filter { it.key != "son" }.sortedByDescending { it.value }.take(4).joinToString("  ") { "${s.parteien[it.key]?.kurz} ${it.value.zahl(0)}" }}") } } }
    }
}

@Composable
fun KampagneSeite(ui: Ui) { val s = ui.s; val k = s.kampagne; if (k == null) { Seite(ui.m, "Wahlkampf") { item { Leer(Sym.Megafon, "Kein Wahlkampf", "Er beginnt, sobald du für eine Wahl aufgestellt bist.", "Wahlen ansehen") { ui.m.haupt(1); politikTab = 3 } } }; return }
    val w = s.wahltermine.firstOrNull { it.id == k.wahltermin }; var betrag by rememberSaveable { mutableIntStateOf(5000) }
    Seite(ui.m, "Wahlkampf", w?.let { "${it.titel}, ${tageText(it.tag - s.tag)}" }) {
        item { Kopfbild("kongress", w?.titel ?: "Wahlkampf", w?.tag?.mitWochentag()); Spacer(Modifier.height(12.dp)); Block(innen = 16.dp) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Kennzahl("Budget", k.budget.euro(), Modifier.weight(1f)); Kennzahl("Ausgegeben", k.ausgegeben.euro(), Modifier.weight(1f)); Kennzahl("Präsenz", "${k.praesenz.toInt()}", Modifier.weight(1f)) }; Spacer(Modifier.height(8.dp)); Messbalken("Persönliche Ansprache", k.persoenlich.coerceAtMost(100.0), farbe = f.akzent) } }
        item { Abschnitt("Budget"); Block(innen = 14.dp) { Regler("Betrag", betrag, { betrag = it }, von = 1000, bis = 100000, schritt = 1000, text = betrag.toDouble().euro()); T(if (s.meinePartei?.eigene == true) "Kasse deiner Partei: ${s.meinePartei!!.kasse.euro()}" else "Wie viel die Partei freigibt, hängt von deinem Ansehen ab.", Schrift.klein, f.tinte2); Spacer(Modifier.height(8.dp)); Knopf("Mittel bereitstellen", Modifier.fillMaxWidth(), "ruhig") { ui.tu(Befehl.KampagnenBudget(betrag.toDouble())) } } }
        item { Hinweis(if (Aktionen.spitze(s)) "Du führst deine Partei in die Bundestagswahl. Dein Wahlkampf wirkt bundesweit, am stärksten in ${landname(s.spieler.land)}." else if (w?.art == "BT") "Dein Wahlkampf wirkt in ${landname(s.spieler.land)}. Bundesweit wirkt er mit Parteivorsitz oder Kanzlerkandidatur." else "Dein Wahlkampf wirkt in ${landname(s.spieler.land)}.", modifier = Modifier.padding(top = 12.dp)) }
        item { Abschnitt("Deine drei Themen"); Chips { for (x in Feld.entries.sortedByDescending { s.themen[it.ordinal] }) Chip(x.titel, x.ordinal in k.themen) { ui.tu(Befehl.KampagnenThemen(if (x.ordinal in k.themen) k.themen - x.ordinal else (k.themen + x.ordinal).takeLast(3)), still = true) } }; T("Zuerst stehen Themen, die gerade viele beschäftigen.", Schrift.klein, f.tinte2, Modifier.padding(6.dp)) }
        item { Abschnitt("Heute im Wahlkampf"); Block { Aktionen.LISTE.filter { it.gruppe == "Wahlkampf" || it.id == "infostand" }.forEachIndexed { i, t -> val h = Aktionen.hindernis(s, t); if (i > 0) Linie(); Zeile(t.titel, h ?: t.wirkung, aktiv = h == null, wert = "−${t.energie}") { if (h != null) ui.m.melde(h, false) else ui.tu(Befehl.Tun(t.id)) } } } }
        s.umfragen.firstOrNull { it.ebene == if (w?.art == "LT") w.ref.drop(3) else "BT" }?.let { u -> item { Abschnitt("Aktuelle Umfrage"); Block(innen = 14.dp) { Umfragebalken(ui, u) } } }
    }
}
