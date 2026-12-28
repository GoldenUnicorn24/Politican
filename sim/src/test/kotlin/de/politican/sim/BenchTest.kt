package de.politican.sim

import org.junit.Assume.assumeTrue
import org.junit.Test

/** Messungen, nur mit -Dpolitican.bench=true. Fünf Läufe je Wert nach Aufwärmphase, Median und p95. */
class BenchTest {
    private fun miss(name: String, n: Int = 5, f: () -> Unit) { repeat(2) { f() }; val t = (1..n).map { val a = System.nanoTime(); f(); (System.nanoTime() - a) / 1e6 }.sorted(); println("BENCH %-28s Median %8.2f ms   p95 %8.2f ms   n=%d".format(name, t[n / 2], t[((n - 1) * 0.95).toInt().coerceAtMost(n - 1)], n)) }
    @Test fun messen() {
        assumeTrue(System.getProperty("politican.bench") == "true")
        val ds = (System.getProperty("politican.ds") ?: "2024").toInt()
        miss("Neue Laufbahn", 9) { Neu.spiel(7, ds = ds) }
        val basis = Neu.spiel(7, ds = ds).also { Bot(it).jahre(2) }.s; val roh = Speicher.schreibe(basis)
        miss("Spielstand schreiben", 15) { Speicher.schreibe(basis) }; miss("Spielstand lesen", 15) { Speicher.lies(roh) }
        for ((n, t) in listOf("1 Tag" to 1, "7 Tage" to 7, "30 Tage" to 30, "365 Tage" to 365)) { val l = (1..7).map { val g = Spiel(Speicher.lies(roh)); val a = System.nanoTime(); repeat(t) { g.vorlauf() }; (System.nanoTime() - a) / 1e6 }.drop(2).sorted(); println("BENCH %-28s Median %8.2f ms   p95 %8.2f ms   n=5".format(n, l[2], l[4])) }
        val zehn = (1..5).map { val g = Neu.spiel(7, ds = ds); val a = System.nanoTime(); repeat(3650) { g.vorlauf() }; (System.nanoTime() - a) / 1e6 }.sorted(); println("BENCH %-28s Median %8.2f ms   p95 %8.2f ms   n=5".format("10 Jahre", zehn[2], zehn[4]))
        println("BENCH Größe nach zwei Jahren: ${roh.size / 1024} KB, Personen ${basis.personen.size}")
    }
}
