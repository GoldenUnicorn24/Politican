package de.politican.sim

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
class WkDaten(
    val nr: Int, val land: String, val name: String, val wb: Int, val waehler: Int, val erst: Map<String, Int>, val zweit: Map<String, Int>,
    val ew: Int, val dichte: Double, val u18: Double, val ue60: Double, val einkommen: Int, val bip: Int, val industrie: Double, val alq: Double,
)

@Serializable
class LandDaten(
    val iso: String, val iso2: String, val name: String, val hauptstadt: String, val ew: Long, val bip: Double, val wachstum: Double, val alq: Double,
    val infl: Double, val schulden: Double, val wehr: Double, val staatsform: String, val kontinent: String, val eu: Boolean, val nato: Boolean,
    val g7: Boolean, val g20: Boolean, val kern: Boolean = false, val spitze24: String = "", val spitze25: String = "", val titel: String = "",
    val handelsgewicht: Double = 0.0, val vertrauen: Int = 50, val hinweis: String = "",
    val reihe: Map<String, List<Double?>> = emptyMap(), val spitzen: Map<String, String> = emptyMap(), val titelNeu: String = "",
)

@Serializable class KarteDe(val w: Int, val h: Int, val wahlkreise: Map<String, List<String>>, val laender: Map<String, List<String>>)
@Serializable class KarteWelt(val w: Int, val h: Int, val laender: Map<String, List<String>>)

class Massnahme(
    val id: String, val titel: String, val ebenen: Set<Ebene>, val ressort: String, val linien: Map<Int, Int>, val kosten: Double, val einmalig: Double,
    val wirkungen: List<Wirkung>, val zustimmung: Boolean, val risiko: Int, val text: String, val chance: String, val gefahr: String,
) {
    class Wirkung(val groesse: String, val wert: Double, val monate: Int)
    /** Übereinstimmung einer Programmatik mit der Maßnahme, -100..100. */
    fun naehe(pos: IntArray): Int {
        var s = 0.0; var w = 0.0
        for ((f, l) in linien) {
            val g = 0.5 + kotlin.math.abs(l) / 100.0
            // Nähe zur Linie, zusätzlich zählt, ob man auf derselben Seite der Mitte steht.
            val d = 70 - kotlin.math.abs(pos[f] - l) * 1.05
            val seite = pos[f] * l / 100.0 * 0.45
            s += g * (d + seite); w += g
        }
        return (s / w).toInt().coerceIn(-100, 100)
    }
}

class Ereignis(
    val id: String, val art: String, val gewicht: Double, val pause: Int, val bedingungen: List<String>, val titel: String, val text: String,
    val optionen: List<Option>, val nurKette: Boolean, val nachricht: Boolean, val bild: String,
)

class GemeindeDaten(val land: String, val name: String, val ew: Int, val wk: Int, val wahl: Tag) { val id get() = "$land-" + name.lowercase().replace(Regex("[^a-zäöüß]"), "") }

class LandtagDaten(
    val land: String, val name: String, val hauptstadt: String, val stimmen: Int, val groesse: Int, val periode: Int, val jahre: Set<Int>, val wahl: Tag, val naechste: Tag,
    val prozent: Map<String, Double>, val sitze: Map<String, Int>, val regierung: List<String>, val geplantAb: Tag, val geplant: List<String>, val verhandlung: List<String> = emptyList(),
)

class ParteiDaten(
    val id: String, val kurz: String, val name: String, val farbe: Long, val gruendung: Tag, val mitglieder: Map<Int, Int>, val kasse: Double, val umfrage: Map<Int, Double>,
    val pos: IntArray, val profil: String, val fluegel: List<String>, val ab: Int,
)


class ChatBaustein(val absicht: String, val kreis: String, val ton: String, val min: Int, val max: Int, val texte: List<String>)

/** Gebündelte, unveränderliche Inhalte. Alles wird lokal aus den Ressourcen gelesen. */
object Inhalt {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = false; allowSpecialFloatingPointValues = false }
    fun lies(name: String): String = requireNotNull(Inhalt::class.java.getResourceAsStream("/data/$name")) { "Datendatei fehlt: $name" }.use { it.readBytes().toString(Charsets.UTF_8) }
    internal fun datenzeilen(name: String): List<String> = zeilen(name).toList()
    private fun zeilen(name: String) = lies(name).lineSequence().filter { it.isNotBlank() && !it.startsWith("#") }

    val wahlkreise: List<WkDaten> by lazy { json.decodeFromString<List<WkDaten>>(lies("wahlkreise.json")) }
    val wkNachNr: Map<Int, WkDaten> by lazy { wahlkreise.associateBy { it.nr } }
    val welt: List<LandDaten> by lazy { json.decodeFromString<List<LandDaten>>(lies("laender_welt.json")) }
    val weltNachIso: Map<String, LandDaten> by lazy { welt.associateBy { it.iso } }
    val karteDe: KarteDe by lazy { json.decodeFromString(KarteDe.serializer(), lies("karte_de.json")) }
    val karteWelt: KarteWelt by lazy { json.decodeFromString(KarteWelt.serializer(), lies("karte_welt.json")) }

    private fun paare(s: String): Map<String, Double> = s.split(",").filter { it.isNotBlank() }.associate { val (a, b) = it.trim().split(" "); a to b.toDouble() }

    private fun jeLage(s: String): Map<Int, Double> = s.split(",").mapIndexed { i, v -> listOf(2024, 2025, 202505, 202612)[i] to v.toDouble() }.toMap()
    val parteien: List<ParteiDaten> by lazy {
        zeilen("parteien.txt").map { z ->
            val a = z.split("|")
            ParteiDaten(a[0], a[1], a[2], 0xFF000000 or a[3].toLong(16), tag(a[4]), jeLage(a[5]).mapValues { it.value.toInt() }, a[6].toDouble() * 1e6, jeLage(a[7]),
                a[8].split(",").map { it.toInt() }.toIntArray(), a[9], a[10].split(";"), a[11].toInt())
        }.toList()
    }
    val fiktivparteien: Map<String, List<String>> by lazy { zeilen("fiktivparteien.txt").map { it.split("|") }.associateBy { it[0] } }
    val gemeinden: List<GemeindeDaten> by lazy { zeilen("gemeinden.txt").map { val a = it.split("|"); GemeindeDaten(a[0], a[1], a[2].toInt(), a[3].toInt(), tag(a[4])) }.toList() }
    val landtage: List<LandtagDaten> by lazy {
        zeilen("landtage.txt").map { z ->
            val a = z.split("|"); val g = a[12].split(":")
            LandtagDaten(a[0], a[1], a[2], a[3].toInt(), a[4].toInt(), a[5].toInt(), a[6].split(",").map { if (it.length == 2) 2000 + it.toInt() else 200000 + it.toInt() }.toSet(), tag(a[7]), tag(a[8]), paare(a[9]),
                paare(a[10]).mapValues { it.value.toInt() }, a[11].split(","), if (g.size > 1 && g[0] != "verhandlung") tag(g[0]) else 0, if (g.size > 1 && g[0] != "verhandlung") g[1].split(",") else emptyList(), if (g[0] == "verhandlung") g[1].split(",") else emptyList())
        }.toList()
    }
    val massnahmen: List<Massnahme> by lazy {
        zeilen("massnahmen.txt").map { z ->
            val a = z.split("|")
            Massnahme(a[0], a[1], a[2].map { when (it) { 'B' -> Ebene.BUND; 'L' -> Ebene.LAND; else -> Ebene.KOMMUNE } }.toSet(), a[3],
                a[4].split(",").associate { val (f, w) = it.split(":"); Feld.valueOf(f).ordinal to w.toInt() }, a[5].toDouble(), a[6].toDouble(),
                a[7].split(",").filter { it.isNotBlank() }.map { val (g, r) = it.split(":"); val (w, m) = r.split("@"); Massnahme.Wirkung(g, w.toDouble(), m.toInt()) },
                a[8] == "Z", a[9].toInt(), a[10], a[11], a[12])
        }.toList()
    }
    val massnahmeNachId: Map<String, Massnahme> by lazy { massnahmen.associateBy { it.id } }

    val ereignisse: List<Ereignis> by lazy { listOf("ereignisse_politik.txt", "ereignisse_staat.txt", "ereignisse_leben.txt").flatMap { ereignisseAus(lies(it)) } }
    val ereignisNachId: Map<String, Ereignis> by lazy { ereignisse.associateBy { it.id } }

    /** Format siehe docs/INHALTE.md. */
    fun ereignisseAus(text: String): List<Ereignis> = text.split(Regex("(?m)^@ ")).drop(1).map { block ->
        val z = block.trim().lines().filter { it.isNotBlank() }
        val k = z[0].split("|").map { it.trim() }
        val merk = k.getOrElse(4) { "" }
        val opt = z.drop(3).filter { it.startsWith(">") }.map { l ->
            val (kopf, rest) = l.drop(1).split("|", limit = 2).let { it[0].trim() to it.getOrElse(1) { "" } }
            val seiten = rest.split("||"); val gut = seiten[0].split("|"); val schlecht = seiten.getOrNull(1)?.split("|")
            val probe = Regex("\\?(\\w+) (\\d+)$").find(kopf)
            Option(kopf.substringBefore(" ?").trim(), gut[0].trim(), gut.getOrElse(1) { "" }.trim(), probe?.let { "${it.groupValues[1].uppercase()}:${it.groupValues[2]}" } ?: "",
                schlecht?.getOrNull(0)?.trim() ?: "", schlecht?.getOrNull(1)?.trim() ?: "")
        }
        Ereignis(k[0], k[1], k[2].toDouble(), k[3].toInt(), merk.split(" ").filter { it.isNotBlank() && !it.startsWith("#") }, z[1].trim(), z[2].trim(), opt,
            k[2].toDouble() == 0.0, merk.contains("#news"), Regex("#bild:(\\w+)").find(merk)?.groupValues?.get(1) ?: "")
    }

    val chatNachArt: Map<String, List<ChatBaustein>> by lazy { chat.groupBy { it.absicht } }
    val chat: List<ChatBaustein> by lazy {
        zeilen("chat.txt").map { val a = it.split("|"); val (lo, hi) = a[3].split("-"); ChatBaustein(a[0], a[1], a[2], lo.toInt(), hi.toInt(), a.drop(4)) }.toList()
    }
    val glossar: List<Pair<String, String>> by lazy { zeilen("glossar.txt").map { it.split("|").let { a -> a[0] to a[1] } }.toList() }

    private val namen: Map<String, List<String>> by lazy { zeilen("namen.txt").associate { it.substringBefore("=") to it.substringAfter("=").split(",") } }
    val vorW get() = namen.getValue("w"); val vorM get() = namen.getValue("m"); val nachnamen get() = namen.getValue("nach"); val berufe get() = namen.getValue("beruf")
    val haltungen get() = namen.getValue("ziel")
}

/** Deterministischer Zufall: Der Zustand liegt im Spielstand und wird mitgespeichert. */
fun Spielstand.zufallLong(): Long {
    rng += -0x61c8864680b583ebL
    var z = rng
    z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
    z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
    return z xor (z ushr 31)
}
fun Spielstand.zufall(): Double = (zufallLong() ushr 11) * (1.0 / (1L shl 53))
fun Spielstand.zufall(n: Int): Int = if (n <= 1) 0 else (zufall() * n).toInt()
fun Spielstand.zwischen(a: Double, b: Double): Double = a + zufall() * (b - a)
fun Spielstand.zwischen(a: Int, b: Int): Int = a + zufall(b - a + 1)
fun Spielstand.normal(): Double { var s = 0.0; repeat(6) { s += zufall() }; return (s - 3.0) * 1.4142 }
fun Spielstand.chance(p: Double): Boolean = zufall() < p
fun <T> Spielstand.waehle(l: List<T>): T = l[zufall(l.size)]

fun Double.r1() = kotlin.math.round(this * 10) / 10
fun Double.r2() = kotlin.math.round(this * 100) / 100
fun Double.zahl(st: Int = 1): String = String.format(java.util.Locale.GERMANY, "%,.${st}f", this).let { if (it.startsWith("-")) (if (it.any { c -> c in '1'..'9' }) "−" else "") + it.drop(1) else it }
fun Double.vz(st: Int = 1): String = (if (this >= 0) "+" else "−") + kotlin.math.abs(this).zahl(st)
fun Int.punkt(): String = String.format(java.util.Locale.GERMANY, "%,d", this).replace("-", "−")
fun Double.euro(): String = if (kotlin.math.abs(this) >= 1e6) "${(this / 1e6).zahl(1)} Mio. €" else "${this.toLong().toInt().punkt()} €"
private val MONATE = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
private val WTAGE = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
/** „Erzieher/in“ passend zur Person; bei „divers“ bleibt die neutrale Schreibweise. */
fun berufstitel(g: Geschlecht, t: String): String = when (g) {
    Geschlecht.D -> t
    Geschlecht.W -> when (t) { "Ärztin/Arzt" -> "Ärztin"; "Juristin / Jurist" -> "Juristin"; else -> t.replace("eamter/-beamtin", "eamtin").replace("mann/-frau", "frau").replace("/in", "in") }
    Geschlecht.M -> when (t) { "Ärztin/Arzt" -> "Arzt"; "Juristin / Jurist" -> "Jurist"; else -> t.replace("/-beamtin", "").replace("/-frau", "").replace("/in", "") }
}
val WOCHENTAGE = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
fun Tag.text(): String = datum.let { "${it.dayOfMonth}. ${MONATE[it.monthValue - 1]} ${it.year}" }
fun Tag.kurz(): String = datum.let { "%02d.%02d.%d".format(it.dayOfMonth, it.monthValue, it.year) }
fun Tag.mitWochentag(): String = "${WTAGE[wochentag]}, ${text()}"
/** 0 = Montag … 6 = Sonntag */
/** Bundesweite gesetzliche Feiertage. Regionale Feiertage sind nicht abgebildet. */
fun Tag.feiertag(): String? {
    val d = datum; when (d.monthValue * 100 + d.dayOfMonth) { 101 -> return "Neujahr"; 501 -> return "Tag der Arbeit"; 1003 -> return "Tag der Deutschen Einheit"; 1225 -> return "Erster Weihnachtstag"; 1226 -> return "Zweiter Weihnachtstag" }
    return when (this - ostern(d.year)) { -2 -> "Karfreitag"; 1 -> "Ostermontag"; 39 -> "Christi Himmelfahrt"; 50 -> "Pfingstmontag"; else -> null }
}
/** Ostersonntag nach der gregorianischen Osterformel. */
fun ostern(j: Int): Tag { val a = j % 19; val b = j / 100; val c = j % 100; val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30; val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7; val m = (a + 11 * h + 22 * l) / 451; val x = h + l - 7 * m + 114; return tag(j, x / 31, x % 31 + 1) }
val Tag.arbeitstag: Boolean get() = wochentag < 5 && feiertag() == null
val Tag.wochentag: Int get() = Math.floorMod(this + 3, 7)
fun Tag.monatsname(): String = MONATE[datum.monthValue - 1]
fun Tag.naechsterSonntag(): Tag { var t = this; while (t.wochentag != 6) t++; return t }
fun Tag.naechster(wt: Int): Tag { var t = this; while (t.wochentag != wt) t++; return t }
fun Tag.plusJahre(j: Int): Tag = datum.plusYears(j.toLong()).toEpochDay().toInt()
fun Tag.plusMonate(m: Int): Tag = datum.plusMonths(m.toLong()).toEpochDay().toInt()
