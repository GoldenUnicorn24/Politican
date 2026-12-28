package de.politican.game

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import java.util.concurrent.Executors

/** Hält das Sprachmodell in einem eigenen Prozess ohne Netzwerkzugriff. Nimmt Text entgegen und gibt Text zurück, mehr nicht. */
class KiDienst : Service() {
    companion object { const val LADE = 1; const val FRAGE = 2; const val ABBRUCH = 3; const val OK = 10; const val FEHLER = 11 }
    private val arbeit = Executors.newSingleThreadExecutor(); private var engine: Engine? = null; private var geladen = ""
    @Volatile private var laufend: Conversation? = null
    private val post = Messenger(Handler(Looper.getMainLooper()) { m ->
        val d = Bundle(m.data); val zurueck = m.replyTo; val nr = m.arg1
        fun sende(was: Int, text: String) { runCatching { zurueck?.send(Message.obtain(null, was, nr, 0).apply { data = Bundle().apply { putString("text", text) } }) } }
        when (m.what) {
            ABBRUCH -> runCatching { laufend?.cancelProcess() }
            LADE -> arbeit.execute { try { sende(OK, lade(d.getString("pfad")!!, d.getBoolean("gpu"))) } catch (e: Throwable) { engine = null; geladen = ""; sende(FEHLER, e.message ?: e.javaClass.simpleName) } }
            FRAGE -> arbeit.execute { try { sende(OK, frage(d.getString("system")!!, d.getString("frage")!!, d.getInt("seed"), d.getDouble("waerme"))) } catch (e: Throwable) { sende(FEHLER, e.message ?: e.javaClass.simpleName) } }
        }
        true
    })
    override fun onBind(i: Intent): IBinder = post.binder

    /** Grafikchip zuerst, sonst Prozessor. Der Zwischenspeicher beschleunigt spätere Starts und liegt im App-Speicher. */
    private fun lade(pfad: String, gpu: Boolean): String {
        if (geladen == "$pfad|$gpu" && engine != null) return if (gpu) "Grafikchip" else "Prozessor"
        engine?.close(); engine = null; val zwischen = File(cacheDir, "ki").apply { mkdirs() }.path
        val neu = Engine(EngineConfig(modelPath = pfad, backend = if (gpu) Backend.GPU() else Backend.CPU(), maxNumTokens = 2048, cacheDir = zwischen))
        try { neu.initialize() } catch (e: Throwable) { runCatching { neu.close() }; throw e }; engine = neu; geladen = "$pfad|$gpu"; return if (gpu) "Grafikchip" else "Prozessor"
    }
    private fun frage(system: String, frage: String, seed: Int, waerme: Double): String {
        val e = engine ?: error("Modell nicht geladen"); val k = ConversationConfig(systemInstruction = if (system.isBlank()) null else Contents.of(system), samplerConfig = SamplerConfig(topK = 40, topP = 0.92, temperature = waerme, seed = seed))
        return e.createConversation(k).use { c -> laufend = c; try { c.sendMessage(frage).toString() } finally { laufend = null } }
    }
    /** Der Prozess endet mit der letzten Verbindung, damit der Arbeitsspeicher sofort frei ist. */
    override fun onDestroy() { super.onDestroy(); arbeit.shutdownNow(); Process.killProcess(Process.myPid()) }
}
