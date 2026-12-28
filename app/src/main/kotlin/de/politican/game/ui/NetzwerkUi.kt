package de.politican.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

var kontakteTab by mutableIntStateOf(0)

@Composable
fun KontakteTab(ui: Ui) = Column(Modifier.fillMaxSize()) {
    val s = ui.s; val un = s.threads.values.filter { !it.archiviert }.sumOf { it.ungelesen }
    Segmente(listOf(if (un > 0) "Nachrichten ($un)" else "Nachrichten", "Netzwerk", "Suche"), kontakteTab, Modifier.padding(horizontal = 8.dp)) { kontakteTab = it }
    when (kontakteTab) { 0 -> Posteingang(ui); 1 -> NetzwerkListe(ui); else -> Personensuche(ui) }
}

private fun privat(p: Person) = p.kreis in setOf(Kreis.PRIVAT, Kreis.FAMILIE) || Netzwerk.stufe(p) == Netzwerk.FREUND

@Composable
private fun Posteingang(ui: Ui) { val s = ui.s; var k by rememberSaveable { mutableIntStateOf(0) }
    val th = s.threads.values.filter { t -> val p = s.personen[t.person]; p != null && t.nachrichten.isNotEmpty() && t.archiviert == (k == 3) && when (k) { 1 -> privat(p); 2 -> !privat(p); else -> true } }.sortedWith(compareByDescending<Thread> { it.ungelesen > 0 }.thenByDescending { it.nachrichten.last().tag })
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
        item { ChipReihe(Modifier.padding(bottom = 10.dp)) { listOf("Alle", "Persönlich", "Dienstlich", "Archiv").forEachIndexed { i, x -> Chip(x, k == i) { k = i } } } }
        if (th.isEmpty()) item { Leer(Sym.Kontakte, if (k == 3) "Das Archiv ist leer" else "Keine Nachrichten", "Im Netzwerk siehst du, wen du kennst und wen du als Nächstes ansprechen kannst.", "Netzwerk öffnen") { kontakteTab = 1 } }
        else item { Block { th.forEachIndexed { i, t -> if (i > 0) Linie(74.dp); val p = s.personen.getValue(t.person); val n = t.nachrichten.last(); PersonZeile(ui, p, (if (n.ich) "Du: " else "") + n.text.removePrefix("(Simulation) ").replace("\n", " ").let { if (it.length > 84) it.take(82).trimEnd() + " …" else it }, hinten = { Column(horizontalAlignment = Alignment.End) { T(if (n.tag == s.tag) "heute" else n.tag.kurz().dropLast(4), Schrift.marke, f.tinte2); if (t.ungelesen > 0) Box(Modifier.padding(top = 4.dp).clip(RoundedCornerShape(10.dp)).background(f.akzent).padding(horizontal = 7.dp, vertical = 1.dp)) { T("${t.ungelesen}", Schrift.marke, f.aufAkzent) } } }) { ui.zu(Ziel.Chat(p.id)) } } } }
    }
}

/** Stufe als Punkte und Wort, damit Farbe nie allein Bedeutung trägt. */
@Composable
fun StufenPunkte(p: Person, modifier: Modifier = Modifier) { val st = Netzwerk.stufe(p); val d = p.beziehung?.distanz == true
    Row(modifier.semantics(mergeDescendants = true) { contentDescription = "Stufe ${Netzwerk.stufenname(p)}" }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { for (i in 1..4) Box(Modifier.size(8.dp).clip(CircleShape).background(if (i <= st) (if (d) f.schlecht else f.akzent) else f.linie)) } }

@Composable
private fun NetzwerkZeile(ui: Ui, p: Person) { val s = ui.s; val b = p.beziehung
    Row(Modifier.fillMaxWidth().clickable { ui.zu(Ziel.PersonZ(p.id)) }.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Portraet(p, 48.dp, s.tag, farbe = s.parteien[p.partei]?.farbe); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) { T(p.name, Schrift.zeile, modifier = Modifier.weight(1f, false), zeilen = 1); if (b?.favorit == true) { Spacer(Modifier.width(6.dp)); Icon(Sym.SternVoll, f.warn, 14.dp, "Favorit") } }
            T(s.titel(p.id), Schrift.klein, f.tinte2, zeilen = 1)
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) { StufenPunkte(p); Spacer(Modifier.width(8.dp)); T(Netzwerk.stufenname(p), Schrift.marke, if (b?.distanz == true) f.schlecht else f.tinte, zeilen = 1) }
        }
        Icon(Sym.Rechts, f.tinte2, 16.dp)
    } }

@Composable
private fun NetzwerkListe(ui: Ui) { val s = ui.s; var k by rememberSaveable { mutableIntStateOf(0) }
    val alle = remember(ui.rev, s.tag) { Netzwerk.wichtigste(s, 200) }
    val l = alle.filter { p -> when (k) { 1 -> p.beziehung!!.favorit; 2 -> p.kreis == Kreis.POLITIK; 3 -> p.kreis in setOf(Kreis.PRIVAT, Kreis.FAMILIE, Kreis.BERUF); 4 -> p.kreis in setOf(Kreis.STAB, Kreis.MEDIEN); else -> true } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
        item { ChipReihe(Modifier.padding(bottom = 4.dp)) { listOf("Alle", "Favoriten", "Politik", "Privat", "Team und Medien").forEachIndexed { i, x -> Chip(x, k == i) { k = i } } } }
        val pol = alle.filter { it.kreis == Kreis.POLITIK && it.id != s.ich.partnerschaft?.person }; if (k == 0 && pol.isNotEmpty()) { val g = pol.filter { Netzwerk.stufe(it) >= Netzwerk.BEKANNT && s.termine.none { t -> t.status == "offen" && it.id in t.personen } && s.tag - it.zuletzt > 14 }.maxByOrNull { Netzwerk.stufe(it) * 30 + it.beziehung!!.sympathie + (s.tag - it.zuletzt).coerceAtMost(120) / 3 }
            if (g != null) item { Abschnitt("Nächste Gelegenheit"); Block { Zeile(g.name, "Zuletzt ${if (g.zuletzt == 0) "noch nie" else tageHer(s.tag - g.zuletzt)}\n${Netzwerk.gelegenheit(s, g)}", vorn = { Portraet(g, 44.dp, s.tag, farbe = s.parteien[g.partei]?.farbe) }, pfeil = true) { ui.zu(Ziel.PersonZ(g.id)) } } } }
        if (l.isEmpty()) item { Leer(Sym.Kontakte, if (k == 1) "Noch keine Favoriten" else "Hier ist noch niemand", if (k == 1) "Markiere Personen im Profil mit dem Stern." else "Besuche einen Empfang, geh auf Parteitage oder suche gezielt.", "Personen suchen") { kontakteTab = 2 } }
        else if (k in setOf(0, 2)) for (st in 4 downTo 0) { val x = l.filter { Netzwerk.stufe(it) == st }; if (x.isNotEmpty()) { item("s$st") { Abschnitt(if (st == 4) "Freunde und Familie" else if (st == 0) "Gemerkt" else Netzwerk.STUFEN[st].let { if (st == 1) "Bekannte" else if (st == 2) "Berufliche Kontakte" else "Vertraute Kontakte" }) }; items(x.size, { "n" + x[it].id }) { i -> Column(Modifier.clip(if (x.size == 1) Rund else if (i == 0) RoundedCornerShape(14.dp, 14.dp, 0.dp, 0.dp) else if (i == x.lastIndex) RoundedCornerShape(0.dp, 0.dp, 14.dp, 14.dp) else RoundedCornerShape(0.dp)).background(f.flaeche)) { if (i > 0) Linie(76.dp); NetzwerkZeile(ui, x[i]) } } } }
        else item { Spacer(Modifier.height(8.dp)); Block { l.forEachIndexed { i, p -> if (i > 0) Linie(76.dp); NetzwerkZeile(ui, p) } } }
    }
}
fun tageHer(t: Int) = when { t <= 0 -> "heute"; t == 1 -> "gestern"; t < 60 -> "vor $t Tagen"; t < 700 -> "vor ${t / 30} Monaten"; else -> "vor ${t / 365} Jahren" }

@Composable
private fun Personensuche(ui: Ui) { val s = ui.s; var q by rememberSaveable { mutableStateOf("") }; var g by rememberSaveable { mutableStateOf("") }; var pa by rememberSaveable { mutableStateOf("") }; var la by rememberSaveable { mutableStateOf("") }; var filter by remember { mutableStateOf("") }
    val treffer = remember(ui.rev, s.tag, q, g, pa, la) { Netzwerk.suche(s, q, pa.ifBlank { null }, la.ifBlank { null }, g.ifBlank { null }, 120) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp)) {
        item { Eingabe(q, { q = it }, "", hinweis = "Name, Amt, Partei oder Land") }
        item { ChipReihe(Modifier.padding(top = 10.dp)) { Chip(if (pa.isBlank()) "Partei" else s.parteien[pa]?.kurz ?: pa, pa.isNotBlank()) { if (pa.isBlank()) filter = "partei" else pa = "" }; Chip(if (la.isBlank()) "Land" else landname(la), la.isNotBlank()) { if (la.isBlank()) filter = "land" else la = "" }; for ((k, n) in Netzwerk.GRUPPEN) Chip(n, g == k) { g = if (g == k) "" else k } } }
        item { T(if (treffer.size >= 120) "Die ersten 120 Treffer" else "${treffer.size} Treffer", Schrift.klein, f.tinte2, Modifier.padding(top = 12.dp, bottom = 6.dp)) }
        if (treffer.isEmpty()) item { Leer(Sym.Suche, "Niemand gefunden", "Prüfe die Schreibweise oder entferne einen Filter.", "Filter zurücksetzen") { q = ""; g = ""; pa = ""; la = "" } }
        items(treffer.size, { treffer[it].id }) { i -> val e = treffer[i]; Column(Modifier.clip(if (treffer.size == 1) Rund else if (i == 0) RoundedCornerShape(14.dp, 14.dp, 0.dp, 0.dp) else if (i == treffer.lastIndex) RoundedCornerShape(0.dp, 0.dp, 14.dp, 14.dp) else RoundedCornerShape(0.dp)).background(f.flaeche)) { if (i > 0) Linie(76.dp)
            if (e.person != null) NetzwerkZeile(ui, e.person!!) else Zeile(e.name, "${e.funktion}\n${s.parteien[e.partei]?.kurz ?: "parteilos"} · ${landname(e.land)}", vorn = { Box(Modifier.size(48.dp).clip(RundKlein).background(f.flaeche2), Alignment.Center) { T(e.name.split(" ").let { it.first().take(1) + it.last().take(1) }, Schrift.kopf, f.tinte2) } }, pfeil = true, zeilen = 2) { ui.zu(Ziel.PersonZ(e.id)) } } }
    }
    if (filter == "partei") Auswahlblatt("Partei", sichtbareParteien(s).map { it.id to it.name }, { filter = "" }) { pa = it }
    if (filter == "land") Auswahlblatt("Land", Waehler.laender.sortedBy { landname(it) }.map { it to landname(it) }, { filter = "" }) { la = it }
}

/** Person aus dem Katalog, mit der es noch keinen Kontakt gab. Erst eine Handlung nimmt sie in den Spielstand auf. */
@Composable
private fun KatalogSeite(ui: Ui, id: String) { val s = ui.s; val d = Daten.personen[id.removePrefix(Katalog.VORSATZ)]; val m = Katalog.abgeordnete(s).firstOrNull { Katalog.VORSATZ + it.person == id }
    if (d == null || m == null) { Seite(ui.m, "Person") { item { Leer(Sym.Person, "Nicht gefunden", "Diese Person ist nicht mehr Teil deiner Welt.") } }; return }
    Seite(ui.m, d.name, Katalog.funktion(s, m)) {
        item { Block { Zeile("Partei", s.parteien[m.partei]?.name ?: "parteilos"); Linie(); Zeile("Land", landname(m.land)) }; Spacer(Modifier.height(14.dp)); Knopf("Kontakt aufnehmen", Modifier.fillMaxWidth(), symbol = Sym.Kontakte) { ui.tu(Befehl.Kontakt(id, "anfrage")) }; Spacer(Modifier.height(8.dp)); Knopf("Als Favorit merken", Modifier.fillMaxWidth(), "ruhig", Sym.Stern) { ui.tu(Befehl.Favorit(id, true)) } }
        laufbahn(ui, id); item { Spacer(Modifier.height(14.dp)); Hinweis("Öffentliches Mandat laut Bundestag zum Stichtag ${Daten.lage(s.szenario.datensatz).stichtag.kurz()}. Alles, was danach im Spiel geschieht, ist erfunden.") }
    } }

private fun LazyListScope.laufbahn(ui: Ui, id: String) { val l = Katalog.laufbahn(ui.s, id); if (l.isNotEmpty()) item { Aufklapp("Öffentliche Laufbahn", "Stand ${Daten.lage(ui.s.szenario.datensatz).stichtag.kurz()}, aus amtlichen und offenen Quellen") { for (x in l) { T(x.text, Schrift.zeile, modifier = Modifier.padding(top = 6.dp)); T((if (x.von == 0) "vor 2024" else "seit ${x.von.kurz()}") + (if (x.bis > 0) " bis ${x.bis.kurz()}" else ""), Schrift.klein, f.tinte2) } } } }

@Composable
fun PersonSeite(ui: Ui, id: String) {
    val s = ui.s; val p = s.personen[id]; if (p == null) { KatalogSeite(ui, id); return }; if (id == ICH) { LebenslaufSeite(ui); return }
    val foto = rememberBildwahl(ui.m) { ui.tu(Befehl.Foto(id, it), still = true) }; val b = p.beziehung; val pa = s.parteien[p.partei]; val politik = p.kreis == Kreis.POLITIK; val partner = s.ich.partnerschaft?.person == id
    var warum by remember { mutableStateOf<Netzwerk.Kontaktart?>(null) }; val lage = Netzwerk.verfuegbar(s, p); val st = Netzwerk.stufe(p)
    val moeglich = if (partner) emptyList() else Netzwerk.ARTEN.filter { a -> (politik || a.persoenlich || a.id in setOf("aussprache", "rat")) && a.ab <= st && a.id != "anfrage" }
    Seite(ui.m, p.name, s.titel(id), { if (!partner) SymbolKnopf(if (b?.favorit == true) Sym.SternVoll else Sym.Stern, if (b?.favorit == true) "Aus Favoriten entfernen" else "Als Favorit merken", farbe = if (b?.favorit == true) f.warn else f.tinte) { ui.tu(Befehl.Favorit(id, b?.favorit != true)) }; SymbolKnopf(Sym.Bild, if (p.foto == null) "Eigenes Bild wählen" else "Eigenes Bild entfernen") { if (p.foto == null) foto() else ui.tu(Befehl.Foto(id, null), still = true) } }) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Portraet(p, 92.dp, s.tag, farbe = pa?.farbe); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) {
                T(listOfNotNull("${p.alter(s.tag)} Jahre", pa?.kurz, landname(p.land)).joinToString(" · "), Schrift.klein, f.tinte2); Spacer(Modifier.height(8.dp)); T(Netzwerk.stufenname(p), Schrift.kopf, if (b?.distanz == true) f.schlecht else f.tinte); StufenPunkte(p, Modifier.padding(top = 5.dp)); T(lage.text, Schrift.klein, f.tinte2, Modifier.padding(top = 7.dp)) } }
            Spacer(Modifier.height(8.dp))
            if (politik && st == 0) { val a = Netzwerk.NACH_ID.getValue("anfrage"); val h = Netzwerk.hindernis(s, p, a); Knopf("Kontakt aufnehmen", Modifier.fillMaxWidth(), symbol = Sym.Kontakte, aktiv = h == null) { warum = a }; if (h != null) T(h, Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)) else T("Aussicht auf Antwort: ${aussicht(Netzwerk.chance(Netzwerk.zugang(s, p, a)))}", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)) }
            else Knopf("Nachricht schreiben", Modifier.fillMaxWidth(), symbol = Sym.Kontakte) { ui.zu(Ziel.Chat(id)) }
        }
        if (moeglich.isNotEmpty() && (st > 0 || moeglich.any { Netzwerk.hindernis(s, p, it) == null })) item { val (geht, spaeter) = moeglich.partition { Netzwerk.hindernis(s, p, it) == null }; val tn = s.termine.filter { it.status == "offen" && id in it.personen }.minByOrNull { it.tag }; Abschnitt("Gemeinsam"); if (tn != null) { Block { Terminzeile(ui, tn) }; Spacer(Modifier.height(8.dp)) }; if (geht.isNotEmpty()) Block { geht.forEachIndexed { i, a -> val h: String? = null; if (i > 0) Linie(50.dp); Zeile(a.titel, h ?: (a.text + if (a.treffen) ". Termin in den nächsten Tagen" else ""), vorn = { Icon(when { a.id == "projekt" -> Sym.Klemmbrett; a.id == "widerspruch" -> Sym.Waage; a.id == "aussprache" -> Sym.Handschlag; a.persoenlich -> Sym.Privat; a.treffen -> Sym.Kalender; else -> Sym.Kontakte }, if (h == null) f.akzent else f.tinte2) }, aktiv = h == null, pfeil = h == null) { warum = a } } }; if (st > 0 && spaeter.isNotEmpty()) Aufklapp("Später möglich", "${spaeter.size} weitere Schritte") { for (a in spaeter) { T(a.titel, Schrift.zeile, modifier = Modifier.padding(top = 6.dp)); T(Netzwerk.hindernis(s, p, a) ?: "", Schrift.klein, f.tinte2) } } }
        if (b != null && !partner) { val bed = Netzwerk.bedingungen(s, p); if (bed.isNotEmpty() && !b.distanz && st > 0) item { Abschnitt("Nächste Stufe: ${if (politik) Netzwerk.STUFEN[st + 1] else "Freundschaft"}"); Block { bed.forEachIndexed { i, x -> if (i > 0) Linie(50.dp); Zeile(x.text, vorn = { Icon(if (x.erfuellt) Sym.KreisHaken else Sym.Kreis, if (x.erfuellt) f.gut else f.tinte2, 20.dp) }, wert = "${x.ist.coerceAtMost(9999)} von ${x.soll}") } } } }
        if (b != null) item { Abschnitt("Verhältnis"); Block(innen = 14.dp) { Messbalken("Sympathie", b.sympathie.toDouble()); Messbalken("Vertrauen", b.vertrauen.toDouble()); Messbalken("Respekt", b.respekt.toDouble()); if (politik) { Messbalken("Arbeitsbeziehung", b.arbeit.toDouble()); Messbalken("Politische Übereinstimmung", Netzwerk.einigkeit(s, p).toDouble(), farbe = f.akzent) }; if (b.rivalitaet > 12) Messbalken("Spannungen", b.rivalitaet.toDouble(), umgekehrt = true); if (politik) T("Freundschaft verschafft weder Ämter noch Stimmen.", Schrift.marke, f.tinte2, Modifier.padding(top = 6.dp)) } }
        val v = b?.verlauf.orEmpty(); if (v.isNotEmpty()) item { Aufklapp("Gemeinsame Geschichte", "${b!!.begegnungen} Begegnungen, zuletzt ${tageHer(s.tag - p.zuletzt)}", v.size < 5) { for (x in v.take(16)) Row(Modifier.padding(vertical = 4.dp)) { T(x.tag.kurz(), Schrift.klein, f.tinte2, Modifier.width(86.dp)); T(x.text, Schrift.klein, modifier = Modifier.weight(1f)) } } }
        val am = s.aemterVon(id); if (am.size > 1) item { Aufklapp("Ämter", "${am.size} Aufgaben") { am.sortedByDescending { it.typ.rang }.forEach { a -> T(s.amtstitel(a), Schrift.zeile, modifier = Modifier.padding(top = 6.dp)); T(if (p.real && a.seit <= s.szenario.start) "zum Spielstart im Amt" else "seit ${a.seit.text()}", Schrift.klein, f.tinte2) } } }
        if (p.real) laufbahn(ui, id)
        if (!p.real && politik) item { Aufklapp("Einschätzung", if (p.ziel.isNotBlank()) "Ziel: ${p.ziel}" else "Strömung und Stärken") { if (pa != null && pa.fluegel.isNotEmpty()) T("Strömung: ${pa.fluegel[p.fluegel.mod(pa.fluegel.size)]}", Schrift.klein, f.tinte2); T("Stärken: ${Attr.entries.sortedByDescending { p.attr[it.ordinal] }.take(3).joinToString { it.titel }}", Schrift.klein, f.tinte2); for (e in p.gedaechtnis.take(6)) T("${e.tag.kurz()}: ${e.text}", Schrift.klein, modifier = Modifier.padding(top = 4.dp)) } }
        if (p.real) item { Spacer(Modifier.height(14.dp)); Hinweis("Reale Person mit öffentlichem Amt oder Mandat. Begegnungen, Verhältnis und Verlauf sind erfunden und sagen nichts über ihr tatsächliches Leben.") }
    }
    warum?.let { a -> val fa = Netzwerk.zugang(s, p, a); Blatt({ warum = null }, a.titel) { T(a.text + ".", farbe = f.tinte2); Spacer(Modifier.height(10.dp)); if (a.id != "widerspruch") { Messbalken("Aussicht auf Zusage", Netzwerk.chance(fa).toDouble(), text = aussicht(Netzwerk.chance(fa))); Faktorenliste(fa.sortedByDescending { kotlin.math.abs(it.wert) }.take(6), Modifier.padding(top = 4.dp)) }; Spacer(Modifier.height(14.dp)); Knopf(if (a.treffen) "Einladen" else a.titel, Modifier.fillMaxWidth()) { ui.tu(Befehl.Kontakt(id, a.id)); warum = null } } }
}
private fun aussicht(c: Int) = when { c >= 75 -> "sehr gut"; c >= 55 -> "gut"; c >= 35 -> "offen"; c >= 18 -> "gering"; else -> "sehr gering" }
