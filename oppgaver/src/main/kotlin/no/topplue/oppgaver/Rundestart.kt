package no.topplue.oppgaver

import java.time.Duration
import java.time.LocalDateTime
import kotlin.random.Random

/** Så lenge kan man være borte og likevel fortsette der man slapp. */
private const val TIMER_TIL_GLEMT = 12

/** Skiller feltene i det som lagres. Kan ikke skrives av eleven, og finnes ikke i noen svar. */
private const val FELTSKILLE = "\n"

/** Om noe som begynte [start], er nytt nok til at eleven vil fortsette på det. */
private fun kanFortsette(start: LocalDateTime, naa: LocalDateTime) = Duration.between(start, naa).toHours() in 0 until TIMER_TIL_GLEMT

/**
 * Det som skal til for å lage en runde på nytt når Android har lukket appen midt i den.
 * Oppgavene blir de samme fordi [fro] er det samme, og svarene som er gitt, står i historikken.
 * [kategori] og [nivaa] er null i dagens økt.
 */
data class Rundestart(
    val tid: LocalDateTime,
    val fro: Long,
    val kategori: Kategori?,
    val nivaa: Nivaa?,
    val medTrafikk: Boolean,
    /** Så mange hendelser var det i historikken da runden begynte. */
    val hendelser: Int,
) {
    fun lag(historikk: Historikk): Runde {
        val foer = Historikk(historikk.hendelser.take(hendelser))
        return if (kategori == null || nivaa == null) {
            dagensOkt(foer, tid.toLocalDate(), Random(fro), medTrafikk)
        } else {
            Runde.ny(kategori, nivaa, Random(fro), foer)
        }
    }

    fun tilTekst(runde: Runde): String =
        listOf(tid, fro, kategori ?: "", nivaa ?: "", medTrafikk, hendelser, runde.fingeravtrykk).joinToString(FELTSKILLE)

    /** Runden slik den var, eller null når den er for gammel eller ikke lenger passer med historikken. [oppgave] er det [Runde.tilTekst] ga. */
    private fun fortsett(historikk: Historikk, naa: LocalDateTime, oppgave: String, fingeravtrykk: Int): Paabegynt? {
        if (!kanFortsette(tid, naa) || hendelser > historikk.hendelser.size) return null
        val ny = lag(historikk)
        val siden = historikk.hendelser.drop(hendelser)
        val svar = siden.filterIsInstance<Hendelse.Svar>()
        // Etter en oppdatering kan oppgavene være endret. Da begynner vi heller på nytt.
        if (ny.fingeravtrykk != fingeravtrykk || svar.map { it.oppgave } != ny.oppgaver.take(svar.size).map { it.kjennemerke }) return null
        val besvart = ny.copy(utfall = svar.map { it.utfall })
        val (runde, inndata) = besvart.medPaabegynt(oppgave) ?: (besvart to "")
        if (runde.ferdig) return null
        val pause = kategori == null && !runde.besvart && runde.utfall.size == PAUSE_ETTER && siden.none { it is Hendelse.Ovelsesvar }
        return Paabegynt(this, runde, inndata, pause)
    }

    companion object {
        /** Leser det [Rundestart.tilTekst] og [Runde.tilTekst] ga. Gir null når det ikke er noe å fortsette på. */
        fun fortsett(start: String, oppgave: String, historikk: Historikk, naa: LocalDateTime): Paabegynt? = runCatching {
            val felt = start.split(FELTSKILLE)
            Rundestart(
                tid = LocalDateTime.parse(felt[0]),
                fro = felt[1].toLong(),
                kategori = felt[2].ifEmpty { null }?.let(Kategori::valueOf),
                nivaa = felt[3].ifEmpty { null }?.let(Nivaa::valueOf),
                medTrafikk = felt[4].toBooleanStrict(),
                hendelser = felt[5].toInt(),
            ).fortsett(historikk, naa, oppgave, felt[6].toInt())
        }.getOrNull()
    }
}

/** En runde eleven var midt i. [pause] er sann når øvelsen midt i økta skulle vises. */
data class Paabegynt(val start: Rundestart, val runde: Runde, val inndata: String, val pause: Boolean)

/** Er likt bare når alle oppgavene og alternativene er de samme. Regnes ut av tekst, for den er lik hver gang appen starter. */
private val Runde.fingeravtrykk: Int get() = oppgaver.joinToString { it.noekkel + it.form }.hashCode()

/** Det eleven har gjort på oppgaven som vises, så det kan hentes fram igjen. */
fun Runde.tilTekst(inndata: String): String = listOf(indeks, antallHint, inndata, paabegynt?.tilTekst().orEmpty()).joinToString(FELTSKILLE)

/** Runden med det eleven hadde gjort på oppgaven, og det som var skrevet. Null når [tekst] ikke passer til runden. */
private fun Runde.medPaabegynt(tekst: String): Pair<Runde, String>? = runCatching {
    val (nr, hint, inndata, ark) = tekst.split(FELTSKILLE, limit = 4)
    // Er oppgaven besvart, sjekker vi svaret en gang til, så forklaringen kommer fram igjen.
    val foer = copy(utfall = utfall.take(nr.toInt()), antallHint = hint.toInt().coerceIn(0, ANTALL_HINT))
    val medArk = foer.copy(paabegynt = if (ark.isEmpty()) null else foer.oppgave.ark?.hentFram(ark))
    when (nr.toInt()) {
        utfall.size -> medArk to inndata
        utfall.size - 1 -> medArk.svar(inndata).takeIf { it.utfall == utfall }?.let { it to inndata }
        else -> null
    }
}.getOrNull()

/** Det som skal til for å fortsette på øvelsene. */
fun Nivaa.ovelsesstart(historikk: Historikk, naa: LocalDateTime): String = listOf(naa, name, historikk.hendelser.size).joinToString(FELTSKILLE)

/** Øvelsene der man slapp, eller null når det ikke er noe å fortsette på. */
fun fortsettBevegelse(start: String, historikk: Historikk, naa: LocalDateTime): Bevegelsesrunde? = runCatching {
    val (tid, nivaa, hendelser) = start.split(FELTSKILLE)
    if (!kanFortsette(LocalDateTime.parse(tid), naa)) return null
    historikk.hendelser.drop(hendelser.toInt()).filterIsInstance<Hendelse.Ovelsesvar>()
        .fold(Bevegelsesrunde(Nivaa.valueOf(nivaa))) { runde, svar -> if (svar.gjort) runde.gjort() else runde.hoppOver() }
        .takeIf { !it.ferdig }
}.getOrNull()
