package no.topplue.oppgaver

import kotlin.test.Test
import kotlin.test.assertEquals

class InndataTest {
    private fun Svarform.tast(taster: String) = taster.fold("", ::skriv)

    @Test
    fun `svaret blir det man taster`() {
        val tall = Svarform.Tall()
        for (likt in listOf("0", "7", "12", "0,5", "3/4", "0/5", "12,05", "${MINUS}7", "10")) assertEquals(likt, tall.tast(likt))
        assertEquals("5", tall.tast("05"))
        assertEquals("${MINUS}5", tall.tast("0${MINUS}5"))
        assertEquals("0", tall.tast("000"))
        assertEquals("0,5", tall.tast(",5"))
        assertEquals("${MINUS}0,5", tall.tast("$MINUS,5"))
        assertEquals("1,23", tall.tast("1,2,3"))
        assertEquals("1/23", tall.tast("1/2/3"))
        assertEquals("3", tall.tast("/3"))
        assertEquals("3", tall.tast("3$MINUS$MINUS"))
        assertEquals("12345678", tall.tast("1234567890"))
        assertEquals("necessarilynecess", Svarform.Tekst().tast("necessarilynecessarily").let { it + "s" })
    }
}
