package de.politican.sim

import kotlinx.serialization.json.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Versioniertes Spielstandformat: GZIP(JSON{format, schema, stand}). Enthält nur Daten, niemals ausführbaren Inhalt. */
object Speicher {
    const val FORMAT = "politican-spielstand"; const val SZENARIO = "politican-szenario"; const val PARTEI = "politican-partei"
    private const val MAX_ROH = 160_000_000; const val MAX_DATEI = 40_000_000
    class Fehler(m: String) : Exception(m)
    private val json = Inhalt.json

    fun schreibe(s: Spielstand): ByteArray = packe(FORMAT, json.encodeToJsonElement(Spielstand.serializer(), s))
    private fun packe(format: String, e: JsonElement): ByteArray { val o = buildJsonObject { put("format", format); put("schema", SCHEMA); put("stand", e) }; return ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(o.toString().toByteArray(Charsets.UTF_8)) } }.toByteArray() }
    private fun entpacke(b: ByteArray, format: String): JsonObject {
        if (b.size > MAX_DATEI) throw Fehler("Die Datei ist zu groß für einen Politican-Spielstand.")
        val roh = try { GZIPInputStream(ByteArrayInputStream(b)).use { g -> val o = ByteArrayOutputStream(); val p = ByteArray(65536); while (true) { val n = g.read(p); if (n < 0) break; o.write(p, 0, n); if (o.size() > MAX_ROH) throw Fehler("Der Inhalt der Datei ist unplausibel groß.") }; o.toString("UTF-8") } } catch (e: Fehler) { throw e } catch (e: Exception) { throw Fehler("Die Datei ist beschädigt oder kein Politican-Export.") }
        val o = try { json.parseToJsonElement(roh).jsonObject } catch (e: Exception) { throw Fehler("Der Inhalt der Datei ist unvollständig.") }
        val f = (o["format"] as? JsonPrimitive)?.contentOrNull; if (f != format) throw Fehler(if (f == null) "Das ist kein Politican-Export." else "Diese Datei enthält etwas anderes ($f).")
        return o
    }
    /** Schema einer Datei, ohne sie ganz zu entpacken. 0, wenn nicht erkennbar. */
    fun version(b: ByteArray): Int = runCatching { GZIPInputStream(ByteArrayInputStream(b)).use { g -> val p = ByteArray(200); var n = 0; while (n < p.size) { val r = g.read(p, n, p.size - n); if (r < 0) break; n += r }; Regex("\"schema\":(\\d+)").find(String(p, 0, n, Charsets.UTF_8))!!.groupValues[1].toInt() } }.getOrDefault(0)
    fun lies(b: ByteArray): Spielstand {
        val o = entpacke(b, FORMAT); val v = o["schema"]?.jsonPrimitive?.intOrNull ?: throw Fehler("Die Versionsangabe fehlt."); if (v > SCHEMA) throw Fehler("Dieser Spielstand stammt aus einer neueren Version (Schema $v). Bitte aktualisiere Politican.")
        val st = migriere(o["stand"]?.jsonObject ?: throw Fehler("Der Spielstand ist leer."), v)
        val s = try { json.decodeFromJsonElement(Spielstand.serializer(), st) } catch (e: Exception) { throw Fehler("Der Spielstand ist unvollständig und kann nicht geladen werden.") }
        if (v < 2) Netzwerk.ableiten(s)
        val m = Pruefung.maengel(s); if (m.isNotEmpty()) throw Fehler("Der Spielstand enthält ungültige Werte: ${m.first()}"); return s
    }
    /** Schrittweise Migration. Schema 0 (Vorabformat) kannte weder Schwierigkeit noch Regionalbonus. */
    fun migriere(st: JsonObject, von: Int): JsonObject {
        var x = st
        if (von < 1) x = JsonObject(x.toMutableMap().apply { put("schema", JsonPrimitive(1)); if ("regionalbonus" !in this) put("regionalbonus", JsonObject(emptyMap())); remove("altlast") })
        // Schema 2 ergänzt Stufen und Verlauf im Netzwerk; fehlende Felder erhalten Vorgaben, die Stufen leitet [Netzwerk.ableiten] ab.
        if (von < 2) x = JsonObject(x.toMutableMap().apply { put("schema", JsonPrimitive(2)) })
        return x
    }
    fun kopie(s: Spielstand): Spielstand = json.decodeFromString(Spielstand.serializer(), json.encodeToString(Spielstand.serializer(), s))
    fun schreibeSzenario(z: Szenario) = packe(SZENARIO, json.encodeToJsonElement(Szenario.serializer(), z))
    fun liesSzenario(b: ByteArray): Szenario = try { json.decodeFromJsonElement(Szenario.serializer(), entpacke(b, SZENARIO)["stand"]!!) } catch (e: Fehler) { throw e } catch (e: Exception) { throw Fehler("Das Szenario ist unvollständig.") }
    fun schreibePartei(p: ParteiVorlage) = packe(PARTEI, json.encodeToJsonElement(ParteiVorlage.serializer(), p))
    fun liesPartei(b: ByteArray): ParteiVorlage = try { json.decodeFromJsonElement(ParteiVorlage.serializer(), entpacke(b, PARTEI)["stand"]!!).also { if (it.pos.size != FELDER) throw Fehler("Die Parteivorlage ist unvollständig.") } } catch (e: Fehler) { throw e } catch (e: Exception) { throw Fehler("Die Parteivorlage ist unvollständig.") }
}
@kotlinx.serialization.Serializable class ParteiVorlage(val name: String, val kurz: String, val slogan: String, val farbe: Long, val pos: IntArray, val prioritaeten: List<Int>, val beitrag: Int, val wappen: Int, val profil: String)

/** Konsistenzregeln, die nach jedem Laden und in allen Langzeittests gelten. */
object Pruefung {
    fun maengel(s: Spielstand): List<String> {
        val m = ArrayList<String>(); fun z(n: String, v: Double, a: Double, b: Double) { if (v.isNaN() || v.isInfinite() || v < a || v > b) m += "$n = $v" }
        val w = s.wirtschaft; z("BIP", w.bipNominal, 800.0, 1e6); z("Inflation", w.inflation, -3.0, 20.0); z("Arbeitslosigkeit", w.arbeitslosigkeit, 0.0, 30.0); z("Schulden Bund", w.schuldenBund, 0.0, 1e6); z("Bevölkerung", w.bevoelkerung, 40.0, 130.0); z("Beschäftigte", w.beschaeftigte, 10.0, 80.0); z("Leitzins", w.leitzins, 0.0, 15.0)
        w.ind.forEach { (k, v) -> z(k, v, 0.0, 100.0) }; z("Sektoren", w.sektoren.values.sum(), 99.0, 101.0); w.haushalt.ausgaben.forEach { (k, v) -> z("Etat $k", v, 0.0, 1e5) }
        s.stand.forEach { (l, a) -> z("Umfrage $l", a.values.sum(), 99.5, 100.5); a.values.forEach { z("Anteil $l", it, 0.0, 100.0) } }
        for (p in s.parlamente.values) { if (p.sitze.values.any { it < 0 }) m += "Negative Sitze ${p.id}"; p.sitze.keys.forEach { if (it !in s.parteien) m += "Unbekannte Partei $it in ${p.id}" } }
        s.wahlen.firstOrNull { it.parlament == "BT" && !it.real }?.let { if (it.sitze.values.sum() != s.wahlrecht.sitze) m += "Sitzsumme ${it.sitze.values.sum()}" }
        val man = s.aemter.filter { it.person == ICH && it.typ in setOf(AmtTyp.MDB, AmtTyp.MDL, AmtTyp.MDEP) }; if (man.size > 1) m += "Doppeltes Parlamentsmandat"
        if (s.aemter.count { it.typ == AmtTyp.KANZLER } > 1) m += "Mehrere Kanzler"
        s.aemter.forEach { if (it.person !in s.personen) m += "Amt ${it.typ} ohne Person" }
        if (ICH !in s.personen) m += "Spielfigur fehlt"; val i = s.ich; listOf("Energie" to i.energie, "Stress" to i.stress, "Gesundheit" to i.gesundheit, "Zufriedenheit" to i.zufrieden).forEach { (n, v) -> z(n, v.toDouble(), 0.0, 100.0) }
        z("Konto", i.konto, -1e6, 1e9); z("Bekanntheit", i.bekannt, 0.0, 100.0); z("Bereitschaft", s.wehr.bereitschaft, 0.0, 100.0); s.welt.staaten.values.forEach { z("Vertrauen ${it.iso}", it.vertrauen, -1.0, 101.0) }
        s.ich.partnerschaft?.let { p -> val x = s.personen[p.person]; if (x == null) m += "Partnerperson fehlt" else if (x.alter(s.tag) < 18) m += "Partnerperson minderjährig" else if (x.real) m += "Reale Person als Partner" }
        return m
    }
}

/** Kopie eines Spielstands unter neuer Kennung. */
fun Speicher.kopieMit(s: Spielstand, uuid: String, titel: String): Spielstand { val o = Inhalt.json.encodeToJsonElement(Spielstand.serializer(), s).jsonObject.toMutableMap(); o["uuid"] = JsonPrimitive(uuid); o["titel"] = JsonPrimitive(titel); return Inhalt.json.decodeFromJsonElement(Spielstand.serializer(), JsonObject(o)) }
