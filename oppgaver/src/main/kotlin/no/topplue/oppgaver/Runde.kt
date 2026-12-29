package no.topplue.oppgaver

import kotlin.random.Random

const val OPPGAVER_PER_RUNDE = 10
const val ANTALL_HINT = 3

enum class Utfall { RIKTIG, RIKTIG_MED_HJELP, GALT }

/**
 * Tilstanden i en runde. Uforanderlig: hver handling gir en ny runde.
 * [kategori] og [nivaa] er null i dagens økt, der oppgavene er blandet.
 */
data class Runde(
    val kategori: Kategori?,
    val nivaa: Nivaa?,
    val oppgaver: List<Oppgave>,
    val utfall: List<Utfall> = emptyList(),
    val antallHint: Int = 0,
    val vurdering: Vurdering? = null,
    internal val paabegynt: Utregning? = null,
    /** Én oppgave for å få tilbake lua på forsiden. Svaret teller som andre svar, men det er ingen hel runde. */
    val forLua: Boolean = false,
) {
    /** Er oppgaven besvart, peker vi fortsatt på den til eleven går videre. */
    val indeks: Int get() = if (besvart) utfall.size - 1 else utfall.size
    val besvart: Boolean get() = vurdering is Vurdering.Riktig || vurdering is Vurdering.Galt
    val ferdig: Boolean get() = !besvart && utfall.size == oppgaver.size
    val oppgave: Oppgave get() = oppgaver[indeks]

    /** Arket med det eleven har skrevet. Null når oppgaven ikke har noe ark. */
    val utregning: Utregning? get() = paabegynt ?: oppgave.ark?.tomt()

    /** Sann når eleven nettopp har svart riktig på arket, og viser en mellomregning uten feil. */
    internal val regnetPaaArk: Boolean get() = vurdering is Vurdering.Riktig && paabegynt?.let { it.harMellomregning && it.feil == null } == true

    fun regn(handling: (Utregning) -> Utregning): Runde =
        if (besvart || ferdig) this else copy(paabegynt = utregning?.let(handling))

    fun visHint(): Runde =
        if (besvart || antallHint == ANTALL_HINT) this else copy(antallHint = antallHint + 1)

    fun svar(tekst: String): Runde {
        if (besvart || ferdig) return this
        return when (val ny = oppgave.vurder(tekst)) {
            Vurdering.Ufullstendig -> copy(vurdering = ny)
            is Vurdering.Riktig -> copy(
                vurdering = utregningenMed(tekst)?.feil?.let {
                    Vurdering.Riktig("Men det er en feil i utregningen. ${it.forklaring}", it.ruter)
                } ?: ny,
                utfall = utfall + if (antallHint == 0 && paabegynt?.brukteHjelp != true) Utfall.RIKTIG else Utfall.RIKTIG_MED_HJELP,
            )
            is Vurdering.Galt -> copy(vurdering = medUtregning(ny, tekst), utfall = utfall + Utfall.GALT)
        }
    }

    /**
     * Har eleven regnet på arket, peker vi på den første feilen der. Står bare svaret der,
     * forklarer en kjent feil mer enn det første gale sifferet.
     */
    private fun medUtregning(galt: Vurdering.Galt, tekst: String): Vurdering.Galt {
        val utregning = utregningenMed(tekst) ?: return galt
        val feil = utregning.feil?.let { Vurdering.Galt(it.forklaring, it.ruter) } ?: return galt
        return if (utregning.harMellomregning || galt.forklaring == null) feil else galt.copy(ruter = feil.ruter)
    }

    /** Arket, hvis det er svaret på arket som blir sjekket. */
    private fun utregningenMed(svar: String): Utregning? = paabegynt?.takeIf { it.svar == svar }

    fun neste(): Runde = if (besvart) copy(vurdering = null, antallHint = 0, paabegynt = null) else this

    companion object {
        fun ny(kategori: Kategori, nivaa: Nivaa, random: Random = Random.Default, historikk: Historikk = Historikk()) =
            Runde(kategori, nivaa, kategori.lagOppgaver(nivaa, OPPGAVER_PER_RUNDE, random, historikk.losteOppgaver()))
    }
}
