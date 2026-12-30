package no.topplue.oppgaver

import kotlin.random.Random

/** Muskler etter kapittel 20 i docs/metodeguide.md: bare de store gruppene, hvor de sitter og hva de gjør. */
internal val muskler: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::muskelNavn, ::muskelSted),
    Nivaa.TO to listOf(::muskelJobb, ::muskelMakker),
    Nivaa.TRE to listOf(::muskelIBruk, { MUSKELFAKTA.random(it).oppgave("muskelFakta", Nivaa.TRE, it) }),
)

/**
 * De store muskelgruppene. Navnene står i flertall, for vi har én på hver side.
 * [sted], [jobb] og [igjen] er slik de står i en setning: «Biceps sitter foran på overarmen og bøyer albuen.»
 */
internal enum class Muskel(
    override val navn: String,
    override val sted: String,
    val jobb: String,
    /** Noe å kjenne dem igjen på, uten å si navnet. */
    val kjennetegn: String,
    val kilde: Kilde,
    override val latin: String? = null,
    override val engelsk: String? = null,
) : Kroppsdel {
    BICEPS("biceps", "foran på overarmen", "bøyer albuen", "Navnet er latin og betyr «to hoder».", sml("Musculus biceps brachii", "musculus_biceps_brachii")),
    TRICEPS("triceps", "bak på overarmen", "strekker albuen", "Navnet er latin og betyr «tre hoder».", sml("Musculus triceps brachii", "musculus_triceps_brachii")),
    DELTA("deltamusklene", "utenpå skulderen", "løfter armen ut til siden", "De har navn etter en gresk bokstav som ser ut som en trekant.", DELTAMUSKELEN, latin = "deltoideus", engelsk = "delts"),
    BRYST("brystmusklene", "foran på brystkassa", "fører armen inn foran kroppen", "De jobber hardt i armhevinger.", sml("Musculus pectoralis major", "musculus_pectoralis_major"), latin = "pectoralis", engelsk = "pecs"),
    MAGE("magemusklene", "foran på magen", "bøyer overkroppen framover", "Når de synes godt, kalles de «sixpack». De er der ellers også.", sml("Musculus rectus abdominis", "musculus_rectus_abdominis"), latin = "rectus abdominis", engelsk = "abs"),
    KAPPE("kappemusklene", "i nakken og øverst på ryggen", "trekker skulderen opp", "De har samme navn som noe superhelter går med.", sml("Musculus trapezius", "musculus_trapezius"), latin = "trapezius", engelsk = "traps"),
    RYGG("de brede ryggmusklene", "nederst og på sidene av ryggen", "trekker armen ned og bakover", "De har navn etter formen, og de er ikke smale.", sml("Musculus latissimus dorsi", "musculus_latissimus_dorsi"), latin = "latissimus dorsi", engelsk = "lats"),
    SETE("setemusklene", "i rumpa", "fører beinet bakover", "Hvis du sitter nå, sitter du på dem.", sml("Setemuskler", "setemuskler"), latin = "gluteus", engelsk = "glutes"),
    QUADRICEPS("quadriceps", "foran på låret", "strekker kneet", "Navnet er latin og betyr «fire hoder».", sml("Musculus quadriceps femoris", "musculus_quadriceps_femoris"), engelsk = "quads"),
    HAMSTRINGS("hamstrings", "bak på låret", "bøyer kneet", "Navnet er engelsk, og ingen har orket å finne på et norsk.", sml("Hamstrings", "hamstrings")),
    LEGG("leggmusklene", "bak på leggen", "løfter deg opp på tå", "De ender i en tykk sene som er festet til hælen.", sml("Beinet", "beinet"), latin = "gastrocnemius og soleus", engelsk = "calves"),
    ;

    val setning: String get() = "${storForbokstav(navn)} sitter $sted og $jobb."
}

/**
 * Muskler som er med på noe av det samme. Står de som svar ved siden av hverandre, kan to svar være riktige.
 * For eksempel hjelper leggmusklene til med å bøye kneet.
 */
private val LIGNER: Set<Set<Muskel>> = setOf(
    setOf(Muskel.DELTA, Muskel.KAPPE), setOf(Muskel.DELTA, Muskel.BICEPS), setOf(Muskel.DELTA, Muskel.BRYST), setOf(Muskel.DELTA, Muskel.RYGG),
    setOf(Muskel.BRYST, Muskel.RYGG), setOf(Muskel.BRYST, Muskel.BICEPS), setOf(Muskel.BRYST, Muskel.KAPPE), setOf(Muskel.BRYST, Muskel.TRICEPS),
    setOf(Muskel.RYGG, Muskel.TRICEPS), setOf(Muskel.RYGG, Muskel.KAPPE), setOf(Muskel.RYGG, Muskel.SETE),
    setOf(Muskel.MAGE, Muskel.QUADRICEPS), setOf(Muskel.SETE, Muskel.HAMSTRINGS), setOf(Muskel.HAMSTRINGS, Muskel.LEGG),
)

internal fun ligner(a: Muskel, b: Muskel): Boolean = a == b || setOf(a, b) in LIGNER

/** Tre muskler som ikke kan være riktige når [riktig] er det. */
private fun andre(riktig: Muskel, random: Random): List<Muskel> = Muskel.entries.filterNot { ligner(it, riktig) }.shuffled(random).take(3)

/** De gale svarene, med bilde av både den riktige muskelen og den eleven svarte. */
private fun List<Muskel>.somFeil(riktig: Kroppsdel, svar: (Muskel) -> String = Muskel::fulltNavn, forklaring: (Muskel) -> String = Muskel::setning): List<KjentFeil> =
    map { KjentFeil(svar(it), forklaring(it), forklaringsbilde(riktig, valgt = it)) }

private fun losningOm(muskel: Muskel, hint1: String, hint2: String) =
    Losning("Hvor den sitter, og hva den gjør", hint1, hint2, listOfNotNull(Linje(storForbokstav(muskel.navn), "De sitter ${muskel.sted} og ${muskel.jobb}."), muskel.andreNavn()))

// Nivå 1: navn og sted

private fun muskelNavn(random: Random): Oppgave {
    val muskel = Muskel.entries.random(random)
    return flervalg(
        "muskelNavn", Nivaa.EN, "Hva heter de røde musklene?", muskel.fulltNavn, (Muskel.entries - muskel).shuffled(random).take(3).somFeil(muskel),
        losningOm(muskel, "Hvor på kroppen er det rødt?", "De ${muskel.jobb}. ${muskel.kjennetegn}"), random,
    ).copy(bilde = muskel.bilde(), oppslag = muskel.kilde)
}

/** Navnene på resten sier selv hvor de sitter. Å spørre hvor magemusklene er, blir litt for snilt. */
private val SKJULT_STED = listOf(Muskel.BICEPS, Muskel.TRICEPS, Muskel.DELTA, Muskel.KAPPE, Muskel.RYGG, Muskel.SETE, Muskel.QUADRICEPS, Muskel.HAMSTRINGS)

private fun muskelSted(random: Random): Oppgave {
    val muskel = SKJULT_STED.random(random)
    val andre = (Muskel.entries - muskel).shuffled(random).take(3)
    val oppgave = if (random.nextBoolean()) flervalg(
        "muskelSted", Nivaa.EN, "Hvor sitter ${muskel.fulltNavn}?", storForbokstav(muskel.sted), andre.somFeil(muskel, { storForbokstav(it.sted) }) { "Der sitter ${it.navn}." },
        losningOm(muskel, "Hva bruker du dem til?", "De ${muskel.jobb}. Tenk deg at du skulle gjort det med et tau. Hvor måtte du ha festet det?"), random,
    ) else flervalg(
        "muskelSted", Nivaa.EN, "Hvilke muskler sitter ${muskel.sted}?", muskel.fulltNavn, andre.somFeil(muskel),
        losningOm(muskel, "Hva skjer når musklene der trekker seg sammen?", "De ${muskel.jobb}. ${muskel.kjennetegn}"), random,
    )
    return oppgave.copy(oppslag = muskel.kilde)
}

// Nivå 2: hva musklene gjør, og hvem som gjør det motsatte

private fun muskelJobb(random: Random): Oppgave {
    val muskel = Muskel.entries.random(random)
    val andre = andre(muskel, random)
    val oppgave = if (random.nextBoolean()) flervalg(
        "muskelJobb", Nivaa.TO, "Hvilke muskler ${muskel.jobb}?", muskel.fulltNavn, andre.somFeil(muskel),
        losningOm(muskel, "Hvor på kroppen må de sitte for å få til det?", "En muskel kan bare trekke, og aldri dytte. Disse trekker fra plassen sin ${muskel.sted}."), random,
    ) else flervalg(
        "muskelJobb", Nivaa.TO, "Hva gjør ${muskel.fulltNavn}?", storForbokstav(muskel.jobb), andre.somFeil(muskel, { storForbokstav(it.jobb) }) { "Det er det ${it.navn} som gjør." },
        losningOm(muskel, "Hvor sitter de?", "De sitter ${muskel.sted}. Hva skjer når de trekker seg sammen og blir kortere?"), random,
    )
    return oppgave.copy(oppslag = muskel.kilde)
}

/** Den ene siden av et muskelpar. [igjen] er det de gjør når den andre siden har gjort sitt: «strekker den igjen». */
internal class Parside(val del: Kroppsdel, val jobb: String, val igjen: String, val kilde: Kilde, val passerIkke: Set<Muskel>) {
    val navn: String get() = del.navn
    val fulltNavn: String get() = del.fulltNavn
    val sted: String get() = del.sted
}

private fun Muskel.parside(igjen: String, jobb: String = this.jobb, passerIkke: Set<Muskel> = emptySet()) =
    Parside(this, jobb, igjen, kilde, passerIkke + this + Muskel.entries.filter { ligner(it, this) })

/** Muskler som trekker hver sin vei i det samme leddet. */
internal val MUSKELPAR: List<Pair<Parside, Parside>> = listOf(
    Muskel.BICEPS.parside("bøyer den igjen") to Muskel.TRICEPS.parside("strekker den igjen"),
    Muskel.HAMSTRINGS.parside("bøyer det igjen") to Muskel.QUADRICEPS.parside("strekker det igjen"),
    Muskel.LEGG.parside("presser den ned igjen", jobb = "presser foten ned") to
        Parside(AnnenKroppsdel.SKINNEBEIN, "løfter foten opp", "løfter den opp igjen", sml("Musculus tibialis anterior", "musculus_tibialis_anterior"), emptySet()),
    Muskel.MAGE.parside("bøyer den framover igjen") to
        Parside(AnnenKroppsdel.RYGGSTREKKERE, "retter opp overkroppen", "retter den opp igjen", sml("Musculus erector spinae", "musculus_erector_spinae"), setOf(Muskel.RYGG, Muskel.SETE, Muskel.HAMSTRINGS)),
    Muskel.DELTA.parside("løfter den ut igjen") to Muskel.RYGG.parside("trekker den inn igjen", jobb = "trekker armen inn mot kroppen"),
)

private fun muskelMakker(random: Random): Oppgave {
    val (den, makker) = MUSKELPAR.random(random).let { if (random.nextBoolean()) it else it.second to it.first }
    val andre = Muskel.entries.filterNot { it in makker.passerIkke || it.navn == den.navn }.shuffled(random).take(2)
    val sporsmal = if (random.nextBoolean()) "${storForbokstav(den.fulltNavn)} ${den.jobb}. Hvilke muskler ${makker.igjen}?" else "Hvilke muskler gjør det motsatte av ${den.fulltNavn}?"
    return flervalg(
        "muskelMakker", Nivaa.TO, sporsmal, makker.fulltNavn,
        // Paret selv er med blant svarene, for det er den vanligste feilen.
        listOf(KjentFeil(den.fulltNavn, "En muskel kan bare trekke én vei. ${storForbokstav(den.navn)} ${den.jobb}, og må ha hjelp for å komme tilbake.", forklaringsbilde(makker.del, valgt = den.del))) + andre.somFeil(makker.del),
        Losning(
            "Muskler jobber i par", "Hvilken side av kroppen må de sitte på for å trekke andre veien?",
            "En muskel kan bare trekke, og aldri dytte. Makkeren sitter ${makker.sted}.",
            listOf(Linje(storForbokstav(den.fulltNavn), "De sitter ${den.sted} og ${den.jobb}."), Linje(storForbokstav(makker.fulltNavn), "De sitter ${makker.sted} og ${makker.jobb}. Når den ene siden trekker, slapper den andre av.")),
        ), random,
    ).copy(oppslag = makker.kilde)
}

// Nivå 3: musklene i bruk

/** Noe man gjør, og musklene som får jobben. [gale] er muskler som ikke er med på akkurat det spørsmålet handler om. */
internal class Bruk(val sporsmal: String, val muskel: Muskel, val forklaring: String, vararg val gale: Muskel)

internal val I_BRUK: List<Bruk> = listOf(
    Bruk("Du løfter et glass mot munnen. Hvilke muskler bøyer armen?", Muskel.BICEPS, "De sitter foran på overarmen og bøyer albuen.", Muskel.TRICEPS, Muskel.KAPPE, Muskel.MAGE),
    Bruk("Du holder fram hånda og vrir håndflaten opp. Hvilke muskler hjelper til?", Muskel.BICEPS, "De bøyer ikke bare albuen. De vrir også underarmen utover.", Muskel.TRICEPS, Muskel.MAGE, Muskel.LEGG),
    Bruk("Du dytter opp en tung dør. Hvilke muskler strekker albuen?", Muskel.TRICEPS, "De sitter bak på overarmen, og er de eneste som strekker albuen.", Muskel.BICEPS, Muskel.KAPPE, Muskel.MAGE),
    Bruk("Du er på veg opp i en armheving. Hvilke muskler retter ut armene?", Muskel.TRICEPS, "De sitter bak på overarmen og strekker albuen.", Muskel.BICEPS, Muskel.QUADRICEPS, Muskel.SETE),
    Bruk("Du leker fly og løfter armene rett ut til siden. Hvilke muskler løfter dem?", Muskel.DELTA, "De sitter utenpå skulderen og løfter armen ut til siden. Motorlyden må du lage selv.", Muskel.TRICEPS, Muskel.MAGE, Muskel.HAMSTRINGS),
    Bruk("Du gir noen en god klem. Hvilke muskler fører armene inn foran kroppen?", Muskel.BRYST, "De går fra brystbeinet og ut til overarmen, og trekker armene inn foran kroppen.", Muskel.TRICEPS, Muskel.KAPPE, Muskel.SETE),
    Bruk("Du gjør armhevinger. Hvilke av disse musklene skyver deg opp fra gulvet?", Muskel.BRYST, "Brystmusklene og triceps skyver deg opp. Magemusklene holder kroppen rett så lenge.", Muskel.MAGE, Muskel.QUADRICEPS, Muskel.BICEPS),
    Bruk("Du ligger på ryggen og løfter hodet og skuldrene fra gulvet. Hvilke muskler bøyer overkroppen?", Muskel.MAGE, "De går fra brystkassa til bekkenet og bøyer overkroppen framover.", Muskel.SETE, Muskel.DELTA, Muskel.LEGG),
    Bruk("Du hoster. Hvilke muskler hjelper til med å presse lufta ut?", Muskel.MAGE, "De presser på innholdet i magen, så lufta skyves ut av lungene. Derfor kan magen bli støl av en lang forkjølelse.", Muskel.SETE, Muskel.BICEPS, Muskel.HAMSTRINGS),
    Bruk("Noen spør om du har ryddet rommet, og du trekker på skuldrene. Hvilke muskler løfter dem?", Muskel.KAPPE, "Den øverste delen av kappemusklene trekker skuldrene opp. Rommet er like rotete.", Muskel.BICEPS, Muskel.MAGE, Muskel.TRICEPS),
    Bruk("Du bærer to tunge handleposer. Hvilke muskler hindrer at skuldrene blir dratt ned?", Muskel.KAPPE, "De går fra nakken og ut til skulderen, og holder den oppe.", Muskel.TRICEPS, Muskel.MAGE, Muskel.HAMSTRINGS),
    Bruk("Du går på ski og drar deg fram med stavene. Hvilke muskler trekker armene ned og bakover?", Muskel.RYGG, "De går fra ryggen og ut til overarmen. De sitter på ryggen, men jobber mest med armene.", Muskel.BICEPS, Muskel.QUADRICEPS, Muskel.LEGG),
    Bruk("Du reiser deg fra sofaen. Hvilke muskler strekker hofta?", Muskel.SETE, "De fører beinet bakover, og det er det samme som å rette ut hofta når føttene står på gulvet.", Muskel.LEGG, Muskel.MAGE, Muskel.KAPPE),
    Bruk("Du står på ett bein. Hvilke muskler hindrer at hofta faller ned på den andre siden?", Muskel.SETE, "To av setemusklene går fra bekkenet til toppen av lårbeinet, og holder bekkenet vannrett.", Muskel.LEGG, Muskel.KAPPE, Muskel.TRICEPS),
    Bruk("Du sparker en ball. Hvilke muskler strekker kneet?", Muskel.QUADRICEPS, "De sitter foran på låret og strekker kneet. Om ballen går i mål, er en annen sak.", Muskel.HAMSTRINGS, Muskel.SETE, Muskel.LEGG),
    Bruk("Du setter deg sakte ned på en stol. Hvilke muskler holder igjen, så du ikke dumper ned?", Muskel.QUADRICEPS, "De sitter foran på låret. De bremser når du setter deg, og strekker kneet når du reiser deg.", Muskel.BICEPS, Muskel.DELTA, Muskel.KAPPE),
    Bruk("Du løper og drar hælen opp mot rumpa. Hvilke muskler bøyer kneet?", Muskel.HAMSTRINGS, "De sitter bak på låret og bøyer kneet.", Muskel.QUADRICEPS, Muskel.DELTA, Muskel.MAGE),
    Bruk("Kakeboksen står på den øverste hylla, og du må opp på tå. Hvilke muskler løfter deg?", Muskel.LEGG, "De trekker i hælen gjennom akillessenen, og løfter deg opp på tå.", Muskel.HAMSTRINGS, Muskel.MAGE, Muskel.BICEPS),
)

private fun muskelIBruk(random: Random): Oppgave {
    val bruk = I_BRUK.random(random)
    return flervalg(
        "muskelIBruk", Nivaa.TRE, bruk.sporsmal, bruk.muskel.fulltNavn, bruk.gale.toList().somFeil(bruk.muskel),
        Losning(
            "Hvem trekker?", "Hvor på kroppen må de sitte for å trekke i riktig retning?", "Se etter noen som sitter ${bruk.muskel.sted}.",
            listOfNotNull(Linje(storForbokstav(bruk.muskel.navn), bruk.forklaring), bruk.muskel.andreNavn()),
        ), random,
    ).copy(oppslag = if (bruk.sporsmal.startsWith("Du gjør armhevinger")) ARMHEVINGER else bruk.muskel.kilde)
}

internal val MUSKELFAKTA: List<Faktasporsmal> = listOf(
    Faktasporsmal(
        "Hva fester musklene til knoklene?", "Sener", "Senene er sterke strenger mellom muskelen og knokkelen. Når muskelen trekker seg sammen, drar senen i knokkelen.",
        "Hva er det stramme du kan kjenne rett over hælen?", "De ser nesten ut som tau, og en av dem har navn etter Akilles.", sml("Sene", "sene"),
        "Leddbånd" to "Leddbånd holder to knokler sammen i et ledd. De er ikke festet til muskler.",
        "Brusk" to "Brusken ligger ytterst på knoklene i leddet, og tåler trykk.",
        "Nerver" to "Nervene gir musklene beskjed om å trekke seg sammen. De holder ingenting fast.",
    ),
    Faktasporsmal(
        "Hvordan får en muskel en knokkel til å flytte seg?", "Den blir kortere og drar i knokkelen", "Muskler kan bare trekke seg sammen. Derfor trengs det en annen muskel for å komme tilbake.",
        "Kan man dytte noe med et tau?", "Tenk på musklene som tau. Hva kan et tau gjøre, og hva kan det ikke?", MUSKLENE,
        "Den blir lengre og dytter på knokkelen" to "En muskel kan ikke dytte. Den kan bare trekke seg sammen eller slappe av.",
        "Den roterer rundt knokkelen" to "Muskelen er festet i begge ender og kan ikke gå rundt.",
        "Den gjør knokkelen lettere" to "Knokkelen veier det samme hele tiden. Det er muskelen som må ta i.",
    ),
    Faktasporsmal(
        "Hvilken muskel pumper blodet rundt i kroppen?", "Hjertet", "Hjertet er en hul muskel. Den trekker seg sammen og presser blodet ut i kroppen, også når du sover.",
        "Hva er det du kan kjenne slå?", "Den er hul, og sitter i brystet.", LILLE_MUSKLENE,
        "Mellomgulvet" to "Mellomgulvet er pustemuskelen. Det sørger for luft, og ikke for blod.",
        "Leveren" to "Leveren er et organ, men ikke en muskel.",
        "Lungene" to "Lungene er ikke muskler. De fylles med luft fordi mellomgulvet drar i dem.",
        viser = AnnenKroppsdel.HJERTET,
    ),
    Faktasporsmal(
        "Hvilken muskel er viktigst når du puster?", "Mellomgulvet", "Mellomgulvet, eller diafragma, ligger som en kuppel under lungene. Når det trekker seg sammen, blir det flatere, og lufta suges inn.",
        "Hva ligger rett under lungene?", "Den skiller brystet fra magen, og er formet som en kuppel.", sml("Mellomgulvet", "mellomgulvet"),
        "Hjertet" to "Hjertet er en muskel, men det pumper blod.",
        "Lungene" to "Lungene er ikke muskler. De må ha hjelp til å fylles.",
        "Magemusklene" to "Magemusklene hjelper til når du hoster eller blåser hardt. Vanlig pust klarer du uten.",
        viser = AnnenKroppsdel.MELLOMGULVET,
    ),
    Faktasporsmal(
        "Hvilken av disse musklene kan du ikke styre selv?", "Hjertemuskelen", "Hjertet slår av seg selv. Det er like greit, for vi hadde sikkert glemt det.",
        "Hvilken av dem jobber når du sover og ikke tenker på noe?", "Prøv å stramme dem én etter én. Hvilken hører ikke etter?", LILLE_MUSKLENE,
        "Biceps" to "Biceps strammer du når du bøyer albuen, og det bestemmer du selv.",
        "Leggmusklene" to "Leggmusklene bruker du når du går opp på tå, og det bestemmer du selv.",
        "Setemusklene" to "Setemusklene kan du stramme akkurat nå, uten at noen merker det.",
        viser = AnnenKroppsdel.HJERTET,
    ),
    Faktasporsmal(
        "Hva betyr navnet «biceps»?", "To hoder", "Hodene er de to stedene øverst der muskelen er festet. Øyne og ører har den ikke.",
        "Hva betyr «bi» når en sykkel heter «bicycle» på engelsk?", "«Ceps» kommer av det latinske ordet for hode. Hvor mange hjul har en sykkel?", sml("Biceps", "biceps"),
        "Tre hoder" to "Det er triceps som har tre. «Tri» betyr tre.",
        "Fire hoder" to "Det er quadriceps som har fire.",
        "Stor kule" to "Den kan se slik ut, men «ceps» kommer av det latinske ordet for hode.",
        viser = Muskel.BICEPS,
    ),
    Faktasporsmal(
        "Hva betyr navnet «triceps»?", "Tre hoder", "«Tri» betyr tre, som i triangel. Hodene er stedene der muskelen er festet øverst.",
        "Hvor mange kanter har et triangel?", "«Ceps» kommer av det latinske ordet for hode, og «tri» er et tall.", sml("Triceps", "triceps"),
        "To hoder" to "Det er biceps som har to. «Bi» betyr dobbelt.",
        "Fire hoder" to "Det er quadriceps som har fire.",
        "Bak på armen" to "Der sitter den, men det er ikke det navnet betyr.",
        viser = Muskel.TRICEPS,
    ),
    Faktasporsmal(
        "Hva betyr navnet «quadriceps»?", "Fire hoder", "Den er satt sammen av fire deler som alle strekker kneet. På norsk heter den den firehodete knestrekkeren, og det er litt langt å rope.",
        "Hvor mange hjul har en quad, altså en firehjuling?", "«Ceps» kommer av det latinske ordet for hode, og den første delen er et tall.", sml("Quadriceps", "quadriceps"),
        "To hoder" to "Det er biceps som har to.",
        "Tre hoder" to "Det er triceps som har tre.",
        "Kvadratisk hode" to "Ordene er i slekt, men her betyr «quadri» et tall.",
        viser = Muskel.QUADRICEPS,
    ),
    Faktasporsmal(
        "Når er du vanligvis mest støl etter en hard økt?", "Etter ett til to døgn", "Stølheten kommer litt etter litt, og er verst etter 24 til 48 timer. Så går den over.",
        "Hvilken dag er trappa verst etter en lang fjelltur?", "Det er sjelden verst med en gang.", STOLHET,
        "Med en gang" to "Da er du sliten. Stølheten kommer senere.",
        "Etter en time" to "Da har den så vidt begynt. Den øker utover dagen.",
        "Etter to uker" to "Da er den som regel borte for lengst.",
    ),
    Faktasporsmal(
        "Hva er det som gjør deg støl?", "Små rifter i musklene", "Uvant arbeid gir bitte små rifter i musklene. Det er ufarlig og går over av seg selv.",
        "Hvorfor blir du mest støl av noe du ikke er vant til?", "Musklene har fått små skader som kroppen reparerer selv.", STOLHET,
        "Vann i musklene" to "Det er alltid mye vann i musklene. Omtrent tre firedeler av dem er vann.",
        "For lite søvn" to "Da blir du trøtt, men ikke støl.",
        "Kalde muskler" to "Du kan bli støl om sommeren også. Det er arbeidet som gjør det.",
    ),
    Faktasporsmal(
        "Hva skjer med muskelfibrene når du trener styrke?", "De blir tykkere", "Fibrene er de lange, tynne cellene i muskelen. Trening gjør dem tykkere, og da blir hele muskelen større og sterkere.",
        "Hvorfor blir en muskel større når du trener den?", "Du får ikke stort flere av dem, så det må skje noe med dem du har.", MUSKLENE,
        "De blir til fett" to "Muskler og fett er to forskjellige ting, og det ene blir ikke til det andre.",
        "De blir til knokler" to "Knokler er noe helt annet. Musklene er bare festet til dem.",
        "De blir kortere for alltid" to "De blir kortere når de trekker seg sammen, men de slapper av igjen.",
    ),
    Faktasporsmal(
        "Hvorfor blir du varm når du løper?", "Musklene lager varme når de jobber", "Omtrent en firedel av energien blir til bevegelse. Resten blir varme.",
        "Hvor i kroppen brukes det mest energi når du løper?", "Ikke all energien blir til bevegelse. Hva blir resten til?", MUSKLENE,
        "Skoene gnisser mot bakken" to "Litt varme blir det av det, men mest under skoen.",
        "Lufta blir varmere når du løper fort" to "Lufta er like varm. Den kjøler deg faktisk ned når du løper.",
        "Hjertet varmer opp blodet" to "Hjertet pumper blodet, og blodet frakter varmen rundt. Det meste av varmen lages et annet sted.",
    ),
    Faktasporsmal(
        "Omtrent hvor mange muskler kan du styre selv?", "Over 600", "Kroppen har over 600 av den typen muskler. Du slipper heldigvis å pugge dem her.",
        "Har du flere eller færre muskler enn knokler?", "Du har litt over 200 knokler. Muskler har du mange flere av.", MUSKLENE,
        "Omtrent 20" to "Du har mange flere. Vi har bare tatt med de største her i appen.",
        "Omtrent 100" to "Du må gange med seks, og vel så det.",
        "Over 10 000" to "Så mange er det ikke. Det er muskelfibrene det er så mange av.",
    ),
    Faktasporsmal(
        "Hva er det som lager gåsehud?", "Små muskler ved hårene i huden", "Hvert hår har en liten muskel. Når du fryser, trekker den seg sammen, så håret reiser seg og huden blir nuppete.",
        "Hva skjer med hårene på armen når du får gåsehud?", "Noe må dra i hårene for at de skal reise seg.", sml("Glatt muskulatur", "glatt_muskulatur"),
        "Luftbobler under huden" to "Det er ikke luft der. Nuppene kommer av at hårene reiser seg.",
        "Is i svetten" to "Så kald blir huden heldigvis ikke.",
        "Fettet under huden" to "Fettet holder på varmen, men det kan ikke trekke seg sammen.",
    ),
    Faktasporsmal(
        "Hva heter senen som fester leggmusklene til hælen?", "Akillessenen", "Akilles var en gresk sagnhelt som bare kunne såres i hælen. Senen har navn etter ham.",
        "Hvem ble holdt i hælen da han ble dyppet i elva?", "Den har navn etter en gresk helt med ett svakt punkt.", sml("Akillessenen", "akillessenen"),
        "Korsbåndet" to "Korsbåndene er leddbånd inne i kneet.",
        "Menisken" to "Meniskene er to skiver av brusk i kneet.",
        "Mellomgulvet" to "Mellomgulvet er pustemuskelen, og sitter et godt stykke høyere opp.",
        viser = AnnenKroppsdel.AKILLESSENEN,
    ),
)
