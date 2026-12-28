package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SkriftligArkTest {
    /** Alle tosifrede par, og mange tilfeldige med tre og fire sifre. */
    private fun par(sjekk: (Int, Int) -> Unit) {
        val random = Random(7)
        val tosifret = (10..99).flatMap { a -> (10..99).map { a to it } }
        val store = List(12_000) { if (it % 2 == 0) random.nextInt(100, 1000) to random.nextInt(100, 1000) else random.nextInt(1000, 10_000) to random.nextInt(1000, 10_000) }
        (tosifret + store).parallelStream().forEach { (a, b) -> medStykke("$a og $b") { sjekk(a, b) } }
    }

    private fun medStykke(stykke: String, sjekk: () -> Unit) = try {
        sjekk()
    } catch (e: Throwable) {
        throw AssertionError("$stykke. ${e.message}", e)
    }

    private fun hverPluss(sjekk: (Int, Int) -> Unit) = par(sjekk)

    private fun hverMinus(sjekk: (Int, Int) -> Unit) = par { a, b -> if (a > b && "${a - b}".length == "$a".length) sjekk(a, b) }

    /** Alle faktorene appen kan lage, og noen flere. */
    private fun hverGange(sjekk: (Int, Int) -> Unit) = (10..299).toList().parallelStream().forEach { a ->
        for (b in 11..99) if (b % 10 != 0 && b < a) medStykke("$a · $b") { sjekk(a, b) }
    }

    private fun Arkutregning.riktig(fasit: Int): Arkutregning {
        assertNull(feil?.forklaring)
        assertEquals("$fasit", svar)
        return this
    }

    /** Fyller i tillegg ut menten på de stegene man kan hoppe over. */
    private fun Arkutregning.medAlleMenter() = ark.steg.filter { it.valgfri && kanSkriveI(it.ruter[0]) && it.ruter[0] in ark.smaa }
        .fold(this) { u, s -> u.skriv(s.ruter[0], "${s.svar}") }

    @Test
    fun `utfylte ark er riktige`() {
        hverPluss { a, b ->
            val u = Arkutregning(plussark(a, b)).fyllUt().riktig(a + b)
            assertEquals(listOf("$a", "+$b", "=${a + b}"), (1..3).map(u::tekst))
            assertEquals("$a".indices.map { 2 + it }, u.rad(1).keys.map { it.kolonne })
            assertEquals(u.rad(1).keys.map { it.kolonne }, u.rad(2).keys.drop(1).map { it.kolonne })
            u.medAlleMenter().riktig(a + b)
        }
        hverMinus { a, b ->
            val u = Arkutregning(minusark(a, b)).fyllUt().riktig(a - b)
            assertEquals(listOf("$a", "$MINUS$b", "=${a - b}"), (1..3).map(u::tekst))
        }
        hverGange { a, b ->
            val u = Arkutregning(gangeark(a, b)).fyllUt().riktig(a * b)
            assertEquals(listOf("$a·$b", "${b % 10 * a}", "${b / 10 * a}", "=${a * b}"), listOf(1, 3, 4, 5).map(u::tekst))
            // Det andre delsvaret står én plass til venstre for det første.
            val ener = u.ark.kolonner - 1
            assertEquals(listOf(ener, ener, ener - 1, ener), listOf(1, 3, 4, 5).map { u.rad(it).keys.last().kolonne })
            u.medAlleMenter().riktig(a * b)
            u.skriv(Rute(4, ener), "0").riktig(a * b)
        }
    }

    @Test
    fun `hvert steg har sin egen rute, og arket roeper ikke hvor langt svaret er`() {
        hverGange { a, b ->
            val ark = gangeark(a, b)
            val ruter = ark.steg.filter { !it.valgfri }.flatMap { it.ruter }
            assertEquals(ruter.size, ruter.toSet().size)
            assertTrue(ruter.all { it in ark.navn })
            assertTrue(ark.navn.keys.none { it in ark.faste })
            assertEquals(ark.navn.size, ark.navn.values.toSet().size)
            assertEquals("$a".length + 2, ark.svarruter.size)
        }
        hverPluss { a, b -> assertEquals("$a".length + 1, plussark(a, b).svarruter.size) }
        hverMinus { a, b -> assertEquals("$a".length, minusark(a, b).svarruter.size) }
    }

    /**
     * Prøver alle gale tall på alle steg i [ark]. Feilen skal bli funnet i riktig rute, og [erSann] regner etter forklaringen.
     * Like steg går igjen i mange stykker, så hvert av dem prøves bare én gang.
     */
    private fun proevAlleFeil(ark: Ruteark, sett: MutableSet<String>, tvetydig: (Arkutregning) -> Boolean = { false }, erSann: (Steg, Int, String) -> Boolean) {
        val riktig by lazy { Arkutregning(ark).fyllUt() }
        for (steg in ark.steg) {
            val rute = steg.ruter.first()
            if (rute !in ark.navn || steg.valgfri && rute !in ark.smaa) continue
            val sist = steg === ark.steg.lastOrNull { it.ruter.first().rad == rute.rad && rute !in ark.smaa && !it.valgfri }
            if (!sett.add("${steg.sporsmal} ${steg.svar} ${steg.tips} $sist ${steg.valgfri}")) continue
            for (gitt in 0..if (sist && rute.kolonne > 1) 99 else 9) if (gitt != steg.svar) {
                val uten = riktig.copy(skrevet = riktig.skrevet - steg.ruter.toSet())
                val u = uten.skriv(rute.copy(kolonne = rute.kolonne - "$gitt".length + 1), "$gitt")
                if (tvetydig(u)) continue
                val feil = assertNotNull(u.feil, "$gitt i «${steg.sporsmal}» ble ikke funnet")
                assertEquals("$gitt", feil.ruter.joinToString("") { u.skrevet.getValue(it) }, steg.sporsmal)
                assertEquals(rute, feil.ruter.last())
                sjekkTegn(feil.forklaring)
                sjekkLikheter(feil.forklaring)
                assertTrue(erSann(steg, gitt, feil.forklaring), "«${feil.forklaring}» på $gitt i «${steg.sporsmal}»")
            }
        }
    }

    private fun siffer(tall: Int, plass: Int) = "$tall".reversed().getOrNull(plass)?.digitToInt() ?: 0

    private fun opphoeyd(plass: Int) = "1${"0".repeat(plass)}".toInt()

    /** Regner etter en forklaring på en plass der [sum] skal stå, med [mente] fra plassen før. */
    private fun sannForklaring(steg: Steg, gitt: Int, tekst: String, sum: Int, mente: Int, sist: Boolean): Boolean {
        if (!Regex("""(= |bare )$sum\.""").containsMatchIn(tekst)) return false
        if (steg.valgfri || "Hva har du i mente" in steg.sporsmal) return if (sum > 9) "1 i mente, ikke $gitt." in tekst else "ikke noe i mente" in tekst
        val uten = sum - mente
        return when {
            "glemte det du hadde i mente" in tekst -> mente > 0 && gitt == if (sist) uten else uten % 10
            "du la sammen" in tekst -> mente == 0 && gitt == Regex("""la sammen (\d) og (\d)""").find(tekst)!!.destructured.let { (x, y) -> x.toInt() + y.toInt() }
            "som skal i mente" in tekst -> !sist && gitt == sum / 10 && "Det er ${sum % 10} som skal stå her, og ${sum / 10} som" in tekst
            "skal hele" in tekst -> sist && gitt == sum % 10 && sum > 9
            sum > 9 && !sist -> tekst.endsWith("Vi skriver ${sum % 10} og har ${sum / 10} i mente.")
            else -> tekst.endsWith("Vi skriver $sum.")
        }
    }

    @Test
    fun `hver gale sum blir funnet og faar en sann forklaring`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverPluss { a, b ->
            proevAlleFeil(plussark(a, b), sett) { steg, gitt, tekst ->
                val plass = "$a".length + 1 - steg.ruter[0].kolonne - if (steg.ruter[0].rad == 0) 1 else 0
                val mente = (a % opphoeyd(plass) + b % opphoeyd(plass)) / opphoeyd(plass)
                sannForklaring(steg, gitt, tekst, siffer(a, plass) + siffer(b, plass) + mente, mente, plass == "$a".lastIndex)
            }
        }
        assertTrue(sett.size > 300, "bare ${sett.size} steg")
    }

    @Test
    fun `hver gale differanse blir funnet og faar en sann forklaring`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverMinus { a, b ->
            proevAlleFeil(minusark(a, b), sett) { steg, gitt, tekst ->
                val plass = "$a".length - steg.ruter[0].kolonne
                val laant = a % opphoeyd(plass) < b % opphoeyd(plass)
                val igjen = siffer(a, plass) - if (laant) 1 else 0
                val nede = siffer(b, plass)
                val oppe = if (igjen < nede || igjen < 0) igjen + 10 else igjen
                val snudd = Regex("""du regnet (\d) − (\d)\.""").find(tekst)?.destructured?.toList()?.map(String::toInt)
                assertEquals(oppe - nede, steg.svar)
                when {
                    snudd != null -> snudd[0] == nede && snudd[0] - snudd[1] == gitt && snudd[1] in listOf(igjen, siffer(a, plass)) &&
                        ("da må vi veksle" in tekst) == (oppe > 9) && "er det $oppe " in tekst && "$oppe − $nede = ${steg.svar}." in tekst
                    "glemte at du har vekslet" in tekst -> laant && gitt == (steg.svar + 1) % 10 && "er det $oppe " in tekst && "$oppe − $nede = ${steg.svar}." in tekst
                    else -> "$oppe − $nede er ${steg.svar}, ikke $gitt." in tekst && ("Etter vekslingen" in tekst) == (oppe != siffer(a, plass))
                }
            }
        }
        assertTrue(sett.size > 200, "bare ${sett.size} steg")
    }

    @Test
    fun `hvert galt delsvar og hver gale sum i gange faar en sann forklaring`() {
        val sett = ConcurrentHashMap.newKeySet<String>()
        hverGange { a, b ->
            val ark = gangeark(a, b)
            val ener = ark.kolonner - 1
            // Er den første raden lik tierne ganget med 10, kan eleven ha begynt med tierne.
            proevAlleFeil(ark, sett, tvetydig = { it.tekst(3) == "${b / 10 * 10 * a}" }) { steg, gitt, tekst ->
                val (rad, kolonne) = steg.ruter[0]
                if (rad == 3 || rad == 4) {
                    val ganger = if (rad == 3) b % 10 else b / 10
                    val plass = ener - kolonne - (rad - 3)
                    val mente = ganger * (a % opphoeyd(plass)) / opphoeyd(plass)
                    "$ganger · ${siffer(a, plass)} = ${ganger * siffer(a, plass)}" in tekst &&
                        sannForklaring(steg, gitt, tekst, ganger * siffer(a, plass) + mente, mente, plass == "$a".lastIndex)
                } else {
                    val plass = ener - kolonne - if (rad == 2) 1 else 0
                    val (x, y) = b % 10 * a to b / 10 * a * 10
                    val mente = (x % opphoeyd(plass) + y % opphoeyd(plass)) / opphoeyd(plass)
                    sannForklaring(steg, gitt, tekst, siffer(x, plass) + siffer(y, plass) + mente, mente, plass == maxOf("$x".length, "$y".length) - 1)
                }
            }
        }
        assertTrue(sett.size > 1000, "bare ${sett.size} steg")
    }

    @Test
    fun `utfylt ark er likt oppstillingen i loesningen`() = hverOppgave(Kategori.MATTE) { o ->
        assertEquals(o.type in listOf("plussSkriftlig", "minusSkriftlig", "gangeSkriftlig", "deleSkriftlig"), o.ruteark != null)
        val ark = o.ruteark
        if (ark != null && o.type != "deleSkriftlig") {
            val u = Arkutregning(ark).fyllUt()
            assertEquals(regnUt(o.svar), regnUt(u.svar))
            assertEquals(o.sporsmal, ark.stykke)
            assertNull(o.instruks)
            // Streken kommer under de samme radene, og tallene er de samme.
            val rader = (1 until ark.rader).filter { it !in ark.smaarader }.flatMap { listOfNotNull(u.tekst(it), "-".takeIf { _ -> it in u.streker }) }
            assertEquals(o.losning.oppstilling.map { it.replace(Regex("-{3,}"), "-").replace(" ", "") }, rader)
            if (o.type == "gangeSkriftlig") assertTrue(regnUt(o.sporsmal.substringBefore(" ")) > regnUt(o.sporsmal.substringAfterLast(" ")), "det største tallet skal stå først")
        }
    }

    private val pluss = Arkutregning(plussark(478, 356))
    private val minus = Arkutregning(minusark(3024, 1457))
    private val gange = Arkutregning(gangeark(134, 26))

    @Test
    fun `stegene foelger metodeguiden`() {
        assertEquals(
            listOf(
                "Start med enerne. Hva er 8 + 6?" to 4, "Til sammen er det 14 enere. Hva har du i mente?" to 1,
                "Du har 1 i mente. Hva er 1 + 7 + 5?" to 3, "Til sammen er det 13 tiere. Hva har du i mente?" to 1,
                "Du har 1 i mente. Hva er 1 + 4 + 3?" to 8,
            ),
            pluss.ark.steg.filter { !it.valgfri }.map { it.sporsmal to it.svar },
        )
        val m = Arkutregning(minusark(3024, 1457)).ark.steg
        assertEquals(
            listOf(
                "Start med enerne. Kan du trekke 7 fra 4, eller må du veksle?" to 7,
                "Etter vekslingen er det 1 tier her. Kan du trekke 5 fra 1, eller må du veksle?" to 6,
                "Etter vekslingen er det 9 hundrere her. Kan du trekke 4 fra 9, eller må du veksle?" to 5,
                "Etter vekslingen er det 2 tusenere her. Kan du trekke 1 fra 2, eller må du veksle?" to 1,
            ),
            m.map { it.sporsmal to it.svar },
        )
        assertEquals("4 − 7 går ikke, så vi veksler 1 tier til 10 enere. Nå er det 14 enere her. Hvor langt er det fra 7 til 14?", m[0].tips)
        assertEquals(
            "1 − 5 går ikke, og det er ingen hundrere å veksle. Vi veksler først 1 tusener til 10 hundrere, så 1 hundrer til 10 tiere. " +
                "Nå er det 11 tiere her. Hvor langt er det fra 5 til 11?",
            m[1].tips,
        )
        assertEquals(
            listOf(
                "Gang med enerne først. Hva er 6 · 4?" to 4, "Hva er 6 · 3? Legg til 2, som du har i mente." to 0,
                "Hva er 6 · 1? Legg til 2, som du har i mente." to 8,
                "Nå ganger du med tierne, så du begynner under tierne. Hva er 2 · 4?" to 8, "Hva er 2 · 3?" to 6, "Hva er 2 · 1?" to 2,
                "Start med enerne. Hvor mange enere er det til sammen?" to 4, "Hva er 0 + 8?" to 8,
                "Hva er 8 + 6?" to 4, "Til sammen er det 14 hundrere. Hva har du i mente?" to 1, "Du har 1 i mente. Hva er 1 + 2?" to 3,
            ),
            gange.ark.steg.filter { !it.valgfri }.map { it.sporsmal to it.svar },
        )
    }

    @Test
    fun `forklarer de typiske feilene`() {
        fun Arkutregning.forklaring(vararg skrevet: Pair<Rute, String>) = skrevet.fold(fyllUt()) { u, (rute, tall) -> u.skriv(rute, tall) }.feil!!.forklaring
        assertEquals("Det ser ut som du glemte det du hadde i mente. 1 + 7 + 5 = 13. Vi skriver 3 og har 1 i mente.", pluss.forklaring(Rute(3, 3) to "2"))
        assertEquals("8 + 6 = 14. Det er 4 som skal stå her, og 1 som skal i mente.", pluss.forklaring(Rute(3, 4) to "1"))
        assertEquals("8 + 6 = 14. Da er det 1 i mente, ikke 4.", pluss.forklaring(Rute(0, 3) to "4"))
        val m = Arkutregning(minusark(3024, 1457))
        assertEquals("Det ser ut som du regnet 7 − 4. Men det er 7 som skal trekkes fra 4, og da må vi veksle. Etter vekslingen er det 14 enere her, og 14 − 7 = 7.", m.forklaring(Rute(3, 4) to "3"))
        assertEquals("Det ser ut som du glemte at du har vekslet. Etter vekslingen er det 9 hundrere her, og 9 − 4 = 5.", m.forklaring(Rute(3, 2) to "6"))
        assertEquals("Etter vekslingen er det 11 tiere her. 11 − 5 er 6, ikke 8. Du kan sjekke med pluss: 5 + 6 = 11.", m.forklaring(Rute(3, 3) to "8"))
        assertEquals("Det ser ut som du glemte det du hadde i mente. 6 · 3 = 18, og 18 + 2 = 20. Vi skriver 0 og har 2 i mente.", gange.forklaring(Rute(3, 4) to "8"))
        assertEquals("Det ser ut som du la sammen 2 og 3. Her skal du gange: 2 · 3 = 6. Vi skriver 6.", gange.forklaring(Rute(4, 3) to "5"))
    }

    @Test
    fun `ser at den andre raden i gange ikke er flyttet`() {
        val foerste = gange.fyllUt(gange.ark.steg.take(3))
        val glemt = foerste.skriv(Rute(4, 3), "268")
        assertEquals("Det ser ut som du glemte å flytte den andre raden én plass til venstre. Vi ganger med 2 tiere, så raden skal begynne under tierne.", glemt.feil!!.forklaring)
        assertEquals((3..5).map { Rute(4, it) }, glemt.feil!!.ruter)
        assertEquals("Hvor skal den andre raden begynne?", glemt.visHint().hintsteg!!.sporsmal)
        // 5 · 134 = 670 slutter på 0, og 6700 har en riktig 0 under enerne.
        val femti = Arkutregning(gangeark(134, 52)).let { it.fyllUt(it.ark.steg.take(3)) }
        assertContains(femti.skriv(Rute(4, 3), "670").feil!!.forklaring, "glemte å flytte")
        assertNull(femti.skriv(Rute(4, 2), "6700").feil)
        assertNull(femti.skriv(Rute(4, 2), "670").feil)
        assertEquals("Vi ganger med 2 tiere, så raden skal begynne under tierne. Under enerne kan det være tomt eller stå 0.", foerste.skriv(Rute(4, 5), "7").feil!!.forklaring)
    }

    @Test
    fun `gjetter ikke naar oppsettet i gange er uvanlig`() {
        val uvanlige = listOf(
            // Eleven begynner med tierne. Det er like riktig.
            gange.skriv(Rute(3, 2), "268").skriv(Rute(4, 3), "804"),
            gange.skriv(Rute(3, 2), "2680").skriv(Rute(4, 3), "804"),
            // Raden står for langt til venstre, eller har hull.
            gange.skriv(Rute(3, 2), "804"),
            gange.skriv(Rute(3, 3), "8").skriv(Rute(3, 5), "4"),
            // Bare svaret.
            gange.skriv(Rute(5, 2), "3485"),
            // Menten over regnestykket brukes om igjen.
            gange.fyllUt().skriv(Rute(0, 0), "7"),
        )
        for (u in uvanlige) assertNull(u.feil?.forklaring, "${u.skrevet}")
        // Det som er skrevet over i minus, er bare en huskelapp.
        assertNull(minus.fyllUt().skriv(Rute(0, 4), "12").skriv(Rute(0, 3), "9").trykk(Rute(1, 2)).feil)
    }

    @Test
    fun `hint gjelder neste steg, ogsaa mente`() {
        assertEquals("Start med enerne. Hva er 8 + 6?", pluss.visHint().hintsteg!!.sporsmal)
        val mente = pluss.tast('4').visHint()
        assertEquals("Til sammen er det 14 enere. Hva har du i mente?", mente.hintsteg!!.sporsmal)
        assertEquals(Rute(0, 3), mente.markor)
        // Når menten er skrevet, går markøren til tierne, og hintet er borte.
        assertEquals(Rute(3, 3), mente.tast('1').markor)
        assertNull(mente.tast('1').hintsteg)
        // Uten å skrive menten går hintene videre når tierne er skrevet.
        assertEquals("Til sammen er det 13 tiere. Hva har du i mente?", pluss.tast('4').tast('3').visHint().hintsteg!!.sporsmal)
        // Et galt siffer kommer først, og steg som kan hoppes over, blir hoppet over.
        assertEquals("Start med enerne. Hva er 8 + 6?", pluss.tast('5').tast('3').visHint().hintsteg!!.sporsmal)
        val uten = Arkutregning(plussark(123, 245)).tast('8')
        assertEquals("Hva er 2 + 4?", uten.visHint().hintsteg!!.sporsmal)
        // Et svar med to sifre til slutt er ett steg.
        val sist = Arkutregning(plussark(78, 56)).tast('4').visHint().tast('1').visHint()
        assertNotNull(sist.tast('3').hintsteg)
        assertNull(sist.tast('3').tast('1').hintsteg)
        assertEquals("134", sist.tast('3').tast('1').svar)
        for (u in listOf(pluss, minus, gange)) assertNull(u.fyllUt().visHint().hintsteg)
    }

    @Test
    fun `man skriver mot venstre og kan slette, stryke og bruke smaa ruter`() {
        val u = pluss.tast('4').tast('3')
        assertEquals("34", u.svar)
        assertEquals(Rute(3, 2), u.markor)
        assertEquals("4", u.slett().svar)
        assertEquals("", u.slett().slett().slett().svar)
        // Enerne mangler, så svaret er ikke ferdig.
        assertEquals(Vurdering.Ufullstendig, finn(Kategori.MATTE, Nivaa.EN) { it.type == "plussSkriftlig" }.vurder(pluss.skriv(Rute(3, 2), "83").svar))

        // Markøren går tilbake dit eleven var. 10 til 19 får plass i ei lita rute i minus.
        val ti = minus.trykk(Rute(0, 4)).tast('1')
        assertEquals(Rute(0, 4), ti.markor)
        assertEquals("12", ti.tast('2').skrevet[Rute(0, 4)])
        assertEquals(Rute(3, 4), ti.tast('2').markor)
        assertEquals("", ti.tast('2').svar)
        assertEquals("1", ti.tast('2').trykk(Rute(0, 4)).slett().skrevet[Rute(0, 4)])
        assertEquals("9", ti.trykk(Rute(0, 3)).tast('9').skrevet[Rute(0, 3)])
        assertEquals(Rute(3, 4), ti.trykk(Rute(0, 3)).tast('9').markor)
        assertEquals("3", pluss.trykk(Rute(0, 3)).tast('1').trykk(Rute(0, 3)).tast('3').skrevet[Rute(0, 3)])

        // Et trykk stryker et siffer øverst, og et trykk til angrer. Det flytter ikke markøren.
        val strok = minus.trykk(Rute(1, 2))
        assertEquals(setOf(Rute(1, 2)), strok.strok)
        assertEquals(minus.markor, strok.markor)
        assertEquals(minus, strok.trykk(Rute(1, 2)))
        for (fast in listOf(Rute(2, 2), Rute(1, 0), Rute(3, 0))) assertEquals(minus, minus.trykk(fast))
        assertEquals(pluss, pluss.trykk(Rute(1, 2)))
        assertFalse(strok.harMellomregning)
    }
}
