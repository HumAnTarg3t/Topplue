package no.topplue.oppgaver

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TallTest {
    @Test
    fun `skriver tall paa norsk`() {
        assertEquals("2,5", "2.50".toBigDecimal().norsk())
        assertEquals("−3", (-3).norsk())
        assertEquals("4200", 4200.norsk())
        assertEquals("12\u00A0500", 12500.norsk())
        assertEquals("2\u00A0500\u00A0000", 2500000.norsk())
        assertEquals("100", "100".toBigDecimal().norsk())
    }

    @Test
    fun `leser broeker og forkorter dem`() {
        assertEquals("1/2", lesBrok("6/12").toString())
        assertEquals(lesBrok("0,5"), lesBrok("1/2"))
        assertEquals("−3", lesBrok("−3").toString())
        for (ugyldig in listOf("3/", "/4", "3/0", "1/2/3", "")) assertNull(lesBrok(ugyldig), ugyldig)
    }

    @Test
    fun `leser tall slik eleven skriver dem`() {
        assertEquals("2.5".toBigDecimal(), lesTall("2,5"))
        assertEquals("2.5".toBigDecimal(), lesTall(" 2.5 "))
        assertEquals("-3".toBigDecimal(), lesTall("−3"))
        assertEquals("12500".toBigDecimal(), lesTall("12 500"))
        for (ugyldig in listOf("", ",", "−", "2,", ",5", "1,2,3", "3−2", "abc")) assertNull(lesTall(ugyldig), ugyldig)
    }
}
