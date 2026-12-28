package no.topplue.oppgaver

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SudokuTest {
    private val antallBrett = mapOf(Sudokustorrelse.FIRE to 10_000, Sudokustorrelse.SEKS to 5_000, Sudokustorrelse.NI to 1_500)

    private fun hvertBrett(del: Int = 1, sjekk: (Sudokubrett, Random) -> Unit) =
        antallBrett.flatMap { (s, antall) -> List(antall / del) { s to it } }.parallelStream().forEach { (s, fro) ->
            val random = Random(fro)
            val brett = Sudokubrett.nytt(s, random)
            try {
                sjekk(brett, random)
            } catch (e: Throwable) {
                throw AssertionError("$s, frø $fro: ${e.message}", e)
            }
        }

    // En egen løser som ikke deler noe med appen. Den prøver seg fram og teller løsninger.

    private fun naboer(s: Sudokustorrelse, rute: Int): Set<Int> {
        val (rad, kolonne) = rute / s.side to rute % s.side
        val (oeverst, venstre) = rad - rad % s.bokshoyde to kolonne - kolonne % s.boksbredde
        return buildSet {
            for (i in 0 until s.side) { add(rad * s.side + i); add(i * s.side + kolonne) }
            for (r in oeverst until oeverst + s.bokshoyde) for (k in venstre until venstre + s.boksbredde) add(r * s.side + k)
            remove(rute)
        }
    }

    private val alleNaboer = Sudokustorrelse.entries.associateWith { s -> List(s.ruter) { naboer(s, it) } }

    private fun losninger(s: Sudokustorrelse, tall: IntArray, maks: Int): Int {
        fun kanStaa(rute: Int) = (1..s.side).filter { t -> alleNaboer.getValue(s)[rute].none { tall[it] == t } }
        val rute = tall.indices.filter { tall[it] == 0 }.minByOrNull { kanStaa(it).size } ?: return 1
        var antall = 0
        for (t in kanStaa(rute)) {
            tall[rute] = t
            antall += losninger(s, tall, maks - antall)
            tall[rute] = 0
            if (antall >= maks) break
        }
        return antall
    }

    @Test
    fun `hvert brett har noeyaktig en loesning og riktig antall tall`() = hvertBrett { brett, _ ->
        val s = brett.storrelse
        assertEquals(s.gitte, brett.gitt.count { it > 0 })
        for (rute in 0 until s.ruter) {
            assertTrue(brett.losning[rute] in 1..s.side)
            assertTrue(alleNaboer.getValue(s)[rute].none { brett.losning[it] == brett.losning[rute] }, "løsningen bryter reglene")
            assertTrue(brett.gitt[rute] == 0 || brett.gitt[rute] == brett.losning[rute])
        }
        assertEquals(1, losninger(s, brett.gitt.toIntArray(), 2))
    }

    @Test
    fun `brettene er forskjellige`() {
        for (s in Sudokustorrelse.entries) {
            val brett = (0 until 200).map { Sudokubrett.nytt(s, Random(it)) }
            assertTrue(brett.toSet().size > 195, "$s: ${brett.toSet().size}")
        }
    }

    @Test
    fun `hintene loeser hele brettet, og hvert hint er sant`() = hvertBrett(del = 3) { brett, _ ->
        val s = brett.storrelse
        var spill = Sudokuspill(brett)
        while (spill.tomme > 0) {
            val steg = assertNotNull(nesteSteg(s, spill.tall), "står fast")
            assertEquals(0, spill.tall[steg.rute])
            assertEquals(brett.losning[steg.rute], steg.tall)
            sjekkHint(s, spill.tall, steg)
            spill = spill.velg(steg.rute).tast(steg.tall)
        }
        assertEquals(Sudokusjekk.Riktig, spill.sjekk().sjekk)
    }

    private fun sjekkHint(s: Sudokustorrelse, tall: List<Int>, steg: Sudokusteg) {
        val (foerste, andre, tredje) = steg.hint
        val t = steg.tall
        steg.hint.forEach { sjekkTegn(it.tekst) }
        assertTrue(foerste.tekst.endsWith("?"), foerste.tekst)
        assertTrue(tredje.tekst.endsWith("Skriv $t i ${s.plass(steg.rute)}."), tredje.tekst)
        assertEquals(steg.rute, tredje.rute)
        assertTrue(foerste.grunner.isEmpty() && foerste.kryss.isEmpty() && andre.kryss.isEmpty(), "viser for mye for tidlig")
        assertTrue(tredje.kryss.all { tall[it] == 0 && it != steg.rute })
        val nabotall = alleNaboer.getValue(s)[steg.rute].map { tall[it] }.toSet()
        when {
            "tom rute" in foerste.tekst -> {
                // Resten av området er fylt, og hint 2 nevner alle de andre tallene.
                assertEquals(setOf(steg.rute), foerste.omraade.filter { tall[it] == 0 }.toSet())
                assertEquals((1..s.side).toSet() - t, andre.grunner.map { tall[it] }.toSet())
                assertTrue(andre.tekst.contains(ramseOpp(((1..s.side) - t))), andre.tekst)
                assertNull(andre.rute)
            }
            foerste.tekst.startsWith("Hvor") -> {
                // Ruta skal eleven finne selv, og alle de andre tomme rutene i området må være sperret av tallet.
                assertNull(foerste.rute ?: andre.rute)
                assertTrue(t !in nabotall && foerste.omraade.none { tall[it] == t })
                assertEquals(foerste.omraade.filter { tall[it] == 0 }.toSet() - steg.rute, tredje.kryss)
                assertTrue(andre.grunner.all { tall[it] == t } && andre.grunner.isNotEmpty())
                assertTrue(tredje.kryss.all { rute -> alleNaboer.getValue(s)[rute].any { it in andre.grunner } }, "et kryss mangler grunn")
                // Områdene som er nevnt i teksten, har tallet, og de dekker alle kryssene.
                val nevnt = s.omraader.filter { Regex("(i |, | og )${it.navn}(?=[.,]| og )").containsMatchIn(andre.tekst.substringAfter("allerede")) }
                assertTrue(nevnt.isNotEmpty() && nevnt.all { o -> o.ruter.any { tall[it] == t } }, andre.tekst)
                assertTrue(tredje.kryss.all { rute -> nevnt.any { rute in it.ruter } }, andre.tekst)
            }
            else -> {
                assertEquals((1..s.side).toSet() - t, andre.grunner.map { tall[it] }.toSet() - 0)
                assertTrue(andre.grunner.all { it in alleNaboer.getValue(s)[steg.rute] })
                val nevnt = Regex("har ([\\d, og]+)\\.").findAll(andre.tekst).flatMap { m -> Regex("\\d").findAll(m.value) }.map { it.value.toInt() }.toSet()
                assertEquals((1..s.side).toSet() - t, nevnt, andre.tekst)
            }
        }
    }

    @Test
    fun `alle tre teknikkene er i bruk`() {
        val starter = (0 until 300).flatMap { fro ->
            val brett = Sudokubrett.nytt(Sudokustorrelse.NI, Random(fro))
            val tall = brett.gitt.toMutableList()
            generateSequence { nesteSteg(brett.storrelse, tall)?.also { tall[it.rute] = it.tall } }.map { it.hint[0].tekst.substringBefore(" ") }.toList()
        }.toSet()
        assertTrue("Hvor" in starter && "Hvilke" in starter && starter.any { it in setOf("Rad", "Kolonne", "Boksen") }, "$starter")
    }

    @Test
    fun `antall gale tall skrives med bokstaver til og med tolv`() {
        val brett = Sudokubrett.nytt(Sudokustorrelse.NI, Random(3))
        val tomme = brett.gitt.indices.filter { brett.gitt[it] == 0 }
        for ((antall, tekst) in listOf(2 to "To", 11 to "Elleve", 12 to "Tolv", 13 to "13")) {
            val spill = tomme.take(antall).fold(Sudokuspill(brett)) { sp, rute -> sp.velg(rute).tast(brett.losning[rute] % 9 + 1) }
            assertTrue(assertIs<Sudokusjekk.Galt>(spill.sjekk().sjekk).forklaring.startsWith("$tekst tall er gale."))
        }
    }

    @Test
    fun `gale tall faar en sann forklaring, og hintet handler om feilen`() = hvertBrett(del = 5) { brett, random ->
        val s = brett.storrelse
        val tomme = brett.gitt.indices.filter { brett.gitt[it] == 0 }.shuffled(random)
        var spill = Sudokuspill(brett)
        // Halvparten av rutene fylles, og én til tre av dem blir gale.
        val gale = tomme.take(random.nextInt(1, 4)).toSet()
        for (rute in tomme.take(maxOf(gale.size, tomme.size / 2))) {
            val t = if (rute in gale) ((1..s.side) - brett.losning[rute]).random(random) else brett.losning[rute]
            spill = spill.velg(rute).tast(t)
            assertNull(spill.sjekk, "sier fra før eleven har bedt om det")
        }
        val galt = assertIs<Sudokusjekk.Galt>(spill.sjekk().sjekk)
        assertEquals(gale, galt.ruter)
        assertTrue(galt.forklaring.startsWith(listOf("Ett tall er galt.", "To tall er gale.", "Tre tall er gale.")[gale.size - 1]))
        val hint = generateSequence(spill.visHint()) { it.visHint() }.take(ANTALL_HINT).map { assertNotNull(it.hint) }.toList()
        assertTrue(hint[0].rute in gale && hint[0].tekst.endsWith("?"))
        assertTrue(hint[2].tekst.startsWith("Slett ${spill.tall[hint[2].rute!!]} "))
        for (tekst in hint.map { it.tekst } + galt.forklaring) sjekkTegn(tekst)
        val brudd = gale.filter { rute -> alleNaboer.getValue(s)[rute].any { spill.tall[it] == spill.tall[rute] } }
        for (tekst in listOf(galt.forklaring, hint[1].tekst)) {
            val treff = Regex("Det står flere enn én (\\d) i (.+)\\.$").find(tekst)
            assertEquals(brudd.isNotEmpty(), treff != null, tekst)
            if (treff == null) {
                assertTrue("bryter ingen regel" in tekst, tekst)
            } else {
                val omraade = s.omraader.single { it.navn == treff.groupValues[2] }
                assertTrue(omraade.ruter.count { spill.tall[it] == treff.groupValues[1].toInt() } > 1, tekst)
            }
        }
    }

    @Test
    fun `et galt tall gjoer brettet umulig, slik vi sier`() = hvertBrett(del = 20) { brett, random ->
        val rute = brett.gitt.indices.filter { brett.gitt[it] == 0 }.random(random)
        val galt = ((1..brett.storrelse.side) - brett.losning[rute]).filter { t -> alleNaboer.getValue(brett.storrelse)[rute].none { brett.gitt[it] == t } }
        for (t in galt) assertEquals(0, losninger(brett.storrelse, brett.gitt.toIntArray().also { it[rute] = t }, 1))
    }

    // Slik oppfører spillet seg

    private val brett = Sudokubrett.nytt(Sudokustorrelse.FIRE, Random(1))
    private val gitt = brett.gitt.indexOfFirst { it > 0 }
    private val a = brett.gitt.indexOf(0)
    private val b = brett.gitt.lastIndexOf(0)
    private fun galtTall(rute: Int) = (1..4).first { it != brett.losning[rute] }

    @Test
    fun `tallene som er gitt, kan ikke endres`() {
        val spill = Sudokuspill(brett).velg(gitt)
        assertEquals(spill, spill.tast(galtTall(gitt)))
        assertEquals(spill, spill.slett())
        assertEquals(Sudokuspill(brett), Sudokuspill(brett).tast(1), "uten valgt rute skjer det ingenting")
    }

    @Test
    fun `notater kommer og gaar, og er der igjen naar tallet slettes`() {
        val notert = Sudokuspill(brett).velg(a).velgNotat(true).tast(1).tast(3).tast(4).tast(3)
        assertEquals(setOf(1, 4), notert.notater[a])
        assertEquals(0, notert.tall[a])
        val skrevet = notert.velgNotat(false).tast(2)
        assertEquals(2, skrevet.tall[a])
        assertEquals(skrevet, skrevet.velgNotat(true).tast(1).velgNotat(false), "notater kan ikke skrives over et tall")
        assertEquals(setOf(1, 4), skrevet.slett().notater[a])
        assertEquals(emptySet(), skrevet.slett().slett().notater[a])
    }

    @Test
    fun `sjekk svaret sier fra om det er uferdig, galt eller riktig`() {
        val tomt = Sudokuspill(brett)
        assertEquals(tomt, tomt.sjekk(), "ingenting å sjekke")
        val riktig = tomt.velg(a).tast(brett.losning[a])
        assertEquals(Sudokusjekk.Uferdig(9), riktig.sjekk().sjekk)
        val galt = riktig.velg(b).tast(galtTall(b)).sjekk()
        assertEquals(setOf(b), assertIs<Sudokusjekk.Galt>(galt.sjekk).ruter)
        assertNull(galt.slett().sjekk, "merket forsvinner når tallet endres")
        assertNull(riktig.sjekk().velg(b).tast(brett.losning[b]).sjekk)
        val ferdig = brett.losning.indices.fold(tomt) { s, rute -> s.velg(rute).tast(brett.losning[rute]) }
        assertTrue(!ferdig.ferdig, "eleven må trykke selv")
        assertTrue(ferdig.sjekk().ferdig)
        assertEquals(ferdig.sjekk(), ferdig.sjekk().velg(a).slett().visHint())
    }

    @Test
    fun `hint kommer ett om gangen og forsvinner naar eleven skriver et tall`() {
        val start = Sudokuspill(brett)
        assertNull(start.hint)
        val tre = start.visHint().visHint().visHint()
        assertEquals(3 to 3, tre.antallHint to tre.brukteHint)
        assertEquals(tre, tre.visHint())
        val steg = nesteSteg(brett.storrelse, brett.gitt)!!
        assertEquals(steg.hint[2], tre.hint)
        assertNotNull(tre.velg(a).velgNotat(true).tast(1).hint, "notater fjerner ikke hintet")
        val skrevet = tre.velg(steg.rute).tast(steg.tall)
        assertNull(skrevet.hint)
        assertEquals(1 to 4, skrevet.visHint().let { it.antallHint to it.brukteHint })
        assertNotEquals(steg.hint[0], skrevet.visHint().hint)
        val fullt = brett.losning.indices.fold(start) { s, rute -> s.velg(rute).tast(brett.losning[rute]) }
        assertEquals("Alle rutene er fylt. Trykk på «Sjekk svaret».", fullt.visHint().visHint().hint?.tekst)
        assertEquals(0, fullt.visHint().brukteHint)
    }

    @Test
    fun `brettet kan lagres og hentes`() {
        for (s in Sudokustorrelse.entries) {
            val nytt = Sudokuspill(Sudokubrett.nytt(s, Random(4)))
            val tom = nytt.tall.indexOf(0)
            val spill = nytt.velg(tom).velgNotat(true).tast(2).tast(4).velgNotat(false).visHint().tast(3).slett()
            val lest = assertNotNull(Sudokuspill.fraTekst(spill.tilTekst()))
            assertEquals(spill.copy(valgt = null), lest)
            assertEquals(1, lest.brukteHint)
        }
        val tekst = Sudokuspill(brett).velg(a).tast(1).tilTekst()
        assertNotNull(Sudokuspill.fraTekst(tekst))
        val deler = tekst.split(";")
        val odelagt = listOf("", "x", tekst.drop(1), tekst.dropLast(2), "$tekst;1", tekst.replace("FIRE", "NI"), tekst.replace("FIRE", "TI")) +
            deler.indices.map { nr -> deler.mapIndexed { i, d -> if (i == nr) d.replace(Regex("^."), "9") + "7" else d }.joinToString(";") }.dropLast(1)
        for (t in odelagt) assertNull(Sudokuspill.fraTekst(t), t)
    }

    @Test
    fun `boksene har navn etter hvor de ligger`() {
        fun navn(s: Sudokustorrelse) = s.omraader.filter { it.type == Omraadetype.BOKS }.map { it.navn.removePrefix("boksen ") }
        assertEquals(listOf("øverst til venstre", "øverst til høyre", "nederst til venstre", "nederst til høyre"), navn(Sudokustorrelse.FIRE))
        assertEquals(listOf("øverst til venstre", "øverst til høyre", "i midten til venstre", "i midten til høyre", "nederst til venstre", "nederst til høyre"), navn(Sudokustorrelse.SEKS))
        assertEquals(
            listOf("øverst til venstre", "øverst i midten", "øverst til høyre", "i midten til venstre", "i midten", "i midten til høyre", "nederst til venstre", "nederst i midten", "nederst til høyre"),
            navn(Sudokustorrelse.NI),
        )
        assertEquals(listOf(3, 4, 5, 9, 10, 11), Sudokustorrelse.SEKS.omraader[1].ruter)
        for (s in Sudokustorrelse.entries) for (rute in 0 until s.ruter) {
            assertEquals(alleNaboer.getValue(s)[rute] + rute, (0 until s.ruter).filter { s.deler(rute, it) }.toSet())
        }
    }

    @Test
    fun `et nytt brett er klart paa et oeyeblikk`() {
        repeat(200) { Sudokubrett.nytt(Sudokustorrelse.NI, Random(it)) }
        val tider = (0 until 200).map { fro -> kotlin.time.measureTime { Sudokubrett.nytt(Sudokustorrelse.NI, Random(fro)) }.inWholeMicroseconds }
        println("9×9 i mikrosekunder: median ${tider.sorted()[100]}, lengst ${tider.max()}")
        assertTrue(tider.sorted()[100] < 20_000)
    }
}
