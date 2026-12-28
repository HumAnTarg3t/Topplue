package no.topplue.oppgaver

import kotlin.random.Random

internal enum class Omraadetype { RAD, KOLONNE, BOKS }

/** En rad, kolonne eller boks. Hvert tall skal stå nøyaktig én gang i hvert område. */
internal data class Omraade(val type: Omraadetype, val navn: String, val ruter: List<Int>)

/**
 * Størrelsen på et sudokubrett. Rutene er nummerert fra 0, rad for rad.
 * Boksene er [bokshoyde] ruter høye og [boksbredde] ruter brede. Et nytt brett har [gitte] tall fra start.
 */
enum class Sudokustorrelse(val nivaa: Nivaa, val side: Int, val bokshoyde: Int, val boksbredde: Int, val gitte: Int) {
    FIRE(Nivaa.EN, 4, 2, 2, gitte = 6),
    SEKS(Nivaa.TO, 6, 2, 3, gitte = 14),
    NI(Nivaa.TRE, 9, 3, 3, gitte = 34),
    ;

    val ruter: Int = side * side
    val beskrivelse: String = "$ruter ruter, med tallene fra 1 til $side"

    fun rad(rute: Int): Int = rute / side
    fun kolonne(rute: Int): Int = rute % side
    fun boks(rute: Int): Int = rad(rute) / bokshoyde * bokshoyde + kolonne(rute) / boksbredde

    /** Om de to rutene ligger i samme rad, kolonne eller boks. */
    fun deler(a: Int, b: Int): Boolean = rad(a) == rad(b) || kolonne(a) == kolonne(b) || boks(a) == boks(b)

    /** Plassen slik vi sier den, for eksempel «rad 3, kolonne 5». */
    fun plass(rute: Int): String = "rad ${rad(rute) + 1}, kolonne ${kolonne(rute) + 1}"

    internal val omraader: List<Omraade> = listOf(
        Omraadetype.BOKS to ::boks, Omraadetype.RAD to ::rad, Omraadetype.KOLONNE to ::kolonne,
    ).flatMap { (type, nummer) ->
        List(side) { nr ->
            val navn = when (type) {
                Omraadetype.RAD -> "rad ${nr + 1}"
                Omraadetype.KOLONNE -> "kolonne ${nr + 1}"
                Omraadetype.BOKS -> "boksen ${boksplass(nr)}"
            }
            Omraade(type, navn, (0 until ruter).filter { nummer(it) == nr })
        }
    }

    /** Boksen, raden og kolonnen ruta ligger i. */
    internal val omraaderFor: List<List<Omraade>> = List(ruter) { rute -> omraader.filter { rute in it.ruter } }

    private fun boksplass(nr: Int): String {
        val (bortover, nedover) = side / boksbredde to side / bokshoyde
        val rad = when (nr / bortover) { 0 -> "øverst"; nedover - 1 -> "nederst"; else -> "i midten" }
        val kolonne = when (nr % bortover) { 0 -> "til venstre"; bortover - 1 -> "til høyre"; else -> "i midten" }
        return if (rad == kolonne) rad else "$rad $kolonne"
    }

    companion object {
        fun paa(nivaa: Nivaa): Sudokustorrelse = entries.first { it.nivaa == nivaa }
    }
}

/** Et brett med tallene som er [gitt] fra start, og hele [losning]en. 0 betyr at ruta er tom. */
data class Sudokubrett(val storrelse: Sudokustorrelse, val gitt: List<Int>, val losning: List<Int>) {
    companion object {
        /**
         * Lager et brett ved å ta bort tall fra et ferdig brett så lenge det fortsatt kan løses uten å gjette.
         * Da har det alltid nøyaktig én løsning, og hintene kan forklare hvert steg.
         */
        fun nytt(storrelse: Sudokustorrelse, random: Random = Random.Default): Sudokubrett =
            generateSequence { forsok(storrelse, random) }.firstNotNullOf { it.takeIf { b -> b.gitt.count { t -> t > 0 } == storrelse.gitte } }

        private fun forsok(storrelse: Sudokustorrelse, random: Random): Sudokubrett {
            val losning = Kladd(storrelse).also { check(it.fyllTilfeldig(random)) }.tall
            val gitt = losning.copyOf()
            var antall = storrelse.ruter
            for (rute in (0 until storrelse.ruter).shuffled(random)) {
                if (antall == storrelse.gitte) break
                gitt[rute] = 0
                if (Kladd(storrelse, gitt).losUtenGjetting()) antall-- else gitt[rute] = losning[rute]
            }
            return Sudokubrett(storrelse, gitt.toList(), losning.toList())
        }
    }
}

/** Et brett som fylles ut raskt. Tallene som er brukt i et område, ligger som bit i ett heltall. */
private class Kladd(private val storrelse: Sudokustorrelse, start: IntArray? = null) {
    private val side = storrelse.side
    private val alle = (1 shl side) - 1
    private val brukt = Array(3) { IntArray(side) }
    val tall = IntArray(storrelse.ruter)

    init {
        start?.forEachIndexed { rute, t -> if (t > 0) sett(rute, 1 shl (t - 1)) }
    }

    private fun mulige(rute: Int) =
        alle and (brukt[0][storrelse.rad(rute)] or brukt[1][storrelse.kolonne(rute)] or brukt[2][storrelse.boks(rute)]).inv()

    private fun sett(rute: Int, bit: Int) {
        tall[rute] = bit.countTrailingZeroBits() + 1
        bytt(rute, bit)
    }

    private fun fjern(rute: Int) {
        bytt(rute, 1 shl (tall[rute] - 1))
        tall[rute] = 0
    }

    private fun bytt(rute: Int, bit: Int) {
        brukt[0][storrelse.rad(rute)] = brukt[0][storrelse.rad(rute)] xor bit
        brukt[1][storrelse.kolonne(rute)] = brukt[1][storrelse.kolonne(rute)] xor bit
        brukt[2][storrelse.boks(rute)] = brukt[2][storrelse.boks(rute)] xor bit
    }

    /** Fyller hele brettet med tilfeldige tall som følger reglene. */
    fun fyllTilfeldig(random: Random): Boolean {
        val rute = tall.indices.filter { tall[it] == 0 }.minByOrNull { mulige(it).countOneBits() } ?: return true
        for (t in (0 until side).filter { mulige(rute) shr it and 1 == 1 }.shuffled(random)) {
            sett(rute, 1 shl t)
            if (fyllTilfeldig(random)) return true
            fjern(rute)
        }
        return false
    }

    /** Bruker bare de to teknikkene hintene kan forklare: ett mulig tall i ruta, og én mulig plass til tallet. */
    fun losUtenGjetting(): Boolean {
        var igjen = tall.count { it == 0 }
        while (igjen > 0) {
            val foer = igjen
            for (rute in tall.indices) if (tall[rute] == 0) {
                val m = mulige(rute)
                if (m.countOneBits() == 1) { sett(rute, m); igjen-- }
            }
            for (omraade in storrelse.omraader) {
                var minstEn = 0
                var flere = 0
                for (rute in omraade.ruter) if (tall[rute] == 0) {
                    val m = mulige(rute)
                    flere = flere or (minstEn and m)
                    minstEn = minstEn or m
                }
                val enPlass = minstEn and flere.inv()
                if (enPlass != 0) for (rute in omraade.ruter) if (tall[rute] == 0) {
                    val m = mulige(rute) and enPlass
                    if (m.countOneBits() == 1) { sett(rute, m); igjen-- }
                }
            }
            if (igjen == foer) return false
        }
        return true
    }
}
