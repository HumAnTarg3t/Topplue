package no.topplue.oppgaver

import java.time.Month
import java.time.format.TextStyle
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MaanederTest {
    // Kalenderen i Java er fasit, både for navnene og rekkefølgen.
    private val norsk = Locale.forLanguageTag("nb-NO")
    private fun navn(m: Month) = m.getDisplayName(TextStyle.FULL, norsk)
    private fun maaned(navn: String) = Month.entries.first { navn(it) == navn.lowercase() }
    private fun flytt(fra: String, antall: Int, retning: String) =
        navn(maaned(fra).plus(if (retning == "etter") antall.toLong() else -antall.toLong()))

    private val sporsmal = Regex("""Hvilken måned kommer (?:rett|(\d+) måneder) (etter|før) (\p{L}+)\?""")
    private val fakta = Regex("""(\p{L}+) er (\d+) måned(?:er)? (etter|før) (\p{L}+)""")

    @Test
    fun `navnene er riktige`() = assertEquals(Month.entries.map(::navn), MAANEDER)

    @Test
    fun `svaret stemmer med kalenderen`() = hverOppgave(Kategori.MAANEDER) { oppgave ->
        val (antall, retning, fra) = sporsmal.matchEntire(oppgave.sporsmal)!!.destructured
        assertEquals(flytt(fra, antall.ifEmpty { "1" }.toInt(), retning), oppgave.svar)
    }

    @Test
    fun `paastander i hint, losninger og forklaringer stemmer`() = hverOppgave(Kategori.MAANEDER) { oppgave ->
        for (tekst in oppgave.tekster()) for (treff in fakta.findAll(tekst)) {
            val (hva, antall, retning, fra) = treff.destructured
            assertEquals(flytt(fra, antall.toInt(), retning), hva.lowercase(), tekst)
        }
        for (linje in oppgave.linjer()) {
            if ("→" in linje.regning) {
                val (fra, til) = linje.regning.split(" → ")
                assertEquals(flytt(fra, 1, "etter").takeIf { it == til } ?: flytt(fra, 1, "før"), til)
            }
            Regex("""Måned nummer (\d+) er (\p{L}+)""").find(linje.regning)?.let {
                assertEquals(it.groupValues[1].toInt(), maaned(it.groupValues[2]).value)
                assertEquals(oppgave.svar, it.groupValues[2])
            }
        }
    }

    @Test
    fun `nivaa 2 holder seg i samme aar, og nivaa 3 framover krysser nyttaar`() = hverOppgave(Kategori.MAANEDER) { oppgave ->
        val fra = maaned(sporsmal.matchEntire(oppgave.sporsmal)!!.groupValues[3])
        if (oppgave.type == "framoverSammeAar") assertTrue(maaned(oppgave.svar) > fra)
        if (oppgave.type == "framoverForbiNyttaar") assertTrue(maaned(oppgave.svar) < fra)
    }

    @Test
    fun `forklarer telling og aarsskifte`() {
        val etter = finn(Kategori.MAANEDER, Nivaa.TRE) {
            it.sporsmal == "Hvilken måned kommer 3 måneder etter november?" && "januar" in (it.form as Svarform.Valg).alternativer
        }
        assertEquals("februar", etter.svar)
        assertContains(etter.forklaringPaa("januar"), "telte med november")
        assertTrue(etter.losning.linjer.any { "Etter desember kommer januar." in it.forklaring.orEmpty() })
        assertEquals(listOf("11 + 3 = 14", "14 − 12 = 2", "Måned nummer 2 er februar"), etter.andreMaater.single().linjer.map { it.regning })
    }
}
