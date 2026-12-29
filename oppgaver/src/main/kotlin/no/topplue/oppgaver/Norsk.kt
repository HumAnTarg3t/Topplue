package no.topplue.oppgaver

import kotlin.random.Random

internal val norsk: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::stavelser, ::enkelEllerDobbel),
    Nivaa.TO to listOf(::ettEllerToOrd, ::kjEllerSj, ::etEllerEn, ::forEllerFaar),
    Nivaa.TRE to listOf(::ogEllerAa, ::toBetydninger, ::nyeOrd),
)

internal const val EN_ELLER_EI = "en eller ei"

private const val VELG_ORD = "Hvilket ord er skrevet riktig?"
private const val ORDET_MANGLER = "Hva skal stå i setningen?"

/** Et flervalg der svaret er et ord eller uttrykk. */
internal fun ordvalg(
    type: String,
    nivaa: Nivaa,
    instruks: String,
    sporsmal: String,
    svar: String,
    gale: List<KjentFeil>,
    losning: Losning,
    random: Random,
    oppslag: Kilde? = null,
): Oppgave {
    val oppgave = flervalg(type, nivaa, sporsmal, svar, gale, losning, random, instruks = instruks)
    return oppgave.copy(form = (oppgave.form as Svarform.Valg).copy(hermetegn = true), oppslag = oppslag)
}

// Stavelser

private val diftonger = listOf("ei", "ai", "au", "øy")
private val vokallyd = Regex("${diftonger.joinToString("|")}|[aeiouyæøå]")

/** Vokalene og diftongene i ordet. Hver av dem gir én stavelse. */
internal fun vokallyder(ord: String): List<String> = vokallyd.findAll(ord.lowercase()).map { it.value }.toList()

private fun stavelser(random: Random): Oppgave {
    val ord = STAVELSESORD.random(random)
    val lyder = vokallyder(ord)
    val antall = lyder.size
    val diftong = lyder.firstOrNull { it.length > 1 }
    val omDiftong = diftong?.let { "«$it» er en diftong. De to vokalene glir sammen og teller som én." }
    val telling = if (antall == 1) "Her hører vi bare «${lyder[0]}»." else "Her hører vi ${ramseOpp(lyder)}."
    val gale = (1..4).filter { it != antall }.map { valgt ->
        val forklaring = if (diftong != null && valgt == lyder.sumOf { it.length }) {
            "Det ser ut som du telte «$diftong» som to. Det er en diftong, så den teller som én."
        } else {
            "Hver stavelse har én vokallyd. $telling"
        }
        KjentFeil("$valgt", forklaring)
    }
    return flervalg(
        "stavelser", Nivaa.EN, ord, "$antall", gale,
        Losning(
            navn = "Tell vokallydene",
            hint1 = "Hvilke vokaler hører du når du sier ordet sakte?",
            hint2 = if (antall == 1) "Den første vokallyden er «${lyder[0]}». Hører du flere?" else "Den første vokallyden er «${lyder[0]}». Fortsett til slutten av ordet.",
            linjer = listOf(
                Linje(
                    lyder.joinToString(SKILLETEGN) + " → " + if (antall == 1) "1 stavelse" else "$antall stavelser",
                    omDiftong ?: "Hver stavelse har én vokallyd.",
                ),
            ),
        ),
        random,
        instruks = "Hvor mange stavelser har ordet?",
    ).copy(form = Svarform.Valg((1..4).map { "$it" }))
}

// Enkel eller dobbel konsonant

private fun enkelEllerDobbel(random: Random): Oppgave {
    val rad = KONSONANTER.random(random)
    val (setning, riktig, galt) = rad
    val (kort, lang) = listOf(riktig, galt).sortedBy { it.length }
    val plass = (1 until lang.length).first { lang[it] == lang[it - 1] && lang.removeRange(it, it + 1) == kort }
    val konsonant = lang[plass]
    val vokal = lang[plass - 2]
    val (feilen, regel) = if (riktig == lang) {
        "Vokalen «$vokal» er kort, så det skal være to konsonanter." to "Kort «$vokal», så vi skriver $konsonant to ganger."
    } else {
        "Vokalen «$vokal» er lang, så det skal være bare én konsonant." to "Lang «$vokal», så vi skriver $konsonant én gang."
    }
    return ordvalg(
        "enkelEllerDobbel", Nivaa.EN, VELG_ORD, setning, riktig,
        listOf(KjentFeil(galt, listOfNotNull(feilen, rad.getOrNull(3)).joinToString(" "))),
        Losning(
            navn = "Hør om vokalen er lang eller kort",
            hint1 = "Er «$vokal» lang eller kort når du sier ordet høyt?",
            hint2 = "Etter en lang vokal står det én konsonant. Etter en kort vokal står det to.",
            linjer = listOf(Linje(riktig, regel)),
        ),
        random,
        oppslag = bokmaalsordboka(riktig),
    )
}

// Ett ord eller to

private fun ettEllerToOrd(random: Random): Oppgave {
    val nr = random.nextInt(SAMMENSATTE.size + FASTE_UTTRYKK.size)
    return if (nr < SAMMENSATTE.size) sammensatt(SAMMENSATTE[nr], random) else fastUttrykk(FASTE_UTTRYKK[nr - SAMMENSATTE.size], random)
}

private fun sammensatt(rad: List<String>, random: Random): Oppgave {
    val (setning, foerste, andre) = rad
    val ord = foerste + andre
    return ordvalg(
        "ettEllerToOrd", Nivaa.TO, ORDET_MANGLER, setning, ord,
        listOf(KjentFeil("$foerste $andre", "Si det høyt. Trykket er bare på «$foerste», så det skal være ett ord.")),
        Losning(
            navn = "Hør på trykket",
            hint1 = "Hvor er trykket når du sier det høyt?",
            hint2 = "Er trykket bare på første del, skriver vi ett ord. Er det trykk på begge delene, skriver vi to.",
            linjer = listOf(Linje("$foerste + $andre → $ord", "Trykket er bare på første del. Da skriver vi ett ord.")),
        ),
        random,
        oppslag = bokmaalsordboka(ord),
    )
}

private fun fastUttrykk(rad: List<String>, random: Random): Oppgave {
    val (setning, riktig, galt, like) = rad
    val antall = listOf("ett", "to", "tre")[riktig.count { it == ' ' }]
    return ordvalg(
        "ettEllerToOrd", Nivaa.TO, ORDET_MANGLER, setning, riktig,
        listOf(KjentFeil(galt, "«${storForbokstav(riktig)}» skriver vi alltid i $antall ord.")),
        Losning(
            navn = "Tenk på uttrykk som ligner",
            hint1 = "Hvilke uttrykk kjenner du som ligner på dette?",
            hint2 = "Tenk på hvordan vi skriver $like.",
            linjer = listOf(Linje(riktig, "Skrives i $antall ord, på samme måte som $like.")),
        ),
        random,
        oppslag = bokmaalsordboka(riktig),
    )
}

// Kj, sj og skj

private val lydstart = Regex("^(skj|sj|kj|tj|sk|k)")

private fun starten(ord: String) = lydstart.find(ord)!!.value

private fun kjEllerSj(random: Random): Oppgave {
    val rad = KJ_OG_SJ.random(random)
    val (setning, riktig) = rad
    val skrives = starten(riktig)
    val vokal = riktig[skrives.length]
    val lyd = if (skrives.startsWith("k")) "kj-lyd" else "sj-lyd"
    val foranIEllerY = vokal in "iy"
    val regel = when {
        skrives == "k" -> "Foran i og y skriver vi vanligvis kj-lyden med bare k."
        skrives == "sk" -> "Foran i og y skriver vi vanligvis sj-lyden med sk."
        skrives == "kj" -> "Foran $vokal skriver vi kj-lyden med kj."
        else -> "Sj-lyden kan skrives både sj og skj. I «$riktig» skriver vi $skrives, og det må vi huske."
    }
    val gale = rad.drop(2).map { ord ->
        val start = starten(ord)
        val gir = when {
            start == "sk" && ord[2] !in "iy" -> null
            start.startsWith("s") -> "sj-lyd"
            else -> "kj-lyd"
        }
        KjentFeil(
            ord,
            when {
                gir == null -> "Ordet begynner med $lyd, men foran ${ord[2]} hører vi både s og k i «sk»."
                gir != lyd -> "Ordet begynner med $lyd, men «$start» gir $gir."
                start == "tj" -> "Lyden er riktig, men bare noen få ord skrives med tj."
                foranIEllerY -> "Lyden er riktig, men «$start» er ikke vanlig foran $vokal."
                else -> "Lyden er riktig, men dette ordet skriver vi med $skrives."
            },
        )
    }
    return ordvalg(
        "kjEllerSj", Nivaa.TO, VELG_ORD, setning, riktig, gale,
        Losning(
            navn = "Finn lyden først",
            hint1 = "Begynner ordet med kj-lyd eller sj-lyd?",
            hint2 = if (foranIEllerY) {
                "Lyden står foran $vokal. Der skriver vi vanligvis kj-lyden med k og sj-lyden med sk."
            } else {
                "Lyden står foran $vokal. Der skriver vi kj-lyden med kj og sj-lyden med sj eller skj."
            },
            linjer = listOf(Linje("$lyd foran $vokal → $riktig", regel)),
        ),
        random,
        oppslag = bokmaalsordboka(riktig),
    )
}

// Et, en og ei

/** Bestemt form av ord som bøyes regelmessig. Alle ordene våre er kontrollert mot ordbanken. */
internal fun bestemt(ord: String, endelse: String) = ord.removeSuffix("e") + endelse

private fun etEllerEn(random: Random): Oppgave {
    val intetkjonn = random.nextBoolean()
    val ord = (if (intetkjonn) INTETKJONN else HANKJONN + HUNKJONN).random(random)
    val (bestemt, forklaring) = when (ord) {
        in INTETKJONN -> bestemt(ord, "et").let { it to "Vi sier «$it», så ordet er intetkjønn. Da skriver vi «et» foran." }
        in HANKJONN -> bestemt(ord, "en").let { it to "Vi sier «$it», så ordet er hankjønn. Da skriver vi «en» foran." }
        else -> "${bestemt(ord, "a")} eller ${bestemt(ord, "en")}".let {
            it to "Vi sier «${it.replace(" eller ", "» eller «")}», så ordet er hunkjønn. Da kan vi skrive både «en» og «ei» foran."
        }
    }
    val (svar, galt) = if (intetkjonn) "et" to EN_ELLER_EI else EN_ELLER_EI to "et"
    return ordvalg(
        "etEllerEn", Nivaa.TO, "Hva skal stå foran ordet?", "___ $ord", svar,
        listOf(KjentFeil(galt, "Vi sier «${bestemt.replace(" eller ", "» eller «")}», ikke «${bestemt(ord, if (intetkjonn) "en" else "et")}».")),
        Losning(
            navn = "Bruk den bestemte formen",
            hint1 = "Hva heter «$ord» i bestemt form?",
            hint2 = "Bestemt form er «${bestemt.replace(" eller ", "» eller «")}». Se på slutten av ordet.",
            linjer = listOf(Linje((if (ord in HANKJONN) "en" else svar) + " $ord → $bestemt", forklaring)),
        ),
        random,
        oppslag = bokmaalsordboka(ord),
    )
}

// Og eller å

private fun ogEllerAa(random: Random): Oppgave {
    val svar = if (random.nextBoolean()) "og" else "å"
    val (setning, _, fortid) = OG_ELLER_AA.filter { it[1] == svar }.random(random)
    val uttrykk = Regex(" $svar (\\p{L}+)")
    val verb = uttrykk.find(fortid)!!.groupValues[1]
    val medHull = fortid.replaceFirst(uttrykk, " ___ $verb")
    val (endring, regel) = if (svar == "og") {
        "Begge verbene endrer seg." to "Da er det «og» som binder dem sammen."
    } else {
        "«${storForbokstav(verb)}» endrer seg ikke." to "Det står i infinitiv, og da skriver vi «å» foran."
    }
    return ordvalg(
        "ogEllerAa", Nivaa.TRE, ORDET_MANGLER, setning, svar,
        listOf(KjentFeil(if (svar == "og") "å" else "og", "Prøv setningen i fortid: «$fortid» $endring")),
        Losning(
            navn = "Prøv setningen i fortid",
            hint1 = "Hvordan blir setningen i fortid?",
            hint2 = "I fortid blir det «$medHull» Har begge verbene endret seg?",
            linjer = listOf(Linje(fortid, "$endring $regel")),
        ),
        random,
    )
}

// For eller får

private fun forEllerFaar(random: Random): Oppgave {
    val faar = random.nextBoolean()
    val (setning, svar) = FOR_ELLER_FAAR.filter { (it[1] == "får") == faar }.random(random)
    val medFikk = setning.replace("___", "fikk")
    return ordvalg(
        "forEllerFaar", Nivaa.TO, ORDET_MANGLER, setning, svar,
        listOf(
            if (faar) {
                KjentFeil("for", "Bytt ut ordet med «fikk»: «$medFikk» Det går bra, så det er verbet «å få» som mangler.")
            } else {
                KjentFeil("får", "«Får» er en form av verbet «å få». Da måtte vi også kunne si «${medFikk.removeSuffix(".")}», og det går ikke.")
            },
        ),
        Losning(
            navn = "Bytt ut ordet med «fikk»",
            hint1 = "Kan du bytte ut ordet med «fikk»?",
            hint2 = "Si det høyt: «$medFikk» Høres det riktig ut?",
            linjer = if (faar) {
                listOf(Linje(medFikk, "«Fikk» passer, så ordet er en form av verbet «å få»: I dag får jeg, i går fikk jeg."))
            } else {
                listOf(Linje(setning.replace("___", svar), "«Fikk» passer ikke her, så det kan ikke være «får»."))
            },
        ),
        random,
    )
}

// Uttrykk med to betydninger

private fun toBetydninger(random: Random): Oppgave {
    val rad = TO_BETYDNINGER.random(random)
    val (ett, flere, betyrEtt, betyrFlere) = rad
    val ettOrd = random.nextBoolean()
    val (svar, galt) = if (ettOrd) ett to flere else flere to ett
    val (betyr, betyrGalt) = if (ettOrd) betyrEtt to betyrFlere else betyrFlere to betyrEtt
    return ordvalg(
        "toBetydninger", Nivaa.TRE, ORDET_MANGLER, if (ettOrd) rad[4] else rad[5], svar,
        listOf(KjentFeil(galt, "«${storForbokstav(galt)}» betyr «$betyrGalt». Her er betydningen «$betyr».")),
        Losning(
            navn = "Finn ut hva det betyr",
            hint1 = "Hva betyr det i denne setningen?",
            hint2 = "Er betydningen «$betyrEtt» eller «$betyrFlere»?",
            linjer = listOf(Linje(ett, storForbokstav(betyrEtt) + "."), Linje(flere, storForbokstav(betyrFlere) + ".")),
        ),
        random,
        oppslag = bokmaalsordboka(ett),
    )
}

// Nye ord og slang

private fun nyeOrd(random: Random): Oppgave {
    val (klasse, ord, betyr, setning, opphav) = NYE_ORD.random(random)
    val andre = NYE_ORD.filter { it[0] == klasse && it[1] != ord }.shuffled(random).take(3)
    return ordvalg(
        "nyeOrd", Nivaa.TRE, "Hva betyr ordet?", ord, betyr,
        andre.map { KjentFeil(it[2], "Det er forklaringen på «${it[1]}».") },
        Losning(
            navn = "Se på setningen og på hvor ordet kommer fra",
            hint1 = "Hva må ordet bety i «$setning»?",
            hint2 = opphav,
            linjer = listOf(Linje("$ord → $betyr", opphav)),
        ),
        random,
        oppslag = bokmaalsordboka(ord),
    )
}
