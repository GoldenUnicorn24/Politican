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
            Row(Modifier.padding(top = 3.dp), verticalAlignment = Alignment.CenterVertically) { StufenPunkte(p); Spacer(Modifier.width(8.dp)); T(Netzwerk.stand(s, p), Schrift.marke, if (b?.distanz == true || b?.streit != null) f.schlecht else f.tinte, zeilen = 1) }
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
    val foto = rememberBildwahl(ui.m) { ui.tu(Befehl.Foto(id, it), still = true) }; val b = p.beziehung; val pa = s.parteien[p.partei]; val politik = p.kreis == Kreis.POLITIK; val ps = s.ich.partnerschaft?.takeIf { it.person == id }; val partner = ps != null
    var warum by remember { mutableStateOf<Netzwerk.Kontaktart?>(null) }; val lage = Netzwerk.verfuegbar(s, p); val st = Netzwerk.stufe(p); val nah = Bindung.nah(s, p)
    val moeglich = Netzwerk.ARTEN.filter { a -> a.id != "anfrage" && a.ab <= st && (if (partner) a.id in Netzwerk.PARTNERARTEN else (politik || a.persoenlich || a.wer.isNotEmpty() || a.id in setOf("aussprache", "rat")) && (a.wer != "fiktiv" || nah) && (a.wer != "nah" || !politik || st >= Netzwerk.VERTRAUT)) && (a.id != "aussprache" || b?.streit != null || b?.distanz == true || (b?.rivalitaet ?: 0) >= 30) && (a.id != "helfen" || b?.faden != null) }
    Seite(ui.m, p.name, s.titel(id), { if (!partner) SymbolKnopf(if (b?.favorit == true) Sym.SternVoll else Sym.Stern, if (b?.favorit == true) "Aus Favoriten entfernen" else "Als Favorit merken", farbe = if (b?.favorit == true) f.warn else f.tinte) { ui.tu(Befehl.Favorit(id, b?.favorit != true)) }; SymbolKnopf(Sym.Bild, if (p.foto == null) "Eigenes Bild wählen" else "Eigenes Bild entfernen") { if (p.foto == null) foto() else ui.tu(Befehl.Foto(id, null), still = true) } }) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { Portraet(p, 92.dp, s.tag, farbe = pa?.farbe); Spacer(Modifier.width(16.dp)); Column(Modifier.weight(1f)) {
                T(listOfNotNull("${p.alter(s.tag)} Jahre", pa?.kurz, landname(p.land)).joinToString(" · "), Schrift.klein, f.tinte2); Spacer(Modifier.height(8.dp)); T(Netzwerk.stand(s, p), Schrift.kopf, if (b?.distanz == true || b?.streit != null) f.schlecht else f.tinte); if (ps != null) WegPunkte(ps, Modifier.padding(top = 5.dp)) else StufenPunkte(p, Modifier.padding(top = 5.dp)); T(if (partner) Leben.partnerPlan(s).getOrNull(2)?.let { if (it == "Frei") "Heute Abend frei" else "Heute Abend: ${it.removePrefix("Termin: ")}" } ?: "" else lage.text, Schrift.klein, f.tinte2, Modifier.padding(top = 7.dp)) } }
            Spacer(Modifier.height(8.dp))
            if (politik && st == 0) { val a = Netzwerk.NACH_ID.getValue("anfrage"); val h = Netzwerk.hindernis(s, p, a); Knopf("Kontakt aufnehmen", Modifier.fillMaxWidth(), symbol = Sym.Kontakte, aktiv = h == null) { warum = a }; if (h != null) T(h, Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)) else T("Aussicht auf Antwort: ${aussicht(Netzwerk.chance(Netzwerk.zugang(s, p, a)))}", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)) }
            else Knopf("Nachricht schreiben", Modifier.fillMaxWidth(), symbol = Sym.Kontakte) { ui.zu(Ziel.Chat(id)) }
        }
        if (b != null) b.streit?.let { x -> item { Spacer(Modifier.height(14.dp)); Block(innen = 16.dp) { T("Zwischen euch steht ein Streit", Schrift.kopf, f.schlecht); T("„${x.grund}“, seit ${tageHer(s.tag - x.seit)}.", Schrift.klein, f.tinte2, Modifier.padding(top = 4.dp)); Messbalken("Aussicht auf Versöhnung", Bindung.aussicht(s, p, true).toDouble(), Modifier.padding(top = 8.dp), text = aussicht(Bindung.aussicht(s, p, true))); T("Ein Gespräch wirkt stärker als eine Nachricht. Etwas Abstand kann helfen.", Schrift.marke, f.tinte2, Modifier.padding(top = 6.dp)) } } }
        Bindung.faden(p)?.let { x -> item { val h = b!!.faden!!.hilfe; Abschnitt("Was gerade los ist"); Block { Zeile("${p.vor} ${x.titel}", (if (b.faden!!.phase == 0) "Es hat gerade erst angefangen." else "Bald entscheidet sich, wie es ausgeht.") + if (h > 0) " Du hast schon geholfen." else "", vorn = { Icon(Sym.Klemmbrett, f.akzent) }, zeilen = 3) } } }
        if (ps != null) { item { WegBlock(ui, ps, p) }; item { ZeitZuZweit(ui, ps) } }
        val tn = s.termine.filter { it.status == "offen" && id in it.personen && it.tag >= s.tag }.minByOrNull { it.tag }; if (tn != null) item { Abschnitt("Verabredet"); Block { Terminzeile(ui, tn) } }
        if (moeglich.isNotEmpty()) { val (geht, spaeter) = moeglich.partition { Netzwerk.hindernis(s, p, it) == null }; val (zusammen, fuer) = geht.partition { it.treffen }
            for ((titel, l) in listOf((if (politik) "Termine und Treffen" else "Etwas unternehmen") to zusammen, (if (politik) "Im Austausch" else "Füreinander da sein") to fuer)) if (l.isNotEmpty()) item(titel) { Abschnitt(titel); Block { l.forEachIndexed { i, a -> if (i > 0) Linie(50.dp); Zeile(a.titel, listOfNotNull(if (a.id == "helfen") Bindung.faden(p)?.hilfe else a.text, if (Bindung.passt(s, p, a.id) && Bindung.bekanntes(s, p).any { it.startsWith("mag ") }) "passt zu ${p.vor}" else null).joinToString(", "), vorn = { Icon(kontaktSymbol(a), f.akzent) }, wert = if (a.kosten > 0) "${a.kosten.toInt()} €" else null, pfeil = true) { warum = a } } } }
            if (spaeter.isNotEmpty() && st > 0) item { Aufklapp("Später möglich", "${spaeter.size} weitere Schritte") { for (a in spaeter) { T(a.titel, Schrift.zeile, modifier = Modifier.padding(top = 6.dp)); T(Netzwerk.hindernis(s, p, a) ?: "", Schrift.klein, f.tinte2) } } } }
        if (b != null && !partner) { val bed = Netzwerk.bedingungen(s, p); if (bed.isNotEmpty() && !b.distanz && b.streit == null && st > 0) item { Abschnitt("Nächste Stufe: ${if (politik) Netzwerk.STUFEN[st + 1] else Netzwerk.PRIVATSTUFEN[st + 1]}"); Block { bed.forEachIndexed { i, x -> if (i > 0) Linie(50.dp); Zeile(x.text, vorn = { Icon(if (x.erfuellt) Sym.KreisHaken else Sym.Kreis, if (x.erfuellt) f.gut else f.tinte2, 20.dp) }, wert = "${x.ist.coerceAtMost(9999)} von ${x.soll}") } } } }
        if (nah) item { val w = Bindung.bekanntes(s, p); Abschnitt("Was ihr voneinander wisst"); Block(innen = 14.dp) { if (w.isEmpty() && b!!.gemerkt.isEmpty()) T("Noch nicht viel. Mit jedem Treffen lernst du ${p.vor} besser kennen.", Schrift.klein, f.tinte2) else T(if (w.isEmpty()) "Mit jedem Treffen lernst du ${p.vor} besser kennen." else "${p.vor} ist ${w.filter { !it.startsWith("mag ") }.joinToString(" und ").ifBlank { "für Überraschungen gut" }}${w.filter { it.startsWith("mag ") }.let { l -> if (l.isEmpty()) "" else " und mag ${l.joinToString(" und ") { it.removePrefix("mag ") }}" }}.", Schrift.text); b!!.gemerkt.take(3).forEach { T("${p.vor} hat sich gemerkt: „${it.text}“", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)) }; b.vertraulich.lastOrNull { !it.eigen }?.let { T((if (it.stand == "erzaehlt") "Du hast weitererzählt: " else "Im Vertrauen: ") + "${p.vor} ${Bindung.geheimnis(it.art)}.", Schrift.klein, if (it.stand == "erzaehlt") f.schlecht else f.tinte2, Modifier.padding(top = 6.dp)) } } }
        if (b != null) item { Abschnitt("Verhältnis"); Block(innen = 14.dp) { if (ps != null) { Messbalken("Nähe", ps.naehe.toDouble()); Messbalken("Zufriedenheit von ${p.vor}", ps.zufrieden.toDouble()); if (ps.eifersucht > 15) Messbalken("Eifersucht", ps.eifersucht.toDouble(), umgekehrt = true) }; Messbalken("Sympathie", b.sympathie.toDouble()); Messbalken("Vertrauen", b.vertrauen.toDouble()); Messbalken("Respekt", b.respekt.toDouble()); if (politik) { Messbalken("Arbeitsbeziehung", b.arbeit.toDouble()); Messbalken("Politische Übereinstimmung", Netzwerk.einigkeit(s, p).toDouble(), farbe = f.akzent) }; if (b.rivalitaet > 12) Messbalken("Spannungen", b.rivalitaet.toDouble(), umgekehrt = true); if (politik) T("Freundschaft verschafft weder Ämter noch Stimmen.", Schrift.marke, f.tinte2, Modifier.padding(top = 6.dp)) } }
        val v = ((ps?.meilensteine.orEmpty()) + b?.verlauf.orEmpty()).sortedByDescending { it.tag }; if (v.isNotEmpty()) item { Aufklapp("Gemeinsame Geschichte", "${b!!.begegnungen} Begegnungen, zuletzt ${tageHer(s.tag - p.zuletzt)}", v.size < 5) { for (x in v.take(20)) Row(Modifier.padding(vertical = 4.dp)) { T(x.tag.kurz(), Schrift.klein, f.tinte2, Modifier.width(86.dp)); T(x.text, Schrift.klein, modifier = Modifier.weight(1f)) } } }
        val am = s.aemterVon(id); if (am.size > 1) item { Aufklapp("Ämter", "${am.size} Aufgaben") { am.sortedByDescending { it.typ.rang }.forEach { a -> T(s.amtstitel(a), Schrift.zeile, modifier = Modifier.padding(top = 6.dp)); T(if (p.real && a.seit <= s.szenario.start) "zum Spielstart im Amt" else "seit ${a.seit.text()}", Schrift.klein, f.tinte2) } } }
        if (p.real) laufbahn(ui, id)
        if (!p.real && politik) item { Aufklapp("Einschätzung", if (p.ziel.isNotBlank()) "Ziel: ${p.ziel}" else "Strömung und Stärken") { if (pa != null && pa.fluegel.isNotEmpty()) T("Strömung: ${pa.fluegel[p.fluegel.mod(pa.fluegel.size)]}", Schrift.klein, f.tinte2); T("Stärken: ${Attr.entries.sortedByDescending { p.attr[it.ordinal] }.take(3).joinToString { it.titel }}", Schrift.klein, f.tinte2); for (e in p.gedaechtnis.take(6)) T("${e.tag.kurz()}: ${e.text}", Schrift.klein, modifier = Modifier.padding(top = 4.dp)) } }
        if (p.real) item { Spacer(Modifier.height(14.dp)); Hinweis("Reale Person mit öffentlichem Amt oder Mandat. Begegnungen, Verhältnis und Verlauf sind erfunden und sagen nichts über ihr tatsächliches Leben.") }
    }
    warum?.let { a -> KontaktBlatt(ui, p, a) { warum = null } }
}
private val SICHER = setOf("widerspruch", "helfen", "anvertrauen", "geschenk", "anruf", "vorstellen")
/** Erklärt eine Handlung, bevor sie ausgeführt wird: Aussicht, Gründe, Kosten. */
@Composable
fun KontaktBlatt(ui: Ui, p: Person, a: Netzwerk.Kontaktart, onZu: () -> Unit) { val s = ui.s; val fa = Netzwerk.zugang(s, p, a); val sicher = a.id in SICHER || p.beziehung?.streit != null
    Blatt(onZu, a.titel) { T(a.text + ".", farbe = f.tinte2); if (a.id == "runde") T("Mit dabei: ${Bindung.runde(s, p).mapNotNull { s.personen[it]?.vor }.joinToString()}", Schrift.klein, modifier = Modifier.padding(top = 6.dp)); if (a.kosten > 0) T("Kosten: ${a.kosten.toInt()} €", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)); Spacer(Modifier.height(10.dp)); if (a.id == "aussprache" && p.beziehung?.streit != null) Messbalken("Aussicht auf Versöhnung", Bindung.aussicht(s, p, true).toDouble(), text = aussicht(Bindung.aussicht(s, p, true))) else if (!sicher) { Messbalken("Aussicht auf Zusage", Netzwerk.chance(fa).toDouble(), text = aussicht(Netzwerk.chance(fa))); Faktorenliste(fa.sortedByDescending { kotlin.math.abs(it.wert) }.take(6), Modifier.padding(top = 4.dp)) }; Spacer(Modifier.height(14.dp)); Knopf(if (a.treffen) "Einladen" else a.titel, Modifier.fillMaxWidth()) { ui.tu(Befehl.Kontakt(p.id, a.id)); onZu() } } }
fun kontaktSymbol(a: Netzwerk.Kontaktart) = when (a.id) { "projekt" -> Sym.Klemmbrett; "widerspruch" -> Sym.Waage; "aussprache", "helfen" -> Sym.Handschlag; "anruf", "rat", "fachaustausch" -> Sym.Kontakte; "arbeitstermin" -> Sym.Kalender; "vorstellen", "runde", "feier" -> Sym.Person; else -> Sym.Privat }

/** Der Weg einer Beziehung in sieben Abschnitten, mit Wort und Punkten. */
@Composable
fun WegPunkte(ps: Partnerschaft, modifier: Modifier = Modifier) { val i = Leben.WEG.keys.indexOf(ps.stufe); Row(modifier.semantics(mergeDescendants = true) { contentDescription = "Abschnitt ${i + 1} von ${Leben.WEG.size}: ${Leben.standtitel(ps.stufe)}" }, Arrangement.spacedBy(4.dp), Alignment.CenterVertically) { for (n in Leben.WEG.keys.indices) Box(Modifier.size(8.dp).clip(CircleShape).background(if (n <= i) f.akzent else f.linie)) } }
/** Was als Nächstes kommt: entweder wächst es von allein mit der Nähe, oder es braucht ein Gespräch. */
@Composable
fun WegBlock(ui: Ui, ps: Partnerschaft, p: Person) { val s = ui.s; var schritt by remember { mutableStateOf<String?>(null) }; val i = Leben.WEG.keys.indexOf(ps.stufe); val z = Leben.naechsteNaehe(ps); val sch = Leben.moeglicheSchritte(s)
    Abschnitt("Wie es weitergeht")
    if (z != null) Block(innen = 14.dp) { T("Nächster Abschnitt: ${Leben.WEG.values.elementAt(i + 1)}", Schrift.zeile); Messbalken("Nähe", ps.naehe.toDouble(), Modifier.padding(top = 6.dp), text = "${ps.naehe} von $z", soll = z.toDouble()); T("Schreiben, telefonieren und vor allem gemeinsame Zeit bringen euch näher.", Schrift.marke, f.tinte2, Modifier.padding(top = 6.dp)) }
    if (sch.isNotEmpty()) { if (z != null) Spacer(Modifier.height(10.dp)); Block { sch.forEachIndexed { n, x -> val (titel, noetig) = Leben.SCHRITTE.getValue(x); if (n > 0) Linie(); Zeile(titel, if (noetig > 0) (if (ps.naehe * 0.7 + ps.zufrieden * 0.3 - ps.grenze * 2 >= noetig) "Der Moment könnte passen." else "Dafür braucht es mehr Nähe und Zufriedenheit.") else null, pfeil = true) { schritt = x } } } }
    schritt?.let { x -> Bestaetigung(Leben.SCHRITTE.getValue(x).first, if (x == "trennung") "Das beendet eure Beziehung. Gemeinsame Kinder bleiben Teil deines Lebens." else "${p.vor} entscheidet selbst. Ein Nein ist möglich und braucht Zeit.", if (x == "trennung") "Beenden" else "Ansprechen", { schritt = null }) { ui.tu(Befehl.Beziehungsschritt(x)); schritt = null } }
}
@Composable
fun ZeitZuZweit(ui: Ui, ps: Partnerschaft) { val s = ui.s; val frei = Leben.partnerZeit(s, 1) != null; Abschnitt("Zeit zu zweit"); T(if (frei) "Heute habt ihr gemeinsam freie Zeit." else "Heute passt es nicht: Einer von euch ist belegt.", Schrift.klein, f.tinte2, Modifier.padding(bottom = 6.dp))
    Block { Leben.PARTNERAKTIONEN.filter { !it.nurPaar || ps.stufe in Leben.PAARSTUFEN }.forEachIndexed { i, a -> if (i > 0) Linie(); val h = if (ps.naehe < a.abNaehe) "Dafür kennt ihr euch noch nicht gut genug." else if (a.kosten > s.ich.konto) "Dein Konto reicht nicht." else if (Leben.partnerZeit(s, a.slots) == null) "Heute fehlt gemeinsame freie Zeit." else if (s.ich.energie < a.energie) "Dir fehlt heute die Energie." else null; Zeile(a.titel, h ?: "Nähe bis +${a.naehe}", aktiv = h == null, wert = if (a.kosten > 0) "${a.kosten.toInt()} €" else null) { ui.tu(Befehl.MitPartner(a.id)) } } } }
private fun aussicht(c: Int) = when { c >= 75 -> "sehr gut"; c >= 55 -> "gut"; c >= 35 -> "offen"; c >= 18 -> "gering"; else -> "sehr gering" }
