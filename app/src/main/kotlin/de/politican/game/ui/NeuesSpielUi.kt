package de.politican.game.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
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

val PARTEIFARBEN = listOf(0xFF2A7F62, 0xFF1F5FA8, 0xFFB8442E, 0xFF7B3F8C, 0xFFD08A12, 0xFF2B8CA3, 0xFF8A2347, 0xFF5B6B2F, 0xFF3D4A6B, 0xFFC2587A, 0xFF6A5442, 0xFF11806A)

/** Eingaben des Editors. Liegt außerhalb der Komposition der Schritte, damit nichts verloren geht. */
class Editor {
    var schritt by mutableIntStateOf(0); var modus by mutableStateOf(Modus.HISTORISCH); var jahr by mutableIntStateOf(Daten.lagen.first().stichtag.datum.year); var monat by mutableIntStateOf(Daten.lagen.first().stichtag.datum.monthValue); var tagImMonat by mutableIntStateOf(Daten.lagen.first().stichtag.datum.dayOfMonth); var schwer by mutableStateOf(Schwierigkeit.NORMAL); var seed by mutableStateOf("")
    var vor by mutableStateOf(""); var nach by mutableStateOf(""); var alter by mutableIntStateOf(32); var gebMonat by mutableIntStateOf(5); var gebTag by mutableIntStateOf(12); var geschlecht by mutableStateOf(Geschlecht.W); var gemeinde by mutableStateOf("HH-hamburgaltona"); var staat by mutableStateOf("deutsch"); var herkunft by mutableStateOf(""); var look by mutableIntStateOf(Aussehen(1, 6, 2, 0, 0, 0, 0, 0).code()); var foto by mutableStateOf<String?>(null)
    var beruf by mutableStateOf("verwaltung"); var bildung by mutableIntStateOf(4); val attr = mutableStateListOf(*Array(10) { 45 }); val pos = mutableStateListOf(*Array(14) { 0 }); val zuege = mutableStateListOf<String>(); val hobbys = mutableStateListOf<String>(); val werte = mutableStateListOf<String>(); var wohnung by mutableStateOf("zwei"); var erspartes by mutableIntStateOf(10000)
    var weg by mutableStateOf("mitglied"); var partei by mutableStateOf<String?>(null); val pe = ParteiEditor(); var beziehung by mutableStateOf("single"); val part = PartnerEditor()
    var krisen by mutableIntStateOf(100); var unvereinbar by mutableStateOf(true); var startamt by mutableStateOf(""); var wachstum by mutableIntStateOf(-3); var inflation by mutableIntStateOf(37); var alq by mutableIntStateOf(57); var schulden by mutableIntStateOf(2445); var eigeneWirtschaft by mutableStateOf(false); val umfragen = mutableStateMapOf<String, Int>(); var eigeneUmfragen by mutableStateOf(false)
    /** Freier Modus: Fähigkeiten und Wissen ohne Punktegrenze. */
    var frei by mutableStateOf(false); val wissen = mutableStateListOf(*Array(FELDER) { 0 })
    fun setzeFrei(an: Boolean) { frei = an; if (!an) { wissen.indices.forEach { wissen[it] = 0 }; attr.indices.forEach { attr[it] = attr[it].coerceIn(25, 75) }; while (punkte < 0) attr.indices.maxBy { attr[it] }.let { attr[it]-- } } }
    val punkte get() = 510 - attr.sum()
    fun start(): Tag { val m = monat.coerceIn(1, 12); val j = jahr; return tag(j, m, tagImMonat.coerceIn(1, java.time.YearMonth.of(j, m).lengthOfMonth())) }
    val bekannte = mutableStateListOf<String>()
    fun lage() = Daten.lageFuer(start())
    fun datensatz() = lage().id
    fun setze(l: Startlage) { val d = l.stichtag.datum; jahr = d.year; monat = d.monthValue; tagImMonat = d.dayOfMonth }
    /** Am Stichtag oder im belegten Zeitraum danach; sonst wird die Ausgangslage verschoben. */
    fun belegt() = start() >= Daten.lagen.last().stichtag && Start.versatz(lage(), start()) == 0
    fun geb(): Tag { val j = start().datum.year - alter; val t = tag(j, gebMonat, gebTag.coerceAtMost(java.time.YearMonth.of(j, gebMonat).lengthOfMonth())); return if (t.plusJahre(alter) > start()) t.plusJahre(-1) else t }
    fun szenario() = Szenario(modus, start(), datensatz(), schwer, hinweis = if (modus == Modus.HISTORISCH) "" else "Alternativgeschichte", wachstum = if (eigeneWirtschaft) wachstum / 10.0 else null, inflation = if (eigeneWirtschaft) inflation / 10.0 else null, arbeitslosigkeit = if (eigeneWirtschaft) alq / 10.0 else null, schulden = if (eigeneWirtschaft) schulden.toDouble() else null, krisen = krisen / 100.0, umfragen = if (eigeneUmfragen) umfragen.mapValues { it.value.toDouble().coerceAtLeast(0.1) } else emptyMap(), unvereinbarkeit = unvereinbar, startamt = if (modus == Modus.SANDBOX) startamt else "")
    fun uebernimm(z: Szenario) { modus = z.modus; z.start.datum.let { jahr = it.year; monat = it.monthValue; tagImMonat = it.dayOfMonth }; schwer = z.schwierigkeit; krisen = (z.krisen * 100).toInt(); unvereinbar = z.unvereinbarkeit; startamt = z.startamt; if (z.wachstum != null) { eigeneWirtschaft = true; wachstum = (z.wachstum!! * 10).toInt(); inflation = ((z.inflation ?: 2.0) * 10).toInt(); alq = ((z.arbeitslosigkeit ?: 5.7) * 10).toInt(); schulden = (z.schulden ?: 2445.0).toInt() }; if (z.umfragen.isNotEmpty()) { eigeneUmfragen = true; umfragen.clear(); z.umfragen.forEach { (k, v) -> umfragen[k] = v.toInt() } } }
    fun zufallsprofil() {
        val z = Zufallsprofil.erzeugen()
        vor = z.vor; nach = z.nach; geschlecht = z.geschlecht; alter = z.alter
        gebMonat = z.gebMonat; gebTag = z.gebTag; gemeinde = z.gemeinde
        beruf = z.beruf; bildung = z.bildung; wohnung = z.wohnung; erspartes = z.erspartes
        staat = "deutsch"; herkunft = ""; foto = null; partei = null
        look = (0 until 7 * 12 * 8 * 4 * 8 * 4 * 3 * 6).random()
        if (!frei) z.attr.forEachIndexed { index, wert -> attr[index] = wert }
        zuege.clear(); zuege.addAll(z.zuege); hobbys.clear(); hobbys.addAll(z.hobbys); werte.clear(); werte.addAll(z.werte)
    }
    fun spiel() = NeuesSpiel(szenario(), seed.toLongOrNull() ?: (seed.hashCode().toLong().takeIf { seed.isNotBlank() } ?: System.nanoTime()), vor, nach, geb(), geschlecht, gemeinde, staat, herkunft, beruf, BILDUNGSWEGE[bildung], attr.toIntArray(), pos.toIntArray(), zuege.toList(), hobbys.toList(), werte.toList(), look, foto, weg, if (weg == "buerger" || weg == "gruendung") null else partei, if (weg == "gruendung") pe.entwurf() else null, beziehung != "aus", if (beziehung == "partner") part.entwurf(start()) else null, 6000.0, erspartes.toDouble(), wohnung, uuid = java.util.UUID.randomUUID().toString(), bekannte = if (modus == Modus.SANDBOX) bekannte.toList() else emptyList(), frei = frei, wissen = wissen.toIntArray())
}
class ParteiEditor { var name by mutableStateOf(""); var kurz by mutableStateOf(""); var slogan by mutableStateOf(""); var farbe by mutableLongStateOf(PARTEIFARBEN[0]); var wappen by mutableIntStateOf(0); var logo by mutableStateOf<String?>(null); val pos = mutableStateListOf(*Array(14) { 0 }); val prio = mutableStateListOf<Int>(); var beitrag by mutableIntStateOf(8); var amtszeit by mutableIntStateOf(2); var delegierte by mutableStateOf(true); var quote by mutableStateOf(false); var entscheid by mutableStateOf(false); var sitz by mutableStateOf(""); var team by mutableStateOf(""); var profil by mutableStateOf("")
    fun entwurf() = ParteiEntwurf(name, kurz, slogan, farbe, pos.toIntArray(), prio.toList(), beitrag, Satzung(delegierte, amtszeit, quote, entscheid), sitz, logo, wappen, profil, team.split(",").map { it.trim() }.filter { it.isNotEmpty() })
    fun vorlage() = ParteiVorlage(name, kurz, slogan, farbe, pos.toIntArray(), prio.toList(), beitrag, wappen, profil)
    fun uebernimm(v: ParteiVorlage) { name = v.name; kurz = v.kurz; slogan = v.slogan; farbe = v.farbe; v.pos.forEachIndexed { i, x -> pos[i] = x }; prio.clear(); prio.addAll(v.prioritaeten); beitrag = v.beitrag; wappen = v.wappen; profil = v.profil } }
class PartnerEditor { var vor by mutableStateOf(""); var nach by mutableStateOf(""); var alter by mutableIntStateOf(32); var geschlecht by mutableStateOf(Geschlecht.M); var beruf by mutableStateOf(""); val zuege = mutableStateListOf<String>(); val hobbys = mutableStateListOf<String>(); val werte = mutableStateListOf<String>(); var stufe by mutableStateOf("bekannt"); var geschichte by mutableStateOf(""); var foto by mutableStateOf<String?>(null); var look by mutableIntStateOf(Aussehen(1, 1, 3, 0, 3, 1, 1, 2).code()); var haltung by mutableStateOf("unpolitisch")
    fun entwurf(t: Tag) = PartnerEntwurf(vor, nach, t.plusJahre(-alter) - 40, geschlecht, beruf, zuege.toList(), hobbys.toList(), werte.toList(), stufe, geschichte, foto, look, haltung) }
private var editor by mutableStateOf(Editor())
fun editorZuruecksetzen() { editor = Editor() }
fun editorFuerTest(): Editor = editor

@Composable
fun NeuesSpielSeite(m: Modell) {
    val e = editor; val titel = listOf("Szenario", "Deine Figur", "Dein Einstieg", "Privatleben", "Zusammenfassung"); BackHandler(e.schritt > 0) { e.schritt-- }
    fun fehler(): String? = when (e.schritt) { 0 -> if (e.jahr !in 1990..2100) "Bitte ein Jahr zwischen 1990 und 2100 wählen." else null; 1 -> if (e.vor.isBlank() || e.nach.isBlank()) "Bitte Vor- und Nachnamen eingeben." else null; 2 -> if (e.weg == "gruendung" && (e.pe.name.isBlank() || e.pe.kurz.isBlank())) "Deine Partei braucht Namen und Kürzel." else if (e.weg !in setOf("buerger", "gruendung") && e.partei == null) "Bitte wähle eine Partei." else null; 3 -> if (e.beziehung == "partner" && e.part.vor.isBlank()) "Bitte gib deiner Partnerin oder deinem Partner einen Namen." else null; else -> null }
    val roll = rememberScrollState(); LaunchedEffect(e.schritt) { roll.scrollTo(0) }
    Column(Modifier.fillMaxSize().background(f.papier)) {
        Row(Modifier.statusBarsPadding().fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) { SymbolKnopf(Sym.PfeilLinks, "Zurück") { if (e.schritt > 0) e.schritt-- else m.zurueck() }; Column(Modifier.weight(1f).padding(start = 4.dp)) { T(titel[e.schritt], Schrift.titel); T("Schritt ${e.schritt + 1} von 5", Schrift.klein, f.tinte2) } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), Arrangement.spacedBy(5.dp)) { for (i in 0..4) Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i <= e.schritt) f.akzent else f.flaeche2)) }
        Column(Modifier.weight(1f).verticalScroll(roll).imePadding().padding(horizontal = 16.dp).padding(bottom = 24.dp)) { when (e.schritt) { 0 -> SzenarioSchritt(m, e); 1 -> FigurSchritt(m, e); 2 -> EinstiegSchritt(m, e); 3 -> PrivatSchritt(m, e); else -> Zusammenfassung(e) } }
        Row(Modifier.fillMaxWidth().background(f.flaeche).navigationBarsPadding().padding(12.dp), Arrangement.spacedBy(10.dp)) { if (e.schritt > 0) Knopf("Zurück", art = "ruhig") { e.schritt-- }; Knopf(if (e.schritt == 4) "Laufbahn beginnen" else "Weiter", Modifier.weight(1f), symbol = if (e.schritt == 4) Sym.Start else null) { val x = fehler(); if (x != null) m.melde(x, false) else if (e.schritt < 4) e.schritt++ else m.neuesSpiel(e.spiel()) } }
    }
}

@Composable
private fun Auswahl(titel: String, text: String, an: Boolean, vorn: (@Composable () -> Unit)? = null, onClick: () -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(Rund).background(if (an) f.akzentFlaeche else f.flaeche).border(1.5.dp, if (an) f.akzent else f.flaeche, Rund).clickable(onClick = onClick).padding(14.dp), verticalAlignment = Alignment.CenterVertically) { if (vorn != null) { vorn(); Spacer(Modifier.width(12.dp)) }; Column(Modifier.weight(1f)) { T(titel, Schrift.zeile); T(text, Schrift.klein, f.tinte2) }; if (an) Icon(Sym.KreisHaken, f.akzent) }

@Composable
fun Aufklapp(titel: String, unter: String = "", offen: Boolean = false, inhalt: @Composable ColumnScope.() -> Unit) { var o by rememberSaveable(titel) { mutableStateOf(offen) }; Column(Modifier.fillMaxWidth().padding(top = 12.dp).clip(Rund).background(f.flaeche)) { Zeile(titel, unter, hinten = { Icon(if (o) Sym.Hoch else Sym.Runter, f.tinte2, 18.dp) }) { o = !o }; if (o) Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), content = inhalt) } }

@Composable
private fun SzenarioSchritt(m: Modell, e: Editor) {
    val rein = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) m.liesDatei(u, Speicher::liesSzenario) { e.uebernimm(it); m.melde("Szenario übernommen.") } }; val raus = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { u -> if (u != null) m.exportiere(u) { Speicher.schreibeSzenario(e.szenario()) } }
    Abschnitt("Ausgangslage"); for (l in Daten.lagen) Auswahl(if (l.empfohlen) "${l.titel} · empfohlen" else l.titel, "${l.stichtag.text()}. ${l.text}", e.start() == l.stichtag) { e.setze(l) }
    Aufklapp("Anderes Datum", if (Daten.lagen.any { it.stichtag == e.start() }) "Zwischen 1990 und 2100" else e.start().text()) { Regler("Jahr", e.jahr, { e.jahr = it; if (!e.belegt() && e.modus == Modus.HISTORISCH) e.modus = Modus.SANDBOX }, von = 1990, bis = 2100); Regler("Monat", e.monat, { e.monat = it }, von = 1, bis = 12, text = tag(2024, e.monat, 1).monatsname()); Regler("Tag", e.tagImMonat, { e.tagImMonat = it }, von = 1, bis = 31); val l = e.lage(); Hinweis(if (l.stichtag == e.start()) "Für dieses Datum liegt ein belegter Datensatz vor." else if (e.belegt()) "Ausgangspunkt ist der Stand vom ${l.stichtag.text()}. Die Zeit bis zu deinem Start wird simuliert, das ist Alternativgeschichte." else "Für dieses Jahr gibt es keinen Datensatz. Der Stand vom ${l.stichtag.text()} wird zeitlich verschoben, das ist Alternativgeschichte.") }
    Abschnitt("Spielweise"); val modi = listOf(Modus.HISTORISCH to "Reale Parteien und Ämter am Startdatum. Danach verläuft alles anders.", Modus.FIKTIV to "Erfundene Parteien und Personen im deutschen politischen System.", Modus.SANDBOX to "Freie Startbedingungen, auf Wunsch mit höherem Amt und Startkontakten.", Modus.EIGENES to "Wirtschaft, Mehrheiten und Krisen selbst einstellen.")
    Chips { for ((mo, _) in modi) Chip(mo.titel, e.modus == mo) { e.modus = mo; e.partei = null; if (mo == Modus.HISTORISCH && !e.belegt()) e.setze(Daten.lagen.first()) } }; T(modi.first { it.first == e.modus }.second, Schrift.klein, f.tinte2, Modifier.padding(6.dp))
    Abschnitt("Schwierigkeit"); Chips { for (x in Schwierigkeit.entries) Chip(x.titel, e.schwer == x) { e.schwer = x } }; T(e.schwer.text, Schrift.klein, f.tinte2, Modifier.padding(6.dp))
    Spacer(Modifier.height(8.dp)); Block { Schalter("Freier Modus", e.frei, "Unbegrenzt Punkte für Fähigkeiten und Wissen, auch später im Spiel") { e.setzeFrei(it) } }
    if (e.modus == Modus.SANDBOX) { Abschnitt("Startamt"); Chips { for ((k, n) in listOf("" to "Keines", "MDL" to "Landtagsmandat", "MDB" to "Bundestagsmandat", "PARTEIVORSITZ" to "Parteivorsitz", "MINISTER" to "Bundesministerium", "KANZLER" to "Kanzleramt")) Chip(n, e.startamt == k) { e.startamt = k } }; Startkontakte(e) }
    if (e.modus == Modus.EIGENES || e.modus == Modus.SANDBOX) Aufklapp("Bedingungen", "Wirtschaft, Krisen, Mehrheiten") {
        Regler("Krisenschwere", e.krisen, { e.krisen = it }, von = 20, bis = 220, text = "${e.krisen} %", schritt = 10); Schalter("Koalitionsausschlüsse der Parteien gelten", e.unvereinbar) { e.unvereinbar = it }; Schalter("Eigene Wirtschaftslage", e.eigeneWirtschaft) { e.eigeneWirtschaft = it }
        if (e.eigeneWirtschaft) { Regler("Wachstum", e.wachstum, { e.wachstum = it }, von = -60, bis = 50, text = "${(e.wachstum / 10.0).zahl()} %"); Regler("Inflation", e.inflation, { e.inflation = it }, von = -10, bis = 120, text = "${(e.inflation / 10.0).zahl()} %"); Regler("Arbeitslosigkeit", e.alq, { e.alq = it }, von = 25, bis = 150, text = "${(e.alq / 10.0).zahl()} %"); Regler("Staatsschulden", e.schulden, { e.schulden = it }, von = 500, bis = 6000, text = "${e.schulden.punkt()} Mrd. €", schritt = 50) }
        val ds = e.datensatz(); val ps = Inhalt.parteien.filter { it.id !in setOf("ssw", "son", "tge") && it.ab <= ds }; Schalter("Eigene Ausgangsumfragen", e.eigeneUmfragen) { e.eigeneUmfragen = it; if (it && e.umfragen.isEmpty()) ps.forEach { p -> e.umfragen[pid(e, p.id)] = p.umfrage.getValue(ds).toInt() } }
        if (e.eigeneUmfragen) for (p in ps) { val id = pid(e, p.id); Regler(if (e.modus == Modus.FIKTIV) Inhalt.fiktivparteien[p.id]!![2] else p.kurz, e.umfragen[id] ?: p.umfrage.getValue(ds).toInt(), { e.umfragen[id] = it }, von = 0, bis = 60, text = "${e.umfragen[id] ?: p.umfrage.getValue(ds).toInt()} %") }
    }
    Spacer(Modifier.height(14.dp)); Knopf("Schnellstart mit Zufallsprofil", Modifier.fillMaxWidth(), "ruhig", Sym.Blitz) { e.zufallsprofil(); e.schritt = 2 }
    Aufklapp("Seed und Vorlagen", "Gleicher Seed, gleicher Ausgangspunkt") { Eingabe(e.seed, { e.seed = it }, "Seed (leer = zufällig)", max = 18); Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { Knopf("Szenario laden", Modifier.weight(1f), "ruhig") { m.systemauswahl { rein.launch(arrayOf("*/*")) } }; Knopf("Szenario sichern", Modifier.weight(1f), "ruhig") { m.systemauswahl { raus.launch("Szenario.politican-szenario") } } } }
}
@Composable
private fun Startkontakte(e: Editor) { var offen by remember { mutableStateOf(false) }; val t = e.lage().stichtag
    Abschnitt("Startkontakte", if (e.bekannte.size < 5) "Hinzufügen" else null, { offen = true }); T("Bis zu fünf politische Bekannte zum Start. Sie erscheinen im Spiel als Startbekanntschaft.", Schrift.klein, f.tinte2, Modifier.padding(bottom = 6.dp)); val l = e.bekannte.mapNotNull { Daten.personen[it.removePrefix(Katalog.VORSATZ)] }; if (l.isNotEmpty()) Chips { for (x in l) Chip(x.name, true) { e.bekannte.remove(Katalog.VORSATZ + x.id) } }
    if (offen) Blatt({ offen = false }, "Wen kennst du bereits?") { var q by remember { mutableStateOf("") }; Eingabe(q, { q = it }, "", hinweis = "Name suchen"); Spacer(Modifier.height(10.dp)); val bt = remember(t) { Daten.mandate.filter { it.gilt(t) }.map { it.person }.toSet() }; val treffer = remember(q, t) { Daten.personen.values.filter { it.id in bt && (q.isBlank() && Daten.amtszeiten.any { a -> a.person == it.id && a.gilt(t) && a.funktion.startsWith("PARTEIVORSITZ") } || q.length > 1 && it.name.contains(q, true)) }.take(12) }; if (treffer.isEmpty()) T("Mindestens zwei Buchstaben eingeben.", farbe = f.tinte2) else Block { treffer.forEachIndexed { i, x -> if (i > 0) Linie(); Zeile(x.name, Daten.mandat(x.id, t)?.let { m -> Inhalt.parteien.firstOrNull { it.id == m.partei }?.kurz ?: "parteilos" }) { val k = Katalog.VORSATZ + x.id; if (k !in e.bekannte && e.bekannte.size < 5) e.bekannte.add(k); offen = false } } } } }
private fun pid(e: Editor, id: String) = if (e.modus == Modus.FIKTIV) Inhalt.fiktivparteien[id]?.get(1) ?: id else id

@Composable
fun AussehenEditor(m: Modell, look: Int, onLook: (Int) -> Unit, foto: String?, onFoto: (String?) -> Unit, alter: Int) {
    val a = Aussehen.aus(look); val wahl = rememberBildwahl(m) { onFoto(it) }; fun n(haut: Int = a.haut, fr: Int = a.frisur, ha: Int = a.haar, br: Int = a.brille, st: Int = a.stoff, ba: Int = a.bart, ge: Int = a.gesicht) = onLook(Aussehen(haut, fr, ha, br, st, ba, ge, a.grund).code())
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { if (foto != null) DateiBild(foto, Modifier.size(132.dp).clip(CircleShape)) else AussehenBild(a, alter, 132.dp); Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) { Knopf(if (foto == null) "Eigenes Foto" else "Foto entfernen", art = "ruhig", symbol = Sym.Kamera) { if (foto == null) wahl() else onFoto(null) }; if (foto == null) Knopf("Würfeln", art = "ruhig", symbol = Sym.Neu) { onLook((0 until 7 * 12 * 8 * 4 * 8 * 4 * 3 * 6).random()) } } }
    if (foto == null) Aufklapp("Aussehen anpassen") { Regler("Hautton", a.haut + 1, { n(haut = it - 1) }, von = 1, bis = 7); T("Frisur", Schrift.klein, f.tinte2); Chips(Modifier.padding(vertical = 6.dp)) { FRISUREN.forEachIndexed { i, x -> Chip(x, a.frisur == i) { n(fr = i) } } }; Regler("Haarfarbe", a.haar + 1, { n(ha = it - 1) }, von = 1, bis = 8); Regler("Kleidung", a.stoff + 1, { n(st = it - 1) }, von = 1, bis = 8); Regler("Gesichtsform", a.gesicht + 1, { n(ge = it - 1) }, von = 1, bis = 3); Chips(Modifier.padding(top = 6.dp)) { listOf("Keine Brille", "Dunkel", "Rund", "Schmal").forEachIndexed { i, x -> Chip(x, a.brille == i) { n(br = i) } } }; Chips(Modifier.padding(top = 8.dp)) { listOf("Kein Bart", "Vollbart", "Schnurrbart", "Dreitagebart").forEachIndexed { i, x -> Chip(x, a.bart == i) { n(ba = i) } } } }
}
@Composable fun MehrfachWahl(alle: List<String>, wahl: MutableList<String>, max: Int) = Chips { for (x in alle) Chip(x, x in wahl) { if (x in wahl) wahl.remove(x) else { if (wahl.size >= max) wahl.removeAt(0); wahl.add(x) } } }

@Composable
private fun FigurSchritt(m: Modell, e: Editor) {
    var zufallBestaetigen by remember { mutableStateOf(false) }
    Knopf("Zufallsprofil erstellen", Modifier.fillMaxWidth(), "ruhig", Sym.Neu) {
        if (e.vor.isBlank() && e.nach.isBlank() && e.foto == null) e.zufallsprofil() else zufallBestaetigen = true
    }
    if (zufallBestaetigen) Bestaetigung("Neues Zufallsprofil?", "Name, Aussehen, Wohnort, Fähigkeiten und persönliche Angaben werden ersetzt. Szenario, politische Positionen und die Partnerfigur bleiben erhalten; die bisherige Parteiauswahl wird zurückgesetzt.", "Profil ersetzen", { zufallBestaetigen = false }) { e.zufallsprofil(); zufallBestaetigen = false }
    Spacer(Modifier.height(14.dp)); AussehenEditor(m, e.look, { e.look = it }, e.foto, { e.foto = it }, e.alter)
    Spacer(Modifier.height(14.dp)); Eingabe(e.vor, { e.vor = it }, "Vorname", max = 24); Spacer(Modifier.height(10.dp)); Eingabe(e.nach, { e.nach = it }, "Nachname", max = 28)
    Abschnitt("Geschlecht"); Chips { for (g in Geschlecht.entries) Chip(g.titel, e.geschlecht == g) { e.geschlecht = g } }
    Regler("Alter", e.alter, { e.alter = it }, Modifier.padding(top = 10.dp), von = 18, bis = 85, text = "${e.alter} Jahre")
    OrtWahl(e.gemeinde) { e.gemeinde = it; e.partei = null }
    Aufklapp("Beruf und Lebensumstände", "${berufstitel(e.geschlecht, BERUFE.first { it.id == e.beruf }.titel)}, ${BILDUNGSWEGE[e.bildung]}") { T("Beruf", Schrift.klein, f.tinte2); Chips(Modifier.padding(vertical = 6.dp)) { for (b in BERUFE) Chip(berufstitel(e.geschlecht, b.titel), e.beruf == b.id) { e.beruf = b.id } }; T(BERUFE.first { it.id == e.beruf }.let { "${it.gehalt.euro()} brutto im Monat, stärkt ${it.plus.titel}" }, Schrift.klein, f.tinte2); Spacer(Modifier.height(10.dp)); T("Bildungsweg", Schrift.klein, f.tinte2); Chips(Modifier.padding(vertical = 6.dp)) { BILDUNGSWEGE.forEachIndexed { i, b -> Chip(b, e.bildung == i) { e.bildung = i } } }; T("Wohnung", Schrift.klein, f.tinte2); Chips(Modifier.padding(vertical = 6.dp)) { for (w in Leben.WOHNUNGEN) Chip(w.titel, e.wohnung == w.id) { e.wohnung = w.id } }; Regler("Erspartes", e.erspartes, { e.erspartes = it }, von = 0, bis = 80000, text = e.erspartes.toDouble().euro(), schritt = 1000) }
    Aufklapp("Herkunft und Geburtstag", e.geb().text()) { Chips { for (x in listOf("deutsch", "deutsch und weitere", "andere (EU)", "andere (Nicht-EU)")) Chip(x, e.staat == x) { e.staat = x } }; if (!e.staat.startsWith("deutsch")) Hinweis("Ohne deutsche Staatsangehörigkeit sind Bundestags- und Landtagswahlen nicht möglich.", modifier = Modifier.padding(top = 8.dp)); Spacer(Modifier.height(10.dp)); Eingabe(e.herkunft, { e.herkunft = it }, "Herkunft und Geschichte (optional)", max = 160, mehrzeilig = true); Regler("Geburtsmonat", e.gebMonat, { e.gebMonat = it }, von = 1, bis = 12, text = tag(2024, e.gebMonat, 1).monatsname()); Regler("Geburtstag", e.gebTag, { e.gebTag = it }, von = 1, bis = 31) }
    if (e.frei) { Aufklapp("Fähigkeiten", "Freier Modus, keine Punktegrenze", true) { FreieRegler(Attr.entries.map { it.titel }, { e.attr[it] }) { k, v -> e.attr[k] = v } }
        Aufklapp("Wissen", "Sachkunde je Politikfeld") { FreieRegler(Feld.entries.map { it.titel }, { e.wissen[it] }) { k, v -> e.wissen[k] = v } } }
    else Aufklapp("Fähigkeiten", if (e.punkte >= 0) "${e.punkte} Punkte übrig" else "${-e.punkte} Punkte zu viel") { for (a in Attr.entries) Regler(a.titel, e.attr[a.ordinal], { v -> e.attr[a.ordinal] = v; while (e.punkte < 0) e.attr[a.ordinal]-- }, von = 25, bis = 75) }
    Aufklapp("Persönlichkeit", (e.zuege + e.werte).joinToString().ifBlank { "Charakter, Werte, Interessen" }) { T("Charakterzüge (bis 3)", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); MehrfachWahl(CHARAKTERZUEGE, e.zuege, 3); Spacer(Modifier.height(12.dp)); T("Werte (bis 3)", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); MehrfachWahl(WERTE, e.werte, 3); Spacer(Modifier.height(12.dp)); T("Interessen (bis 3)", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); MehrfachWahl(HOBBYS, e.hobbys, 3) }
}
/** Regler von 0 bis 100 ohne Budget, dazu alles auf einmal. */
@Composable
fun FreieRegler(namen: List<String>, wert: (Int) -> Int, setze: (Int, Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), Arrangement.spacedBy(8.dp)) { Knopf("Alle auf 100", Modifier.weight(1f), "ruhig") { namen.indices.forEach { setze(it, 100) } }; Knopf("Alle auf 50", Modifier.weight(1f), "ruhig") { namen.indices.forEach { setze(it, 50) } } }
    namen.forEachIndexed { k, n -> Regler(n, wert(k), { v -> setze(k, v) }) }
}
@Composable
fun OrtWahl(wahl: String, onWahl: (String) -> Unit) { var offen by remember { mutableStateOf(false) }; val g = Inhalt.gemeinden.first { it.id == wahl }; Abschnitt("Wohnort"); Block { Zeile(g.name, "${landname(g.land)} · ${g.ew.punkt()} Einwohner · Wahlkreis ${g.wk} ${Inhalt.wkNachNr[g.wk]?.name}", vorn = { Icon(Sym.Pin, f.akzent) }, pfeil = true) { offen = true } }
    if (offen) Blatt({ offen = false }, "Wohnort wählen") { var q by remember { mutableStateOf("") }; Eingabe(q, { q = it }, "", hinweis = "Ort oder Land suchen"); Spacer(Modifier.height(10.dp)); for ((l, gs) in Inhalt.gemeinden.filter { q.isBlank() || it.name.contains(q, true) || landname(it.land).contains(q, true) }.groupBy { it.land }.toSortedMap(compareBy { landname(it) })) { T(landname(l), Schrift.marke, f.tinte2, Modifier.padding(top = 12.dp, bottom = 4.dp)); Block { gs.forEachIndexed { i, x -> if (i > 0) Linie(); Zeile(x.name, wert = x.ew.punkt()) { onWahl(x.id); offen = false } } } } } }

@Composable
fun PositionsRegler(pos: MutableList<Int>, felder: IntRange = 0..13) { for (i in felder) { val x = Feld.entries[i]; Regler(x.titel, pos[i], { pos[i] = it }, von = -100, bis = 100, links = x.links, rechts = x.rechts, text = if (pos[i] < 0) "−${-pos[i]}" else if (pos[i] > 0) "+${pos[i]}" else "0", schritt = 5) } }

@Composable
private fun EinstiegSchritt(m: Modell, e: Editor) {
    Abschnitt("Wie beginnst du?"); for ((k, v) in STARTWEGE) Auswahl(v.first, v.second, e.weg == k) { e.weg = k }
    if (e.weg !in setOf("buerger", "gruendung")) { val land = Inhalt.gemeinden.first { it.id == e.gemeinde }.land; Abschnitt("Partei"); for (p in Inhalt.parteien.sortedByDescending { it.umfrage.getValue(e.datensatz()) }) { if (p.id == "son" || p.ab > e.datensatz() || p.id == "tge" && (land != "TH" || e.modus == Modus.FIKTIV) || p.id == "cdu" && land == "BY" || p.id == "csu" && land != "BY" || p.id == "ssw" && land != "SH" || p.gruendung > e.start() && e.modus != Modus.FIKTIV) continue; val fi = Inhalt.fiktivparteien[p.id]!!.takeIf { e.modus == Modus.FIKTIV }; val id = pid(e, p.id); Auswahl(fi?.get(3) ?: p.name, if (fi != null) "Fiktive Partei. Schwerpunkte: ${schwerpunkte(p.pos)}" else p.profil, e.partei == id, { val c = fi?.let { 0xFF000000 or it[4].toLong(16) } ?: p.farbe; Box(Modifier.width(66.dp).height(34.dp).clip(RundKlein).background(parteifarbe(c)), Alignment.Center) { T(fi?.get(2) ?: p.kurz, Schrift.marke, aufFarbe(parteifarbe(c)), zeilen = 1) } }) { e.partei = id; if (e.pos.all { it == 0 }) p.pos.forEachIndexed { i, v -> e.pos[i] = v } } } }
    if (e.weg == "gruendung") { Abschnitt("Deine Partei"); ParteiFormular(m, e.pe) }
    Aufklapp("Deine politischen Positionen", if (e.pos.all { it == 0 }) "Noch neutral" else "Unabhängig von deiner Partei") { T("Große Abstände zum Programm kosten Rückhalt in der Partei.", Schrift.klein, f.tinte2); PositionsRegler(e.pos) }
}
fun schwerpunkte(pos: IntArray) = pos.indices.sortedByDescending { kotlin.math.abs(pos[it]) }.take(3).joinToString { i -> Feld.entries[i].let { x -> if (pos[i] < 0) x.links else x.rechts } }

@Composable
fun ParteiFormular(m: Modell, p: ParteiEditor) {
    val logo = rememberBildwahl(m) { p.logo = it }; val rein = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) m.liesDatei(u, Speicher::liesPartei) { p.uebernimm(it) } }; val raus = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { u -> if (u != null) m.exportiere(u) { Speicher.schreibePartei(p.vorlage()) } }
    Row(verticalAlignment = Alignment.CenterVertically) { val c = parteifarbe(p.farbe); Box(Modifier.size(76.dp).clip(Rund).background(c), Alignment.Center) { if (p.logo != null) DateiBild(p.logo!!, Modifier.fillMaxSize()) else Icon(wappen(p.wappen), aufFarbe(c), 42.dp) }; Spacer(Modifier.width(14.dp)); Column { T(p.name.ifBlank { "Name der Partei" }, Schrift.kopf); T(p.kurz.ifBlank { "Kürzel" }, Schrift.klein, f.tinte2); if (p.slogan.isNotBlank()) T("„${p.slogan}“", Schrift.klein, f.tinte2) } }
    Spacer(Modifier.height(12.dp)); Eingabe(p.name, { p.name = it }, "Name", max = 48); Spacer(Modifier.height(10.dp)); Eingabe(p.kurz, { p.kurz = it }, "Kürzel", max = 8); Spacer(Modifier.height(10.dp)); Eingabe(p.slogan, { p.slogan = it }, "Leitspruch (optional)", max = 60)
    T("Farbe", Schrift.klein, f.tinte2, Modifier.padding(top = 12.dp, bottom = 6.dp)); Chips { for (c in PARTEIFARBEN) Box(Modifier.size(44.dp).clip(CircleShape).background(c.farbe()).border(3.dp, if (p.farbe == c) f.tinte else c.farbe(), CircleShape).clickable { p.farbe = c }.semantics { contentDescription = "Farbe ${PARTEIFARBEN.indexOf(c) + 1}" }) }
    T("Zeichen", Schrift.klein, f.tinte2, Modifier.padding(top = 12.dp, bottom = 6.dp)); Chips { WAPPEN.forEachIndexed { i, v -> Box(Modifier.size(48.dp).clip(RundKlein).background(if (p.wappen == i && p.logo == null) f.akzent else f.flaeche2).clickable { p.wappen = i; p.logo = null }.semantics { contentDescription = "Zeichen ${i + 1}" }, Alignment.Center) { Icon(v, if (p.wappen == i && p.logo == null) f.aufAkzent else f.tinte) } }; Knopf(if (p.logo == null) "Logo importieren" else "Logo entfernen", art = "ruhig", symbol = Sym.Bild) { if (p.logo == null) logo() else p.logo = null } }
    Aufklapp("Programm", if (p.prio.isEmpty()) "Positionen und drei Schwerpunkte" else p.prio.joinToString { Feld.entries[it].titel }, true) { T("Schwerpunkte (bis 3)", Schrift.klein, f.tinte2); Chips(Modifier.padding(vertical = 8.dp)) { for (x in Feld.entries) Chip(x.titel, x.ordinal in p.prio) { if (x.ordinal in p.prio) p.prio.remove(x.ordinal) else { if (p.prio.size >= 3) p.prio.removeAt(0); p.prio.add(x.ordinal) } } }; PositionsRegler(p.pos) }
    Aufklapp("Satzung und Team", "Beitrag ${p.beitrag} €, Amtszeit ${p.amtszeit} Jahre") { Regler("Monatsbeitrag", p.beitrag, { p.beitrag = it }, von = 0, bis = 40, text = "${p.beitrag} €"); Regler("Amtszeit des Vorstands", p.amtszeit, { p.amtszeit = it }, von = 1, bis = 4, text = "${p.amtszeit} Jahre"); Schalter("Delegiertenparteitage", p.delegierte, "Sonst stimmen alle Mitglieder ab") { p.delegierte = it }; Schalter("Paritätische Listen", p.quote) { p.quote = it }; Schalter("Mitgliederentscheid über Koalitionen", p.entscheid) { p.entscheid = it }; Eingabe(p.sitz, { p.sitz = it }, "Ort der Gründung (optional)", max = 40); Spacer(Modifier.height(8.dp)); Eingabe(p.team, { p.team = it }, "Gründungsteam, Namen mit Komma (optional)", max = 200); Spacer(Modifier.height(8.dp)); Eingabe(p.profil, { p.profil = it }, "Konkrete Forderungen (optional)", max = 400, mehrzeilig = true) }
    Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) { Knopf("Vorlage laden", Modifier.weight(1f), "ruhig") { m.systemauswahl { rein.launch(arrayOf("*/*")) } }; Knopf("Vorlage sichern", Modifier.weight(1f), "ruhig") { m.systemauswahl { raus.launch("Partei.politican-partei") } } }
}

@Composable
private fun PrivatSchritt(m: Modell, e: Editor) {
    Abschnitt("Beziehung"); for ((k, a, b) in listOf(Triple("single", "Single", "Lerne im Spiel jemanden kennen, wenn du möchtest."), Triple("partner", "Partnerin oder Partner erstellen", "Lege eine fiktive erwachsene Person an, vom ersten Treffen bis zur Ehe."), Triple("spaeter", "Später entscheiden", "Du kannst das jederzeit unter Privat nachholen."), Triple("aus", "Ohne Romantik", "Freundschaft und Familie bleiben Teil des Spiels."))) Auswahl(a, b, e.beziehung == k) { e.beziehung = k }
    if (e.beziehung == "partner") PartnerFormular(m, e.part)
}
@Composable
fun PartnerFormular(m: Modell, p: PartnerEditor) {
    Spacer(Modifier.height(16.dp)); AussehenEditor(m, p.look, { p.look = it }, p.foto, { p.foto = it }, p.alter); Spacer(Modifier.height(12.dp)); Eingabe(p.vor, { p.vor = it }, "Vorname", max = 24); Spacer(Modifier.height(10.dp)); Eingabe(p.nach, { p.nach = it }, "Nachname (optional)", max = 28)
    Abschnitt("Geschlecht"); Chips { for (g in Geschlecht.entries) Chip(g.titel, p.geschlecht == g) { p.geschlecht = g } }; Regler("Alter", p.alter, { p.alter = it }, von = 18, bis = 85, text = "${p.alter} Jahre")
    Abschnitt("Ihr seid"); Chips { for ((k, n) in listOf("fremd" to "Euch noch nie begegnet", "bekannt" to "Bekannt", "kollegium" to "Im selben Betrieb", "interesse" to "Politisch interessiert", "freundschaft" to "Gut befreundet", "beziehung" to "Ein Paar", "zusammen" to "Zusammenlebend", "verheiratet" to "Verheiratet")) Chip(n, p.stufe == k) { p.stufe = k } }
    Aufklapp("Mehr über die Person", "Beruf, Charakter, Hobbys") { Eingabe(p.beruf, { p.beruf = it }, "Beruf", max = 40); Spacer(Modifier.height(10.dp)); T("Charakterzüge", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); MehrfachWahl(CHARAKTERZUEGE, p.zuege, 3); Spacer(Modifier.height(10.dp)); T("Hobbys", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); MehrfachWahl(HOBBYS, p.hobbys, 3); Spacer(Modifier.height(10.dp)); T("Werte", Schrift.klein, f.tinte2); Spacer(Modifier.height(6.dp)); MehrfachWahl(WERTE, p.werte, 3); Spacer(Modifier.height(10.dp)); T("Verhältnis zur Politik", Schrift.klein, f.tinte2); Chips(Modifier.padding(top = 6.dp)) { for (x in listOf("unpolitisch", "interessiert", "engagiert", "skeptisch gegenüber Parteien")) Chip(x, p.haltung == x) { p.haltung = x } } }
    Aufklapp("Eure Geschichte", p.geschichte.ifBlank { "Wie habt ihr euch kennengelernt?" }.take(60)) { Eingabe(p.geschichte, { p.geschichte = it }, "Frei erzählt", max = 240, mehrzeilig = true) }
}

@Composable
private fun Zusammenfassung(e: Editor) { val g = Inhalt.gemeinden.first { it.id == e.gemeinde }
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) { if (e.foto != null) DateiBild(e.foto!!, Modifier.size(112.dp).clip(CircleShape)) else AussehenBild(Aussehen.aus(e.look), e.alter, 112.dp); Spacer(Modifier.height(10.dp)); T("${e.vor} ${e.nach}", Schrift.gross, mitte = true); T("${e.alter} Jahre, ${berufstitel(e.geschlecht, BERUFE.first { it.id == e.beruf }.titel)}, ${g.name}", farbe = f.tinte2, mitte = true) }
    Spacer(Modifier.height(16.dp)); Block { Zeile("Start", "${e.start().text()} · ${e.modus.titel}", vorn = { Icon(Sym.Kalender, f.akzent) }); Linie(50.dp); Zeile("Einstieg", STARTWEGE[e.weg]?.first + (when { e.weg == "gruendung" -> ": ${e.pe.name}"; e.partei != null && e.weg != "buerger" -> ": " + (if (e.modus == Modus.FIKTIV) Inhalt.fiktivparteien.values.firstOrNull { it[1] == e.partei }?.get(3) else Inhalt.parteien.firstOrNull { it.id == e.partei }?.name); else -> "" }), vorn = { Icon(Sym.Fahne, f.akzent) }); Linie(50.dp); Zeile("Privatleben", when (e.beziehung) { "partner" -> "${e.part.vor} ist Teil deines Lebens"; "single" -> "Single"; "aus" -> "Ohne Romantik"; else -> "Entscheidest du später" }, vorn = { Icon(Sym.Privat, f.akzent) }); Linie(50.dp); Zeile("Schwierigkeit", e.schwer.titel + if (e.frei) ", freier Modus" else "", vorn = { Icon(Sym.Regler, f.akzent) }) }
    if (e.modus != Modus.HISTORISCH || Daten.lagen.none { it.stichtag == e.start() }) { Spacer(Modifier.height(12.dp)); Hinweis("Alternativgeschichte: Dieser Start weicht von den belegten Daten ab.") }
}
