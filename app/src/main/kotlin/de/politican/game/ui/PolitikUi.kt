package de.politican.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*

/** Gewählter Unterbereich; bleibt beim Wechsel der Hauptbereiche erhalten. */
var politikTab by mutableIntStateOf(0)

@Composable
fun PolitikTab(ui: Ui) = Column(Modifier.fillMaxSize()) {
    Segmente(listOf("Partei", "Parlament", "Regierung", "Wahlen", "Karriere"), politikTab, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { politikTab = it }
    key(politikTab) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            when (politikTab) { 0 -> parteiBereich(ui); 1 -> parlamentBereich(ui); 2 -> regierungBereich(ui); 3 -> wahlenBereich(ui); else -> karriereBereich(ui) }
        }
    }
}

// ------------------------------------------------------------------- Partei
fun sichtbareParteien(s: Spielstand) = s.parteien.values.filter { it.aktiv && it.id != "son" }.sortedByDescending { s.stand["BT"]?.get(it.id) ?: 0.0 }

private fun LazyListScope.parteiBereich(ui: Ui) {
    val s = ui.s; val p = s.meinePartei
    if (p == null) {
        item {
            if (s.ich.parteistatus == "antrag") { Spacer(Modifier.height(10.dp)); Hinweis("Dein Antrag bei ${s.parteien[s.ich.antragsziel]?.kurz} wird geprüft. Antwort bis ${s.ich.antragsfrist.kurz()}.", Sym.Uhr) }
            else { Kopfbild("kongress", "Noch parteilos", "Vergleiche Programme oder gründe deine eigene Partei."); Spacer(Modifier.height(12.dp)); Knopf("Eigene Partei gründen", Modifier.fillMaxWidth(), symbol = Sym.Fahne) { ui.zu(Ziel.Gruenden) } }
        }
    } else {
        item { Parteikopf(ui, p) }
        if (!p.eigene || p.aktiv) item { ParteitagBlock(ui) }
        item {
            Spacer(Modifier.height(12.dp))
            Block {
                Zeile("Ämter und Rückhalt", "Vorstandswahlen, Bewerbungen, Delegierte", vorn = { Icon(Sym.Team, f.akzent) }, pfeil = true) { ui.zu(Ziel.Gremien) }; Linie(50.dp)
                Zeile("Programm und Personen", "Positionen, Flügel, Führung", vorn = { Icon(Sym.Buch, f.akzent) }, pfeil = true) { ui.zu(Ziel.ParteiZ(p.id)) }; Linie(50.dp)
                if (p.eigene || s.hat(AmtTyp.PARTEIVORSITZ)) { Zeile("Partei führen", if (p.eigene) "Zulassung, Personal, Kurs, Finanzen" else "Kurs und Kanzlerkandidatur", vorn = { Icon(Sym.Regler, f.akzent) }, pfeil = true) { ui.zu(Ziel.ParteiAufbau) }; Linie(50.dp) }
                Zeile("Umfragen", "Bund und Länder, mit Gründen", vorn = { Icon(Sym.Kurve, f.akzent) }, pfeil = true) { ui.zu(Ziel.Umfragen) }
            }
        }
        val intern = s.chronik.filter { it.art == "Partei" }.take(4)
        if (intern.isNotEmpty()) item { Abschnitt("Zuletzt in der Partei"); Block { intern.forEachIndexed { i, c -> if (i > 0) Linie(); Zeile(c.titel, "${c.tag.kurz()}${if (c.text.isNotBlank()) " · ${c.text}" else ""}", zeilen = 4) } } }
    }
    item {
        Abschnitt(if (p == null) "Parteien" else "Andere Parteien")
        Block { sichtbareParteien(s).filter { it.id != p?.id }.forEachIndexed { i, x -> if (i > 0) Linie(68.dp); Zeile(x.kurz, x.name, vorn = { ParteiMarke(x, 40.dp) }, wert = "${(s.stand["BT"]?.get(x.id) ?: 0.0).zahl()} %", pfeil = true) { ui.zu(Ziel.ParteiZ(x.id)) } } }
    }
}

@Composable
private fun Parteikopf(ui: Ui, p: Partei) { val s = ui.s
    Block(Modifier.padding(top = 6.dp), 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) { ParteiMarke(p, 60.dp); Spacer(Modifier.width(14.dp)); Column { T(p.kurz, Schrift.titel); T(p.name, Schrift.klein, f.tinte2); if (p.slogan.isNotBlank()) T("„${p.slogan}“", Schrift.klein, f.tinte2) } }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Kennzahl("Umfrage", "${(s.stand["BT"]?.get(p.id) ?: 0.0).zahl()} %", Modifier.weight(1f)); Kennzahl("Mitglieder", p.mitglieder.punkt(), Modifier.weight(1f)); Kennzahl("Kasse", p.kasse.euro(), Modifier.weight(1f)) }
        Spacer(Modifier.height(10.dp)); Messbalken("Geschlossenheit", p.geschlossen.toDouble()); Messbalken("Dein Ansehen", s.ich.ansehen, farbe = f.akzent)
        val e = Waehler.erklaerung(s, p.id); if (e.isNotEmpty()) { T("Was die Umfrage bewegt", Schrift.zeile, modifier = Modifier.padding(top = 8.dp)); Faktorenliste(e) }
    }
}

/** Lage auf einer Programmachse: gefüllter Punkt Partei, Ring eigene Person. */
@Composable
fun Positionslinie(x: Feld, wert: Int, farbe: Color, ich: Int? = null) = Column(Modifier.fillMaxWidth().padding(vertical = 7.dp).semantics(mergeDescendants = true) { contentDescription = "${x.titel}: $wert auf der Achse von ${x.links} bis ${x.rechts}" }) {
    T(x.titel, Schrift.klein); val l = f.linie; val t = f.tinte; val fl = f.flaeche
    Canvas(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(16.dp)) {
        val y = size.height / 2; val r = 6.dp.toPx(); fun px(v: Int) = r + (size.width - 2 * r) * (v + 100) / 200f
        drawLine(l, Offset(r, y), Offset(size.width - r, y), 3.dp.toPx(), StrokeCap.Round); drawLine(l, Offset(px(0), y - r), Offset(px(0), y + r), 1.5.dp.toPx())
        if (ich != null) { drawCircle(t, r, Offset(px(ich), y)); drawCircle(fl, r * 0.62f, Offset(px(ich), y)) }
        drawCircle(farbe, r, Offset(px(wert), y))
    }
    Row { T(x.links, Schrift.marke, f.tinte2, Modifier.weight(1f)); T(x.rechts, Schrift.marke, f.tinte2) }
}

@Composable
fun ParteiSeite(ui: Ui, id: String) {
    val s = ui.s; val p = s.parteien[id]; var frage by remember { mutableStateOf("") }
    if (p == null) { Seite(ui.m, "Partei") { item { Leer(Sym.Fahne, "Nicht mehr aktiv", "Diese Partei gibt es in deiner Welt nicht mehr.") } }; return }
    val meine = s.spieler.partei == id; val logo = rememberBildwahl(ui.m) { ui.tu(Befehl.ParteiLogo(it)) }
    Seite(ui.m, p.kurz, p.name) {
        item {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { ParteiMarke(p, 72.dp); Spacer(Modifier.width(16.dp)); T(p.profil.ifBlank { "Gegründet am ${p.gruendung.text()}." }, modifier = Modifier.weight(1f)) }
            Block(innen = 16.dp) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Kennzahl("Umfrage", "${(s.stand["BT"]?.get(id) ?: 0.0).zahl()} %", Modifier.weight(1f)); Kennzahl("Mitglieder", p.mitglieder.punkt(), Modifier.weight(1f)); Kennzahl("Beitrag", "${p.beitrag} €", Modifier.weight(1f)) }
                Spacer(Modifier.height(8.dp)); Messbalken("Geschlossenheit", p.geschlossen.toDouble())
                if (p.fluegel.isNotEmpty()) T("Strömungen: ${p.fluegel.joinToString()}", Schrift.klein, f.tinte2); if (p.prioritaeten.isNotEmpty()) T("Schwerpunkte: ${p.prioritaeten.joinToString { Feld.entries[it].titel }}", Schrift.klein, f.tinte2)
                if (p.trend.size > 2) { Spacer(Modifier.height(10.dp)); Liniendiagramm(listOf(Reihe("Umfrage", p.trend.map { it / 10.0 }, parteifarbe(p.farbe))), "früher", "heute", hoehe = 96.dp, einheit = "%") }
            }
        }
        if (s.spieler.partei == null && s.ich.parteistatus == "keine") item { Spacer(Modifier.height(12.dp)); Knopf("Mitgliedschaft beantragen", Modifier.fillMaxWidth()) { ui.tu(Befehl.Beitreten(id)) } }
        else if (s.ich.parteistatus == "antrag" && s.ich.antragsziel == id) item { Spacer(Modifier.height(12.dp)); Hinweis("Dein Antrag wird geprüft, Antwort bis ${s.ich.antragsfrist.kurz()}.", Sym.Uhr) }
        val e = Waehler.erklaerung(s, id); if (e.isNotEmpty()) item { Abschnitt("Was die Umfrage bewegt"); Block(innen = 14.dp) { Faktorenliste(e) } }
        val spitze = s.aemter.filter { a -> s.personen[a.person]?.partei == id && a.typ in setOf(AmtTyp.PARTEIVORSITZ, AmtTyp.GENERALSEKRETAER, AmtTyp.FRAKTIONSVORSITZ, AmtTyp.KANZLER, AmtTyp.VIZEKANZLER, AmtTyp.MP) }.sortedByDescending { it.typ.rang }.distinctBy { it.person }.take(8)
        if (spitze.isNotEmpty()) item { Abschnitt("Führung"); Block { spitze.forEachIndexed { i, a -> if (i > 0) Linie(74.dp); s.personen[a.person]?.let { PersonZeile(ui, it) } } } }
        item {
            Abschnitt("Programm"); if (!meine) Row(Modifier.padding(bottom = 6.dp), Arrangement.spacedBy(14.dp)) { Legende(p.kurz, parteifarbe(p.farbe)); Legende("Ring: du", f.tinte) }
            Block(innen = 16.dp) { for (x in Feld.entries) Positionslinie(x, p.pos[x.ordinal], parteifarbe(p.farbe), s.spieler.pos[x.ordinal]) }; T("Vereinfachte Modellwerte, keine amtliche Darstellung der Partei.", Schrift.marke, f.tinte2, Modifier.padding(6.dp))
        }
        item {
            Abschnitt("Stärke in den Ländern")
            Block(innen = 14.dp) { val l = Waehler.laender.filter { Waehler.tritAn(p, it) }.map { it to (s.stand[it]?.get(id) ?: 0.0) }.sortedByDescending { it.second }; val mx = (l.maxOfOrNull { it.second } ?: 1.0).coerceAtLeast(1.0); for ((n, v) in l) Messbalken(landname(n), v, max = mx, text = "${v.zahl()} %", farbe = parteifarbe(p.farbe)) }
        }
        if (p.eigene) item { Spacer(Modifier.height(14.dp)); Knopf(if (p.logo == null) "Eigenes Logo importieren" else "Logo entfernen", Modifier.fillMaxWidth(), "ruhig", Sym.Bild) { if (p.logo == null) logo() else ui.tu(Befehl.ParteiLogo(null)) } }
        if (!meine && s.meinePartei?.eigene == true && s.darf(Recht.PARTEI_FUEHREN)) item { Spacer(Modifier.height(14.dp)); Knopf("Zusammenschluss vorschlagen", Modifier.fillMaxWidth(), "ruhig", Sym.Handschlag) { frage = "fusion" } }
        if (meine) item { Spacer(Modifier.height(14.dp)); Knopf("Aus der Partei austreten", Modifier.fillMaxWidth(), "gefahr") { frage = "austritt" } }
    }
    if (frage.isNotEmpty()) Bestaetigung(if (frage == "fusion") "Mit ${p.kurz} zusammengehen?" else "Wirklich austreten?", if (frage == "fusion") "Beide Seiten müssen zustimmen. Eure Partei geht dabei in der anderen auf." else "Parteiämter und laufende Bewerbungen enden. Mandate behältst du, verlierst aber die Fraktion.", if (frage == "fusion") "Vorschlagen" else "Austreten", { frage = "" }) { if (frage == "fusion") ui.tu(Befehl.Fusioniere(id)) else ui.tu(Befehl.Austreten); frage = "" }
}

/** Rückfrage vor Schritten, die sich nicht zurücknehmen lassen. */
@Composable
fun Bestaetigung(titel: String, text: String, ja: String, onZu: () -> Unit, onJa: () -> Unit) = Blatt(onZu, titel) { T(text, farbe = f.tinte2); Spacer(Modifier.height(18.dp)); Knopf(ja, Modifier.fillMaxWidth(), "gefahr", onClick = onJa); Spacer(Modifier.height(8.dp)); Knopf("Abbrechen", Modifier.fillMaxWidth(), "ruhig", onClick = onZu) }

@Composable
fun GruendenSeite(ui: Ui) {
    val p = remember { ParteiEditor().also { e -> ui.s.spieler.pos.forEachIndexed { i, v -> e.pos[i] = v } } }
    Seite(ui.m, "Partei gründen", fuss = { Knopf("Partei gründen", Modifier.fillMaxWidth(), aktiv = p.name.isNotBlank() && p.kurz.isNotBlank()) { ui.tu(Befehl.Gruenden(p.entwurf())) { r -> if (r.ok) { ui.m.zurueck(); politikTab = 0 } } } }) {
        item { Hinweis("Nach der Gründung folgen Gründungsversammlung, Mitgliederwerbung, Unterlagen und Unterschriften. Erst dann steht deine Partei auf Stimmzetteln."); Spacer(Modifier.height(16.dp)); ParteiFormular(ui.m, p) }
    }
}

@Composable
fun GremienSeite(ui: Ui) { val s = ui.s; var typ by remember { mutableStateOf<Parteiwesen.Posten?>(null) }
    Seite(ui.m, "Ämter und Rückhalt", s.meinePartei?.name) {
        if (s.meinePartei == null) { item { Leer(Sym.Fahne, "Noch ohne Partei", "Parteiämter setzen eine Mitgliedschaft voraus.", "Parteien ansehen") { ui.m.haupt(1); politikTab = 0 } }; return@Seite }
        val lauf = s.kandidaturen.filter { it.art.startsWith("P:") && it.status == "angemeldet" }
        if (lauf.isNotEmpty()) item { Abschnitt("Laufende Bewerbungen"); Block { lauf.forEachIndexed { i, k -> if (i > 0) Linie(); Zeile(AmtTyp.valueOf(k.art.drop(2)).titel, "Wahl am ${k.entscheidung.mitWochentag()}" + if (k.werbung > 0) " · Gespräche geführt: ${k.werbung}" else "", hinten = { Knopf("Zurückziehen", art = "text") { ui.tu(Befehl.ZieheZurueck(k.id)) } }) } }; Spacer(Modifier.height(8.dp)); Knopf("Unterstützung suchen", Modifier.fillMaxWidth(), "ruhig", Sym.Team) { ui.zu(Ziel.Aktionen) } }
        item { Abschnitt("Ämter"); Block { Parteiwesen.POSTEN.forEachIndexed { i, p -> val h = Parteiwesen.kannBewerben(s, p.typ); if (i > 0) Linie(); Zeile(p.typ.titel, h ?: p.beschreibung, zeilen = 3, vorn = { Icon(if (h == "Dieses Amt hast du bereits.") Sym.KreisHaken else if (h == null) Sym.Stern else Sym.Schloss, if (h == null || h.startsWith("Dieses Amt hast")) f.akzent else f.tinte2) }, pfeil = true) { typ = p } } } }
        item { Abschnitt("Dein Rückhalt vor Ort"); Block(innen = 14.dp) { Faktorenliste(Parteiwesen.rueckhalt(s, ICH, Ebene.KOMMUNE)) } }
        val pa = s.meinePartei!!; val ve = s.personen.values.filter { it.partei == pa.id && it.id != ICH && it.beziehung != null && !it.real }.sortedByDescending { it.beziehung!!.gesamt }.take(8)
        if (ve.isNotEmpty()) item { Abschnitt("Wer dich kennt"); Block { ve.forEachIndexed { i, x -> if (i > 0) Linie(74.dp); PersonZeile(ui, x, "${s.titel(x.id)} · Verhältnis ${x.beziehung!!.gesamt}") } } }
    }
    typ?.let { p -> val h = Parteiwesen.kannBewerben(s, p.typ); Blatt({ typ = null }, p.typ.titel) {
        T(p.beschreibung, farbe = f.tinte2); T("Nächste Wahl: ${Parteiwesen.wahltag(s, p.typ).mitWochentag()}", Schrift.klein, modifier = Modifier.padding(top = 8.dp)); Spacer(Modifier.height(12.dp)); T("Rückhalt für dieses Amt", Schrift.zeile); Faktorenliste(Parteiwesen.rueckhalt(s, ICH, p.ebene)); Spacer(Modifier.height(12.dp))
        if (h != null) Hinweis(h, Sym.Info) else Knopf("Kandidatur erklären", Modifier.fillMaxWidth()) { ui.tu(Befehl.BewerbeAmt(p.typ)); typ = null }
        val meins = s.aemterVon(ICH).firstOrNull { it.typ == p.typ }; if (meins != null) { Spacer(Modifier.height(8.dp)); Knopf("Amt niederlegen", Modifier.fillMaxWidth(), "gefahr") { ui.tu(Befehl.TrittZurueck(meins.typ, meins.ref)); typ = null } }
    } }
}

@Composable
fun AufbauSeite(ui: Ui) { val s = ui.s; val p = s.meinePartei; var feld by remember { mutableStateOf<Feld?>(null) }
    if (p == null) { Seite(ui.m, "Partei führen") { item { Leer(Sym.Fahne, "Keine Partei", "Du führst derzeit keine Partei.") } }; return }
    val darf = s.darf(Recht.PARTEI_FUEHREN)
    Seite(ui.m, "Partei führen", p.name) {
        if (!darf) item { Hinweis(Recht.PARTEI_FUEHREN.begruendung, Sym.Schloss); Spacer(Modifier.height(12.dp)) }
        if (p.eigene) {
            item {
                Abschnitt("Weg auf den Stimmzettel"); val an = s.story.marken["partei_anerkannt"] != null
                Block {
                    for ((i, x) in listOf(Triple("Gründungsversammlung", p.aktiv, "Satzung, Programm und Vorstand beschließen"), Triple("Unterlagen einreichen", an, "Braucht 25 Mitglieder, derzeit ${p.mitglieder.punkt()}"), Triple("Landeslisten zulassen", p.zugelassen.isNotEmpty(), if (p.zugelassen.isEmpty()) "Unterschriften sammeln" else p.zugelassen.joinToString { landname(it) })).withIndex()) { if (i > 0) Linie(50.dp); Zeile(x.first, x.third, zeilen = 4, vorn = { Icon(if (x.second) Sym.KreisHaken else Sym.Kreis, if (x.second) f.gut else f.tinte2) }) { ui.zu(Ziel.Aktionen) } }
                }
                if (an) { Spacer(Modifier.height(10.dp)); Block(innen = 14.dp) { T("Unterschriften", Schrift.zeile); for (l in Waehler.laender.sortedByDescending { (p.unterschriften[it] ?: 0) + if (it == s.spieler.land) 1 else 0 }.take(6)) { val b = Parteiwesen.unterschriftenbedarf(s, l); Messbalken(landname(l), (p.unterschriften[l] ?: 0).toDouble().coerceAtMost(b.toDouble()), max = b.toDouble(), text = if (l in p.zugelassen) "zugelassen" else "${(p.unterschriften[l] ?: 0).punkt()} von ${b.punkt()}", farbe = f.akzent) } } }
            }
            item { Abschnitt("Organisation"); Block {
                Zeile("Hauptamtliche Stellen", "Betreuen Verbände und Mitglieder", hinten = { Row(verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.Minus, "Stelle streichen") { ui.tu(Befehl.ParteiStellen(-1)) }; T("${p.personalstellen}", Schrift.zahlKlein); SymbolKnopf(Sym.Plus, "Stelle schaffen") { ui.tu(Befehl.ParteiStellen(1)) } } }); Linie()
                Zeile("Mitgliedsbeitrag", "Monatlich pro Mitglied", hinten = { Row(verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.Minus, "Beitrag senken") { ui.tu(Befehl.ParteiBeitrag(p.beitrag - 1)) }; T("${p.beitrag} €", Schrift.zahlKlein); SymbolKnopf(Sym.Plus, "Beitrag erhöhen") { ui.tu(Befehl.ParteiBeitrag(p.beitrag + 1)) } } }) }
                Spacer(Modifier.height(10.dp)); Block(innen = 14.dp) { T("Landesverbände", Schrift.zeile); for (l in Waehler.laender.sortedByDescending { p.orga[it] ?: 0 }) Messbalken(landname(l), (p.orga[l] ?: 0).toDouble(), farbe = f.akzent) }
            }
        }
        item { Abschnitt("Kurs"); T("Antippen, um die Linie dem Parteitag vorzulegen. Sprünge kosten Geschlossenheit.", Schrift.klein, f.tinte2, Modifier.padding(bottom = 6.dp)); Block(innen = 14.dp) { for (x in Feld.entries) Box(Modifier.clip(RundKlein).clickable(darf) { feld = x }.semantics { contentDescription = "${x.titel} ändern" }) { Positionslinie(x, p.pos[x.ordinal], parteifarbe(p.farbe), s.spieler.pos[x.ordinal]) } } }
        if (darf && !s.ich.kanzlerkandidat) item { Spacer(Modifier.height(14.dp)); Knopf("Kanzlerkandidatur anmelden", Modifier.fillMaxWidth(), "ruhig", Sym.Stern) { ui.tu(Befehl.Kanzlerkandidatur) } }
    }
    feld?.let { x -> var v by remember(x) { mutableIntStateOf(p.pos[x.ordinal]) }; Blatt({ feld = null }, x.titel) { Regler("Neue Linie", v, { v = it }, von = -100, bis = 100, links = x.links, rechts = x.rechts, schritt = 5); T("Ein Parteitag verschiebt die Linie um höchstens ${if (p.eigene) 30 else 12} Punkte.", Schrift.klein, f.tinte2); Spacer(Modifier.height(14.dp)); Knopf("Dem Parteitag vorlegen", Modifier.fillMaxWidth()) { ui.tu(Befehl.ParteiPosition(x.ordinal, v)); feld = null } } }
}

// ------------------------------------------------------------------- Karriere
private fun LazyListScope.karriereBereich(ui: Ui) { val s = ui.s; val meine = s.aemterVon(ICH).sortedByDescending { it.typ.rang }
    item { Abschnitt("Deine Ämter"); if (meine.isEmpty()) Leer(Sym.Stern, "Noch kein Amt", "Der übliche Weg beginnt im Ortsvorstand oder bei einer Kommunalwahl.", "Ämter ansehen") { ui.zu(Ziel.Gremien) } else Block { meine.forEachIndexed { i, a -> if (i > 0) Linie(50.dp); Zeile(s.amtstitel(a), "seit ${a.seit.text()}", vorn = { Icon(when (a.typ.art) { "partei" -> Sym.Fahne; "mandat" -> Sym.Urne; "fraktion" -> Sym.Gruppe; else -> Sym.Bank }, f.akzent) }) } } }
    item { Abschnitt("Laufbahn"); Block { val stufe = s.rangstufe(); listOf("Privatperson" to "Beruf, Freunde, Interessen", "Parteimitglied" to "Ortsverein, Infostand, Arbeitskreise", "Kommune" to "Rat, Ortsvorstand, Rathaus", "Land" to "Landtag, Landesvorstand", "Bund" to "Bundestag, Parteispitze", "Regierung" to "Ministerium, Staatskanzlei", "Kanzleramt oder Bellevue" to "Richtlinien der Politik, Repräsentation").forEachIndexed { i, (n, t) -> if (i > 0) Linie(50.dp); Zeile(n, t, vorn = { Box(Modifier.size(22.dp).clip(CircleShape).background(if (i <= stufe) f.akzent else f.flaeche2), Alignment.Center) { if (i < stufe) Icon(Sym.Haken, f.aufAkzent, 14.dp) else T("${i + 1}", Schrift.marke, if (i == stufe) f.aufAkzent else f.tinte2) } }) } } }
    item { Spacer(Modifier.height(14.dp)); Block { Zeile("Fähigkeiten", "Was du kannst und wie du besser wirst", vorn = { Icon(Sym.Hantel, f.akzent) }, pfeil = true) { ui.zu(Ziel.Entwicklung) }; Linie(50.dp); Zeile("Zeitstrahl", "Stationen, Beschlüsse und Jahresbilanzen", vorn = { Icon(Sym.Uhr, f.akzent) }, pfeil = true) { ui.zu(Ziel.Zeitstrahl) }; Linie(50.dp); Zeile("Büro", "Aufgaben, Ausschuss und Team", vorn = { Icon(Sym.Klemmbrett, f.akzent) }, pfeil = true) { ui.zu(Ziel.Buero) }; if (s.hat(AmtTyp.GEMEINDERAT) || s.hat(AmtTyp.BUERGERMEISTER)) { Linie(50.dp); Zeile("Rathaus", s.gemeinden[s.ich.gemeinde]?.name, vorn = { Icon(Sym.Bank, f.akzent) }, pfeil = true) { ui.zu(Ziel.Rathaus) } } } }
    item {
        Abschnitt("Zuständigkeiten"); T("Was du im Moment auslösen darfst. Gesperrtes nennt den Grund.", Schrift.klein, f.tinte2, Modifier.padding(bottom = 6.dp)); var alle by remember { mutableStateOf(false) }
        val l = Recht.entries.map { it to (s.darf(it, if (it == Recht.PARTEI_LAND || it == Recht.KOALITION) s.spieler.land else "")) }.sortedByDescending { it.second }; Block { l.filter { alle || it.second }.ifEmpty { l.take(3) }.forEachIndexed { i, (r, d) -> if (i > 0) Linie(50.dp); Zeile(r.titel, if (d) null else r.begruendung, zeilen = 3, vorn = { Icon(if (d) Sym.KreisHaken else Sym.Schloss, if (d) f.gut else f.tinte2) }) } }; Knopf(if (alle) "Weniger anzeigen" else "Alle Zuständigkeiten", Modifier.fillMaxWidth(), "text") { alle = !alle }
    }
}
