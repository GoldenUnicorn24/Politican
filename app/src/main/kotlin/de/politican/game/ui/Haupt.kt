package de.politican.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

@Composable
fun Bildschirm(ui: Ui, z: Ziel) {
    when (z) {
        is Ziel.Haupt -> Hauptseite(ui, z.tab) { when (z.tab) { 0 -> Ueberblick(ui); 1 -> PolitikTab(ui); 2 -> WeltTab(ui); 3 -> KontakteTab(ui); else -> PrivatTab(ui) } }
        Ziel.Kalender -> KalenderSeite(ui); Ziel.Aktionen -> AktionenSeite(ui); Ziel.Entscheidungen -> EntscheidungenSeite(ui)
        is Ziel.ParteiZ -> ParteiSeite(ui, z.id); Ziel.Gruenden -> GruendenSeite(ui); Ziel.ParteiAufbau -> AufbauSeite(ui); Ziel.Gremien -> GremienSeite(ui)
        is Ziel.PersonZ -> PersonSeite(ui, z.id); is Ziel.Chat -> ChatSeite(ui, z.id)
        is Ziel.Wahl -> WahlSeite(ui, z.id); is Ziel.Wahlabend -> WahlabendSeite(ui, z.id); Ziel.Wahlarchiv -> WahlarchivSeite(ui); Ziel.Umfragen -> UmfragenSeite(ui); Ziel.Kampagne -> KampagneSeite(ui)
        is Ziel.VorlageZ -> VorlageSeite(ui, z.id); is Ziel.GesetzNeu -> GesetzNeuSeite(ui, z.ebene); Ziel.Haushalt -> HaushaltSeite(ui); is Ziel.Koalition -> KoalitionSeite(ui, z.parl); Ziel.Kabinett -> KabinettSeite(ui); is Ziel.ParlamentZ -> ParlamentSeite(ui, z.id)
        is Ziel.Land -> LandSeite(ui, z.iso); is Ziel.Bundesland -> BundeslandSeite(ui, z.id); Ziel.Rathaus -> RathausSeite(ui)
        is Ziel.ArtikelZ -> ArtikelSeite(ui, z.id); Ziel.Medien -> MedienSeite(ui)
        Ziel.PartnerNeu -> PartnerNeuSeite(ui); Ziel.Finanzen -> FinanzenSeite(ui); Ziel.Lebenslauf -> LebenslaufSeite(ui); Ziel.Entwicklung -> EntwicklungSeite(ui); Ziel.Bilanz -> BilanzSeite(ui); Ziel.Wohnen -> WohnenSeite(ui); Ziel.Buero -> BueroSeite(ui); Ziel.Landesetat -> LandesetatSeite(ui); Ziel.Zeitstrahl -> ZeitstrahlSeite(ui)
        else -> Unit
    }
}

@Composable
private fun Einfuehrung(ui: Ui) {
    if (!ui.m.optionen.hilfen || "start" in ui.m.optionen.gesehen) return
    Block(Modifier.padding(bottom = 14.dp), 16.dp) { T("Dein erster Tag", Schrift.titel); Spacer(Modifier.height(6.dp)); for ((v, t) in listOf(Sym.Sonne to "Jeder Tag hat drei Zeitfenster. Arbeit belegt an Werktagen einen Teil davon.", Sym.Blitz to "Tätigkeiten kosten Energie. Schlaf und freie Abende bringen sie zurück.", Sym.Gruppe to "Ämter bekommst du durch Wahlen und Beziehungen, nicht durch Punkte.", Sym.Vor to "Du bestimmst das Tempo. Wichtige Entscheidungen halten die Zeit an.")) Row(Modifier.padding(vertical = 6.dp)) { Icon(v, f.akzent, 20.dp); Spacer(Modifier.width(11.dp)); T(t) }
        Spacer(Modifier.height(8.dp)); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Knopf("Erste Tätigkeit wählen", Modifier.weight(1f)) { ui.m.gesehen("start"); ui.zu(Ziel.Aktionen) }; Knopf("Schließen", art = "ruhig") { ui.m.gesehen("start") } } }
}

fun hintergrund(s: Spielstand): String = when { s.rangstufe() >= 6 -> "kanzleramt"; s.hat(AmtTyp.MINISTER) -> "ministerium"; s.hat(AmtTyp.MP) || s.hat(AmtTyp.MDL) || s.hat(AmtTyp.LANDESMINISTER) -> "landtag_${s.spieler.land}"; s.rangstufe() >= 4 -> "bundestag"; s.rangstufe() == 2 -> "rathaus"; s.rangstufe() == 1 -> "marktplatz"; else -> "altbau" }

/** Eine Hauptsache für heute, darunter nur, was heute zählt. Alles Weitere liegt einen Tipp entfernt. */
@Composable
private fun Hauptsache(ui: Ui) { val s = ui.s; val h = Tagesplan.haupt(s); var thema by remember { mutableStateOf(false) }
    fun los() { when (h.art) { "entscheidung" -> ui.zu(Ziel.Entscheidungen); "termin" -> ui.tu(Befehl.TerminAntwort(h.ref, true)); "aufgabe" -> ui.tu(Befehl.ErledigeAufgabe(h.ref)); "koalition" -> ui.zu(Ziel.Koalition(h.ref)); "partei" -> { politikTab = 0; ui.m.haupt(1) }; "tun" -> if (h.ref in Aktionen.MIT_FELD) thema = true else ui.tu(Befehl.Tun(h.ref)); "aufbau" -> ui.zu(Ziel.ParteiAufbau); "kampagne" -> ui.zu(Ziel.Kampagne); "gremien" -> ui.zu(Ziel.Gremien); "wahl" -> { politikTab = 3; ui.m.haupt(1) }; "tag" -> ui.m.weiter(1); else -> ui.zu(Ziel.Aktionen) } }
    val e = if (h.art == "entscheidung") s.entscheidungen.firstOrNull { it.id == h.ref } else null
    if (e != null) { Abschnitt("Zu entscheiden", if (s.entscheidungen.size > 1) "Alle ${s.entscheidungen.size}" else null, { ui.zu(Ziel.Entscheidungen) }); Entscheidungskarte(ui, e) }
    else Block(Modifier.padding(top = 16.dp), 18.dp) { T("Als Nächstes", Schrift.marke, f.akzent); T(h.titel, Schrift.titel, modifier = Modifier.padding(top = 4.dp)); if (h.text.isNotBlank()) T(h.text, farbe = f.tinte2, modifier = Modifier.padding(top = 4.dp)); Spacer(Modifier.height(14.dp)); Knopf(h.knopf, Modifier.fillMaxWidth()) { los() } }
    if (thema) Auswahlblatt("Welches Thema?", Feld.entries.sortedByDescending { s.themen[it.ordinal] }.map { it.ordinal.toString() to it.titel }, { thema = false }) { ui.tu(Befehl.Tun(h.ref, it)) } }

@Composable
private fun Ueberblick(ui: Ui) { val s = ui.s; val i = s.ich; val stufe = s.rangstufe(); val gross = LocalDensity.current.fontScale > 1.12f
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp)) {
        item { Einfuehrung(ui) }
        item { Box { Kopfbild(hintergrund(s), s.spieler.name, s.titel(ICH), Modifier.clickable { ui.zu(Ziel.Lebenslauf) }, (if (gross || s.spieler.name.length > 24) 200 else 136).dp); Box(Modifier.padding(12.dp)) { Portraet(s.spieler, 52.dp, s.tag) }; s.meinePartei?.let { ParteiMarke(it, 32.dp, Modifier.align(Alignment.TopEnd).padding(12.dp)) } } }
        item { Hauptsache(ui) }
        val h = Tagesplan.haupt(s); val auf = i.buero.aufgaben.sortedBy { it.frist }.filter { it.id != h.ref }; val heute = s.termine.filter { it.status == "offen" && it.tag == s.tag && it.id != h.ref }.sortedBy { it.zeit }; val bald = s.termine.filter { it.status == "offen" && it.tag > s.tag && it.tag - s.tag <= 60 }.sortedBy { it.tag }.take(2)
        val offen = s.entscheidungen.filter { it.id != h.ref && h.art != "entscheidung" }
        if (heute.isNotEmpty() || auf.isNotEmpty() || bald.isNotEmpty() || offen.isNotEmpty()) item { Abschnitt("Heute und demnächst", "Kalender", { ui.zu(Ziel.Kalender) }); Block { var n = 0; @Composable fun linie() { if (n++ > 0) Linie(50.dp) }
            if (offen.isNotEmpty()) { linie(); Zeile(if (offen.size == 1) offen[0].titel else "${offen.size} offene Entscheidungen", "Bis ${offen.minOf { it.frist }.mitWochentag()}", vorn = { Icon(Sym.Frage, f.warn) }, pfeil = true) { ui.zu(Ziel.Entscheidungen) } }
            heute.forEach { linie(); Terminzeile(ui, it) }; auf.take(2).forEach { linie(); AufgabenZeile(ui, it) }; if (auf.size > 2) { linie(); Zeile("${auf.size - 2} weitere ${if (auf.size == 3) "Aufgabe" else "Aufgaben"} im Büro", vorn = { Icon(Sym.Klemmbrett, f.akzent) }, pfeil = true) { ui.zu(Ziel.Buero) } }; bald.forEach { linie(); Terminzeile(ui, it) } } }
        item { Abschnitt("Dein Stand", "Fähigkeiten", { ui.zu(Ziel.Entwicklung) }); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(14.dp)) { Column(Modifier.weight(1f)) { Messbalken("Energie", i.energie.toDouble()); Messbalken("Stress", i.stress.toDouble(), umgekehrt = true) }; Column(Modifier.weight(1f)) { if (s.spieler.partei != null) Messbalken("Ansehen", i.ansehen, farbe = f.akzent) else Messbalken("Zufriedenheit", i.zufrieden.toDouble()); Messbalken("Bekanntheit", i.bekannt, farbe = f.akzent) } } }
        if (stufe >= 5) item { Lage(ui) }
        item { val nw = s.wahltermine.filter { !it.erledigt && (it.ref == "BT" || it.ref.contains(s.spieler.land) || it.art == "EP" || it.ref == s.ich.gemeinde) }.minByOrNull { it.tag }; Abschnitt("Politische Lage", "Umfragen", { ui.zu(Ziel.Umfragen) }); Block { s.umfragen.firstOrNull { it.ebene == "BT" }?.let { u -> Column(Modifier.padding(14.dp)) { Umfragebalken(ui, u) } }; if (nw != null) { Linie(); Zeile(nw.titel, nw.tag.text(), vorn = { Icon(Sym.Urne, f.akzent) }, wert = tageText(nw.tag - s.tag)) { politikTab = 3; ui.m.haupt(1) } }
            val n = s.news.filter { it.prio >= 2 && s.tag - it.tag < 40 }.sortedWith(compareByDescending<Artikel> { it.tag / 5 }.thenByDescending { it.prio }).take(2); n.forEach { Linie(); ArtikelZeile(ui, it) }; if (s.news.isNotEmpty()) { Linie(); Zeile("Alle Nachrichten", vorn = { Icon(Sym.Zeitung, f.akzent) }, pfeil = true) { ui.zu(Ziel.Medien) } } } }
    }
}
fun tageText(t: Int) = when { t <= 0 -> "heute"; t == 1 -> "morgen"; t < 60 -> "in $t Tagen"; t < 700 -> "in ${t / 30} Monaten"; else -> "in ${t / 365} Jahren" }

@Composable
private fun Lage(ui: Ui) { val s = ui.s; val w = s.wirtschaft; val r = s.regierungen.getValue("BT"); Abschnitt("Lage im Bund", "Regierung", { ui.m.haupt(1); politikTab = 2 }); Block(innen = 16.dp) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) { Kennzahl("Zustimmung", "${r.zustimmung.toInt()} %", Modifier.weight(1f)); Kennzahl("Wachstum", "${w.wachstum.zahl()} %", Modifier.weight(1f)); Kennzahl("Haushalt", "${w.haushalt.saldo.zahl(0)} Mrd.", Modifier.weight(1f)) }; if (r.parteien.size > 1) { Spacer(Modifier.height(8.dp)); for (p in r.parteien) Messbalken("Vertrauen ${s.parteien[p]?.kurz}", (r.vertrauen[p] ?: 60).toDouble()) } } }

@Composable
fun Umfragebalken(ui: Ui, u: Umfrage) { val s = ui.s; val l = u.werte.entries.filter { it.value >= 1.5 || it.key == s.spieler.partei }.sortedByDescending { it.value }; Row(Modifier.fillMaxWidth().height(20.dp).clip(RundKlein), Arrangement.spacedBy(1.5.dp)) { for ((p, v) in l) Box(Modifier.weight(v.toFloat().coerceAtLeast(0.5f)).fillMaxHeight().background(parteifarbe(s.parteien[p]?.farbe ?: 0xFF888888))) }; Spacer(Modifier.height(10.dp)); Chips { for ((p, v) in l) Legende("${s.parteien[p]?.kurz} ${v.zahl()}", parteifarbe(s.parteien[p]?.farbe ?: 0xFF888888)) }; T(if (u.n == 0) "${u.institut} vor dem ${u.tag.kurz()}. Belegter Ausgangswert." else "${u.institut}, ${u.tag.kurz()}, ${u.n.punkt()} Befragte, Toleranz etwa ±${(260 / kotlin.math.sqrt(u.n.toDouble())).coerceAtMost(3.5).zahl()} Punkte. Simuliert.", Schrift.marke, f.tinte2, Modifier.padding(top = 9.dp)) }

// ------------------------------------------------------------------- Entscheidungen
@Composable
fun Entscheidungskarte(ui: Ui, d: Entscheidung) { val s = ui.s; val p = d.person?.let { s.personen[it] }
    Block { if (d.bild.isNotEmpty()) Box { AssetBild("img/${d.bild}.webp", Modifier.fillMaxWidth().height(112.dp)) }
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { if (p != null) { Portraet(p, 42.dp, s.tag, farbe = p.partei?.let { s.parteien[it]?.farbe }); Spacer(Modifier.width(12.dp)) }; T(d.titel, Schrift.titel, modifier = Modifier.weight(1f)) }
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) { if (d.wichtig) { Icon(Sym.Uhr, f.warn, 14.dp); Spacer(Modifier.width(4.dp)) }; T(if (d.frist <= s.tag) "Heute entscheiden" else "Zeit bis ${d.frist.kurz()}", Schrift.marke, if (d.wichtig) f.warn else f.tinte2) }
            T(d.text, modifier = Modifier.padding(top = 8.dp)); Spacer(Modifier.height(12.dp))
            if (d.art == "koalition") { Knopf("Verhandlungen öffnen", Modifier.fillMaxWidth()) { ui.zu(Ziel.Koalition(d.ref)) }; Spacer(Modifier.height(8.dp)); Knopf("In die Opposition gehen", Modifier.fillMaxWidth(), "ruhig") { ui.tu(Befehl.Entscheide(d.id, 1)) } }
            else if (d.art == "haushalt") { Knopf("Einzelpläne ansehen und verteilen", Modifier.fillMaxWidth()) { ui.zu(Ziel.Haushalt) }; Spacer(Modifier.height(8.dp)); Knopf("Vorschlag des Hauses einbringen", Modifier.fillMaxWidth(), "ruhig") { ui.tu(Befehl.Entscheide(d.id, 0)) } }
            else d.optionen.forEachIndexed { i, o -> val c = Story.erfolgschance(s, o); Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RundKlein).background(f.flaeche2.copy(alpha = 0.7f)).clickable { ui.tu(Befehl.Entscheide(d.id, i)) }.padding(horizontal = 14.dp, vertical = 12.dp)) { Row { T(o.text, Schrift.zeile, modifier = Modifier.weight(1f)); if (c != null) T(modifier = Modifier.padding(start = 10.dp), text = if (c >= 70) "gute Chancen" else if (c >= 42) "offen" else "riskant", stil = Schrift.marke, farbe = if (c >= 70) f.gut else if (c >= 42) f.warn else f.schlecht) }; if (o.hinweis.isNotBlank()) T(o.hinweis, Schrift.marke, f.tinte2, Modifier.padding(top = 3.dp)) } }
            if (d.art == "abstimmung") Knopf("Vorlage ansehen", Modifier.fillMaxWidth(), "text") { ui.zu(Ziel.VorlageZ(d.ref)) }
            if ((s.ich.stab.isNotEmpty() || s.rangstufe() >= 3) && d.art !in setOf("koalition", "minister", "elternzeit", "landesminister", "btpraesident", "fraktionsamt")) Knopf("Ans Team delegieren", Modifier.fillMaxWidth(), "text") { ui.tu(Befehl.Delegiere(d.id)) }
        } }
}
@Composable
private fun EntscheidungenSeite(ui: Ui) = Seite(ui.m, "Offene Entscheidungen") { val l = ui.s.entscheidungen.sortedWith(compareByDescending<Entscheidung> { it.wichtig }.thenBy { it.frist }); if (l.isEmpty()) item { Leer(Sym.KreisHaken, "Alles entschieden", "Neue Fragen kommen von selbst.") }; items(l.size, { l[it].id }) { Entscheidungskarte(ui, l[it]); Spacer(Modifier.height(14.dp)) } }

// ------------------------------------------------------------------- Kalender
@Composable
fun Terminzeile(ui: Ui, t: Termin) { var auf by remember { mutableStateOf(false) }; val s = ui.s
    Zeile(t.titel, listOf(if (t.tag == s.tag) Zeit.entries[t.zeit].titel else "${t.tag.mitWochentag()}, ${Zeit.entries[t.zeit].titel}", t.ort).filter { it.isNotBlank() }.joinToString(" · "), vorn = { Icon(if (t.privat) Sym.Privat else if (t.art in setOf("parteiwahl", "aufstellung")) Sym.Urne else Sym.Kalender, if (t.privat) f.schlecht else f.akzent) }, hinten = if (t.tag == s.tag && t.status == "offen") ({ Knopf("Hingehen", art = "ruhig") { ui.tu(Befehl.TerminAntwort(t.id, true)) } }) else null) { auf = true }
    if (auf) Blatt({ auf = false }, t.titel) { T("${t.tag.mitWochentag()}, ${Zeit.entries[t.zeit].titel}" + if (t.ort.isNotBlank()) "\n${t.ort}" else "", farbe = f.tinte2); val kon = s.termine.filter { it.id != t.id && it.status == "offen" && it.tag == t.tag && it.zeit == t.zeit }; if (kon.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Hinweis("Überschneidung mit „${kon[0].titel}“. Du kannst nur an einem Ort sein.", Sym.Warnung, f.warn) }; if (t.serie > 0) T("Alle ${t.serie} Tage", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)); if (t.vorbereitung > 0) T("Vorbereitung: ${t.vorbereitung} von 6", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)); Spacer(Modifier.height(10.dp)); if (t.personen.isNotEmpty()) Block { t.personen.mapNotNull { s.personen[it] }.forEach { p -> PersonZeile(ui, p) { auf = false; ui.zu(Ziel.PersonZ(p.id)) } } }
        Spacer(Modifier.height(12.dp)); if (t.tag == s.tag) { Knopf("Wahrnehmen", Modifier.fillMaxWidth()) { ui.tu(Befehl.TerminAntwort(t.id, true)); auf = false }; Spacer(Modifier.height(8.dp)) }; Knopf("Vorbereiten", Modifier.fillMaxWidth(), "ruhig", Sym.Stift) { ui.tu(Befehl.TerminVorbereiten(t.id)) }; if (!t.pflicht) { Spacer(Modifier.height(8.dp)); Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Knopf("Verschieben", Modifier.weight(1f), "ruhig") { ui.tu(Befehl.TerminVerschieben(t.id)); auf = false }; Knopf("Absagen", Modifier.weight(1f), "gefahr") { ui.tu(Befehl.TerminAntwort(t.id, false)); auf = false } } } }
}
@Composable
private fun KalenderSeite(ui: Ui) { val s = ui.s; var monat by rememberSaveable { mutableIntStateOf(0) }; var wahl by rememberSaveable { mutableIntStateOf(s.tag) }; var neu by remember { mutableStateOf(false) }
    val erster = tag(s.tag.datum.year, s.tag.datum.monthValue, 1).plusMonate(monat); val laenge = erster.datum.lengthOfMonth()
    Seite(ui.m, "Kalender", aktionen = { SymbolKnopf(Sym.Plus, "Termin eintragen", farbe = f.akzent) { neu = true } }) {
        item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.Links, "Voriger Monat") { monat-- }; T("${erster.monatsname()} ${erster.datum.year}", Schrift.kopf, modifier = Modifier.weight(1f), mitte = true); SymbolKnopf(Sym.Rechts, "Nächster Monat") { monat++ } }
            Row { for (x in listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")) T(x, Schrift.marke, f.tinte2, Modifier.weight(1f), mitte = true) }
            for (w in 0..5) { val ab = erster - erster.wochentag + w * 7; if (ab >= erster + laenge) break; Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) { for (d in 0..6) { val t = ab + d; val drin = t in erster until erster + laenge; val te = s.termine.filter { it.tag == t && it.status != "abgesagt" }; val wa = s.wahltermine.any { it.tag == t && !it.erledigt }; Column(Modifier.weight(1f).padding(1.dp).clip(RundKlein).background(if (t == wahl) f.akzent else if (t == s.tag) f.akzentFlaeche else f.papier).clickable { wahl = t }.heightIn(min = 46.dp).padding(top = 6.dp).semantics { contentDescription = "${t.text()}, ${te.size} Termine" }, horizontalAlignment = Alignment.CenterHorizontally) { val c = if (t == wahl) f.aufAkzent else if (drin) f.tinte else f.tinte2.copy(alpha = 0.45f); T("${t.datum.dayOfMonth}", Schrift.zahlKlein, c); Row(Modifier.padding(top = 3.dp), Arrangement.spacedBy(3.dp)) { if (te.any { !it.privat }) Box(Modifier.size(5.dp).clip(CircleShape).background(if (t == wahl) c else f.akzent)); if (te.any { it.privat }) Box(Modifier.size(5.dp).clip(CircleShape).background(if (t == wahl) c else f.schlecht)); if (wa) Box(Modifier.size(5.dp).clip(CircleShape).background(if (t == wahl) c else f.warn)) } } } } } 
            Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(14.dp)) { Legende("Politik", f.akzent); Legende("Privat", f.schlecht); Legende("Wahl", f.warn) } }
        item { Abschnitt(wahl.mitWochentag()); val l = s.termine.filter { it.tag == wahl && it.status != "abgesagt" }.sortedBy { it.zeit }; val w = s.wahltermine.filter { it.tag == wahl }; Block { if (l.isEmpty() && w.isEmpty()) Zeile("Nichts eingetragen", wahl.feiertag() ?: if (wahl.arbeitstag && s.ich.arbeitszeit > 0) "Arbeit am ${if (s.ich.arbeitszeit == 2) "Vor- und Nachmittag" else "Vormittag"}" else "Freier Tag"); w.forEach { Zeile(it.titel, "Wahltag", vorn = { Icon(Sym.Urne, f.warn) }) }; l.forEach { Terminzeile(ui, it) } } }
        val fr = buildList { s.kandidaturen.filter { it.status == "angemeldet" }.forEach { add(it.entscheidung to "Entscheidung über deine Bewerbung") }; s.vorlagen.filter { it.ich && !it.stufe.beendet }.forEach { add(it.naechste to "${it.stufe.titel}: ${it.titel}") }; s.meinePartei?.let { if (it.naechsterParteitag > s.tag) add(it.naechsterParteitag to "Bundesparteitag ${it.kurz}") }; s.wahltermine.filter { !it.erledigt && it.tag - s.tag < 420 }.take(5).forEach { add(it.tag to it.titel) } }.sortedBy { it.first }
        if (fr.isNotEmpty()) item { Abschnitt("Fristen und Wahltage"); Block { fr.take(9).forEachIndexed { i, (t, n) -> if (i > 0) Linie(); Zeile(n, t.mitWochentag(), wert = tageText(t - s.tag)) } } }
    }
    if (neu) Blatt({ neu = false }, "Termin eintragen") { var n by remember { mutableStateOf("") }; var z by remember { mutableIntStateOf(2) }; var pr by remember { mutableStateOf(true) }; val t = wahl.coerceAtLeast(s.tag); T(t.mitWochentag(), farbe = f.tinte2); Spacer(Modifier.height(10.dp)); Eingabe(n, { n = it }, "Titel"); Spacer(Modifier.height(12.dp)); Chips { for (x in Zeit.entries) Chip(x.titel, z == x.ordinal) { z = x.ordinal } }; Spacer(Modifier.height(10.dp)); Chips { Chip("Privat", pr) { pr = true }; Chip("Politisch", !pr) { pr = false } }; Spacer(Modifier.height(16.dp)); Knopf("Eintragen", Modifier.fillMaxWidth(), aktiv = n.isNotBlank()) { ui.tu(Befehl.TerminAnlegen(n, t, z, pr)); neu = false } }
}

// ------------------------------------------------------------------- Tätigkeiten
@Composable
private fun AktionenSeite(ui: Ui) { val s = ui.s; var gruppe by rememberSaveable { mutableStateOf("") }; var wahl by remember { mutableStateOf<Taetigkeit?>(null) }
    val sicht = Aktionen.LISTE.filter { t -> when (t.gruppe) { "Parteiaufbau" -> s.meinePartei?.eigene == true; "Wahlkampf" -> s.kampagne != null; "Mandat" -> s.aemterVon(ICH).any { it.typ.art in setOf("mandat", "regierung") }; "Regierung" -> s.rangstufe() >= 3 || s.hat(AmtTyp.BUERGERMEISTER); else -> true } && (t.id != "kinder" || s.ich.kinder.isNotEmpty()) }
    val gr = sicht.map { it.gruppe }.distinct()
    Seite(ui.m, "Was machst du heute?", "${Aktionen.frei(s)} von 3 Zeitfenstern frei · Energie ${s.ich.energie}") {
        if (s.tag.arbeitstag && s.ich.arbeitszeit > 0 && s.ich.belegt and 1 == 1) item { Block { Zeile("Heute freinehmen", "Macht die Arbeitszeit von heute frei", vorn = { Icon(Sym.Sonne, f.warn) }) { ui.tu(Befehl.FreierTag) } }; Spacer(Modifier.height(10.dp)) }
        if (gr.size > 2) item { Chips(Modifier.padding(bottom = 4.dp)) { Chip("Alle", gruppe.isEmpty()) { gruppe = "" }; for (g in gr) Chip(g, gruppe == g) { gruppe = g } } }
        for (g in gr.filter { gruppe.isEmpty() || it == gruppe }) item(g) { Abschnitt(g); Block { sicht.filter { it.gruppe == g }.forEachIndexed { i, t -> val h = Aktionen.hindernis(s, t); if (i > 0) Linie(); Zeile(t.titel, if (h != null) h else "${t.text}\n${t.wirkung}", aktiv = h == null, hinten = { Column(horizontalAlignment = Alignment.End) { Row { repeat(t.slots) { Box(Modifier.padding(start = 3.dp).size(9.dp, 13.dp).clip(RundKlein).background(if (h == null) f.akzent else f.tinte2.copy(alpha = 0.5f))) } }; T((if (t.energie > 0) "−${t.energie}" else "+${-t.energie}") + (if (t.kosten > 0) " · ${t.kosten.toInt()} €" else ""), Schrift.marke, f.tinte2, Modifier.padding(top = 3.dp)); if (Aktionen.wiederholung(s, t.id) < 0.6) T("lässt nach", Schrift.marke, f.warn) } }) { if (h != null) ui.m.melde(h, false) else if (t.id in Aktionen.MIT_FELD || t.id in Aktionen.MIT_LAND || t.id in Aktionen.MIT_ATTR) wahl = t else ui.tu(Befehl.Tun(t.id)) } } } }
        item { Spacer(Modifier.height(14.dp)); Hinweis("Striche zeigen die benötigten Zeitfenster, die Zahl darunter die Energie. Mehrfach dieselbe Tätigkeit in einer Woche wirkt schwächer.") }
    }
    wahl?.let { t -> val w = when (t.id) { in Aktionen.MIT_FELD -> Feld.entries.sortedByDescending { s.themen[it.ordinal] }.map { it.ordinal.toString() to it.titel }; in Aktionen.MIT_ATTR -> Attr.entries.map { it.ordinal.toString() to "${it.titel} (${s.spieler.attr[it.ordinal]})" }; else -> (if (t.id == "unterschriften" && s.wahltermine.any { it.art == "KO" && !it.erledigt }) listOf("KO" to "Kommunalwahl ${s.gemeinden[s.ich.gemeinde]?.name} (${s.meinePartei?.unterschriften?.get("KO") ?: 0} von 100)") else emptyList()) + Waehler.laender.sortedBy { if (it == s.spieler.land) "" else landname(it) }.map { l -> l to landname(l) + (if (t.id == "unterschriften") (if (l in (s.meinePartei?.zugelassen ?: emptySet<String>())) " · zugelassen" else " · ${s.meinePartei?.unterschriften?.get(l) ?: 0} von ${Parteiwesen.unterschriftenbedarf(s, l)}") else " · Organisation ${s.meinePartei?.orga?.get(l) ?: 0}") } }; Auswahlblatt(if (t.id in Aktionen.MIT_FELD) "Welches Thema?" else if (t.id in Aktionen.MIT_ATTR) "Welche Fähigkeit?" else "Wo?", w, { wahl = null }) { ui.tu(Befehl.Tun(t.id, it)) } }
}
