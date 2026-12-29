package no.topplue.oppgaver

import java.time.LocalDate
import java.time.LocalDateTime

/** Noe som har skjedd i appen. Alt appen husker om eleven, regnes ut fra listen over hendelser. */
sealed interface Hendelse {
    val dag: LocalDate

    /** [oppgave] er kjennemerket til oppgaven. Det mangler i svar fra før appen begynte å telle ulike oppgaver. */
    data class Svar(override val dag: LocalDate, val type: Oppgavetype, val utfall: Utfall, val oppgave: String? = null) : Hendelse

    /** Kategorien har fått nytt nivå, enten fordi eleven valgte det selv eller etter reglene i [Historikk.medNyeNivaaer]. */
    data class NyttNivaa(override val dag: LocalDate, val kategori: Kategori, val nivaa: Nivaa) : Hendelse

    /** En øvelse som ble vist. [gjort] er usann når den ble hoppet over. */
    data class Ovelsesvar(override val dag: LocalDate, val type: Ovelsestype, val nivaa: Nivaa, val gjort: Boolean) : Hendelse

    data class Sudokulost(override val dag: LocalDate, val storrelse: Sudokustorrelse, val hint: Int) : Hendelse

    /** Alle oppgavene i dagens økt er besvart. */
    data class Oktferdig(override val dag: LocalDate) : Hendelse

    /** Alle oppgavene i en runde fra én kategori er besvart. */
    data class Rundeferdig(override val dag: LocalDate) : Hendelse

    /** En oppgave er løst riktig på arket, med mellomregning og uten feil. */
    data class PaaArk(override val dag: LocalDate, val type: Oppgavetype) : Hendelse

    /** Eleven har fått beskjed om et nytt merke. */
    data class NyttMerke(override val dag: LocalDate, val merke: Merke) : Hendelse

    /** Lagres bare første gang. */
    data class Gjort(override val dag: LocalDate, val paafunn: Paafunn) : Hendelse
}

/** Noe eleven har gjort som ikke synes i svarene, men som gir et merke. Navnene lagres og må aldri endres. */
enum class Paafunn { MORGENFUGL, MATPAKKE, SVARET_42, NYSGJERRIG }

/** Det som skal huskes når eleven nettopp har svart på en oppgave i runden. */
internal fun Runde.hendelser(dag: LocalDate): List<Hendelse> = buildList {
    add(Hendelse.Svar(dag, oppgave.oppgavetype, utfall.last(), oppgave.kjennemerke))
    if (regnetPaaArk) add(Hendelse.PaaArk(dag, oppgave.oppgavetype))
    // Runden er ferdig når den siste oppgaven er besvart, også om eleven lukker appen før resultatet vises.
    if (utfall.size == oppgaver.size && !forLua) add(if (kategori == null) Hendelse.Oktferdig(dag) else Hendelse.Rundeferdig(dag))
}

private fun Runde.paafunn(naa: LocalDateTime): List<Paafunn> = buildList {
    if (naa.hour in 5..7) add(Paafunn.MORGENFUGL)
    if (naa.hour == 11) add(Paafunn.MATPAKKE)
    if (vurdering is Vurdering.Riktig && oppgave.svar == "42") add(Paafunn.SVARET_42)
}

/** Legger til det som skal huskes når eleven nettopp har svart på en oppgave i [runde]. */
fun Historikk.medSvar(runde: Runde, naa: LocalDateTime): Historikk {
    val dag = naa.toLocalDate()
    return runde.paafunn(naa).fold(runde.hendelser(dag).fold(this, Historikk::plus)) { h, paafunn -> h.medPaafunn(paafunn, dag) }
}

fun Historikk.medPaafunn(paafunn: Paafunn, dag: LocalDate): Historikk = if (harGjort(paafunn)) this else this + Hendelse.Gjort(dag, paafunn)

internal fun Historikk.harGjort(paafunn: Paafunn): Boolean = hendelser.any { it is Hendelse.Gjort && it.paafunn == paafunn }

/** Én linje i filen på telefonen. */
fun Hendelse.tilLinje(): String = when (this) {
    is Hendelse.Svar -> listOfNotNull("svar", dag, type.id, utfall, oppgave)
    is Hendelse.NyttNivaa -> listOf("nivaa", dag, kategori, nivaa)
    is Hendelse.Ovelsesvar -> listOf("ovelse", dag, type, nivaa, gjort)
    is Hendelse.Sudokulost -> listOf("sudoku", dag, storrelse, hint)
    is Hendelse.Oktferdig -> listOf("okt", dag)
    is Hendelse.Rundeferdig -> listOf("runde", dag)
    is Hendelse.PaaArk -> listOf("ark", dag, type.id)
    is Hendelse.NyttMerke -> listOf("merke", dag, merke.id)
    is Hendelse.Gjort -> listOf("gjort", dag, paafunn)
}.joinToString(";")

/** Null når linjen er skadet eller kommer fra en nyere utgave av appen. */
fun lesHendelse(linje: String): Hendelse? = runCatching {
    val felt = linje.split(";")
    val dag = LocalDate.parse(felt[1])
    when (felt[0] to felt.size) {
        "svar" to 4 -> Hendelse.Svar(dag, Oppgavetype.med(felt[2])!!, Utfall.valueOf(felt[3]))
        "svar" to 5 -> Hendelse.Svar(dag, Oppgavetype.med(felt[2])!!, Utfall.valueOf(felt[3]), felt[4])
        "nivaa" to 4 -> Hendelse.NyttNivaa(dag, Kategori.valueOf(felt[2]), Nivaa.valueOf(felt[3]))
        "ovelse" to 5 -> Hendelse.Ovelsesvar(dag, Ovelsestype.valueOf(felt[2]), Nivaa.valueOf(felt[3]), felt[4].toBooleanStrict())
        "sudoku" to 4 -> Hendelse.Sudokulost(dag, Sudokustorrelse.valueOf(felt[2]), felt[3].toInt())
        "okt" to 2 -> Hendelse.Oktferdig(dag)
        "runde" to 2 -> Hendelse.Rundeferdig(dag)
        "ark" to 3 -> Hendelse.PaaArk(dag, Oppgavetype.med(felt[2])!!)
        "merke" to 3 -> Hendelse.NyttMerke(dag, Merke.med(felt[2])!!)
        "gjort" to 3 -> Hendelse.Gjort(dag, Paafunn.valueOf(felt[2]))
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

/** Nivået i en kategori rett før og rett etter at runden ble gjort opp. */
data class Nivaaendring(val kategori: Kategori, val foer: Nivaa, val naa: Nivaa) {
    val opp: Boolean get() = naa > foer
    val ned: Boolean get() = naa < foer
}

/** «Opp til nivå 2 i Hoderegning og Tallrekker». Alle i lista har gått samme vei. */
fun List<Nivaaendring>.overskrift(): String {
    val nivaa = map { it.naa }.distinct().singleOrNull()?.let { "til nivå ${it.nummer}" } ?: "et nivå"
    return "${if (first().opp) "Opp" else "Ned"} $nivaa i ${ramseOpp(map { it.kategori.navn })}"
}

/**
 * Nivåene i kategoriene [runde] hadde oppgaver fra, med dem som gikk opp, øverst, og så dem som gikk ned. [foer] og [naa] er historikken før og etter [Historikk.medNyeNivaaer].
 * Svar på oppgaven for lua teller også, så en kategori utenfor runden kan ha fått nytt nivå. Den er med når den har det.
 */
fun nivaaendringer(runde: Runde, foer: Historikk, naa: Historikk): List<Nivaaendring> {
    val iRunden = runde.oppgaver.map { it.oppgavetype.kategori }.toSet()
    return Kategori.entries.map { Nivaaendring(it, foer.nivaa(it), naa.nivaa(it)) }
        .filter { it.kategori in iRunden || it.foer != it.naa }
        .sortedWith(compareBy({ it.naa == it.foer }, { it.ned }))
}

/** Dagene det går før en oppgavetype kommer tilbake. */
private val PAUSER = listOf(1L, 3L, 7L)
private const val RIKTIGE_FOR_AA_GAA_UT = 2
internal const val SISTE_SVAR = 5
internal const val RIKTIGE_FOR_AA_GAA_OPP = 4
private const val GALE_FOR_AA_GAA_NED = 3

data class Historikk(val hendelser: List<Hendelse> = emptyList()) {
    operator fun plus(ny: Hendelse) = Historikk(hendelser + ny)

    val antallSvar: Int get() = hendelser.count { it is Hendelse.Svar }

    /** Hvor mange ganger dagens økt er gjort ferdig. */
    val antallOkter: Int get() = hendelser.count { it is Hendelse.Oktferdig }

    fun harSvart(kategori: Kategori): Boolean = svar(kategori).any()

    fun nivaa(kategori: Kategori): Nivaa =
        (hendelser.lastOrNull { it is Hendelse.NyttNivaa && it.kategori == kategori } as Hendelse.NyttNivaa?)?.nivaa ?: Nivaa.EN

    /** Nivået på forsiden: snittet i kategoriene som kan komme i dagens økt, rundet av til et helt nivå. */
    fun samletNivaa(medTrafikk: Boolean): Nivaa {
        val nivaaer = oktkategorier(medTrafikk).map { nivaa(it).nummer }
        val avrundet = (nivaaer.sum() * 2 + nivaaer.size) / (nivaaer.size * 2)
        return Nivaa.entries.first { it.nummer == avrundet }
    }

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

    /** Oppgavetypene eleven øver på i dagens økt, med den som kommer først, øverst. */
    fun repetisjoner(medTrafikk: Boolean = false): List<Repetisjon> =
        gjennomgaaRepetisjoner().first.filter { it.type.kategori in oktkategorier(medTrafikk) }.sortedBy { it.neste }

    /** Hvor mange ganger en oppgavetype eleven hadde bommet på, har gått ut av repetisjonen. */
    internal fun ferdigOvd(): Int = gjennomgaaRepetisjoner().second

    /** De som er igjen, og antallet som er ferdige. */
    private fun gjennomgaaRepetisjoner(): Pair<Collection<Repetisjon>, Int> {
        val aktive = mutableMapOf<Oppgavetype, Repetisjon>()
        var ferdige = 0
        for (svar in hendelser) if (svar is Hendelse.Svar) {
            val gammel = aktive[svar.type]
            val ny = if (svar.utfall == Utfall.GALT) Repetisjon(svar.type, svar.dag.plusDays(PAUSER.first()), 0, 0) else gammel?.etterRiktig(svar)
            if (ny != null) aktive[svar.type] = ny else if (aktive.remove(svar.type) != null) ferdige++
        }
        return aktive.values to ferdige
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

    internal fun svar(kategori: Kategori): Sequence<Hendelse.Svar> =
        hendelser.asSequence().filterIsInstance<Hendelse.Svar>().filter { it.type.kategori == kategori }
}
