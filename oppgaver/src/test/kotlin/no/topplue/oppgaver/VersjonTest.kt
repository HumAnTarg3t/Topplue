package no.topplue.oppgaver

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VersjonTest {
    private val adresse = "https://github.com/HumAnTarg3t/Topplue/releases/tag/v"

    @Test
    fun `versjonene sammenlignes tall for tall`() {
        val iRekkefolge = listOf("0.0.9", "0.1.0", "0.1.1", "0.1.2", "0.1.10", "0.2.0", "0.9.0", "0.10.0", "0.99.99", "1.0.0", "1.0.1", "2.0.0", "10.0.0")
        for ((i, a) in iRekkefolge.withIndex()) for ((j, b) in iRekkefolge.withIndex()) assertEquals(i > j, erNyere(a, enn = b), "$a mot $b")
    }

    @Test
    fun `bare adressen til en av vaare egne utgaver gir en versjon`() {
        assertEquals("0.1.0", versjonI(adresse + "0.1.0"))
        assertEquals("12.3.45", versjonI(adresse + "12.3.45"))
        val feil = listOf(
            null, "", adresse, adresse + "1.0", adresse + "1.0.0-beta", adresse + "1.0.0/", adresse + "1.0.0?a=b", adresse + "99999999999.0.0", adresse + "1.0.x",
            "https://github.com/HumAnTarg3t/Topplue/releases", "https://github.com/login?return_to=" + adresse + "9.0.0", "http://github.com/HumAnTarg3t/Topplue/releases/tag/v9.0.0",
            "https://github.com/noenandre/Topplue/releases/tag/v9.0.0", "https://github.com.example.com/HumAnTarg3t/Topplue/releases/tag/v9.0.0",
        )
        for (a in feil) assertNull(versjonI(a), "$a")
    }

    /** Arbeidsflyten lager merket, og appen leser det. De må være enige om hvordan det skrives. */
    @Test
    fun `versjonen i prosjektet kan leses av appen naar den er gitt ut`() {
        val versjon = File("../gradle.properties").readLines().single { it.startsWith("versjon=") }.substringAfter("=")
        assertEquals(versjon, versjonI(adresse + versjon))
        assertTrue("gh release create \"v\$versjon\"" in File("../.github/workflows/utgivelse.yml").readText())
    }
}
