package no.topplue.oppgaver

sealed interface Vurdering {
    data object Riktig : Vurdering

    /** [forklaring] er null når vi ikke kjenner igjen feilen. Da skal appen ikke gjette på årsaken. */
    data class Galt(val forklaring: String?) : Vurdering

    /** Svaret er tomt eller ikke skrevet ferdig, og bruker derfor ikke opp oppgaven. */
    data object Ufullstendig : Vurdering
}

fun Oppgave.vurder(tekst: String): Vurdering {
    val gitt = when (form) {
        Svarform.Tall -> lesTall(tekst)?.norsk()
        is Svarform.Valg -> tekst.takeIf { it in form.alternativer }
        is Svarform.Rekkefolge -> tekst.takeIf { it.split(SKILLETEGN).size == form.ord.size }
    } ?: return Vurdering.Ufullstendig
    if (gitt == svar) return Vurdering.Riktig
    return Vurdering.Galt(kjenteFeil.firstOrNull { it.svar == gitt }?.forklaring)
}
