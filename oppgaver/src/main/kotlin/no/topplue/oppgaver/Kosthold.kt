package no.topplue.oppgaver

import java.math.BigDecimal
import kotlin.random.Random

/**
 * Kosthold etter kapittel 21 i docs/metodeguide.md: hva næringsstoffene er, hva kroppen bruker dem til, og hva som står på pakka.
 * Barn bruker appen, så her står det ikke noe om kalorier, kroppsvekt eller hva noen bør spise.
 */
internal val kosthold: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf({ NAERING.random(it).oppgave("naeringHva", Nivaa.EN, it) }, ::matMedMest),
    Nivaa.TO to listOf({ VITAMINER_OG_MINERALER.random(it).oppgave("naeringJobb", Nivaa.TO, it) }, { NAERING_VIDERE.random(it).oppgave("naeringMer", Nivaa.TO, it) }),
    Nivaa.TRE to listOf(::naeringstabell, { MATMERKING.random(it).oppgave("matmerking", Nivaa.TRE, it) }),
)

// Maten

internal enum class Naering(val navn: String, val hint1: String, val hint2: String, internal val tideler: (Matvare) -> Int, /** Så mye må det minst være i det riktige svaret, i tideler. */ val minst: Int) {
    PROTEIN("protein", "Hva kommer fra et dyr, eller fra frøene til en plante?", "Protein er det mye av i muskler, og kjøtt og fisk er muskler. Ost, egg, nøtter, korn og bønner har også mye.", Matvare::protein, 110),
    FETT("fett", "Hva gjør fingrene glatte?", "Fett er glatt og blander seg ikke med vann. Det er mye av det i olje og nøtter, og i det vi har på brødskiva.", Matvare::fett, 190),
    KARBOHYDRAT("karbohydrat", "Hva har mye stivelse, eller smaker søtt?", "Korn og poteter har mye stivelse, og det er et karbohydrat. Det er sukkeret i søt mat også.", Matvare::karbohydrat, 190),
    FIBER("kostfiber", "Hva kommer fra en plante?", "Det er bare planter som har fiber. Det er mest der skallet på kornet er med, og i nøtter, erter og bønner.", Matvare::fiber, 60),
}

/** En matvare med innholdet i 100 gram, i tideler av et gram, slik det står på [side] i Matvaretabellen. */
internal class Matvare(
    val navn: String, private val side: String, private val tabellnavn: String,
    val fett: Int, val mettet: Int, val karbohydrat: Int, val sukkerarter: Int, val fiber: Int, val protein: Int, val salt: Int, val vann: Int,
    /** Mengdene vi spør om i gram. Ingen spiser 200 gram smør. */
    vararg val mengder: Int,
) {
    val kilde: Kilde get() = Kilde("Matvaretabellen: $tabellnavn", "https://www.matvaretabellen.no/$side/")
}

private fun gram(tideler: Int): String = BigDecimal.valueOf(tideler.toLong(), 1).norsk()

internal val MATVARER: List<Matvare> = listOf(
    //                                                                                          fett mett karb sukk fibe prot salt vann
    Matvare("havregryn", "havregryn", "Havregryn",                                                67,  10, 572,  10, 120, 141,   0, 100, 50, 200, 10),
    Matvare("kokt egg", "egg-kokt", "Egg, kokt",                                                 105,  30,   3,   3,   0, 129,   3, 760, 50, 200),
    Matvare("stekt kyllingfilet", "kylling-filet-stekt-uten-fett", "Kylling, filet, stekt",       20,   5,   0,   0,   0, 291,   1, 690, 200, 300),
    Matvare("kokt torsk", "torsk-filet-kokt", "Torsk, filet, kokt",                               15,   2,   0,   0,   0, 218,   3, 770, 200, 300, 50),
    Matvare("ovnsstekt laks", "laks-filet-ovnsstekt", "Laks, filet, ovnsstekt",                  138,  20,   0,   0,   0, 206,   1, 660, 200, 50),
    Matvare("makrell i tomat", "makrell-i-tomat-hermetisk", "Makrell i tomat",                   194,  34,  39,  39,  20, 119,  10, 630, 50, 200),
    Matvare("kokte reker", "reker-kokt", "Reker, kokt",                                           18,   2,   0,   0,   0, 166,  11, 820, 50, 200),
    Matvare("gulost", "norvegia-gulost", "Norvegia, gulost",                                     270, 171,   0,   0,   0, 270,  12, 460, 10, 50),
    Matvare("brunost", "brunost-uspesifisert", "Brunost",                                        270, 172, 303, 303,   0, 113,   8, 310, 10, 50),
    Matvare("lettmelk", "lettmelk-uspesifisert", "Lettmelk",                                       8,   5,  45,  45,   0,  36,   1, 910, 200, 300),
    Matvare("yoghurt naturell", "yoghurt-naturell", "Yoghurt, naturell",                          34,  22,  56,  56,   0,  40,   1, 870, 200, 300, 50),
    Matvare("cottage cheese", "cottage-cheese", "Cottage cheese",                                 43,  27,  15,  15,   0, 130,   4, 810, 50, 200),
    Matvare("smør", "smor", "Smør",                                                              820, 520,   5,   5,   0,  10,  11, 170, 10),
    Matvare("rapsolje", "rapsolje", "Rapsolje",                                                  990,  73,   0,   0,   0,   2,   0,  10, 10),
    Matvare("majones", "majones-ekte", "Majones, ekte",                                          770,  50,  20,  20,   0,  10,   6, 200, 10),
    Matvare("avokado", "avokado-ra", "Avokado, rå",                                              196,  34,   4,   4,  30,  18,   0, 750, 50, 200),
    Matvare("valnøtter", "valnotter", "Valnøtter",                                               665,  47,  28,  26,  70, 141,   0, 100, 50, 10),
    Matvare("peanøtter", "peanotter", "Peanøtter",                                               492,  68,  76,  40,  90, 258,   0,  90, 50, 10),
    Matvare("mandler", "mandler", "Mandler",                                                     521,  41,  66,  66, 110, 212,   0, 100, 50, 10),
    Matvare("loff", "loff-fint-brod-0-25-kjopt", "Loff, fint brød",                               34,  10, 457,   9,  40,  85,  11, 390, 50, 200),
    Matvare("ekstra grovt brød", "brod-ekstra-grovt-75-100-kjopt", "Brød, ekstra grovt",          48,   7, 337,  12,  80, 120,   9, 410, 50, 200),
    Matvare("knekkebrød", "knekkebrod-rug-husman", "Knekkebrød, rug, Husman",                     11,   1, 623,  17, 140,  78,  10, 140, 50, 10),
    Matvare("kokt pasta", "pasta-naturell-kokt", "Pasta, naturell, kokt",                         21,   5, 236,   2,  10,  42,   5, 690, 200, 300),
    Matvare("kokt ris", "ris-polert-langkornet-kokt", "Ris, polert, langkornet, kokt",             2,   0, 245,   0,   3,  25,   0, 720, 200, 300),
    Matvare("kokt potet", "potet-lagringspotet-kokt", "Potet, lagringspotet, kokt",                1,   0, 199,  20,  20,  23,   0, 760, 200, 300, 50),
    Matvare("kokte linser", "linser-gronne-kokt", "Linser, grønne, kokt",                          8,   1, 107,   7,  90,  78,   5, 720, 200, 50),
    Matvare("kokte kikerter", "kikerter-kokt", "Kikerter, kokt",                                  22,   2,  98,  12,  80,  74,   0, 720, 200, 50),
    Matvare("banan", "banan-ra", "Banan, rå",                                                      2,   1, 197, 154,  20,  11,   0, 770, 200, 50),
    Matvare("eple", "eple-uspesifisert-ra", "Eple, uspesifisert, rå",                              0,   0, 101, 100,  30,   0,   0, 870, 200, 50),
    Matvare("gulrot", "gulrot-norsk-ra", "Gulrot, norsk, rå",                                      0,   0,  53,  53,  20,   0,   0, 930, 200, 300),
    Matvare("agurk", "agurk-norsk-ra", "Agurk, norsk, rå",                                         0,   0,  13,  13,   4,   8,   0, 980),
    Matvare("tomat", "tomat-uspesifisert-ra", "Tomat, uspesifisert, rå",                           0,   0,  21,  21,  10,   4,   0, 960),
    Matvare("rosiner", "rosiner", "Rosiner",                                                       0,   0, 753, 643,  50,  33,   1, 160, 50, 10),
    Matvare("honning", "honning", "Honning",                                                       0,   0, 789, 789,   0,   3,   0, 210, 10),
    Matvare("sukker", "sukker-hvitt", "Sukker, hvitt",                                             0,   0, 1000, 1000, 0,   0,   0,   0),
    Matvare("melkesjokolade", "sjokolade-melkesjokolade", "Sjokolade, melkesjokolade",           323, 199, 531, 524,  30,  81,   2,  40, 50, 200, 10),
)

/** Det riktige svaret har minst dobbelt så mye som de andre, så ingen trenger å kunne tabellen. */
private fun matMedMest(random: Random): Oppgave {
    val stoff = Naering.entries.random(random)
    val mest = MATVARER.filter { stoff.tideler(it) >= stoff.minst }.random(random)
    val andre = MATVARER.filter { 2 * stoff.tideler(it) <= stoff.tideler(mest) }.shuffled(random).take(3)
    return flervalg(
        "matMedMest", Nivaa.EN, "Hva har mest ${stoff.navn} i 100 gram?", storForbokstav(mest.navn), andre.map { KjentFeil(storForbokstav(it.navn), it.uten(stoff)) },
        Losning(
            "Så mye er det i 100 gram", stoff.hint1, stoff.hint2,
            (andre + mest).sortedByDescending { stoff.tideler(it) }.map { Linje(storForbokstav(it.navn), "${gram(stoff.tideler(it))} gram ${stoff.navn}") },
        ), random,
    ).copy(oppslag = mest.kilde)
}

/** Hvorfor den ikke har mest av [stoff]: den består for det meste av noe annet. */
private fun Matvare.uten(stoff: Naering): String {
    val (navnPaaMest, tideler) = (Naering.entries.filter { it != Naering.FIBER }.map { it.navn to it.tideler(this) } + ("vann" to vann)).maxBy { it.second }
    val lite = "I 100 gram $navn er det ${gram(stoff.tideler(this))} gram ${stoff.navn}."
    return if (navnPaaMest == stoff.navn) "$lite Det er en god del, men en av de andre har mer enn dobbelt så mye." else "$lite Mest av alt er det $navnPaaMest, ${gram(tideler)} gram."
}

// Næringsstoffene

private const val FISK = "Fisk, kjøtt, egg og bønner"
private const val KORN = "Brød, ris, pasta og poteter"
private const val OLJE = "Olje, smør, nøtter og majones"
private const val VANN_MAT = "Agurk, tomat og salat"

private const val OM_FISK = "Dette er mat med mye protein."
private const val OM_KORN = "Her er det mest stivelse, og stivelse er et karbohydrat."
private const val OM_OLJE = "Dette er mat med mye fett."
private const val OM_VANN = "Her er det nesten bare vann. Agurk er for eksempel 98 prosent vann."

internal val NAERING: List<Faktasporsmal> = listOf(
    Faktasporsmal(
        "Hva bruker kroppen protein mest til?", "Å bygge og reparere seg selv", "Muskler, hud og hår er bygd av protein. Derfor kalles proteiner ofte kroppens byggesteiner.",
        "Hva er musklene, huden og håret ditt laget av?", "Tenk på protein som murstein. Hva gjør du med murstein?", LILLE_PROTEINER,
        "Å holde på varmen" to "Det er fettet under huden som holder på varmen.",
        "Å holde magen i gang" to "Det er det kostfiber som gjør.",
        "Å frakte vann rundt" to "Vannet fraktes med blodet. Det er ikke det protein er mest brukt til.",
    ),
    Faktasporsmal(
        "Hva bruker kroppen karbohydrater til?", "Energi til hjernen og musklene", "Karbohydrater er den viktigste energikilden i vanlig mat. Hjernen bruker vanligvis ikke noe annet, heller ikke nå.",
        "Hva trenger en motor for å gå?", "Tenk på karbohydrater som drivstoff. Hvilke deler av deg jobber mest?", LILLE_KARBOHYDRATER,
        "Å lage hår og negler" to "Hår og negler er laget av protein.",
        "Å gjøre skjelettet hardt" to "Det er kalsium som gjør skjelettet hardt.",
        "Å beskytte mot støt" to "Det er fett som ligger rundt organene og tar imot støt.",
    ),
    Faktasporsmal(
        "Hvilken av disse jobbene gjør fett i kroppen?", "Lagrer energi og holder på varmen", "Fett er kroppens energilager. Det isolerer mot kulde, beskytter organene, og hjelper kroppen å ta opp noen av vitaminene.",
        "Hvorfor har selen et tykt lag med spekk?", "Selen svømmer i iskaldt vann, og kan gå lenge uten mat.", LILLE_FETT,
        "Frakter oksygen i blodet" to "Den jobben har de røde blodcellene, og de trenger jern til det.",
        "Gjør tennene harde" to "Det er kalsium som gjør tenner og skjelett harde.",
        "Trekker musklene sammen" to "Det er proteiner som får musklene til å trekke seg sammen.",
    ),
    Faktasporsmal(
        "Hva er kostfiber?", "Den delen av plantene vi ikke klarer å fordøye", "Kostfiber går gjennom kroppen uten å bli til særlig mye energi. Tarmen liker det likevel.",
        "Hva skjer med maiskorn på vegen gjennom kroppen?", "Noe av det i grønnsaker og grovt brød kommer ut igjen omtrent som det var.", KOSTFIBER,
        "Et annet ord for muskelfibre" to "Muskelfibre er cellene i musklene. De har nesten samme navn, men ingenting med maten å gjøre.",
        "Sukkeret i frukt" to "Sukkeret i frukt blir fordøyd og gir energi. Det klarer vi helt fint.",
        "Små bein i fisken" to "De heter fiskebein, og de er det ingen som savner.",
    ),
    Faktasporsmal(
        "Hva gjør kostfiber i magen?", "Binder vann og holder tarmen i gang", "Fibrene suger til seg vann og sveller. Da får tarmen noe å jobbe med, og du slipper å sitte så lenge på do.",
        "Hva skjer med havregryn når de har stått en stund i vann?", "Kostfiber blir ikke fordøyd, men sveller på vegen gjennom tarmen.", KOSTFIBER,
        "Lager nye muskler" to "Til det trenger kroppen protein.",
        "Gir rask energi" to "Kostfiber gir lite energi, for vi klarer ikke å fordøye det.",
        "Løser opp fettet" to "Kostfiber løser ikke opp fett. Den jobben har galle fra leveren.",
    ),
    Faktasporsmal(
        "Hvor finnes det kostfiber?", "Bare i planter", "Fibrene er bindingsverket i plantene. Korn, grønnsaker, frukt, nøtter og bønner har kostfiber. Kjøtt, fisk, egg og melk har ikke.",
        "Hva holder et tre oppe, når det ikke har skjelett?", "Kostfiber kommer fra celleveggene. Verken kua eller laksen har slike.", KOSTFIBER,
        "Bare i kjøtt" to "I kjøtt er det muskelfibre, og det er noe helt annet.",
        "Bare i melk og ost" to "Melk og ost har ikke kostfiber.",
        "I all mat" to "Kjøtt, fisk, egg og melk har ikke kostfiber.",
    ),
    Faktasporsmal(
        "Hva slags næringsstoff er sukker?", "Karbohydrat", "Sukker, stivelse og kostfiber er karbohydrater. Sukker er den søte varianten.",
        "Hva gir sukker mest av: byggesteiner eller energi?", "Det hører sammen med stivelsen i brød og poteter.", LILLE_KARBOHYDRATER,
        "Protein" to "Protein finnes blant annet i fisk, kjøtt og bønner. I sukker er det ikke noe.",
        "Fett" to "Sukker har ikke noe fett. Kaken har begge deler.",
        "Vitamin" to "Vitaminer gir ikke energi. Det gjør sukker.",
    ),
    Faktasporsmal(
        "Hva slags næringsstoff er stivelsen i poteter, ris og brød?", "Karbohydrat", "Stivelse er lange kjeder av sukker. Kroppen klipper dem opp og bruker dem som energi.",
        "Hva skjer med smaken hvis du tygger en brødbit veldig lenge?", "Stivelse er lange kjeder av sukker.", LILLE_KARBOHYDRATER,
        "Protein" to "Brød har litt protein også, men stivelsen er noe annet.",
        "Fett" to "Poteter har nesten ikke fett, før de blir til potetgull.",
        "Mineral" to "Mineraler er stoffer som kalsium og jern. De gir ikke energi.",
    ),
    Faktasporsmal(
        "Hvilket næringsstoff er det nesten bare av i matolje?", "Fett", "Olje er fett som er flytende. I 100 gram rapsolje er det 99 gram fett.",
        "Hva skjer når du heller olje i vann?", "Det flyter oppå vannet og er glatt å ta på.", MATVARETABELLEN,
        "Protein" to "Det er så godt som ikke noe protein i olje.",
        "Karbohydrat" to "Olje har ikke karbohydrater. Den er laget av planter, men bare av én del av dem.",
        "Kostfiber" to "Fibrene blir igjen når oljen presses ut av plantene.",
    ),
    Faktasporsmal(
        "Hvilke næringsstoffer gir kroppen energi?", "Karbohydrat, fett og protein", "De tre kalles de energigivende næringsstoffene. Fett gir mest per gram.",
        "Hvilke navn går igjen øverst i tabellen på matpakker?", "Det er tre av dem. Vitaminer og mineraler er ikke med.", NAERINGSSTOFFER,
        "Vann, salt og vitaminer" to "Du trenger alle tre, men ingen av dem gir energi.",
        "Jern, jod og kalsium" to "Dette er mineraler. De har viktige jobber, men gir ikke energi.",
        "Bare sukker" to "Sukker gir energi, men det gjør annen mat også.",
    ),
    Faktasporsmal(
        "Hva er vitaminer?", "Stoffer vi trenger litt av, men som ikke gir energi", "Det finnes 13 vitaminer, og de hjelper kroppen å bruke resten av maten. Nesten alle må vi få gjennom mat og drikke.",
        "Trenger du mye eller lite av dem, og blir du mett?", "De heter blant annet A, B, C og D, og de er det ikke mange milligram av i maten.", LILLE_VITAMINER,
        "Små sukkerbiter" to "Sukker er et karbohydrat og gir energi. Det gjør ikke vitaminer.",
        "Byggesteinene i musklene" to "Det er proteiner som er byggesteiner.",
        "Bakterier som er bra for magen" to "Bakterier er levende. Vitaminer er bare stoffer.",
    ),
    Faktasporsmal(
        "Omtrent hvor stor del av kroppen er vann?", "Halvparten eller mer", "Mellom 50 og 70 prosent av kroppen er vann. Du er altså mer drikke enn mat.",
        "Er det mye eller lite vann i blod og muskler?", "Omtrent tre firedeler av musklene er vann. Resten av kroppen har litt mindre.", VANN,
        "En tidel" to "Det er mye mer. Bare musklene er omtrent tre firedeler vann.",
        "En firedel" to "Det er mer. Det er i hvert fall dobbelt så mye.",
        "Nesten alt" to "Så mye er det i en agurk. Du har skjelett også.",
    ),
    Faktasporsmal(
        "Hvordan mister kroppen vann?", "Når vi puster, svetter og er på do", "Derfor må du drikke igjen. Noe av vannet får du også gjennom maten.",
        "Hva ser du på vinduet når du puster på det?", "Det er flere måter, og én av dem ser du når det er kaldt ute.", VANN,
        "Bare når vi svetter" to "Vi mister vann på andre måter også, selv når vi sitter stille.",
        "Bare når vi er på do" to "Lufta du puster ut, er også fuktig.",
        "Vi mister ikke vann" to "Da hadde du aldri blitt tørst.",
    ),
    Faktasporsmal(
        "Hvilken mat har mye protein?", FISK, "Fisk og kjøtt er muskler, og muskler er bygd av protein. Bønner, erter og linser har også mye.",
        "Hva er muskler bygd av, og hvilken mat er muskler?", "Du finner det både fra dyr og fra planter.", LILLE_PROTEINER,
        OLJE to OM_OLJE, "Sukker, honning og saft" to "Dette er nesten bare karbohydrat, i den søte varianten.", VANN_MAT to OM_VANN,
    ),
    Faktasporsmal(
        "Hvilken mat har mye karbohydrater?", KORN, "Det er stivelse i korn og poteter, og stivelse er et karbohydrat.",
        "Hva er laget av korn?", "Stivelse er et karbohydrat, og finnes blant annet i mel.", LILLE_KARBOHYDRATER,
        OLJE to OM_OLJE, "Fisk, kjøtt og egg" to "Dette er mat med mye protein, og nesten ingen karbohydrater.", VANN_MAT to OM_VANN,
    ),
    Faktasporsmal(
        "Hvilken mat har mye fett?", OLJE, "Matolje er nesten bare fett, og majones er for det meste olje. I nøtter er omtrent halvparten fett, og ofte mer.",
        "Hva blir du glatt på fingrene av?", "Fett blander seg ikke med vann, og vi bruker det gjerne til å steke i.", LILLE_FETT,
        KORN to OM_KORN, "Torsk, reker og kylling" to "Dette er mat med mye protein og lite fett.", VANN_MAT to OM_VANN,
    ),
)

internal val VITAMINER_OG_MINERALER: List<Faktasporsmal> = listOf(
    Faktasporsmal(
        "Hva bruker kroppen kalsium mest til?", "Skjelett og tenner", "Nesten alt kalsiumet i kroppen ligger i skjelettet og tennene, og gjør dem harde.",
        "Hva i kroppen er hardt og hvitt?", "Det meste av kalsiumet er på et sted der du kan banke på det.", KALSIUM,
        "Hår og negler" to "Hår og negler er laget av protein.",
        "Energi" to "Kalsium er et mineral, og mineraler gir ikke energi.",
        "Å holde på varmen" to "Det er det fettet under huden som gjør.",
    ),
    Faktasporsmal(
        "Hvor får folk i Norge det meste av kalsiumet sitt fra?", "Melk, yoghurt og ost", "Omtrent to tredeler kommer fra melk og det som lages av melk. Mørkegrønne grønnsaker har også kalsium.",
        "Hva drikker en kalv for å få et sterkt skjelett?", "Alt på lista er laget av det samme, og det kommer fra kua.", KALSIUM,
        "Kjøtt og pølser" to "Kjøtt har lite kalsium. Skjelettet blir igjen hos slakteren.",
        "Brød og pasta" to "Korn har litt kalsium, men ikke så mye.",
        "Sukker og brus" to "Der er det så godt som ikke noe kalsium.",
    ),
    Faktasporsmal(
        "Hva bruker kroppen jern til?", "Å frakte oksygen i blodet", "Jernet sitter i de røde blodcellene og holder fast på oksygenet. Det er jernet som gjør at fargestoffet i blodet er rødt.",
        "Hva har de røde blodcellene med seg fra lungene?", "Uten nok jern blir du slapp, fordi musklene får for lite av noe du puster inn.", JERN,
        "Å lage et sterkt skjelett" to "Det er kalsium skjelettet trenger. Jernet er ikke brukt som armering.",
        "Å se i mørket" to "Det er vitamin A som er viktig for synet.",
        "Å gi energi" to "Jern er et mineral, og mineraler gir ikke energi.",
    ),
    Faktasporsmal(
        "Hvilket vitamin lager huden når sola skinner på den?", "Vitamin D", "Sollyset gjør at huden lager vitamin D. Det er det eneste vitaminet vi kan lage på den måten.",
        "Hva får nordmenn lite av om vinteren, når det er mørkt?", "Det er det samme vitaminet som det er mye av i tran.", D_VITAMIN,
        "Vitamin C" to "Vitamin C må vi spise, for eksempel i bær, frukt og grønnsaker.",
        "Vitamin A" to "Vitamin A får vi fra maten, blant annet fra gulrøtter og lever.",
        "Vitamin K" to "Vitamin K finnes i grønne planter, og hjelper blodet å stivne.",
    ),
    Faktasporsmal(
        "Hvorfor er det vanskelig å få nok vitamin D i Norge om vinteren?", "Det er for lite sol", "Huden trenger sterkt nok sollys for å lage vitamin D. Om vinteren er det for svakt her, så da må vi få det fra maten.",
        "Hva trenger huden for å lage vitamin D?", "Tenk på hva som mangler ute klokka fire i desember.", D_VITAMIN,
        "Kulda ødelegger vitaminet" to "Kulda gjør ingenting med det. Det er noe annet som mangler.",
        "Butikkene slutter å selge det" to "Laks, makrell og tran er å få hele året.",
        "Vi svetter det ut på ski" to "Det gjør vi ikke. Skituren er uskyldig.",
    ),
    Faktasporsmal(
        "Hva hjelper vitamin D kroppen med?", "Å ta opp kalsium", "Vitamin D sørger for at kalsiumet i maten kommer inn i kroppen, så skjelettet får det.",
        "Hvilket mineral trenger skjelettet?", "Vitamin D og et av mineralene jobber sammen om å gjøre skjelettet sterkt.", D_VITAMIN,
        "Å stoppe blødninger" to "Det er vitamin K som hjelper blodet å stivne.",
        "Å fordøye fett" to "Fettet hjelper vitamin D inn i kroppen, og ikke omvendt.",
        "Å lage energi av sollys" to "Det er det bare plantene som får til.",
    ),
    Faktasporsmal(
        "Hva har mest vitamin D?", "Tran", "Tran er olje fra torskelever, og er stappfull av vitamin D. Feit fisk som laks og makrell har også en del.",
        "Hva ble barn før i tida tvunget til å ta med skje?", "Det er mye vitamin D i leveren til fisk.", Kilde("Matvaretabellen: Tran, Møllers", "https://www.matvaretabellen.no/tran-mollers/"),
        "Appelsin" to "Appelsin har vitamin C, men ikke vitamin D.",
        "Brød" to "Brød har så godt som ikke noe vitamin D.",
        "Potet" to "Potet har vitamin C, men ikke vitamin D.",
    ),
    Faktasporsmal(
        "Hva het sykdommen sjøfolk fikk når de ikke spiste frukt og grønnsaker på flere måneder?", "Skjørbuk", "Den kommer av for lite vitamin C. På lange seilaser fantes det ikke fersk frukt om bord.",
        "Hvilket vitamin er det i frukt og grønnsaker?", "Navnet på sykdommen har noe å gjøre med at kroppen ble skjør.", sml("Skjørbuk", "skj%C3%B8rbuk"),
        "Malaria" to "Malaria får man av myggstikk.",
        "Influensa" to "Influensa kommer av et virus.",
        "Sjøsyke" to "Den går over når båten ligger stille. Dette gjorde ikke det.",
    ),
    Faktasporsmal(
        "Hvilket vitamin hjelper kroppen å ta opp jern fra maten?", "Vitamin C", "Vitamin C gjør det lettere å ta opp jern i tarmen. Appelsinjuice til brødskiva er altså ikke så dumt.",
        "Hvilket vitamin er det i appelsiner?", "Det er det samme vitaminet som hindrer skjørbuk.", C_VITAMIN,
        "Vitamin D" to "Vitamin D hjelper kroppen å ta opp kalsium.",
        "Vitamin K" to "Vitamin K hjelper blodet å stivne.",
        "Vitamin A" to "Vitamin A er viktig for synet.",
    ),
    Faktasporsmal(
        "Hva har mest vitamin C i 100 gram?", "Rød paprika", "I 100 gram rød paprika er det 126 milligram vitamin C. I appelsin er det 54.",
        "Er det alltid den som er mest kjent for det, som har mest?", "Det er en grønnsak, eller i hvert fall ligger den blant dem i butikken.", Kilde("Matvaretabellen: Paprika, rød, rå", "https://www.matvaretabellen.no/paprika-rod-ra/"),
        "Appelsin" to "Appelsin har 54 milligram i 100 gram. Det er mye, men en av de andre har over dobbelt så mye.",
        "Banan" to "Banan har bare 11 milligram i 100 gram.",
        "Eple" to "Eple har bare 2 milligram i 100 gram.",
    ),
    Faktasporsmal(
        "Hvilket vitamin er viktig for synet?", "Vitamin A", "Øynene trenger vitamin A. Kroppen kan lage det av det oransje fargestoffet i gulrøtter.",
        "Hva sier folk at du får av å spise gulrøtter?", "Det er vitaminet med den første bokstaven i alfabetet.", sml("A-vitamin", "A-vitamin"),
        "Vitamin C" to "Vitamin C er viktig for huden og bindevevet.",
        "Vitamin D" to "Vitamin D er viktig for skjelettet.",
        "Vitamin K" to "Vitamin K hjelper blodet å stivne.",
    ),
    Faktasporsmal(
        "Hva gjør vitamin K når du skrubber kneet?", "Hjelper blodet å stivne", "Da slutter det å blø, og du får en skorpe. Vitamin K er det blant annet i grønne grønnsaker.",
        "Hvorfor renner ikke alt blodet ut av et lite sår?", "Etter en stund blir det en skorpe. Hva har skjedd med blodet da?", sml("K-vitamin", "K-vitamin"),
        "Tar bort smerten" to "Det gjør det dessverre ikke. Det må plasteret ta seg av.",
        "Dreper bakterier" to "Det er de hvite blodcellene som tar seg av bakteriene.",
        "Lager nytt blod" to "Nytt blod lages i beinmargen. Til det trengs blant annet jern.",
    ),
    Faktasporsmal(
        "Hvilke vitaminer trenger fett for å komme inn i kroppen?", "A, D, E og K", "De løser seg i fett og ikke i vann. Derfor er det fint med litt fett i maten.",
        "Hvilke vitaminer løser seg i fett?", "Det er fire av dem. B og C løser seg i vann.", LILLE_VITAMINER,
        "Bare C" to "Vitamin C løser seg i vann.",
        "B og C" to "De løser seg i vann. Får du for mye, tisser du det ut.",
        "Alle sammen" to "B og C klarer seg med vann.",
    ),
    Faktasporsmal(
        "Hva trenger kroppen jod til?", "Å styre stoffskiftet", "Jod brukes til å lage hormoner i skjoldbruskkjertelen på halsen. De bestemmer hvor fort kroppen jobber.",
        "Hva er det skjoldbruskkjertelen på halsen gjør?", "Jod blir til hormoner som bestemmer hvor fort kroppen bruker energien.", JOD,
        "Å gjøre tennene hvite" to "Tennene trenger kalsium for å bli harde. Hvitheten får tannkosten hjelpe til med.",
        "Å rense sår innenfra" to "Jod har vært brukt utenpå sår. Inne i kroppen har det en annen jobb.",
        "Å gi musklene energi" to "Jod er et mineral, og mineraler gir ikke energi.",
    ),
    Faktasporsmal(
        "Hvilken mat har mye jod?", "Torsk", "Det er mye jod i havet, og torsk, sei og hyse har mest. I Norge får vi også mye fra melk.",
        "Hvor er det mye jod: i jorda eller i havet?", "Den svømmer, og den er hvit inni.", JOD,
        "Eple" to "Det er så godt som ikke noe jod i frukt.",
        "Pasta" to "Det er så godt som ikke noe jod i pasta.",
        "Kylling" to "Kylling har svært lite jod. Den har sjelden vært i havet.",
    ),
)

internal val NAERING_VIDERE: List<Faktasporsmal> = listOf(
    Faktasporsmal(
        "Smør er hardt i kjøleskapet, men rapsolje er flytende. Hvorfor?", "Smøret har mer mettet fett", "Mettet fett er hardt når det er kaldt. Umettet fett er flytende. I 100 gram smør er det 52 gram mettet fett, og i rapsolje er det 7,3.",
        "Er fettet i smør og olje av samme slag?", "Det finnes to hovedtyper fett. Den ene er hard når den er kald, og den andre renner.", LILLE_FETT,
        "Oljen er blandet med vann" to "Olje og vann blander seg ikke. Prøv, så ser du det.",
        "Smøret er eldre" to "Alderen har ingenting å si her.",
        "Oljen har ikke fett" to "Olje er nesten bare fett.",
    ),
    Faktasporsmal(
        "Hva slags fett er det mest av i rapsolje og olivenolje?", "Umettet fett", "Oljer som er flytende i romtemperatur, har mest umettet fett. Det meste av det kommer fra planter og fisk.",
        "Er oljen hard eller flytende når den står på benken?", "Mettet fett holder formen i romtemperatur, slik som i smør. Det gjør ikke disse oljene.", LILLE_FETT,
        "Mettet fett" to "Mettet fett holder formen i romtemperatur, som smør. Disse oljene renner.",
        "Melkefett" to "Melkefett kommer fra melk. Raps og oliven er planter.",
        "Like mye av alt" to "I rapsolje er det 7,3 gram mettet fett i 100 gram. Resten er for det meste av den andre typen.",
    ),
    Faktasporsmal(
        "Hva har mest mettet fett i 100 gram?", "Kokosfett", "Kokosfett har 92 gram mettet fett, smør 52, olivenolje 14 og rapsolje 7,3. Det meste av mettet fett kommer fra dyr, men ikke alt.",
        "Hvilken av dem er hardest når den er kald?", "Det er en plante som er unntaket fra regelen.", Kilde("Matvaretabellen: Kokosfett", "https://www.matvaretabellen.no/kokosfett/"),
        "Smør" to "Smør har mye, 52 gram i 100 gram. Men det er en som har enda mer.",
        "Olivenolje" to "Olivenolje har 14 gram i 100 gram. Den er flytende, og det er et tegn.",
        "Rapsolje" to "Rapsolje har bare 7,3 gram i 100 gram.",
    ),
    Faktasporsmal(
        "Hvilket næringsstoff gir mest energi per gram?", "Fett", "Ett gram fett gir mer enn dobbelt så mye energi som ett gram karbohydrat eller protein. Derfor er det så lurt som lager.",
        "Hva ville du lagret, hvis du måtte ha med mye energi og lite vekt?", "Kroppen lagrer energien sin i det samme stoffet.", sml("Fett", "fett"),
        "Protein" to "Protein gir omtrent like mye som karbohydrat, og under halvparten av det som gir mest.",
        "Karbohydrat" to "Vi får mest energi fra karbohydrater fordi vi spiser mest av dem. Per gram er det en annen som vinner.",
        "Vann" to "Vann gir ikke energi. Det er nødvendig likevel.",
    ),
    Faktasporsmal(
        "Hvilke fettsyrer må vi få fra maten, fordi kroppen ikke lager dem selv?", "Omega-3 og omega-6", "De er umettede, og kroppen trenger dem. Omega-3 er det mye av i feit fisk og tran.",
        "Hva er det reklamen for tran alltid snakker om?", "De har tall i navnet.", sml("Fettsyrer", "fettsyrer_-_ern%C3%A6ring"),
        "De mettede" to "Dem kan kroppen lage selv av andre fettsyrer.",
        "Alle sammen" to "Kroppen kan gjøre om de fleste fettsyrene til dem den trenger.",
        "Ingen av dem" to "To slag klarer kroppen ikke å lage.",
    ),
    Faktasporsmal(
        "Hvor er det mye omega-3?", "I laks og makrell", "Omega-3 er det mye av i feit fisk og i tran.",
        "Hva er tran laget av?", "Det er umettet fett, og det kommer ofte fra havet.", LILLE_FETT,
        "I sukker og saft" to "Der er det ikke noe fett, og omega-3 er en type fett.",
        "I agurk og salat" to "Der er det nesten bare vann.",
        "I ris og poteter" to "Der er det nesten ikke noe fett, og omega-3 er en type fett.",
    ),
    Faktasporsmal(
        "Hva er proteiner satt sammen av?", "Aminosyrer", "Det finnes 20 ulike aminosyrer. Kroppen tar proteinet i maten fra hverandre og bygger nye proteiner av bitene.",
        "Hva blir proteinet i maten delt opp i?", "De er som klosser i 20 ulike former, og navnet slutter på «syrer».", LILLE_PROTEINER,
        "Fettsyrer" to "Fettsyrer er delene i fett.",
        "Druesukker" to "Druesukker er delene i stivelse, og er et karbohydrat.",
        "Vitaminer" to "Vitaminer er noe for seg selv. De er ikke deler av proteiner.",
    ),
    Faktasporsmal(
        "Kroppen klarer ikke å lage alle aminosyrene selv. Hvor mange må vi få fra maten?", "Ni av 20", "Resten kan kroppen lage. Spiser du litt av hvert, får du alle uten å telle.",
        "Er det flere eller færre enn halvparten?", "Det er litt færre enn halvparten av dem.", LILLE_PROTEINER,
        "Alle 20" to "Mange av dem lager kroppen selv.",
        "Ingen" to "Noen må komme fra maten, ellers mangler kroppen byggesteiner.",
        "15 av 20" to "Det er færre. Kroppen lager over halvparten selv.",
    ),
    Faktasporsmal(
        "Hva blir stivelsen i brød til i kroppen?", "Druesukker", "Stivelse er lange kjeder av druesukker. Kroppen klipper dem opp, og blodet frakter druesukkeret dit det trengs.",
        "Hva er stivelse satt sammen av?", "Det heter også glukose.", Kilde("Store norske leksikon: Stivelse", "https://snl.no/stivelse"),
        "Aminosyrer" to "Aminosyrer er delene i protein.",
        "Fettsyrer" to "Fettsyrer er delene i fett.",
        "Kostfiber" to "Det er omvendt av det du tror. Kostfiber er det kroppen ikke klarer å dele opp.",
    ),
    Faktasporsmal(
        "Hvor har kroppen et lite lager av karbohydrater?", "I leveren og musklene", "Lageret heter glykogen. Musklene bruker av det når de jobber hardt, og leveren deler ut til resten av kroppen.",
        "Hvem trenger energi raskt når du begynner å løpe?", "Det ene stedet er et organ, og det andre er det som får deg til å flytte deg.", Kilde("Store norske leksikon: Glykogen", "https://snl.no/glykogen"),
        "I skjelettet" to "I skjelettet er det kalsium.",
        "I håret" to "Håret er laget av protein, og du kan ikke bruke det som energi.",
        "I lungene" to "I lungene er det mest luft.",
    ),
    Faktasporsmal(
        "Hvorfor har grovt brød mer kostfiber enn loff?", "Skallet på kornet er med", "Det ytterste laget av kornet har mest kostfiber. I siktet mel er det tatt bort, men i sammalt mel er det med.",
        "Hva er forskjellen på sammalt og siktet mel?", "Når melet siktes, blir en del av kornet borte.", Kilde("Store norske leksikon: Brød", "https://snl.no/br%C3%B8d"),
        "Det er stekt lenger" to "Stekingen lager ikke kostfiber.",
        "Det er tilsatt farge" to "Farge gir ikke kostfiber. Et mørkt brød kan være fint, og et lyst kan være grovt.",
        "Det er mer salt i det" to "Salt er ikke kostfiber.",
    ),
    Faktasporsmal(
        "Hvilket brød har mest kostfiber i 100 gram?", "Ekstra grovt brød", "Ekstra grovt brød har 8 gram, grovt 6, halvgrovt 5 og loff 4. Jo mer av kornet som er med, desto mer kostfiber.",
        "I hvilken del av kornet er kostfiberen?", "Det er mest i det ytterste laget av kornet. Hvilket brød har mest av det?", Kilde("Matvaretabellen: Brød, ekstra grovt", "https://www.matvaretabellen.no/brod-ekstra-grovt-75-100-kjopt/"),
        "Loff" to "Loff er laget av siktet mel, og har 4 gram i 100 gram. Det er minst av de fire.",
        "Halvgrovt brød" to "Halvgrovt brød har 5 gram i 100 gram.",
        "Grovt brød" to "Grovt brød har 6 gram i 100 gram. Det er bra, men ikke mest.",
    ),
    Faktasporsmal(
        "Hvorfor gir kostfiber lite energi?", "Vi klarer ikke å fordøye det", "Kroppen har ikke noe som kan klippe opp fibrene. Kua har bedre hjelp i magen, og lever godt av gress.",
        "Hvorfor kan ikke du leve av gress, når kua kan det?", "For å få energi av maten må kroppen dele den opp først.", KOSTFIBER,
        "Det er for tungt" to "Vekten har ingenting å si.",
        "Det er bare vann" to "Kostfiber binder vann, men er ikke vann.",
        "Det er egentlig salt" to "Kostfiber er karbohydrater fra planter.",
    ),
)

// Det som står på pakka

internal val MATMERKING: List<Faktasporsmal> = listOf(
    Faktasporsmal(
        "Hvordan er ingrediensene på en pakke sortert?", "Etter vekt, med mest først", "Det som veier mest, står først. Slik kan du se hva maten egentlig er laget av.",
        "Hva er det nyttigst å få vite først?", "Det første ordet på lista er det det er mest av.", INGREDIENSLISTE,
        "Etter alfabetet" to "Da ville aroma alltid stått øverst. Alfabetet har en egen kategori her i appen.",
        "Etter pris" to "Prisen på ingrediensene får du ikke vite.",
        "Etter hvor gode de er" to "Det ville blitt mye krangling på fabrikken.",
    ),
    ingredienser("Ingredienser: havregryn, sukker, honning, rosiner, salt.", "Havregryn", "Sukker", "Honning", "Rosiner"),
    ingredienser("Ingredienser: sukker, hasselnøtter, rapsolje, kakao, melkepulver.", "Sukker", "Hasselnøtter", "Kakao", "Melkepulver"),
    ingredienser("Ingredienser: vann, eplejuice, sukker, bringebær, aroma.", "Vann", "Eplejuice", "Bringebær", "Sukker"),
    ingredienser("Ingredienser: tomater, løk, rapsolje, sukker, salt.", "Tomater", "Løk", "Rapsolje", "Sukker"),
    Faktasporsmal(
        "Kjøttdeigen er merket «Siste forbruksdag» i går. Hva gjør du?", "Lar være å spise den", "«Siste forbruksdag» står på mat som fort kan bli farlig. Etter den datoen skal du ikke spise den.",
        "Gjelder merket smaken eller sikkerheten?", "Bakteriene som gjør deg syk, kan verken ses, luktes eller smakes.", HOLDBARHET,
        "Lukter på den og bestemmer meg" to "Det går fint med «Best før». Her kan det være bakterier du ikke kan lukte.",
        "Fryser den og spiser den i morgen" to "Da er det for seint. Den må fryses før datoen er gått ut.",
        "Skraper av det ytterste" to "Bakteriene er ikke bare ytterst, særlig ikke når kjøttet er malt.",
    ),
    Faktasporsmal(
        "Melka gikk ut på «Best før» i går. Den har stått kaldt. Hva gjør du?", "Ser, lukter og smaker på den", "«Best før» gjelder kvaliteten. Maten er ofte god etter datoen, og sansene dine er flinkere enn stempelet.",
        "Gjelder merket smaken eller sikkerheten?", "«Best før» betyr ikke «farlig etter».", HOLDBARHET,
        "Heller den ut med en gang" to "Det er synd på både melka og kua. Den kan være helt fin.",
        "Drikker den uten å sjekke" to "Den er sikkert fin, men lukt på den først. Det angrer du ikke på hvis den er sur.",
        "Setter den på benken" to "Da blir den i hvert fall dårlig. Melk skal stå kaldt.",
    ),
    Faktasporsmal(
        "Hva betyr «Siste forbruksdag»?", "Ikke spis maten etter denne datoen", "Merket står på mat som fort blir dårlig, og som du kan bli alvorlig syk av etter datoen.",
        "Hva betyr ordet «siste»?", "Dette er det strengeste av de to datomerkene.", HOLDBARHET,
        "Maten er best før denne datoen" to "Det er det «Best før» betyr. Dette merket er strengere.",
        "Butikken må selge den innen da" to "Det må de også, men merket er for deg som skal spise maten.",
        "Maten må spises akkurat den dagen" to "Du kan spise den før også. Du kan bare ikke vente lenger.",
    ),
    Faktasporsmal(
        "Hva betyr «Best før»?", "Maten holder kvaliteten minst så lenge", "Etter datoen kan maten være like god. Se, lukt og smak på den.",
        "Blir maten farlig på et klokkeslett?", "Merket handler om kvaliteten, og ikke om du blir syk.", HOLDBARHET,
        "Maten er farlig etter datoen" to "Det er «Siste forbruksdag» som er det strenge merket.",
        "Maten ble laget den dagen" to "Datoen sier noe om framtida, og ikke om når maten ble laget.",
        "Maten kan ikke selges etterpå" to "Butikken kan selge den, men må si fra om at datoen er gått ut.",
    ),
    Faktasporsmal(
        "Når kan du stole på datoen på en pakke?", "Så lenge den er uåpnet og oppbevart riktig", "Når du har åpnet pakka, eller den har stått varmt, gjelder ikke datoen lenger.",
        "Hva skjer med maten når pakka åpnes?", "Fabrikken vet ikke hva du gjør med pakka hjemme.", HOLDBARHET,
        "Alltid, uansett" to "Melk som har stått i sola, bryr seg ikke om datoen.",
        "Bare på mandager" to "Ukedagen er uskyldig.",
        "Bare etter at den er åpnet" to "Det er omvendt.",
    ),
    Faktasporsmal(
        "I tabellen står det «Karbohydrat 12 g, hvorav sukkerarter 10 g». Hva betyr det?", "10 av de 12 grammene er sukkerarter", "«Hvorav» betyr «og av dette». Sukkerartene er alt regnet med i karbohydratet.",
        "Hva betyr ordet «hvorav»?", "Sukkerarter er én type karbohydrat. Er de regnet med eller ikke?", NAERINGSDEKLARASJON,
        "Det er 22 gram karbohydrat til sammen" to "Da teller du sukkerartene to ganger. De er alt med i de 12.",
        "Det er 10 prosent sukkerarter i karbohydratet" to "Tallet er i gram, og ikke i prosent. 10 av 12 er mye mer enn 10 prosent.",
        "Det er 2 gram sukkerarter" to "2 gram er det som ikke er sukkerarter.",
    ),
    Faktasporsmal(
        "Hvor mye mat gjelder tallene i tabellen over næringsinnhold for?", "100 gram eller 100 milliliter", "Alle bruker det samme, så du kan sammenligne to varer selv om pakkene er ulike.",
        "Hvordan kan man sammenligne en stor og en liten pakke?", "Det er en mengde som er lett å regne prosent av.", NAERINGSDEKLARASJON,
        "Hele pakka" to "Da kunne du ikke sammenlignet en stor og en liten pakke.",
        "En vanlig porsjon" to "Den kan stå der i tillegg, men folk er ikke enige om hva en porsjon er.",
        "Det du trenger på en dag" to "Det er ulikt fra person til person, og står ikke der.",
    ),
    Faktasporsmal(
        "Hva er det frivillig å ha med i tabellen over næringsinnhold?", "Kostfiber", "Fett, mettede fettsyrer, karbohydrat, sukkerarter, protein, salt og energi må alltid være med. Kostfiber kan de velge å ta med.",
        "Hvilken av dem mangler på noen av pakkene i skapet?", "Det er den vi ikke klarer å fordøye.", NAERINGSDEKLARASJON,
        "Fett" to "Fett må alltid være med.",
        "Protein" to "Protein må alltid være med.",
        "Salt" to "Salt må alltid være med, og står nederst.",
    ),
    Faktasporsmal(
        "Hvordan ser du at en vare har noe i seg som mange er allergiske mot?", "Det er uthevet i ingredienslista", "Det kan være skrevet med fet skrift, i kursiv eller med strek under, så det er lett å finne.",
        "Hva skiller seg ut når du ser på lista?", "Let etter ord som ser annerledes ut enn resten, for eksempel melk, egg eller hvete.", ALLERGENER,
        "Det står på engelsk" to "Språket er det samme som i resten av lista. Se heller etter hvordan ordet er skrevet.",
        "Det står alltid sist" to "Rekkefølgen går etter vekt, så det kan stå hvor som helst.",
        "Du må ringe fabrikken" to "Det trengs ikke. Det skal stå på pakka.",
    ),
    Faktasporsmal(
        "Hva betyr merket «Nøkkelhullet»?", "Mindre mettet fett, sukker og salt enn i lignende varer", "Merket er laget av myndighetene. Det sammenligner varer av samme slag, og stiller også krav til kostfiber og fullkorn.",
        "Hva kan man sammenligne to nesten like varer på?", "Det handler om hva som er i maten, og ikke om hvor den kommer fra.", Kilde("Helsenorge: Nøkkelhullet", "https://www.helsenorge.no/kosthold-og-ernaring/nokkelhullet/"),
        "Varen er laget av norske råvarer" to "Det er merket «Nyt Norge» som sier det.",
        "Varen er økologisk" to "Det er Ø-merket fra Debio som sier det.",
        "Pakka kan låses igjen" to "Det hadde vært praktisk, men nei.",
    ),
    Faktasporsmal(
        "Hva betyr merket «Nyt Norge»?", "Råvarene er norske, og maten er laget her", "Maten skal også være pakket i Norge. Merket sier hvor maten kommer fra, og ikke hva som er i den.",
        "Handler merket om innholdet eller om hvor maten kommer fra?", "Navnet har et land i seg.", Kilde("Nyt Norge: Om merkeordningen Nyt Norge", "https://www.nytnorge.no/om-nyt-norge/"),
        "Den har lite sukker og salt" to "Det er «Nøkkelhullet» som handler om det.",
        "Den er laget for eksport" to "Den er laget for butikkene her hjemme.",
        "Den kan bare selges 17. mai" to "Den selges hele året. Is også.",
    ),
    Faktasporsmal(
        "På et yoghurtbeger står det «jordbær (8 %)». Hva betyr det?", "8 av 100 gram er jordbær", "Prosent betyr hundredeler. Når jordbær er med i navnet på varen, må det stå hvor mye det er av dem.",
        "Hva betyr prosent?", "Tenk deg at du har 100 gram av yoghurten.", INGREDIENSLISTE,
        "Det er 8 jordbær i begeret" to "Tallet er i prosent. Antall jordbær må du telle selv, hvis du finner dem.",
        "Det er 8 gram jordbær uansett størrelse" to "Prosent følger størrelsen. I et dobbelt så stort beger er det dobbelt så mye jordbær.",
        "8 av 10 liker jordbær" to "Det kan godt hende, men det er ikke det som står der.",
    ),
    Faktasporsmal(
        "Hvor kaldt bør det være i kjøleskapet?", "Mellom 0 og 4 grader", "Bakterier vokser seint når det er kaldt. Blir det kuldegrader, fryser salaten.",
        "Hva liker bakterier dårligst?", "Det skal være så kaldt som mulig uten at maten fryser.", OPPBEVARING,
        "Rundt 8 grader" to "Det er for varmt. Da holder maten seg kortere.",
        "Rundt 12 grader" to "Det er for varmt. Det er mer som en kald gang.",
        "Kaldere enn 10 kuldegrader" to "Da er det en fryser.",
    ),
)

private fun ingredienser(liste: String, mest: String, vararg andre: String) = Faktasporsmal(
    "$liste Hva er det mest av?", mest, "Ingrediensene står etter vekt, med det det er mest av først.",
    "Er rekkefølgen på lista tilfeldig?", "Ingrediensene er sortert etter vekt. Hvor står den tyngste?", INGREDIENSLISTE,
    *andre.map { it to "Det som står lenger bak på lista, er det mindre av." }.toTypedArray(),
)

// Regne med tabellen

/** Linjene i tabellen, i den rekkefølgen de skal ha på pakka. Energien er ikke med, for den regner vi ikke med her. */
private class Tabellinje(val navn: String, val hvorav: Boolean, val tideler: (Matvare) -> Int)

private val FETTLINJE = Tabellinje("fett", false, Matvare::fett)
private val KARBOHYDRATLINJE = Tabellinje("karbohydrat", false, Matvare::karbohydrat)
private val SUKKERLINJE = Tabellinje("sukkerarter", true, Matvare::sukkerarter)
private val PROTEINLINJE = Tabellinje("protein", false, Matvare::protein)
private val LINJER = listOf(
    FETTLINJE, Tabellinje("mettede fettsyrer", true, Matvare::mettet), KARBOHYDRATLINJE, SUKKERLINJE,
    Tabellinje("kostfiber", false, Matvare::fiber), PROTEINLINJE, Tabellinje("salt", false, Matvare::salt),
)

/** På pakka står det hele gram fra 10 gram og oppover, og en desimal under. */
internal fun paaPakka(tideler: Int): Int = if (tideler < 100) tideler else (tideler + 5) / 10 * 10

private fun Matvare.paa(linje: Tabellinje): Int = paaPakka(linje.tideler(this))

/** Hvor mye [gram] er av 100 gram, og hvordan man regner det ut. */
internal enum class Mengde(val gram: Int, val del: String, val metode: String) {
    TI(10, "en tidel av", "del på 10"), FEMTI(50, "halvparten av", "del på 2"), TO_HUNDRE(200, "det dobbelte av", "gang med 2"), TRE_HUNDRE(300, "tre ganger så mye som", "gang med 3"),
    ;

    fun av(tideler: Int): BigDecimal = BigDecimal.valueOf(tideler.toLong() * gram, 3)

    fun regnestykke(tideler: Int): String = when (this) {
        TI -> "${gram(tideler)} : 10"
        FEMTI -> "${gram(tideler)} : 2"
        TO_HUNDRE -> "2 · ${gram(tideler)}"
        TRE_HUNDRE -> "3 · ${gram(tideler)}"
    } + " = ${av(tideler).norsk()}"

    fun tilbake(tideler: Int): String = when (this) {
        TI -> "10 · ${av(tideler).norsk()}"
        FEMTI -> "2 · ${av(tideler).norsk()}"
        TO_HUNDRE -> "${av(tideler).norsk()} : 2"
        TRE_HUNDRE -> "${av(tideler).norsk()} : 3"
    } + " = ${gram(tideler)}"

    /** Svaret skal ha høyst én desimal, så det går greit i hodet. */
    fun lett(tideler: Int): Boolean = tideler > 0 && (av(tideler) * BigDecimal.TEN).stripTrailingZeros().scale() <= 0
}

private val I_GRAM = Svarform.Tall(bak = " g")

private fun naeringstabell(random: Random): Oppgave = if (random.nextInt(4) == 0) utenSukkerarter(random) else porsjon(random)

private fun porsjon(random: Random): Oppgave {
    val (mat, mengde, linje) = generateSequence {
        val mat = MATVARER.filter { it.mengder.isNotEmpty() }.random(random)
        val gram = mat.mengder.random(random)
        Triple(mat, Mengde.entries.first { it.gram == gram }, listOf(FETTLINJE, KARBOHYDRATLINJE, SUKKERLINJE, PROTEINLINJE).random(random))
    }.first { (mat, mengde, linje) -> mengde.lett(mat.paa(linje)) }
    val tideler = mat.paa(linje)
    val svar = mengde.av(tideler)
    val feil = listOf(KjentFeil(BigDecimal.valueOf(tideler.toLong(), 1), "Det er det som er i 100 g. Her er det ${mengde.gram} g.")) +
        Mengde.entries.filter { it != mengde }.map { KjentFeil(it.av(tideler), "Det er det som er i ${it.gram} g. Her er det ${mengde.gram} g.") } +
        LINJER.filter { it !== linje && mat.paa(it) > 0 }.map { KjentFeil(mengde.av(mat.paa(it)), "Du har regnet riktig, men på linja med ${it.navn}. Finn linja med ${linje.navn}.") }
    return oppgave(
        "naeringstabell", Nivaa.TRE, "Hvor mange gram ${linje.navn} er det i ${mengde.gram} g ${mat.navn}?", svar.norsk(),
        listOf(
            Losning(
                "Gå ut fra 100 g", "Hvor mye er ${mengde.gram} g sammenlignet med 100 g?",
                "${mengde.gram} g er ${mengde.del} 100 g. Finn linja med ${linje.navn}, og ${mengde.metode}.",
                listOf(Linje("${gram(tideler)} g", "Så mye ${linje.navn} er det i 100 g."), Linje(mengde.regnestykke(tideler), "${mengde.gram} g er ${mengde.del} 100 g.")),
            ),
        ),
        Linje(mengde.tilbake(tideler), "Da er vi tilbake på 100 g."), feil, form = I_GRAM,
    ).copy(bilde = mat.tabell(), oppslag = mat.kilde)
}

/** «Hvorav» lurer mange. Sukkerartene er en del av karbohydratet, og ikke noe som kommer i tillegg. */
private fun utenSukkerarter(random: Random): Oppgave {
    val mat = MATVARER.filter { val (alt, sukker) = it.paa(KARBOHYDRATLINJE) to it.paa(SUKKERLINJE); sukker > 0 && alt > sukker && (alt < 100 || sukker % 10 == 0) }.random(random)
    val (alt, sukker) = mat.paa(KARBOHYDRATLINJE) to mat.paa(SUKKERLINJE)
    return oppgave(
        "naeringstabell", Nivaa.TRE, "Hvor mange gram av karbohydratet i 100 g ${mat.navn} er ikke sukkerarter?", gram(alt - sukker),
        listOf(
            Losning(
                "Hvorav betyr «og av dette»", "Er sukkerartene en del av karbohydratet, eller kommer de i tillegg?", "Sukkerartene er en del av karbohydratet. Trekk dem fra.",
                listOf(Linje("${gram(alt)} $MINUS ${gram(sukker)} = ${gram(alt - sukker)}", "Resten er for det meste stivelse.")),
            ),
        ),
        Linje("${gram(sukker)} + ${gram(alt - sukker)} = ${gram(alt)}", "Sukkerartene og resten er til sammen alt karbohydratet."),
        listOf(
            KjentFeil(BigDecimal.valueOf((alt + sukker).toLong(), 1), "Du la sammen. Sukkerartene er alt regnet med i karbohydratet, så du må trekke dem fra."),
            KjentFeil(BigDecimal.valueOf(sukker.toLong(), 1), "Det er sukkerartene. Spørsmålet er hvor mye som ikke er det."),
            KjentFeil(BigDecimal.valueOf(alt.toLong(), 1), "Det er alt karbohydratet. Trekk fra sukkerartene."),
        ),
        form = I_GRAM,
    ).copy(bilde = mat.tabell(), oppslag = mat.kilde)
}

private const val TABELLBREDDE = 200.0
private const val LINJEHOYDE = 17.0
private const val TOPP = 34.0

/** Tabellen slik den kan stå på en pakke. */
private fun Matvare.tabell(): Bilde {
    val hoyde = TOPP + LINJEHOYDE * LINJER.size + 4
    val lag = listOf(
        Lag.Flate(rektangel(0.0, 0.0, TABELLBREDDE, hoyde, 8.0), Farge.HVIT),
        Lag.Skrift(storForbokstav(navn), 10.0, 14.0, 7.5, Farge.SVART, 180.0, Justering.VENSTRE),
        Lag.Skrift("Næringsinnhold per 100 g", 10.0, 27.0, 6.0, Farge.ASFALT, 180.0, Justering.VENSTRE),
    ) + LINJER.flatMapIndexed { nr, linje ->
        val y = TOPP + LINJEHOYDE * nr
        listOf(
            Lag.Strek("M10 ${tall(y)} H190", if (linje.hvorav) Farge.FORTAU else Farge.SVART, if (linje.hvorav) 0.8 else 1.0, rund = false),
            Lag.Skrift(if (linje.hvorav) "hvorav ${linje.navn}" else storForbokstav(linje.navn), if (linje.hvorav) 20.0 else 10.0, y + 12, 6.8, Farge.SVART, 125.0, Justering.VENSTRE),
            Lag.Skrift("${gram(paa(linje))} g", 190.0, y + 12, 6.8, Farge.SVART, 45.0, Justering.HOYRE),
        )
    }
    val innhold = LINJER.joinToString { (if (it.hvorav) "hvorav " else "") + "${it.navn} ${gram(paa(it))} g" }
    return Bilde("Næringsinnhold per 100 g $navn: $innhold.", Vektortegning(TABELLBREDDE, hoyde, lag))
}
