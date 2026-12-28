package no.topplue.oppgaver

/** Det appen sier når eleven trykker på «Sjekk svaret». */
sealed interface Sudokusjekk {
    data object Riktig : Sudokusjekk

    /** Alt er riktig, men [tomme] ruter gjenstår. */
    data class Uferdig(val tomme: Int) : Sudokusjekk

    /** Tallene i [ruter] er gale. Når eleven endrer et av dem, forsvinner det herfra. */
    data class Galt(val ruter: Set<Int>, val forklaring: String) : Sudokusjekk
}

/** Et brett eleven holder på med. Uforanderlig: hver handling gir et nytt spill. */
data class Sudokuspill(
    val brett: Sudokubrett,
    val tall: List<Int> = brett.gitt,
    /** Små tall eleven har notert i hver rute. */
    val notater: List<Set<Int>> = List(brett.storrelse.ruter) { emptySet() },
    val valgt: Int? = null,
    val skriverNotat: Boolean = false,
    /** De tre hintene til steget eleven har bedt om hjelp til. */
    private val hintene: List<Sudokuhint> = emptyList(),
    /** Hvor mange av hintene som vises nå. */
    val antallHint: Int = 0,
    /** Hvor mange hint eleven har brukt på hele brettet. */
    val brukteHint: Int = 0,
    val sjekk: Sudokusjekk? = null,
) {
    val storrelse: Sudokustorrelse get() = brett.storrelse
    val ferdig: Boolean get() = sjekk == Sudokusjekk.Riktig
    val hint: Sudokuhint? get() = hintene.getOrNull(antallHint - 1)
    val maksHint: Int get() = if (hintene.isEmpty()) ANTALL_HINT else hintene.size
    val tomme: Int get() = tall.count { it == 0 }

    /** Om eleven har skrevet et tall, slik at det er noe å sjekke. */
    val harSvart: Boolean get() = tall != brett.gitt

    fun erGitt(rute: Int): Boolean = brett.gitt[rute] > 0

    fun velg(rute: Int): Sudokuspill = if (ferdig) this else copy(valgt = rute)

    fun velgNotat(paa: Boolean): Sudokuspill = copy(skriverNotat = paa)

    /** Skriver tallet i den valgte ruta, eller noterer det. Et notat til av samme tall tar det bort igjen. */
    fun tast(t: Int): Sudokuspill {
        val rute = skrivbar() ?: return this
        if (!skriverNotat) return skriv(rute, t)
        if (tall[rute] > 0) return this
        return copy(notater = notater.med(rute, if (t in notater[rute]) notater[rute] - t else notater[rute] + t))
    }

    /** Sletter tallet i den valgte ruta. Er den tom, slettes notatene. */
    fun slett(): Sudokuspill {
        val rute = skrivbar() ?: return this
        return if (tall[rute] > 0) skriv(rute, 0) else copy(notater = notater.med(rute, emptySet()))
    }

    private fun skrivbar(): Int? = valgt?.takeIf { !ferdig && !erGitt(it) }

    private fun skriv(rute: Int, t: Int): Sudokuspill {
        if (tall[rute] == t) return this
        val galt = (sjekk as? Sudokusjekk.Galt)?.let { it.copy(ruter = it.ruter - rute) }?.takeIf { it.ruter.isNotEmpty() }
        // Hintet gjaldt brettet slik det var. Neste hint må regnes ut på nytt.
        return copy(tall = tall.med(rute, t), sjekk = galt, hintene = emptyList(), antallHint = 0)
    }

    /** Viser neste hint. Er et av tallene galt, handler hintet om det, for ellers leder det videre feil. */
    fun visHint(): Sudokuspill {
        if (ferdig || antallHint == maksHint) return this
        val nye = hintene.ifEmpty {
            val gale = gale()
            if (gale.isNotEmpty()) hintTilFeil(brett, tall, gale) else nesteSteg(storrelse, tall)?.hint ?: listOf(BRETTET_ER_FULLT)
        }
        // Å få vite at brettet er fullt, er ingen hjelp.
        val hjelp = if (nye == listOf(BRETTET_ER_FULLT)) 0 else 1
        return copy(hintene = nye, antallHint = antallHint + 1, brukteHint = brukteHint + hjelp, sjekk = null)
    }

    fun sjekk(): Sudokuspill {
        if (ferdig || !harSvart) return this
        val gale = gale()
        val ny = when {
            gale.isNotEmpty() -> Sudokusjekk.Galt(gale, forklarFeil(storrelse, tall, gale))
            tomme > 0 -> Sudokusjekk.Uferdig(tomme)
            else -> Sudokusjekk.Riktig
        }
        return copy(sjekk = ny, hintene = emptyList(), antallHint = 0, valgt = if (ny == Sudokusjekk.Riktig) null else valgt)
    }

    private fun gale(): Set<Int> = tall.indices.filter { tall[it] > 0 && tall[it] != brett.losning[it] }.toSet()

    /** Brettet som tekst, så det kan lagres til neste gang. */
    fun tilTekst(): String = listOf(
        storrelse.name,
        brett.gitt.joinToString(""),
        brett.losning.joinToString(""),
        tall.joinToString(""),
        notater.joinToString(",") { it.sorted().joinToString("") },
        "$brukteHint",
    ).joinToString(";")

    companion object {
        /** Leser et lagret brett. Gir null hvis teksten ikke er et gyldig brett. */
        fun fraTekst(tekst: String): Sudokuspill? {
            val deler = tekst.split(";").takeIf { it.size == 6 } ?: return null
            val storrelse = Sudokustorrelse.entries.firstOrNull { it.name == deler[0] } ?: return null
            fun sifre(s: String) = s.map { it.digitToIntOrNull() ?: -1 }
            val (gitt, losning, tall) = deler.subList(1, 4).map(::sifre)
            val notater = deler[4].split(",").map { sifre(it).toSet() }
            val gyldig = listOf(gitt, losning, tall, notater).all { it.size == storrelse.ruter } &&
                storrelse.omraader.all { o -> o.ruter.map { losning[it] }.toSet() == (1..storrelse.side).toSet() } &&
                gitt.indices.all { (gitt[it] == 0 || gitt[it] == losning[it] && tall[it] == gitt[it]) && tall[it] in 0..storrelse.side } &&
                notater.all { n -> n.all { it in 1..storrelse.side } }
            if (!gyldig) return null
            return Sudokuspill(Sudokubrett(storrelse, gitt, losning), tall, notater, brukteHint = deler[5].toIntOrNull() ?: return null)
        }
    }
}

private val BRETTET_ER_FULLT = Sudokuhint("Alle rutene er fylt. Trykk på «Sjekk svaret».")

private fun <T> List<T>.med(plass: Int, verdi: T): List<T> = toMutableList().also { it[plass] = verdi }
