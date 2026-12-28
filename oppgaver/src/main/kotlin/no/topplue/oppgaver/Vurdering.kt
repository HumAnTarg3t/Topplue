package no.topplue.oppgaver

sealed interface Vurdering {
    data object Riktig : Vurdering

    /** [forklaring] er null når vi ikke kjenner igjen feilen. Da skal appen ikke gjette på årsaken. */
    data class Galt(val forklaring: String?) : Vurdering

    data object IkkeEtTall : Vurdering
}

fun Oppgave.vurder(tekst: String): Vurdering {
    val tall = lesTall(tekst) ?: return Vurdering.IkkeEtTall
    if (tall.compareTo(svar) == 0) return Vurdering.Riktig
    return Vurdering.Galt(kjenteFeil.firstOrNull { it.svar.compareTo(tall) == 0 }?.forklaring)
}
