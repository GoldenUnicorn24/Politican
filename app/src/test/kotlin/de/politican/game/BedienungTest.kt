package de.politican.game

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import de.politican.game.design.synchronLaden
import de.politican.game.ui.*
import de.politican.sim.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import org.robolectric.annotation.Config

/** Bedienwege über die echte Oberfläche: nur Tippen und Eingeben. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w393dp-h852dp-xhdpi")
class BedienungTest {
    @get:Rule val regel = createAndroidComposeRule<MainActivity>()
    private val m get() = regel.activity.modell
    @Before fun vor() { synchronLaden = true; politikTab = 0; weltTab = 0; kontakteTab = 0; editorZuruecksetzen(); regel.runOnUiThread { m.zeigeOptionen(Optionen("hell", 1f, true)) } }
    private fun tippe(t: String) { regel.onAllNodesWithText(t).onFirst().performClick(); regel.waitForIdle() }
    private fun rolleZu(t: String) { regel.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(t)); regel.waitForIdle() }
    private fun warte(b: () -> Boolean) = regel.waitUntil(60_000) { b() }

    @Test fun neuesSpielBisZumFortsetzen() {
        tippe("Neue Laufbahn beginnen"); tippe("Weiter"); tippe("Weiter"); regel.onNodeWithText("Bitte Vor- und Nachnamen eingeben.").assertExists()
        regel.onAllNodes(hasSetTextAction())[0].performTextInput("Aylin"); regel.onAllNodes(hasSetTextAction())[1].performTextInput("Brandt"); tippe("Weiter")
        // Zurück darf keine Eingaben verlieren.
        tippe("Zurück"); regel.onNodeWithText("Aylin").assertExists(); tippe("Weiter")
        regel.onNodeWithText("Sozialdemokratische Partei Deutschlands").performScrollTo().performClick(); tippe("Weiter"); tippe("Weiter"); regel.onNodeWithText("Aylin Brandt").assertExists(); tippe("Laufbahn beginnen")
        warte { m.spiel != null && m.stapel.last() is Ziel.Haupt }; assertEquals("Aylin", m.s.spieler.vor); assertEquals("spd", m.s.spieler.partei); assertEquals(Daten.lagen.first().stichtag, m.s.tag)
        regel.onNodeWithText("Dein erster Tag").assertExists(); tippe("Erste Tätigkeit wählen"); tippe("Infostand betreuen"); assertEquals(2, Aktionen.frei(m.s))
        regel.onNodeWithContentDescription("Zurück").performClick(); val t = m.s.tag; tippe("Tag beenden"); assertEquals(t + 1, m.s.tag)
        // Speichern, zum Start, fortsetzen.
        regel.runOnUiThread { m.zumStart() }; warte { m.staende.any { it.name == "Aylin Brandt" && it.datum == (t + 1).text() } }; regel.waitForIdle(); tippe("Fortsetzen"); warte { m.stapel.last() is Ziel.Haupt }; assertEquals(t + 1, m.s.tag)
    }
    @Test fun parteigruendungUeberFormular() {
        regel.runOnUiThread { m.uebernimm(Neu.spiel(9, partei = null, weg = "buerger"), listOf(Ziel.Haupt(1))) }; tippe("Eigene Partei gründen"); val f = regel.onAllNodes(hasSetTextAction()); f[0].performTextInput("Bewegung Klartext"); f[1].performTextInput("BKT"); regel.waitForIdle()
        regel.onAllNodes(hasText("Partei gründen") and hasClickAction()).onLast().performClick(); regel.waitForIdle(); assertEquals("BKT", m.s.meinePartei!!.kurz); assertTrue(m.s.meinePartei!!.eigene); regel.onAllNodesWithText("BKT").onFirst().assertExists()
    }
    /** Kontaktweg mit realer Person: suchen, Profil, Aussicht lesen, anfragen, Rückmeldung mit Gründen. */
    @Test fun kontaktAufnehmenUeberSuche() {
        for (n in listOf("Siegmund", "Weidel")) {
            val g = Neu.spiel(9, ds = 202612); regel.runOnUiThread { kontakteTab = 2; m.uebernimm(g, listOf(Ziel.Haupt(3))) }; regel.waitForIdle(); regel.onNode(hasSetTextAction()).performTextReplacement(n); regel.waitForIdle()
            val p = g.s.personen.values.first { it.real && it.nach == n }; tippe(p.name); assertEquals(Ziel.PersonZ(p.id), m.stapel.last()); tippe("Kontakt aufnehmen"); regel.onAllNodesWithText("Kontakt aufnehmen").onLast().performClick(); regel.waitForIdle()
            assertNotNull(p.beziehung); assertTrue(p.beziehung!!.zuletztJe.containsKey("anfrage")); assertTrue(m.meldung!!.text.length > 20)
        }
    }
    @Test fun heuteFuehrtZurHauptsache() { val g = Neu.spiel(9, ds = 202612); g.s.ich.belegt = 0; g.s.ich.energie = 90; g.s.termine.clear(); g.s.entscheidungen.clear(); g.s.ich.buero.aufgaben += Aufgabe("t1", "ortsarbeit", "Neue Mitglieder begrüßen", "Zwei Neue suchen Anschluss.", g.s.tag, g.s.tag + 5); regel.runOnUiThread { m.uebernimm(g) }; regel.waitForIdle(); regel.onNodeWithText("Als Nächstes").assertExists(); tippe("Jetzt erledigen"); assertEquals(1, m.s.ich.buero.erledigt); assertEquals(2, Aktionen.frei(m.s)) }
    @Test fun szenarioWaehlen() {
        tippe("Neue Laufbahn beginnen"); for (l in Daten.lagen) regel.onNodeWithText(l.stichtag.text(), substring = true).assertExists(); regel.onNodeWithText("Ampeljahr").performScrollTo().performClick(); regel.waitForIdle(); assertEquals(2024, editorFuerTest().datensatz()); assertEquals(tag(2024, 1, 1), editorFuerTest().start())
        regel.onNodeWithText("Schnellstart mit Zufallsprofil").performScrollTo().performClick(); regel.waitForIdle(); assertEquals(2, editorFuerTest().schritt); assertTrue(editorFuerTest().vor.isNotBlank())
    }
    @Test fun freierModusImEditorUndImSpiel() {
        tippe("Neue Laufbahn beginnen"); regel.onNodeWithText("Freier Modus").performScrollTo().performClick(); regel.waitForIdle(); tippe("Weiter"); regel.onAllNodes(hasSetTextAction())[0].performTextInput("Aylin"); regel.onAllNodes(hasSetTextAction())[1].performTextInput("Brandt")
        regel.onNodeWithText("Alle auf 100").performScrollTo().performClick(); regel.waitForIdle(); assertTrue(editorFuerTest().attr.all { it == 100 }); tippe("Weiter"); regel.onNodeWithText("Alternative für Deutschland").performScrollTo().performClick(); tippe("Weiter"); tippe("Weiter"); regel.onNodeWithText("Normal, freier Modus").assertExists(); tippe("Laufbahn beginnen")
        warte { m.spiel != null && m.stapel.last() is Ziel.Haupt }; assertTrue(m.s.freierModus && m.s.spieler.attr.all { it == 100 }); regel.runOnUiThread { m.zu(Ziel.Entwicklung) }; regel.waitForIdle(); rolleZu("Wissen"); regel.onAllNodesWithText("Alle auf 100").onLast().performScrollTo().performClick(); regel.waitForIdle(); assertTrue(m.s.ich.fachgebiete.values.count { it == 100 } >= 10)
    }
    @Test fun nachrichtSchreiben() {
        val g = Neu.spiel(9); val id = g.s.threads.keys.first(); val n = g.s.threads.getValue(id).nachrichten.size; regel.runOnUiThread { m.uebernimm(g, listOf(Ziel.Haupt(3), Ziel.Chat(id))) }; regel.waitForIdle()
        regel.onNode(hasSetTextAction()).performTextInput("Hast du Zeit für ein Treffen?"); regel.onNodeWithContentDescription("Senden").performClick(); regel.waitForIdle(); assertTrue(m.s.threads.getValue(id).nachrichten.size > n); regel.onNodeWithText("Hast du Zeit für ein Treffen?").assertExists()
    }
    /** Ablauf mit Sprachmodell, das Modell selbst ist hier durch eine Funktion ersetzt. */
    @Test fun sprachmodellFormuliertUndFaelltZurueck() {
        val g = Neu.spiel(9); val p = g.s.personen.values.first { it.kreis == Kreis.PRIVAT && it.beziehung != null }; g.s.threads[p.id]?.frage = ""; val tor = kotlinx.coroutines.CompletableDeferred<String?>(); m.ki.ersatz = { _, _ -> tor.await() }
        regel.runOnUiThread { m.zeigeOptionen(Optionen("hell", 1f, true, ki = true)); m.uebernimm(g, listOf(Ziel.Haupt(3), Ziel.Chat(p.id))); m.schreibe(p.id, "Ich habe heute zum ersten Mal vor hundert Leuten geredet.") }; warte { (m.tippt?.nr ?: 0) > 0 || tor.isCompleted || m.tippt?.gesagt?.isNotEmpty() == true }
        regel.onNodeWithText("${p.vor} schreibt …").assertExists(); regel.runOnUiThread { m.schreibe(p.id, "Zweite Nachricht") }; tor.complete("Vor hundert Leuten, das hätte ich mich nicht getraut."); warte { m.tippt == null }
        val t = g.s.threads.getValue(p.id); assertEquals("Vor hundert Leuten, das hätte ich mich nicht getraut.", t.nachrichten.last().text); assertTrue(t.nachrichten.last().ki); assertTrue(t.nachrichten.none { it.text == "Zweite Nachricht" })
        // Unbrauchbares und Ausfall: Der Text des Spiels bleibt stehen.
        for (x in listOf("Als Sprachmodell darf ich das nicht.", null)) { m.ki.ersatz = { _, _ -> x }; regel.runOnUiThread { m.schreibe(p.id, "Danach habe ich noch lange mit den Leuten geredet.") }; warte { m.tippt == null && t.nachrichten.last().text != "Vor hundert Leuten, das hätte ich mich nicht getraut." }; assertFalse(t.nachrichten.last().ki); assertTrue(t.nachrichten.last().text.isNotBlank()) }; m.ki.ersatz = null
    }
    @Test fun zeitVorspulenUndAnhaltenBeiEntscheidung() {
        regel.runOnUiThread { m.uebernimm(Neu.spiel(9)) }; val t = m.s.tag; regel.onNodeWithContentDescription("Weiter vorspulen").performClick(); regel.waitForIdle(); tippe("Ein Monat"); warte { m.fortschritt == null && m.s.tag > t }; assertTrue(m.s.tag - t in 1..30); assertNotNull(m.bericht ?: m.meldung)
    }
    /** Öffnet jedes Ziel in mehreren Spiellagen und prüft Titel, Zurück-Weg und beschriftete Schaltflächen. */
    @Test fun alleSeitenOeffnen() {
        for (b in listOf(Lagen.anfang, Lagen.laufbahn, Lagen.kanzler)) { val g = Lagen.spiel(b); val s = g.s
            val ziele = listOf(Ziel.Kalender, Ziel.Aktionen, Ziel.Entscheidungen, Ziel.Gruenden, Ziel.ParteiAufbau, Ziel.Gremien, Ziel.Wahlarchiv, Ziel.Umfragen, Ziel.Kampagne, Ziel.Haushalt, Ziel.Kabinett, Ziel.Rathaus, Ziel.Medien, Ziel.PartnerNeu, Ziel.Finanzen, Ziel.Lebenslauf, Ziel.Entwicklung, Ziel.Bilanz, Ziel.Wohnen, Ziel.Optionen, Ziel.Ki, Ziel.Quellen, Ziel.Glossar, Ziel.Datenstand, Ziel.Buero, Ziel.Landesetat, Ziel.Zeitstrahl, Ziel.Staende, Ziel.Koalition("BT"), Ziel.ParlamentZ("BT"), Ziel.ParlamentZ("BR"), Ziel.ParlamentZ("EP"), Ziel.ParlamentZ("LT-HH")) + Ebene.entries.filter { it != Ebene.EU }.map { Ziel.GesetzNeu(it) } + s.parteien.keys.map { Ziel.ParteiZ(it) } + s.laender.keys.map { Ziel.Bundesland(it) } + listOf("FRA", "USA", "UKR", "TUV", "XKX").map { Ziel.Land(it) } + s.wahlen.take(6).flatMap { listOf(Ziel.Wahl(it.id), Ziel.Wahlabend(it.id)) } + s.vorlagen.take(5).map { Ziel.VorlageZ(it.id) } + s.news.take(4).map { Ziel.ArtikelZ(it.id) } + (s.personen.keys.take(8) + s.personen.values.filter { it.real }.take(4).map { it.id } + Netzwerk.suche(s, gruppe = "bt", max = 900).filter { it.person == null }.take(2).map { it.id }).flatMap { listOf(Ziel.PersonZ(it), Ziel.Chat(it)) }
            for (z in ziele) { regel.runOnUiThread { m.uebernimm(g, listOf(Ziel.Haupt(0), z)) }; regel.waitForIdle()
                val ohne = regel.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() && n.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() && n.config.getOrNull(SemanticsProperties.EditableText) == null }
                assertTrue("$z: unbeschriftete Schaltfläche", ohne.isEmpty())
                regel.runOnUiThread { assertTrue(m.zurueck()) }; assertEquals(Ziel.Haupt(0), m.stapel.last()) }
            for (t in 0..4) for (u in 0..4) { regel.runOnUiThread { politikTab = u; weltTab = u; kontakteTab = u % 3; m.uebernimm(g, listOf(Ziel.Haupt(t))) }; regel.waitForIdle() } }
    }
    @Test fun keineBerechtigungen() { val p = regel.activity.packageManager.getPackageInfo("de.politican.game", PackageManager.GET_PERMISSIONS); assertFalse(p.requestedPermissions.orEmpty().any { it == Manifest.permission.INTERNET || it.startsWith("android.permission.") }) }
    /** Beantwortet die zuletzt geöffnete Systemauswahl mit einer Datei. */
    private fun antworte(datei: File, aktion: String) { val sh = shadowOf(regel.activity); val i = sh.nextStartedActivityForResult.intent; assertTrue("${i.action}", i.action!!.contains(aktion)); regel.runOnUiThread { sh.receiveResult(i, Activity.RESULT_OK, Intent().setData(Uri.fromFile(datei))) }; regel.waitForIdle() }
    @Test fun exportUndImportUeberSystemauswahl() {
        val g = Neu.spiel(21); g.s.titel = "Exportprobe"; m.ablage.speichere(g.s); regel.runOnUiThread { m.uebernimm(g, listOf(Ziel.Haupt(0), Ziel.Staende)); m.speichern() }; warte { m.staende.any { it.titel == "Exportprobe" } }; regel.waitForIdle()
        regel.onNodeWithContentDescription("Optionen zu Exportprobe").performClick(); regel.waitForIdle(); tippe("Als Datei exportieren"); val d = File(regel.activity.cacheDir, "probe.politican"); antworte(d, "CREATE_DOCUMENT"); warte { d.length() > 10_000 && m.meldung?.text == "Exportiert." }; assertEquals(g.s.uuid, Speicher.lies(d.readBytes()).uuid)
        regel.onNodeWithContentDescription("Importieren").performClick(); antworte(d, "OPEN_DOCUMENT"); warte { m.staende.any { it.titel == "Exportprobe (Import)" } }
        // Defekte Datei: Erklärung statt Absturz, vorhandene Stände bleiben.
        val n = m.staende.size; d.writeText("kaputt"); regel.onNodeWithContentDescription("Importieren").performClick(); antworte(d, "OPEN_DOCUMENT"); warte { m.meldung?.ok == false }; assertEquals(n, m.staende.size)
    }
    // AndroidX merkt sich die Application des ersten Tests; deshalb gilt hier deren Ordner, nicht der der Activity.
    @Test fun eigenesFotoWaehlenUndLoeschen() {
        val f = File(regel.activity.cacheDir, "foto.png"); android.graphics.Bitmap.createBitmap(1600, 900, android.graphics.Bitmap.Config.ARGB_8888).apply { eraseColor(-0xff7744) }.let { b -> f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, it) } }
        regel.runOnUiThread { m.uebernimm(Neu.spiel(22), listOf(Ziel.Haupt(0), Ziel.Lebenslauf)) }; tippe("Foto wählen"); val sh = shadowOf(regel.activity); val i = sh.nextStartedActivityForResult.intent; regel.runOnUiThread { sh.receiveResult(i, Activity.RESULT_OK, Intent().setData(Uri.fromFile(f))) }
        regel.waitForIdle(); try { regel.waitUntil(20_000) { m.s.spieler.foto != null } } catch (e: Throwable) { throw AssertionError("Import: ${i.action} ${m.meldung?.text}", e) }; val o = File(m.getApplication<android.app.Application>().filesDir, "bilder/${m.s.spieler.foto}"); val k = o.readBytes(); val h = k.take(4).joinToString(" ") { "%02x".format(it) }; assertTrue("JPEG-Kennung statt $h, ${k.size} Byte", h.startsWith("ff d8 ff")); regel.runOnUiThread { m.bilderLoeschen() }; warte { !o.exists() && m.s.spieler.foto == null }
    }
    @Test fun fehlendeSystemauswahlStuerztNichtAb() { regel.runOnUiThread { m.systemauswahl { throw android.content.ActivityNotFoundException() } }; assertEquals(false, m.meldung?.ok) }
}
