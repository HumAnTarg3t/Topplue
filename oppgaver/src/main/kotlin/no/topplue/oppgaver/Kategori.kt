package no.topplue.oppgaver

import kotlin.random.Random

enum class Kategori(
    val navn: String,
    val beskrivelse: String,
    private val innhold: Map<Nivaa, String>,
    private val lagere: Map<Nivaa, List<Oppgavelager>>,
) {
    HODEREGNING(
        "Hoderegning", "Pluss, minus, gange og dele",
        mapOf(
            Nivaa.EN to "Pluss og minus til 100, og gangetabellen",
            Nivaa.TO to "Tresifrede tall, større gangestykker og deling",
            Nivaa.TRE to "Desimaltall, tall nær 100 og deler av tall",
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
    MAANEDER(
        "Måneder", "Finn måneden før eller etter",
        mapOf(
            Nivaa.EN to "Måneden rett før og rett etter",
            Nivaa.TO to "Flere måneder fram i samme år",
            Nivaa.TRE to "Bakover, og forbi årsskiftet",
        ),
        maaneder,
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
    ;

    fun innhold(nivaa: Nivaa): String = innhold.getValue(nivaa)

    internal fun lagere(nivaa: Nivaa): List<Oppgavelager> = lagere.getValue(nivaa)

    /** Lager oppgaver der typene fordeles jevnt og samme oppgave ikke kommer to ganger. */
    internal fun lagOppgaver(nivaa: Nivaa, antall: Int, random: Random): List<Oppgave> {
        val lagere = lagere(nivaa)
        val brukt = mutableSetOf<String>()
        return List(antall) { nr ->
            generateSequence { lagere[nr % lagere.size](random) }.first { brukt.add(it.noekkel) }
        }.shuffled(random)
    }
}
