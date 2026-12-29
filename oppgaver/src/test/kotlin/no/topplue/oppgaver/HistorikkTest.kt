package no.topplue.oppgaver

import java.io.File
import java.io.IOException
import java.time.LocalDate
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HistorikkTest {
    private val dag = LocalDate.of(2026, 12, 28)
    private val gange = Oppgavetype.med("gangetabellen")!!
    private val deling = Oppgavetype.med("deling")!!

    private fun Historikk.svar(type: Oppgavetype, vararg utfall: Utfall, den: LocalDate = dag) =
        utfall.fold(this) { h, u -> h + Hendelse.Svar(den, type, u) }

    private fun Historikk.niva() = nivaa(Kategori.HODEREGNING).nummer

    /** R er riktig, H er riktig med hjelp og G er galt. */
    private fun utfall(tekst: String) =
        tekst.map { when (it) { 'R' -> Utfall.RIKTIG; 'H' -> Utfall.RIKTIG_MED_HJELP; else -> Utfall.GALT } }.toTypedArray()

    @Test
    fun `listen over typer er den samme som generatorene lager`() {
        val random = Random(1)
        for (kategori in Kategori.entries) for (nivaa in Nivaa.entries) {
            assertEquals(kategori.lagere(nivaa).map { it(random).type }, Oppgavetype.typer(kategori, nivaa).map { it.id })
        }
        for (type in Oppgavetype.alle) repeat(20) {
            val oppgave = type.lager(random)
            assertEquals(type, oppgave.oppgavetype)
            assertEquals(type.nivaa, oppgave.nivaa)
        }
        assertEquals(Oppgavetype.alle.size, Oppgavetype.alle.map { it.id }.toSet().size)
        assertEquals(Oppgavetype.alle.size, Oppgavetype.alle.map { it.navn }.toSet().size)
        for (type in Oppgavetype.alle) {
            sjekkTegn(type.navn)
            assertTrue(type.navn.first().isUpperCase() && !type.navn.endsWith("."), type.navn)
        }
    }

    @Test
    fun `nivaaet foelger reglene`() {
        fun etter(start: Nivaa, svar: String): Int {
            val type = Oppgavetype.typer(Kategori.HODEREGNING, start).first()
            val foer = Historikk().medValgtNivaa(Kategori.HODEREGNING, start, dag)
            return foer.svar(type, *utfall(svar)).medNyeNivaaer(dag).niva()
        }
        for ((svar, ventet) in listOf(
            "" to 2, "RRR" to 2, "RRRR" to 3, "RRRG" to 2, "RGRRR" to 3, "GGRRRR" to 3, "RRRRGG" to 2,
            "HHHHH" to 2, "RRRHH" to 2, "GG" to 2, "GGG" to 1, "GRGRG" to 1, "GGGRR" to 1, "GGGRRR" to 2, "HGHGH" to 2, "RRRGG" to 2,
        )) assertEquals(ventet, etter(Nivaa.TO, svar), svar)
        assertEquals(3, etter(Nivaa.TRE, "RRRRR"))
        assertEquals(1, etter(Nivaa.EN, "GGGGG"))
    }

    @Test
    fun `etter okta staar alle kategoriene med nivaaet foer og etter`() {
        val tallrekke = Oppgavetype.typer(Kategori.TALLREKKER, Nivaa.TO).first()
        val trafikk = Oppgavetype.typer(Kategori.TRAFIKK, Nivaa.EN).first()
        val foer = Historikk().medValgtNivaa(Kategori.TALLREKKER, Nivaa.TO, dag)
            .svar(tallrekke, *utfall("GGG")).svar(gange, *utfall("RRRR")).svar(trafikk, *utfall("RRRR"))
        val okt = dagensOkt(foer, dag, Random(1))
        val endringer = nivaaendringer(okt, foer, foer.medNyeNivaaer(dag))
        assertEquals(
            listOf(
                Nivaaendring(Kategori.HODEREGNING, Nivaa.EN, Nivaa.TO),
                // Ikke med i økta, men nivået ble endret.
                Nivaaendring(Kategori.TRAFIKK, Nivaa.EN, Nivaa.TO),
                Nivaaendring(Kategori.TALLREKKER, Nivaa.TO, Nivaa.EN),
            ),
            endringer.take(3),
        )
        assertTrue(endringer.drop(3).all { it.foer == Nivaa.EN && it.naa == Nivaa.EN })
        assertEquals(oktfordeling(medTrafikk = false, okter = 0).keys + Kategori.TRAFIKK, endringer.map { it.kategori }.toSet())
        assertEquals(endringer.size, endringer.map { it.kategori }.toSet().size)

        val runde = Runde.ny(Kategori.HODEREGNING, Nivaa.EN, Random(1), foer)
        assertEquals(listOf(Nivaaendring(Kategori.HODEREGNING, Nivaa.EN, Nivaa.EN)), nivaaendringer(runde, foer, foer))
    }

    @Test
    fun `nivaaet paa forsiden er et helt tall for kategoriene i okta`() {
        fun Historikk.med(nivaa: Nivaa, vararg kategorier: Kategori) = kategorier.fold(this) { h, k -> h.medValgtNivaa(k, nivaa, dag) }
        val vanlige = oktkategorier(medTrafikk = false).toTypedArray()
        val halvparten = (vanlige.size + 1) / 2
        assertEquals(Nivaa.EN, Historikk().samletNivaa(false))
        // Nivå 2 kommer når minst halvparten av kategoriene er der, og nivå 3 på samme måte.
        assertEquals(Nivaa.EN, Historikk().med(Nivaa.TO, *vanlige.take(halvparten - 1).toTypedArray()).samletNivaa(false))
        assertEquals(Nivaa.TO, Historikk().med(Nivaa.TO, *vanlige.take(halvparten).toTypedArray()).samletNivaa(false))
        assertEquals(Nivaa.TO, Historikk().med(Nivaa.TO, *vanlige).samletNivaa(false))
        assertEquals(Nivaa.TO, Historikk().med(Nivaa.TO, *vanlige).med(Nivaa.TRE, *vanlige.take(halvparten - 1).toTypedArray()).samletNivaa(false))
        assertEquals(Nivaa.TRE, Historikk().med(Nivaa.TO, *vanlige).med(Nivaa.TRE, *vanlige.take(halvparten).toTypedArray()).samletNivaa(false))
        assertEquals(Nivaa.TRE, Historikk().med(Nivaa.TRE, *vanlige).samletNivaa(true))
        assertEquals(Nivaa.EN, Historikk().med(Nivaa.TRE, Kategori.TRAFIKK).samletNivaa(false))
    }

    @Test
    fun `overskriften sier hvor man gikk opp eller ned`() {
        val hoderegning = Nivaaendring(Kategori.HODEREGNING, Nivaa.EN, Nivaa.TO)
        assertEquals("Opp til nivå 2 i Hoderegning", listOf(hoderegning).overskrift())
        assertEquals("Opp til nivå 2 i Hoderegning og Norsk", listOf(hoderegning, Nivaaendring(Kategori.NORSK, Nivaa.EN, Nivaa.TO)).overskrift())
        assertEquals("Opp et nivå i Hoderegning, Mål og tid og Norsk", listOf(hoderegning, Nivaaendring(Kategori.MAAL, Nivaa.EN, Nivaa.TO), Nivaaendring(Kategori.NORSK, Nivaa.TO, Nivaa.TRE)).overskrift())
        assertEquals("Ned til nivå 1 i Norsk", listOf(Nivaaendring(Kategori.NORSK, Nivaa.TO, Nivaa.EN)).overskrift())
    }

    @Test
    fun `svar foer nivaaet ble endret, og svar paa andre nivaaer og kategorier, teller ikke`() {
        val opp = Historikk().svar(gange, *utfall("RRRRR")).medNyeNivaaer(dag)
        assertEquals(2, opp.niva())
        assertEquals(opp, opp.medNyeNivaaer(dag), "samme svar flytter bare én gang")
        assertEquals(2, opp.svar(gange, *utfall("GGGGG")).medNyeNivaaer(dag).niva(), "svar på nivå 1 teller ikke på nivå 2")
        assertEquals(1, opp.svar(deling, *utfall("GGG")).medNyeNivaaer(dag).niva())
        assertEquals(1, opp.nivaa(Kategori.MATTE).nummer)
        // Eleven kan alltid velge selv.
        val valgt = opp.medValgtNivaa(Kategori.HODEREGNING, Nivaa.TRE, dag)
        assertEquals(3, valgt.niva())
        assertEquals(valgt, valgt.medValgtNivaa(Kategori.HODEREGNING, Nivaa.TRE, dag))
    }

    @Test
    fun `en type man bommer paa, kommer tilbake etter 1, 3 og 7 dager`() {
        fun Historikk.neste() = repetisjoner().singleOrNull()?.neste
        var h = Historikk().svar(gange, Utfall.RIKTIG)
        assertTrue(h.repetisjoner().isEmpty())
        h = h.svar(gange, Utfall.GALT)
        assertEquals(dag.plusDays(1), h.neste())
        // Riktig samme dag viser ikke at eleven husker det i morgen.
        assertEquals(dag.plusDays(1), h.svar(gange, Utfall.RIKTIG, Utfall.RIKTIG).neste())
        // To riktige på rad: ut.
        val en = h.svar(gange, Utfall.RIKTIG, den = dag.plusDays(1))
        assertEquals(dag.plusDays(4), en.neste())
        assertNull(en.svar(gange, Utfall.RIKTIG, den = dag.plusDays(4)).neste())
        // Hjelp gir lengre pause, men rekken begynner på nytt.
        val hjelp = en.svar(gange, Utfall.RIKTIG_MED_HJELP, den = dag.plusDays(4))
        assertEquals(dag.plusDays(11), hjelp.neste())
        val etter = hjelp.svar(gange, Utfall.RIKTIG, den = dag.plusDays(11))
        assertEquals(dag.plusDays(18), etter.neste())
        assertNull(etter.svar(gange, Utfall.RIKTIG, den = dag.plusDays(20)).neste())
        // Galt igjen: fra begynnelsen.
        assertEquals(dag.plusDays(5), en.svar(gange, Utfall.GALT, den = dag.plusDays(4)).neste())
        // Kommer eleven tilbake senere enn planlagt, regnes pausen fra den dagen.
        assertEquals(dag.plusDays(33), h.svar(gange, Utfall.RIKTIG, den = dag.plusDays(30)).neste())
    }

    @Test
    fun `alle hendelser kan lagres og leses igjen`() {
        val hendelser = Oppgavetype.alle.flatMap { type -> Utfall.entries.flatMap { listOf(Hendelse.Svar(dag, type, it), Hendelse.Svar(dag, type, it, "1a2b3c")) } } +
            Kategori.entries.flatMap { k -> Nivaa.entries.map { Hendelse.NyttNivaa(dag, k, it) } } +
            Ovelsestype.entries.flatMap { listOf(Hendelse.Ovelsesvar(dag, it, Nivaa.TO, true), Hendelse.Ovelsesvar(dag, it, Nivaa.EN, false)) } +
            Sudokustorrelse.entries.map { Hendelse.Sudokulost(dag, it, 3) } + Hendelse.Oktferdig(dag) + Hendelse.Rundeferdig(dag) +
            Oppgavetype.alle.map { Hendelse.PaaArk(dag, it) } + Merke.alle.map { Hendelse.NyttMerke(dag, it) } + Paafunn.entries.map { Hendelse.Gjort(dag, it) }
        for (h in hendelser) assertEquals(h, lesHendelse(h.tilLinje()))
        assertEquals(hendelser.size, hendelser.map { it.tilLinje() }.toSet().size)
        assertTrue(hendelser.none { '\n' in it.tilLinje() })
        assertEquals("svar;2026-12-28;gangetabellen;RIKTIG", Hendelse.Svar(dag, gange, Utfall.RIKTIG).tilLinje(), "formatet må ikke endres")
        assertEquals("svar;2026-12-28;gangetabellen;RIKTIG;1a2b3c", Hendelse.Svar(dag, gange, Utfall.RIKTIG, "1a2b3c").tilLinje(), "formatet må ikke endres")
        assertEquals("ovelse;2026-12-28;ETT_BEIN;TRE;true", Hendelse.Ovelsesvar(dag, Ovelsestype.ETT_BEIN, Nivaa.TRE, true).tilLinje())
        assertEquals("ark;2026-12-28;gangeSkriftlig", Hendelse.PaaArk(dag, Oppgavetype.med("gangeSkriftlig")!!).tilLinje())
        assertEquals("merke;2026-12-28;MATTE-TO", Hendelse.NyttMerke(dag, Merke.med("MATTE-TO")!!).tilLinje())
        assertEquals("runde;2026-12-28", Hendelse.Rundeferdig(dag).tilLinje())
        assertEquals("gjort;2026-12-28;MATPAKKE", Hendelse.Gjort(dag, Paafunn.MATPAKKE).tilLinje())
        assertEquals("MORGENFUGL MATPAKKE SVARET_42 NYSGJERRIG", Paafunn.entries.joinToString(" "), "navnene ligger lagret på telefonene")
    }

    @Test
    fun `filen taaler at telefonen slaar seg av midt i en linje`() {
        val fil = File.createTempFile("historikk", ".txt")
        try {
            fil.delete()
            val lager = Historikkfil(fil)
            assertEquals(Historikk(), lager.les())
            val forste = listOf(Hendelse.Svar(dag, gange, Utfall.GALT), Hendelse.Oktferdig(dag))
            lager.leggTil(forste)
            lager.leggTil(emptyList())
            assertEquals(Historikk(forste), lager.les())
            fil.appendText("svar;2026-12-28;gange")
            assertEquals(Historikk(forste), lager.les())
            val ny = Hendelse.NyttNivaa(dag, Kategori.NORSK, Nivaa.TO)
            lager.leggTil(listOf(ny))
            assertEquals(Historikk(forste + ny), Historikkfil(fil).les())
        } finally {
            fil.delete()
        }
    }

    @Test
    fun `vi faar vite det naar telefonen er full, saa vi kan proeve igjen`() {
        // På /dev/full går det aldri an å skrive noe.
        val full = File("/dev/full").takeIf { it.exists() } ?: return
        assertFailsWith<IOException> { Historikkfil(full).leggTil(listOf(Hendelse.Oktferdig(dag))) }
    }

    @Test
    fun `datoen sies slik vi sier den`() {
        assertEquals(listOf("i dag", "i dag", "i morgen", "30. desember", "4. januar"), listOf(-3L, 0, 1, 2, 7).map { dag.plusDays(it).fra(dag) })
    }

    @Test
    fun `skadde linjer hoppes over`() {
        for (linje in listOf("", ";", "svar", "svar;2026-12-28;gangetabellen", "svar;2026-12-28;gangetabellen;RIK", "svar;2026-12-28;ukjent;GALT", "svar;2026-13-28;gangetabellen;GALT", "nytt;2026-12-28", "okt;", "okt;2026-12-28;x", "ovelse;2026-12-28;UTFALL;EN;kanskje", "sudoku;2026-12-28;NI;mange", "runde;", "ark;2026-12-28;ukjent", "ark;2026-12-28", "merke;2026-12-28;ukjent", "gjort;2026-12-28;ukjent", "gjort;2026-12-28", "merke;2026-12-28")) {
            assertNull(lesHendelse(linje), linje)
        }
    }

    @Test
    fun `resultatet teller hver kategori for seg`() {
        val h = Historikk().svar(gange, *utfall("RRHG")).svar(deling, *utfall("RRR")).svar(Oppgavetype.med("potens")!!, Utfall.GALT)
        assertEquals(Resultat(5, 1, 1), h.resultat(Kategori.HODEREGNING))
        assertEquals(7, h.resultat(Kategori.HODEREGNING).antall)
        assertEquals(86, h.resultat(Kategori.HODEREGNING).prosent)
        assertEquals(0, h.resultat(Kategori.MATTE).prosent)
        assertEquals(0, h.resultat(Kategori.NORSK).prosent)
        assertEquals(100, Resultat(1, 2, 0).prosent)
        assertEquals(33, Resultat(1, 0, 2).prosent)
        assertEquals(50, Resultat(1, 0, 1).prosent)
        assertTrue(h.harSvart(Kategori.MATTE) && !h.harSvart(Kategori.NORSK))
    }

    @Test
    fun `ovelsene gaar paa omgang, ogsaa naar man hopper over`() {
        var h = Historikk()
        val fikk = List(7) { nr -> h.nesteOvelse().also { h += Hendelse.Ovelsesvar(dag, it.type, Nivaa.TO, gjort = nr % 2 == 0) } }
        assertEquals(Ovelsestype.entries + Ovelsestype.entries.take(2), fikk.map { it.type })
        assertEquals(Ovelsestype.KNEBOY.paa(Nivaa.EN), fikk[0])
        assertEquals(Ovelsestype.ARMHEVINGER.paa(Nivaa.TO), fikk[1])
    }

    @Test
    fun `dagens okt er ferdig bare den dagen`() {
        val h = Historikk() + Hendelse.Oktferdig(dag)
        assertTrue(h.oktFerdig(dag))
        assertFalse(h.oktFerdig(dag.plusDays(1)))
    }

    // Dagens økt

    @Test
    fun `okta har femten ulike oppgaver, riktig fordelt og godt blandet`() {
        for (froe in 1..300) for (medTrafikk in listOf(false, true)) {
            val random = Random(froe)
            var h = Historikk()
            for (k in Kategori.entries) h = h.medValgtNivaa(k, Nivaa.entries.random(random), dag)
            repeat(froe % 5) { h += Hendelse.Oktferdig(dag) }
            val okt = dagensOkt(h, dag, random, medTrafikk)
            assertNull(okt.kategori)
            assertEquals(OPPGAVER_I_OKTA, okt.oppgaver.size)
            assertEquals(OPPGAVER_I_OKTA, okt.oppgaver.map { it.noekkel }.toSet().size)
            assertEquals(oktfordeling(medTrafikk, okter = froe % 5), okt.oppgaver.groupingBy { it.oppgavetype.kategori }.eachCount())
            for (o in okt.oppgaver) assertEquals(h.nivaa(o.oppgavetype.kategori), o.nivaa)
            assertTrue(okt.oppgaver.zipWithNext().none { (a, b) -> a.oppgavetype.kategori == b.oppgavetype.kategori })
        }
    }

    @Test
    fun `fire kategorier bytter paa, og alle er med i loepet av to okter`() {
        for (medTrafikk in listOf(false, true)) {
            for (okter in 0..5) {
                val (denne, neste) = oktfordeling(medTrafikk, okter) to oktfordeling(medTrafikk, okter + 1)
                assertEquals(OPPGAVER_I_OKTA, denne.values.sum())
                assertEquals(if (medTrafikk) 1 else 2, denne[Kategori.MATTE])
                assertEquals(2, denne[Kategori.NORSK])
                assertEquals(oktkategorier(medTrafikk), denne.keys + neste.keys)
                assertEquals(2, (neste.keys - denne.keys).size)
            }
            assertEquals(setOf(Kategori.MAANEDER, Kategori.MUSKLER), oktfordeling(medTrafikk, 0).keys - oktfordeling(medTrafikk, 1).keys)
        }
        // Det er øktene som teller, og ikke dagene. En halv økt teller ikke.
        val h = Historikk() + Hendelse.Oktferdig(dag) + Hendelse.Rundeferdig(dag)
        assertEquals(1, h.antallOkter)
        for (den in listOf(dag, dag.plusDays(1), dag.plusDays(2))) assertTrue(dagensOkt(h, den, Random(1)).oppgaver.any { it.oppgavetype.kategori == Kategori.KOSTHOLD })
        // Bommer man på noe som ikke er med i neste økt, kommer det i den etterpå.
        val feil = h + Hendelse.Svar(dag, checkNotNull(Oppgavetype.med("muskelNavn")), Utfall.GALT)
        assertEquals("muskelNavn", feil.repetisjoner().single().type.id)
        assertTrue(dagensOkt(feil, dag.plusDays(1), Random(1)).oppgaver.none { it.type == "muskelNavn" })
        assertTrue(dagensOkt(feil + Hendelse.Oktferdig(dag.plusDays(1)), dag.plusDays(2), Random(1)).oppgaver.any { it.type == "muskelNavn" })
    }

    @Test
    fun `det man bommet paa, kommer i okta naar dagen er inne`() {
        val h = Historikk().svar(gange, Utfall.GALT)
        fun typer(historikk: Historikk, den: LocalDate, froe: Int) = dagensOkt(historikk, den, Random(froe)).oppgaver.map { it.oppgavetype }
        for (froe in 1..50) {
            // Gangetabellen var sist, så uten repetisjon er det de to andres tur.
            assertTrue(gange !in typer(h, dag, froe))
            assertEquals(1, typer(h, dag.plusDays(1), froe).count { it == gange })
        }
        // En type over elevens nivå venter til eleven er der.
        val vanskelig = Historikk().svar(deling, Utfall.GALT)
        assertTrue(deling !in typer(vanskelig, dag.plusDays(1), 1))
        assertTrue(deling in typer(vanskelig.medValgtNivaa(Kategori.HODEREGNING, Nivaa.TO, dag), dag.plusDays(1), 1))
        assertTrue(deling in typer(vanskelig.medValgtNivaa(Kategori.HODEREGNING, Nivaa.TRE, dag), dag.plusDays(1), 1))
    }

    @Test
    fun `alle typene paa et nivaa kommer etter tur`() {
        var h = Historikk().medValgtNivaa(Kategori.MATTE, Nivaa.TO, dag)
        val sett = mutableSetOf<Oppgavetype>()
        repeat(5) { nr ->
            for (o in dagensOkt(h, dag, Random(nr)).oppgaver) { sett += o.oppgavetype; h += Hendelse.Svar(dag, o.oppgavetype, Utfall.RIKTIG_MED_HJELP) }
        }
        assertTrue(sett.containsAll(Oppgavetype.typer(Kategori.MATTE, Nivaa.TO)))
    }

    /** Spiller én økt hver dag. [kan] sier om eleven klarer oppgaven. */
    private fun spill(dager: Int, froe: Int, kan: (Oppgavetype, Random) -> Boolean): Historikk {
        val random = Random(froe)
        var h = Historikk()
        repeat(dager) { nr ->
            val den = dag.plusDays(nr.toLong())
            h = h.medNyeNivaaer(den)
            for (o in dagensOkt(h, den, random).oppgaver) h += Hendelse.Svar(den, o.oppgavetype, if (kan(o.oppgavetype, random)) Utfall.RIKTIG else Utfall.GALT)
            h = h.medNyeNivaaer(den) + Hendelse.Oktferdig(den)
        }
        return h
    }

    @Test
    fun `nivaaet finner eleven etter noen uker`() {
        // Fire av kategoriene er bare med i annenhver økt, så de trenger åtte økter hver.
        val flink = spill(16, 1) { _, _ -> true }
        assertTrue(oktkategorier(false).all { flink.nivaa(it) == Nivaa.TRE } && flink.repetisjoner().isEmpty())
        val strever = spill(14, 2) { _, _ -> false }
        assertTrue(Kategori.entries.all { strever.nivaa(it) == Nivaa.EN })
        // Klarer alt på nivå 1 og 2, men ikke på nivå 3: går mellom nivå 2 og 3.
        val midt = spill(60, 3) { type, _ -> type.nivaa != Nivaa.TRE }
        for (k in oktkategorier(false)) assertTrue(midt.nivaa(k) != Nivaa.EN, k.navn)
        // Det man lærer seg, går ut av repetisjonen.
        var laert = spill(10, 4) { _, random -> random.nextInt(3) > 0 }
        assertNotNull(laert.repetisjoner().firstOrNull())
        val random = Random(5)
        for (nr in 10L..80L) {
            val den = dag.plusDays(nr)
            for (o in dagensOkt(laert, den, random).oppgaver) laert += Hendelse.Svar(den, o.oppgavetype, Utfall.RIKTIG)
            laert += Hendelse.Oktferdig(den)
        }
        val igjen = laert.repetisjoner().filter { it.type.nivaa <= laert.nivaa(it.type.kategori) }
        assertTrue(igjen.isEmpty(), igjen.toString())
    }
}
