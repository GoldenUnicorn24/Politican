package de.politican.game

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Durchgängiger Weg auf einem echten Android-System: Start, Neues Spiel, Tag, Neustart, Fortsetzen. */
@RunWith(AndroidJUnit4::class)
class GeraeteTest {
    @get:Rule val regel = createAndroidComposeRule<MainActivity>()
    private fun tippe(t: String) { regel.onAllNodesWithText(t).onFirst().performClick(); regel.waitForIdle() }
    private fun warteAuf(t: String) = regel.waitUntil(120_000) { regel.onAllNodesWithText(t).fetchSemanticsNodes().isNotEmpty() }

    @Test fun laufbahnStartenSpeichernFortsetzen() {
        warteAuf("Neue Laufbahn beginnen"); tippe("Neue Laufbahn beginnen"); warteAuf("Szenario"); tippe("Weiter"); warteAuf("Deine Figur")
        regel.onAllNodes(hasSetTextAction())[0].performTextInput("Aylin"); regel.onAllNodes(hasSetTextAction())[1].performTextInput("Brandt"); tippe("Weiter"); warteAuf("Dein Einstieg")
        regel.onNodeWithText("Sozialdemokratische Partei Deutschlands").performScrollTo().performClick(); tippe("Weiter"); warteAuf("Privatleben"); tippe("Weiter"); warteAuf("Zusammenfassung"); tippe("Laufbahn beginnen")
        warteAuf("Tag beenden"); val t = regel.activity.modell.s.tag; tippe("Tag beenden"); regel.waitUntil(60_000) { regel.activity.modell.s.tag == t + 1 }
        for (n in listOf("Politik", "Welt", "Kontakte", "Privat", "Überblick")) tippe(n)
        regel.activityRule.scenario.recreate(); warteAuf("Tag beenden"); assertEquals(t + 1, regel.activity.modell.s.tag)
        regel.runOnUiThread { regel.activity.modell.zumStart() }; warteAuf("Fortsetzen"); regel.waitUntil(60_000) { regel.activity.modell.staende.firstOrNull()?.name == "Aylin Brandt" }; tippe("Fortsetzen"); warteAuf("Tag beenden"); assertEquals(t + 1, regel.activity.modell.s.tag)
    }
}
