package no.topplue.oppgaver

import java.text.Collator
import java.util.Locale
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AlfabetTest {
    // Norsk sortering i Java er fasit for rekkefølgen, uavhengig av koden i appen.
    private val norsk = Collator.getInstance(Locale.forLanguageTag("nb-NO"))
    private val bokstaver = (('a'..'z') + listOf('å', 'æ', 'ø')).map { it.toString() }.sortedWith(norsk).map { it.uppercase() }

    private val sporsmal = Regex("""Hvilken bokstav kommer (?:rett|(\d+) plasser) (etter|før) (\p{L})\?""")
    private val fakta = Regex("""\b(\p{Lu}) er (\d+) plass(?:er)? (etter|før) (\p{Lu})\b""")

    private fun flytt(fra: String, antall: Int, retning: String) =
        bokstaver[bokstaver.indexOf(fra) + if (retning == "etter") antall else -antall]

    @Test
    fun `alfabetet har 29 bokstaver og slutter paa AE OE AA`() {
        assertEquals(29, ALFABETET.length)
        assertEquals(bokstaver.joinToString(""), ALFABETET)
        assertTrue(ALFABETET.endsWith("ÆØÅ"))
    }

    @Test
    fun `svaret stemmer med norsk sortering`() = hverOppgave(Kategori.ALFABET) { oppgave ->
        when (val form = oppgave.form) {
            is Svarform.Rekkefolge -> assertEquals(form.ord.sortedWith(norsk).joinToString(SKILLETEGN), oppgave.svar)
            else -> {
                val (antall, retning, fra) = sporsmal.matchEntire(oppgave.sporsmal)!!.destructured
                assertEquals(flytt(fra, antall.ifEmpty { "1" }.toInt(), retning), oppgave.svar)
            }
        }
    }

    @Test
    fun `paastander i hint, losninger og forklaringer stemmer`() = hverOppgave(Kategori.ALFABET) { oppgave ->
        for (tekst in oppgave.tekster()) for (treff in fakta.findAll(tekst)) {
            val (hva, antall, retning, fra) = treff.destructured
            assertEquals(flytt(fra, antall.toInt(), retning), hva, tekst)
        }
        for (linje in oppgave.linjer()) if ("→" in linje.regning) {
            val (a, b) = linje.regning.split(" → ")
            if (oppgave.form is Svarform.Rekkefolge) assertTrue(norsk.compare(a, b) < 0, linje.regning)
            else assertEquals(1, abs(bokstaver.indexOf(a) - bokstaver.indexOf(b)), linje.regning)
        }
    }

    @Test
    fun `hver gal rekkefolge har en sann forklaring`() = hverOppgave(Kategori.ALFABET) { oppgave ->
        val ord = (oppgave.form as? Svarform.Rekkefolge)?.ord ?: return@hverOppgave
        assertEquals((1..ord.size).reduce(Int::times) - 1, oppgave.kjenteFeil.size)
        for (feil in oppgave.kjenteFeil) {
            val (foerst, sist) = Regex("""«(.+?)» skal stå før «(.+?)»""").find(feil.forklaring)!!.destructured
            assertTrue(norsk.compare(foerst, sist) < 0, feil.forklaring)
            val gitt = feil.svar.split(SKILLETEGN)
            assertEquals(gitt.indexOf(sist) + 1, gitt.indexOf(foerst), feil.forklaring)
        }
    }

    @Test
    fun `forklarer rekkefolgen paa de siste bokstavene`() {
        val oppgave = finn(Kategori.ALFABET, Nivaa.TRE) { it.svar == "far, fæl, før, får" }
        assertContains(oppgave.forklaringPaa("far, får, fæl, før"), "«fæl» skal stå før «får»")
        assertContains(oppgave.forklaringPaa("far, fæl, får, før"), "ø kommer før å. Alfabetet slutter på æ, ø, å.")
        assertEquals(1, oppgave.losning.linjer.count { "Alfabetet slutter" in it.forklaring.orEmpty() })
        val bokstav = finn(Kategori.ALFABET, Nivaa.EN) {
            it.sporsmal == "Hvilken bokstav kommer rett etter Æ?" && "Å" in (it.form as Svarform.Valg).alternativer
        }
        assertEquals("Ø", bokstav.svar)
        assertContains(bokstav.forklaringPaa("Å"), "Æ, Ø, Å")
    }
}
