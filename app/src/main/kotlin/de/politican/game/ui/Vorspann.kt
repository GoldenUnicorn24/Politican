package de.politican.game.ui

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import de.politican.game.*
import de.politican.game.design.*
import de.politican.sim.*
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Composable
fun Vorspann(m: Modell, z: Ziel) = when (z) { Ziel.Neu -> NeuesSpielSeite(m); Ziel.Staende -> StaendeSeite(m); Ziel.Optionen -> OptionenSeite(m); Ziel.Ki -> KiSeite(m); Ziel.Quellen -> QuellenSeite(m); Ziel.Glossar -> GlossarSeite(m); Ziel.Datenstand -> DatenstandSeite(m, m.spiel?.s); else -> Startseite(m) }

/** Wort-Bild-Marke: Halbkreis eines Plenums über dem Namen. */
@Composable
fun Marke(farbe: Color, akzent: Color, modifier: Modifier = Modifier) = androidx.compose.foundation.Canvas(modifier.size(64.dp, 36.dp).semantics { contentDescription = "Politican" }) {
    val c = androidx.compose.ui.geometry.Offset(size.width / 2, size.height * 0.96f); for ((i, r) in listOf(0.42f, 0.68f, 0.94f).withIndex()) { val n = 4 + i * 3; for (k in 0 until n) { val w = Math.PI - Math.PI * k / (n - 1); val an = k.toFloat() / (n - 1); drawCircle(if (an in 0.55f..0.80f) akzent else farbe, size.height * 0.085f, androidx.compose.ui.geometry.Offset(c.x + (size.width / 2 * r * kotlin.math.cos(w)).toFloat(), c.y - (size.height * 0.92f * r * kotlin.math.sin(w)).toFloat())) } }
}

@Composable
private fun Startseite(m: Modell) = Box(Modifier.fillMaxSize().background(Color(0xFF0B1322))) {
    AssetBild("img/berlin.webp", Modifier.fillMaxWidth().fillMaxHeight(0.62f), ContentScale.Crop); Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color(0x550B1322), 0.30f to Color(0x330B1322), 0.58f to Color(0xFF0B1322))))
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(22.dp), Arrangement.Bottom) {
        Spacer(Modifier.height(170.dp)); Marke(Color.White, Color(0xFF63C6AC)); Spacer(Modifier.height(12.dp)); T("Politican", Schrift.gross.copy(fontSize = Schrift.gross.fontSize * 1.5f, lineHeight = Schrift.gross.lineHeight * 1.5f), Color.White); T("Ein politisches Leben, vom ersten Treffen im Ortsverein bis ins Kanzleramt.", Schrift.lesen, Color(0xFFC5D0E2)); Spacer(Modifier.height(24.dp))
        val l = m.staende.firstOrNull(); CompositionLocalProvider(LocalFarben provides Dunkel) {
            if (l != null) Row(Modifier.fillMaxWidth().clip(Rund).background(Dunkel.akzent).clickable { m.lade(l.uuid) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { if (l.foto != null) DateiBild(l.foto, Modifier.size(50.dp).clip(CircleShape)) else AussehenBild(Aussehen.aus(l.look), l.alter, 50.dp); Spacer(Modifier.width(13.dp)); Column(Modifier.weight(1f)) { T("Fortsetzen", Schrift.kopf, Dunkel.aufAkzent); T("${l.name} · ${l.datum}", Schrift.klein, Dunkel.aufAkzent, zeilen = 1); T(l.amt, Schrift.klein, Dunkel.aufAkzent.copy(alpha = 0.8f), zeilen = 1) }; Icon(Sym.Start, Dunkel.aufAkzent) }
            Spacer(Modifier.height(10.dp)); val neu = Daten.lagen.first(); Row(Modifier.fillMaxWidth().clip(Rund).background(if (l == null) Dunkel.akzent else Dunkel.flaeche2).clickable(role = androidx.compose.ui.semantics.Role.Button) { m.zu(Ziel.Neu) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) { val c = if (l == null) Dunkel.aufAkzent else Dunkel.tinte; Icon(Sym.Plus, c); Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) { T("Neue Laufbahn beginnen", Schrift.kopf, c); T("Mit dem Datenstand vom ${neu.stichtag.text()} oder früher", Schrift.klein, c.copy(alpha = 0.85f)) } }; Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) { Knopf("Spielstände", Modifier.weight(1f), "ruhig") { m.zu(Ziel.Staende) }; Knopf("Einstellungen", Modifier.weight(1f), "ruhig") { m.zu(Ziel.Optionen) } }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), Arrangement.Center) { Knopf("Daten, Modell und Quellen", art = "text") { m.zu(Ziel.Datenstand) } }
            T("Fiktive Alternativsimulation. Keine Wahlprognose und keine Aussage über künftiges Verhalten realer Personen. Läuft vollständig offline.", Schrift.klein, Color(0xFF93A2BC), mitte = true, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun StaendeSeite(m: Modell) {
    var wahl by remember { mutableStateOf<Kopfdaten?>(null) }; var name by remember { mutableStateOf("") }; var loeschen by remember { mutableStateOf(false) }; var original by remember { mutableStateOf(false) }
    val rein = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) m.importiere(u) }; val raus = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { u -> val w = wahl; if (u != null && w != null) { val o = original; m.exportiere(u) { (if (o) m.ablage.original(w.uuid) else null) ?: m.ablage.roh(w.uuid) } }; original = false; wahl = null }
    Seite(m, "Spielstände", "Automatisch gespeichert, beliebig viele", { SymbolKnopf(Sym.Laden, "Importieren") { m.systemauswahl { rein.launch(arrayOf("*/*")) } } }) {
        if (m.staende.isEmpty()) item { Leer(Sym.Diskette, "Noch keine Laufbahn", "Beginne eine neue oder importiere einen Spielstand.", "Neue Laufbahn") { m.zu(Ziel.Neu) } }
        item { if (m.staende.isNotEmpty()) Block { m.staende.forEachIndexed { i, k -> if (i > 0) Linie(76.dp); Zeile(k.titel, "${k.datum} · ${k.partei}\n${k.amt}", vorn = { if (k.foto != null) DateiBild(k.foto, Modifier.size(46.dp).clip(CircleShape)) else AussehenBild(Aussehen.aus(k.look), k.alter, 46.dp) }, hinten = { SymbolKnopf(Sym.Punkte, "Optionen zu ${k.titel}") { wahl = k; name = k.titel; loeschen = false } }) { m.lade(k.uuid) } } } }
        if (m.spiel != null) item { Spacer(Modifier.height(16.dp)); Knopf("Jetzt speichern", Modifier.fillMaxWidth(), "ruhig", Sym.Diskette) { m.speichern(); m.melde("Gespeichert.") } }
        item { Spacer(Modifier.height(14.dp)); Hinweis("Jeder Stand hat eine Sicherheitskopie der vorherigen Fassung. Mit dem Export kannst du Stände auf ein anderes Gerät übertragen. Importierte Fotos bleiben auf diesem Gerät.") }
    }
    wahl?.let { w -> Blatt({ wahl = null }, w.titel) { Eingabe(name, { name = it }, "Name des Spielstands", max = 40); Spacer(Modifier.height(8.dp)); Knopf("Umbenennen", Modifier.fillMaxWidth(), "ruhig", aktiv = name.isNotBlank() && name != w.titel) { m.benenne(w.uuid, name); wahl = null }; Spacer(Modifier.height(12.dp)); Block { Zeile("Kopie anlegen", vorn = { Icon(Sym.Archiv, f.akzent) }) { m.dupliziere(w.uuid); wahl = null }; Linie(50.dp); Zeile("Als Datei exportieren", vorn = { Icon(Sym.Hochladen, f.akzent) }) { m.systemauswahl { raus.launch("Politican_${w.name.replace(" ", "_")}.politican") } }; val org = remember(w.uuid) { m.ablage.hatOriginal(w.uuid) }; if (org) { Linie(50.dp); Zeile("Fassung vor dem Update exportieren", "Läuft auch in der älteren Version", vorn = { Icon(Sym.Uhr, f.akzent) }) { original = true; m.systemauswahl { raus.launch("Politican_${w.name.replace(" ", "_")}_vor_Update.politican") } } } }; Spacer(Modifier.height(12.dp)); Knopf(if (loeschen) "Wirklich endgültig löschen" else "Löschen", Modifier.fillMaxWidth(), "gefahr", Sym.Eimer) { if (loeschen) { m.loesche(w.uuid); wahl = null } else loeschen = true } } }
}

@Composable
private fun OptionenSeite(m: Modell) { val o = m.optionen; var bilder by remember { mutableStateOf(false) }
    fun neu(modus: String = o.modus, text: Float = o.text, ruhig: Boolean = o.ruhig, ton: Boolean = o.ton, hilfen: Boolean = o.hilfen, hinweise: String = o.hinweise) = m.setze(o.copy(modus = modus, text = text, ruhig = ruhig, ton = ton, hilfen = hilfen, hinweise = hinweise))
    Seite(m, "Einstellungen") {
        item { Abschnitt("Darstellung"); Chips { for ((k, n) in listOf("system" to "Wie System", "hell" to "Hell", "dunkel" to "Dunkel")) Chip(n, o.modus == k) { neu(modus = k) } }; Regler("Textgröße", (o.text * 100).toInt(), { neu(text = it / 100f) }, von = 85, bis = 140, text = "${(o.text * 100).toInt()} %", schritt = 5) }
        item { Abschnitt("Nachrichtenhinweise"); T("Bestimmt, was am Zeitungssymbol gezählt wird. Entscheidungen erscheinen immer.", Schrift.klein, f.tinte2, Modifier.padding(bottom = 6.dp)); Chips { for ((k, n) in listOf("alle" to "Alle", "wichtig" to "Nur wichtige", "keine" to "Keine")) Chip(n, o.hinweise == k) { neu(hinweise = k) } }; Spacer(Modifier.height(16.dp)) }
        item { Block { Schalter("Bewegung reduzieren", o.ruhig, "Übergänge und Animationen ausschalten") { neu(ruhig = it) }; Linie(); Schalter("Töne", o.ton, "Kurze Rückmeldung bei Entscheidungen") { neu(ton = it) }; Linie(); Schalter("Hilfen anzeigen", o.hilfen, "Kurze Erklärungen beim ersten Besuch") { neu(hilfen = it) } } }
        m.spiel?.let { g -> val d = g.s.ich.delegation; item { Abschnitt("Dieses Spiel"); Block { Schalter("Termine automatisch wahrnehmen", "termine" in d) { m.tu(Befehl.Delegation("termine", it), still = true) }; Linie(); Schalter("Abstimmungen nach Fraktionslinie", "abstimmungen" in d, "Dein Team stimmt für dich ab") { m.tu(Befehl.Delegation("abstimmungen", it)) }; Linie(); Schalter("Kabinettsvorlagen freigeben", "kabinettsvorlagen" in d, "Nur im Kanzleramt") { m.tu(Befehl.Delegation("kabinettsvorlagen", it)) }; Linie(); Schalter("Haushalt vom Haus aufstellen lassen", "haushalt" in d) { m.tu(Befehl.Delegation("haushalt", it)) }; Linie(); Schalter("Romantische Begegnungen", g.s.ich.romantik) { m.tu(Befehl.Romantik(it)) } }; T("Schwierigkeit: ${g.s.szenario.schwierigkeit.titel} · Seed ${g.s.seed}", Schrift.klein, f.tinte2, Modifier.padding(8.dp)) } }
        item { Abschnitt("Gespräche"); Block { Zeile("Sprachmodell auf dem Gerät", m.ki.kurztext(o), vorn = { Icon(Sym.Kontakte, f.akzent) }, pfeil = true) { m.zu(Ziel.Ki) } } }
        item { Abschnitt("Privatsphäre"); Block(innen = 16.dp) { T("Politican hat keine Internetberechtigung. Bilder und Spielstände liegen nur im privaten Speicher dieser App, bis du sie selbst exportierst.", Schrift.klein, f.tinte2); Spacer(Modifier.height(12.dp)); Knopf(if (bilder) "Wirklich alle eigenen Bilder löschen" else "Eigene Bilder löschen", Modifier.fillMaxWidth(), "gefahr") { if (bilder) { m.bilderLoeschen(); bilder = false } else bilder = true } } }
        item { Abschnitt("Über"); Block { Zeile("Version", wert = BuildConfig.VERSION_NAME); Linie(); Zeile("Begriffe erklärt", pfeil = true) { m.zu(Ziel.Glossar) }; Linie(); Zeile("Daten und Modell", pfeil = true) { m.zu(Ziel.Datenstand) }; Linie(); Zeile("Quellen und Lizenzen", pfeil = true) { m.zu(Ziel.Quellen) } } }
    }
}

@Composable
private fun GlossarSeite(m: Modell) { var q by rememberSaveable { mutableStateOf("") }; Seite(m, "Begriffe erklärt") { item { Eingabe(q, { q = it }, "", hinweis = "Begriff suchen"); Spacer(Modifier.height(12.dp)) }; val l = Inhalt.glossar.filter { q.isBlank() || it.first.contains(q, true) || it.second.contains(q, true) }; if (l.isEmpty()) item { Leer(Sym.Suche, "Nichts gefunden", "Versuche einen anderen Begriff.") }; items(l.size) { i -> Column(Modifier.padding(vertical = 9.dp)) { T(l[i].first, Schrift.kopf); T(l[i].second, farbe = f.tinte2, modifier = Modifier.padding(top = 3.dp)) } } } }

class Nachweis(val motiv: String, val autor: String, val lizenz: String, val quelle: String, val datei: String)
@Composable
private fun QuellenSeite(m: Modell) { val c = LocalContext.current; val l = remember { runCatching { Inhalt.json.parseToJsonElement(c.assets.open("assets_manifest.json").use { it.readBytes().toString(Charsets.UTF_8) }).jsonObject.values.map { it.jsonObject }.map { o -> fun g(k: String) = o[k]?.jsonPrimitive?.content ?: ""
        Nachweis(g("motiv"), g("autor"), g("lizenz"), g("quelle"), g("datei")) } }.getOrDefault(emptyList()) }
    Seite(m, "Quellen und Lizenzen") {
        item { Hinweis("Politican ist eine Alternativsimulation. Reale Personen erscheinen nur mit öffentlich dokumentierten Ämtern zum Startdatum. Alles, was danach geschieht, alle Dialoge und alle Werte sind erfunden oder modelliert.") }
        item { Abschnitt("Daten"); Block { for ((i, x) in listOf("Wahlergebnisse, Wahlkreise, Strukturdaten" to "Die Bundeswahlleiterin, Wiesbaden 2024/2025. Datenlizenz Deutschland – Namensnennung – Version 2.0. Wahl 2025: endgültiges Ergebnis. Wahl 2021: umgerechnet auf die Wahlkreise 2025. Geometrie vereinfacht; Verwaltungsgrenzen © GeoBasis-DE / BKG 2024.", "Weltkarte" to "Natural Earth, 1:10 Mio., Fassung mit deutscher Sichtweise, gemeinfrei. Geometrie vereinfacht.", "Länderdaten" to "Weltbank, World Development Indicators (CC BY 4.0), Berichtsjahre 2022 bis 2025 je nach Startdatum. Hauptstädte und Regierungsspitzen: Wikidata (CC0), in Teilen von Hand geprüft.", "Abgeordnete und Ämter" to "Deutscher Bundestag (Stammdaten aller Abgeordneten, Ausschüsse), Bundesrat (Mitgliederliste), Bundesregierung, Landtage, Veröffentlichungen der Parteien, Wikidata (CC0).", "Haushalt und Wirtschaft" to "Eurostat, Statistisches Bundesamt, Bundesagentur für Arbeit, Europäische Zentralbank, Deutscher Bundestag (Haushalte 2026 und 2027). Zeitraum und Einordnung je Zahl unter „Daten und Modell“. Verlauf: Modell.", "Umfragen zum Start" to "Arithmetisches Mittel der letzten Erhebung von sieben bis acht Instituten vor dem jeweiligen Stichtag.", "Parteipositionen" to "Eigene, vereinfachte Modellwerte. Keine amtlichen Angaben der Parteien.").withIndex()) { if (i > 0) Linie(); Column(Modifier.padding(14.dp)) { T(x.first, Schrift.zeile); T(x.second, Schrift.klein, f.tinte2) } } } }
        item { Abschnitt("Schriften, Symbole, Software"); Block(innen = 14.dp) { T("Newsreader und Schibsted Grotesk: SIL Open Font License 1.1. Phosphor Icons 2.1 und flag-icons 7: MIT-Lizenz. Kotlin, kotlinx, AndroidX, Jetpack Compose und LiteRT-LM: Apache-Lizenz 2.0. Sprachmodell Gemma 4 von Google DeepMind, nur wenn du es selbst lädst: Apache-Lizenz 2.0. Porträts fiktiver Personen werden in der App gezeichnet.", Schrift.klein, f.tinte2) } }
        item { Abschnitt("Fotos (${l.size})"); T("Alle Fotos wurden verkleinert und in WebP umgewandelt. Lizenztexte: creativecommons.org/licenses und artlibre.org.", Schrift.klein, f.tinte2) }
        items(l.size) { i -> val x = l[i]; Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) { AssetBild(x.datei, Modifier.size(84.dp, 58.dp).clip(RundKlein)); Spacer(Modifier.width(12.dp)); Column { T(x.motiv, Schrift.zeile); T("${x.autor} · ${x.lizenz}", Schrift.klein, f.tinte2); T(x.quelle.removePrefix("https://"), Schrift.marke, f.tinte2, zeilen = 2) } } }
    }
}
