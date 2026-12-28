package no.topplue.oppgaver

import java.time.LocalDate

/** Noe som har skjedd i appen. Alt appen husker om eleven, regnes ut fra listen over hendelser. */
sealed interface Hendelse {
    val dag: LocalDate

    data class Svar(override val dag: LocalDate, val type: Oppgavetype, val utfall: Utfall) : Hendelse

    /** Kategorien har fått nytt nivå, enten fordi eleven valgte det selv eller etter reglene i [Historikk.medNyeNivaaer]. */
    data class NyttNivaa(override val dag: LocalDate, val kategori: Kategori, val nivaa: Nivaa) : Hendelse

    /** En øvelse som ble vist. [gjort] er usann når den ble hoppet over. */
    data class Ovelsesvar(override val dag: LocalDate, val type: Ovelsestype, val nivaa: Nivaa, val gjort: Boolean) : Hendelse

    data class Sudokulost(override val dag: LocalDate, val storrelse: Sudokustorrelse, val hint: Int) : Hendelse

    /** Alle oppgavene i dagens økt er besvart. */
    data class Oktferdig(override val dag: LocalDate) : Hendelse
}

/** Én linje i filen på telefonen. */
fun Hendelse.tilLinje(): String = when (this) {
    is Hendelse.Svar -> listOf("svar", dag, type.id, utfall)
    is Hendelse.NyttNivaa -> listOf("nivaa", dag, kategori, nivaa)
    is Hendelse.Ovelsesvar -> listOf("ovelse", dag, type, nivaa, gjort)
    is Hendelse.Sudokulost -> listOf("sudoku", dag, storrelse, hint)
    is Hendelse.Oktferdig -> listOf("okt", dag)
}.joinToString(";")

/** Null når linjen er skadet eller kommer fra en nyere utgave av appen. */
fun lesHendelse(linje: String): Hendelse? = runCatching {
    val felt = linje.split(";")
    val dag = LocalDate.parse(felt[1])
    when (felt[0] to felt.size) {
        "svar" to 4 -> Hendelse.Svar(dag, Oppgavetype.med(felt[2])!!, Utfall.valueOf(felt[3]))
        "nivaa" to 4 -> Hendelse.NyttNivaa(dag, Kategori.valueOf(felt[2]), Nivaa.valueOf(felt[3]))
        "ovelse" to 5 -> Hendelse.Ovelsesvar(dag, Ovelsestype.valueOf(felt[2]), Nivaa.valueOf(felt[3]), felt[4].toBooleanStrict())
        "sudoku" to 4 -> Hendelse.Sudokulost(dag, Sudokustorrelse.valueOf(felt[2]), felt[3].toInt())
        "okt" to 2 -> Hendelse.Oktferdig(dag)
        else -> null
    }
}.getOrNull()

/** En oppgavetype eleven har bommet på, og som kommer tilbake fra og med [neste]. */
data class Repetisjon(val type: Oppgavetype, val neste: LocalDate, val riktigePaaRad: Int, internal val trinn: Int)

/** «i dag», «i morgen» eller «31. desember». Dager som har vært, er også «i dag», for da er det klart nå. */
fun LocalDate.fra(idag: LocalDate): String = when {
    this <= idag -> "i dag"
    this == idag.plusDays(1) -> "i morgen"
    else -> "$dayOfMonth. ${MAANEDER[monthValue - 1]}"
}

/** Hvor mange svar i en kategori som gikk på hver måte. */
data class Resultat(val riktig: Int, val medHjelp: Int, val galt: Int) {
    val antall: Int get() = riktig + medHjelp + galt

    /** Andelen riktige, med og uten hjelp, rundet av til hele prosent. */
    val prosent: Int get() = if (antall == 0) 0 else ((riktig + medHjelp) * 200 + antall) / (2 * antall)
}

/** Dagene det går før en oppgavetype kommer tilbake. */
private val PAUSER = listOf(1L, 3L, 7L)
private const val RIKTIGE_FOR_AA_GAA_UT = 2
private const val SISTE_SVAR = 5
private const val RIKTIGE_FOR_AA_GAA_OPP = 4
private const val GALE_FOR_AA_GAA_NED = 3

data class Historikk(val hendelser: List<Hendelse> = emptyList()) {
    operator fun plus(ny: Hendelse) = Historikk(hendelser + ny)

    fun harSvart(kategori: Kategori): Boolean = svar(kategori).any()

    fun nivaa(kategori: Kategori): Nivaa =
        (hendelser.lastOrNull { it is Hendelse.NyttNivaa && it.kategori == kategori } as Hendelse.NyttNivaa?)?.nivaa ?: Nivaa.EN

    /** Eleven velger selv. Er det samme nivå som før, fortsetter tellingen av svar. */
    fun medValgtNivaa(kategori: Kategori, nivaa: Nivaa, dag: LocalDate): Historikk =
        if (nivaa(kategori) == nivaa) this else this + Hendelse.NyttNivaa(dag, kategori, nivaa)

    /**
     * Flytter kategorier opp når 4 av de 5 siste svarene er riktige uten hjelp, og ned når 3 av de 5 siste er gale.
     * Bare svar på det nivået eleven er på, og siden sist nivået ble endret, teller.
     * Kalles mellom rundene, så nivået ikke endres midt i en runde.
     */
    fun medNyeNivaaer(dag: LocalDate): Historikk = Kategori.entries.fold(this) { historikk, kategori ->
        val nivaa = nivaa(kategori)
        val sidenSist = hendelser.takeLastWhile { !(it is Hendelse.NyttNivaa && it.kategori == kategori) }
        val siste = Historikk(sidenSist).svar(kategori).filter { it.type.nivaa == nivaa }.toList().takeLast(SISTE_SVAR)
        val nytt = when {
            siste.count { it.utfall == Utfall.RIKTIG } >= RIKTIGE_FOR_AA_GAA_OPP -> Nivaa.entries.getOrNull(nivaa.ordinal + 1)
            siste.count { it.utfall == Utfall.GALT } >= GALE_FOR_AA_GAA_NED -> Nivaa.entries.getOrNull(nivaa.ordinal - 1)
            else -> null
        }
        if (nytt == null) historikk else historikk + Hendelse.NyttNivaa(dag, kategori, nytt)
    }

    /** Oppgavetypene eleven øver på, med den som kommer først, øverst. */
    fun repetisjoner(): List<Repetisjon> {
        val aktive = mutableMapOf<Oppgavetype, Repetisjon>()
        for (svar in hendelser) if (svar is Hendelse.Svar) {
            val gammel = aktive[svar.type]
            val ny = if (svar.utfall == Utfall.GALT) Repetisjon(svar.type, svar.dag.plusDays(PAUSER.first()), 0, 0) else gammel?.etterRiktig(svar)
            if (ny == null) aktive.remove(svar.type) else aktive[svar.type] = ny
        }
        return aktive.values.sortedBy { it.neste }
    }

    /**
     * Med hjelp er ikke nok til å gå ut, men pausen blir lengre likevel.
     * Svar før tiden teller ikke, for poenget er å huske det etter noen dager.
     */
    private fun Repetisjon.etterRiktig(svar: Hendelse.Svar): Repetisjon? {
        if (svar.dag < neste) return this
        val paaRad = if (svar.utfall == Utfall.RIKTIG) riktigePaaRad + 1 else 0
        if (paaRad == RIKTIGE_FOR_AA_GAA_UT) return null
        val nesteTrinn = minOf(trinn + 1, PAUSER.lastIndex)
        return Repetisjon(type, svar.dag.plusDays(PAUSER[nesteTrinn]), paaRad, nesteTrinn)
    }

    fun resultat(kategori: Kategori): Resultat {
        val antall = svar(kategori).groupingBy { it.utfall }.eachCount()
        return Resultat(antall[Utfall.RIKTIG] ?: 0, antall[Utfall.RIKTIG_MED_HJELP] ?: 0, antall[Utfall.GALT] ?: 0)
    }

    fun oktFerdig(dag: LocalDate): Boolean = hendelser.any { it is Hendelse.Oktferdig && it.dag == dag }

    /** Den øvelsen det er lengst siden eleven fikk, på det nivået eleven sist brukte. */
    fun nesteOvelse(): Ovelse {
        val vist = hendelser.filterIsInstance<Hendelse.Ovelsesvar>()
        val type = Ovelsestype.entries.minBy { type -> vist.indexOfLast { it.type == type } }
        return type.paa(vist.lastOrNull()?.nivaa ?: Nivaa.EN)
    }

    /** Typene på nivået, med den det er lengst siden eleven fikk, først. */
    internal fun lengstSiden(kategori: Kategori, nivaa: Nivaa): List<Oppgavetype> {
        val svar = svar(kategori).toList()
        return Oppgavetype.typer(kategori, nivaa).sortedBy { type -> svar.indexOfLast { it.type == type } }
    }

    private fun svar(kategori: Kategori): Sequence<Hendelse.Svar> =
        hendelser.asSequence().filterIsInstance<Hendelse.Svar>().filter { it.type.kategori == kategori }
}
