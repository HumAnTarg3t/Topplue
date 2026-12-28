package no.topplue.oppgaver

import no.topplue.oppgaver.Farge.BLAA
import no.topplue.oppgaver.Farge.GRAA
import no.topplue.oppgaver.Farge.GROENN
import no.topplue.oppgaver.Farge.GUL
import no.topplue.oppgaver.Farge.HVIT
import no.topplue.oppgaver.Farge.ROED
import no.topplue.oppgaver.Farge.SVART
import no.topplue.oppgaver.Lag.Flate
import no.topplue.oppgaver.Lag.Gruppe
import no.topplue.oppgaver.Lag.Skrift
import no.topplue.oppgaver.Lag.Strek

/** Skiltgruppene i skiltforskriften som oppgavene handler om. [kjennetegn] er hvordan man oftest kjenner dem igjen. */
enum class Skiltgruppe(val navn: String, val paragraf: Int, val kjennetegn: String) {
    FARE("Fareskilt", 4, "De fleste fareskilt er trekanter med rød kant og spissen opp. De varsler om noe du må passe deg for."),
    VIKEPLIKT("Vikeplikt- og forkjørsskilt", 6, "Vikeplikt- og forkjørsskilt sier hvem som skal vike. De har mange former, så hvert av dem må læres."),
    FORBUD("Forbudsskilt", 8, "De fleste forbudsskilt er runde med rød kant. De sier hva du ikke har lov til."),
    PAABUD("Påbudsskilt", 10, "Påbudsskilt er runde og blå med hvite piler. De sier hva du skal gjøre."),
    OPPLYSNING("Opplysningsskilt", 12, "De fleste opplysningsskilt er blå og firkantede. De sier hva slags veg eller sted det er, og at egne regler kan gjelde der."),
}

/**
 * Et trafikkskilt i skiltforskriften, med [nummer] og [navn] derfra. [utseende] beskriver bildet uten å si hva det betyr,
 * og [betydning] er en kort forklaring. Skiltene er tegnet av oss etter bildene i forskriften.
 */
enum class Skilt(
    val nummer: String,
    val navn: String,
    val gruppe: Skiltgruppe,
    val utseende: String,
    val betydning: String,
    private val hoyde: Double,
    private val lag: List<Lag>,
) {
    FARLIG_SVING(
        "100", "Farlig sving", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det en svart pil som bøyer av mot venstre.",
        "Det kommer en farlig sving.",
        fare(Strek("M60 77 V64 Q60 52 46 49", SVART, 6.0, rund = false), Flate("M34 45 L49 41 L47 56 Z", SVART)),
    ),
    SMALERE_VEG(
        "106", "Smalere veg", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det to svarte streker som kommer nærmere hverandre.",
        "Vegen blir smalere.",
        fare(Strek("M38 77 V64 L45 55 V38", SVART, 5.0, rund = false), Strek("M62 77 V64 L55 55 V38", SVART, 5.0, rund = false)),
    ),
    UJEVN_VEG(
        "108", "Ujevn veg", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det en svart strek med to kuler.",
        "Vegen er ujevn.",
        fare(Flate("M26 78 V72 Q31 72 34 66 Q38 60 43 66 Q50 74 57 66 Q62 60 66 66 Q69 72 74 72 V78 Z", SVART)),
    ),
    FARTSHUMP(
        "109", "Fartshump", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det én svart, bred kul.",
        "Det er en fartshump i vegen.",
        fare(Flate("M25 78 V75 Q34 74 39 69 Q50 61 61 69 Q66 74 75 75 V78 Z", SVART)),
    ),
    VEGARBEID(
        "110", "Vegarbeid", Skiltgruppe.FARE, "Gul trekant med rød kant og spissen opp. Inni er det en person som spar i en haug.",
        "Det arbeides på vegen.",
        fare(Gruppe(arbeider(SVART), 32.0, 41.0, 0.4), bunn = GUL),
    ),
    GLATT(
        "116", "Glatt kjørebane", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det en bil med svingete spor etter seg.",
        "Kjørebanen kan være glatt.",
        fare(
            Gruppe(bilForfra(SVART, HVIT), 39.0, 35.0, 0.24, grader = -8.0),
            Strek("M41 56 Q36 62 45 66 Q55 70 49 78", SVART, 3.4), Strek("M56 55 Q51 61 60 65 Q70 69 64 78", SVART, 3.4),
        ),
    ),
    FARLIG_VEGKRYSS(
        "124", "Farlig vegkryss", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det et svart kryss, formet som en X.",
        "Det kommer et vegkryss der du har vikeplikt for dem som kommer fra høyre.",
        fare(Strek("M38 48 L62 73 M62 48 L38 73", SVART, 7.0, rund = false)),
    ),
    RUNDKJORING_FARE(
        "126", "Rundkjøring", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det tre svarte piler i en sirkel.",
        "Det kommer en rundkjøring.",
        fare(Gruppe(rundtomPiler(SVART), 50.0, 60.0, 0.5)),
    ),
    TRAFIKKLYS(
        "132", "Trafikklyssignal", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det en rød, en gul og en grønn sirkel under hverandre.",
        "Det kommer et trafikklys.",
        fare(*listOf(ROED to 40.0, GUL to 55.0, GROENN to 70.0).flatMap { (farge, y) -> listOf(Flate(sirkel(50.0, y, 7.0), SVART), Flate(sirkel(50.0, y, 5.8), farge)) }.toTypedArray()),
    ),
    PLANOVERGANG_BOM(
        "134", "Planovergang med bom", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det et svart gjerde.",
        "Du skal krysse en jernbane der det er bom.",
        fare(
            *(0..5).map { Flate("M${31.5 + 6.6 * it} 77 v-21 l2 -4 l2 4 v21 Z", SVART) }.toTypedArray(),
            Strek("M30 60 H70 M30 71 H70", SVART, 3.0, rund = false),
        ),
    ),
    BARN(
        "142", "Barn", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det to svarte personer som går, en stor og en liten.",
        "Barn ferdes ofte her, for eksempel ved en skole.",
        fare(Gruppe(gaaende(SVART), 32.0, 39.0, 0.38), Gruppe(gaaende(SVART), 49.0, 47.0, 0.3)),
    ),
    SYKLENDE(
        "144", "Syklende", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det en person på sykkel.",
        "Syklende krysser eller kjører ofte ut på vegen her.",
        fare(Gruppe(sykkel(SVART) + syklist(SVART), 30.5, 44.0, 0.39)),
    ),
    ELG(
        "146.1", "Dyr (elg)", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det en svart elg.",
        "Elg ferdes ofte over eller langs vegen.",
        fare(Gruppe(elg(SVART), 27.5, 38.0, 0.43)),
    ),
    MOETENDE_TRAFIKK(
        "148", "Møtende trafikk", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det to svarte piler, en som peker ned og en som peker opp.",
        "Du møter trafikk på kjørebanen.",
        fare(pil(SVART, 42.0, 45.0, 77.0, ned = true, bredde = 5.0), pil(SVART, 58.0, 45.0, 77.0, ned = false, bredde = 5.0)),
    ),
    ANNEN_FARE(
        "156", "Annen fare", Skiltgruppe.FARE, "Trekant med rød kant og spissen opp. Inni er det et svart utropstegn.",
        "Det er en fare her. Et underskilt sier hvilken.",
        fare(Flate("M46 36 Q50 32 54 36 L52.5 65 H47.5 Z", SVART), Flate(sirkel(50.0, 73.0, 4.4), SVART)),
    ),

    VIKEPLIKT(
        "202", "Vikeplikt", Skiltgruppe.VIKEPLIKT, "Hvit trekant med rød kant og spissen ned.",
        "Du skal vike for trafikken fra begge sider på vegen du kommer til.",
        listOf(Gruppe(trekant(HVIT), 100.0, 92.0, grader = 180.0)),
    ),
    STOPP(
        "204", "Stopp", Skiltgruppe.VIKEPLIKT, "Rødt skilt med åtte kanter. Det står STOP med hvite bokstaver.",
        "Du skal stanse helt, og så vike for trafikken fra begge sider.",
        listOf(
            Flate(aattekant(49.0), HVIT), Flate(aattekant(47.5), ROED), Strek(aattekant(44.0), HVIT, 1.8),
            Skrift("STOP", 50.0, 64.5, 29.0, HVIT, 74.0),
        ),
    ),
    FORKJORSVEG(
        "206", "Forkjørsveg", Skiltgruppe.VIKEPLIKT, "Gul firkant som står på spissen, med hvit kant.",
        "De som kommer fra sidevegene, skal vike for deg.",
        forkjorsveg(),
    ),
    SLUTT_FORKJORSVEG(
        "208", "Slutt på forkjørsveg", Skiltgruppe.VIKEPLIKT, "Gul firkant som står på spissen, med hvit kant og en svart strek på skrå over.",
        "Forkjørsvegen er slutt. Uten andre skilt gjelder vikeplikt fra høyre igjen.",
        forkjorsveg() + Strek("M31 69 L69 31", SVART, 11.0, rund = false),
    ),
    FORKJORSKRYSS(
        "210", "Forkjørskryss", Skiltgruppe.VIKEPLIKT, "Trekant med rød kant og spissen opp. Inni er det en tykk, svart pil som peker opp, med en tynnere strek på tvers.",
        "Det kommer et kryss der de som kommer fra sidevegen, har vikeplikt for deg.",
        fare(Flate("M50 34 L57 44 V78 L50 73 L43 78 V44 Z", SVART), Flate(rektangel(32.0, 55.0, 36.0, 7.0), SVART)),
    ),
    VIKEPLIKT_MOETENDE(
        "212", "Vikeplikt overfor møtende kjørende", Skiltgruppe.VIKEPLIKT, "Rundt, hvitt skilt med rød kant. Inni er det en svart pil ned og en rød pil opp.",
        "Vegen er smal, og du må ikke kjøre inn hvis du da hindrer noen som kommer imot.",
        forbud(pil(SVART, 38.0, 24.0, 76.0, ned = true), pil(ROED, 62.0, 24.0, 76.0, ned = false)),
    ),
    MOETENDE_HAR_VIKEPLIKT(
        "214", "Møtende kjørende har vikeplikt", Skiltgruppe.VIKEPLIKT, "Blått, firkantet skilt med en rød pil ned og en hvit pil opp.",
        "Vegen er smal, og de som kommer imot, skal vike for deg.",
        blaatt(pil(ROED, 32.0, 20.0, 80.0, ned = true, bredde = 11.0), pil(HVIT, 68.0, 20.0, 80.0, ned = false, bredde = 11.0)),
    ),

    INNKJORING_FORBUDT(
        "302", "Innkjøring forbudt", Skiltgruppe.FORBUD, "Rundt, rødt skilt med en hvit strek på tvers.",
        "Du må ikke kjøre forbi skiltet.",
        listOf(Flate(sirkel(50.0, 50.0, 49.0), HVIT), Flate(sirkel(50.0, 50.0, 47.5), ROED), Flate(rektangel(11.0, 42.0, 78.0, 16.0), HVIT)),
    ),
    FORBUDT_ALLE(
        "306.0", "Forbudt for alle kjøretøy", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant og ingenting inni.",
        "Ingen kjøretøy har lov til å kjøre her.",
        forbud(),
    ),
    FORBUDT_MOTORVOGN(
        "306.1", "Forbudt for motorvogn", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant. Inni er det en bil og en motorsykkel med en rød strek på skrå over.",
        "Her er det forbudt å kjøre motorvogn, også moped. Små elektriske motorvogner er unntatt.",
        forbud(Gruppe(bilForfra(SVART, HVIT), 34.0, 19.0, 0.32), Gruppe(motorsykkel(SVART), 32.0, 50.0, 0.36), skraastrek()),
    ),
    FORBUDT_MC(
        "306.4", "Forbudt for motorsykkel og moped", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant. Inni er det en motorsykkel med en rød strek på skrå over.",
        "Her er det forbudt å kjøre motorsykkel og moped.",
        forbud(Gruppe(motorsykkel(SVART), 21.0, 24.0, 0.58), skraastrek()),
    ),
    SVINGEFORBUD(
        "330", "Svingeforbud", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant. Inni er det en svart pil mot høyre med en rød strek på skrå over.",
        "Du må ikke svinge den vegen pila viser.",
        forbud(Strek("M41 76 V50 Q41 40 51 40 H62", SVART, 9.0, rund = false), Flate("M60 29 L80 40 L60 51 Z", SVART), skraastrek()),
    ),
    VENDINGSFORBUD(
        "332", "Vendingsforbud", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant. Inni er det en svart pil som snur, med en rød strek på skrå over.",
        "Du må ikke snu her.",
        forbud(Strek("M63 76 V42 Q63 28 50 28 Q37 28 37 42 V62", SVART, 9.0, rund = false), Flate("M27 60 H47 L37 77 Z", SVART), skraastrek()),
    ),
    FORBIKJORINGSFORBUD(
        "334", "Forbikjøringsforbud", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant. Inni er det en rød bil til venstre og en svart bil til høyre.",
        "Du må ikke kjøre forbi motorvogner som har flere enn to hjul.",
        forbud(Gruppe(bilForfra(ROED, HVIT), 18.0, 39.0, 0.3), Gruppe(bilForfra(SVART, HVIT), 52.0, 39.0, 0.3)),
    ),
    SLUTT_FORBIKJORINGSFORBUD(
        "336", "Slutt på forbikjøringsforbud", Skiltgruppe.FORBUD, "Rundt, hvitt skilt uten rød kant. Inni er det to mørke biler med svarte streker på skrå over.",
        "Forbudet mot å kjøre forbi er slutt.",
        slutt(Gruppe(bilForfra(SVART, HVIT), 18.0, 39.0, 0.3), Gruppe(bilForfra(SVART, HVIT), 52.0, 39.0, 0.3)),
    ),
    FARTSGRENSE(
        "362", "Fartsgrense", Skiltgruppe.FORBUD, "Rundt, hvitt skilt med rød kant og et svart tall inni.",
        "Du må ikke kjøre fortere enn tallet sier, i kilometer i timen.",
        fartsgrense(60),
    ),
    SLUTT_FARTSGRENSE(
        "364", "Slutt på særskilt fartsgrense", Skiltgruppe.FORBUD, "Rundt, hvitt skilt uten rød kant. Inni er det et tall med svarte streker på skrå over.",
        "Fartsgrensen på skiltet gjelder ikke lenger. Nå gjelder den vanlige fartsgrensen.",
        slutt(Skrift("60", 50.0, 64.0, 34.0, SVART, 60.0)),
    ),
    FARTSGRENSESONE(
        "366", "Fartsgrensesone", Skiltgruppe.FORBUD, "Hvitt, firkantet skilt. Øverst står det Sone, og under er det en rød ring med et tall i.",
        "Fartsgrensen gjelder i hele området, til et nytt skilt opphever den.",
        sone(Gruppe(fartsgrense(30), 19.0, 46.0, 0.62)), hoyde = 118.0,
    ),
    STANS_FORBUDT(
        "370", "Stans forbudt", Skiltgruppe.FORBUD, "Rundt, blått skilt med rød kant og to røde streker i kryss.",
        "Du må ikke stanse på denne siden av vegen, heller ikke for å slippe av noen.",
        parkeringsring() + skraastrek() + Strek("M24 76 L76 24", ROED, 8.0, rund = false),
    ),
    PARKERING_FORBUDT(
        "372", "Parkering forbudt", Skiltgruppe.FORBUD, "Rundt, blått skilt med rød kant og én rød strek på skrå.",
        "Du må ikke parkere på denne siden av vegen, men du kan stoppe kort for å slippe noen av eller på.",
        parkeringsring() + skraastrek(),
    ),

    KJOR_TIL_HOYRE(
        "402.1", "Påbudt kjøreretning mot høyre", Skiltgruppe.PAABUD, "Rundt, blått skilt med en hvit pil som peker mot høyre.",
        "Du skal kjøre ut av krysset mot høyre.",
        paabud(Gruppe(listOf(pil(HVIT, 0.0, -36.0, 36.0, ned = false, bredde = 10.0)), 50.0, 50.0, grader = 90.0)),
    ),
    KJOR_RETT_FRAM(
        "402.3", "Påbudt kjøreretning rett fram", Skiltgruppe.PAABUD, "Rundt, blått skilt med en hvit pil som peker rett opp.",
        "Du skal kjøre rett fram i krysset.",
        paabud(pil(HVIT, 50.0, 14.0, 86.0, ned = false, bredde = 10.0)),
    ),
    PAABUDT_KJOREFELT(
        "404", "Påbudt kjørefelt", Skiltgruppe.PAABUD, "Rundt, blått skilt med en hvit pil som peker på skrå ned mot høyre.",
        "Du skal kjøre forbi skiltet på den siden pila peker mot.",
        paabud(Gruppe(listOf(pil(HVIT, 0.0, -36.0, 36.0, ned = false, bredde = 10.0)), 50.0, 50.0, grader = 135.0)),
    ),
    PAABUDT_RUNDKJORING(
        "406", "Påbudt rundkjøring", Skiltgruppe.PAABUD, "Rundt, blått skilt med tre hvite piler i en sirkel.",
        "Du skal kjøre rundt mot klokka, den vegen pilene viser.",
        paabud(Gruppe(rundtomPiler(HVIT), 50.0, 50.0, 0.82)),
    ),

    MOTORVEG(
        "502", "Motorveg", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en bred, hvit veg som går under en bru.",
        "Her begynner motorvegen, og reglene for motorveg gjelder.",
        blaatt(
            Flate("M37 10 H46 L44 38 H30 Z", HVIT), Flate("M54 10 H63 L70 38 H56 Z", HVIT),
            Flate("M8 42 H92 V46 H78 V52 H71 V46 H29 V52 H22 V46 H8 Z", HVIT),
            Flate("M30 56 H46 L44 110 H16 Z", HVIT), Flate("M54 56 H70 L84 110 H56 Z", HVIT), hoyde = 120.0,
        ),
        hoyde = 120.0,
    ),
    MOTORTRAFIKKVEG(
        "503", "Motortrafikkveg", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en hvit bil sett forfra.",
        "Her begynner motortrafikkvegen. Du kan ikke kjøre moped der.",
        blaatt(Gruppe(bilForfra(HVIT, BLAA), 14.0, 34.0, 0.72), hoyde = 120.0), hoyde = 120.0,
    ),
    KOLLEKTIVFELT(
        "508.1", "Kollektivfelt for buss", Skiltgruppe.OPPLYSNING, "Blått, kvadratisk skilt med en liten, hvit buss.",
        "Kjørefeltet er for buss, og for noen få andre som trafikkreglene nevner.",
        blaatt(Gruppe(buss(HVIT, BLAA), 10.0, 28.0, 0.8)),
    ),
    GANGFELT(
        "516", "Gangfelt", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en hvit trekant. Inni trekanten går en person over hvite og svarte striper.",
        "Her er det gangfelt, og du skal vike for gående som er i det eller på veg ut i det.",
        blaatt(
            Flate("M50 11 L94 88 H6 Z", HVIT),
            *listOf(14.0 to 24.0, 34.0 to 43.0, 57.0 to 66.0, 76.0 to 86.0).map { (a, b) ->
                val ut = { x: Double -> 50 + (x - 50) * 0.86 }
                Flate("M$a 85 H$b L${tall(ut(b))} 72 H${tall(ut(a))} Z", SVART)
            }.toTypedArray(),
            Strek("M50 48 L40 78", HVIT, 11.0), Strek("M50 48 L61 78", HVIT, 11.0), Gruppe(gaaende(SVART), 26.0, 31.0, 0.5),
        ),
    ),
    GANG_OG_SYKKELVEG(
        "522", "Gang- og sykkelveg", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med to hvite personer over en hvit sykkel.",
        "Vegen er for gående og syklende, ikke for bil, moped eller motorsykkel.",
        blaatt(Gruppe(gaaende(HVIT), 24.0, 8.0, 0.44), Gruppe(gaaende(HVIT), 46.0, 20.0, 0.32), Gruppe(sykkel(HVIT), 27.0, 47.0, 0.48)),
    ),
    MOETEPLASS(
        "524", "Møteplass", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en stor, hvit M.",
        "Her er vegen utvidet, så dere kan møtes. Det er forbudt å parkere der.",
        blaatt(Flate("M22 82 V18 H37 L50 48 L63 18 H78 V82 H66 V42 L55 68 H45 L34 42 V82 Z", HVIT)),
    ),
    ENVEGSKJORING(
        "526", "Envegskjøring", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en stor, hvit pil som peker rett opp.",
        "Alle skal kjøre samme veg som pila, fram til første kryss.",
        blaatt(pil(HVIT, 50.0, 14.0, 106.0, ned = false, bredde = 16.0), hoyde = 120.0), hoyde = 120.0,
    ),
    BLINDVEG(
        "527", "Blindveg", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en hvit T der toppen er rød.",
        "Vegen er stengt i enden.",
        blaatt(Flate(rektangel(44.0, 30.0, 12.0, 80.0), HVIT), Flate(rektangel(28.0, 13.0, 44.0, 20.0), HVIT), Flate(rektangel(30.0, 15.0, 40.0, 16.0), ROED), hoyde = 120.0), hoyde = 120.0,
    ),
    GATETUN(
        "540", "Gatetun", Skiltgruppe.OPPLYSNING, "Hvitt skilt der det står Sone øverst. Under er det en blå firkant med et hus, en bil, en som går og en som sparker ball.",
        "Her er gata også et sted for lek og opphold. Du skal ikke kjøre fortere enn gangfart.",
        sone(
            Flate(rektangel(12.0, 42.0, 76.0, 68.0, 4.0), BLAA),
            Gruppe(bilForfra(HVIT, BLAA), 33.0, 47.0, 0.24), Flate("M60 60 L72 47 L84 60 H81 V73 H75 V65 H69 V73 H63 V60 Z", HVIT),
            Gruppe(gaaende(HVIT), 11.0, 66.0, 0.38), Gruppe(ballspiller(HVIT), 46.0, 76.0, 0.32),
        ), hoyde = 118.0,
    ),
    PARKERING(
        "552", "Parkering", Skiltgruppe.OPPLYSNING, "Blått, firkantet skilt med en stor, hvit P.",
        "Her er det lov å parkere.",
        blaatt(Strek("M36 84 V22 H52 Q70 22 70 39 Q70 56 52 56 H36", HVIT, 12.0, rund = false)),
    ),
    ;

    constructor(nummer: String, navn: String, gruppe: Skiltgruppe, utseende: String, betydning: String, lag: List<Lag>, hoyde: Double = 100.0) :
        this(nummer, navn, gruppe, utseende, betydning, hoyde, lag)

    /** [tall] er fartsgrensen, og [underskilt] er linjene på et skilt under. En linje med [ROED_SKRIFT] foran er rød. */
    internal fun bilde(tall: Int = if (this == FARTSGRENSESONE) 30 else 60, underskilt: List<String> = emptyList()): Bilde {
        val plate = when (this) {
            FARTSGRENSE -> fartsgrense(tall)
            SLUTT_FARTSGRENSE -> slutt(Skrift("$tall", 50.0, 64.0, 34.0, SVART, 60.0))
            FARTSGRENSESONE -> sone(Gruppe(fartsgrense(tall), 19.0, 46.0, 0.62))
            else -> lag
        }
        val medTall = if (this in MED_TALL) " Tallet er $tall." else ""
        if (underskilt.isEmpty()) return Bilde(utseende + medTall, Vektortegning(100.0, hoyde, plate))
        val linjehoyde = 17.0
        val topp = hoyde + 4
        val nedre = 8 + linjehoyde * underskilt.size
        val tekst = underskilt.mapIndexed { nr, linje ->
            Skrift(linje.removePrefix(ROED_SKRIFT), 50.0, topp + 4 + linjehoyde * nr + 13, 9.5, if (linje.startsWith(ROED_SKRIFT)) ROED else SVART, 88.0)
        }
        return Bilde(
            "$utseende$medTall Under er det et hvitt underskilt med teksten: " + underskilt.joinToString(", ") { if (it.startsWith(ROED_SKRIFT)) it.removePrefix(ROED_SKRIFT) + " med rødt" else it } + ".",
            Vektortegning(100.0, topp + nedre + 1, plate + Flate(rektangel(1.0, topp, 98.0, nedre, 3.0), SVART) + Flate(rektangel(2.8, topp + 1.8, 94.4, nedre - 3.6, 2.0), HVIT) + tekst),
        )
    }

    companion object {
        const val ROED_SKRIFT = "rød:"
        private val MED_TALL = setOf(FARTSGRENSE, SLUTT_FARTSGRENSE, FARTSGRENSESONE)
    }
}

// Platene. Alle er tegnet i en firkant på 100 ganger 100, eller litt høyere.

private fun trekant(bunn: Farge): List<Lag> = listOf(
    Flate("M50 8 L93.5 83.5 H6.5 Z", ROED), Strek("M50 8 L93.5 83.5 H6.5 Z", ROED, 9.0),
    Flate("M50 23 L81.5 77.7 H18.5 Z", bunn),
)

private fun fare(vararg symbol: Lag, bunn: Farge = HVIT): List<Lag> = trekant(bunn).map { flytt(it) } + symbol

/** Trekanten står litt lavere enn midten, slik at den fyller plata like mye oppe og nede. */
private fun flytt(lag: Lag): Lag = Gruppe(listOf(lag), 0.0, 4.0)

private fun aattekant(radius: Double): String =
    (0 until 8).joinToString(" L", "M", " Z") { nr -> paaSirkel(50.0, 50.0, radius * 1.0824, 22.5 + 45 * nr).let { (x, y) -> "${tall(x)} ${tall(y)}" } }

private fun forkjorsveg(): List<Lag> = listOf(
    Flate("M50 2 L98 50 L50 98 L2 50 Z", SVART), Flate("M50 5 L95 50 L50 95 L5 50 Z", HVIT),
    Flate("M50 20 L80 50 L50 80 L20 50 Z", SVART), Flate("M50 22.5 L77.5 50 L50 77.5 L22.5 50 Z", GUL),
)

private fun forbud(vararg symbol: Lag): List<Lag> = listOf(Flate(sirkel(50.0, 50.0, 48.0), ROED), Flate(sirkel(50.0, 50.0, 37.0), HVIT)) + symbol

private fun parkeringsring(): List<Lag> = listOf(Flate(sirkel(50.0, 50.0, 48.0), ROED), Flate(sirkel(50.0, 50.0, 38.0), BLAA))

/** Den røde streken fra øverst til venstre til nederst til høyre. */
private fun skraastrek(): Lag = Strek("M24 24 L76 76", ROED, 8.0, rund = false)

private fun slutt(vararg symbol: Lag): List<Lag> = listOf(Flate(sirkel(50.0, 50.0, 48.0), GRAA), Flate(sirkel(50.0, 50.0, 46.8), HVIT)) + symbol +
    listOf(-16, -8, 0, 8, 16).map { ut ->
        // Strekene stopper ved kanten av sirkelen.
        val lengde = 32.0 - kotlin.math.abs(ut) / 8.0
        Strek("M${50 - lengde + ut / 1.4} ${50 + lengde + ut / 1.4} L${50 + lengde + ut / 1.4} ${50 - lengde + ut / 1.4}", SVART, 2.2, rund = false)
    }

private fun fartsgrense(fart: Int): List<Lag> = forbud(Skrift("$fart", 50.0, 65.0, 31.0, SVART, 60.0))

private fun paabud(vararg symbol: Lag): List<Lag> = listOf(Flate(sirkel(50.0, 50.0, 48.0), HVIT), Flate(sirkel(50.0, 50.0, 46.5), BLAA)) + symbol

private fun blaatt(vararg symbol: Lag, hoyde: Double = 100.0): List<Lag> =
    listOf(Flate(rektangel(0.0, 0.0, 100.0, hoyde, 5.0), BLAA), Strek(rektangel(2.5, 2.5, 95.0, hoyde - 5, 3.5), HVIT, 1.5)) + symbol

private fun sone(vararg symbol: Lag): List<Lag> = listOf(
    Flate(rektangel(0.0, 0.0, 100.0, 118.0, 5.0), SVART), Flate(rektangel(2.5, 2.5, 95.0, 113.0, 3.5), HVIT), Skrift("Sone", 50.0, 33.0, 21.0, SVART, 70.0),
) + symbol

// Symbolene. De er tegnet i en firkant på omtrent 100 ganger 100 og forminsket der de brukes.

private fun pil(farge: Farge, x: Double, topp: Double, bunn: Double, ned: Boolean, bredde: Double = 9.0): Lag {
    val (spiss, ende) = if (ned) bunn to topp else topp to bunn
    val hode = if (ned) -bredde * 1.7 else bredde * 1.7
    val b = bredde / 2
    return Flate("M$x $spiss L${x + 2.4 * b} ${spiss + hode} H${x + b} V$ende H${x - b} V${spiss + hode} H${x - 2.4 * b} Z", farge)
}

/** Tre piler rundt nullpunktet, mot klokka som i en norsk rundkjøring. */
private fun rundtomPiler(farge: Farge): List<Lag> = listOf(0.0, 120.0, 240.0).flatMap { start ->
    val radius = 32.0
    fun punkt(r: Double, grader: Double) = paaSirkel(0.0, 0.0, r, grader).let { (x, y) -> "${tall(x)} ${tall(y)}" }
    listOf(
        Strek("M${punkt(radius, start + 62)} A32 32 0 0 0 ${punkt(radius, start - 8)}", farge, 13.0, rund = false),
        Flate("M${punkt(radius + 14, start - 6)} L${punkt(radius, start - 42)} L${punkt(radius - 14, start - 6)} Z", farge),
    )
}

private fun gaaende(farge: Farge): List<Lag> = listOf(
    Flate(sirkel(50.0, 8.5, 8.0), farge), Strek("M50 26 V48", farge, 17.0),
    Strek("M45 25 L36 42 L29 51", farge, 7.0), Strek("M55 25 L64 41 L62 54", farge, 7.0),
    Strek("M47 50 L42 71 L31 92 H25", farge, 9.0), Strek("M53 50 L59 71 L68 92 H63", farge, 9.0),
)

private fun arbeider(farge: Farge): List<Lag> = listOf(
    Flate(sirkel(42.0, 9.0, 8.5), farge), Strek("M36 25 L28 46", farge, 15.0), Strek("M40 26 L50 42 L58 46", farge, 7.0), Strek("M33 28 L40 46 L52 54", farge, 7.0),
    Strek("M30 48 L42 66 L38 91 H43", farge, 9.0), Strek("M26 48 L18 70 L8 91 H13", farge, 9.0),
    Strek("M42 42 L68 74", farge, 4.0), Flate("M62 74 L72 68 L78 80 L70 86 Z", farge), Flate("M58 95 Q70 88 76 76 Q82 68 88 78 Q92 90 100 95 Z", farge),
)

private fun ballspiller(farge: Farge): List<Lag> = listOf(
    Flate(sirkel(40.0, 8.0, 9.0), farge), Strek("M46 26 L56 48", farge, 16.0), Strek("M44 28 L28 40", farge, 8.0), Strek("M50 26 L70 28", farge, 8.0),
    Strek("M54 50 L38 64 L42 86", farge, 10.0), Strek("M60 50 L78 62 L98 56", farge, 10.0), Flate(sirkel(12.0, 80.0, 11.0), farge),
)

private fun sykkel(farge: Farge): List<Lag> = listOf(
    Strek(sirkel(20.0, 68.0, 18.0), farge, 5.0), Strek(sirkel(80.0, 68.0, 18.0), farge, 5.0),
    Strek("M20 68 L32 34 M34 44 L60 42 M35 46 L52 68 L80 68 L60 40 M52 68 L60 34", farge, 5.0), Strek("M25 33 L34 32 M54 33 L67 33", farge, 5.0),
)

private fun syklist(farge: Farge): List<Lag> = listOf(
    Flate(sirkel(47.0, -21.0, 9.0), farge), Strek("M51 -2 L62 24", farge, 15.0), Strek("M48 -2 L42 14 L30 29", farge, 6.5),
    Strek("M62 28 L44 42 L52 68", farge, 8.0),
)

private fun motorsykkel(farge: Farge): List<Lag> = listOf(
    Strek(sirkel(17.0, 70.0, 14.0), farge, 6.0), Strek(sirkel(83.0, 70.0, 14.0), farge, 6.0),
    Flate(sirkel(46.0, 11.0, 10.0), farge), Strek("M52 27 L66 48", farge, 17.0), Strek("M50 28 L34 44", farge, 8.0),
    Strek("M17 70 L31 42 L26 38", farge, 6.0), Strek("M34 48 L60 54", farge, 15.0), Strek("M66 52 L88 50", farge, 7.0),
    Strek("M62 54 L46 60 L52 76 L45 78", farge, 8.0), Flate(rektangel(34.0, 54.0, 30.0, 22.0, 5.0), farge), Strek("M56 76 L88 74", farge, 5.0),
)

private fun bilForfra(farge: Farge, bunn: Farge): List<Lag> = listOf(
    Flate("M10 34 L22 10 Q24 5 32 4 Q50 2 68 4 Q76 5 78 10 L90 34 Z", farge), Flate("M19 32 L28 13 Q50 9 72 13 L81 32 Q50 27 19 32 Z", bunn),
    Flate(rektangel(2.0, 31.0, 96.0, 24.0, 9.0), farge), Flate(sirkel(15.0, 42.0, 6.0), bunn), Flate(sirkel(85.0, 42.0, 6.0), bunn),
    Flate("M28 41 Q50 35 72 41 L68 48 Q50 44 32 48 Z", bunn),
    Flate(rektangel(0.0, 57.0, 100.0, 7.0, 2.0), farge), Flate(rektangel(8.0, 62.0, 13.0, 14.0, 3.0), farge), Flate(rektangel(79.0, 62.0, 13.0, 14.0, 3.0), farge),
)

private fun buss(farge: Farge, bunn: Farge): List<Lag> = listOf(
    Flate("M7 12 H97 Q100 12 100 15 V48 Q100 50 98 50 H3 Q0 50 0 47 V34 L4 15 Q5 12 7 12 Z", farge),
    Flate("M5 31 L8 16 H22 V31 Z", bunn), *listOf(26.0, 50.0, 74.0).map { Flate(rektangel(it, 16.0, 21.0, 15.0), bunn) }.toTypedArray(),
    Flate(sirkel(18.0, 50.0, 10.5), bunn), Flate(sirkel(74.0, 50.0, 10.5), bunn), Flate(sirkel(18.0, 50.0, 8.0), farge), Flate(sirkel(74.0, 50.0, 8.0), farge),
)

private fun elg(farge: Farge): List<Lag> = listOf(
    // Kropp, hals og hode. Elgen ser mot venstre.
    Flate(
        "M2 40 Q0 46 5 47 L15 43 Q18 47 17 52 L20 45 Q26 50 31 56 Q34 62 42 61 Q56 60 68 63 Q78 62 83 55 Q87 46 82 37 Q74 29 60 31 Q52 30 46 26 Q40 22 34 28 L25 28 L20 24 L18 29 Q10 31 2 40 Z",
        farge,
    ),
    // Gevir
    Strek("M21 27 Q14 22 13 12 M17 21 Q10 20 5 14 M23 26 Q25 18 23 6 M24 18 Q30 14 31 6", farge, 4.5),
    // Bein
    Strek("M37 58 L35 74 L30 92", farge, 6.0), Strek("M44 58 L46 76 L43 92", farge, 6.0), Strek("M76 56 L73 74 L66 92", farge, 6.5), Strek("M80 52 L86 72 L92 92", farge, 6.5),
)
