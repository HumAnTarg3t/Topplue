package no.topplue.oppgaver

import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinjearkTest {
    private val typer = listOf("brokUlikNevner", "brokGange", "brokDele")

    private fun ark(stykke: String) = Linjeutregning(brokark(stykke, emptyList()))

    private fun String.taster() = replace(" ", "")

    /** Taster linjene på samme måte som eleven. */
    private fun Linjeutregning.skriv(vararg linjer: String): Linjeutregning = linjer.foldIndexed(this) { nr, u, linje ->
        linje.taster().fold(if (nr == 0) u else u.nyLinje(), Linjeutregning::tast)
    }.also { assertEquals(linjer.last().taster(), it.linjer[it.valgt]) }

    private fun sff(a: Int, b: Int): Int = if (b == 0) a else sff(b, a % b)

    /** Regner ut oppgaven steg for steg, uten hjelp fra appen. Gir uttrykket etter hvert steg, med oppgaven først. */
    private fun utregning(stykke: String): List<String> {
        val (forste, tegn, andre) = stykke.split(" ")
        val (a, b) = forste.split("/").map(String::toInt)
        val (c, d) = andre.split("/").map(String::toInt)
        val (teller, nevner, foer) = when (tegn) {
            "·" -> Triple(a * c, b * d, emptyList())
            ":" -> Triple(a * d, b * c, listOf("$a/$b · $d/$c"))
            else -> {
                val n = b * d / sff(b, d)
                val (x, y) = a * n / b to c * n / d
                Triple(if (tegn == "+") x + y else x - y, n, listOf("$x/$n $tegn $y/$n"))
            }
        }
        val f = sff(teller, nevner)
        val slutt = if (f == 1) emptyList() else listOf(if (f == nevner) "${teller / f}" else "${teller / f}/${nevner / f}")
        return listOf(stykke) + foer + "$teller/$nevner" + slutt
    }

    @Test
    fun `hele utregningen er riktig, og hintene leder til svaret`() = hverOppgave(Kategori.MATTE) { o ->
        assertEquals(o.type in typer, o.ark is Linjeark)
        val ark = o.ark as? Linjeark ?: return@hverOppgave
        assertEquals(o.sporsmal, ark.stykke)
        val steg = utregning(o.sporsmal)
        val u = Linjeutregning(ark).skriv(*steg.drop(1).toTypedArray())
        assertNull(u.feil?.forklaring)
        assertEquals(o.svar, u.svar)
        assertEquals(Vurdering.Riktig(), o.vurder(u.svar))
        // Etter hver linje finnes det et hint, helt til svaret er ferdig forkortet.
        for (antall in steg.indices) {
            val hint = Linjeutregning(ark).let { if (antall == 0) it else it.skriv(*steg.subList(1, antall + 1).toTypedArray()) }.visHint()
            assertEquals(antall == steg.lastIndex, hint.hinttekster.isEmpty(), "etter ${steg[antall]}")
            assertTrue(hint.brukteHjelp)
            if (antall < steg.lastIndex) assertEquals("", hint.linjer[hint.valgt])
            hint.hinttekster.forEach { sjekkTegn(it); sjekkAlt(it) }
        }
    }

    private val tall = """\d+(?:/\d+)?"""
    private val ettTall = Regex(tall)
    private val nullTilSlutt = Regex(""": 0(?!\d)""")
    private val uttrykk = "$tall(?: [+−·:] $tall)*"
    private val kjede = Regex("""(?<![\d/])$uttrykk(?: = $uttrykk)+(?![\d/]| [+−·:] \d)""")
    private val ulikt = Regex("($uttrykk) (?:er ikke lik|er ikke det samme som) ($uttrykk)")
    private val ikke = Regex("(?:= |er |får vi )($tall), ikke ($tall)")
    private val gaarIkkeOpp = Regex("""(\d+) går ikke opp i (\d+)""")

    /** Alle påstander om tall i teksten skal stemme, også med brøk. */
    private fun sjekkAlt(tekst: String) {
        kjede.findAll(tekst).forEach { m -> m.value.split(" = ").map { regnUt(it) }.let { assertEquals(1, it.toSet().size, "«${m.value}» i: $tekst") } }
        for (monster in listOf(ulikt, ikke)) monster.findAll(tekst).forEach { m -> assertNotEquals(regnUt(m.groupValues[1]), regnUt(m.groupValues[2]), "«${m.value}» i: $tekst") }
        gaarIkkeOpp.findAll(tekst).forEach { m -> assertTrue(m.groupValues[2].toInt() % m.groupValues[1].toInt() != 0, tekst) }
    }

    private fun deler(brok: String) = brok.substringBefore("/").toInt() to brok.substringAfter("/", "").toIntOrNull()

    /** Regner etter det forklaringen sier om hva eleven har gjort, ut fra linja over og linja eleven skrev. */
    private fun erSann(forrige: String, linje: String, tekst: String): Boolean {
        val foer = forrige.split(" ")
        val naa = linje.split(" ")
        // Brøken forklaringen handler om: den ene brøken, eller den første av to som er endret.
        val nr = if (foer.size == 3 && naa.size == 3 && regnUt(foer[0]) == regnUt(naa[0])) 2 else 0
        val (p, n) = deler(foer[nr])
        val (u, v) = deler(naa[nr])
        val snudd = { brok: String -> regnUt("1 : $brok") }
        fun k(monster: String) = Regex(monster).find(tekst)!!.groupValues[1].toInt()
        fun resultat(): Pair<Int, Int?> {
            val (c, d) = deler(foer[2])
            return if (foer[1] == "·") p * c to n!! * d!! else (if (foer[1] == "+") p + c else p - c) to n
        }
        return when {
            "bare utvidet nevneren" in tekst -> u == p && v!! > n!!
            "bare forkortet nevneren" in tekst -> u == p && v!! < n!!
            "bare forkortet telleren" in tekst -> v == n && u < p
            "du la til" in tekst -> k("""la til (\d+) i""").let { u - p == it && v!! - n!! == it }
            "du trakk fra. " in tekst -> foer[1] == "+" && u == p - deler(foer[2]).first && v == n
            "du trakk" in tekst -> k("""trakk (\d+) fra""").let { p - u == it && n!! - v!! == it }
            "du snudde brøken" in tekst -> u == n && v == p
            "ikke snudde den andre" in tekst -> regnUt(naa[0]) == regnUt(foer[0]) && regnUt(naa[2]) == regnUt(foer[2]) && foer[1] == ":" && naa[1] == "·"
            "snudde den første" in tekst -> regnUt(naa[0]) == snudd(foer[0]) && regnUt(naa[2]) == regnUt(foer[2])
            "snudde begge" in tekst -> regnUt(naa[0]) == snudd(foer[0]) && regnUt(naa[2]) == snudd(foer[2])
            "du snudde den andre" in tekst -> foer[1] == "·" && regnUt(naa[2]) == snudd(foer[2])
            "byttet om" in tekst -> regnUt(naa[0]) == regnUt(foer[2]) && regnUt(naa[2]) == regnUt(foer[0]) && foer[1] in ":−"
            "la sammen nevnerne" in tekst -> u == resultat().first && v == 2 * n!!
            "du la sammen. " in tekst -> foer[1] == "−" && u == p + deler(foer[2]).first && v == n
            "Telleren er riktig" in tekst -> (if (foer.size == 1 || naa.size == 3) p to n else resultat()).let { (teller, nevner) -> u == teller && v != nevner }
            "Nevneren er riktig" in tekst -> v == resultat().second && u != resultat().first
            "I linja over står det" in tekst -> foer[1] != naa[1]
            "nevneren er den samme" in tekst -> v == n
            "skal ikke endres" in tekst -> regnUt(naa[0]) != regnUt(foer[0])
            "kan brukes" in tekst -> v!! % n!! == 0 && v % deler(foer[2]).second!! == 0
            "Det ser ut" in tekst -> false
            else -> true
        }
    }

    /** Mange gale linjer etter [forrige]: alle enkle brøker med små tall, og endringer av den riktige linja [neste]. */
    private fun gale(forrige: String, neste: String): Sequence<String> = sequence {
        for (u in 0..40) { yield("$u"); for (v in 1..40) yield("$u/$v") }
        val ledd = listOf(forrige, neste).flatMap { it.split(" ") }.filter { it[0].isDigit() }
        val varianter = ledd.flatMap { l ->
            val (t, n) = deler(l)
            if (n == null) listOf(l) else listOf(l, "$n/$t", "$t", "${t + 1}/$n", "$t/${n + 1}", "$t/${2 * n}", "${2 * t}/$n", "${2 * t}/${2 * n}", "${3 * t}/${2 * n}", "${t + n}/${2 * n}")
        }.distinct()
        // Et par feil til i teller og nevner hver for seg.
        for (l in varianter) { val (t, n) = deler(l); yield(l); if (n != null) { yield("${t * 3}/$n"); yield("$t/${n * 3}") } }
        for (tegn in "+−·:") for (a in varianter) for (b in varianter) yield("$a $tegn $b")
    }

    @Test
    fun `hver gale linje blir funnet og faar en sann forklaring`() {
        val moenstre = ConcurrentHashMap<String, String>()
        val usanne = ConcurrentHashMap<String, String>()
        // Samme tekst og samme tall går igjen mange ganger, så vi regner bare ut hver av dem én gang.
        val sjekket = ConcurrentHashMap.newKeySet<String>()
        val verdier = ConcurrentHashMap<String, Verdi>()
        fun verdi(ledd: String) = verdier.getOrPut(ledd) { regnUt(ledd) }
        fun linjeverdi(linje: String): Verdi {
            if (' ' !in linje) return verdi(linje)
            val (a, tegn, b) = linje.split(" ")
            return when (tegn) { "+" -> verdi(a) + verdi(b); "−" -> verdi(a) - verdi(b); "·" -> verdi(a) * verdi(b); else -> verdi(a) / verdi(b) }
        }
        val stykker = typer.flatMap { type ->
            val lager = Kategori.MATTE.lagere(Nivaa.TO)
            val random = Random(3)
            generateSequence { lager.random(random)(random) }.filter { it.type == type }.distinctBy { it.sporsmal }.take(120).toList()
        }
        stykker.parallelStream().forEach { o ->
            val ark = o.ark as Linjeark
            val fasit = regnUt(o.sporsmal)
            utregning(o.sporsmal).zipWithNext().forEachIndexed { nr, (forrige, neste) ->
                for (linje in gale(forrige, neste)) {
                    val u = Linjeutregning(ark, linjer = (if (nr == 0) emptyList() else listOf(forrige.taster())) + linje.taster())
                    // Å dele på 0 har ikke noe svar, så den linja er alltid gal.
                    val deltPaaNull = nullTilSlutt in linje
                    if (!deltPaaNull && linjeverdi(linje) == fasit) {
                        assertNull(u.feil, "$forrige → $linje er riktig")
                        continue
                    }
                    val feil = assertNotNull(u.feil, "$forrige → $linje")
                    assertEquals(listOf(Rute(u.linjer.lastIndex, 0)), feil.ruter)
                    val tekst = feil.forklaring
                    try {
                        if (tekst !in sjekket) {
                            sjekkTegn(tekst)
                            sjekkAlt(tekst)
                            moenstre.putIfAbsent(tekst.replace(ettTall, "N"), "$forrige → $linje: $tekst")
                            sjekket += tekst
                        }
                        if (o.kjenteFeil.none { it.forklaring == tekst }) assertTrue(erSann(forrige, linje, tekst), "ikke sant")
                    } catch (e: Throwable) {
                        usanne.putIfAbsent(tekst.replace(ettTall, "N"), "$forrige → $linje: «$tekst» ${e.message}")
                    }
                }
            }
        }
        java.io.File("build/brokforklaringer.txt").writeText(moenstre.values.sorted().joinToString("\n"))
        assertTrue(usanne.isEmpty(), usanne.values.joinToString("\n"))
        assertTrue(moenstre.size > 25, "bare ${moenstre.size} slags forklaringer")
    }

    @Test
    fun `andre riktige maater blir godtatt`() {
        for ((stykke, linjer) in listOf(
            "1/4 + 1/6" to listOf("6/24 + 4/24", "10/24", "5/12"),
            "1/4 + 1/6" to listOf("2/12 + 3/12", "5/12"),
            "2/3 · 9/10" to listOf("2/10 · 9/3", "1/5 · 3", "3/5"),
            "3/4 : 1/8" to listOf("6/8 : 1/8", "6 : 1", "6"),
            "3/4 : 1/8" to listOf("3/4 · 8", "24/4", "12/2", "6"),
        )) {
            val u = ark(stykke).skriv(*linjer.toTypedArray())
            assertNull(u.feil?.forklaring, "$stykke: $linjer")
            assertEquals(linjer.last(), u.svar)
            assertTrue(u.visHint().hinttekster.isEmpty())
        }
    }

    @Test
    fun `forklarer de typiske feilene`() {
        fun forklaring(stykke: String, vararg linjer: String) = ark(stykke).skriv(*linjer).feil!!.forklaring
        assertEquals("Det ser ut som du bare utvidet nevneren. Når vi ganger nevneren med 3, må vi gange telleren med 3 også: 1/4 = 3/12.", forklaring("1/4 + 1/6", "1/12 + 1/12"))
        assertEquals("Det ser ut som du la til 8 i både teller og nevner. Vi må gange begge med 3: 1/4 = 3/12.", forklaring("1/4 + 1/6", "9/12 + 7/12"))
        assertEquals("1/4 kan ikke få nevneren 6, for 4 går ikke opp i 6.", forklaring("1/4 + 1/6", "1/6 + 1/6"))
        assertContains(forklaring("1/4 + 1/6", "3/12 + 2/12", "5/24"), "la sammen nevnerne også")
        assertEquals("3 + 2 = 5, ikke 6.", forklaring("1/4 + 1/6", "3/12 + 2/12", "6/12"))
        assertEquals("Telleren er riktig. Nevner gange nevner er 3 · 10 = 30, ikke 13.", forklaring("2/3 · 9/10", "18/13"))
        assertEquals("Når vi deler nevneren med 6, må vi dele telleren med 6 også: 18 : 6 = 3, ikke 4.", forklaring("2/3 · 9/10", "18/30", "4/5"))
        assertEquals("Det ser ut som du ikke snudde den andre brøken. Når vi gjør om deling til gange, blir 1/8 til 8/1.", forklaring("3/4 : 1/8", "3/4 · 1/8"))
        assertEquals("Det ser ut som du snudde den første brøken. Det er den andre som skal snus: 1/8 blir til 8/1.", forklaring("3/4 : 1/8", "4/3 · 1/8"))
    }

    @Test
    fun `hint kommer bare naar man ber om det, og gjelder linja man er paa`() {
        val u = ark("1/4 + 1/6")
        assertEquals(0, u.skriv("2/12 + 2/12").antallHint)
        assertFalse(u.skriv("2/12 + 2/12").brukteHjelp)
        assertEquals("Hvilket tall går både 4 og 6 opp i?", u.visHint().hinttekster[0])
        assertEquals("Fellesnevneren er 12. Utvid brøkene så begge får nevneren 12.", u.visHint().hinttekster[1])
        // Er linja ferdig, lages neste linje. Hintet står mens eleven skriver, og er borte på neste linje.
        val neste = u.skriv("3/12 + 2/12").visHint()
        assertEquals(listOf("3/12+2/12", ""), neste.linjer)
        assertEquals("Regn 3 + 2, og behold nevneren 12.", neste.hinttekster[1])
        assertEquals(1, neste.tast('5').antallHint)
        assertEquals(2, neste.tast('5').visHint().antallHint)
        assertEquals(0, neste.skriv("5/12").nyLinje().antallHint)
        // En uferdig linje får hint fra linja over, og en gal linje blir pekt på.
        assertEquals("Hvilket tall går både 4 og 6 opp i?", u.tast('3').tast('/').visHint().hinttekster[0])
        val gal = u.skriv("3/12 + 2/12", "6/12", "1/2").visHint()
        assertEquals(1, gal.valgt)
        assertEquals("Se på denne linja en gang til. Nevnerne er like. Hva gjør du med tellerne?", gal.hinttekster[0])
        // Uten flere steg er det ingenting å peke på, og hintet forsvinner når eleven endrer noe.
        val ferdig = u.skriv("5/12").visHint()
        assertEquals(HINT_PER_STEG, ferdig.antallHint)
        assertEquals(0, ferdig.slett().antallHint)
    }

    @Test
    fun `man kan bare skrive det som gir mening`() {
        val u = ark("1/4 + 1/6")
        fun tast(tekst: String) = tekst.fold(u, Linjeutregning::tast).linjer
        assertEquals(listOf("3/12+2/12"), tast("3/12+2/12"))
        assertEquals(listOf(""), tast("/+−·:,"))
        assertEquals(listOf("3/1"), tast("3//01"))
        assertEquals(listOf("3/12"), tast("3/12/"))
        assertEquals(listOf("3·2"), tast("3+·2"))
        assertEquals(listOf("123/123"), tast("1234/1234"))
        assertEquals(listOf("1+2+3"), tast("1+2+3+4").map { it.take(5) })
        assertEquals(listOf("5"), tast("05"))
        assertEquals(u, u.nyLinje())
        assertEquals(u.tast('3').tast('/'), u.tast('3').tast('/').nyLinje())

        val to = u.skriv("3/12 + 2/12", "5/12")
        assertEquals(1, to.valgt)
        assertEquals("3/12+2/1", to.velg(0).slett().linjer[0])
        assertEquals(to, to.velg(0).nyLinje())
        val tom = to.slett().slett().slett().slett()
        assertEquals(listOf("3/12+2/12", ""), tom.linjer)
        assertEquals(listOf("3/12+2/12"), tom.slett().linjer)
        assertEquals(u, u.slett())
        val full = u.skriv("5/12", "5/12", "5/12", "5/12", "5/12", "5/12")
        assertEquals(MAKS_LINJER, full.nyLinje().linjer.size)
        assertEquals(MAKS_LINJER, full.slett().visHint().linjer.size)
        assertEquals("3/12 + □", visLinje("3/12+", '□') + "□")
        assertEquals("3/□", visLinje("3/", '□'))
    }

    @Test
    fun `svaret er den siste linja, og alle linjer maa vaere ferdige`() {
        val o = finn(Kategori.MATTE, Nivaa.TO) { it.sporsmal == "1/4 + 1/6" }
        val start = Runde(Kategori.MATTE, Nivaa.TO, listOf(o))
        fun sjekk(vararg linjer: String, etter: (Linjeutregning) -> Utregning = { it }) =
            start.regn { etter((it as Linjeutregning).skriv(*linjer)) }.let { it.svar(it.utregning!!.svar) }
        assertEquals(Vurdering.Ufullstendig, sjekk("3/12 + 2/12").vurdering)
        assertEquals(Vurdering.Ufullstendig, sjekk("3/12 + 2/12", "5/12") { it.velg(0).slett().slett() }.vurdering)
        assertEquals(Vurdering.Riktig(), sjekk("3/12 + 2/12", "5/12") { it.nyLinje() }.vurdering)
        assertEquals(listOf(Utfall.RIKTIG), sjekk("5/12").utfall)
        assertEquals(listOf(Utfall.RIKTIG_MED_HJELP), sjekk("5/12") { it.visHint() }.utfall)
        assertEquals(Vurdering.Riktig("10/24 kan forkortes til 5/12."), sjekk("6/24 + 4/24", "10/24").vurdering)
        val medFeil = assertIs<Vurdering.Riktig>(sjekk("3/12 + 4/12", "5/12").vurdering)
        assertEquals("Men det er en feil i utregningen. Når vi ganger nevneren med 2, må vi gange telleren med 2 også: 1 · 2 = 2, ikke 4.", medFeil.merknad)
        assertEquals(listOf(Rute(0, 0)), medFeil.ruter)
        val kjent = assertIs<Vurdering.Galt>(sjekk("2/10").vurdering)
        assertContains(kjent.forklaring!!, "la sammen nevnerne også")
        assertEquals(listOf(Rute(0, 0)), kjent.ruter)
        assertEquals(kjent, sjekk("2/10", "1/5").vurdering)
    }
}
