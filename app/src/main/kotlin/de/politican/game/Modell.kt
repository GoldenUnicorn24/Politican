package de.politican.game

import android.app.Application
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import de.politican.game.design.BildImport
import de.politican.sim.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class PoliticanApp : Application()
/** Läuft gerade für `person`: `gesagt` ist eine Nachricht, die noch eingeordnet wird, `nr` eine Antwort, die noch formuliert wird. */
class Tippt(val person: String, val gesagt: String = "", val nr: Int = 0)

/** Navigationsziele. Der Stapel liegt im Modell und übersteht Konfigurationswechsel. */
sealed class Ziel(val key: String) {
    data object Start : Ziel("start"); data object Neu : Ziel("neu"); data object Staende : Ziel("staende"); data object Optionen : Ziel("optionen"); data object Ki : Ziel("ki"); data object Quellen : Ziel("quellen"); data object Glossar : Ziel("glossar"); data object Datenstand : Ziel("datenstand")
    data class Haupt(val tab: Int) : Ziel("haupt$tab")
    data object Kalender : Ziel("kalender"); data object Aktionen : Ziel("aktionen"); data object Entscheidungen : Ziel("entscheidungen"); data object Buero : Ziel("buero"); data object Landesetat : Ziel("landesetat"); data object Zeitstrahl : Ziel("zeitstrahl")
    data class ParteiZ(val id: String) : Ziel("partei$id"); data object Gruenden : Ziel("gruenden"); data object ParteiAufbau : Ziel("aufbau"); data object Gremien : Ziel("gremien")
    data class PersonZ(val id: String) : Ziel("person$id"); data class Chat(val id: String) : Ziel("chat$id")
    data class Wahl(val id: String) : Ziel("wahl$id"); data class Wahlabend(val id: String) : Ziel("abend$id"); data object Wahlarchiv : Ziel("wahlarchiv"); data object Umfragen : Ziel("umfragen"); data object Kampagne : Ziel("kampagne")
    data class VorlageZ(val id: String) : Ziel("vorlage$id"); data class GesetzNeu(val ebene: Ebene) : Ziel("gesetz$ebene"); data object Haushalt : Ziel("haushalt"); data class Koalition(val parl: String) : Ziel("koal$parl"); data object Kabinett : Ziel("kabinett"); data class ParlamentZ(val id: String) : Ziel("parl$id")
    data class Land(val iso: String) : Ziel("land$iso"); data class Bundesland(val id: String) : Ziel("bl$id"); data object Rathaus : Ziel("rathaus")
    data class ArtikelZ(val id: String) : Ziel("artikel$id"); data object Medien : Ziel("medien")
    data object PartnerNeu : Ziel("partnerneu"); data object Finanzen : Ziel("finanzen"); data object Lebenslauf : Ziel("lebenslauf"); data object Entwicklung : Ziel("entwicklung"); data object Bilanz : Ziel("bilanz"); data object Wohnen : Ziel("wohnen")
}
class Meldung(val text: String, val ok: Boolean, val faktoren: List<Faktor>, val nr: Int)
class Fortschritt(val getan: Int, val gesamt: Int, val datum: String, val schlagzeile: String)

class Modell(app: Application) : AndroidViewModel(app) {
    private val speicherbereich = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val ablage = Ablage(app); private val einst = Einstellungen(app); private val sperre = Mutex()
    var spiel by mutableStateOf<Spiel?>(null); private set
    var rev by mutableIntStateOf(0); private set
    var optionen by mutableStateOf(Optionen()); private set
    var staende by mutableStateOf<List<Kopfdaten>>(emptyList()); private set
    val stapel = mutableStateListOf<Ziel>(Ziel.Start)
    var meldung by mutableStateOf<Meldung?>(null); private set
    var fortschritt by mutableStateOf<Fortschritt?>(null); private set
    var bericht by mutableStateOf<Vorlauf?>(null)
    var laedt by mutableStateOf<String?>(null); private set
    private var abbruch = false; private var nr = 0; private var speicherjob: Job? = null
    val s: Spielstand get() = spiel!!.s

    init { viewModelScope.launch { einst.fluss.collect { optionen = it } }; viewModelScope.launch { staende = withContext(Dispatchers.IO) { ablage.liste() } } }

    fun setze(o: Optionen) { optionen = o; viewModelScope.launch { einst.setze(o) } }
    fun gesehen(k: String) = setze(optionen.copy(gesehen = optionen.gesehen + k))
    // ---- Navigation
    fun zu(z: Ziel) { if (stapel.lastOrNull() != z) stapel += z }
    fun haupt(i: Int) { while (stapel.isNotEmpty()) stapel.removeAt(stapel.lastIndex); stapel += Ziel.Haupt(i) }
    fun zurueck(): Boolean { if (fortschritt != null) { abbruch = true; return true }; if (stapel.size > 1) { stapel.removeAt(stapel.lastIndex); return true }; val z = stapel.lastOrNull(); if (z is Ziel.Haupt && z.tab != 0) { haupt(0); return true }; if (z is Ziel.Haupt) { zumStart(); return true }; return false }
    fun zumStart() { speichern(); stapel.clear(); stapel += Ziel.Start }
    fun melde(t: String, ok: Boolean = true, fa: List<Faktor> = emptyList()) { if (t.isNotBlank()) { meldung = Meldung(t, ok, fa, ++nr); if (optionen.ton) klang(ok) } }
    /** Öffnet eine Systemauswahl; fehlt sie auf dem Gerät, gibt es eine Meldung statt eines Absturzes. */
    fun systemauswahl(start: () -> Unit) { try { start() } catch (e: android.content.ActivityNotFoundException) { melde("Auf diesem Gerät fehlt die Dateiauswahl des Systems.", false) } }
    fun meldungWeg() { meldung = null }
    // ---- Befehle: einziger Schreibweg der Oberfläche
    fun tu(b: Befehl, still: Boolean = false, danach: (Ergebnis) -> Unit = {}) { viewModelScope.launch(Dispatchers.Main.immediate) { sperre.withLock { val g = spiel ?: return@withLock; val r = g.fuehreAus(b); rev++; if (!still) melde(r.text, r.ok, r.faktoren); danach(r) }; if (!still) speichern() } }
    val ki = Ki(app, viewModelScope)
    var tippt by mutableStateOf<Tippt?>(null); private set
    /**
     * Nachricht an eine Figur. Das Spiel entscheidet zuerst über Bedeutung, Wirkung und Inhalt. Ist das Sprachmodell an,
     * formuliert es danach den Wortlaut; was die Prüfung nicht besteht, wird verworfen und der Text des Spiels bleibt.
     */
    fun schreibe(id: String, text: String, absicht: String? = null, ton: String = "sachlich") {
        if (tippt != null) return; val g = spiel ?: return; val an = optionen.ki && ki.kann(optionen) && g.s.personen[id]?.real == false
        if (!an) { tu(Befehl.Schreibe(id, text, absicht, ton)); return }
        viewModelScope.launch(Dispatchers.Main.immediate) { try {
            var b = Befehl.Schreibe(id, text, absicht, ton)
            if (absicht == null) { val a = Kontakte.deute(text); if (Regie.unklar(a, text)) { tippt = Tippt(id, text); val zuvor = g.s.threads[id]?.nachrichten?.lastOrNull { !it.ich && !it.hinweis }?.text ?: ""; withTimeoutOrNull(12_000) { ki.frage(optionen, "", Regie.deutfrage(text, zuvor), 1, 0.1) }?.let { r -> val d = Regie.deutung(r, text); b = Befehl.Schreibe(id, text, d.art, d.ton, d.feld) } } }
            var au: Regie.Auftrag? = null
            sperre.withLock { val r = g.fuehreAus(b); au = g.s.threads[id]?.auftrag; tippt = au?.let { Tippt(id, nr = it.nr) }; rev++; melde(r.text, r.ok) }
            au?.let { a -> withTimeoutOrNull(30_000) { for (versuch in 0..1) { val roh = ki.frage(optionen, a.system, a.frage, a.nr * 31 + versuch * 977, 0.6) ?: break; val u = Regie.pruefe(roh, a); if (u.ok) { sperre.withLock { if (spiel === g) { g.fuehreAus(Befehl.Formuliere(id, a.nr, u.text, u.rueckfrage)); rev++ } }; break } } } }
        } finally { tippt = null; rev++; speichern() } }
    }
    fun weiter(tage: Int, bisTermin: Boolean = false) {
        val g = spiel ?: return; if (fortschritt != null) return
        viewModelScope.launch(Dispatchers.Main.immediate) {
            g.blockiert()?.let { melde("Zuerst entscheiden: ${it.titel}", false); zu(Ziel.Entscheidungen); return@launch }
            abbruch = false; val lang = tage > 1; if (lang) fortschritt = Fortschritt(0, tage, g.s.tag.text(), "")
            val v = sperre.withLock { if (lang) { yield(); withContext(Dispatchers.Default) { var letzte = 0L; g.weiter(tage, bisTermin) { n -> val t = System.nanoTime(); if (t - letzte > 60_000_000) { letzte = t; val d = g.s.tag.text(); val h = g.s.news.firstOrNull { it.prio >= 3 }?.titel ?: ""; viewModelScope.launch(Dispatchers.Main) { if (fortschritt != null) fortschritt = Fortschritt(n, tage, d, h) } }; !abbruch } } } else g.tagBeenden() }
            fortschritt = null; rev++; speichern()
            if (v.wahl.isNotEmpty()) { haupt(0); zu(Ziel.Wahlabend(v.wahl)) } else if (lang && (v.ereignisse.isNotEmpty() || v.grund.isNotEmpty())) bericht = v else if (v.grund.isNotEmpty()) melde(v.grund, true)
            if (g.s.entscheidungen.any { it.wichtig && it.frist <= g.s.tag }) Unit
        }
    }
    fun anhalten() { abbruch = true }
    /** Nur für Oberflächentests: übernimmt ein fertiges Spiel, ohne es zu speichern. */
    internal fun uebernimm(g: Spiel, z: List<Ziel> = listOf(Ziel.Haupt(0))) { spiel = g; bericht = null; meldung = null; stapel.clear(); stapel += z; rev++ }
    internal fun zeigeOptionen(o: Optionen) { optionen = o }
    // ---- Spielstände
    fun speichern() { val g = spiel ?: return; speicherjob?.cancel(); speicherjob = speicherbereich.launch { try { sperre.withLock { val b = Speicher.schreibe(g.s); ablage.speichere(g.s, b) }; val l = ablage.liste(); withContext(Dispatchers.Main) { staende = l } } catch (e: CancellationException) { throw e } catch (e: Exception) { withContext(Dispatchers.Main) { melde("Speichern fehlgeschlagen. Prüfe den freien Speicherplatz.", false) } } } }
    fun neuesSpiel(n: NeuesSpiel) { n.pruefe()?.let { melde(it, false); return }; laedt = "Die Welt wird aufgebaut"; viewModelScope.launch { try { val g = withContext(Dispatchers.Default) { Spiel(Start.neu(n)) }; spiel = g; rev++; haupt(0); speichern() } catch (e: Exception) { melde(e.message ?: "Das Spiel konnte nicht erstellt werden.", false) } finally { laedt = null } } }
    fun lade(id: String) { laedt = "Spielstand wird geladen"; viewModelScope.launch { try { val r = withContext(Dispatchers.IO) { ablage.lade(id) }; spiel = Spiel(r.stand); rev++; haupt(0); if (r.wiederhergestellt) melde("Der letzte Stand war beschädigt. Die vorherige gültige Fassung wurde geladen.", false) } catch (e: Exception) { melde(e.message ?: "Laden fehlgeschlagen.", false) } finally { laedt = null } } }
    fun loesche(id: String) { viewModelScope.launch { withContext(Dispatchers.IO) { ablage.loesche(id) }; if (spiel?.s?.uuid == id) { spiel = null; stapel.clear(); stapel += Ziel.Start }; staende = withContext(Dispatchers.IO) { ablage.liste() }; melde("Spielstand gelöscht.") } }
    fun benenne(id: String, t: String) { viewModelScope.launch { withContext(Dispatchers.IO) { ablage.benenne(id, t) }; spiel?.s?.takeIf { it.uuid == id }?.titel = t; staende = withContext(Dispatchers.IO) { ablage.liste() } } }
    fun dupliziere(id: String) { viewModelScope.launch { withContext(Dispatchers.IO) { ablage.dupliziere(id) }; staende = withContext(Dispatchers.IO) { ablage.liste() }; melde("Kopie angelegt.") } }
    fun exportiere(uri: Uri, inhalt: () -> ByteArray) { viewModelScope.launch { val r = withContext(Dispatchers.IO) { runCatching { getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use { it.write(inhalt()) } } }; melde(if (r.isSuccess) "Exportiert." else "Die Datei konnte nicht geschrieben werden.", r.isSuccess) } }
    fun <T> liesDatei(uri: Uri, wandle: (ByteArray) -> T, danach: (T) -> Unit) { viewModelScope.launch { try { val x = withContext(Dispatchers.IO) { val r = getApplication<Application>().contentResolver; val b = r.openInputStream(uri)!!.use { i -> val o = java.io.ByteArrayOutputStream(); val p = ByteArray(65536); while (true) { val n = i.read(p); if (n < 0) break; o.write(p, 0, n); if (o.size() > Speicher.MAX_DATEI) throw Speicher.Fehler("Die Datei ist zu groß.") }; o.toByteArray() }; wandle(b) }; danach(x) } catch (e: Speicher.Fehler) { melde(e.message!!, false) } catch (e: Exception) { melde("Die Datei konnte nicht gelesen werden.", false) } } }
    fun importiere(uri: Uri) = liesDatei(uri, { b -> val s = Speicher.lies(b); val da = ablage.liste().any { it.uuid == s.uuid }; val z = if (da) Speicher.kopieMit(s, java.util.UUID.randomUUID().toString(), s.titel + " (Import)") else s; ablage.speichere(z); z }) { viewModelScope.launch { staende = withContext(Dispatchers.IO) { ablage.liste() }; melde("Spielstand importiert.") } }
    fun bild(uri: Uri, danach: (String) -> Unit) { viewModelScope.launch { val r = withContext(Dispatchers.IO) { BildImport.importiere(getApplication(), uri) }; r.onSuccess(danach).onFailure { melde(it.message ?: "Das Bild konnte nicht gelesen werden.", false) } } }
    fun bilderLoeschen() { viewModelScope.launch { withContext(Dispatchers.IO) { BildImport.alle(getApplication()).forEach { BildImport.loesche(getApplication(), it) } }; spiel?.s?.let { s -> s.personen.values.forEach { it.foto = null }; s.parteien.values.forEach { it.logo = null }; s.ich.partnerschaft?.fotos?.clear(); rev++; speichern() }; melde("Alle importierten Bilder wurden gelöscht.") } }

    override fun onCleared() { ki.schliesse() }

    /** Kurzer, selbst erzeugter Bestätigungston; standardmäßig aus. */
    private fun klang(ok: Boolean) { viewModelScope.launch(Dispatchers.Default) { runCatching { val sr = 22050; val n = sr / 9; val h = if (ok) doubleArrayOf(523.25, 783.99) else doubleArrayOf(311.13, 261.63); val p = ShortArray(n) { i -> val x = i / sr.toDouble(); val fr = h[if (i < n / 2) 0 else 1]; (kotlin.math.sin(2 * Math.PI * fr * x) * 4200 * kotlin.math.exp(-14.0 * (i % (n / 2)) / sr.toDouble() * 2) * minOf(1.0, (i % (n / 2)) / 90.0)).toInt().toShort() }
        val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(AudioFormat.Builder().setSampleRate(sr).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(n * 2).build(); t.write(p, 0, n); t.play(); delay(220); t.release() } } }
}

/** Wird bei jeder Zustandsänderung neu erzeugt und löst damit die Neuzeichnung aus. */
class Ui(val m: Modell, val s: Spielstand, val rev: Int) { val ich get() = s.ich; fun zu(z: Ziel) = m.zu(z); fun tu(b: Befehl, still: Boolean = false, danach: (Ergebnis) -> Unit = {}) = m.tu(b, still, danach) }
