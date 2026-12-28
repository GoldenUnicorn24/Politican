package de.politican.sim

import org.junit.Assert.*
import org.junit.Test

/** Headless-Langzeitläufe. Protokoll erscheint in der Testausgabe. */
class LanglaufTest {
    private val seeds = (System.getProperty("politican.seeds") ?: "100").toInt()

    @Test fun `Hundert Seeds ueber mehrere Jahrzehnte und Karrierepfade`() {
        val t0 = System.nanoTime(); var tage = 0L; val infl = ArrayList<Double>(); val quote = ArrayList<Double>(); val erste = HashMap<String, Int>(); val erreicht = HashMap<String, Int>(); var neuwahlen = 0; var regDauer = 0; val sieger = HashMap<String, Int>(); var maxKb = 0; var freunde = 0; var spaltungen = 0; var fremd = 0; val bot = HashMap<String, Int>(); val kanzlerNach = ArrayList<Int>(); val alq = ArrayList<Double>(); val wachstum = ArrayList<Double>()
        for (i in 1..seeds) {
            val art = i % 5; val sch = Schwierigkeit.entries[i % 4]
            val g = when (art) { 0 -> Neu.spiel(i.toLong(), null, "gruendung", ort = "NW-köln", eigene = Neu.entwurf(), schwer = sch); 1 -> Neu.spiel(i.toLong(), listOf("spd", "cdu", "gru", "fdp", "lin", "afd")[i % 6], ds = listOf(2025, 202505, 202612)[(i / 5) % 3], ort = "BE-berlinmitte", schwer = sch); 2 -> Neu.spiel(i.toLong(), listOf("cdu", "gru", "fdp")[i % 3], "kommunal", ds = if (i % 2 == 0) 202612 else 2024, ort = "BY-nürnberg", partner = Neu.partner(), schwer = sch); 3 -> Neu.spiel(i.toLong(), null, "buerger", ort = "SN-dresden", schwer = sch); else -> Neu.spiel(i.toLong(), "oek", "erfahren", ort = "HE-kassel", modus = Modus.FIKTIV, schwer = sch) }
            val s = g.s; val b = Bot(g, if (art == 3) "ruhig" else "karriere"); val jahre = if (i % 10 == 0) 30 else 20
            for (j in 1..jahre) { b.jahre(1); val m = Pruefung.maengel(s); if (m.isNotEmpty()) fail("Seed $i Jahr $j: $m"); if (j % 5 == 0) { val r = Speicher.schreibe(s); maxKb = maxOf(maxKb, r.size / 1024); Speicher.lies(r) } }
            tage += (jahre * 365.25).toLong(); infl += s.wirtschaft.verlauf.map { it.werte.getValue("inflation") }; quote += s.wirtschaft.verlauf.last().werte.getValue("quote"); val bt = s.wahlen.filter { it.parlament == "BT" && !it.real }; assertTrue("Seed $i: nur ${bt.size} Bundestagswahlen", bt.size >= 4); neuwahlen += bt.zipWithNext().count { (a, c) -> a.tag - c.tag < 1200 }; sieger.merge(bt.first().prozent.maxBy { it.value }.key.let { Wahlen.basisId(it) }, 1, Int::plus)
            assertTrue("Seed $i ohne Regierung", s.kanzler() != null && s.regierungen.getValue("BT").parteien.isNotEmpty()); s.ich.werdegang.filter { it.art == "Amt" && !it.titel.startsWith("Ende") }.map { it.titel.substringBefore(" ·") }.toSet().forEach { erreicht.merge(it, 1, Int::plus) }
            freunde += s.personen.values.count { it.kreis == Kreis.POLITIK && Netzwerk.stufe(it) == Netzwerk.FREUND }; fremd += s.personen.values.count { it.kreis == Kreis.POLITIK && Netzwerk.stufe(it) == Netzwerk.FREUND && it.partei != s.spieler.partei }; spaltungen += s.parteien.keys.count { it.startsWith("x_") }; b.log.forEach { (k, v) -> bot.merge(k, v, Int::plus) }; s.ich.werdegang.firstOrNull { it.art == "Amt" && it.titel.startsWith("Bundeskanzler") }?.let { kanzlerNach += (it.tag - s.szenario.start) / 365 }; alq += s.wirtschaft.verlauf.map { it.werte.getValue("alq") }; wachstum += s.wirtschaft.verlauf.map { it.werte.getValue("wachstum") }
            val lebendig = s.personen.values.count { !it.real || it.aktiv } // Ausgeschiedene reale Personen bleiben bewusst erhalten, ihre Zahl ist durch die Ausgangslage begrenzt.
            assertTrue("Personenzahl $lebendig von ${s.personen.size}", lebendig in 250..720 && s.personen.size <= 1100)
        }
        val ms = (System.nanoTime() - t0) / 1e6; println("LANGLAUF Seeds=$seeds Tage=$tage ms/Tag=${(ms / tage).r2()} größter Spielstand=$maxKb KB"); println("LANGLAUF Inflation min=${infl.min()} max=${infl.max()} Mittel=${infl.average().r2()} | Schuldenquote Ende min=${quote.min()} max=${quote.max()} Mittel=${quote.average().r1()} | vorgezogene Wahlen=$neuwahlen"); println("LANGLAUF stärkste Partei am Ende: $sieger"); println("LANGLAUF erreichte Ämter: ${erreicht.entries.sortedByDescending { it.value }.take(16)}")
        println("LANGLAUF Freundschaften=$freunde (davon parteiübergreifend $fremd) Abspaltungen=$spaltungen Kanzleramt nach Jahren: ${kanzlerNach.sorted()}"); println("LANGLAUF Arbeitslosigkeit ${alq.min()} bis ${alq.max()}, Mittel ${alq.average().r2()} | Wachstum ${wachstum.min()} bis ${wachstum.max()}, Mittel ${wachstum.average().r2()}"); println("LANGLAUF Bot: ${bot.entries.sortedByDescending { it.value }}")
        assertTrue("Mehrere Parteien können führen", sieger.size >= 3 || seeds < 20)
    }
}
