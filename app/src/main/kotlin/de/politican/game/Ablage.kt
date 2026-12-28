package de.politican.game

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import de.politican.sim.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import java.io.File
import java.io.FileOutputStream

@Serializable
class Kopfdaten(val uuid: String, val titel: String, val name: String, val datum: String, val amt: String, val partei: String, val modus: String, val gespeichert: Long, val look: Int, val foto: String? = null, val alter: Int = 30)

/** Spielstände als atomar geschriebene Dateien mit Vorgängerrevision. Nichts verlässt den privaten App-Speicher ohne Export. */
class Ablage(private val basis: File) {
    constructor(c: Context) : this(File(c.filesDir, "staende"))
    init { basis.mkdirs() }
    private fun ordner(id: String) = File(basis, id.replace(Regex("[^A-Za-z0-9-]"), "_"))
    fun liste(): List<Kopfdaten> = basis.listFiles().orEmpty().filter { it.isDirectory }.mapNotNull { d -> runCatching { Inhalt.json.decodeFromString(Kopfdaten.serializer(), File(d, "kopf.json").readText()) }.getOrNull() }.sortedByDescending { it.gespeichert }
    fun speichere(s: Spielstand) = speichere(s, Speicher.schreibe(s))
    fun speichere(s: Spielstand, b: ByteArray) {
        val d = ordner(s.uuid).apply { mkdirs() }; val neu = File(d, "stand.neu"); val akt = File(d, "stand.dat"); val alt = File(d, "stand.vor")
        FileOutputStream(neu).use { it.write(b); it.fd.sync() }
        if (akt.exists()) { alt.delete(); akt.renameTo(alt) }
        check(neu.renameTo(akt)) { "Speichern fehlgeschlagen" }
        val p = s.spieler; val k = Kopfdaten(s.uuid, s.titel, p.name, s.tag.text(), s.titel(ICH), s.meinePartei?.kurz ?: "parteilos", s.szenario.modus.titel, System.currentTimeMillis(), p.look, p.foto, p.alter(s.tag))
        val kn = File(d, "kopf.neu"); kn.writeText(Inhalt.json.encodeToString(Kopfdaten.serializer(), k)); kn.renameTo(File(d, "kopf.json"))
    }
    class Geladen(val stand: Spielstand, val wiederhergestellt: Boolean)
    /** Lädt die aktuelle Revision; ist sie beschädigt, die letzte gültige davor. */
    fun lade(id: String): Geladen {
        val d = ordner(id); var fehler: Exception? = null
        for ((i, n) in listOf("stand.dat", "stand.vor", "stand.neu").withIndex()) { val f = File(d, n); if (!f.exists()) continue; try { val b = f.readBytes(); val s = Speicher.lies(b); sichereVorUmstellung(d, b); return Geladen(s, i > 0) } catch (e: Speicher.Fehler) { if (fehler == null) fehler = e } }
        throw fehler ?: Speicher.Fehler("Der Spielstand wurde nicht gefunden.")
    }
    /** Vor der ersten Umstellung auf ein neueres Schema bleibt die Originaldatei dauerhaft erhalten. */
    private fun sichereVorUmstellung(d: File, b: ByteArray) { val z = File(d, "stand.original"); if (Speicher.version(b) in 1 until SCHEMA && !z.exists()) { val n = File(d, "stand.original.neu"); FileOutputStream(n).use { it.write(b); it.fd.sync() }; n.renameTo(z) } }
    fun hatOriginal(id: String) = File(ordner(id), "stand.original").exists()
    fun original(id: String): ByteArray? = File(ordner(id), "stand.original").takeIf { it.exists() }?.readBytes()
    fun roh(id: String): ByteArray = File(ordner(id), "stand.dat").readBytes()
    fun loesche(id: String) { ordner(id).deleteRecursively() }
    fun benenne(id: String, titel: String) { val g = lade(id).stand; g.titel = titel.take(40); speichere(g) }
    fun dupliziere(id: String): String { val s = lade(id).stand; val n = java.util.UUID.randomUUID().toString(); val j = Speicher.kopieMit(s, n, s.titel + " (Kopie)"); speichere(j); return n }
}

private val Context.speicher by preferencesDataStore("einstellungen")
data class Optionen(val modus: String = "system", val text: Float = 1f, val ruhig: Boolean = false, val ton: Boolean = false, val hilfen: Boolean = true, val hinweise: String = "wichtig", val gesehen: Set<String> = emptySet(), val letzter: String = "",
    /** Sprachmodell: eingeschaltet, welches, ob der Grafikchip rechnen darf. */
    val ki: Boolean = false, val kiModell: String = "", val kiGpu: Boolean = true)
class Einstellungen(private val c: Context) {
    private val m = stringPreferencesKey("modus"); private val t = floatPreferencesKey("text"); private val r = booleanPreferencesKey("ruhig"); private val a = booleanPreferencesKey("ton"); private val h = booleanPreferencesKey("hilfen"); private val hi = stringPreferencesKey("hinweise"); private val g = stringSetPreferencesKey("gesehen"); private val l = stringPreferencesKey("letzter")
    private val k1 = booleanPreferencesKey("ki"); private val k2 = stringPreferencesKey("kiModell"); private val k3 = booleanPreferencesKey("kiGpu")
    val fluss: Flow<Optionen> = c.speicher.data.map { Optionen(it[m] ?: "system", it[t] ?: 1f, it[r] ?: false, it[a] ?: false, it[h] ?: true, it[hi] ?: "wichtig", it[g] ?: emptySet(), it[l] ?: "", it[k1] ?: false, it[k2] ?: "", it[k3] ?: true) }
    suspend fun setze(o: Optionen) { c.speicher.edit { it[m] = o.modus; it[t] = o.text; it[r] = o.ruhig; it[a] = o.ton; it[h] = o.hilfen; it[hi] = o.hinweise; it[g] = o.gesehen; it[l] = o.letzter; it[k1] = o.ki; it[k2] = o.kiModell; it[k3] = o.kiGpu } }
}
