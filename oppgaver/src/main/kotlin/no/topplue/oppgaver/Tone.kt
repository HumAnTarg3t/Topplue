package no.topplue.oppgaver

// Tørr humor i tilbakemeldingene. Den kommer i tillegg til forklaringen, aldri i stedet for den.
// Vi ler av appen og situasjonen, aldri av den som svarte. Den må virke for barn også.

/** Så mange svar er appen seriøs. Etterpå løsner den litt, og etter [LOESSLUPPEN] enda mer. */
private const val SERIOES = 10
private const val LOESSLUPPEN = 100

/** De første er milde. Resten kommer først når eleven kjenner appen. */
private class Replikker(val milde: List<String>, val torre: List<String>)

private val REPLIKKER = mapOf(
    Utfall.RIKTIG to Replikker(
        listOf("Helt etter boka.", "Den satt.", "Kalkulatoren føler seg litt overflødig.", "Appen nikker. Det er vanskelig å se, men den gjør det."),
        listOf(
            "Vi hadde konfetti klar, men den sitter fast i tollen.", "Dette går rett i årsrapporten.", "Ingen så det, men det skjedde.",
            "Appen er imponert. Den er riktignok lett å imponere.", "Appen later som om den visste det hele tida.", "Et sted sitter en lærer og smiler uten å vite hvorfor.",
        ),
    ),
    Utfall.RIKTIG_MED_HJELP to Replikker(
        listOf("Hint er lov. Det er derfor knappen er der.", "Godt samarbeid. Appen tar halve æren."),
        listOf("Hintet påstår at det bare var innom.", "Lagarbeid: Den ene løste oppgaven, og den andre var en app.", "Hintknappen er rørt. Den blir så sjelden takket."),
    ),
    Utfall.GALT to Replikker(
        listOf("Det er dette øving er til for.", "Feil er gratis her. Vi har sjekket prislista."),
        listOf(
            "Dette blir mellom deg og en app med lue.", "Appen bommer også. Den kaller det oppdateringer.",
            "Oppgaven er strengt tatt ikke så hyggelig, den heller.", "Vi skylder på oppgaven. Den er ikke her for å forsvare seg.",
        ),
    ),
)

/**
 * En kommentar til svaret eleven nettopp ga, eller null når appen bør holde munn. [antallSvar] er alle svarene til nå, og
 * avgjør både om det kommer noe og hva. Da står kommentaren stille mens skjermen vises.
 */
fun kommentar(utfall: Utfall, antallSvar: Int): String? {
    val torr = antallSvar >= LOESSLUPPEN
    val mellomrom = if (torr) 3 else 5
    if (antallSvar < SERIOES || antallSvar % mellomrom != 0) return null
    val replikker = REPLIKKER.getValue(utfall).let { if (torr) it.milde + it.torre else it.milde }
    return replikker[antallSvar / mellomrom % replikker.size]
}

private val HINTINNLEDNINGER = listOf("Et lite dytt:", "Du har ikke dette fra oss:", "Appen hvisker, så høyt den kan:", "Knappen ba om å få si dette:")

/** Står foran det første hintet av og til. Selve hintet er alltid seriøst. */
fun hintinnledning(antallSvar: Int): String? =
    if (antallSvar < SERIOES || antallSvar % 3 != 0) null else HINTINNLEDNINGER[antallSvar / 3 % HINTINNLEDNINGER.size]

private val OPP = listOf(
    "Konfettien kom seg endelig gjennom tollen.", "Lua tok av. Det skjer bare ved store anledninger.",
    "Appen jubler så høyt en app kan uten lyd.", "Det blir kake. Du må bare bake den selv.",
)
private val NED = listOf(
    "Vi hadde konfetti til overs. Én bit.", "Appen kaller det å ta fart.",
    "Lua tar det tyngre enn den trenger.", "Det blir ingen tale. Bare et lite sukk fra appen.",
)

/** Det figuren sier når eleven har gått opp eller ned et nivå. */
fun nivaakommentar(opp: Boolean, antallSvar: Int): String = (if (opp) OPP else NED).let { it[antallSvar / OPPGAVER_PER_RUNDE % it.size] }

/** Linja under resultatet av en runde eller økt. */
fun Runde.sluttkommentar(antallSvar: Int): String {
    val riktige = utfall.count { it != Utfall.GALT } * 10 / utfall.size
    val replikker = when (riktige) {
        10 -> listOf("Alt riktig. Nå har appen ingenting å rette på, og det er den ikke vant til.", "Ingen feil. Vi har lett.")
        in 7..9 -> listOf("Nesten alt satt. Resten sparer vi til en regnværsdag.", "Så nær at det nesten er irriterende.")
        in 4..6 -> listOf("Midt på treet. Utsikten er fin derfra.", "Halvveis er også et sted.")
        else -> listOf("Det var en motbakke. De er der for at det skal bli flatere senere.", "Runden er over. Det er det beste ved den.")
    }
    return replikker[antallSvar / OPPGAVER_PER_RUNDE % replikker.size]
}
