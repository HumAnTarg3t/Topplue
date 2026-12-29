package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RundeTest {
    private val start = Runde.ny(Kategori.HODEREGNING, Nivaa.EN, Random(1))

    private fun Runde.svarRiktig() = svar(oppgave.svar)

    @Test
    fun `riktig svar teller, og neste gir en ny oppgave`() {
        val besvart = start.svarRiktig()
        assertEquals(Vurdering.Riktig(), besvart.vurdering)
        assertEquals(listOf(Utfall.RIKTIG), besvart.utfall)
        assertEquals(start.oppgave, besvart.oppgave)
        val neste = besvart.neste()
        assertEquals(start.oppgaver[1], neste.oppgave)
        assertEquals(null, neste.vurdering)
    }

    @Test
    fun `hint stopper paa tre, merkes i utfallet og nullstilles`() {
        var runde = start
        repeat(5) { runde = runde.visHint() }
        assertEquals(ANTALL_HINT, runde.antallHint)
        runde = runde.svarRiktig()
        assertEquals(listOf(Utfall.RIKTIG_MED_HJELP), runde.utfall)
        assertEquals(0, runde.neste().antallHint)
    }

    @Test
    fun `tomt svar bruker ikke opp oppgaven`() {
        val runde = start.svar("")
        assertEquals(Vurdering.Ufullstendig, runde.vurdering)
        assertFalse(runde.besvart)
        assertTrue(runde.utfall.isEmpty())
        assertTrue(runde.svarRiktig().besvart)
    }

    private val deling = finn(Kategori.MATTE, Nivaa.TRE) { it.sporsmal == "5173 : 7" }
    private val delerunde = Runde(Kategori.MATTE, Nivaa.TRE, listOf(deling, deling))

    /** Endrer arket og sjekker svaret som står der. */
    private fun Runde.regnOgSjekk(handling: (Arkutregning) -> Arkutregning) = regnRuter(handling).let { it.svar(it.utregning!!.svar) }

    @Test
    fun `rutearket sier ingenting foer svaret sjekkes`() {
        val galt = delerunde.regnRuter { it.skriv(Rute(0, 7), "8").skriv(Rute(1, 0), "56") }
        assertEquals(null, galt.vurdering)
        assertTrue(galt.utfall.isEmpty())
        assertEquals(0, galt.utregning!!.antallHint)
        // Å regne på arket er ikke hjelp, heller ikke når eleven retter noe underveis.
        val rettet = galt.regnOgSjekk { it.fyllUt() }
        assertEquals(Vurdering.Riktig(), rettet.vurdering)
        assertEquals(listOf(Utfall.RIKTIG), rettet.utfall)
        assertEquals(listOf(Utfall.RIKTIG_MED_HJELP), delerunde.regnOgSjekk { it.visHint().fyllUt() }.utfall)
    }

    @Test
    fun `galt svar peker paa den foerste feilen i utregningen`() {
        val runde = delerunde.regnOgSjekk { it.fyllUt().skriv(Rute(2, 1), "3").skriv(Rute(0, 8), "4") }
        val galt = assertIs<Vurdering.Galt>(runde.vurdering)
        assertEquals("51 − 49 er 2, ikke 3. Du kan sjekke med pluss: 49 + 2 = 51.", galt.forklaring)
        assertEquals(listOf(Rute(2, 1)), galt.ruter)
        assertEquals(listOf(Utfall.GALT), runde.utfall)
        // En besvart oppgave kan ikke endres, og neste oppgave får et tomt ark.
        assertEquals(runde, runde.regn(Utregning::visHint))
        assertEquals(Arkutregning(deling.ruteark!!), runde.neste().utregning)
    }

    @Test
    fun `riktig svar med feil i utregningen er riktig, men feilen blir vist`() {
        val runde = delerunde.regnOgSjekk { it.fyllUt().skriv(Rute(4, 2), "5") }
        assertEquals(
            Vurdering.Riktig("Men det er en feil i utregningen. 27 − 21 er 6, ikke 5. Du kan sjekke med pluss: 21 + 6 = 27.", listOf(Rute(4, 2))),
            runde.vurdering,
        )
        assertEquals(listOf(Utfall.RIKTIG), runde.utfall)
    }

    @Test
    fun `uten mellomregning brukes de kjente feilene foerst`() {
        fun galt(svar: String) = assertIs<Vurdering.Galt>(delerunde.regnOgSjekk { it.skriv(Rute(0, 7), svar) }.vurdering)
        assertEquals("Det mangler et siffer i svaret. Alle sifrene i 5173 må trekkes ned.", galt("73").forklaring)
        assertTrue(galt("7390").forklaring!!.startsWith("Det er et siffer for mye i svaret."))
        val siffer = galt("749")
        assertEquals("4 er for mye. 4 · 7 = 28, og det er mer enn 27.", siffer.forklaring)
        assertEquals(listOf(Rute(0, 8)), siffer.ruter)
    }

    @Test
    fun `kjent feil i svaret blir merket paa arket`() {
        val pluss = finn(Kategori.MATTE, Nivaa.EN) { it.type == "plussSkriftlig" && it.ruteark!!.steg[0].svar + 1 < 10 }
        val glemte = pluss.kjenteFeil.first()
        val runde = Runde(Kategori.MATTE, Nivaa.EN, listOf(pluss)).regnOgSjekk { it.skriv(Rute(3, it.ark.kolonner - glemte.svar.length), glemte.svar) }
        val galt = assertIs<Vurdering.Galt>(runde.vurdering)
        assertEquals("Det ser ut som du glemte det du hadde i mente.", galt.forklaring)
        assertEquals(1, galt.ruter.size)
    }

    @Test
    fun `hull i svaret bruker ikke opp oppgaven`() {
        val hull = delerunde.regnOgSjekk { it.skriv(Rute(0, 7), "7").skriv(Rute(0, 9), "9") }
        assertEquals(Vurdering.Ufullstendig, hull.vurdering)
        assertFalse(hull.besvart)
        assertEquals(Vurdering.Riktig(), delerunde.regnOgSjekk { it.skriv(Rute(0, 8), "739") }.vurdering)
    }

    @Test
    fun `oppgaver uten ark har ingen utregning`() {
        assertEquals(null, start.utregning)
        assertEquals(start, start.regn(Utregning::visHint))
    }

    @Test
    fun `oppgaven kan bare besvares en gang`() {
        val galt = start.svar("9999")
        assertIs<Vurdering.Galt>(galt.vurdering)
        assertEquals(galt, galt.svarRiktig())
        assertEquals(galt, galt.visHint())
    }

    @Test
    fun `alle kategorier og nivaaer kan spilles til slutten`() {
        for (kategori in Kategori.entries) for (nivaa in Nivaa.entries) {
            var runde = Runde.ny(kategori, nivaa, Random(2))
            repeat(OPPGAVER_PER_RUNDE) {
                assertFalse(runde.ferdig)
                runde = runde.svarRiktig().neste()
            }
            assertTrue(runde.ferdig)
            assertEquals(List(OPPGAVER_PER_RUNDE) { Utfall.RIKTIG }, runde.utfall)
        }
    }

    @Test
    fun `broek kan svares paa flere maater`() {
        val halv = finn(Kategori.MATTE, Nivaa.EN) { it.type == "brokLikNevner" && it.svar == "1/2" }
        assertEquals(Vurdering.Riktig(), halv.vurder("1/2"))
        assertEquals(Vurdering.Riktig("5/10 kan forkortes til 1/2."), halv.vurder("5/10"))
        for (uferdig in listOf("", "1/", "/2", "1/0")) assertEquals(Vurdering.Ufullstendig, halv.vurder(uferdig), uferdig)
        val hel = finn(Kategori.MATTE, Nivaa.TO) { it.type == "brokDele" && it.svar == "2" }
        assertEquals(Vurdering.Riktig("6/3 kan forkortes til 2."), hel.vurder("6/3"))
    }

    @Test
    fun `oppgaven kan vises med svaret`() {
        assertEquals("x = 5", finn(Kategori.MATTE, Nivaa.TO) { it.type == "likningEnSide" && it.svar == "5" }.medSvar().regning)
        assertEquals("204 kr", finn(Kategori.MATTE, Nivaa.TO) { it.type == "avslag" && it.svar == "204" }.medSvar().regning)
        assertEquals("46 + 29 = 75", finn(Kategori.HODEREGNING, Nivaa.EN) { it.sporsmal == "46 + 29" }.medSvar().regning)
        assertEquals("1, 4, 9, 16, 25", finn(Kategori.TALLREKKER, Nivaa.TRE) { it.sporsmal == "1, 4, 9, 16, ?" }.medSvar().regning)
        assertEquals(
            Linje("5", "Hva er konstantleddet i y = 3x + 5?"),
            finn(Kategori.FUNKSJONER, Nivaa.TO) { it.sporsmal == "Hva er konstantleddet i y = 3x + 5?" }.medSvar(),
        )
        assertEquals(
            Linje("april", "Hvilken måned kommer rett etter mars?"),
            finn(Kategori.MAANEDER, Nivaa.EN) { it.sporsmal == "Hvilken måned kommer rett etter mars?" }.medSvar(),
        )
    }
}
