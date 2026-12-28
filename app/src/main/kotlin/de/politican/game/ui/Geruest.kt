package de.politican.game.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

/** Unterseite mit Titel, Zurück und scrollbarem Inhalt. */
@Composable
fun Seite(m: Modell, titel: String, unter: String? = null, aktionen: @Composable RowScope.() -> Unit = {}, fuss: (@Composable () -> Unit)? = null, inhalt: LazyListScope.() -> Unit) = Column(Modifier.fillMaxSize().background(f.papier)) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        SymbolKnopf(Sym.PfeilLinks, "Zurück") { m.zurueck() }
        Column(Modifier.weight(1f).padding(start = 4.dp)) { T(titel, Schrift.titel, modifier = Modifier.semantics { heading() }, zeilen = 2); if (unter != null) T(unter, Schrift.klein, f.tinte2, zeilen = 2) }; aktionen()
    }
    LazyColumn(Modifier.weight(1f).fillMaxWidth().imePadding(), rememberLazyListState(), PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp + if (fuss == null) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp), content = inhalt)
    if (fuss != null) Column(Modifier.fillMaxWidth().background(f.flaeche).navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 10.dp)) { fuss() }
}

/** Hauptbereich mit Kopfzeile, Zeitsteuerung und fünf Zielen. */
@Composable
fun Hauptseite(ui: Ui, tab: Int, inhalt: @Composable () -> Unit) {
    val s = ui.s; val dichte = LocalDensity.current; val gross = dichte.fontScale > 1.12f; var zeit by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(f.papier)) {
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { T(WOCHENTAGE[s.tag.wochentag] + (s.tag.feiertag()?.let { " · $it" } ?: ""), Schrift.marke, f.tinte2, zeilen = 1); T(if (gross) s.tag.kurz() else s.tag.text(), Schrift.kopf, zeilen = 1) }
            SymbolKnopf(Sym.Zeitung, "Nachrichten", punkt = when (ui.m.optionen.hinweise) { "keine" -> 0; "alle" -> s.news.count { !it.gelesen && it.prio >= 2 && s.tag - it.tag < 14 }; else -> s.news.count { !it.gelesen && it.prio >= 4 && s.tag - it.tag < 14 } }) { ui.zu(Ziel.Medien) }
            SymbolKnopf(Sym.Kalender, "Kalender", punkt = s.termine.count { it.tag == s.tag && it.status == "offen" }) { ui.zu(Ziel.Kalender) }
            SymbolKnopf(Sym.Post, "Offene Entscheidungen", punkt = s.entscheidungen.size) { ui.zu(Ziel.Entscheidungen) }
            SymbolKnopf(Sym.Punkte, "Menü") { zeit = false; menue = true }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { inhalt() }
        Column(Modifier.fillMaxWidth().background(f.flaeche)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(f.linie))
            if (s.beendet) Knopf("Bilanz ansehen", Modifier.fillMaxWidth().padding(12.dp)) { ui.zu(Ziel.Bilanz) } else Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(RundKlein).clickable { ui.zu(Ziel.Aktionen) }.padding(4.dp).semantics(mergeDescendants = true) { contentDescription = "${Aktionen.frei(s)} von 3 Zeitfenstern frei, Energie ${s.ich.energie}. Tätigkeiten öffnen" }, verticalAlignment = Alignment.CenterVertically) {
                    for (i in 0..2) { val belegt = s.ich.belegt shr i and 1 == 1; Box(Modifier.padding(end = if (gross) 3.dp else 4.dp).size(if (gross) 20.dp else 26.dp, 30.dp).clip(RundKlein).background(if (belegt) f.flaeche2 else f.akzentFlaeche), Alignment.Center) { Icon(listOf(Sym.Daemmerung, Sym.Sonne, Sym.Mond)[i], if (belegt) f.tinte2.copy(alpha = 0.55f) else f.akzent, if (gross) 14.dp else 17.dp) } }
                    Spacer(Modifier.width(6.dp)); Icon(Sym.Blitz, if (s.ich.energie < 25) f.schlecht else f.warn, 16.dp); T("${s.ich.energie}", Schrift.zahlKlein)
                }
                Knopf("Tag beenden", symbol = if (gross) null else Sym.Mond) { ui.m.weiter(1) }; SymbolKnopf(Sym.Vor, "Weiter vorspulen", farbe = f.akzent) { zeit = true }
            }
            // Beschriftung der Hauptziele wächst nur begrenzt mit, damit sie nie abgeschnitten wird.
            CompositionLocalProvider(LocalDensity provides Density(dichte.density, dichte.fontScale.coerceAtMost(1.12f))) { Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 6.dp, vertical = 2.dp), Arrangement.SpaceAround) {
                val un = s.threads.values.filter { !it.archiviert }.sumOf { it.ungelesen }
                listOf(Triple("Heute", Sym.Haus, Sym.HausVoll), Triple("Politik", Sym.Politik, Sym.PolitikVoll), Triple("Welt", Sym.Welt, Sym.WeltVoll), Triple("Kontakte", Sym.Kontakte, Sym.KontakteVoll), Triple("Privat", Sym.Privat, Sym.PrivatVoll)).forEachIndexed { i, (n, a, b) ->
                    val an = i == tab; Column(Modifier.weight(1f).clip(RundKlein).clickable(role = Role.Tab) { ui.m.haupt(i) }.semantics { selected = an; if (i == 3 && un > 0) contentDescription = "Kontakte, $un ungelesen" }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box { Icon(if (an) b else a, if (an) f.akzent else f.tinte2, 24.dp); if (i == 3 && un > 0) Box(Modifier.align(Alignment.TopEnd).offset(4.dp, (-1).dp).size(9.dp).clip(CircleShape).background(f.schlecht)) }; T(n, Schrift.marke, if (an) f.akzent else f.tinte2, zeilen = 1) } }
            } }
        }
    }
    if (zeit) Blatt({ zeit = false }, "Zeit vorspulen") {
        T("Wichtige Entscheidungen, Wahlabende und Krisen halten die Zeit an.", farbe = f.tinte2); Spacer(Modifier.height(12.dp))
        val nt = s.termine.filter { it.status == "offen" && it.tag > s.tag }.minByOrNull { it.tag }
        Block { Zeile("Bis zum nächsten Termin", nt?.let { "${it.titel}, ${it.tag.mitWochentag()}" } ?: "Kein Termin eingetragen", vorn = { Icon(Sym.Kalender, f.akzent) }, aktiv = nt != null, onClick = if (nt != null) ({ zeit = false; ui.m.weiter((nt.tag - s.tag).coerceAtMost(120), true) }) else null)
            for ((n, t) in listOf("Eine Woche" to 7, "Ein Monat" to 30, "Ein Vierteljahr" to 91)) { Linie(50.dp); Zeile(n, "bis ${(s.tag + t).text()}", vorn = { Icon(Sym.Vor, f.akzent) }) { zeit = false; ui.m.weiter(t) } } }
        Spacer(Modifier.height(12.dp)); Schalter("Termine automatisch wahrnehmen", "termine" in s.ich.delegation, "Wenn Zeit und Energie reichen") { ui.tu(Befehl.Delegation("termine", it), still = true) }
    }
    if (menue) Blatt({ menue = false }, s.spieler.name) { Block { for ((n, v, z) in listOf(Triple("Speichern und zum Startbildschirm", Sym.Raus, null), Triple("Spielstände", Sym.Diskette, Ziel.Staende), Triple("Einstellungen", Sym.Zahnrad, Ziel.Optionen), Triple("Begriffe erklärt", Sym.Buch, Ziel.Glossar), Triple("Zeitstrahl", Sym.Uhr, Ziel.Zeitstrahl), Triple("Daten und Modell", Sym.Info, Ziel.Datenstand))) { Zeile(n, vorn = { Icon(v, f.akzent) }) { menue = false; if (z == null) ui.m.zumStart() else ui.zu(z) }; Linie(50.dp) } } }
}
private var menue by mutableStateOf(false)

@Composable fun rememberBildwahl(m: Modell, danach: (String) -> Unit): () -> Unit { val l = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) m.bild(u, danach) }; return { m.systemauswahl { l.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) } } }

@Composable
fun PersonZeile(ui: Ui, p: Person, unter: String? = null, hinten: (@Composable () -> Unit)? = null, onClick: (() -> Unit)? = { ui.zu(Ziel.PersonZ(p.id)) }) = Zeile(p.name, unter ?: ui.s.titel(p.id), vorn = { Portraet(p, 44.dp, ui.s.tag, farbe = p.partei?.let { ui.s.parteien[it]?.farbe }) }, hinten = hinten, pfeil = onClick != null && hinten == null, onClick = onClick)

/** Auswahl eines Politikfelds, Landes oder einer Fähigkeit. */
@Composable
fun Auswahlblatt(titel: String, werte: List<Pair<String, String>>, onZu: () -> Unit, onWahl: (String) -> Unit) = Blatt(onZu, titel) { Block { werte.forEachIndexed { i, (k, n) -> if (i > 0) Linie(); Zeile(n) { onZu(); onWahl(k) } } } }

@Composable
fun Abstimmungsbild(ui: Ui, a: Abstimmung) {
    val s = ui.s; val j = a.ja.values.sum(); val n = a.nein.values.sum(); val e = a.enth.values.sum(); val w = a.abw.values.sum(); val g = (j + n + e + w).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Row { Column(Modifier.weight(1f)) { T(a.gremium, Schrift.zeile); T("${a.tag.kurz()}${if (a.ich.isNotEmpty()) " · deine Stimme: ${a.ich}" else ""}", Schrift.klein, f.tinte2) }; T(if (a.angenommen) "Angenommen" else "Abgelehnt", Schrift.zeile, if (a.angenommen) f.gut else f.schlecht) }
        Row(Modifier.padding(vertical = 9.dp).fillMaxWidth().height(14.dp).clip(CircleShape)) { for ((x, c) in listOf(j to f.gut, e to f.warn, w to f.flaeche2, n to f.schlecht)) if (x > 0) Box(Modifier.weight(x.toFloat() / g).fillMaxHeight().background(c)) }
        T("$j Ja · $n Nein · $e Enthaltung" + (if (w > 0) " · $w abwesend" else "") + " · nötig ${a.noetig}", Schrift.klein, f.tinte2)
        val br = a.gremium == "Bundesrat"
        Spacer(Modifier.height(6.dp)); for (p in (a.ja.keys + a.nein.keys + a.enth.keys).distinct()) Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) { T(if (br) landname(p) else s.parteien[p]?.kurz ?: p, Schrift.klein, modifier = Modifier.width(if (br) 170.dp else 110.dp), zeilen = 1); T(listOf("Ja" to a.ja[p], "Nein" to a.nein[p], "Enth." to a.enth[p]).filter { (it.second ?: 0) > 0 }.joinToString("  ") { "${it.first} ${it.second}" }, Schrift.zahlKlein) }
    }
}
