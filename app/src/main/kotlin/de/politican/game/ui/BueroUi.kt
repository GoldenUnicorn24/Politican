package de.politican.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

// ------------------------------------------------------------------- Büro
@Composable
fun AufgabenZeile(ui: Ui, a: Aufgabe) { var auf by remember { mutableStateOf(false) }; val s = ui.s; val art = Arbeitsplatz.NACH_ID.getValue(a.art); val team = a.delegiertBis > 0
    Zeile(a.titel, if (team) "Beim Team, fertig am ${a.delegiertBis.kurz()}" else "${art.titel} · ${if (a.frist <= s.tag) "heute fällig" else "bis ${a.frist.mitWochentag()}"}", vorn = { Icon(if (team) Sym.Team else Sym.Klemmbrett, if (!team && a.frist - s.tag <= 1) f.warn else f.akzent) }, pfeil = true) { auf = true }
    if (auf) Blatt({ auf = false }, a.titel) { T(a.text, farbe = f.tinte2); Spacer(Modifier.height(12.dp)); Block { Zeile("Wirkung", art.wirkung); Linie(); Zeile("Aufwand", "Ein Zeitfenster, ${art.energie} Energie"); Linie(); Zeile("Frist", a.frist.mitWochentag()) }; Spacer(Modifier.height(14.dp))
        if (team) Hinweis("Dein Team arbeitet daran.", Sym.Team) else { Knopf("Selbst erledigen", Modifier.fillMaxWidth()) { ui.tu(Befehl.ErledigeAufgabe(a.id)); auf = false }; Spacer(Modifier.height(8.dp)); Knopf("Ans Team geben, halbe Wirkung", Modifier.fillMaxWidth(), "ruhig", Sym.Team) { ui.tu(Befehl.DelegiereAufgabe(a.id)); auf = false } } } }

@Composable
fun BueroSeite(ui: Ui) { val s = ui.s; val b = s.ich.buero; var aus by remember { mutableStateOf(false) }; val team = s.ich.stab.mapNotNull { s.personen[it] }
    Seite(ui.m, "Dein Büro", s.titel(ICH)) {
        item { Abschnitt("Aufgaben"); Block { if (b.aufgaben.isEmpty()) Zeile("Nichts offen", if (s.rangstufe() == 0) "Aufgaben kommen mit einer Parteimitgliedschaft oder einem Amt." else "Neue Aufgaben kommen montags.", vorn = { Icon(Sym.KreisHaken, f.gut) }); b.aufgaben.sortedBy { it.frist }.forEachIndexed { i, a -> if (i > 0) Linie(50.dp); AufgabenZeile(ui, a) } }
            if (b.erledigt + b.delegiert + b.verpasst > 0) T("Bisher ${b.erledigt} selbst erledigt, ${b.delegiert} vom Team, ${b.verpasst} liegen geblieben.", Schrift.klein, f.tinte2, Modifier.padding(6.dp)) }
        if (s.hat(AmtTyp.MDB)) item { Abschnitt("Bundestag"); Block { Zeile(if (Netzwerk.sitzungswoche(s.tag)) "Sitzungswoche" else "Wahlkreiswoche", if (Netzwerk.sitzungswoche(s.tag)) "Fraktion, Ausschuss und Plenum in Berlin" else "Zeit für Termine vor Ort", vorn = { Icon(Sym.Kalender, f.akzent) }); Linie(50.dp); Zeile("Ausschuss", b.ausschuss.ifBlank { null }?.let { Parlamente.AUSSCHUESSE[it] } ?: "Noch keiner gewählt", vorn = { Icon(Sym.Gruppe, f.akzent) }, pfeil = true) { aus = true } } }
        if (s.rangstufe() >= 2) item { Abschnitt("Vor Ort"); Block(innen = 14.dp) { Messbalken("Verankerung im Wahlkreis", b.verankerung); T("Wirkt bei Direktwahlen. Bürgeranliegen und Wahlkreistermine stärken sie.", Schrift.klein, f.tinte2) } }
        item { Abschnitt("Team", if (s.rangstufe() >= 3) "Einstellen" else null, { ui.tu(Befehl.StabErweitern) }); Block { if (team.isEmpty()) Zeile("Noch kein Team", "Mitarbeitende kommen mit einem Landtags- oder Bundestagsmandat."); team.forEachIndexed { i, p -> if (i > 0) Linie(74.dp); PersonZeile(ui, p, p.berufText) } } 
            if (team.isNotEmpty()) { Spacer(Modifier.height(10.dp)); Block { Schalter("Aufgaben automatisch delegieren", "aufgaben" in s.ich.delegation, "Das Team bearbeitet, was es schafft. Die Wirkung ist halb so groß.") { ui.tu(Befehl.Delegation("aufgaben", it), still = true) } } } }
    }
    if (aus) Auswahlblatt("In welchen Ausschuss?", Arbeitsplatz.AUSSCHUSS_FELD.keys.map { it to (Parlamente.AUSSCHUESSE[it] ?: it) }.sortedBy { it.second }, { aus = false }) { ui.tu(Befehl.WaehleAusschuss(it)) }
}

// ------------------------------------------------------------------- Parteitag
@Composable
fun ParteitagBlock(ui: Ui) { val s = ui.s; val p = s.meinePartei ?: return; if (s.ich.parteistatus != "mitglied" || !p.aktiv || p.naechsterParteitag <= s.tag) return; var feld by remember { mutableStateOf<Feld?>(null) }; var wahl by remember { mutableStateOf(false) }; val offen = Arbeitsplatz.antragOffen(s)
    Abschnitt("Parteitag"); Block { Zeile("Bundesparteitag ${p.kurz}", p.naechsterParteitag.text(), vorn = { Icon(Sym.Gruppe, f.akzent) }, wert = tageText(p.naechsterParteitag - s.tag)); Linie(50.dp)
        if (offen != null) Zeile("Dein Antrag: ${Feld.entries[offen.first].titel}", "Kurs: ${if (offen.second < 0) Feld.entries[offen.first].links else Feld.entries[offen.first].rechts}. Entschieden wird geheim.", vorn = { Icon(Sym.Stift, f.akzent) }) else Zeile("Antrag stellen", "Verändere das Programm, wenn die Delegierten mitgehen", vorn = { Icon(Sym.Stift, f.akzent) }, pfeil = true) { wahl = true } }
    if (wahl) Auswahlblatt("Zu welchem Thema?", Feld.entries.map { it.ordinal.toString() to it.titel }, { wahl = false }) { feld = Feld.entries[it.toInt()] }
    feld?.let { x -> Blatt({ feld = null }, x.titel) { Positionslinie(x, p.pos[x.ordinal], parteifarbe(p.farbe), s.spieler.pos[x.ordinal]); Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { Legende(p.kurz, parteifarbe(p.farbe)); Legende("Ring: du", f.tinte) }; Spacer(Modifier.height(14.dp)); T("In welche Richtung soll sich das Programm bewegen?", farbe = f.tinte2); Spacer(Modifier.height(10.dp)); Knopf("Mehr „${x.links}“", Modifier.fillMaxWidth(), "ruhig") { ui.tu(Befehl.Parteitagsantrag(x.ordinal, -1)); feld = null }; Spacer(Modifier.height(8.dp)); Knopf("Mehr „${x.rechts}“", Modifier.fillMaxWidth(), "ruhig") { ui.tu(Befehl.Parteitagsantrag(x.ordinal, 1)); feld = null } } }
}

// ------------------------------------------------------------------- Landeshaushalt
@Composable
fun LandesetatSeite(ui: Ui) { val s = ui.s; val l = s.laender.getValue(s.spieler.land); val darf = s.darf(Recht.HAUSHALT_LAND); val jahr = s.tag.datum.year; val fertig = l.etatJahr == jahr; val vol = Arbeitsplatz.etatVolumen(l); val rahmen = Arbeitsplatz.etatRahmen(l)
    val w = remember { mutableStateMapOf<String, Int>().apply { Arbeitsplatz.LANDESETAT.keys.forEach { put(it, (((l.etat[it] ?: 1.0) * 100).toInt())) } } }; val mehr = Arbeitsplatz.LANDESETAT.entries.sumOf { (k, a) -> a * ((w[k] ?: 100) / 100.0 - 1) } * vol; val frei = darf && !fertig
    Seite(ui.m, "Landeshaushalt $jahr", l.name, fuss = if (frei) ({ Knopf(if (mehr > rahmen) "Kreditrahmen überschritten" else "Dem Landtag vorlegen", Modifier.fillMaxWidth(), aktiv = mehr <= rahmen) { ui.tu(Befehl.Landeshaushalt(w.mapValues { it.value / 100.0 })) } }) else null) {
        item { Block(innen = 16.dp) { Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Kennzahl("Volumen", "${(vol + mehr).zahl()} Mrd. €", Modifier.weight(1f)); Kennzahl(if (mehr >= 0) "Neue Kredite" else "Einsparung", "${kotlin.math.abs(mehr).zahl(2)} Mrd. €", Modifier.weight(1f), "Rahmen ${rahmen.zahl(2)}", if (mehr > rahmen) f.schlecht else f.tinte2) }; T("Volumen und Verteilung sind Modellwerte. Das Land hat eine eigene Kasse, getrennt von Bund, Partei und deinem Konto.", Schrift.klein, f.tinte2, Modifier.padding(top = 8.dp)) } }
        if (!frei) item { Spacer(Modifier.height(12.dp)); Hinweis(if (fertig) "Der Haushalt $jahr ist beschlossen. Der nächste folgt im neuen Jahr." else Recht.HAUSHALT_LAND.begruendung, Sym.Schloss) }
        item { Abschnitt("Verteilung"); Block(innen = 14.dp) { for ((k, a) in Arbeitsplatz.LANDESETAT) { val x = w[k] ?: 100; val betrag = a * vol * x / 100; if (frei) Regler(Ind.valueOf(k).titel, x, { w[k] = it }, von = 80, bis = 120, text = "${betrag.zahl()} Mrd. €  ${(x - 100).let { if (it > 0) "+$it" else if (it < 0) "−${-it}" else "±0" }} %") else Messbalken(Ind.valueOf(k).titel, betrag, max = vol * 0.45, text = "${betrag.zahl()} Mrd. €", farbe = f.akzent) } } }
        item { Abschnitt("Heutige Lage"); Block(innen = 14.dp) { for (k in Arbeitsplatz.LANDESETAT.keys) Messbalken(Ind.valueOf(k).titel, l.ind.getValue(k), soll = s.laender.values.map { it.ind.getValue(k) }.average()) }; T("Der Strich zeigt den Durchschnitt aller Länder.", Schrift.marke, f.tinte2, Modifier.padding(6.dp)) }
    } }

// ------------------------------------------------------------------- Zeitstrahl
@Composable
fun ZeitstrahlSeite(ui: Ui) { val s = ui.s; var k by rememberSaveable { mutableIntStateOf(0) }
    val filter = listOf("Wichtiges" to setOf("Amt", "Wahl", "Partei", "Gesetz", "Regierung", "Kontakt", "Leben", "Beruf", "Bilanz", "Land"), "Ämter" to setOf("Amt", "Karriere", "Wahl"), "Politik" to setOf("Gesetz", "Partei", "Regierung", "Land"), "Menschen" to setOf("Kontakt", "Privat", "Leben"), "Bilanzen" to setOf("Bilanz"), "Alles" to null)
    val alle = remember(ui.rev, k) { val x = filter[k].second; (s.ich.werdegang + s.chronik.filter { c -> s.ich.werdegang.none { it.tag == c.tag && it.titel == c.titel } && c.art !in setOf("Karriere", "Büro", "Entwicklung") }).filter { x == null && it.art !in setOf("Tagebuch") || x != null && it.art in x }.sortedByDescending { it.tag }.take(240).groupBy { it.tag.datum.year } }
    Seite(ui.m, "Zeitstrahl", "Seit ${s.szenario.start.text()} simuliert") {
        item { ChipReihe(Modifier.padding(bottom = 4.dp)) { filter.forEachIndexed { i, x -> Chip(x.first, k == i) { k = i } } } }
        if (alle.isEmpty()) item { Leer(Sym.Uhr, "Noch keine Einträge", "Was du erlebst und entscheidest, erscheint hier.") }
        for ((j, l) in alle) { item("j$j") { Abschnitt("$j") }; item("b$j") { Block(innen = 14.dp) { l.forEachIndexed { i, c -> Row(Modifier.fillMaxWidth()) { Column(Modifier.width(20.dp).padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(9.dp).clip(CircleShape).background(when (c.art) { "Amt", "Wahl" -> f.akzent; "Gesetz", "Regierung", "Land", "Bilanz" -> f.warn; "Privat", "Leben", "Kontakt" -> f.schlecht; else -> f.tinte2 })) }; Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f).padding(bottom = if (i == l.lastIndex) 2.dp else 14.dp)) { T(c.titel, Schrift.zeile); T("${c.art} · ${c.tag.datum.dayOfMonth}. ${c.tag.monatsname()}" + if (c.text.isNotBlank()) "\n${c.text}" else "", Schrift.klein, f.tinte2) } } } } } }
    } }

// ------------------------------------------------------------------- Datenstand
@Composable
fun DatenstandSeite(m: Modell, spiel: Spielstand?) { val lage = spiel?.let { Daten.lage(it.szenario.datensatz) } ?: Daten.lagen.first(); var wahl by rememberSaveable { mutableIntStateOf(lage.id) }; val l = Daten.lage(wahl); var gruppe by rememberSaveable { mutableIntStateOf(0) }
    Seite(m, "Daten und Modell", if (spiel != null) "Deine Laufbahn beruht auf dem Stand ${lage.stichtag.kurz()}" else "Was im Spiel belegt ist und was nicht") {
        item { Block(innen = 16.dp) { T("Bis zum Startdatum: belegte Daten. Danach: erfundene Alternativgeschichte, keine Prognose.", Schrift.zeile); T("Ein laufender Spielstand behält seine Ausgangslage. Neue Daten gelten nur für neue Laufbahnen.", Schrift.klein, f.tinte2, Modifier.padding(top = 6.dp)) }; Spacer(Modifier.height(12.dp)); ChipReihe { for (x in Daten.lagen) Chip(x.stichtag.kurz(), wahl == x.id) { wahl = x.id } } }
        item { val a = Daten.aemterAm(l.stichtag); Abschnitt(l.titel); Block { listOf("Abgeordnete im Katalog" to "${Daten.mandate.count { it.gilt(l.stichtag) }}", "Belegte Ämter" to "${a.size}", "Landesministerien" to "${a.count { it.funktion.startsWith("LANDESMINISTER") }}", "Oberbürgermeisterinnen und Oberbürgermeister" to "${a.count { it.funktion.startsWith("BUERGERMEISTER") }}", "Wahlkreisergebnisse" to if (l.id >= 202505) "Wahl 2025, endgültig" else "Wahl 2021, umgerechnet").forEachIndexed { i, (n, v) -> if (i > 0) Linie(); Zeile(n, wert = v) } }; if (a.none { it.funktion.startsWith("LANDESMINISTER") }) T("Landesministerien sind für diesen Stichtag nicht belegt und mit erfundenen Personen besetzt.", Schrift.klein, f.tinte2, Modifier.padding(6.dp)) }
        item { Abschnitt("Kennzahlen"); ChipReihe(Modifier.padding(bottom = 8.dp)) { listOf("Wirtschaft", "Bundeshaushalt", "Bundeswehr").forEachIndexed { i, x -> Chip(x, gruppe == i) { gruppe = i } } }
            val k = Daten.kennzahlen.values.filter { l.id in it.werte && when (gruppe) { 1 -> it.id.startsWith("haushalt:"); 2 -> it.id.startsWith("personal:") || it.id == "sondervermoegen"; else -> ":" !in it.id && it.id !in setOf("sondervermoegen", "ausnahme") } }
            Block { k.forEachIndexed { i, x -> if (i > 0) Linie(); Zeile(NAMEN[x.id] ?: (if (x.id.startsWith("haushalt:")) ressorts(l.id)[x.id.drop(9)] else Wehrwesen.ZWEIGE[x.id.drop(9)]) ?: x.id.substringAfter(":").replaceFirstChar { it.uppercase() }, "${x.einheit} · ${x.einordnung}", wert = x.werte.getValue(l.id).let { v -> if (kotlin.math.abs(v) >= 1000) v.toInt().punkt() else v.zahl(if (v % 1.0 == 0.0) 0 else if (kotlin.math.abs(v) < 10) 2 else 1) }) } } }
        item { Abschnitt("Grenzen des Modells"); Block(innen = 16.dp) { for (t in listOf("Parteipositionen, Wählergruppen und Wirkungen von Gesetzen sind eigene Modellwerte.", "Umfragen am Start sind das Mittel mehrerer Institute, danach erfundene Institute mit simulierten Werten.", "Landtage nutzen eine feste Größe ohne Überhang- und Ausgleichsmandate.", "Fraktionsvorsitze in den Ländern und nicht belegte Ämter sind mit erfundenen Personen besetzt.", "Eigenschaften, Beziehungen und Handlungen realer Personen sind nach dem Start frei erfunden.")) Row(Modifier.padding(vertical = 5.dp)) { Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(f.akzent)); Spacer(Modifier.width(10.dp)); T(t, Schrift.klein) } }; Spacer(Modifier.height(12.dp)); Knopf("Quellen und Lizenzen", Modifier.fillMaxWidth(), "ruhig", Sym.Buch) { m.zu(Ziel.Quellen) } }
    } }
private val NAMEN = mapOf("bip" to "Bruttoinlandsprodukt", "wachstum" to "Wirtschaftswachstum", "inflation" to "Inflation", "arbeitslosigkeit" to "Arbeitslosigkeit", "erwerbstaetige" to "Erwerbstätige", "konsum" to "Privater Konsum", "investition" to "Investitionen", "export" to "Exporte", "import" to "Importe", "leitzins" to "EZB-Leitzins", "schuldenBund" to "Schulden des Bundes", "schuldenGesamt" to "Schulden des Staates", "zinssatz" to "Zins auf Bundesschulden", "bevoelkerung" to "Bevölkerung", "alterUeber65" to "Anteil ab 65 Jahren", "zuwanderung" to "Nettozuwanderung", "potenzial" to "Potenzialwachstum", "luecke" to "Produktionslücke", "sondervermoegen" to "Sondervermögen", "haushalt:zinsen" to "Zinsausgaben", "haushalt:steuern" to "Steuereinnahmen", "haushalt:sonstige" to "Sonstige Einnahmen", "haushalt:allgemein" to "Allgemeine Finanzverwaltung")
