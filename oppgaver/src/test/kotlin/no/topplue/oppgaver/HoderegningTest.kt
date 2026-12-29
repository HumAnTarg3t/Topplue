package no.topplue.oppgaver

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HoderegningTest {
    @Test
    fun `svaret stemmer med en uavhengig utregning`() = hverOppgave(Kategori.HODEREGNING) {
        if (it.type in OVERSLAG) assertNaermest(it) else assertEquals(regnUt(it.sporsmal), regnUt(it.svar))
    }

    private val OVERSLAG = setOf("overslag", "overslagDesimaltall")
    private val handletur = Regex("""Du kjøper (\d) .+ til (\d+,\d\d) kr og (\d) .+ til (\d+,\d\d) kr\. Omtrent hvor mye koster det\?""")

    /** I et overslag skal svaret være klart nærmere det nøyaktige svaret enn de andre valgene er. */
    private fun assertNaermest(oppgave: Oppgave) {
        val stykke = handletur.matchEntire(oppgave.sporsmal)?.destructured?.let { (n1, p1, n2, p2) -> "$n1 · $p1 + $n2 · $p2" } ?: oppgave.sporsmal
        val noyaktig = regnUt(stykke)
        fun avstand(svar: String) = (regnUt(svar) - noyaktig).let { if (it < verdi(0)) verdi(0) - it else it }
        for (galt in assertIs<Svarform.Valg>(oppgave.form).alternativer - oppgave.svar) {
            assertTrue(avstand(galt) > avstand(oppgave.svar) * verdi(5, 2), "${oppgave.sporsmal}: ${oppgave.svar} eller $galt")
        }
        // «≈» skal bare stå mellom ting som er nesten like, og utregningen etter avrundingen skal gi svaret.
        for (linje in oppgave.linjer()) if ("≈" in linje.regning) {
            val (foer, etter) = linje.regning.split(" ≈ ").map { regnUt(it) }
            assertEquals(noyaktig, foer)
            assertEquals(regnUt(oppgave.svar), etter)
        }
        if (stykke == oppgave.sporsmal) assertTrue(oppgave.linjer().any { "≈" in it.regning }) else assertEquals(noyaktig, regnUt(oppgave.sjekk!!.regning.substringAfter(" = ")))
    }

    @Test
    fun `hver losning ender med svaret`() = hverOppgave(Kategori.HODEREGNING) { oppgave ->
        for (losning in oppgave.losninger()) {
            assertEquals(oppgave.svar, losning.linjer.last().regning.substringAfter(" = "), losning.navn)
        }
    }

    // Typiske feil, med forklaringen eleven skal få.

    private fun finn(nivaa: Nivaa, sporsmal: String) = finn(Kategori.HODEREGNING, nivaa) { it.sporsmal == sporsmal }

    private fun forklaring(nivaa: Nivaa, sporsmal: String, svar: String) = finn(nivaa, sporsmal).forklaringPaa(svar)

    @Test
    fun `kjenner igjen typiske feil`() {
        assertContains(forklaring(Nivaa.EN, "46 + 29", "76"), "glemte å trekke fra 1")
        assertContains(forklaring(Nivaa.EN, "47 + 25", "62"), "mistet en tier")
        assertContains(forklaring(Nivaa.EN, "73 − 45", "32"), "5 − 3")
        assertContains(forklaring(Nivaa.EN, "7 · 8", "48"), "mangler det én åtter")
        assertContains(forklaring(Nivaa.TO, "6 · 39", "239"), "6 · 1 = 6")
        assertContains(forklaring(Nivaa.TO, "96 : 6", "15"), "Det mangler 6")
        assertContains(forklaring(Nivaa.TRE, "3,8 + 2,5", "5,13"), "13 tideler er det samme som 1 hel og 3 tideler")
        assertContains(forklaring(Nivaa.TRE, "17 · 98", "1698"), "17 · 2 = 34")
        assertContains(forklaring(Nivaa.TRE, "0,25 · 36", "18"), "halvparten")
    }

    @Test
    fun `gjetter ikke paa ukjente feil`() {
        assertEquals(Vurdering.Galt(null), finn(Nivaa.EN, "46 + 29").vurder("12"))
    }

    @Test
    fun `velger strategien fra metodeguiden`() {
        assertEquals("Rund av og juster", finn(Nivaa.EN, "46 + 29").losning.navn)
        assertEquals("Fyll opp til en hel tier", finn(Nivaa.EN, "47 + 8").losning.navn)
        assertEquals("Tell oppover på tallinja", finn(Nivaa.TO, "403 − 296").losning.navn)
        assertEquals("Endre begge tallene likt", finn(Nivaa.EN, "73 − 28").losning.navn)
        assertEquals("Gå via et rundt tall", finn(Nivaa.TO, "5 · 39").losning.navn)
        assertEquals("Halver to ganger", finn(Nivaa.TO, "92 : 4").losning.navn)
    }
}
