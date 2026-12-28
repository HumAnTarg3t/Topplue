package no.topplue.oppgaver

import kotlin.random.Random
import no.topplue.oppgaver.Skilt.Companion.ROED_SKRIFT

// Hva skiltet betyr

/** De vanligste skiltene. Ingen av dem betyr nesten det samme, så bare ett svar kan være riktig. */
internal val VANLIGE_SKILT = listOf(
    Skilt.VEGARBEID, Skilt.FARTSHUMP, Skilt.BARN, Skilt.ELG, Skilt.TRAFIKKLYS, Skilt.FARLIG_VEGKRYSS, Skilt.VIKEPLIKT, Skilt.STOPP, Skilt.FORKJORSVEG,
    Skilt.INNKJORING_FORBUDT, Skilt.FORBIKJORINGSFORBUD, Skilt.FARTSGRENSE, Skilt.STANS_FORBUDT, Skilt.PARKERING_FORBUDT, Skilt.VENDINGSFORBUD, Skilt.SVINGEFORBUD,
    Skilt.PAABUDT_RUNDKJORING, Skilt.PAABUDT_KJOREFELT, Skilt.MOTORVEG, Skilt.GANGFELT, Skilt.ENVEGSKJORING, Skilt.BLINDVEG, Skilt.PARKERING,
)

internal fun skiltBetydning(random: Random): Oppgave {
    val skilt = VANLIGE_SKILT.random(random)
    // To i samme gruppe ligner mest. Er det for få, fylles det på med andre.
    val (like, andre) = (VANLIGE_SKILT - skilt).shuffled(random).partition { it.gruppe == skilt.gruppe }
    val gale = (like.take(2) + andre).take(3)
    return flervalg(
        "skiltBetydning", Nivaa.EN, "Hva betyr skiltet?", skilt.betydning,
        gale.map { KjentFeil(it.betydning, "Det er skiltet «${it.navn}» som betyr det. Slik ser det ut: ${it.utseende}") },
        Losning(
            navn = "Form, farge og bilde",
            hint1 = "Hvilken form og farge har skiltet, og hva er det bilde av?",
            hint2 = skilt.gruppe.kjennetegn,
            linjer = listOf(Linje("«${skilt.navn}»", skilt.betydning), Linje(skilt.hjemmel.navn, "Her står skiltet i regelverket.")),
        ),
        random,
    ).copy(bilde = skilt.bilde(), oppslag = skilt.hjemmel.kilde)
}

// Skiltgruppene

internal fun skiltGruppe(random: Random): Oppgave {
    val gruppe = Skiltgruppe.entries.random(random)
    val skilt = Skilt.entries.filter { it.gruppe == gruppe && it !in LIGNER_ANDRE_GRUPPER }.random(random)
    return flervalg(
        "skiltGruppe", Nivaa.TO, "Hva slags skilt er dette?", gruppe.navn,
        (Skiltgruppe.entries - gruppe).shuffled(random).take(3).map { KjentFeil(it.navn, "${it.kjennetegn} Dette skiltet heter «${skilt.navn}».") },
        Losning(
            navn = "Hva vil skiltet?",
            hint1 = "Varsler skiltet om noe, sier det nei, sier det hva du skal gjøre, eller forteller det bare hvor du er?",
            hint2 = "Skiltet betyr dette: ${skilt.betydning}",
            linjer = listOf(Linje("«${skilt.navn}»", skilt.betydning), Linje(gruppe.navn, gruppe.kjennetegn), Linje(skilt.hjemmel.navn, "Her står skiltet i regelverket.")),
        ),
        random,
    ).copy(bilde = skilt.bilde(), oppslag = skilt.hjemmel.kilde)
}

/** De ser ut som fareskilt, forbudsskilt og opplysningsskilt, men står sammen med vikepliktskiltene i forskriften. */
private val LIGNER_ANDRE_GRUPPER = setOf(Skilt.FORKJORSKRYSS, Skilt.VIKEPLIKT_MOETENDE, Skilt.MOETENDE_HAR_VIKEPLIKT)

// Skilt og regel sammen

internal fun skiltRegel(random: Random): Oppgave =
    if (random.nextInt(4) == 0) parkeringstid(random) else SKILTREGLER.random(random).oppgave("skiltRegel", Nivaa.TRE, random)

private fun underskilt(nummer: String) = Hjemmel(Regelverk.SKILTFORSKRIFTEN, 18, "skilt $nummer")

private const val TIDSREGEL = "Svarte tall gjelder mandag til fredag, svarte tall i parentes gjelder lørdag, og røde tall gjelder søndager og helligdager."

/** Parkeringsforbud med tider på underskiltet. Klokka treffer aldri akkurat når forbudet begynner eller slutter. */
private fun parkeringstid(random: Random): Oppgave {
    val fra = random.nextInt(7, 10)
    val til = random.nextInt(16, 19)
    val lordagTil = random.nextInt(13, 16)
    val medSondag = random.nextBoolean()
    val dag = listOf("tirsdag", "torsdag", "lørdag", "lørdag", "søndag").random(random)
    fun tid(a: Int, b: Int) = "%02d–%02d".format(a, b)
    val (forbud, hvilke) = when (dag) {
        "lørdag" -> fra..lordagTil to "tallene i parentes: ${tid(fra, lordagTil)}"
        "søndag" -> (if (medSondag) 12..20 else IntRange.EMPTY) to if (medSondag) "de røde tallene: ${tid(12, 20)}" else "røde tall, og her er det ingen"
        else -> fra..til to "de svarte tallene uten parentes: ${tid(fra, til)}"
    }
    val klokka = (6..22).filter { it != forbud.first && it != forbud.last }.random(random)
    val forbudt = klokka in forbud
    val regel = "På en $dag gjelder $hvilke. Klokka er $klokka, så forbudet gjelder ${if (forbudt) "nå" else "ikke nå"}."
    val (ja, nei) = "Ja, forbudet gjelder ikke nå" to "Nei, forbudet gjelder nå"
    return Regelsporsmal(
        "Det er $dag, og klokka er $klokka. Kan du parkere her?", if (forbudt) nei else ja, underskilt("806"), "$TIDSREGEL $regel",
        "Hvilken av linjene på underskiltet gjelder i dag?", TIDSREGEL,
        (if (forbudt) ja else nei) to regel,
        "Nei, forbudet gjelder hele døgnet" to "Underskiltet begrenser forbudet til bestemte tider. $regel",
        "Ja, tidene sier når det er lov" to "Det er omvendt. Skiltet over er et forbud, og tidene sier når det gjelder. $regel",
        bilde = Skilt.PARKERING_FORBUDT.bilde(underskilt = listOfNotNull(tid(fra, til), "(${tid(fra, lordagTil)})", if (medSondag) ROED_SKRIFT + tid(12, 20) else null)),
    ).oppgave("skiltRegel", Nivaa.TRE, random)
}

internal val SKILTREGLER = listOf(
    Regelsporsmal(
        "Det er ingen andre i nærheten. Hva skal du gjøre ved dette skiltet?", "Stanse helt, og så kjøre", Skilt.STOPP.hjemmel,
        "Skiltet betyr at du skal stanse helt hver gang, foran stopplinja. Så skal du vike for trafikken fra begge sider.",
        "Hva er forskjellen på dette skiltet og Vikeplikt?", "Ved Vikeplikt kan du rulle videre når det er fritt. Dette skiltet er strengere.",
        "Rulle sakte forbi" to "Det holder ved skiltet Vikeplikt, men ikke her. Hjulene skal stå stille.",
        "Kjøre som vanlig" to "Skiltet gjelder også når du er alene.",
        "Stanse bare hvis noen kommer" to "Det er regelen ved Vikeplikt. Her skal du stanse hver gang.",
        bilde = Skilt.STOPP.bilde(),
    ),
    Regelsporsmal(
        "Du har kjørt forbi dette skiltet. Hvor lenge har de fra sidevegene vikeplikt for deg?", "Til et nytt skilt sier at det er slutt", Skilt.FORKJORSVEG.hjemmel,
        "Forkjørsvegen gjelder til skiltet Slutt på forkjørsveg, eller til du selv får skiltet Vikeplikt eller Stopp.",
        "Må du se det samme skiltet i hvert eneste kryss?", "Denne retten har du gjennom mange kryss etter hverandre.",
        "Bare i det første krysset" to "Forkjørsvegen gjelder i alle kryssene til den blir opphevet.",
        "Til fartsgrensen endrer seg" to "Fartsgrensen har ikke noe med forkjørsrett å gjøre.",
        "I 500 meter" to "Avstanden har ikke noe å si. Det er skilt som opphever forkjørsvegen.",
        bilde = Skilt.FORKJORSVEG.bilde(),
    ),
    Regelsporsmal(
        "Kan du stoppe her for å slippe av en venn?", "Nei, all stans er forbudt", Skilt.STANS_FORBUDT.hjemmel,
        "Her er det forbudt å stanse, også for å slippe noen av eller på.",
        "Er det én eller to røde streker på skiltet?", "Med én strek er bare parkering forbudt. Dette skiltet er strengere.",
        "Ja, hvis det går fort" to "Det gjelder skiltet med én rød strek. Med to streker er også en kort stans forbudt.",
        "Ja, hvis du blir sittende i bilen" to "Det hjelper ikke. Bilen står like stille.",
        "Ja, på hverdager" to "Uten underskilt gjelder forbudet hele tida.",
        bilde = Skilt.STANS_FORBUDT.bilde(),
    ),
    Regelsporsmal(
        "Kan du stoppe her for å slippe av en venn?", "Ja, hvis det går så fort som mulig", Skilt.PARKERING_FORBUDT.hjemmel,
        "Skiltet forbyr parkering. En så kort stans som mulig for å slippe noen av eller på regnes ikke som parkering.",
        "Er det én eller to røde streker på skiltet?", "Med to streker er all stans forbudt. Her er det én.",
        "Nei, all stans er forbudt" to "Det gjelder skiltet med to røde streker. Med én strek er det bare parkering som er forbudt.",
        "Ja, og du kan vente på en annen venn" to "Når du venter, regnes det som parkering, og det er forbudt her.",
        "Ja, hvis du slår av motoren" to "Motoren har ikke noe å si. Det er lov når du bare slipper noen av.",
        bilde = Skilt.PARKERING_FORBUDT.bilde(),
    ),
    Regelsporsmal(
        "Du har kjørt forbi dette skiltet og passert et kryss. Hva er fartsgrensen nå?", "Fortsatt 60 km/t", Skilt.FARTSGRENSE.hjemmel,
        "Fartsgrensen gjelder til et nytt skilt sier noe annet. Den slutter ikke i neste kryss, slik mange andre forbud gjør.",
        "Har du sett et nytt skilt om fart?", "De fleste forbud slutter i neste kryss. Dette er et av unntakene.",
        "50 km/t" to "50 km/t gjelder i tettbygd strøk når skilt ikke sier noe annet. Her har du sett et skilt.",
        "80 km/t" to "Krysset opphever ikke fartsgrensen. Du må ha et nytt skilt først.",
        "Den er opphevet" to "Krysset opphever ikke fartsgrensen, og det finnes alltid en fartsgrense.",
        bilde = Skilt.FARTSGRENSE.bilde(60),
    ),
    Regelsporsmal(
        "Du er utenfor tettbygd strøk og kjører forbi dette skiltet. Hva er fartsgrensen nå?", "80 km/t", FARTSREGLER,
        "Den særskilte fartsgrensen er slutt, og da gjelder den vanlige. Utenfor tettbygd strøk er den 80 km/t.",
        "Hva betyr strekene over tallet?", "Når den særskilte grensen er slutt, gjelder den vanlige for stedet du er på.",
        "60 km/t" to "Strekene over tallet betyr at 60 km/t ikke gjelder lenger.",
        "50 km/t" to "50 km/t er den vanlige grensen i tettbygd strøk, men du er utenfor.",
        "Det er fri fart" to "Drøm videre. I Norge er det alltid en fartsgrense.",
        bilde = Skilt.SLUTT_FARTSGRENSE.bilde(60),
    ),
    Regelsporsmal(
        "Du svinger inn i en annen gate etter dette skiltet. Hva er fartsgrensen der?", "30 km/t, til et skilt sier noe annet", Skilt.FARTSGRENSESONE.hjemmel,
        "Skiltet gjelder i hele området, også i sidegatene, til et nytt skilt opphever sonen.",
        "Hvorfor står det Sone på skiltet?", "En sone er et helt område med mange gater, ikke bare én veg.",
        "50 km/t, for sonen er slutt" to "Sonen er ikke slutt før et skilt sier det. Den gjelder i alle gatene i området.",
        "30 km/t, men bare om dagen" to "Uten underskilt gjelder grensen hele døgnet.",
        "Det er opp til deg" to "Det er en fin tanke. Fartsgrensen gjelder likevel.",
        bilde = Skilt.FARTSGRENSESONE.bilde(30),
    ),
    Regelsporsmal(
        "Foran deg kjører en tohjuls moped i 40 km/t. Hva sier dette skiltet om å kjøre forbi den?", "Det er ikke forbudt av skiltet", Skilt.FORBIKJORINGSFORBUD.hjemmel,
        "Skiltet forbyr å kjøre forbi motorvogner som har flere enn to hjul. Mopeden har to. De andre reglene om forbikjøring gjelder fortsatt.",
        "Hva er det bilde av på skiltet, og hvor mange hjul har mopeden?", "Forbudet gjelder motorvogner som har flere enn to hjul.",
        "Det er alltid forbudt" to "Forbudet gjelder motorvogner som har flere enn to hjul, og mopeden har bare to.",
        "Det er bare lov for motorsykler" to "Skiltet spør ikke hva du kjører, men hva du vil kjøre forbi.",
        "Det er bare lov om dagen" to "Klokka har ikke noe å si her. Det er antallet hjul på den du kjører forbi, som teller.",
        bilde = Skilt.FORBIKJORINGSFORBUD.bilde(),
    ),
    Regelsporsmal(
        "Du skal inn på en smal bru med dette skiltet. En bil kommer imot. Hva gjør du?", "Venter til den har passert", Skilt.VIKEPLIKT_MOETENDE.hjemmel,
        "Du må ikke kjøre inn hvis du da hindrer en som kommer imot. Den røde pila er din.",
        "Hvilken av pilene viser din veg, og hvilken farge har den?", "Pila som peker opp, viser vegen du skal. Rødt er sjelden gode nyheter.",
        "Kjører først" to "Det er omvendt. Den svarte pila er de som kommer imot, og de kan kjøre først.",
        "Blinker med lysene og kjører" to "Å blinke gir deg ingen rett til å kjøre først. Du skal vente.",
        "Møter bilen midt på brua" to "Da må en av dere rygge, og den som rygger, er neppe i godt humør. Du skal vente.",
        bilde = Skilt.VIKEPLIKT_MOETENDE.bilde(),
    ),
    Regelsporsmal(
        "Du skal inn på en smal veg med dette skiltet. En bil kommer imot. Hvem skal vike?", "Den som kommer imot", Skilt.MOETENDE_HAR_VIKEPLIKT.hjemmel,
        "Den hvite pila er din. De som kommer imot, har fått et rødt og hvitt skilt som sier at de skal vike.",
        "Hvilken av pilene viser din veg, og hvilken farge har den?", "Pila som peker opp, viser vegen du skal. Den andre pila er rød.",
        "Du" to "Det er omvendt. Den røde pila peker mot deg og gjelder de møtende.",
        "Den som er lengst unna" to "Skiltet har alt bestemt det, så du slipper å måle.",
        "Ingen, det er plass til begge" to "Skiltet står der fordi vegen er for smal til at dere kan møtes.",
        bilde = Skilt.MOETENDE_HAR_VIKEPLIKT.bilde(),
    ),
    Regelsporsmal(
        "Du kjører moped og kommer til dette skiltet. Kan du kjøre videre?", "Nei, moped er også en motorvogn", Skilt.FORBUDT_MOTORVOGN.hjemmel,
        "Skiltet forbyr motorvogner, og en moped er en motorvogn. Bare små elektriske motorvogner, som elsparkesykler, er unntatt.",
        "Har mopeden motor?", "Skiltet gjelder alt som blir regnet som motorvogn, ikke bare det som er tegnet.",
        "Ja, for det er bilde av en motorsykkel" to "Bildene står for motorvogner, og en moped er også en motorvogn.",
        "Ja, hvis du kjører sakte" to "Farten har ikke noe å si. Du må ikke kjøre her.",
        "Ja, hvis du kjører på fortauet" to "Da bryter du to regler i stedet for en.",
        bilde = Skilt.FORBUDT_MOTORVOGN.bilde(),
    ),
    Regelsporsmal(
        "Hvem får ikke lov til å kjøre forbi dette skiltet?", "De som kjører motorsykkel eller moped", Skilt.FORBUDT_MC.hjemmel,
        "Skiltet forbyr motorsykkel og moped. Biler kan kjøre her.",
        "Hva er tegnet bak den røde streken?", "Skiltet gjelder to slags kjøretøy som ligner på hverandre.",
        "Alle som kjører motorvogn" to "Da hadde det vært en bil på skiltet også.",
        "Bare de som kjører motorsykkel" to "Skiltet gjelder moped også, selv om den ikke er tegnet.",
        "De som sykler" to "Forbudt for syklende er et eget skilt med en sykkel på.",
        bilde = Skilt.FORBUDT_MC.bilde(),
    ),
    Regelsporsmal(
        "Du kjører moped, og vegen videre har dette skiltet. Hva gjør du?", "Velger en annen veg", trafikkreglene(4, "nr. 2"),
        "Skiltet viser en motortrafikkveg. Der er moped forbudt, akkurat som på motorveg.",
        "Hva slags veg viser skiltet, og hvem får kjøre der?", "Reglene for denne vegen er nesten de samme som for motorveg.",
        "Kjører videre i høyre felt" to "Moped er forbudt på hele motortrafikkvegen, også i høyre felt.",
        "Kjører videre på vegskulderen" to "Skulderen er en del av vegen. Moped er forbudt der også.",
        "Kjører videre hvis det er lite trafikk" to "Forbudet gjelder uansett hvor lite trafikk det er.",
        bilde = Skilt.MOTORTRAFIKKVEG.bilde(),
    ),
    Regelsporsmal(
        "Hvor er faren som skiltet varsler om?", "Den begynner om 100 meter", underskilt("802"),
        "Underskilt med én avstand sier hvor langt det er til stedet der hovedskiltet begynner å gjelde.",
        "Står det én avstand eller to på underskiltet?", "Én avstand sier hvor langt det er dit. To avstander sier hvor det begynner og slutter.",
        "Den varer i 100 meter" to "Da hadde det stått to tall, for eksempel 0–100 m.",
        "Den var for 100 meter siden" to "Da hadde det vært litt sent å si fra. Skilt varsler om det som kommer.",
        "Den er 100 meter til siden for vegen" to "Avstanden er langs vegen du kjører på.",
        bilde = Skilt.VEGARBEID.bilde(underskilt = listOf("100 m")),
    ),
    Regelsporsmal(
        "Hvor gjelder faren på dette skiltet?", "Fra 0,2 til 1,3 kilometer lenger framme", underskilt("804"),
        "To tall med strek mellom sier hvor strekningen begynner og hvor den slutter.",
        "Hvorfor er det to tall på underskiltet?", "Det første tallet er avstanden til der det begynner.",
        "I 0,2 kilometer herfra" to "Det første tallet er avstanden til der det begynner, ikke hvor lenge det varer.",
        "I 1,3 kilometer fra skiltet" to "Det begynner ikke ved skiltet, men 0,2 kilometer lenger framme.",
        "Bare 1,3 kilometer unna" to "Det er der strekningen slutter. Den begynner etter 0,2 kilometer.",
        bilde = Skilt.ELG.bilde(underskilt = listOf("0,2–1,3 km")),
    ),
    Regelsporsmal(
        "Hva venter deg om 150 meter?", "Et kryss der du skal stanse helt", underskilt("824"),
        "Sammen med Vikeplikt varsler underskiltet om at det står et stoppskilt lenger framme.",
        "Hvilket skilt er nevnt på underskiltet?", "Underskiltet er et forvarsel. Det sier hvilket skilt du kommer til, og hvor langt det er dit.",
        "Et kryss der de andre skal vike" to "Det er du som får vikeplikt, og du skal til og med stanse først.",
        "Et sted der du kan parkere" to "Stopp på et skilt er en ordre, ikke et tilbud.",
        "En rasteplass" to "Du skal stoppe, men ikke så lenge at du rekker kaffe.",
        bilde = Skilt.VIKEPLIKT.bilde(underskilt = listOf("Stopp", "150 m")),
    ),
    Regelsporsmal(
        "Du kjører elbil. Kan du bruke kjørefeltet som har dette skiltet?", "Nei, ikke med dette underskiltet", underskilt("808"),
        "Elbiler kan til vanlig bruke kollektivfelt, men her er de unntatt. Skiltet gjelder foran trafikkreglene.",
        "Hva sier teksten under skiltet?", "Til vanlig er svaret et annet, men underskilt kan endre det.",
        "Ja, elbiler kan alltid bruke kollektivfelt" to "Til vanlig, ja, men underskiltet tar bort den retten her.",
        "Ja, hvis dere er minst to i bilen" to "Antallet i bilen teller i sambruksfelt. Det er ikke det skiltet sier.",
        "Ja, utenom rushtida" to "Det står ingen tider på underskiltet, så det gjelder hele døgnet.",
        bilde = Skilt.KOLLEKTIVFELT.bilde(underskilt = listOf("Gjelder ikke", "elmotorvogn")),
    ),
    Regelsporsmal(
        "Du møter dette skiltet i en gate. Hva betyr det for deg som kjører?", "Du må ikke kjøre forbi skiltet", Skilt.INNKJORING_FORBUDT.hjemmel,
        "Skiltet forbyr alle å kjøre inn. Ofte er det fordi gata er envegskjørt mot deg.",
        "Hvorfor tror du de som kommer imot, ikke har dette skiltet?", "Skiltet gjelder bare den som ser det forfra. Fra den andre siden kan det komme biler.",
        "Du må stanse, og så kan du kjøre" to "Det er skiltet Stopp som betyr det. Her skal du ikke kjøre inn i det hele tatt.",
        "Du må ikke parkere her" to "Skiltene om parkering er blå med rød kant.",
        "Du må bare kjøre her om natta" to "Uten underskilt gjelder forbudet hele døgnet.",
        bilde = Skilt.INNKJORING_FORBUDT.bilde(),
    ),
)
