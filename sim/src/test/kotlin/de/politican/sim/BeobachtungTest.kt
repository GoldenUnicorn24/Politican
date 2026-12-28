package de.politican.sim

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** Vollständige Laufbahnen über reguläre Befehle, als lesbares Protokoll nach `sim/build/verlauf/`. */
class BeobachtungTest {
    private val ordner = File("build/verlauf").apply { mkdirs() }

    private fun lage(s: Spielstand): String { val w = s.wirtschaft; val bt = s.parlamente.getValue("BT"); val r = s.regierungen.getValue("BT")
        return "| ${s.tag.kurz()} | ${s.spieler.alter(s.tag)} | ${s.titel(ICH)} | ${s.kanzler()?.name} (${s.kanzler()?.partei?.let { s.parteien[it]?.kurz } ?: "–"}) | ${r.parteien.joinToString("+") { s.parteien[it]?.kurz ?: it }} | ${bt.sitze.entries.sortedByDescending { it.value }.take(4).joinToString { "${s.parteien[it.key]?.kurz ?: it.key} ${it.value}" }} | ${w.wachstum.zahl()} | ${w.inflation.zahl()} | ${w.arbeitslosigkeit.zahl()} | ${(w.schuldenGesamt / w.bipNominal * 100).zahl()} | ${s.personen.values.count { it.kreis == Kreis.POLITIK && it.id != ICH && Netzwerk.stufe(it) == Netzwerk.FREUND }} |" }

    private fun laufe(name: String, g: Spiel, jahre: Int, stil: String = "karriere"): Bot {
        val s = g.s; val b = Bot(g, stil); val z = StringBuilder("# $name\n\nSeed ${s.seed}, Start ${s.szenario.start.kurz()}, Datensatz ${s.szenario.datensatz}. Automatisch gespielt, nur reguläre Befehle.\n\n| Datum | Alter | Rolle | Kanzleramt | Koalition | Bundestag | Wachstum | Preise | Arbeitslos | Schulden | Freunde |\n|---|---|---|---|---|---|---|---|---|---|---|\n${lage(s)}\n")
        val kanzler = LinkedHashSet<String>(); val chronik = LinkedHashMap<String, Chronik>()
        for (j in 1..jahre) { b.jahre(1); assertEquals("$name Jahr $j", emptyList<String>(), Pruefung.maengel(s)); s.kanzler()?.let { kanzler += it.id }; s.chronik.forEach { chronik.putIfAbsent("${it.tag}${it.titel}", it) }; if (j % 3 == 0 || j == 15 || j == jahre) z.append(lage(s)).append('\n'); if (j == 15) { val r = Speicher.schreibe(s); assertArrayEquals(r, Speicher.schreibe(Speicher.lies(r))) } }
        z.append("\n${kanzler.size} Personen im Kanzleramt an den Jahrestagen.\n\n## Werdegang\n\n"); s.ich.werdegang.sortedBy { it.tag }.forEach { z.append("- ${it.tag.kurz()} ${it.art}: ${it.titel}\n") }
        z.append("\n## Chronik (Auszug)\n\n"); chronik.values.sortedBy { it.tag }.let { l -> l.filterIndexed { i, _ -> l.size <= 90 || i % (l.size / 90 + 1) == 0 } }.forEach { z.append("- ${it.tag.kurz()} ${it.art}: ${it.titel}\n") }
        File(ordner, name.lowercase().replace(Regex("[^a-z0-9]+"), "_") + ".md").writeText(z.toString()); return b
    }

    @Test fun `Dreissig Jahre ab heute mit Generationenwechsel und Rueckkehr`() {
        val g = Neu.spiel(4, "spd", ds = 202612, partner = Neu.partner()); val s = g.s; val anfang = s.personen.values.filter { it.real }.map { it.id }.toSet(); val kanzler0 = s.kanzler()!!.id
        val spitzen0 = s.parteien.values.filter { it.aktiv }.mapNotNull { p -> s.aemter.firstOrNull { it.typ == AmtTyp.PARTEIVORSITZ && it.ref == p.id }?.person }.toSet()
        laufe("30 Jahre ab 2026", g, 30)
        assertNotEquals(kanzler0, s.kanzler()!!.id); assertTrue("Bundestag erneuert", s.wahlen.count { it.parlament == "BT" && !it.real } >= 7)
        assertTrue("Reale Personen bleiben abrufbar", anfang.count { it in s.personen || Katalog.hole(s, it) != null } > anfang.size * 0.9)
        val heute = s.aemter.filter { it.typ == AmtTyp.PARTEIVORSITZ }.mapNotNull { it.person }.toSet(); assertTrue("Parteispitzen erneuert", heute.isEmpty() || heute.none { it in spitzen0 } || heute.count { it in spitzen0 } < heute.size)
        assertTrue(s.ich.werdegang.count { it.art == "Amt" } >= 4)
    }
    @Test fun `Eigene Partei bis zur ersten Wahl`() {
        var gewaehlt = 0
        for (seed in 1L..4L) { val g = Neu.spiel(seed, null, "gruendung", ort = "NW-köln", ds = 202612, eigene = Neu.entwurf()); val s = g.s; laufe("Eigene Partei Seed $seed", g, 8); val p = s.parteien.values.first { it.eigene }
            assertTrue("Anerkennung", s.story.marken["partei_anerkannt"] != null); val e = s.wahlen.filter { !it.real && (it.prozent[p.id] ?: 0.0) > 0.0 }
            assertTrue("hat an Wahlen teilgenommen", e.isNotEmpty()); val sitze = e.sumOf { it.sitze[p.id] ?: 0 }; if (sitze > 0) gewaehlt++; println("EIGENE Seed $seed: ${e.size} Wahlen, bestes Ergebnis ${e.maxOf { it.prozent[p.id]!! }} %, Sitze insgesamt $sitze") }
        println("EIGENE $gewaehlt von 4 Läufen mit Mandaten")
        // Ohne Aufbauarbeit bleibt der Erfolg aus.
        for (seed in 1L..3L) { val g = Neu.spiel(seed, null, "gruendung", ort = "NW-köln", ds = 202612, eigene = Neu.entwurf()); repeat(365 * 8) { g.vorlauf() }; val p = g.s.parteien.values.first { it.eigene }; val sitze = g.s.wahlen.filter { !it.real && it.parlament == "BT" }.sumOf { it.sitze[p.id] ?: 0 }; println("EIGENE untätig Seed $seed: anerkannt ${g.s.story.marken["partei_anerkannt"] != null}, Bundestagssitze $sitze"); assertEquals(0, sitze) }
    }
    @Test fun `Regierung Haushalt Gesetz Wahl und Machtverlust`() {
        for (seed in 1L..12L) { val g = Neu.spiel(seed, "cdu", ds = 202612, modus = Modus.SANDBOX, startamt = "KANZLER"); val s = g.s; if (!s.hat(AmtTyp.KANZLER)) continue; laufe("Kanzleramt Seed $seed", g, 9)
            val haushalt = s.chronik.any { "aushalt" in it.titel } || s.vorlagen.any { "aushalt" in it.titel }; val gesetz = s.vorlagen.any { it.stufe == VorlagenStufe.IN_KRAFT && it.ebene == Ebene.BUND }
            if (haushalt && gesetz && !s.hat(AmtTyp.KANZLER)) { println("MACHTVERLUST Seed $seed: ${s.titel(ICH)} nach ${s.wahlen.count { it.parlament == "BT" && !it.real }} Wahlen"); assertFalse(s.beendet); return } }
        fail("Kein Lauf mit Haushalt, Gesetz und Machtverlust")
    }
    @Test fun `Beitritt Kandidatur Mandat in der Kommune und im Land`() {
        val wege = HashSet<AmtTyp>(); for (seed in 1L..4L) { val g = Neu.spiel(seed, null, "buerger", ort = "HE-kassel", ds = 2024); assertTrue(g.fuehreAus(Befehl.Beitreten("gru")).ok); val s = g.s; laufe("Neumitglied Seed $seed", g, 6); assertEquals("gru", s.spieler.partei); s.ich.werdegang.forEach { w -> if ("Kommunales Mandat" in w.titel) wege += AmtTyp.GEMEINDERAT; if ("Landtags" in w.titel || "Bundestages" in w.titel) wege += AmtTyp.MDB } }; assertTrue("$wege", wege.isNotEmpty())
    }
    @Test fun `Gleichstand und Minderheitsregierung`() {
        val a = mapOf("a" to 1000L, "b" to 1000L, "c" to 1000L); val r = Wahlen.sainteLague(a, 10); assertEquals(10, r.values.sum()); assertEquals(listOf(3, 3, 4), r.values.sorted()); assertEquals("wiederholbar", r, Wahlen.sainteLague(a, 10))
        val s = Neu.spiel(1, ds = 202612).s; val bt = s.parlamente.getValue("BT"); assertTrue(Regieren.koalitionen(s, bt).all { k -> k.first.sumOf { bt.sitze[it] ?: 0 } >= bt.mehrheit }); assertTrue(Regieren.koalitionen(s, bt, minderheit = true).size >= Regieren.koalitionen(s, bt).size)
    }
}
