package de.politican.sim

import kotlin.math.pow
import kotlin.math.tanh

/** Monatliches Makromodell. Einheiten: Mrd. EUR, Prozent pro Jahr, Mio. Personen. Formeln in docs/FORMULAS.md. */
object Oekonomie {
    val INDSTART = mapOf("WOHNEN" to 38.0, "BILDUNG" to 52.0, "GESUNDHEIT" to 60.0, "SICHERHEIT" to 62.0, "INFRASTRUKTUR" to 46.0, "DIGITAL" to 42.0, "KLIMA" to 44.0, "INTEGRATION" to 46.0, "SOZIALES" to 60.0, "INNOVATION" to 62.0, "VERWALTUNG" to 44.0, "ENERGIE" to 55.0, "FAMILIE" to 54.0, "JUSTIZ" to 58.0, "LAND" to 48.0)
    val SEKTOREN = linkedMapOf("Industrie" to 20.4, "Öffentliches, Bildung, Gesundheit" to 18.7, "Handel, Verkehr, Gastgewerbe" to 15.9, "Unternehmensdienste" to 11.5, "Immobilien" to 10.0, "Bau" to 6.1, "Information" to 5.0, "Energie und Wasser" to 4.3, "Finanzen" to 4.0, "Sonstige Dienste" to 3.3, "Landwirtschaft" to 0.8)

    /** Volkswirtschaft und Bundeshaushalt zum Stichtag. Alle Zahlen stehen mit Quelle und Einordnung in `wirtschaft.txt`. */
    fun start(ds: Int, sz: Szenario, tag: Tag, rueckblick: Boolean = false): Wirtschaft {
        fun k(id: String) = Daten.wert(id, ds)
        val ausgaben = Daten.kennzahlen.keys.filter { it.startsWith("haushalt:") }.map { it.drop(9) }.filter { it !in setOf("zinsen", "steuern", "sonstige") }.associateWith { k("haushalt:$it") }.filterValues { it > 0 }
        val h = Haushalt(tag.datum.year, ausgaben.toMutableMap(), k("haushalt:zinsen"), k("haushalt:steuern"), k("haushalt:sonstige"), 0.0); h.nka = (-h.saldo).r1()
        val gesamt = sz.schulden ?: k("schuldenGesamt"); val bund = if (sz.schulden == null) k("schuldenBund") else gesamt * 0.69
        val w = Wirtschaft(k("bip"), 100.0, sz.wachstum ?: k("wachstum"), k("potenzial"), k("luecke"), sz.inflation ?: k("inflation"), 100.0, sz.arbeitslosigkeit ?: k("arbeitslosigkeit"), k("erwerbstaetige"), 4.5, 100.0,
            k("konsum"), k("investition"), k("export"), k("import"), k("leitzins"), 100.0, bund, gesamt, k("zinssatz"), k("bevoelkerung"), k("alterUeber65"), k("zuwanderung"), 0.0,
            LinkedHashMap(SEKTOREN), INDSTART.toMutableMap(), h, mutableMapOf("bundeswehr" to k("sondervermoegen")), haushaltsstatus = if (ds == 202612) "beschlossen" else "vorläufige Haushaltsführung")
        w.steuersatz.putAll(mapOf("Einkommensteuer Spitzensatz" to 42.0, "Umsatzsteuer" to 19.0, "Körperschaftsteuer" to 15.0))
        for ((r, v) in h.ausgaben) w.strukturell["basis:$r"] = v / w.bipNominal * 100
        for ((i, v) in w.ind) w.strukturell["ind:$i"] = v
        w.strukturell["restschuld"] = gesamt - bund; w.strukturell["ausnahme"] = k("ausnahme")
        if (ds >= 202505) { w.strukturell["neutral"] = h.nka; w.strukturell["bereichsausnahme"] = 1.0 }
        val monate = tag.datum.monthValue - 1; w.ausgegeben = h.summeAusgaben * monate / 12; w.eingenommen = (h.steuern + h.sonstige) * monate / 12
        // Frühere Stichtage als belegte Vergleichspunkte der Zeitreihen.
        if (rueckblick) for (l in Daten.lagen.filter { it.stichtag < tag }.sortedBy { it.stichtag }) {
            fun x(id: String) = Daten.wert(id, l.id)
            w.verlauf += Messpunkt(l.stichtag, mapOf("wachstum" to x("wachstum"), "inflation" to x("inflation"), "alq" to x("arbeitslosigkeit"), "bip" to x("bip"), "schulden" to x("schuldenGesamt"), "quote" to (x("schuldenGesamt") / x("bip") * 100).r1(), "saldo" to -(x("haushalt:zinsen") + ausgabenSumme(l.id) - x("haushalt:steuern") - x("haushalt:sonstige")).r1(), "vertrauen" to w.vertrauen, "energie" to 100.0, "zins" to x("leitzins")) + w.ind)
        }
        messen(w, tag); return w
    }
    /** Messpunkte ab Spielbeginn; davor liegen nur einzelne belegte Vergleichswerte. */
    fun modellverlauf(s: Spielstand) = s.wirtschaft.verlauf.filter { Daten.lagen.none { l -> l.stichtag == it.tag && it.tag < Daten.lage(s.szenario.datensatz).stichtag } }
    fun rueckblick(s: Spielstand) = s.wirtschaft.verlauf.filter { Daten.lagen.any { l -> l.stichtag == it.tag && it.tag < Daten.lage(s.szenario.datensatz).stichtag } }
    private fun ausgabenSumme(ds: Int) = Daten.kennzahlen.values.filter { it.id.startsWith("haushalt:") && it.id.drop(9) !in setOf("zinsen", "steuern", "sonstige") }.sumOf { it.werte[ds] ?: 0.0 }

    fun land(l: LandtagDaten, ds: Int): LandStand {
        val ks = Daten.wahlkreise(ds).filter { it.land == l.land }; val wkEw = ks.sumOf { it.ew }.toDouble(); val amtlich = Daten.laender.getValue(l.land to ds); val ew = amtlich.ew; val bip = amtlich.bip; val alq = ks.sumOf { it.alq * it.ew } / wkEw
        val eink = ks.sumOf { it.einkommen.toDouble() * it.ew } / wkEw; val dichte = ks.sumOf { kotlin.math.ln(it.dichte + 1) * it.ew } / wkEw
        val sens = mapOf("WOHNEN" to (-(dichte - 5.8) * 7).r1(), "LAND" to ((dichte - 5.8) * 3).r1(), "INNOVATION" to ((bip * 1e9 / ew - 48000) / 2600).r1().coerceIn(-9.0, 10.0), "SOZIALES" to (-(alq - 6) * 1.6).r1(), "GESUNDHEIT" to ((eink - 23500) / 900).r1().coerceIn(-5.0, 5.0), "INFRASTRUKTUR" to ((l.land.hashCode()).mod(9) - 4).toDouble(), "BILDUNG" to ((l.land.hashCode() / 7).mod(11) - 5).toDouble(), "DIGITAL" to ((dichte - 5.8) * 3).r1())
        return LandStand(l.land, l.name, l.hauptstadt, l.stimmen, ew, bip, alq.r1(), INDSTART.mapValues { (it.value + (sens[it.key] ?: 0.0)).coerceIn(12.0, 92.0) }.toMutableMap(), ew / 1e6 * 7.3, sens)
    }

    fun messen(w: Wirtschaft, t: Tag) { w.verlauf += Messpunkt(t, mapOf("wachstum" to w.wachstum.r2(), "inflation" to w.inflation.r2(), "alq" to w.arbeitslosigkeit.r2(), "bip" to w.bipNominal.r1(), "schulden" to w.schuldenGesamt.r1(), "quote" to (w.schuldenGesamt / w.bipNominal * 100).r1(), "saldo" to w.haushalt.saldo.r1(), "vertrauen" to w.vertrauen.r1(), "energie" to w.energiepreis.r1(), "zins" to w.leitzins.r2()) + w.ind.mapValues { it.value.r1() }); if (w.verlauf.size > 420) w.verlauf.removeAt(0) }

    private fun weich(x: Double, max: Double) = max * tanh(x / max)

    fun monat(s: Spielstand) {
        val w = s.wirtschaft; val zusatz = Parlamente.laufendeKosten(s) - w.strukturell.filterKeys { it.startsWith("gesetz:") }.values.sum()
        // 1 Weltwirtschaft und Schocks
        w.weltnachfrage = (w.weltnachfrage * 0.92 + s.normal() * 0.35 - (s.welt.spannung - 45) * 0.004).coerceIn(-4.0, 4.0)
        if (w.schockBis in 1..s.tag) { w.schock = 0.0; w.schockText = ""; w.schockBis = 0 }
        if (w.schockBis == 0 && s.chance(0.013 * s.szenario.krisen)) schock(s)
        // 2 Potenzial, Lücke, Wachstum
        w.potenzial = (0.65 + weich(Parlamente.wirkung(s, "pot"), 0.9) + (w.ind.getValue("INFRASTRUKTUR") - 46) * 0.006 + (w.ind.getValue("INNOVATION") - 62) * 0.008 + (w.ind.getValue("DIGITAL") - 42) * 0.004 + (w.zuwanderung - 330) / 1400 - (w.alterUeber65 - 22.3) * 0.045 - (w.energiepreis - 100) * 0.006).coerceIn(-0.9, 2.6)
        // Wirksam ist nur die Abweichung vom gewohnten Defizit; daran passt sich die Wirtschaft über Jahre an.
        val neutral = w.strukturell["neutral"] ?: 40.0; if ("neutral" in w.strukturell) w.strukturell["neutral"] = neutral + (-w.haushalt.saldo - neutral) * 0.03
        val fiskal = (zusatz + (-w.haushalt.saldo - neutral)) / w.bipNominal * 100; val real = w.leitzins - w.inflation
        val alt = w.luecke; w.luecke = (w.luecke * 0.945 + fiskal * 0.05 - (real - 0.6) * 0.035 + w.weltnachfrage * 0.055 + w.schock * 0.22 + s.normal() * 0.10).coerceIn(-7.0, 5.0)
        val inst = w.potenzial + (w.luecke - alt) * 5; w.wachstum = (w.wachstum * 0.82 + inst * 0.18).coerceIn(-7.5, 6.5)
        w.bipReal *= 1 + (w.potenzial + (w.luecke - alt) * 12) / 1200
        // 3 Preise und Arbeitsmarkt
        val energieziel = 100 + weich(Parlamente.wirkung(s, "energiepreis"), 22.0) - (w.ind.getValue("ENERGIE") - 55) * 0.35 + (if (w.schockText.contains("Energie")) 32 else 0) + (s.welt.spannung - 45) * 0.15
        w.energiepreis = (w.energiepreis + (energieziel - w.energiepreis) * 0.14 + s.normal() * 0.7).coerceIn(60.0, 210.0)
        val inflziel = 2.0 + w.luecke * 0.32 + Parlamente.wirkung(s, "infl") + (w.energiepreis - 100) * 0.035 + (if (w.schock < 0 && w.schockText.contains("Lieferketten")) 1.4 else 0.0)
        w.inflation = (w.inflation + (inflziel - w.inflation) * 0.11 + s.normal() * 0.07).coerceIn(-2.0, 14.0)
        val f = 1 + w.inflation / 1200; w.preisniveau *= f; w.bipNominal = (w.bipNominal * f * (1 + (w.potenzial + (w.luecke - alt) * 12) / 1200)).coerceAtLeast(800.0)
        val alqziel = 5.6 - w.luecke * 0.42 + weich(Parlamente.wirkung(s, "alq"), 1.8) + (w.zuwanderung - 330) * 0.0006; w.arbeitslosigkeit = (w.arbeitslosigkeit + (alqziel - w.arbeitslosigkeit) * 0.075 + s.normal() * 0.03).coerceIn(2.0, 16.0)
        w.lohnwachstum = (w.lohnwachstum + (w.inflation * 0.6 + 1.6 - (w.arbeitslosigkeit - 5.6) * 0.4 - w.lohnwachstum) * 0.1).coerceIn(-1.0, 11.0)
        // 4 Geldpolitik (EZB, unabhängig von der Bundesregierung)
        val taylor = (0.9 + w.inflation + 0.5 * (w.inflation - 2) + 0.2 * w.luecke).coerceIn(0.0, 9.0); w.leitzins = (w.leitzins + (taylor - w.leitzins).coerceIn(-0.25, 0.25) * 0.55).coerceIn(0.0, 9.0)
        w.zinssatz = (w.zinssatz + (w.leitzins * 0.75 + 0.7 + ((w.schuldenGesamt / w.bipNominal * 100) - 65).coerceAtLeast(0.0) * 0.012 - w.zinssatz) / 80).coerceIn(0.2, 9.0)
        // 5 Bevölkerung
        val zzw = 330 + weich(Parlamente.wirkung(s, "zuwanderung"), 190.0) + (s.welt.spannung - 45) * 3; w.zuwanderung = (w.zuwanderung + (zzw - w.zuwanderung) * 0.06 + s.normal() * 6).coerceIn(-100.0, 1500.0)
        w.bevoelkerung = (w.bevoelkerung + (w.zuwanderung - 330 - (w.alterUeber65 - 22.3) * 14) / 12000).coerceAtLeast(55.0); w.alterUeber65 = (w.alterUeber65 + (if (w.alterUeber65 < 27.5) 0.026 else 0.002) - (w.zuwanderung - 330) / 45000).coerceIn(15.0, 34.0)
        w.beschaeftigte = (w.bevoelkerung * (0.552 - (w.alterUeber65 - 22.3) * 0.0042) * (1 - (w.arbeitslosigkeit - 5.7) / 100)).coerceIn(20.0, 60.0); w.produktivitaet = w.bipReal / w.beschaeftigte * 46.0
        val x = w.bipNominal; w.konsum = x * (0.527 - w.leitzins * 0.0006); w.investition = x * (0.21 + (w.potenzial - 0.6) * 0.008 - (w.leitzins - 3) * 0.002); w.export = x * (0.375 + w.weltnachfrage * 0.005 + (s.welt.welthandel - 100) * 0.0012); w.import = x * (0.345 + w.luecke * 0.003 + (s.welt.welthandel - 100) * 0.0011)
        for (k in w.sektoren.keys) w.sektoren[k] = (w.sektoren.getValue(k) * (1 + (when (k) { "Industrie" -> -0.006 - (w.energiepreis - 100) * 0.0004 + (w.ind.getValue("INNOVATION") - 62) * 0.0004; "Information" -> 0.02 + (w.ind.getValue("DIGITAL") - 42) * 0.0006; "Energie und Wasser" -> 0.004; "Bau" -> (w.ind.getValue("WOHNEN") - 38) * 0.0004; "Öffentliches, Bildung, Gesundheit" -> 0.004; else -> 0.0 }) / 12)).coerceAtLeast(0.2)
        val sekt = w.sektoren.values.sum(); for (k in w.sektoren.keys) w.sektoren[k] = w.sektoren.getValue(k) / sekt * 100
        // 6 Bundeshaushalt: laufende Ausführung
        val h = w.haushalt; val konj = (w.luecke * 0.004 + (w.inflation - 2) * 0.004) * h.steuern
        val ein = (h.steuern + h.sonstige + konj) / 12; val aus = (h.ausgaben.values.sum() + h.zinsen + zusatz + (w.arbeitslosigkeit - 5.7) * 2.4) / 12; w.eingenommen += ein; w.ausgegeben += aus
        w.schuldenBund = (w.schuldenBund + aus - ein).coerceAtLeast(0.0)
        val rest = (w.strukturell["restschuld"] ?: 749.0) * (w.preisniveau / 100).pow(0.6); w.schuldenGesamt = w.schuldenBund + rest + s.laender.values.sumOf { it.kasse } * -0.001
        // 7 Gesellschaftliche Größen
        val jahre = (s.tag - s.szenario.start) / 365.0
        for (i in Ind.entries) {
            val soll = w.strukturell["basis:${i.ressort}"] ?: 1.0; val ist = (h.ausgaben[i.ressort] ?: 0.0) / w.bipNominal * 100
            val ziel = (w.strukturell["ind:${i.name}"] ?: 50.0) + 14 * (ist / soll.coerceAtLeast(0.01) - 1).coerceIn(-0.8, 1.2) + weich(Parlamente.wirkung(s, i.name), 34.0) - (jahre * 0.35).coerceAtMost(7.0) + (if (i == Ind.SOZIALES) -(w.inflation - 2).coerceAtLeast(0.0) * 0.9 - (w.arbeitslosigkeit - 5.6) * 0.8 else 0.0) + (if (i == Ind.WOHNEN) -(w.zuwanderung - 330) * 0.006 - (w.leitzins - 3) * 0.6 else 0.0)
            w.ind[i.name] = (w.ind.getValue(i.name) + (ziel - w.ind.getValue(i.name)) * 0.055 + s.normal() * 0.22).coerceIn(3.0, 97.0)
        }
        w.strukturell["gewohnt"] = (w.strukturell["gewohnt"] ?: 51.0).let { it + (w.ind.values.average() - it) * 0.028 }
        w.ungleichheit = (w.ungleichheit + (50 + weich(Parlamente.wirkung(s, "ungleich"), 15.0) - (w.ind.getValue("SOZIALES") - 60) * 0.25 - w.ungleichheit) * 0.03).coerceIn(15.0, 85.0)
        val vz = 45 + weich(Parlamente.wirkung(s, "vertrauen"), 14.0) + ((s.regierungen["BT"]?.zustimmung ?: 40.0) - 42) * 0.22 + (w.ind.values.average() - 52) * 0.5 - (w.inflation - 2.5).coerceAtLeast(0.0) * 1.1; w.vertrauen = (w.vertrauen + (vz - w.vertrauen) * 0.05 + s.normal() * 0.35).coerceIn(8.0, 88.0)
        // 8 Länder und Heimatgemeinde
        val mitLandesrecht = s.wirkungen.filter { it.ebene == Ebene.LAND }.mapNotNull { it.land }.toSet()
        for (l in s.laender.values) {
            l.bip *= (w.bipNominal / x).coerceAtLeast(0.98) * (1 + (w.inflation + w.potenzial + s.normal() * 0.6) / 1200); l.alq = (l.alq + (w.arbeitslosigkeit + (l.sensibel["SOZIALES"] ?: 0.0) * -0.62 + Parlamente.wirkung(s, "alq", l.id) * 0.8 - l.alq) * 0.08 + s.normal() * 0.04).coerceIn(1.5, 22.0)
            for (i in Ind.entries) l.ind[i.name] = (l.ind.getValue(i.name) + (w.ind.getValue(i.name) + (l.sensibel[i.name] ?: 0.0) + (if (l.id in mitLandesrecht) weich(Parlamente.wirkung(s, i.name, l.id), 16.0) else 0.0) + Arbeitsplatz.etatWirkung(l, i.name) - l.ind.getValue(i.name)) * 0.07 + s.normal() * 0.2).coerceIn(3.0, 97.0)
        }
        s.gemeinden[s.ich.gemeinde]?.let { g -> val l = s.laender.getValue(g.land); g.kasse += g.ew * (2.1 + w.wachstum * 0.35 - (l.alq - 6) * 0.2); for (i in Ind.entries) g.ind[i.name] = (g.ind.getValue(i.name) + (l.ind.getValue(i.name) + weich(Parlamente.wirkung(s, i.name, gemeinde = g.id), 18.0) + g.projekte.filter { it.abgeschlossen && it.ind == i.name }.sumOf { it.wirkung } - g.ind.getValue(i.name)) * 0.08 + s.normal() * 0.3).coerceIn(3.0, 97.0); for (p in g.projekte) if (!p.abgeschlossen && s.tag >= p.fertig) { p.abgeschlossen = true; s.chronik.add(0, Chronik(s.tag, "Kommune", "Fertiggestellt: ${p.titel}", "Das Projekt wirkt sich nun vor Ort aus.")) } }
        // 9 Themenkonjunktur
        for (i in s.themen.indices) s.themen[i] = (s.themen[i] + (1.0 - s.themen[i]) * 0.09 + s.normal() * 0.035).coerceIn(0.45, 2.3)
        if (w.inflation > 4) { s.themen[0] += 0.05; s.themen[1] += 0.05 }; if (w.arbeitslosigkeit > 7) s.themen[0] += 0.07; if (w.zuwanderung > 600) s.themen[5] += 0.07; if (s.welt.spannung > 62) s.themen[9] += 0.07; if (w.energiepreis > 120) s.themen[3] += 0.08
        messen(w, s.tag)
        if (s.tag.datum.monthValue == 1) jahreswechsel(s)
        if (s.tag.datum.monthValue == 9) haushaltsverfahren(s)
        nachholen(s)
    }

    private fun schock(s: Spielstand) {
        val w = s.wirtschaft; val t = listOf(Triple("Energiepreise steigen sprunghaft", -1.5, "strom"), Triple("Handelskonflikt belastet den Export", -1.3, "hafen"), Triple("Unruhe an den Finanzmärkten", -1.8, "boerse"), Triple("Gestörte Lieferketten", -1.1, "hafen"), Triple("Nachfrageschub aus dem Ausland", 1.3, "auto"), Triple("Technologiesprung stärkt Investitionen", 1.1, "rechenzentrum"))
        val (n, v, bild) = s.waehle(t); w.schock = v * s.zwischen(0.6, 1.3) * (if (v < 0) s.szenario.krisen.coerceIn(0.5, 1.8) else 1.0); w.schockText = n; w.schockBis = s.tag + s.zwischen(110, 330)
        Medien.bericht(s, "Wirtschaft", n, "Fachleute rechnen mit ${if (v < 0) "spürbaren Folgen für Wachstum, Preise und Haushalt" else "Rückenwind für Betriebe und Arbeitsmarkt"}. Wie stark die Wirkung ausfällt, hängt auch von der Reaktion der Politik ab.", 4, bild)
        s.story.ketten += (if (v < 0) "krise_wirtschaft" else "boom_wirtschaft") to s.tag + 9
    }

    /** Zulässige Nettokreditaufnahme nach modellierter Schuldenregel. */
    fun kreditrahmen(s: Spielstand): Double { val w = s.wirtschaft; return w.bipNominal * (0.0035 + (-w.luecke).coerceAtLeast(0.0) * 0.0022 + (if (s.story.marken["schuldenregel"] != null) 0.009 else 0.0)) + ausnahme(w) }
    /** Der geltende Haushalt stammt aus der Ausgangslage und nicht aus einem Beschluss im Spiel. */
    fun vorSpielbeginn(s: Spielstand): Boolean { val h = s.wirtschaft.haushalt; val v = s.vorlagen.firstOrNull { it.haushalt?.jahr == h.jahr && it.stufe == VorlagenStufe.IN_KRAFT }; return if (v != null) v.eingebracht < s.szenario.start else h.jahr <= s.szenario.start.datum.year }
    /** Seit der Grundgesetzänderung vom März 2025: Verteidigungs- und Sicherheitsausgaben oberhalb von einem Prozent des BIP zählen nicht zur Schuldenregel. */
    fun ausnahme(w: Wirtschaft): Double = if ("bereichsausnahme" !in w.strukturell) 0.0 else ((w.haushalt.ausgaben["verteidigung"] ?: 0.0) + (w.strukturell["ausnahme"] ?: 0.0) - w.bipNominal * 0.01).coerceAtLeast(0.0)

    /** Nachtrag übernimmt die geltenden Ansätze ohne zweite jährliche Fortschreibung. */
    fun nachtragsentwurf(s: Spielstand): Haushalt {
        val h = s.wirtschaft.haushalt
        return Haushalt(h.jahr, h.ausgaben.toMutableMap(), h.zinsen, h.steuern, h.sonstige, h.nka)
    }

    fun entwurf(s: Spielstand, jahr: Int): Haushalt {
        val w = s.wirtschaft; val h = w.haushalt; val nom = 1 + (w.inflation.coerceIn(0.0, 6.0) + w.potenzial) / 100
        val neu = LinkedHashMap<String, Double>()
        for ((r, v) in h.ausgaben) { val alt = w.strukturell["gesetz:$r"] ?: 0.0; val g = Parlamente.laufendeKosten(s, r).coerceAtLeast(0.0); neu[r] = ((v - alt) * (1 + (nom - 1) * (if (r == "arbeit") 1.12 else 0.86)) + g).coerceAtLeast(0.3) }
        val ein = Parlamente.laufendeKosten(s) - s.bundesressorts.keys.sumOf { Parlamente.laufendeKosten(s, it).coerceAtLeast(0.0) }
        val altEin = w.strukturell["gesetz:einnahmen"] ?: 0.0
        val st = (h.steuern - altEin) * (1 + (nom - 1) * 1.02 + w.luecke * 0.001) - ein; val so = h.sonstige * (1 + (nom - 1) * 0.5)
        val zi = w.schuldenBund * w.zinssatz / 100; val e = Haushalt(jahr, neu, zi.r1(), st.r1(), so.r1(), 0.0)
        val rahmen = kreditrahmen(s); val fehl = -e.saldo - rahmen
        if (fehl > 0) { val sum = neu.values.sum(); for (r in neu.keys) neu[r] = neu.getValue(r) * (1 - fehl / sum) } else if (fehl < -8) { val sum = neu.values.sum(); for (r in neu.keys) neu[r] = neu.getValue(r) * (1 + (-fehl - 4) * 0.7 / sum) }
        for (r in neu.keys) neu[r] = neu.getValue(r).r1(); e.nka = (-e.saldo).r1(); return e
    }
    /** Vorläufige Haushaltsführung endet, sobald der Bundestag den laufenden Haushalt nachträglich beschließt. */
    private fun nachholen(s: Spielstand) {
        val h = s.wirtschaft.haushalt; val r = s.regierungen.getValue("BT"); if (s.wirtschaft.haushaltsstatus == "beschlossen" || h.jahr != s.tag.datum.year || r.geschaeftsfuehrend || s.parlamente.getValue("BT").aufgeloest) return
        if (s.vorlagen.any { it.haushalt?.jahr == h.jahr && !it.stufe.beendet } || s.tag - (s.story.marken["nachtrag"] ?: -999) < 120) return
        s.story.marken["nachtrag"] = s.tag; Parlamente.einbringen(s, "haushalt", Ebene.BUND, "BT", 100, "", s.inhaber(AmtTyp.MINISTER, "finanzen")?.id ?: "", r.parteien.first(), "Bundeshaushalt ${h.jahr}", haushalt = Haushalt(h.jahr, h.ausgaben.toMutableMap(), h.zinsen, h.steuern, h.sonstige, h.nka))
    }
    private fun haushaltsverfahren(s: Spielstand) {
        if (s.parlamente.getValue("BT").aufgeloest || s.regierungen.getValue("BT").geschaeftsfuehrend) return
        val j = s.tag.datum.year + 1; val e = entwurf(s, j)
        if (s.darf(Recht.HAUSHALT_BUND) && "haushalt" !in s.ich.delegation) s.entscheidungen += Entscheidung(s.neu("d"), "haushalt", "Haushalt $j aufstellen", "Der Entwurf für $j muss in den Bundestag. Du kannst die Einzelpläne selbst verteilen oder den Vorschlag des Hauses übernehmen.", listOf(Option("Vorschlag des Hauses einbringen")), s.tag + 25, true, ref = "$j", seit = s.tag)
        else Parlamente.einbringen(s, "haushalt", Ebene.BUND, "BT", 100, "", s.inhaber(AmtTyp.MINISTER, "finanzen")?.id ?: "", s.regierungen.getValue("BT").parteien.first(), "Bundeshaushalt $j", haushalt = e)
    }
    private fun jahreswechsel(s: Spielstand) {
        val w = s.wirtschaft; val j = s.tag.datum.year; w.ausgegeben = 0.0; w.eingenommen = 0.0; if (w.haushalt.jahr >= j) return
        val v = s.vorlagen.firstOrNull { it.haushalt?.jahr == j && it.stufe == VorlagenStufe.IN_KRAFT }
        val neu = v?.haushalt ?: entwurf(s, j).also { it.ausgaben.keys.toList().forEach { r -> it.ausgaben[r] = (it.ausgaben.getValue(r) * 0.985).r1() }; it.nka = (-it.saldo).r1() }
        w.haushalt = neu; w.haushaltsstatus = if (v != null) "beschlossen" else "vorläufige Haushaltsführung"
        w.strukturell.keys.filter { it.startsWith("gesetz:") }.forEach { w.strukturell.remove(it) }
        for (r in s.bundesressorts.keys) w.strukturell["gesetz:$r"] = Parlamente.laufendeKosten(s, r).coerceAtLeast(0.0)
        w.strukturell["gesetz:einnahmen"] = Parlamente.laufendeKosten(s) - s.bundesressorts.keys.sumOf { Parlamente.laufendeKosten(s, it).coerceAtLeast(0.0) }
        if (v == null) Medien.bericht(s, "Bund", "Vorläufige Haushaltsführung $j", "Ein beschlossener Haushalt liegt nicht vor. Neue Ausgaben sind bis dahin nur eingeschränkt möglich.", 3, "ministerium")
    }

    /** Wirkungsvorschau für Beschlüsse: Spannweite statt Scheingenauigkeit. */
    fun vorschau(s: Spielstand, ids: String, skala: Int): List<Triple<String, ClosedFloatingPointRange<Double>, Int>> = Parlamente.module(ids).flatMap { it.wirkungen }.filter { it.wert != 0.0 && it.groesse != "schuldenregel" }.groupBy { it.groesse }.map { (g, l) -> val x = l.sumOf { it.wert } * skala / 100; Triple(g, minOf(x * 0.6, x * 1.25)..maxOf(x * 0.6, x * 1.25), l.maxOf { it.monate }) }
}
