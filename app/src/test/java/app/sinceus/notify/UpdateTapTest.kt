package app.sinceus.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateTapTest {
    @Test
    fun tokensAreLongAndDifferent() {
        val a = UpdateTap.newToken()
        val b = UpdateTap.newToken()
        assertEquals(32, a.length)
        assertNotEquals(a, b)
    }

    @Test
    fun onlyTheIssuedTokenMatches() {
        val token = UpdateTap.newToken()
        assertTrue(UpdateTap.matches(token, token))
        assertFalse(UpdateTap.matches(token, UpdateTap.newToken()))
        assertFalse(UpdateTap.matches(token, null))
        assertFalse(UpdateTap.matches(token, ""))
    }

    @Test
    fun nothingMatchesWithoutIssuedToken() {
        assertFalse(UpdateTap.matches(null, "abc"))
        assertFalse(UpdateTap.matches("", ""))
    }
}
