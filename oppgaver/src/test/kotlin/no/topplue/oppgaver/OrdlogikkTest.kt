package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Ordene selv er kontrollert med verktoy/kontroller_ordlogikk.py. Her sjekker vi at bare ett av svarene kan være riktig. */
class OrdlogikkTest {
    private val gruppeTil = GRUPPER.flatMap { rad -> rad[3].split(", ").map { it to rad[0] } }
    private fun Oppgave.valg() = (form as Svarform.Valg).alternativer
    private fun hver(type: String, sjekk: (Oppgave) -> Unit) = hverOppgave(Kategori.ORDLOGIKK) { if (it.type == type) sjekk(it) }

    @Test
    fun `hvert ord staar i bare en gruppe, og alle gruppene har ord som ikke passer inn`() {
        assertEquals(gruppeTil.size, gruppeTil.toMap().size)
        assertEquals(GRUPPER.map { it[0] }.toSet(), UTENFOR.map { it[0] }.toSet())
        assertEquals(UTENFOR.size, UTENFOR.map { it[1] }.toSet().size, "samme ord utenfor to grupper gir samme oppgave to ganger")
    }

    @Test
    fun `tre av ordene er i samme gruppe, og det fjerde er ikke i den`() = hver("passerIkke") { o ->
        val grupper = o.valg().associateWith { ord -> gruppeTil.toMap()[ord] }
        val felles = (o.valg() - o.svar).map { grupper[it] }.toSet().single()!!
        assertTrue(grupper[o.svar] != felles)
        assertContains(UTENFOR.map { it[0] to it[1] }, felles to o.svar)
        // Ingen andre tre av ordene hører sammen.
        assertEquals(3, grupper.values.count { it == felles })
    }

    @Test
    fun `bare ett av navnene dekker alle ordene`() = hver("fellesNavn") { o ->
        val ord = o.sporsmal.split(", ", " og ")
        assertEquals(3, ord.toSet().size)
        for (navn in o.valg()) assertEquals(navn == o.svar, ord.all { gruppeTil.toMap()[it] == navn }, navn)
        for (par in listOf(setOf("metall", "farge"), setOf("frukt", "tre"))) assertTrue(o.svar !in par || !o.valg().containsAll(par), "$par kan forveksles")
        // Minst ett av de gale svarene ligner, så det ikke holder å gjette.
        fun slekt(navn: String) = GRUPPER.single { it[0] == navn }[4]
        assertTrue((o.valg() - o.svar).any { slekt(it) == slekt(o.svar) })
    }

    @Test
    fun `de andre ordene handler om noe annet, saa bare ett er motsatt eller nesten likt`() = hverOppgave(Kategori.ORDLOGIKK) { o ->
        if (o.type != "motsattOrd" && o.type != "nestenSamme") return@hverOppgave
        fun rader(ord: String, klasse: String? = null) = ORDTREKLOVER.filter { ord in it.drop(2) && (klasse == null || it[0] == klasse) }
        // «Sannhet» og «mot» er også temaer, men bare ordene i de tre siste kolonnene teller.
        val rad = rader(o.sporsmal).single { o.svar in it.drop(2) }
        assertEquals(if (o.type == "motsattOrd") rad[4] else (rad.subList(2, 4) - o.sporsmal).single(), o.svar)
        for (galt in o.valg() - rad.drop(2).toSet()) {
            val annen = rader(galt, rad[0]).single()
            assertTrue(annen[1].split(", ").none { it in rad[1].split(", ") }, "$galt ligger for nær ${o.sporsmal}")
        }
        assertEquals(2, (o.valg() - rad.drop(2).toSet()).size)
    }

    @Test
    fun `ordparene har samme sammenheng, og ingen av de gale svarene passer`() = hver("ordpar") { o ->
        val (a, b, c) = Regex("(\\p{L}+) er til (\\p{L}+) som (\\p{L}+) er til ___\\.").matchEntire(o.sporsmal)!!.destructured
        val slag = ORDPAR.single { it[1] == a.lowercase() && it[2] == b }[0]
        val rad = ORDPAR.single { it[0] == slag && it[1] == c }
        assertEquals(rad[2], o.svar)
        assertTrue(b !in o.valg(), "svaret fra eksempelet skal ikke være et valg")
        val ikke = rad.getOrNull(6)?.removePrefix("ikke ")?.split(", ").orEmpty()
        assertTrue(ikke.none { it in o.valg() })
        assertEquals(setOf(rad[4]), (o.valg() - o.svar).filter { galt -> ORDPAR.none { it[0] == slag && it[2] == galt } }.toSet())
    }

    /** «ikke»-lista må vise til ord som finnes blant svarene i samme gruppe, ellers er den skrevet feil. */
    @Test
    fun `listene over ord som ogsaa kunne passet, er riktig skrevet`() {
        for (rad in ORDPAR.filter { it.size > 6 }) for (ord in rad[6].removePrefix("ikke ").split(", ")) {
            assertTrue(ORDPAR.any { it[0] == rad[0] && it[2] == ord } && ord != rad[2], "$rad")
        }
        assertTrue(ORDPAR.all { rad -> ORDPAR.count { it[0] == rad[0] } >= 5 })
    }

    @Test
    fun `alle radene er i bruk`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverOppgave(Kategori.ORDLOGIKK) { sett += "${it.type} ${it.svar}" }
        for (rad in UTENFOR) assertContains(sett, "passerIkke ${rad[1]}")
        for (rad in GRUPPER) assertContains(sett, "fellesNavn ${rad[0]}")
        for (rad in ORDTREKLOVER) { assertContains(sett, "motsattOrd ${rad[4]}"); assertContains(sett, "nestenSamme ${rad[2]}"); assertContains(sett, "nestenSamme ${rad[3]}") }
        for (rad in ORDPAR) assertContains(sett, "ordpar ${rad[2]}")
        for (rad in BEGGE_PLASSER) assertContains(sett, "beggePlasser ${rad[1]}")
    }

    @Test
    fun `forklarer hvorfor de andre svarene er gale`() {
        val snoball = finn(Kategori.ORDLOGIKK, Nivaa.TRE) { it.sporsmal == "snø___ og ___kjole" }
        assertEquals("ball", snoball.svar)
        assertEquals("«Snømann» er et ord, men «mannkjole» står ikke i ordboka.", snoball.forklaringPaa("mann"))
        assertEquals("«Sommerkjole» er et ord, men «snøsommer» står ikke i ordboka.", snoball.forklaringPaa("sommer"))
        val modig = finn(Kategori.ORDLOGIKK, Nivaa.TO) { it.type == "motsattOrd" && it.sporsmal == "modig" }
        assertEquals("feig", modig.svar)
        assertContains(modig.forklaringPaa("tapper"), "nesten det samme")
    }
}
