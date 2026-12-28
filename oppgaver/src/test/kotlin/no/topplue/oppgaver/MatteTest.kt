package no.topplue.oppgaver

import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class MatteTest {
    private fun hver(vararg typer: String, sjekk: (Oppgave) -> Unit) {
        val antall = AtomicInteger()
        hverOppgave(Kategori.MATTE) { if (it.type in typer) { antall.incrementAndGet(); sjekk(it) } }
        assertTrue(antall.get() > 1000, "bare $antall oppgaver av ${typer.toList()}")
    }

    private fun svar(o: Oppgave) = regnUt(o.svar)

    @Test
    fun `rene regnestykker har riktig svar`() = hver(
        "negativeTall", "regnerekkefolge", "brokLikNevner", "brokUlikNevner", "brokGange", "brokDele", "potens", "kvadratrot",
        "plussSkriftlig", "minusSkriftlig", "gangeSkriftlig", "deleSkriftlig",
    ) { o ->
        assertEquals(regnUt(o.sporsmal), svar(o))
        // Den siste linja i hver løsning skal gi svaret slik eleven ser det.
        for (l in o.losninger()) assertEquals(o.svar, l.linjer.last().regning.substringAfter(" = "), l.navn)
    }

    @Test
    fun `broeksvar er forkortet`() = hver("brokLikNevner", "brokUlikNevner", "brokGange", "brokDele") { o ->
        val v = svar(o)
        assertEquals(if (v.n == 1.toBigInteger()) "${v.t}" else "${v.t}/${v.n}", o.svar)
    }

    @Test
    fun `likninger har svaret som eneste loesning`() = hver("likningEnSide", "likningBeggeSider", "likningMedBrok") { o ->
        val (v, h) = o.sporsmal.split(" = ")
        assertEquals(regnUt(v, svar(o)), regnUt(h, svar(o)))
        assertNotEquals(regnUt(v, svar(o) + verdi(1)), regnUt(h, svar(o) + verdi(1)))
        for (l in o.losninger()) assertEquals("x = ${o.svar}", l.linjer.last().regning)
    }

    private val proever = (-40..40).map { verdi(it, 2) }

    private fun stemmer(ulikhet: String, x: Verdi): Boolean {
        val tegn = if ('<' in ulikhet) " < " else " > "
        val (v, h) = ulikhet.split(tegn).map { regnUt(it, x) }
        return if (tegn == " < ") v < h else v > h
    }

    @Test
    fun `hver linje i en ulikhet har samme loesning som oppgaven`() = hver("ulikhet") { o ->
        val fasit = proever.map { stemmer(o.sporsmal, it) }
        assertTrue(true in fasit && false in fasit)
        for (linje in o.losning.linjer) assertEquals(fasit, proever.map { stemmer(linje.regning, it) }, linje.regning)
        for (a in o.kjenteFeil.map { it.svar } + o.svar) assertEquals(a == o.svar, fasit == proever.map { stemmer(a, it) }, a)
        assertTrue(stemmer(o.sjekk!!.regning, verdi(0)), o.sjekk!!.regning)
        assertContains(o.losning.linjer.last().regning, o.svar)
    }

    @Test
    fun `potensregler og primtall har bare ett riktig valg`() = hver("potensregel", "primtall") { o ->
        val valg = (o.form as Svarform.Valg).alternativer
        val riktige = when {
            o.type == "potensregel" -> valg.filter { regnUt(it) == regnUt(o.sporsmal) }
            o.sporsmal.startsWith("Hvilket") -> valg.filter { it.toBigInteger().isProbablePrime(50) }
            else -> {
                val tall = Regex("""\d+""").find(o.sporsmal)!!.value
                valg.filter { v -> regnUt(v) == regnUt(tall) && v.split(" · ").all { it.toBigInteger().isProbablePrime(50) } }
            }
        }
        assertEquals(listOf(o.svar), riktige)
    }

    @Test
    fun `prosentoppgaver har riktig svar`() = hver("prosentAvTall", "avslag", "gammelPris") { o ->
        val tall = Regex("""\d+""").findAll(o.sporsmal.replace("\u00A0", "")).map { verdi(it.value.toInt()) }.toList()
        val hundre = verdi(100)
        val fasit = when (o.type) {
            "prosentAvTall" -> tall[0] * tall[1] / hundre
            "avslag" -> tall[0] * (hundre - tall[1]) / hundre
            else -> tall[0] * hundre / (hundre - tall[1])
        }
        assertEquals(fasit, svar(o))
        for (l in o.losninger()) assertEquals(fasit, regnUt(l.linjer.last().regning.substringAfter(" = ")), l.navn)
    }

    @Test
    fun `oppstillingen har riktige tall paa riktig plass`() {
        hver("plussSkriftlig", "minusSkriftlig") { o ->
            val r = o.losning.oppstilling
            assertEquals(1, r.map { it.length }.toSet().size, "ulik bredde: $r")
            assertEquals(o.sporsmal, "${r[0].trim()} ${r[1].first()} ${r[1].drop(1).trim()}")
            assertEquals(o.svar, r[3].drop(1).trim())
        }
        hver("gangeSkriftlig") { o ->
            val r = o.losning.oppstilling
            // Leser den andre raden med plassen den står på: én plass til venstre er ganger 10.
            val rad2 = r[3].trim() + "0".repeat(r[2].length - r[3].length)
            assertEquals(regnUt(o.svar), regnUt(r[2].trim()) + regnUt(rad2))
            assertEquals(regnUt(o.svar), regnUt(r[5].drop(1).trim()))
        }
        hver("deleSkriftlig") { o ->
            val r = o.losning.oppstilling
            assertEquals("${o.sporsmal} = ${o.svar}", r[0])
            // Produktene med plassen de står på skal til sammen være tallet vi deler.
            val lengde = o.sporsmal.substringBefore(" ").length
            val produkter = r.drop(1).filterIndexed { nr, _ -> nr % 3 == 0 }
            val sum = produkter.fold(verdi(0)) { s, p -> s + regnUt(p.trim() + "0".repeat(lengde - p.length)) }
            assertEquals(regnUt(o.sporsmal.substringBefore(" ")), sum, r.joinToString("\n"))
        }
    }

    private fun matte(nivaa: Nivaa, sporsmal: String) = finn(Kategori.MATTE, nivaa) { it.sporsmal == sporsmal }

    @Test
    fun `kjenner igjen feilene i metodeguiden`() {
        assertContains(matte(Nivaa.EN, "2 + 3 · 4").forklaringPaa("20"), "fra venstre")
        assertContains(matte(Nivaa.TO, "1/4 + 1/6").forklaringPaa("2/10"), "la sammen nevnerne også")
        assertContains(matte(Nivaa.TO, "3/4 : 1/8").forklaringPaa("3/32"), "uten å snu")
        assertContains(matte(Nivaa.TO, "4³").forklaringPaa("12"), "regnet 4 · 3")
        assertContains(matte(Nivaa.TO, "√36").forklaringPaa("18"), "delte på 2")
        assertContains(matte(Nivaa.TO, "√(9 + 16)").forklaringPaa("7"), "summen først")
        assertContains(matte(Nivaa.TO, "3x + 6 = 21").forklaringPaa("9"), "la til 6 på høyre side")
        assertContains(matte(Nivaa.TRE, "5 − 2x < 11").forklaringPaa("x < −3"), "glemte å snu tegnet")
        assertContains(matte(Nivaa.EN, "5 − (−3)").forklaringPaa("2"), "negativt tall")
    }

    @Test
    fun `prosent regnes i hodet foerst`() {
        val prosent = matte(Nivaa.EN, "15 % av 120")
        assertEquals(listOf("120 : 10 = 12", "12 : 2 = 6", "12 + 6 = 18"), prosent.losning.linjer.map { it.regning })
        assertEquals("10 % er en tidel. Del 120 på 10.", prosent.losning.hint2)
        assertEquals(listOf("Regn med hundredeler"), prosent.andreMaater.map { it.navn })
        assertEquals("Du har funnet 10 %. Nå må du legge til 5 %.", prosent.forklaringPaa("12"))
        assertEquals("Du har funnet 5 %. Nå må du legge til 10 %.", prosent.forklaringPaa("6"))
        assertEquals("Du har funnet 25 %. 75 % er 3 ganger så mye.", matte(Nivaa.EN, "75 % av 80").forklaringPaa("20"))

        val avslag = finn(Kategori.MATTE, Nivaa.TO) { it.type == "avslag" && "240 kr. Du får 15 %" in it.sporsmal }
        assertEquals(listOf("240 : 10 = 24", "24 : 2 = 12", "24 + 12 = 36", "240 kr − 36 kr = 204 kr"), avslag.losning.linjer.map { it.regning })
        assertEquals("0,85 · 240 kr = 204 kr", avslag.andreMaater.single().linjer.last().regning)
        assertContains(avslag.forklaringPaa("216"), "trakk fra 10 %")
        assertContains(avslag.forklaringPaa("225"), "trakk fra 15 kr")
    }

    @Test
    fun `loesningene foelger metodeguiden`() {
        assertEquals(
            listOf("1/4 = 3/12", "1/6 = 2/12", "3/12 + 2/12 = 5/12"),
            matte(Nivaa.TO, "1/4 + 1/6").losning.linjer.map { it.regning }.drop(1),
        )
        assertEquals(
            listOf("5x − 4 − 2x = 2x + 8 − 2x", "3x − 4 = 8", "3x − 4 + 4 = 8 + 4", "3x = 12", "3x/3 = 12/3", "x = 4"),
            matte(Nivaa.TRE, "5x − 4 = 2x + 8").losning.linjer.map { it.regning },
        )
        assertEquals(
            listOf("5 − 2x − 5 < 11 − 5", "−2x < 6", "(−2x)/(−2) > 6/(−2)", "x > −3"),
            matte(Nivaa.TRE, "5 − 2x < 11").losning.linjer.map { it.regning },
        )
        val hverTekst = (Kategori.entries - setOf(Kategori.NORSK, Kategori.ENGELSK, Kategori.TRAFIKK)).toTypedArray()
        hverOppgave(*hverTekst) { o -> for (t in o.tekster()) assertTrue("flytt over" !in t && "vekstfaktor" !in t && "låne" !in t, t) }
    }
}
