package no.topplue.oppgaver

import kotlin.random.Random

/** Den dagen vi sist leste reglene på Lovdata. Endre datoen bare når alle paragrafene er lest på nytt. */
const val REGLER_SJEKKET = "28. desember 2026"

internal val trafikk: Map<Nivaa, List<Oppgavelager>> = mapOf(
    Nivaa.EN to listOf(::enkelRegel, ::skiltBetydning, { lagToKjoretoy("vikepliktTo", Nivaa.EN, Hvem.B, it) }),
    Nivaa.TO to listOf(::videreRegel, ::skiltGruppe, ::vikepliktAndre),
    Nivaa.TRE to listOf(::forbiRegel, ::skiltRegel, ::lagTreKjoretoy),
)

internal enum class Regelverk(val navn: String, val adresse: String, val titler: Map<Int, String>) {
    TRAFIKKREGLENE(
        "Trafikkreglene", "https://lovdata.no/forskrift/1986-03-21-747",
        mapOf(
            1 to "Definisjoner", 3 to "Anvisninger", 4 to "Bruk av kjørebane", 5 to "Kjøretøys plass på vegen", 6 to "Svinging", 7 to "Vikeplikt", 8 to "Kjørefeltskifte",
            9 to "Særlige plikter overfor gående", 10 to "Fri veg", 11 to "Rygging og vending", 12 to "Forbikjøring", 13 to "Særlige bestemmelser om kjørefarten",
            14 to "Signal og tegn", 15 to "Bruk av lys", 17 to "Stans og parkering",
        ),
    ),
    SKILTFORSKRIFTEN(
        "Skiltforskriften", "https://lovdata.no/forskrift/2005-10-07-1219",
        mapOf(
            4 to "De enkelte fareskilt", 6 to "De enkelte vikeplikt- og forkjørsskilt", 8 to "De enkelte forbudsskilt", 10 to "De enkelte påbudsskilt",
            12 to "De enkelte opplysningsskilt", 18 to "De enkelte underskilt", 24 to "De enkelte signaler",
        ),
    ),
    VEGTRAFIKKLOVEN("Vegtrafikkloven", "https://lovdata.no/lov/1965-06-18-4", mapOf(6 to "Fartsregler")),
}

/** Et sted i regelverket. [navn] er slik vi viser til det, og [kilde] lenker rett til paragrafen. */
internal data class Hjemmel(val verk: Regelverk, val paragraf: Int, val punkt: String = "") {
    val navn: String get() = "${verk.navn} § $paragraf" + if (punkt.isEmpty()) "" else if (verk == Regelverk.SKILTFORSKRIFTEN) ", $punkt" else " $punkt"
    val kilde: Kilde get() = Kilde("${verk.navn} § $paragraf: ${verk.titler.getValue(paragraf)}", "${verk.adresse}/%C2%A7$paragraf")
}

internal fun trafikkreglene(paragraf: Int, punkt: String = "") = Hjemmel(Regelverk.TRAFIKKREGLENE, paragraf, punkt)

internal val VIKE_HOYRE = trafikkreglene(7, "nr. 2")
internal val VENSTRE_FORAN = trafikkreglene(6, "nr. 4")
internal val SKILT_VIKEPLIKT = Skilt.VIKEPLIKT.hjemmel

/** Paragrafen som skiltet står i. */
internal val Skilt.hjemmel: Hjemmel get() = Hjemmel(Regelverk.SKILTFORSKRIFTEN, gruppe.paragraf, "skilt $nummer")

/** Et spørsmål om en regel, med svaret, hva regelen sier og hvor den står. Hvert galt svar i [gale] har sin egen forklaring. */
internal class Regelsporsmal(
    val sporsmal: String,
    val svar: String,
    val hjemmel: Hjemmel,
    val regel: String,
    val hint1: String,
    val hint2: String,
    vararg val gale: Pair<String, String>,
    val bilde: Bilde? = null,
) {
    fun oppgave(type: String, nivaa: Nivaa, random: Random): Oppgave = flervalg(
        type, nivaa, sporsmal, svar, gale.map { (galt, forklaring) -> KjentFeil(galt, forklaring) },
        Losning(navn = "Regelen", hint1 = hint1, hint2 = hint2, linjer = listOf(Linje(hjemmel.navn, regel))), random,
    ).copy(bilde = bilde, oppslag = hjemmel.kilde)
}

// Situasjoner med gående, syklende, buss og biler fra steder utenfor vegen

/** Hvem som er på vegen sammen med bil A, og hvem som skal vike. */
internal class Situasjon(
    val beskjed: String,
    val beskrivelse: String,
    val lag: List<Lag>,
    val andre: String,
    val aViker: Boolean,
    val hjemmel: Hjemmel,
    val regel: String,
    val hint1: String,
    val hint2: String,
)

private fun vikepliktAndre(random: Random): Oppgave {
    if (random.nextInt(4) == 0) return lagToKjoretoy("vikepliktAndre", Nivaa.TO, Hvem.SYKLIST, random)
    val aViker = random.nextInt(5) < 3
    val situasjon = (if (aViker) A_VIKER else ANDRE_VIKER).random(random)(random)
    check(situasjon.aViker == aViker)
    val svarA = viker(Hvem.A)
    val andresSvar = "${situasjon.andre} skal vike"
    val svar = if (aViker) svarA else andresSvar
    val gale = listOf(if (aViker) andresSvar else svarA, INGEN_VIKER).map { KjentFeil(it, situasjon.regel) } + KjentFeil(SIST_FRAM, FORST_FORKLARING)
    val losning = Losning("Regelen", situasjon.hint1, situasjon.hint2, listOf(Linje(situasjon.hjemmel.navn, situasjon.regel), Linje(svar)))
    return flervalg("vikepliktAndre", Nivaa.TO, "Hvem skal vike?", svar, gale, losning, random, instruks = situasjon.beskjed)
        .copy(bilde = Bilde(situasjon.beskrivelse, Vektortegning(SIDE, SIDE, situasjon.lag)), oppslag = situasjon.hjemmel.kilde)
}

private val A_VIKER: List<(Random) -> Situasjon> = listOf(
    ::svingForbiGaaende, ::gangfelt, { buss(listOf(30, 40, 50, 60).random(it)) }, ::utFraOmraade, ::overFortau, { hinder(sideA = true) },
)
private val ANDRE_VIKER: List<(Random) -> Situasjon> = listOf({ buss(listOf(70, 80).random(it)) }, ::innFraOmraade, { hinder(sideA = false) })

private fun svingForbiGaaende(random: Random): Situasjon {
    val tilHoyre = random.nextBoolean()
    val side = if (tilHoyre) "høyre" else "venstre"
    // En syklist holder til høyre og kjører samme veg som bil A. En som går, kan være på begge sider og komme imot.
    val syklist = tilHoyre && random.nextBoolean()
    val imot = !syklist && random.nextBoolean()
    val x = if (tilHoyre) 1 else -1
    val hvem = if (syklist) "Syklisten" else "Fotgjengeren"
    val figur = if (syklist) syklistOvenfra(Farge.ANDRE) else gaaendeOvenfra(Farge.ANDRE)
    val start = if (imot) -56.0 else 52.0
    val slutt = -start * 0.8
    val lag = vegkryss(Arm.entries.toSet()) +
        listOf(-1, 1).flatMap { s ->
            val ut = if (s == 1) 130.0 else 57.0
            listOf(Lag.Flate(rektangel(ut, 0.0, 13.0, SIDE), Farge.ASFALT)) + listOf(0.0, 132.0).map { y -> Lag.Flate(rektangel(100 + 30.0 * s - 0.8, y, 1.6, 68.0), Farge.HVIT) }
        } +
        sett(Arm.NEDE, svingpil(if (tilHoyre) Sving.HOYRE else Sving.VENSTRE, Hvem.A.farge)) +
        sett(Arm.NEDE, pilstrek("M${37.0 * x} $start V$slutt", Farge.ANDRE, 37.0 * x, slutt, if (imot) 180.0 else 0.0)) +
        Lag.Gruppe(figur, 100 + 37.0 * x, 100 + start, grader = if (imot) 180.0 else 0.0) +
        kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 66.0)
    return Situasjon(
        beskjed = "Bil A skal svinge til $side. $hvem skal rett fram på vegskulderen.",
        beskrivelse = "Et kryss sett ovenfra. Bil A skal svinge til $side. $hvem er på $side side av vegen, ${if (imot) "kommer imot bil A" else "er på veg i samme retning som bil A"} og skal rett fram over vegen bil A skal inn på.",
        lag = lag, andre = hvem, aViker = true, hjemmel = trafikkreglene(7, "nr. 3"),
        regel = "Den som svinger, skal vike for gående og syklende som skal rett fram.",
        hint1 = "Hvem av de to skal svinge, og hvem skal rett fram?",
        hint2 = "Bil A svinger inn over sporet til en som bare fortsetter rett fram.",
    )
}

/** En rett veg oppover tegningen, med fortau på begge sider om det trengs. */
private fun rettVeg(fortau: Boolean): List<Lag> = buildList {
    add(Lag.Flate(rektangel(0.0, 0.0, SIDE, SIDE, 12.0), Farge.GRESS))
    if (fortau) add(Lag.Flate(rektangel(52.0, 0.0, 96.0, SIDE), Farge.FORTAU))
    add(Lag.Flate(rektangel(70.0, 0.0, 60.0, SIDE), Farge.ASFALT))
    for (nr in 0..11) add(Lag.Flate(rektangel(99.1, 4.0 + 17 * nr, 1.8, 9.0), Farge.HVIT))
}

private fun gangfelt(random: Random): Situasjon {
    val (x, hvor) = listOf(142.0 to "på veg ut i gangfeltet fra høyre", 58.0 to "på veg ut i gangfeltet fra venstre", 88.0 to "midt i gangfeltet").random(random)
    val motHoyre = x < 100
    val spiss = if (motHoyre) x + 28 else x - 28
    val lag = rettVeg(fortau = true) +
        Lag.Flate(rektangel(70.0, 58.0, 60.0, 30.0), Farge.ASFALT) + (0..5).map { Lag.Flate(rektangel(72.0 + 10 * it, 60.0, 6.0, 26.0), Farge.HVIT) } +
        pilstrek("M${tall(x)} 73 H${tall(spiss)}", Farge.ANDRE, spiss, 73.0, if (motHoyre) 90.0 else -90.0) +
        Lag.Gruppe(gaaendeOvenfra(Farge.ANDRE), x, 73.0, grader = if (motHoyre) 90.0 else -90.0) +
        pilstrek("M115 140 V112", Hvem.A.farge, 115.0, 112.0, 0.0) + kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 62.0) +
        Lag.Gruppe(Skilt.GANGFELT.bilde().tegning.lag, 153.0, 92.0, 0.3)
    return Situasjon(
        beskjed = "Fotgjengeren er $hvor. Det er ikke trafikklys her.",
        beskrivelse = "En veg med gangfelt sett ovenfra. Bil A kjører mot gangfeltet. Fotgjengeren er $hvor.",
        lag = lag, andre = "Fotgjengeren", aViker = true, hjemmel = trafikkreglene(9, "nr. 2"),
        regel = "Når det ikke er trafikklys eller politi der, skal den som kjører, vike for gående som er i gangfeltet eller på veg ut i det.",
        hint1 = "Hvem er gangfeltet laget for?",
        hint2 = "Regelen gjelder både den som alt er i gangfeltet, og den som er på veg ut i det.",
    )
}

private fun buss(fart: Int): Situasjon {
    val aViker = fart <= 60
    val lag = rettVeg(fortau = false) + Lag.Flate("M129 28 L162 48 V142 L129 162 Z", Farge.ASFALT) +
        (0..6).map { Lag.Flate(rektangel(129.0, 42.0 + 16 * it, 1.6, 9.0), Farge.HVIT) } +
        pilstrek("M146 70 V50 Q146 38 133 33 Q115 27 115 18", Farge.ANDRE, 115.0, 18.0, 0.0) +
        pilstrek("M115 140 V60", Hvem.A.farge, 115.0, 60.0, 0.0) +
        Lag.Flate(rektangel(133.5, 62.0, 25.0, 66.0, 5.0), Farge.HVIT) + Lag.Flate(rektangel(134.5, 63.0, 23.0, 64.0, 4.0), Farge.ANDRE) +
        Lag.Flate(rektangel(136.5, 66.0, 19.0, 6.0, 1.5), Farge.SVART) + Lag.Flate(rektangel(133.0, 60.0, 5.0, 5.0, 2.0), Farge.ROED) + Lag.Flate(rektangel(133.0, 125.0, 5.0, 5.0, 2.0), Farge.ROED) +
        Lag.Skrift("BUSS", 146.0, 100.0, 6.5, Farge.SVART, 20.0) +
        kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 68.0) + Lag.Gruppe(Skilt.FARTSGRENSE.bilde(fart).tegning.lag, 154.0, 158.0, 0.36)
    return Situasjon(
        beskjed = "Fartsgrensen er $fart. Bussen blinker for å kjøre ut fra holdeplassen.",
        beskrivelse = "En rett veg sett ovenfra. Foran bil A på høyre side står en buss på en holdeplass og blinker for å kjøre ut. Et skilt viser at fartsgrensen er $fart.",
        lag = lag, andre = "Bussen", aViker = aViker, hjemmel = trafikkreglene(7, if (aViker) "nr. 5" else "nr. 4 og 5"),
        regel = if (aViker) "Når fartsgrensen er 60 eller lavere, skal man vike for en buss som blinker for å kjøre ut fra holdeplassen."
        else "Man skal bare vike for bussen når fartsgrensen er 60 eller lavere. Her er den $fart, og da skal bussen vente til det er fritt.",
        hint1 = "Hva er fartsgrensen her?",
        hint2 = "Regelen om buss og holdeplass skifter ved 60. Er fartsgrensen her over eller under?",
    )
}

/** Steder der man alltid må vike når man kjører ut. [fra] er slik stedet står i en setning. */
private enum class Utkjorsel(val fra: String, val skilt: String) {
    PARKERING("parkeringsplassen", "PARKERING"), BENSIN("bensinstasjonen", "BENSIN"), GAARD("gårdsvegen", "GÅRD"), EIENDOM("eiendommen", "EIENDOM")
}

/** Et område nederst i tegningen, med en utkjøring til en veg på tvers. */
private fun omraade(sted: Utkjorsel): List<Lag> = vegkryss(setOf(Arm.HOYRE, Arm.VENSTRE)) + Lag.Flate("M74 128 H130 V146 H176 V188 H24 V146 H74 Z", Farge.FORTAU) +
    Lag.Skrift(sted.skilt, 54.0, 171.0, 8.0, Farge.SVART, 50.0)

private fun utFraOmraade(random: Random): Situasjon {
    val sted = Utkjorsel.entries.random(random)
    val fra = listOf(Arm.HOYRE, Arm.VENSTRE).random(random)
    val lag = omraade(sted) + sett(Arm.NEDE, svingpil(if (fra == Arm.VENSTRE) Sving.HOYRE else Sving.VENSTRE, Hvem.A.farge)) + sett(fra, svingpil(Sving.RETT_FRAM, Hvem.B.farge)) +
        kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 64.0) + kjoretoy(Hvem.B, fra, VEGFELT, 62.0)
    return Situasjon(
        beskjed = "Bil A kjører ut fra ${sted.fra}. Bil B er på vegen.",
        beskrivelse = "Bil A kjører ut fra ${sted.fra} og inn på en veg. Bil B kommer ${fra.retning} på vegen og skal rett fram.",
        lag = lag, andre = "Bil B", aViker = true, hjemmel = trafikkreglene(7, "nr. 4"),
        regel = "Den som kommer ut fra ${sted.fra}, skal vike for alle på vegen, uansett hvilken side de kommer fra.",
        hint1 = "Kommer begge fra en vanlig veg?",
        hint2 = "Den som kommer fra en parkeringsplass, en bensinstasjon, en eiendom eller en gårdsveg, har en egen regel. Da gjelder ikke regelen om høyre.",
    )
}

private fun innFraOmraade(random: Random): Situasjon {
    val sted = Utkjorsel.entries.random(random)
    val (fra, x) = listOf(Arm.HOYRE to 1, Arm.VENSTRE to -1).random(random)
    val lag = rettVeg(fortau = false) +
        (if (x == 1) Lag.Flate("M129 72 H146 V24 H190 V176 H146 V128 H129 Z", Farge.FORTAU) else Lag.Flate("M71 72 H54 V24 H10 V176 H54 V128 H71 Z", Farge.FORTAU)) +
        Lag.Skrift(sted.skilt, 100 + 68.0 * x, 50.0, 8.0, Farge.SVART, 40.0) +
        sett(fra, svingpil(if (x == 1) Sving.HOYRE else Sving.VENSTRE, Hvem.B.farge)) + pilstrek("M115 140 V60", Hvem.A.farge, 115.0, 60.0, 0.0) +
        kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 66.0) + kjoretoy(Hvem.B, fra, VEGFELT, 62.0)
    return Situasjon(
        beskjed = "Bil A kjører rett fram. Bil B kommer ut fra ${sted.fra}.",
        beskrivelse = "Bil A kjører rett fram på en veg. Bil B kommer ${fra.retning}, ut fra ${sted.fra}, og skal inn på vegen foran bil A.",
        lag = lag, andre = "Bil B", aViker = false, hjemmel = trafikkreglene(7, "nr. 4"),
        regel = "Den som kommer ut fra ${sted.fra}, skal vike for alle på vegen. Da gjelder ikke regelen om høyre.",
        hint1 = "Kommer begge fra en vanlig veg?",
        hint2 = "Den som kommer fra en parkeringsplass, en bensinstasjon, en eiendom eller en gårdsveg, har en egen regel. Da gjelder ikke regelen om høyre.",
    )
}

private fun overFortau(random: Random): Situasjon {
    val sted = listOf(Utkjorsel.PARKERING, Utkjorsel.BENSIN, Utkjorsel.EIENDOM).random(random)
    val motHoyre = random.nextBoolean()
    val (start, slutt) = if (motHoyre) 50.0 to 138.0 else 150.0 to 62.0
    val lag = omraade(sted) + Lag.Flate(rektangel(0.0, 129.0, SIDE, 17.0), Farge.FORTAU) + Lag.Strek("M0 146 H$SIDE", Farge.GRAA, 1.2) + Lag.Strek("M0 129.5 H$SIDE", Farge.GRAA, 1.2) +
        pilstrek("M115 150 V108", Hvem.A.farge, 115.0, 108.0, 0.0) +
        pilstrek("M$start 137.5 H$slutt", Farge.ANDRE, slutt, 137.5, if (motHoyre) 90.0 else -90.0) +
        Lag.Gruppe(gaaendeOvenfra(Farge.ANDRE), start, 137.5, grader = if (motHoyre) 90.0 else -90.0) + kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 74.0)
    return Situasjon(
        beskjed = "Bil A skal ut fra ${sted.fra} og må krysse fortauet.",
        beskrivelse = "Bil A kjører ut fra ${sted.fra}. Mellom bilen og vegen er det et fortau, og der kommer en fotgjenger fra ${if (motHoyre) "venstre" else "høyre"}.",
        lag = lag, andre = "Fotgjengeren", aViker = true, hjemmel = trafikkreglene(9, "nr. 2"),
        regel = "Den som kjører over et fortau eller en gangveg, skal vike for gående der.",
        hint1 = "Hvem er fortauet laget for?",
        hint2 = "Det er bilen som krysser fortauet. Fotgjengeren bare fortsetter der det er meningen å gå.",
    )
}

private fun hinder(sideA: Boolean): Situasjon {
    val side = if (sideA) 100.0 else 70.0
    val lag = rettVeg(fortau = false) +
        (if (sideA) pilstrek("M115 140 V128 Q115 116 101 112 Q88 108 88 96 V88", Hvem.A.farge, 88.0, 88.0, 0.0) else pilstrek("M115 140 V60", Hvem.A.farge, 115.0, 60.0, 0.0)) +
        (if (sideA) pilstrek("M85 50 V72", Hvem.B.farge, 85.0, 72.0, 180.0) else pilstrek("M85 50 V58 Q85 68 97 72 Q108 76 108 88 V100", Hvem.B.farge, 108.0, 100.0, 180.0)) +
        Lag.Flate(rektangel(side + 2, 88.0, 26.0, 9.0, 1.0), Farge.ROED) + (0..2).map { Lag.Flate("M${side + 5 + 8 * it} 97 l4 -9 h4 l-4 9 Z", Farge.HVIT) } +
        kjoretoy(Hvem.A, Arm.NEDE, VEGFELT, 68.0) + kjoretoy(Hvem.B, Arm.OVER, VEGFELT, 68.0)
    val hvor = if (sideA) "siden til bil A" else "siden til bil B"
    return Situasjon(
        beskjed = "Vegen er sperret på $hvor, og det er bare plass til én om gangen.",
        beskrivelse = "En rett veg sett ovenfra. Bil A og bil B kommer mot hverandre. Det står en sperring på $hvor.",
        lag = lag, andre = "Bil B", aViker = sideA, hjemmel = trafikkreglene(7, "nr. 6"),
        regel = "Er en del av vegen sperret, skal den som har sperringen på sin side, vike.",
        hint1 = "Hvem av de to må over på den andre siden for å komme forbi?",
        hint2 = "Den som må ut av sitt eget kjørefelt, må vente til det er ledig.",
    )
}
