package no.topplue.oppgaver

import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OppgavetellingTest {
    private val dag = LocalDate.of(2026, 12, 28)

    private fun type(id: String) = Oppgavetype.med(id)!!

    private fun Historikk.telling(id: String) = telling().single { it.type.id == id }

    /** Så korte lister regner vi som noe man kan bli ferdig med. */
    private val grense = 200

    /** Teller ved å trekke til det ikke kommer nye. Blir en liste lengre eller kortere, må tallet i appen endres. */
    @Test
    fun `antallet ulike oppgaver stemmer for alle typene`() {
        // Tallene i huskeoppgavene kommer fra resten av økta, så der er det ingenting å telle.
        assertTrue(Oppgavetype.alle.filter { it.kategori == Kategori.HUKOMMELSE }.all { it.antallUlike == null })
        val feil = Oppgavetype.alle.filter { it.kategori != Kategori.HUKOMMELSE }.parallelStream().map { type ->
            val random = Random(11)
            val sett = mutableMapOf<String, String>()
            var sidenNy = 0
            while (sett.size <= grense && sidenNy < 12_000) {
                val oppgave = type.lager(random)
                if (sett.put(oppgave.noekkel, oppgave.kjennemerke) == null) sidenNy = 0 else sidenNy++
            }
            val antall = sett.size.takeIf { it <= grense }
            when {
                antall != type.antallUlike -> "$type: fant $antall, men appen sier ${type.antallUlike}"
                antall != null && sett.values.toSet().size != antall -> "$type: to oppgaver har samme kjennemerke"
                else -> ""
            }
        }.filter { it.isNotEmpty() }.toList()
        assertEquals(emptyList(), feil)
    }

    @Test
    fun `hver oppgave teller en gang, og bare naar den er lost`() {
        val gange = type("gangetabellen")
        fun svar(utfall: Utfall, oppgave: String?) = Hendelse.Svar(dag, gange, utfall, oppgave)
        assertEquals(Oppgavetelling(gange, 0), Historikk().telling("gangetabellen"))
        assertEquals(49, Historikk().telling("gangetabellen").igjen)
        val h = Historikk(
            listOf(svar(Utfall.RIKTIG, "a"), svar(Utfall.RIKTIG, "a"), svar(Utfall.RIKTIG_MED_HJELP, "b"), svar(Utfall.GALT, "c"), svar(Utfall.RIKTIG, null), svar(Utfall.GALT, "a")),
        )
        assertEquals(2, h.telling("gangetabellen").lost, "gale svar og svar uten kjennemerke teller ikke")
        assertEquals(47, h.telling("gangetabellen").igjen)
        assertEquals(0, h.telling("deling").lost)
        assertNull(h.telling("plussSkriftlig").igjen, "nye tall hver gang")
        // Oppgaver som er tatt ut av appen, skal ikke gi flere løste enn det finnes.
        val forMange = Historikk((1..60).map { svar(Utfall.RIKTIG, "x$it") })
        assertEquals(0, forMange.telling("gangetabellen").igjen)
        assertEquals(Oppgavetype.alle, Historikk().telling().map { it.type })
    }

    /** Kjennemerkene ligger på telefonene. Endres utregningen, begynner alle på null igjen. */
    @Test
    fun `kjennemerket er det samme i alle utgaver`() {
        val oppgave = generateSequence(0) { it + 1 }.map { type("gangetabellen").lager(Random(it)) }.first { it.sporsmal == "6 · 7" }
        assertEquals("6 · 7 42 ", oppgave.noekkel)
        assertEquals("6 · 7 42 ".hashCode().toUInt().toString(16), oppgave.kjennemerke)
        val runde = Runde(Kategori.HODEREGNING, Nivaa.EN, listOf(oppgave, oppgave)).svar("42")
        assertEquals("svar;2026-12-28;gangetabellen;RIKTIG;${oppgave.kjennemerke}", runde.hendelser(dag).single().tilLinje())
    }

    @Test
    fun `man faar helst oppgaver man ikke har lost, saa listene kan bli ferdige`() {
        for (kategori in listOf(Kategori.NORSK, Kategori.TRAFIKK, Kategori.MAANEDER)) {
            val typer = Oppgavetype.typer(kategori, Nivaa.EN)
            val random = Random(3)
            var h = Historikk()
            var runder = 0
            while (h.telling().any { it.type in typer && it.igjen!! > 0 }) {
                var runde = Runde.ny(kategori, Nivaa.EN, random, h)
                while (!runde.ferdig) {
                    runde = runde.svar(runde.oppgave.svar)
                    h = h.medSvar(runde, dag.atTime(15, 0))
                    runde = runde.neste()
                }
                runder++
                assertTrue(runder < 200, "$kategori blir aldri ferdig")
            }
            // Hver type får sin andel av de ti oppgavene, så den lengste lista bestemmer. Litt slingring er greit på slutten.
            val minst = typer.maxOf { it.antallUlike!! } * typer.size / OPPGAVER_PER_RUNDE.toDouble()
            assertTrue(runder <= minst * 1.3 + 3, "$kategori: $runder runder, minst $minst")
            // Når alt er løst, går det an å fortsette.
            assertEquals(OPPGAVER_PER_RUNDE, Runde.ny(kategori, Nivaa.EN, random, h).oppgaver.map { it.noekkel }.toSet().size)
        }
    }

    @Test
    fun `det gaar an aa lose alt og bli Ola Nordmann`() {
        val lost = Oppgavetype.alle.parallelStream().flatMap { type ->
            val random = Random(8)
            val funnet = mutableSetOf<String>()
            var trekk = 0
            while (funnet.size < (type.antallUlike ?: 0)) {
                funnet += type.trekk(random, mutableSetOf(), funnet).kjennemerke
                assertTrue(++trekk < 400, "$type blir aldri ferdig: ${funnet.size} av ${type.antallUlike}")
            }
            funnet.map { Hendelse.Svar(dag, type, Utfall.RIKTIG, it) }.stream()
        }.toList()
        fun ola(h: List<Hendelse>) = Historikk(h).fremgang().single { it.merke.navn == "Ola Nordmann" }
        assertTrue(ola(lost).faatt)
        assertEquals(lost.size - 1, ola(lost.drop(1)).antall)
        assertEquals(4407, lost.size, "Er endringen med vilje, må tallet rettes her")
    }

    @Test
    fun `okta gir ogsaa helst oppgaver man ikke har lost`() {
        val h = Historikk(Nivaa.entries.flatMap { n -> Oppgavetype.typer(Kategori.MAANEDER, n) }.flatMap { type ->
            val random = Random(1)
            List(4000) { type.lager(random).kjennemerke }.toSet().drop(1).map { Hendelse.Svar(dag, type, Utfall.RIKTIG, it) }
        })
        for (froe in 1..20) {
            val maaned = dagensOkt(h, dag, Random(froe)).oppgaver.single { it.oppgavetype.kategori == Kategori.MAANEDER }
            assertTrue(maaned.kjennemerke !in h.losteOppgaver().getValue(maaned.oppgavetype), maaned.sporsmal)
        }
    }
}
