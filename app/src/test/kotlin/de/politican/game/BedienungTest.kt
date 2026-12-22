package de.politican.game

import android.Manifest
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
import org.robolectric.annotation.Config

/** Bedienwege über die echte Oberfläche: nur Tippen und Eingeben. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w393dp-h852dp-xhdpi")
class BedienungTest {
    @get:Rule val regel = createAndroidComposeRule<MainActivity>()
    private val m get() = regel.activity.modell
    @Before fun vor() { synchronLaden = true; politikTab = 0; weltTab = 0; editorZuruecksetzen(); regel.runOnUiThread { m.zeigeOptionen(Optionen("hell", 1f, true)) } }
    private fun tippe(t: String) { regel.onAllNodesWithText(t).onFirst().performClick(); regel.waitForIdle() }
    private fun rolleZu(t: String) { regel.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText(t)); regel.waitForIdle() }
    private fun warte(b: () -> Boolean) = regel.waitUntil(60_000) { b() }

    @Test fun neuesSpielBisZumFortsetzen() {
        tippe("Neue Laufbahn beginnen"); tippe("Weiter"); tippe("Weiter"); regel.onNodeWithText("Bitte Vor- und Nachnamen eingeben.").assertExists()
        regel.onAllNodes(hasSetTextAction())[0].performTextInput("Aylin"); regel.onAllNodes(hasSetTextAction())[1].performTextInput("Brandt"); tippe("Weiter")
        // Zurück darf keine Eingaben verlieren.
        tippe("Zurück"); regel.onNodeWithText("Aylin").assertExists(); tippe("Weiter")
        regel.onNodeWithText("Sozialdemokratische Partei Deutschlands").performScrollTo().performClick(); tippe("Weiter"); tippe("Weiter"); regel.onNodeWithText("Aylin Brandt").assertExists(); tippe("Laufbahn beginnen")
        warte { m.spiel != null && m.stapel.last() is Ziel.Haupt }; assertEquals("Aylin", m.s.spieler.vor); assertEquals("spd", m.s.spieler.partei); assertEquals(tag(2024, 1, 1), m.s.tag)
        regel.onNodeWithText("Dein erster Tag").assertExists(); tippe("Erste Tätigkeit wählen"); tippe("Infostand betreuen"); assertEquals(2, Aktionen.frei(m.s))
        regel.onNodeWithContentDescription("Zurück").performClick(); val t = m.s.tag; tippe("Tag beenden"); assertEquals(t + 1, m.s.tag)
        // Speichern, zum Start, fortsetzen.
        regel.runOnUiThread { m.zumStart() }; warte { m.staende.any { it.name == "Aylin Brandt" && it.datum == (t + 1).text() } }; regel.waitForIdle(); tippe("Fortsetzen"); warte { m.stapel.last() is Ziel.Haupt }; assertEquals(t + 1, m.s.tag)
    }
    @Test fun parteigruendungUeberFormular() {
        regel.runOnUiThread { m.uebernimm(Neu.spiel(9, partei = null, weg = "buerger"), listOf(Ziel.Haupt(1))) }; tippe("Eigene Partei gründen"); val f = regel.onAllNodes(hasSetTextAction()); f[0].performTextInput("Bewegung Klartext"); f[1].performTextInput("BKT"); regel.waitForIdle()
        regel.onAllNodes(hasText("Partei gründen") and hasClickAction()).onLast().performClick(); regel.waitForIdle(); assertEquals("BKT", m.s.meinePartei!!.kurz); assertTrue(m.s.meinePartei!!.eigene); regel.onAllNodesWithText("BKT").onFirst().assertExists()
    }
    @Test fun nachrichtSchreiben() {
        val g = Neu.spiel(9); val id = g.s.threads.keys.first(); val n = g.s.threads.getValue(id).nachrichten.size; regel.runOnUiThread { m.uebernimm(g, listOf(Ziel.Haupt(3), Ziel.Chat(id))) }; regel.waitForIdle()
        regel.onNode(hasSetTextAction()).performTextInput("Hast du Zeit für ein Treffen?"); regel.onNodeWithContentDescription("Senden").performClick(); regel.waitForIdle(); assertTrue(m.s.threads.getValue(id).nachrichten.size > n); regel.onNodeWithText("Hast du Zeit für ein Treffen?").assertExists()
    }
    @Test fun zeitVorspulenUndAnhaltenBeiEntscheidung() {
        regel.runOnUiThread { m.uebernimm(Neu.spiel(9)) }; val t = m.s.tag; regel.onNodeWithContentDescription("Weiter vorspulen").performClick(); regel.waitForIdle(); tippe("Ein Monat"); warte { m.fortschritt == null && m.s.tag > t }; assertTrue(m.s.tag - t in 1..30); assertNotNull(m.bericht ?: m.meldung)
    }
    /** Öffnet jedes Ziel in mehreren Spiellagen und prüft Titel, Zurück-Weg und beschriftete Schaltflächen. */
    @Test fun alleSeitenOeffnen() {
        for (b in listOf(Lagen.anfang, Lagen.laufbahn, Lagen.kanzler)) { val g = Lagen.spiel(b); val s = g.s
            val ziele = listOf(Ziel.Kalender, Ziel.Aktionen, Ziel.Entscheidungen, Ziel.Gruenden, Ziel.ParteiAufbau, Ziel.Gremien, Ziel.Wahlarchiv, Ziel.Umfragen, Ziel.Kampagne, Ziel.Haushalt, Ziel.Kabinett, Ziel.Rathaus, Ziel.Medien, Ziel.PartnerNeu, Ziel.Finanzen, Ziel.Lebenslauf, Ziel.Entwicklung, Ziel.Bilanz, Ziel.Wohnen, Ziel.Optionen, Ziel.Quellen, Ziel.Glossar, Ziel.Staende, Ziel.Koalition("BT"), Ziel.ParlamentZ("BT"), Ziel.ParlamentZ("BR"), Ziel.ParlamentZ("EP"), Ziel.ParlamentZ("LT-HH")) + Ebene.entries.filter { it != Ebene.EU }.map { Ziel.GesetzNeu(it) } + s.parteien.keys.map { Ziel.ParteiZ(it) } + s.laender.keys.map { Ziel.Bundesland(it) } + listOf("FRA", "USA", "UKR", "TUV", "XKX").map { Ziel.Land(it) } + s.wahlen.take(6).flatMap { listOf(Ziel.Wahl(it.id), Ziel.Wahlabend(it.id)) } + s.vorlagen.take(5).map { Ziel.VorlageZ(it.id) } + s.news.take(4).map { Ziel.ArtikelZ(it.id) } + s.personen.keys.take(12).flatMap { listOf(Ziel.PersonZ(it), Ziel.Chat(it)) }
            for (z in ziele) { regel.runOnUiThread { m.uebernimm(g, listOf(Ziel.Haupt(0), z)) }; regel.waitForIdle()
                val ohne = regel.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { n -> n.config.getOrNull(SemanticsActions.OnClick) != null && n.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() && n.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() && n.config.getOrNull(SemanticsProperties.EditableText) == null }
                assertTrue("$z: unbeschriftete Schaltfläche", ohne.isEmpty())
                regel.runOnUiThread { assertTrue(m.zurueck()) }; assertEquals(Ziel.Haupt(0), m.stapel.last()) }
            for (t in 0..4) for (u in 0..4) { regel.runOnUiThread { politikTab = u; weltTab = u; m.uebernimm(g, listOf(Ziel.Haupt(t))) }; regel.waitForIdle() } }
    }
    @Test fun keineBerechtigungen() { val p = regel.activity.packageManager.getPackageInfo("de.politican.game", PackageManager.GET_PERMISSIONS); assertFalse(p.requestedPermissions.orEmpty().any { it == Manifest.permission.INTERNET || it.startsWith("android.permission.") }) }
}
