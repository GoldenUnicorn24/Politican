package de.politican.game

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import de.politican.sim.Regie
import java.io.File
import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Fest vorgegebene Modelldatei. Größe und Prüfsumme müssen genau stimmen, sonst wird sie nicht übernommen. */
class KiSorte(val id: String, val titel: String, val text: String, val bytes: Long, val sha: String, val ram: Double, val url: String) { val gb get() = "%.1f GB".format(java.util.Locale.GERMAN, bytes / 1e9) }
val KI_SORTEN = listOf(
    KiSorte("gross", "Gemma 4 E4B", "Besseres Deutsch, passendere Antworten. Empfohlen ab 12 GB Arbeitsspeicher, zum Beispiel Galaxy S26 Ultra.", 3_659_530_240, "0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0", 10.5, "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/f254b5ba6e36f7d89cc7892e268e9877bc20f0a0/gemma-4-E4B-it.litertlm"),
    KiSorte("klein", "Gemma 4 E2B", "Schneller und sparsamer, schreibt aber einfacher und manchmal ungelenk. Ab 8 GB Arbeitsspeicher.", 2_588_147_712, "181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c", 7.0, "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/b195f9cce7ee203dba06292ca739576276371861/gemma-4-E2B-it.litertlm"),
)
class KiTest(val gesamt: Int, val bestanden: Int, val zweiter: Int, val sekunden: Double, val proben: List<Triple<String, String, Boolean>>, val fertig: Boolean)

/** Verbindung zum Dienst, Einrichtung der Modelldatei und Selbsttest. Jede Störung endet damit, dass der Text des Spiels stehen bleibt. */
class Ki(private val app: Application, private val bereich: CoroutineScope) {
    private val ordner = File(app.noBackupFilesDir, "ki"); private val schloss = Mutex(); private val nummer = java.util.concurrent.atomic.AtomicInteger()
    private val wartend = java.util.concurrent.ConcurrentHashMap<Int, CompletableDeferred<Result<String>>>(); private var post: Messenger? = null; private var bereit = ""; private var verbindung: ServiceConnection? = null; private var bindung: CompletableDeferred<Messenger>? = null; private var pausiert: Job? = null; private var abstuerze = 0
    var laeuftMit by mutableStateOf(""); private set
    var fehler by mutableStateOf(""); private set
    var kopie by mutableStateOf<Float?>(null); private set
    var test by mutableStateOf<KiTest?>(null); private set
    var stand by mutableStateOf(0); private set
    private var kopierjob: Job? = null; private var testjob: Job? = null
    init { bereich.launch(Dispatchers.IO) { ordner.listFiles()?.filter { it.name.endsWith(".teil") }?.forEach { it.delete() } } }

    /** Nur für Oberflächentests: ersetzt das Modell durch eine Funktion. */
    internal var ersatz: (suspend (String, String) -> String?)? = null
    fun datei(k: KiSorte) = File(ordner, k.id + ".litertlm")
    fun da(k: KiSorte) = datei(k).length() == k.bytes
    fun sorte(o: Optionen): KiSorte? = (KI_SORTEN.firstOrNull { it.id == o.kiModell && da(it) } ?: KI_SORTEN.firstOrNull { da(it) })
    fun kann(o: Optionen) = ersatz != null || passt() && sorte(o) != null
    /** Die Laufzeit gibt es hier nur für 64-Bit-ARM. */
    fun passt() = ersatz != null || "arm64-v8a" in Build.SUPPORTED_64_BIT_ABIS && android.os.Process.is64Bit()
    fun ram(): Double { val m = ActivityManager.MemoryInfo(); (app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(m); return m.totalMem / 1e9 }
    fun kurztext(o: Optionen) = when { !passt() -> "Auf diesem Gerät nicht verfügbar"; sorte(o) == null -> "Nicht eingerichtet, das Spiel schreibt selbst"; !o.ki -> "Ausgeschaltet"; else -> "An: ${sorte(o)!!.titel}" }

    // ---- Dienst
    private suspend fun verbinde(): Messenger { post?.let { return it }; val d = CompletableDeferred<Messenger>(); bindung = d
        val v = object : ServiceConnection { override fun onServiceConnected(n: ComponentName, b: IBinder) { val p = Messenger(b); post = p; d.complete(p) }
            override fun onServiceDisconnected(n: ComponentName) { getrennt() }; override fun onBindingDied(n: ComponentName) { getrennt(); loese() } }
        verbindung = v; if (!app.bindService(Intent(app, KiDienst::class.java), v, Context.BIND_AUTO_CREATE)) { loese(); error("Dienst startet nicht") }; return withTimeout(10_000) { d.await() } }
    private fun getrennt() { post = null; bereit = ""; laeuftMit = ""; abstuerze++; wartend.values.toList().forEach { it.complete(Result.failure(IllegalStateException("Dienst beendet"))) }; wartend.clear() }
    private fun loese() { verbindung?.let { runCatching { app.unbindService(it) } }; verbindung = null; post = null; bereit = ""; laeuftMit = "" }
    private val antwort = Messenger(Handler(Looper.getMainLooper()) { m -> wartend.remove(m.arg1)?.complete(if (m.what == KiDienst.OK) Result.success(m.data.getString("text") ?: "") else Result.failure(IllegalStateException(m.data.getString("text") ?: ""))); true })
    private suspend fun sende(was: Int, d: Bundle, frist: Long): Result<String> { val p = try { verbinde() } catch (e: CancellationException) { if (e is TimeoutCancellationException) { loese(); return Result.failure(e) }; throw e } catch (e: Exception) { return Result.failure(e) }; val nr = nummer.incrementAndGet(); val c = CompletableDeferred<Result<String>>(); wartend[nr] = c
        try { p.send(Message.obtain(null, was, nr, 0).apply { data = d; replyTo = antwort }) } catch (e: android.os.RemoteException) { wartend.remove(nr); return Result.failure(e) }
        val e = try { withTimeoutOrNull(frist) { c.await() } } catch (x: CancellationException) { wartend.remove(nr); if (was == KiDienst.FRAGE) runCatching { p.send(Message.obtain(null, KiDienst.ABBRUCH)) }; throw x }
        return e ?: run { wartend.remove(nr); runCatching { p.send(Message.obtain(null, KiDienst.ABBRUCH)) }; Result.failure(IllegalStateException("Zeit überschritten")) } }
    private suspend fun bereite(o: Optionen): Boolean { val k = sorte(o) ?: return false; val folge = if (o.kiGpu && abstuerze < 2) listOf(true, false) else listOf(false)
        for (gpu in folge) { val soll = "${k.id}|$gpu"; if (bereit == soll) return true; val r = sende(KiDienst.LADE, Bundle().apply { putString("pfad", datei(k).path); putBoolean("gpu", gpu) }, 120_000); if (r.isSuccess) { bereit = soll; laeuftMit = r.getOrThrow(); fehler = ""; return true }; fehler = r.exceptionOrNull()?.message?.lineSequence()?.first()?.take(140) ?: "" }
        return false }
    /** Eine Anfrage nach der anderen. Null heißt: Das Spiel bleibt bei seinem eigenen Text. */
    suspend fun frage(o: Optionen, system: String, text: String, seed: Int, waerme: Double): String? = ersatz?.let { return it(system, text) } ?: schloss.withLock { if (!passt() || abstuerze >= 4 || !bereite(o)) null else sende(KiDienst.FRAGE, Bundle().apply { putString("system", system); putString("frage", text); putInt("seed", seed); putDouble("waerme", waerme) }, 45_000).onFailure { fehler = it.message?.take(140) ?: "" }.getOrNull() }
    /** Lädt das Modell schon beim Öffnen einer Unterhaltung, damit die erste Antwort nicht warten muss. */
    fun waermeVor(o: Optionen) { if (ersatz == null && o.ki && kann(o) && bereit.isEmpty() && !schloss.isLocked && abstuerze < 4) bereich.launch { schloss.withLock { bereite(o) } } }
    /** Beim Verlassen der App gibt das Modell nach einer Minute seinen Speicher frei. */
    fun pause() { pausiert?.cancel(); if (verbindung != null) pausiert = bereich.launch { delay(60_000); testjob?.cancel(); schloss.withLock { loese() } } }
    fun zurueck() { pausiert?.cancel(); pausiert = null }
    fun schliesse() { loese() }
    fun neuStarten() { abstuerze = 0; fehler = ""; test = null; bereich.launch { schloss.withLock { loese() } } }

    // ---- Modelldatei
    fun uebernimm(uri: Uri, fertig: (KiSorte?, String) -> Unit) { if (kopierjob?.isActive == true) return; kopie = 0f
        kopierjob = bereich.launch { val r = try { withContext(Dispatchers.IO) { kopiere(uri) } } catch (e: CancellationException) { null to "Abgebrochen." } catch (e: Exception) { null to (e.message ?: "Die Datei konnte nicht gelesen werden.") }; withContext(NonCancellable) { kopie = null; stand++; fertig(r.first, r.second) } } }
    fun abbrechen() { kopierjob?.cancel() }
    private suspend fun kopiere(uri: Uri): Pair<KiSorte?, String> { val r = app.contentResolver
        val groesse = r.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { if (it.moveToFirst() && !it.isNull(0)) it.getLong(0) else -1L } ?: -1L
        val k = KI_SORTEN.firstOrNull { it.bytes == groesse } ?: return null to if (groesse in 1 until 2_000_000_000) "Das ist nicht die Modelldatei, oder der Download ist noch nicht fertig." else "Die Dateigröße passt nicht. Bitte lade die Datei über den Knopf in dieser App."
        ordner.mkdirs(); if (ordner.usableSpace < k.bytes + 300_000_000) return null to "Zu wenig freier Speicher. Es werden ${k.gb} zusätzlich gebraucht."
        val teil = File(ordner, k.id + ".teil"); try { val summe = (r.openInputStream(uri) ?: return null to "Die Datei konnte nicht geöffnet werden.").use { ein -> uebertrage(ein, teil, k.bytes) }
            if (teil.length() != k.bytes || summe != k.sha) return null to "Die Prüfsumme stimmt nicht. Die Datei ist beschädigt oder verändert und wurde nicht übernommen."
            loese(); datei(k).delete(); if (!teil.renameTo(datei(k))) return null to "Die Datei konnte nicht abgelegt werden."; return k to "${k.titel} ist eingerichtet. Die Datei in deinen Downloads kannst du löschen." } finally { teil.delete() } }
    private suspend fun uebertrage(ein: InputStream, ziel: File, gesamt: Long): String { val d = MessageDigest.getInstance("SHA-256"); val p = ByteArray(1 shl 20); var n = 0L; ziel.outputStream().use { aus -> while (true) { currentCoroutineContext().ensureActive(); val x = ein.read(p); if (x < 0) break; aus.write(p, 0, x); d.update(p, 0, x); n += x; if (n > gesamt) break; kopie = (n / gesamt.toDouble()).toFloat() } }; return d.digest().joinToString("") { "%02x".format(it) } }
    fun loesche(k: KiSorte) { bereich.launch { schloss.withLock { loese() }; withContext(Dispatchers.IO) { datei(k).delete(); File(app.cacheDir, "ki").deleteRecursively() }; test = null; stand++ } }

    // ---- Selbsttest
    /** Feste Proben in einer eigenen kleinen Welt. Zeigt ehrlich, wie oft das Modell besteht und wie oft der Text des Spiels einspringt. */
    fun teste(o: Optionen) { if (testjob?.isActive == true) return; testjob = bereich.launch { val l = withContext(Dispatchers.Default) { Regie.proben() }; var ok = 0; var zwei = 0; val z = ArrayList<Double>(); val aus = ArrayList<Triple<String, String, Boolean>>(); test = KiTest(l.size, 0, 0, 0.0, emptyList(), false)
        for (a in l) { var u: Regie.Urteil? = null; for (v in 0..1) { val t0 = System.nanoTime(); val roh = frage(o, a.system, a.frage, 100 + v, 0.6); if (roh == null) { test = null; if (fehler.isBlank()) fehler = "Das Modell antwortet nicht."; return@launch }; z += (System.nanoTime() - t0) / 1e9; u = Regie.pruefe(roh, a); if (u.ok) { if (v == 1) zwei++; break } }
            if (u!!.ok) ok++; aus += Triple(a.gesagt, if (u.ok) u.text else a.regel, u.ok); test = KiTest(l.size, ok, zwei, z.average(), aus.toList(), aus.size == l.size) } } }
}
