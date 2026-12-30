package no.topplue.oppgaver

sealed interface Vurdering {
    /**
     * [merknad] er et tips, for eksempel at brøken kan forkortes.
     * [ruter] er plassen til en feil i utregningen på arket. Svaret er riktig likevel.
     */
    data class Riktig(val merknad: String? = null, val ruter: List<Rute> = emptyList()) : Vurdering

    /**
     * [forklaring] er null når vi ikke kjenner igjen feilen. Da skal appen ikke gjette på årsaken.
     * [ruter] er plassen til feilen når den ble funnet i utregningen på arket. [bilde] hører til forklaringen.
     */
    data class Galt(val forklaring: String?, val ruter: List<Rute> = emptyList(), val bilde: Forklaringsbilde? = null) : Vurdering

    /** Svaret er tomt eller ikke skrevet ferdig, og bruker derfor ikke opp oppgaven. */
    data object Ufullstendig : Vurdering
}

fun Oppgave.vurder(tekst: String): Vurdering = when (form) {
    is Svarform.Tall -> vurderTall(tekst)
    is Svarform.Valg -> vurderTekst(tekst, ferdig = tekst in form.alternativer)
    is Svarform.Tekst -> vurderOrd(tekst, form.ogsaaRiktig)
    is Svarform.Ulikhet -> vurderUlikhet(tekst)
    is Svarform.Rekkefolge -> vurderTekst(tekst, ferdig = tekst.split(SKILLETEGN).size == form.ord.size)
}

private fun Oppgave.vurderTekst(tekst: String, ferdig: Boolean): Vurdering = when {
    !ferdig -> Vurdering.Ufullstendig
    tekst == svar -> Vurdering.Riktig()
    else -> kjenteFeil.firstOrNull { it.svar == tekst }.let { Vurdering.Galt(it?.forklaring, bilde = it?.bilde) }
}

/** Er bare én bokstav feil, sier vi hvilken. */
private fun Oppgave.vurderOrd(tekst: String, ogsaaRiktig: List<String>): Vurdering = when (tekst) {
    "" -> Vurdering.Ufullstendig
    in ogsaaRiktig -> Vurdering.Riktig("«${storForbokstav(tekst)}» er også riktig.")
    else -> when (val vurdering = vurderTekst(tekst, ferdig = true)) {
        is Vurdering.Galt -> vurdering.copy(forklaring = vurdering.forklaring ?: (listOf(svar) + ogsaaRiktig).firstNotNullOfOrNull { stavefeil(tekst, it) })
        else -> vurdering
    }
}

/** Godtar også −3 < x når svaret er x > −3. */
private fun Oppgave.vurderUlikhet(tekst: String): Vurdering {
    val gitt = lesLosning(tekst) ?: return Vurdering.Ufullstendig
    if (gitt == lesLosning(svar)) return Vurdering.Riktig()
    return Vurdering.Galt(kjenteFeil.firstOrNull { lesLosning(it.svar) == gitt }?.forklaring)
}

/** Sammenligner verdien, så 2,50 er like riktig som 2,5, og 2/4 like riktig som 1/2. */
private fun Oppgave.vurderTall(tekst: String): Vurdering {
    val gitt = lesBrok(tekst) ?: return Vurdering.Ufullstendig
    if (gitt != lesBrok(svar)) return Vurdering.Galt(kjenteFeil.firstOrNull { lesBrok(it.svar) == gitt }?.forklaring)
    val kanForkortes = '/' in tekst && tekst != svar
    return Vurdering.Riktig(if (kanForkortes) "$tekst kan forkortes til $svar." else null)
}
