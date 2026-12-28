package de.politican.sim

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Datierte Ausgangslagen: keine Zukunftsdaten, korrekte Personen und Sitze, amtliche Wahlergebnisse. */
class SzenarioTest {
    private fun start(ds: Int, tag: Tag = Daten.lage(ds).stichtag, seed: Long = 5, modus: Modus = Modus.HISTORISCH, partei: String = if (modus == Modus.FIKTIV) Inhalt.fiktivparteien.getValue("spd")[1] else "spd") =
        Spiel(Start.neu(NeuesSpiel(Szenario(modus, tag, ds), seed, "Alex", "Muster", tag(1978, 5, 4), Geschlecht.W, "HH-hamburgaltona", partei = partei)))
    private fun wer(s: Spielstand, typ: AmtTyp, ref: String = "") = s.aemter.filter { it.typ == typ && it.ref == ref }.mapNotNull { s.personen[it.person]?.nach }.sorted()

    @Test fun `Amtsinhaber stimmen je Stichtag`() {
        val a = start(2024).s; val b = start(2025).s; val c = start(202505).s; val d = start(202612).s
        for (s in listOf(a, b, c, d)) assertEquals(s.szenario.start, s.tag)
        assertEquals(listOf("Scholz"), wer(a, AmtTyp.KANZLER)); assertEquals(listOf("Lindner"), wer(a, AmtTyp.MINISTER, "finanzen")); assertEquals(listOf("Habeck"), wer(a, AmtTyp.VIZEKANZLER))
        assertEquals(listOf("Scholz"), wer(b, AmtTyp.KANZLER)); assertEquals(listOf("Kukies"), wer(b, AmtTyp.MINISTER, "finanzen"))
        for (s in listOf(c, d)) { assertEquals(listOf("Merz"), wer(s, AmtTyp.KANZLER)); assertEquals(listOf("Klingbeil"), wer(s, AmtTyp.MINISTER, "finanzen")); assertEquals(listOf("cdu", "csu", "spd"), s.regierungen.getValue("BT").parteien) }
        assertEquals(listOf("Warken"), wer(c, AmtTyp.MINISTER, "gesundheit")); assertEquals(listOf("Linnemann"), wer(d, AmtTyp.MINISTER, "gesundheit"))
        assertEquals(listOf("Haseloff"), wer(a, AmtTyp.MP, "ST")); assertEquals(listOf("Siegmund"), wer(d, AmtTyp.MP, "ST")); assertEquals(listOf("Özdemir"), wer(d, AmtTyp.MP, "BW"))
        assertEquals(listOf("Chrupalla", "Weidel"), wer(d, AmtTyp.PARTEIVORSITZ, "afd")); assertEquals(listOf("Lindner"), wer(a, AmtTyp.PARTEIVORSITZ, "fdp")); assertEquals(listOf("Kubicki"), wer(d, AmtTyp.PARTEIVORSITZ, "fdp"))
        assertTrue(d.personen.values.none { it.nach == "Aiwanger" })
    }

    @Test fun `Kein Datum und keine Partei aus der Zukunft`() {
        for (l in Daten.lagen) {
            val s = start(l.id).s
            assertTrue(s.wahlen.all { it.tag < l.stichtag }); assertTrue(s.umfragen.all { it.tag <= l.stichtag }); assertTrue(s.wahltermine.all { it.tag > l.stichtag })
            assertTrue(s.parteien.values.filter { it.aktiv }.all { it.gruendung <= l.stichtag })
            assertEquals(l.id == 202612, "tge" in s.parteien)
            assertEquals(l.id >= 202505, s.wahlen.any { it.id == "h_bt25" })
            Daten.aemterAm(l.stichtag).forEach { assertTrue(it.funktion, it.von <= l.stichtag) }
        }
        assertFalse(start(2024).s.parteien.getValue("bsw").aktiv)
    }

    @Test fun `Bundestag stimmt mit den Stammdaten ueberein`() {
        val c = start(202505).s.parlamente.getValue("BT").sitze
        for ((p, n) in Start.SITZE_2025) assertTrue("$p ${c[p]}", kotlin.math.abs((c[p] ?: 0) - n) <= 1)
        for (l in Daten.lagen) { val bt = start(l.id).s.parlamente.getValue("BT"); assertTrue("${l.id} ${bt.gesamt}", bt.gesamt in 630..736); val m = Daten.mandate.filter { it.gilt(l.stichtag) }; assertEquals(m.size, m.map { it.person }.toSet().size); assertEquals(bt.gesamt, m.size) }
    }

    @Test fun `Amtliche Wahl 2025 ergibt mit dem Wahlrecht der Engine die amtlichen Sitze`() {
        val zweit = HashMap<String, Long>(); val erst = HashMap<String, Int>(); Daten.bt25.forEach { w -> w.zweit.forEach { (p, v) -> zweit.merge(p, v.toLong(), Long::plus) }; erst.merge(w.erst.filterKeys { it != "son" }.maxBy { it.value }.key, 1, Int::plus) }
        val ges = zweit.values.sum().toDouble(); val proz = zweit.mapValues { it.value / ges * 100 }; val recht = Wahlrecht(630, 5.0, 3, true)
        val dabei = Wahlen.zugelasseneParteien(recht, proz, erst, Wahlen.MINDERHEIT)
        assertEquals(Start.SITZE_2025.filterValues { it > 0 }, Wahlen.sainteLague(zweit.filterKeys { it in dabei }, 630).filterValues { it > 0 })
        assertFalse("bsw" in dabei); assertFalse("fdp" in dabei)
        val w = start(202612).s.wahlen.first { it.id == "h_bt25" }; assertEquals(276, w.wahlkreise.count { it.mandat }); assertEquals(630, w.sitze.values.sum())
    }

    @Test fun `Wahlrecht haengt vom Stichtag ab`() {
        val p = mapOf("a" to 40.0, "b" to 4.2, "c" to 0.2); val d = mapOf("b" to 3)
        val r24 = start(2024).s.wahlrecht; val r26 = start(202612).s.wahlrecht
        assertFalse("b" in Wahlen.zugelasseneParteien(r24, p, d, setOf("c"))); assertTrue("b" in Wahlen.zugelasseneParteien(r26, p, d, setOf("c"))); assertTrue("c" in Wahlen.zugelasseneParteien(r24, p, d, setOf("c")))
    }

    @Test fun `Umfragen treffen das Mittel des Stichtags`() { for (l in Daten.lagen) { val s = start(l.id).s; val sum = Inhalt.parteien.filter { it.id in s.parteien && s.parteien.getValue(it.id).aktiv }.sumOf { it.umfrage.getValue(l.id) }; for (p in listOf("cdu", "spd", "afd", "gru")) assertEquals("${l.id} $p", Inhalt.parteien.first { it.id == p }.umfrage.getValue(l.id) / sum * 100, s.stand.getValue("BT").getValue(p), 0.6) } }

    /** Ohne Zutun der Spielfigur darf keine Partei allein durch das Modell dauerhaft zulegen oder verlieren. */
    @Test fun `Kein Lager gewinnt oder verliert allein durch Zeitablauf`() {
        for (ds in listOf(2024, 202612)) { val summe = HashMap<String, Double>(); var anfang = emptyMap<String, Double>(); val n = 14
            for (seed in 1L..n) { val g = Neu.spiel(seed, null, "buerger", ds = ds); anfang = g.s.stand.getValue("BT").toMap(); repeat(6 * 365) { g.vorlauf() }; g.s.stand.getValue("BT").forEach { (p, v) -> summe.merge(p, v / n, Double::plus) } }
            for (p in listOf("cdu", "afd", "spd", "gru") + if (ds == 202612) listOf("lin") else emptyList()) { val x = summe.getValue(p) / anfang.getValue(p); println("NEUTRAL $ds $p ${anfang.getValue(p).r1()} -> ${summe.getValue(p).r1()}"); assertTrue("$ds $p $x", x in 0.82..1.18) } }
    }

    @Test fun `Freies Datum nutzt den letzten frueheren Stand`() {
        assertEquals(2024, Daten.lageFuer(tag(2024, 7, 1)).id); assertEquals(2025, Daten.lageFuer(tag(2025, 5, 6)).id); assertEquals(202505, Daten.lageFuer(tag(2025, 5, 7)).id); assertEquals(202505, Daten.lageFuer(tag(2026, 12, 27)).id); assertEquals(202612, Daten.lageFuer(tag(2026, 12, 28)).id); assertEquals(202612, Daten.lageFuer(tag(2040, 1, 1)).id); assertEquals(2024, Daten.lageFuer(tag(1998, 1, 1)).id)
        val s = start(202612, tag(2027, 5, 1)).s; assertEquals(tag(2027, 5, 1), s.tag); assertTrue(s.wahlen.any { it.parlament == "LT-SL" && !it.real }); assertEquals("beschlossen", s.wirtschaft.haushaltsstatus); assertEquals(109.8, s.wirtschaft.haushalt.ausgaben.getValue("verteidigung"), 0.01)
        for (t in listOf(tag(1998, 3, 3), tag(2041, 6, 6))) { val x = start(Daten.lageFuer(t).id, t).s; assertEquals(t, x.tag); assertEquals(emptyList<String>(), Pruefung.maengel(x)); assertTrue(x.wahltermine.all { it.tag > t || it.erledigt }) }
    }

    @Test fun `Berlin verhandelt am aktuellen Stichtag und findet einen Ausgang`() {
        val g = start(202612); val b = g.s.bildungen.single(); assertEquals("LT-BE", b.parlament); assertEquals("lin", b.fuehrung); assertTrue(g.s.regierungen.getValue("LT-BE").geschaeftsfuehrend)
        repeat(200) { g.vorlauf() }; assertTrue(g.s.bildungen.none { it.parlament == "LT-BE" && it.seit < tag(2027, 1, 1) })
    }

    @Test fun `Wirtschaft und Haushalt 2026 entsprechen dem Datensatz`() {
        val w = start(202612).s.wirtschaft; assertEquals(524.5, w.haushalt.summeAusgaben, 0.6); assertEquals(97.9, w.haushalt.nka, 0.6); assertEquals(2924.7, w.schuldenGesamt, 0.1); assertTrue("digital" in w.haushalt.ausgaben)
        val s = start(202612).s; assertEquals(17, s.bundesressorts.size); assertEquals(190.9, s.wehr.personal, 0.2)
        val h = s.vorlagen.first { it.haushalt?.jahr == 2027 }.haushalt!!; assertEquals(555.9, h.summeAusgaben, 0.6)
    }

    @Test fun `Fiktive Welt bleibt ohne reale Namen`() { for (l in Daten.lagen) { val s = start(l.id, modus = Modus.FIKTIV).s; assertTrue(s.personen.values.none { it.real }); assertTrue("tge" !in s.parteien); assertEquals(emptyList<String>(), Pruefung.maengel(s)); repeat(60) { Spiel(s).vorlauf() } } }

    @Test fun `Spielstaende aus Version 1_0_2 laden, laufen weiter und bleiben unveraendert datiert`() {
        val f = File("src/test/resources/saves").listFiles()!!.filter { it.name.startsWith("v102_") }; assertEquals(4, f.size)
        for (x in f) {
            val roh = x.readBytes(); val s = Speicher.lies(roh); val tag = s.tag; val ds = s.szenario.datensatz; val umf = s.stand.getValue("BT").toMap(); val kanzler = s.kanzler()?.name; val real = s.personen.values.filter { it.real }.map { it.name }.toSet()
            assertEquals(emptyList<String>(), Pruefung.maengel(s)); assertEquals(umf, Speicher.lies(Speicher.schreibe(s)).stand.getValue("BT"))
            val g = Spiel(s); repeat(400) { g.vorlauf() }
            assertEquals(x.name, tag + 400, s.tag); assertEquals(ds, s.szenario.datensatz); assertEquals(emptyList<String>(), Pruefung.maengel(s))
            // Der neue Datensatz schleust keine zusätzlichen realen Personen oder Parteien in laufende Laufbahnen ein.
            assertTrue(s.personen.values.filter { it.real }.all { it.name in real }); assertTrue("tge" !in s.parteien); assertNotNull(kanzler)
        }
    }
}
