package de.politican.game

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.politican.game.design.BildImport
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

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
        // Die Navigation steht zuletzt im Baum; „Privat“ gibt es auf der Kontaktseite auch als Filter.
        for (n in listOf("Politik", "Welt", "Kontakte", "Privat", "Heute")) { regel.onAllNodesWithText(n).onLast().performClick(); regel.waitForIdle() }; assertEquals(Ziel.Haupt(0), regel.activity.modell.stapel.last())
        regel.activityRule.scenario.recreate(); warteAuf("Tag beenden"); assertEquals(t + 1, regel.activity.modell.s.tag)
        regel.runOnUiThread { regel.activity.modell.zumStart() }; warteAuf("Fortsetzen"); regel.waitUntil(60_000) { regel.activity.modell.staende.firstOrNull()?.name == "Aylin Brandt" }; tippe("Fortsetzen"); warteAuf("Tag beenden"); assertEquals(t + 1, regel.activity.modell.s.tag)
    }
    /** Bildimport mit den echten Decodern des Geräts. */
    @Test fun eigenesBildWirdQuadratischAbgelegt() {
        val c = regel.activity; val f = File(c.cacheDir, "probe.png"); Bitmap.createBitmap(1600, 900, Bitmap.Config.ARGB_8888).let { b -> f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 90, it) } }
        val name = BildImport.importiere(c, Uri.fromFile(f)).getOrThrow(); val b = BitmapFactory.decodeFile(File(c.filesDir, "bilder/$name").path); assertEquals(b.width, b.height); assertTrue("${b.width}", b.width in 400..640)
        BildImport.loesche(c, name); assertFalse(name in BildImport.alle(c)); f.writeText("kein Bild"); assertTrue(BildImport.importiere(c, Uri.fromFile(f)).isFailure)
    }
}
