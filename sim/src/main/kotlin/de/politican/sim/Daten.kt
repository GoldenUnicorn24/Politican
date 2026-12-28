package de.politican.sim

import kotlinx.serialization.Serializable

/** Datierte Ausgangslage. Die Kennung steht als `datensatz` im Spielstand und bleibt dort unverändert. */
class Startlage(val id: Int, val stichtag: Tag, val titel: String, val text: String, val empfohlen: Boolean)

class PersonDaten(val id: String, val vor: String, val nach: String, val geb: Tag, val g: Geschlecht, val land: String) { val name get() = "$vor $nach" }
/** Öffentliches Amt mit Gültigkeitszeitraum; `von` = 0 bedeutet vor dem 01.01.2024, `bis` = 0 bedeutet am letzten Stichtag im Amt. */
class Amtszeit(val person: String, val partei: String?, val funktion: String, val von: Tag, val bis: Tag, val quelle: String, val titel: String) { fun gilt(t: Tag) = von <= t && (bis == 0 || bis > t) }
class Mandat(val person: String, val partei: String?, val land: String, val wk: Int, val direkt: Boolean, val von: Tag, val bis: Tag, val wp: Int, private val fraktionen: List<Triple<String, Tag, Tag>>) {
    fun gilt(t: Tag) = von <= t && (bis == 0 || bis > t)
    /** Zuordnung zur Sitzverteilung: Fraktion am Stichtag, sonst Partei; Fraktionslose zählen zu „Sonstige“. */
    fun gruppe(t: Tag): String {
        val f = fraktionen.lastOrNull { it.second <= t && (it.third == 0 || it.third > t) }?.first ?: "-"
        return when { f == "union" -> partei?.takeIf { it == "csu" } ?: "cdu"; f != "-" -> f; partei == "ssw" -> "ssw"; partei in setOf("lin", "bsw") && wp == 20 -> partei!!; else -> "son" }
    }
}
class Kennzahl(val id: String, val werte: Map<Int, Double>, val einheit: String, val einordnung: String, val quelle: String)
class Landwerte(val ew: Double?, val bip: Double?, val wachstum: Double?, val alq: Double?, val infl: Double?, val schulden: Double?, val wehr: Double?, val jahr: Int)
@Serializable class WkErgebnis25(val nr: Int, val wb: Int, val waehler: Int, val erst: Map<String, Int>, val zweit: Map<String, Int>, val sitz: Boolean)

/** Alle datierten Tatsachen. Nichts davon ändert einen laufenden Spielstand; gelesen wird beim Anlegen einer Laufbahn und zum Nachschlagen. */
object Daten {
    private fun z(n: String) = Inhalt.lies(n).lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split("|") }
    private fun t(s: String): Tag = if (s.isBlank()) 0 else tag(s)
    /** Neueste zuerst. */
    val lagen: List<Startlage> by lazy { z("szenarien.txt").map { Startlage(it[0].toInt(), tag(it[1]), it[2], it[3], it.getOrNull(4) == "ja") }.sortedByDescending { it.stichtag }.toList() }
    fun lage(id: Int): Startlage = lagen.firstOrNull { it.id == id } ?: lagen.last()
    /** Letzter Stichtag, der nicht nach dem gewünschten Start liegt. Vor 2024 dient der älteste Stand als Vorlage. */
    fun lageFuer(start: Tag): Startlage = lagen.firstOrNull { it.stichtag <= start } ?: lagen.last()
    /** Größte Spanne, die nach einem Stichtag tageweise vorgespielt wird; danach verschiebt das Spiel die Ausgangslage. */
    const val VORLAUF_MAX = 1200

    val personen: Map<String, PersonDaten> by lazy { z("personen.txt").map { PersonDaten(it[0], it[1], it[2], tag(it[3]), if (it[4] == "w") Geschlecht.W else Geschlecht.M, it[5]) }.associateBy { it.id } }
    val amtszeiten: List<Amtszeit> by lazy { z("amtszeiten.txt").map { Amtszeit(it[0], it[1].ifBlank { null }, it[2], t(it[3]), t(it[4]), it[5], it.getOrElse(6) { "" }) }.toList() }
    val mandate: List<Mandat> by lazy {
        z("abgeordnete.txt").map { a -> Mandat(a[0], a[1].ifBlank { null }, a[2], a[3].toIntOrNull() ?: 0, a[4] == "D", t(a[5]), t(a[6]), a[7].toInt(), a[8].split(";").filter { it.isNotBlank() }.map { f -> f.split(",").let { Triple(it[0], t(it[1]), t(it[2])) } }) }.toList()
    }
    private val mandatNachPerson: Map<String, List<Mandat>> by lazy { mandate.groupBy { it.person } }
    fun mandat(person: String, tag: Tag): Mandat? = mandatNachPerson[person]?.firstOrNull { it.gilt(tag) }
    fun aemterAm(tag: Tag): List<Amtszeit> = amtszeiten.filter { it.gilt(tag) }
    /** Tatsächliche Zusammensetzung des Bundestages am Tag, gezählt aus den Stammdaten. */
    fun bundestag(tag: Tag): Map<String, Int> = mandate.filter { it.gilt(tag) }.groupingBy { it.gruppe(tag) }.eachCount()

    val kennzahlen: Map<String, Kennzahl> by lazy {
        val ids = listOf(2024, 2025, 202505, 202612)
        z("wirtschaft.txt").map { a -> Kennzahl(a[0], ids.mapIndexedNotNull { i, d -> a[i + 1].toDoubleOrNull()?.let { d to it } }.toMap(), a[5], a[6], a[7]) }.associateBy { it.id }
    }
    fun wert(id: String, ds: Int): Double = requireNotNull(kennzahlen[id]?.werte?.get(ds)) { "Kennzahl $id fehlt für $ds" }
    class LandZeile(val ew: Double, val ewStand: String, val bip: Double, val bipJahr: Int)
    val laender: Map<Pair<String, Int>, LandZeile> by lazy { z("laenderdaten.txt").associate { (it[0] to it[1].toInt()) to LandZeile(it[2].toDouble(), it[3], it[4].toDouble(), it[5].toInt()) } }

    // ---- Bundestagswahlen je Wahlkreis
    val bt25: List<WkErgebnis25> by lazy { Inhalt.json.decodeFromString<List<WkErgebnis25>>(Inhalt.lies("ergebnis_bt25.json")) }
    private val wk25: List<WkDaten> by lazy { val e = bt25.associateBy { it.nr }; Inhalt.wahlkreise.map { w -> val x = e.getValue(w.nr); WkDaten(w.nr, w.land, w.name, x.wb, x.waehler, x.erst, x.zweit, w.ew, w.dichte, w.u18, w.ue60, w.einkommen, w.bip, w.industrie, w.alq) } }
    private val wk25NachNr by lazy { wk25.associateBy { it.nr } }
    /** Wahlkreise mit dem letzten amtlichen Ergebnis vor dem Stichtag: 2021 (umgerechnet) oder 2025 (endgültig). */
    fun wahlkreise(ds: Int): List<WkDaten> = if (ds >= 202505) wk25 else Inhalt.wahlkreise
    fun wk(ds: Int, nr: Int): WkDaten? = if (ds >= 202505) wk25NachNr[nr] else Inhalt.wkNachNr[nr]
    private val anteile = HashMap<Boolean, Map<String, Map<String, Double>>>()
    /** Zweitstimmenanteile je Land (0..1) aus dem jeweils gültigen amtlichen Ergebnis. */
    @Synchronized fun landAnteile(ds: Int): Map<String, Map<String, Double>> = anteile.getOrPut(ds >= 202505) {
        wahlkreise(ds).groupBy { it.land }.mapValues { (_, ks) -> val g = ks.sumOf { it.zweit.values.sum() }.toDouble(); val r = HashMap<String, Double>(); ks.forEach { k -> k.zweit.forEach { (p, v) -> r.merge(p, v / g, Double::plus) } }; r }
    }

    // ---- Staaten der Welt
    private val berichtsjahr = mapOf(2024 to 2023, 2025 to 2024, 202505 to 2024, 202612 to 2025)
    /** Werte des Berichtsjahres; fehlt eines, gilt das letzte frühere. `null` heißt: keine veröffentlichte Angabe. */
    fun land(d: LandDaten, ds: Int): Landwerte {
        val j = berichtsjahr[ds] ?: 2023
        fun w(i: Int): Double? = (j downTo 2022).firstNotNullOfOrNull { d.reihe[it.toString()]?.getOrNull(i) }
        return Landwerte(w(0), w(1), w(2), w(3), w(4), w(5), w(6), j)
    }
    fun spitze(d: LandDaten, ds: Int): String = when (ds) { 2024 -> d.spitze24; 2025 -> d.spitze25; else -> d.spitzen[ds.toString()] ?: d.spitze25 }
    fun spitzentitel(d: LandDaten, ds: Int): String = if (ds >= 202612 && d.titelNeu.isNotBlank()) d.titelNeu else d.titel
}

val Spielstand.wahlkreise: List<WkDaten> get() = Daten.wahlkreise(szenario.datensatz)
/** Zuschnitt der Bundesministerien: seit Mai 2025 gilt eine andere Aufteilung mit eigenem Digitalressort. */
fun ressorts(ds: Int): Map<String, String> = if (ds >= 202505) RESSORTS25 else RESSORTS
val Spielstand.bundesressorts: Map<String, String> get() = ressorts(szenario.datensatz)
