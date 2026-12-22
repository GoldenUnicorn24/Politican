package de.politican.sim

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class DatenTest {
    @Test fun `Massnahmen sind vollstaendig und eindeutig`() { val m = Inhalt.massnahmen; assertTrue("${m.size}", m.size >= 80); assertEquals(m.size, m.map { it.id }.toSet().size); m.forEach { x -> assertTrue(x.id, x.ressort in RESSORTS && x.linien.isNotEmpty() && x.wirkungen.isNotEmpty() && x.text.length > 20 && x.chance.isNotBlank() && x.gefahr.isNotBlank() && x.risiko in 0..100); x.wirkungen.forEach { w -> assertTrue("${x.id} ${w.groesse}", w.monate > 0 && (Ind.entries.any { it.name == w.groesse } || Parlamente.groesse(w.groesse) != w.groesse)) } } }
    @Test fun `Ereignisse sind verschieden, gueltig und folgenreich`() {
        val e = Inhalt.ereignisse; assertTrue("${e.size}", e.size >= 150); assertEquals(e.size, e.map { it.id }.toSet().size); assertEquals("Doppelte Texte", e.size, e.map { it.text }.toSet().size); assertEquals(e.size, e.map { it.titel }.toSet().size)
        val s = Neu.spiel().s; for (x in e) { assertTrue(x.id, x.optionen.size in 2..4 && x.titel.length < 60); for (o in x.optionen) { assertTrue("${x.id}: ${o.effekt}", Story.gueltig(o.effekt)); assertTrue("${x.id}: ${o.fehl}", Story.gueltig(o.fehl)); assertTrue(x.id, o.ergebnis.isNotBlank()); if (o.probe.isNotEmpty()) { Attr.valueOf(o.probe.substringBefore(":")); assertTrue(x.id, o.fehltext.isNotBlank()) } }; assertTrue("${x.id} ohne Folgen", x.optionen.any { it.effekt.isNotBlank() })
            x.bedingungen.forEach { b -> Story.erfuellt(s, b) } }
        assertTrue("Alle Folgeketten erreichbar", e.filter { it.nurKette }.all { k -> e.any { x -> x.optionen.any { (it.effekt + it.fehl).contains("kette:${k.id}@") } } || k.id in setOf("krise_wirtschaft", "boom_wirtschaft", "welt_krise") })
        assertTrue(e.groupingBy { it.art }.eachCount().size >= 10)
    }
    @Test fun `Politische Daten sind konsistent`() {
        assertEquals(299, Inhalt.wahlkreise.size); assertEquals((1..299).toList(), Inhalt.wahlkreise.map { it.nr }.sorted()); assertEquals(16, Inhalt.wahlkreise.map { it.land }.toSet().size); assertEquals(299, Inhalt.karteDe.wahlkreise.size); assertEquals(16, Inhalt.karteDe.laender.size)
        Inhalt.wahlkreise.forEach { w -> assertTrue(w.wb > 0 && w.ew > 0 && w.zweit.values.all { it >= 0 } && w.waehler <= w.wb) }
        for (j in listOf(2024, 2025)) { val l = Inhalt.landtage.filter { j in it.jahre }; assertEquals(16, l.size); l.forEach { assertTrue(it.land, it.prozent.values.sum() <= 100.5 && it.regierung.all { p -> p in it.sitze } && it.wahl < tag(j, 1, 1) && it.naechste > tag(j, 1, 1)) } }
        Inhalt.gemeinden.forEach { g -> assertEquals(g.name, g.land, Inhalt.wkNachNr.getValue(g.wk).land) }; assertEquals(Inhalt.gemeinden.size, Inhalt.gemeinden.map { it.id }.toSet().size)
        val a = Inhalt.amtsinhaber; assertEquals(a.size, a.map { it.id }.toSet().size); assertTrue(a.size >= 85); val f = a.flatMap { it.f24.split(",") }.filter { it.startsWith("MINISTER:") }; assertEquals("Ressorts 2024", RESSORTS.keys, f.map { it.substringAfter(":") }.toSet()); assertEquals(RESSORTS.keys, a.flatMap { it.f25.split(",") }.filter { it.startsWith("MINISTER:") }.map { it.substringAfter(":") }.toSet())
        for (j in listOf(true, false)) assertEquals(16, a.flatMap { (if (j) it.f24 else it.f25).split(",") }.count { it.startsWith("MP:") })
    }
    @Test fun `Weltdaten sind plausibel`() { val w = Inhalt.welt; assertTrue(w.size >= 195); assertEquals(27, w.count { it.eu }); assertEquals(31, w.count { it.nato }); assertTrue(w.count { it.kern } >= 60); w.forEach { assertTrue(it.iso, it.ew > 0 && it.bip > 0 && it.hauptstadt.isNotBlank() && it.iso2.length == 2 && it.iso in Inhalt.karteWelt.laender); if (it.eu || it.nato) assertTrue(it.iso, it.kern || it.iso == "DEU") } }
    @Test fun `Bilder Flaggen und Nachweise sind vollstaendig`() {
        val a = File("../app/src/main/assets"); val m = Inhalt.json.parseToJsonElement(File(a, "assets_manifest.json").readText()) as kotlinx.serialization.json.JsonObject; val img = File(a, "img").listFiles()!!.map { it.nameWithoutExtension }.toSet()
        assertTrue(img.size >= 50); val portraets = File(a, "portraits").listFiles()!!.map { "portrait_" + it.nameWithoutExtension }.toSet()
        assertEquals(Inhalt.amtsinhaber.map { "portrait_" + it.id }.toSet(), portraets); assertEquals(img + portraets, m.keys)
        m.forEach { (k, v) -> val o = v as kotlinx.serialization.json.JsonObject; for (f in listOf("motiv", "quelle", "autor", "lizenz")) assertTrue("$k $f", o[f].toString().trim('"').length > 2) }
        Inhalt.welt.forEach { assertTrue(it.iso, File(a, "flags/${it.iso2}.webp").exists()) }; Inhalt.ereignisse.filter { it.bild.isNotEmpty() }.forEach { assertTrue("${it.id} ${it.bild}", it.bild in img) }; Waehler.laender.forEach { assertTrue("landtag_$it" in img) }
        Inhalt.massnahmen.forEach { assertTrue(Medien.bildFuer(it.ressort) in img) }
    }
    @Test fun `Gespraeche und Glossar`() { assertTrue(Inhalt.chat.sumOf { it.texte.size } >= 170); assertTrue(Inhalt.glossar.size >= 25); for (a in listOf("smalltalk", "alltag", "position", "thema", "unterstuetzung+", "unterstuetzung-nein", "treffen+", "treffen-nein", "rat", "dank", "lob", "entschuldigung", "zuneigung", "kritik", "angriff", "lage", "auftrag", "presse+", "presse-nein", "offen", "frage", "abschied")) assertTrue(a, Inhalt.chat.any { it.absicht == a && it.kreis == "*" }) }

    @Test fun laendernamenGehoerenZumMutterland() {
        for ((iso, n) in mapOf("FRA" to "Frankreich", "AUS" to "Australien", "BRA" to "Brasilien", "USA" to "USA", "GBR" to "Großbritannien", "NLD" to "Niederlande", "DNK" to "Dänemark", "ESP" to "Spanien", "NZL" to "Neuseeland", "PRT" to "Portugal", "NOR" to "Norwegen", "CHL" to "Chile", "IND" to "Indien")) assertEquals(n, Inhalt.weltNachIso.getValue(iso).name)
        // Umriss des Mutterlands muss auf der Karte liegen, nicht nur ein Außengebiet.
        fun breite(iso: String): Int { val x = Inhalt.karteWelt.laender.getValue(iso).flatMap { r -> r.split(' ').map { it.substringBefore(',').toInt() } }; return x.max() - x.min() }
        assertTrue(breite("FRA") > 60); assertTrue(breite("AUS") > 300); assertTrue(breite("BRA") > 300)
    }
    @Test fun feiertage() {
        assertEquals(tag(2024, 3, 31), ostern(2024)); assertEquals(tag(2025, 4, 20), ostern(2025)); assertEquals(tag(2038, 4, 25), ostern(2038))
        assertEquals("Neujahr", tag(2024, 1, 1).feiertag()); assertEquals("Christi Himmelfahrt", tag(2024, 5, 9).feiertag()); assertFalse(tag(2024, 1, 1).arbeitstag); assertTrue(tag(2024, 1, 2).arbeitstag)
    }
    @Test fun zahlenformat() { assertEquals("−0,3", (-0.3).zahl()); assertEquals("0,0", (-0.01).zahl()); assertEquals("−1.250 €", (-1250.0).euro()) }
    @Test fun sandboxKanzleramtHatPassendesKabinett() {
        for (x in listOf("cdu", "spd", "gru", "fdp")) { val s = Neu.spiel(4, partei = x, modus = Modus.SANDBOX, startamt = "KANZLER").s; val r = s.regierungen.getValue("BT"); assertEquals(x, r.parteien.first()); assertEquals(ICH, s.kanzler()!!.id)
            for (k in RESSORTS.keys - "kanzleramt") assertTrue("$x $k", s.inhaber(AmtTyp.MINISTER, k)!!.partei in r.parteien)
            assertTrue(x, r.parteien.sumOf { s.parlamente.getValue("BT").sitze[it] ?: 0 } >= s.parlamente.getValue("BT").mehrheit) }
    }
    @Test fun vorlaeufigeHaushaltsfuehrungEndet() { val g = Neu.spiel(8); val b = Bot(g); b.jahre(1); assertEquals(g.s.tag.toString(), "beschlossen", g.s.wirtschaft.haushaltsstatus.takeIf { it == "beschlossen" } ?: g.s.vorlagen.filter { it.haushalt != null }.joinToString { "${it.haushalt!!.jahr} ${it.stufe}" }) }
}
