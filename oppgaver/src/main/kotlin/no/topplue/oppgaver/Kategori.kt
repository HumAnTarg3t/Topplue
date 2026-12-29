package no.topplue.oppgaver

import kotlin.random.Random

enum class Kategori(
    val navn: String,
    val beskrivelse: String,
    private val innhold: Map<Nivaa, String>,
    private val lagere: Map<Nivaa, List<Oppgavelager>>,
) {
    MATTE(
        "Matte", "Brøk, prosent, potenser og likninger",
        mapOf(
            Nivaa.EN to "Negative tall, regnerekkefølge, prosent og enkel brøk",
            Nivaa.TO to "Brøk, avslag, primtall, potenser og enkle likninger",
            Nivaa.TRE to "Større likninger, ulikheter, potensregler og gammel pris",
        ),
        matte,
    ),
    HODEREGNING(
        "Hoderegning", "Pluss, minus, gange og dele",
        mapOf(
            Nivaa.EN to "Pluss og minus til 100, og gangetabellen",
            Nivaa.TO to "Tresifrede tall, større gangestykker, deling og overslag",
            Nivaa.TRE to "Desimaltall, tall nær 100, deler av tall og overslag på priser",
        ),
        hoderegning,
    ),
    TALLREKKER(
        "Tallrekker", "Finn mønsteret og neste tall",
        mapOf(
            Nivaa.EN to "Like store hopp, oppover og nedover",
            Nivaa.TO to "Hopp som vokser, og tall som dobles",
            Nivaa.TRE to "Kvadrattall, og to regler på skift",
        ),
        tallrekker,
    ),
    FUNKSJONER(
        "Funksjoner", "Formler, grafer og rette linjer",
        mapOf(
            Nivaa.EN to "Koordinater, lese av en graf, og sette inn et tall for x",
            Nivaa.TO to "Stigningstall og konstantledd, og finne formelen til en situasjon",
            Nivaa.TRE to "Nullpunkt, skjæringspunkt, og fra graf til formel",
        ),
        funksjoner,
    ),
    MAAL(
        "Mål og tid", "Meter, liter, kilo og klokka",
        mapOf(
            Nivaa.EN to "Gjøre om hele tall, og lese klokka",
            Nivaa.TO to "Gjøre om desimaltall, digital klokke, og regne fram i tid",
            Nivaa.TRE to "To enheter i samme tall, og tiden mellom to klokkeslett",
        ),
        maalOgTid,
    ),
    NORSK(
        "Norsk", "Skrivemåte, stavelser og nye ord",
        mapOf(
            Nivaa.EN to "Antall stavelser, og enkel eller dobbel konsonant",
            Nivaa.TO to "Ett ord eller to, kj og sj, et eller en, og for eller får",
            Nivaa.TRE to "Og eller å, to betydninger, og nye ord",
        ),
        norsk,
    ),
    ORDLOGIKK(
        "Ordlogikk", "Ord som hører sammen, og ord som ikke gjør det",
        mapOf(
            Nivaa.EN to "Finn ordet som ikke passer inn, og et ord som dekker alle",
            Nivaa.TO to "Motsatte ord, og ord som betyr nesten det samme",
            Nivaa.TRE to "Ordpar, og ord som passer på to plasser",
        ),
        ordlogikk,
    ),
    ENGELSK(
        "Engelsk", "Oversette, stave og bøye engelske ord",
        mapOf(
            Nivaa.EN to "Oversette vanlige ord begge veier",
            Nivaa.TO to "Staving, flertall, og a eller an",
            Nivaa.TRE to "Uregelrette ord, og ord som lurer nordmenn",
        ),
        engelsk,
    ),
    MAANEDER(
        "Måneder", "Finn måneden før eller etter",
        mapOf(
            Nivaa.EN to "Måneden rett før og rett etter",
            Nivaa.TO to "Flere måneder fram i samme år",
            Nivaa.TRE to "Bakover, og forbi årsskiftet",
        ),
        maaneder,
    ),
    KALENDER(
        "Kalender", "Datoer, uker og skuddår",
        mapOf(
            Nivaa.EN to "Dager i måneden, datoer med tall, og lese kalenderen",
            Nivaa.TO to "Dager og uker fram, ukenummer og skuddår",
            Nivaa.TRE to "Dager mellom to datoer, uke 1, og samme dag neste år",
        ),
        kalender,
    ),
    ALFABET(
        "Alfabet", "Bokstaver og alfabetisk rekkefølge",
        mapOf(
            Nivaa.EN to "Bokstaven rett før og rett etter",
            Nivaa.TO to "Flere plasser fram, og sortere tre ord",
            Nivaa.TRE to "Bakover, og sortere ord med æ, ø og å",
        ),
        alfabet,
    ),
    MUSKLER(
        "Muskler", "De store musklene, og hva de gjør",
        mapOf(
            Nivaa.EN to "Navnene på musklene, og hvor de sitter",
            Nivaa.TO to "Hva musklene gjør, og hvem som drar andre veien",
            Nivaa.TRE to "Musklene i hverdagen, og hvordan de virker",
        ),
        muskler,
    ),
    KOSTHOLD(
        "Kosthold", "Protein, fett og resten av det maten er laget av",
        mapOf(
            Nivaa.EN to "Hva protein, fett og karbohydrat er, og hvor det er mest av dem",
            Nivaa.TO to "Vitaminer og mineraler, og mer om fett og kostfiber",
            Nivaa.TRE to "Regne med tabellen på pakka, og forstå merkene",
        ),
        kosthold,
    ),
    HUKOMMELSE(
        "Hukommelse", "Bruk svaret fra en tidligere oppgave",
        mapOf(
            Nivaa.EN to "Husk ett tall, og legg til eller trekk fra",
            Nivaa.TO to "Husk ett tall, doble det eller fyll opp til hundre",
            Nivaa.TRE to "Husk to tall, eller regn videre i to steg",
        ),
        hukommelse,
    ),
    TRAFIKK(
        "Trafikkregler", "Regler, skilt og vikeplikt for deg som kjører",
        mapOf(
            Nivaa.EN to "De viktigste reglene, vanlige skilt og to biler i et kryss",
            Nivaa.TO to "Parkering, buss, skiltgrupper og vikeplikt for gående",
            Nivaa.TRE to "Forbikjøring, underskilt og tre kjøretøy i et kryss",
        ),
        trafikk,
    ),
    ;

    /** Huskeoppgavene trenger noe å huske, og kan ikke øves på alene. */
    val bareIOkta: Boolean get() = this == HUKOMMELSE

    fun innhold(nivaa: Nivaa): String = innhold.getValue(nivaa)

    internal fun lagere(nivaa: Nivaa): List<Oppgavelager> = lagere.getValue(nivaa)

    /** Lager oppgaver der typene fordeles jevnt og samme oppgave ikke kommer to ganger. De som er i [lost], kommer sist. */
    internal fun lagOppgaver(nivaa: Nivaa, antall: Int, random: Random, lost: Map<Oppgavetype, Set<String>>): List<Oppgave> {
        // Stokkes fordi noen typer kommer to ganger når antallet ikke går opp.
        val typer = Oppgavetype.typer(this, nivaa).shuffled(random)
        val brukt = mutableSetOf<String>()
        return List(antall) { nr -> typer[nr % typer.size].let { it.trekk(random, brukt, lost[it].orEmpty()) } }.shuffled(random)
    }
}
