package no.topplue.oppgaver

/** Det man teller. Det er ingen klokke, så man teller selv. */
enum class Telling(private val en: String, private val flere: String) {
    GANGER("gang", "ganger"),
    GANGER_PER_BEIN("gang på hvert bein", "ganger på hvert bein"),
    PUST_PER_BEIN("rolig pust på hvert bein", "rolige pust på hvert bein"),
    ;

    fun tekst(antall: Int): String = "$antall ${if (antall == 1) en else flere}"
}

/**
 * En kort øvelse uten utstyr. Appen kan ikke se om den er gjort riktig, så den gir aldri riktig eller galt.
 *
 * [steg] 1 og 2 er de to stillingene i [tegning]. [lettere] vises bare når man ber om det.
 */
data class Ovelse(
    val type: Ovelsestype,
    val nivaa: Nivaa,
    val navn: String,
    val antall: Int,
    val telling: Telling,
    val steg: List<String>,
    val husk: String,
    val lettere: String,
    val tegning: Tegning,
) {
    val mengde: String get() = telling.tekst(antall)
}

/** De fem øvelsene, i den rekkefølgen de kommer. Beina får hvile mens armene jobber. */
enum class Ovelsestype(private val lag: (Ovelsestype, Nivaa) -> Ovelse) {
    KNEBOY(::kneboy),
    ARMHEVINGER(::armhevinger),
    TAAHEV(::taahev),
    UTFALL(::utfall),
    ETT_BEIN(::ettBein),
    ;

    fun paa(nivaa: Nivaa): Ovelse = lag(this, nivaa)
}

/** Det man møter på nivået, til nivåvalget. */
fun Nivaa.bevegelse(): String = when (this) {
    Nivaa.EN -> "Færrest ganger, og armhevinger mot en vegg"
    Nivaa.TO -> "Flere ganger, og armhevinger på knærne"
    Nivaa.TRE -> "Flest ganger, armhevinger på tærne og balanse med lukkede øyne"
}

/** Sies før øvelsene, og kort på hver øvelse. */
const val STOPPREGEL = "Stopp hvis det gjør vondt. Blir du svimmel eller får vondt i brystet, må du snakke med lege før du prøver igjen."
const val STOPPREGEL_KORT = "Stopp hvis det gjør vondt."

/** Én gjennomgang av de fem øvelsene. Å hoppe over gir ingen minus. */
data class Bevegelsesrunde(val nivaa: Nivaa, private val gjennomfort: List<Boolean> = emptyList(), private val avsluttet: Boolean = false) {
    val ovelser: List<Ovelse> = Ovelsestype.entries.map { it.paa(nivaa) }
    val nummer: Int get() = gjennomfort.size + 1
    val ferdig: Boolean get() = avsluttet || gjennomfort.size == ovelser.size
    val ovelse: Ovelse get() = ovelser[gjennomfort.size]
    val gjorte: List<Ovelse> get() = ovelser.zip(gjennomfort).filter { it.second }.map { it.first }

    fun gjort(): Bevegelsesrunde = neste(true)

    fun hoppOver(): Bevegelsesrunde = neste(false)

    fun avslutt(): Bevegelsesrunde = copy(avsluttet = true)

    private fun neste(gjort: Boolean) = if (ferdig) this else copy(gjennomfort = gjennomfort + gjort)
}

private fun Nivaa.velg(en: Int, to: Int, tre: Int): Int = when (this) { Nivaa.EN -> en; Nivaa.TO -> to; Nivaa.TRE -> tre }

private fun kneboy(type: Ovelsestype, nivaa: Nivaa) = Ovelse(
    type, nivaa, "Knebøy", nivaa.velg(5, 10, 15), Telling.GANGER,
    steg = listOf(
        "Stå med hoftebredde mellom føttene.",
        "Bøy knærne og senk deg rolig, som om du skal sette deg på en stol.",
        "Skyv deg opp igjen.",
    ),
    husk = "Hold ryggen rett. Knærne peker samme vei som tærne.",
    lettere = "Bruk en ekte stol. Sett deg rolig ned, og reis deg opp igjen.",
    tegning = kneboytegning,
)

private fun armhevinger(type: Ovelsestype, nivaa: Nivaa) = when (nivaa) {
    Nivaa.EN -> Ovelse(
        type, nivaa, "Armhevinger mot en vegg", 5, Telling.GANGER,
        steg = listOf(
            "Stå et lite skritt fra veggen. Sett hendene på veggen i skulderhøyde.",
            "Bøy albuene og senk kroppen rolig mot veggen.",
            "Skyv deg ut igjen til armene er strake.",
        ),
        husk = "Hold kroppen strak fra hodet til føttene.",
        lettere = "Stå litt nærmere veggen.",
        tegning = veggtegning,
    )
    Nivaa.TO -> Ovelse(
        type, nivaa, "Armhevinger på knærne", 5, Telling.GANGER,
        steg = listOf(
            "Sett knærne i gulvet, og hendene i gulvet rett under skuldrene.",
            "Bøy albuene og senk deg rolig så langt du klarer.",
            "Skyv deg opp igjen.",
        ),
        husk = "Hold kroppen strak fra hodet til knærne. Ikke svai i ryggen.",
        lettere = "Gjør armhevingene mot en vegg.",
        tegning = knetegning,
    )
    Nivaa.TRE -> Ovelse(
        type, nivaa, "Armhevinger på tærne", 5, Telling.GANGER,
        steg = listOf(
            "Støtt deg på tærne, og på hendene rett under skuldrene.",
            "Bøy albuene og senk deg rolig så langt du klarer.",
            "Skyv deg opp igjen.",
        ),
        husk = "Hold kroppen strak fra hodet til hælene. Ikke svai i ryggen.",
        lettere = "Sett knærne i gulvet.",
        tegning = taategning,
    )
}

private fun taahev(type: Ovelsestype, nivaa: Nivaa) = Ovelse(
    type, nivaa, "Tåhev", nivaa.velg(10, 15, 20), Telling.GANGER,
    steg = listOf(
        "Stå med hoftebredde mellom føttene. Støtt deg til en stol eller en vegg hvis du trenger det.",
        "Løft hælene til du står på tå, og vent litt på toppen.",
        "Senk hælene rolig ned igjen.",
    ),
    husk = "Bruk støtten til å holde balansen, men ikke len deg på den.",
    lettere = "Stå bak en stol, og hold begge hendene på stolryggen.",
    tegning = taahevtegning,
)

private fun utfall(type: Ovelsestype, nivaa: Nivaa) = Ovelse(
    type, nivaa, "Utfall", nivaa.velg(3, 5, 8), Telling.GANGER_PER_BEIN,
    steg = listOf(
        "Stå oppreist, og ta et langt skritt fram.",
        "Når du står stødig, bøyer du begge knærne så det bakerste kneet kommer nærmere gulvet.",
        "Skyv deg tilbake med det fremste beinet.",
    ),
    husk = "Hold ryggen rett, og det fremste kneet over foten.",
    lettere = "Ta et kortere skritt, og støtt deg til en stol eller en vegg.",
    tegning = utfalltegning,
)

private fun ettBein(type: Ovelsestype, nivaa: Nivaa) = if (nivaa == Nivaa.TRE) {
    Ovelse(
        type, nivaa, "Stå på ett bein med lukkede øyne", 3, Telling.PUST_PER_BEIN,
        steg = listOf(
            "Stå ved en vegg, så du har noe å støtte deg til.",
            "Løft den ene foten rolig fra gulvet. Lukk øynene når du står stødig.",
            "Tell rolige pust. Åpne så øynene, sett foten ned og bytt bein.",
        ),
        husk = "Støtt deg til veggen med en gang du blir ustø.",
        lettere = "Hold øynene åpne.",
        tegning = lukkedeOynetegning,
    )
} else {
    Ovelse(
        type, nivaa, "Stå på ett bein", nivaa.velg(3, 6, 0), Telling.PUST_PER_BEIN,
        steg = listOf(
            "Stå ved en vegg eller en stol, så du har noe å støtte deg til.",
            "Løft den ene foten rolig fra gulvet.",
            "Tell rolige pust. Sett så foten ned og bytt bein.",
        ),
        husk = "Støtt deg så lite du kan, men støtt deg når du trenger det.",
        lettere = "Hold fingertuppene på veggen eller stolen hele tiden.",
        tegning = ettBeintegning,
    )
}
