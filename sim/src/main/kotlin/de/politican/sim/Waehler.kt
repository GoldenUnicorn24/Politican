package de.politican.sim

import kotlin.math.exp
import kotlin.math.ln

/**
 * Aggregiertes Wählermodell. Es gibt keine Einzelpersonen, nur neun Gruppen je Bundesland.
 * Nutzen u(p,g,l) = Basis(p,l) + K·Nähe(p,g) + Stimmung(p) + Landesstimmung(p,l); Anteile per Softmax.
 */
object Waehler {
    class Gruppe(val name: String, val pos: IntArray, val gewicht: DoubleArray)
    private fun p(vararg x: Int) = x
    private fun w(vararg x: Int) = DoubleArray(x.size) { x[it] / 10.0 }
    //                                   Wi  So  St  En  Bi  Mi  Si  Di  Eu  Ve  Um  Bü  Fö  In
    val gruppen = listOf(
        Gruppe("Urban-Progressive", p(-25, -40, -35, -70, -45, -55, -30, -10, -65, 0, -70, -70, -10, -65), w(8, 9, 8, 15, 9, 13, 7, 7, 11, 8, 15, 14, 3, 11)),
        Gruppe("Beschäftigte der Mitte", p(-10, -30, -25, 0, -15, 20, 25, 10, -20, 20, -5, -5, 0, 5), w(13, 14, 13, 9, 9, 11, 9, 5, 6, 7, 6, 4, 3, 9)),
        Gruppe("Bürgerlich-Konservative", p(45, 25, 35, 30, 45, 50, 50, 25, -15, 55, 15, 30, 25, 25), w(13, 9, 12, 8, 10, 13, 13, 6, 9, 11, 6, 7, 5, 7)),
        Gruppe("Selbstständige und Liberale", p(75, 45, 65, 35, 15, 5, -15, 65, -25, 35, 25, -30, 10, 25), w(17, 8, 16, 9, 7, 7, 6, 13, 7, 7, 6, 9, 4, 7)),
        Gruppe("Ländlich-Traditionelle", p(25, 5, 30, 45, 35, 50, 45, 5, 20, 35, 30, 45, 45, 55), w(9, 8, 9, 12, 8, 13, 11, 5, 8, 7, 11, 8, 9, 13)),
        Gruppe("Haushalte mit kleinem Einkommen", p(-50, -75, -45, 20, -25, 20, 20, -5, 10, -20, 0, -5, -5, -10), w(12, 18, 12, 11, 7, 10, 8, 3, 5, 7, 4, 3, 2, 8)),
        Gruppe("Ältere mit Sicherheitsbedürfnis", p(5, -30, -5, 10, 15, 30, 45, -15, -15, 20, 0, 25, 10, 10), w(9, 17, 8, 8, 5, 11, 14, 3, 7, 10, 5, 6, 3, 6)),
        Gruppe("Unzufriedene", p(20, -15, 30, 70, 25, 85, 60, 5, 80, -10, 55, 60, 20, 45), w(9, 9, 9, 12, 5, 19, 11, 3, 13, 9, 9, 9, 4, 7)),
        Gruppe("Junge Erwachsene", p(0, -30, -20, -40, -40, -10, -15, 30, -45, 0, -45, -50, -5, -35), w(9, 11, 9, 13, 12, 10, 7, 12, 9, 8, 13, 12, 2, 10)),
    )
    private const val K = 3.1
    val laender = listOf("BW", "BY", "BE", "BB", "HB", "HH", "HE", "MV", "NI", "NW", "RP", "SL", "SN", "ST", "SH", "TH")
    val ost = setOf("BB", "MV", "SN", "ST", "TH")

    class LandMerkmal(val wb: Long, val anteile: DoubleArray, val turnout: Double)
    val merkmale: Map<String, LandMerkmal> by lazy {
        Inhalt.wahlkreise.groupBy { it.land }.mapValues { (l, ks) ->
            val ew = ks.sumOf { it.ew }.toDouble()
            fun m(f: (WkDaten) -> Double) = ks.sumOf { f(it) * it.ew } / ew
            val d = m { ln(it.dichte + 1) / 8 } - 0.72; val e = (m { it.einkommen.toDouble() } - 23500) / 3500; val a = (m { it.ue60 } - 30) / 4; val q = (m { it.alq } - 6) / 3
            val o = if (l in ost) 1.0 else 0.0
            val w = doubleArrayOf(0.11 + 0.12 * d + 0.01 * e, 0.17 - 0.01 * o, 0.16 + 0.02 * e, 0.07 + 0.015 * e, 0.13 - 0.12 * d, 0.11 + 0.025 * q, 0.13 + 0.02 * a, 0.075 + 0.015 * q + 0.05 * o, 0.05 + 0.03 * d)
            for (i in w.indices) w[i] = w[i].coerceAtLeast(0.02)
            val s = w.sum(); for (i in w.indices) w[i] /= s
            LandMerkmal(ks.sumOf { it.wb.toLong() }, w, ks.sumOf { it.waehler.toDouble() } / ks.sumOf { it.wb.toDouble() })
        }
    }

    fun naehe(pos: IntArray, g: Gruppe, themen: DoubleArray): Double {
        var s = 0.0; var w = 0.0
        for (i in 0 until FELDER) { val d = (pos[i] - g.pos[i]) / 100.0; val k = g.gewicht[i] * themen[i]; s += k * d * d; w += k }
        return -s / w
    }

    fun tritAn(p: Partei, land: String): Boolean = p.aktiv && when (p.id) { "csu", "avu" -> land == "BY"; "cdu", "bvp" -> land != "BY"; "ssw", "nfw" -> land == "SH"; else -> true }

    /** Unterstützung je Partei in einem Land, Summe 100. */
    fun anteile(s: Spielstand, land: String): Map<String, Double> {
        val ps = s.parteien.values.filter { tritAn(it, land) }
        val m = merkmale.getValue(land); val out = DoubleArray(ps.size)
        for ((gi, g) in gruppen.withIndex()) {
            val u = DoubleArray(ps.size) { i -> val p = ps[i]; exp(p.basis.getOrDefault(land, -4.0) + K * naehe(p.pos, g, s.themen) + p.dyn + p.dynLand.getOrDefault(land, 0.0)) }
            val sum = u.sum(); for (i in u.indices) out[i] += m.anteile[gi] * u[i] / sum
        }
        return ps.indices.associate { ps[it].id to out[it] * 100 }
    }

    fun national(land: Map<String, Map<String, Double>>): Map<String, Double> {
        val r = LinkedHashMap<String, Double>(); var ges = 0.0
        for ((l, a) in land) { val g = merkmale.getValue(l).let { it.wb * it.turnout }; ges += g; for ((p, v) in a) r.merge(p, v * g, Double::plus) }
        return r.mapValues { it.value / ges }
    }

    /** Frischt die zwischengespeicherte Unterstützung auf (wöchentlich und nach großen Ereignissen). */
    fun aktualisiere(s: Spielstand) { val m = LinkedHashMap<String, Map<String, Double>>(); for (l in laender) m[l] = anteile(s, l); m["BT"] = national(m); s.stand = m }

    /** Startwerte: Landesmuster der Bundestagswahl 2021, fortgeschrieben auf die Umfragewerte des Startdatums. */
    fun kalibriere(s: Spielstand, bund: Map<String, Double>, vorlage: Map<String, String>) {
        val b21 = Inhalt.wahlkreise.groupBy { it.land }.mapValues { (_, ks) -> val g = ks.sumOf { it.zweit.values.sum() }.toDouble(); val r = HashMap<String, Double>(); ks.forEach { k -> k.zweit.forEach { (p, v) -> r.merge(p, v / g * 100, Double::plus) } }; r as Map<String, Double> }
        val ziel = HashMap<String, HashMap<String, Double>>()
        for (l in laender) ziel[l] = HashMap<String, Double>().also { z ->
            for (p in s.parteien.values) if (tritAn(p.also { }, l) || !p.aktiv) {
                if (!p.aktiv && !tritAn2(p.id, l)) continue
                val v = vorlage[p.id] ?: p.id; val x = b21.getValue(l)
                z[p.id] = when (v) { "bsw" -> ((x["lin"] ?: 0.0) * 0.5 + (x["afd"] ?: 0.0) * 0.25).coerceAtLeast(0.5); else -> (x[v] ?: 0.05).coerceAtLeast(0.05) }
            }
        }
        repeat(40) {
            val nat = national(ziel)
            for (z in ziel.values) { for (p in z.keys.toList()) z[p] = z.getValue(p) * ((bund[p] ?: 0.05) / nat.getValue(p).coerceAtLeast(1e-6)); val sum = z.values.sum(); for (p in z.keys.toList()) z[p] = z.getValue(p) / sum * 100 }
        }
        val inaktiv = s.parteien.values.filter { !it.aktiv && it.id in bund }; inaktiv.forEach { it.aktiv = true }
        for (l in laender) {
            val z = ziel.getValue(l)
            for ((p, v) in z) s.parteien.getValue(p).basis[l] = ln(v / 100)
            repeat(25) { val a = anteile(s, l); for ((p, v) in z) { val pp = s.parteien.getValue(p); pp.basis[l] = pp.basis.getValue(l) + ln(v / a.getValue(p).coerceAtLeast(1e-6)) } }
        }
        // Eine noch nicht gegründete Partei bleibt bis zu ihrem Gründungstag außerhalb der Berechnung.
        inaktiv.forEach { it.aktiv = false }
        for (p in s.parteien.values) p.anker.putAll(p.basis)
    }
    private fun tritAn2(id: String, land: String) = when (id) { "csu", "avu" -> land == "BY"; "ssw", "nfw" -> land == "SH"; else -> true }

    /** Begründung für Umfrageveränderungen: Einflüsse werden beim Buchen protokolliert. */
    fun impuls(s: Spielstand, partei: String, wert: Double, grund: String, land: String? = null) {
        val p = s.parteien[partei] ?: return
        if (land == null) p.dyn = (p.dyn + wert).coerceIn(-1.6, 1.6) else p.dynLand[land] = ((p.dynLand[land] ?: 0.0) + wert).coerceIn(-1.3, 1.3)
        val m = s.einflussfaktoren.getOrPut(partei) { mutableMapOf() }; m[grund] = (m[grund] ?: 0.0) + wert * (if (land == null) 100.0 else 100.0 * merkmale.getValue(land).wb / 60e6)
        if (m.size > 24) m.entries.minByOrNull { kotlin.math.abs(it.value) }?.let { m.remove(it.key) }
    }

    fun erklaerung(s: Spielstand, partei: String): List<Faktor> = s.einflussfaktoren[partei].orEmpty().entries.sortedByDescending { kotlin.math.abs(it.value) }.take(6).map { Faktor(it.key, kotlin.math.round(it.value).toInt()) }.filter { it.wert != 0 }

    fun umfrage(s: Spielstand, ebene: String = "BT"): Umfrage {
        val n = s.zwischen(1000, 2300); val w = s.stand[ebene].orEmpty()
        val f = 1.0 + 0.35 * (s.szenario.schwierigkeit.ki - 1)
        val r = w.mapValues { (_, v) -> val p = v / 100; (v + s.normal() * f * kotlin.math.sqrt(p * (1 - p) / n) * 135).coerceAtLeast(0.0) }
        val sum = r.values.sum()
        return Umfrage(s.tag, s.waehle(INSTITUTE), r.mapValues { kotlin.math.round(it.value / sum * 200) / 2 }, n, ebene).also { u -> s.umfragen.add(0, u); if (s.umfragen.size > 420) s.umfragen.subList(420, s.umfragen.size).clear() }
    }
    val INSTITUTE = listOf("Institut Meridian", "Demos-Panel", "Forum Wahlforschung", "Quersumme", "Nordlicht Daten")
}
