package app.sinceus.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Kleine Rechnungen, die nur die Android-App braucht */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppDataTest {
    @Test
    fun autoBackupKeepsNewestThree() {
        val names = listOf("since-us-auto-2026-09-01.zip", "since-us-auto-2026-09-22.zip", "since-us-auto-2026-09-08.zip", "since-us-auto-2026-09-15.zip")
        assertEquals(listOf("since-us-auto-2026-09-01.zip"), AutoBackup.oldOnes(names))
        assertTrue(AutoBackup.oldOnes(names.take(3)).isEmpty())
    }

    @Test
    fun changelogLines() {
        assertEquals(
            listOf("Geburtstage", "Suche ab 8 Momenten"),
            Changelog.parse(listOf("• Geburtstage", "", "  • Suche ab 8 Momenten  ")),
        )
    }
}
