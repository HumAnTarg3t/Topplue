package no.topplue.oppgaver

import kotlin.random.Random

const val OPPGAVER_PER_RUNDE = 10
const val ANTALL_HINT = 3

enum class Utfall { RIKTIG, RIKTIG_MED_HINT, GALT }

/** Tilstanden i en runde. Uforanderlig: hver handling gir en ny runde. */
data class Runde(
    val kategori: Kategori,
    val nivaa: Nivaa,
    val oppgaver: List<Oppgave>,
    val utfall: List<Utfall> = emptyList(),
    val antallHint: Int = 0,
    val vurdering: Vurdering? = null,
) {
    /** Er oppgaven besvart, peker vi fortsatt på den til eleven går videre. */
    val indeks: Int get() = if (besvart) utfall.size - 1 else utfall.size
    val besvart: Boolean get() = vurdering is Vurdering.Riktig || vurdering is Vurdering.Galt
    val ferdig: Boolean get() = !besvart && utfall.size == oppgaver.size
    val oppgave: Oppgave get() = oppgaver[indeks]

    fun visHint(): Runde =
        if (besvart || antallHint == ANTALL_HINT) this else copy(antallHint = antallHint + 1)

    fun svar(tekst: String): Runde {
        if (besvart || ferdig) return this
        return when (val ny = oppgave.vurder(tekst)) {
            Vurdering.Ufullstendig -> copy(vurdering = ny)
            Vurdering.Riktig -> copy(
                vurdering = ny,
                utfall = utfall + if (antallHint == 0) Utfall.RIKTIG else Utfall.RIKTIG_MED_HINT,
            )
            is Vurdering.Galt -> copy(vurdering = ny, utfall = utfall + Utfall.GALT)
        }
    }

    fun neste(): Runde = if (besvart) copy(vurdering = null, antallHint = 0) else this

    companion object {
        fun ny(kategori: Kategori, nivaa: Nivaa, random: Random = Random.Default) =
            Runde(kategori, nivaa, kategori.lagOppgaver(nivaa, OPPGAVER_PER_RUNDE, random))
    }
}
