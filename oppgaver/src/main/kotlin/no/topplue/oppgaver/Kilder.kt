package no.topplue.oppgaver

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * En side der brukeren kan sjekke svaret eller lese om metoden. Etter kolon i [navn] står ord som også står på siden,
 * for `verktoy/kontroller_lenker.py` bruker dem til å se at lenken fortsatt fører til riktig side.
 */
data class Kilde(val navn: String, val adresse: String) {
    /** Adressen slik den er lettest å lese og skrive av: «ordbokene.no/nob/bm/blåbær». */
    val lesbarAdresse: String get() = URLDecoder.decode(adresse.removePrefix("https://").replace("%20", "%2520"), "UTF-8")
}

// Ordbøkene. Oppgaver om ett ord lenker rett til ordet.

private val BOKMAALSORDBOKA = Kilde("Bokmålsordboka", "https://ordbokene.no/")
private val WIKTIONARY = Kilde("Wiktionary (på engelsk)", "https://en.wiktionary.org/")

/** Disse står ikke som egne oppslag i Bokmålsordboka. Da må de andre kildene til oppgavetypen holde. */
internal val UTEN_OPPSLAG = setOf("bursdagskake", "husnøkkel", "i så fall", "så klart", "krympflasjon", "serr")

internal fun bokmaalsordboka(ord: String): Kilde? =
    if (ord in UTEN_OPPSLAG) null else Kilde("Bokmålsordboka: $ord", "https://ordbokene.no/nob/bm/" + URLEncoder.encode(ord, "UTF-8").replace("+", "%20"))

internal fun wiktionary(ord: String) = Kilde("Wiktionary: $ord", "https://en.wiktionary.org/wiki/$ord#English")

// Sidene

private fun matematikkOrg(navn: String, side: String) = Kilde("matematikk.org: $navn", "https://www.matematikk.org/$side")
private fun matematikksenteret(navn: String, side: String) = Kilde("Matematikksenteret: $navn", "https://www.matematikksenteret.no/sites/default/files/$side")
private fun ndla(navn: String, side: String) = Kilde("NDLA: $navn", "https://ndla.no/$side")
private fun snl(navn: String, side: String) = Kilde("Store norske leksikon: $navn", "https://snl.no/$side")
private fun spraakraadet(navn: String, side: String) = Kilde("Språkrådet: $navn", "https://sprakradet.no/godt-og-korrekt-sprak/rettskriving-og-grammatikk/$side/")
private fun vegvesenet(navn: String, side: String) = Kilde("Statens vegvesen: $navn", "https://www.vegvesen.no/trafikkinformasjon/$side")
private fun britishCouncil(navn: String, side: String) = Kilde("British Council: $navn", "https://learnenglish.britishcouncil.org/grammar/english-grammar-reference/$side")

private val REGNESTRATEGIER = matematikksenteret("Barns utvikling av regnestrategier", "2022-11/Barns%20utvikling%20av%20regnestrategier.pdf")
private val TALLFORSTAAELSE = matematikksenteret("Tallforståelse – beregning", "2023-04/tallforst%C3%A5else2.pdf")
private val DESIMALTALL = matematikkOrg("Addisjon og subtraksjon av desimaltall", "artikkel.html?tid=154312&within_tid=154309")
private val OVERSLAG = ndla("Overslagsregning og hoderegning", "r/matematikk-1p-y---fd/overslagsregning-og-hoderegning/50e0119838")
private val BROK_PLUSS_MINUS = matematikkOrg("Addisjon og subtraksjon med brøk", "artikkel.html?tid=125849&within_tid=125845")
private val POTENSREGLER = matematikkOrg("Oppsummering av regneregler for potenser", "artikkel.html?tid=154288&within_tid=154286")
private val LIKNING = matematikkOrg("Løs en førstegradslikning", "artikkel.html?tid=154271")
private val LIKNING_NDLA = ndla("Likninger løst ved regning", "nb/r/matematikk-1p/likninger-likninger-lost-ved-regning/0f1161d4d0")
private val PROSENTREGNING = snl("Prosentregning", "prosentregning")
private val ARITMETISK_REKKE = snl("Aritmetisk rekke", "aritmetisk_rekke")
private val LENGDE = ndla("Måleenheter for lengde", "nb/r/matematikk-1p/maleenheter-for-lengde/9a37e847a2")
private val MASSE = snl("Hektogram", "hektogram")
private val VOLUM = snl("Liter", "liter")
private val SEKSTITALLSYSTEM = matematikkOrg("60-tallsystem", "artikkel.html?tid=155852&within_tid=154309")
private val KLOKKE = Kilde("Lille norske leksikon: Klokke", "https://lille.snl.no/klokke")
private val KLOKKA_MED_ORD = Kilde("NTNU, Ung i Norge: Klokka", "https://www.hf.ntnu.no/now/lny/ex/0403d.htm")
private val TALL_TID_DATO = spraakraadet("Tall, tid og dato", "tall-tid-dato")
private val ETT_ELLER_FLERE_ORD = spraakraadet("Eitt eller fleire ord", "eitt-eller-fleire-ord")
private val SUBSTANTIV = ndla("Nouns", "r/engelsk-sf/nouns/caa9f7306b")
private val TELLELIGE = britishCouncil("Count nouns", "count-nouns")
private val MAANED = snl("Måned", "m%C3%A5ned")
private val DAGER_I_MAANEDEN = Kilde("Lille norske leksikon: Måned", "https://lille.snl.no/m%C3%A5ned")
private val UKE = snl("Uke", "uke")
private val SKUDDAAR = snl("Skuddår", "skudd%C3%A5r")
private val HELLIGDAG = Kilde("Lille norske leksikon: Helligdag", "https://lille.snl.no/helligdag")
private val HELLIGDAGSLOVEN = Kilde("Lovdata: Lov om helligdager og helligdagsfred", "https://lovdata.no/lov/1995-02-24-12")
private val MAILOVEN = Kilde("Lovdata: Lov om 1 og 17 mai som høgtidsdager", "https://lovdata.no/lov/1947-04-26-1")
private val ARBEIDSMILJOLOVEN = Kilde("Lovdata: Arbeidsmiljøloven § 10-10", "https://lovdata.no/lov/2005-06-17-62/%C2%A710-10")
private val INNEKLEMT = snl("Inneklemt dag", "inneklemt_dag")
private val PINSE = snl("Pinse", "pinse")
private val HIMMELFARTSDAG = snl("Kristi himmelfartsdag", "Kristi_himmelfartsdag")
private val RETTE_LINJER = matematikkOrg("Rette linjer (lineære funksjoner)", "artikkel.html?tid=155222&within_tid=154828")
private val STIGNINGSTALL = matematikkOrg("Stigningstall", "oss.html?tid=89208")
private val LINEAERE_FUNKSJONER = ndla("Lineære funksjoner", "nb/r/matematikk-1p/lineare-funksjoner/9d7852f671")
private val SKJAERINGSPUNKT = ndla("Skjæringspunkt og nullpunkt", "nb/r/matematikk-1p/skjaringspunkt-og-nullpunkt/55db2a45c0")
private val HYPONYM = snl("Hyponym", "hyponym")
private val HUKOMMELSE = sml("Hukommelse", "hukommelse")
private val HUSKETEKNIKK = sml("Mnemoteknikk", "mnemoteknikk")
private val NORSK_ALFABET = snl("Norsk alfabet", "norsk_alfabet")

private val Regelverk.kilde: Kilde get() = Kilde("Lovdata: $navn", adresse)
private val REGELVERKENE = Regelverk.entries.map { it.kilde }
private val VIKEPLIKT = snl("Vikeplikt", "vikeplikt")
/** Oversikten over reglene, med lenker til sidene om lys, kollektivfelt, rundkjøringer og de andre temaene. */
private val TRAFIKKREGLER = vegvesenet("Trafikkregler", "trafikksikkerhet/trafikkregler/")
private val TRAFIKKSKILT = vegvesenet("Trafikkskilt", "vei-og-skilt/trafikkskilt/")

/** Etter [Oppgavetype.id]. En type som mangler her, stopper testene. */
private val PER_TYPE: Map<String, List<Kilde>> = mapOf(
    "negativeTall" to listOf(matematikkOrg("Regning med negative tall", "artikkel.html?tid=154317&within_tid=154309")),
    "regnerekkefolge" to listOf(
        matematikkOrg("Regnerekkefølge", "oss.html?tid=89728"),
        ndla("Regnerekkefølge", "nb/r/matematikk-1p/regnerekkefolge/f789b5a1ad"),
    ),
    "prosentAvTall" to listOf(
        matematikkOrg("Regneregler for prosent", "artikkel.html?tid=154300&within_tid=154299"),
        ndla("Prosent og prosentfaktor", "nb/r/matematikk-1p/prosent-og-prosentfaktor-promille/c1beab8382"),
    ),
    "brokLikNevner" to listOf(BROK_PLUSS_MINUS),
    "plussSkriftlig" to listOf(matematikkOrg("Addisjon", "artikkel.html?tid=154310&within_tid=154309")),
    "minusSkriftlig" to listOf(matematikkOrg("Subtraksjon", "artikkel.html?tid=154311&within_tid=154309")),
    "brokUlikNevner" to listOf(BROK_PLUSS_MINUS, matematikkOrg("Forkorte og utvide brøk", "artikkel.html?tid=125848&within_tid=125845")),
    "brokGange" to listOf(matematikkOrg("Multiplikasjon med brøk", "artikkel.html?tid=125846&within_tid=125845")),
    "brokDele" to listOf(matematikkOrg("Divisjon med brøk", "artikkel.html?tid=125847&within_tid=125845")),
    "primtall" to listOf(matematikkOrg("Primtall og faktorisering", "artikkel.html?tid=154318&within_tid=154309")),
    "potens" to listOf(matematikkOrg("Potenser", "side.html?tid=154286")),
    "kvadratrot" to listOf(matematikkOrg("Kvadratrøtter", "artikkel.html?tid=154296&within_tid=154286")),
    "likningEnSide" to listOf(LIKNING, LIKNING_NDLA),
    "avslag" to listOf(matematikkOrg("Regneregler for prosent", "artikkel.html?tid=154300&within_tid=154299"), PROSENTREGNING),
    "gangeSkriftlig" to listOf(matematikkOrg("Multiplikasjon", "artikkel.html?tid=154313&within_tid=154309")),
    "likningBeggeSider" to listOf(LIKNING, LIKNING_NDLA),
    "likningMedBrok" to listOf(LIKNING_NDLA),
    "ulikhet" to listOf(ndla("Lineære ulikheter", "r/matematikk-2p/lineare-ulikheter/ef46d54696")),
    "potensregel" to listOf(POTENSREGLER),
    "gammelPris" to listOf(matematikkOrg("Prosent av hva da?", "artikkel.html?tid=154301&within_tid=154299"), PROSENTREGNING),
    "deleSkriftlig" to listOf(matematikkOrg("Divisjon", "artikkel.html?tid=154315")),

    "plussTil100" to listOf(REGNESTRATEGIER, TALLFORSTAAELSE),
    "minusTil100" to listOf(REGNESTRATEGIER, TALLFORSTAAELSE),
    "gangetabellen" to listOf(REGNESTRATEGIER),
    "plussTresifret" to listOf(TALLFORSTAAELSE),
    "minusTresifret" to listOf(TALLFORSTAAELSE),
    "gangeTosifret" to listOf(TALLFORSTAAELSE),
    "deling" to listOf(TALLFORSTAAELSE, REGNESTRATEGIER),
    "plussDesimaltall" to listOf(DESIMALTALL),
    "minusDesimaltall" to listOf(DESIMALTALL),
    "gangeNaerHundre" to listOf(TALLFORSTAAELSE),
    "delAvTall" to listOf(TALLFORSTAAELSE),
    "overslag" to listOf(OVERSLAG, matematikkOrg("Overslagsregning", "oss.html?tid=231793")),
    "overslagDesimaltall" to listOf(OVERSLAG, matematikkOrg("Overslag, avrunding og avbetaling", "oss.html?tid=88923")),

    "fastHoppOpp" to listOf(ARITMETISK_REKKE),
    "fastHoppNed" to listOf(ARITMETISK_REKKE),
    "voksendeHopp" to listOf(snl("Figurtall", "figurtall")),
    "dobling" to listOf(snl("Geometrisk rekke", "geometrisk_rekke")),
    "kvadrattall" to listOf(snl("Kvadrattall", "kvadrattall")),
    "toRegler" to listOf(matematikksenteret("Mønster, sammenhenger og argumentasjon", "2022-04/M%C3%B8nster%20sammenheng%20argumentasjon.pdf")),

    "lengde" to listOf(LENGDE),
    "masseOgVolum" to listOf(MASSE, VOLUM),
    "klokka" to listOf(KLOKKE, KLOKKA_MED_ORD),
    "timerOgMinutter" to listOf(SEKSTITALLSYSTEM, snl("Time", "time")),
    "lengdeMedKomma" to listOf(LENGDE),
    "masseOgVolumMedKomma" to listOf(MASSE, VOLUM),
    "digitalklokke" to listOf(KLOKKA_MED_ORD, TALL_TID_DATO),
    "viserTilDigital" to listOf(KLOKKE, TALL_TID_DATO),
    "digitalTilViser" to listOf(KLOKKE, TALL_TID_DATO),
    "tidFram" to listOf(SEKSTITALLSYSTEM, TALL_TID_DATO),
    "toEnheter" to listOf(LENGDE, MASSE, VOLUM),
    "timerMedKomma" to listOf(SEKSTITALLSYSTEM, matematikkOrg("Målingsforhold", "artikkel.html?tid=199511&within_tid=199510")),
    "tidMellom" to listOf(SEKSTITALLSYSTEM),

    "stavelser" to listOf(snl("Stavelse", "stavelse")),
    "enkelEllerDobbel" to listOf(BOKMAALSORDBOKA, ndla("Lang eller kort vokal", "nb/r/norsk-kort-botid-yf/lang-eller-kort-vokal/535f118a3d")),
    "ettEllerToOrd" to listOf(BOKMAALSORDBOKA, ETT_ELLER_FLERE_ORD),
    "kjEllerSj" to listOf(BOKMAALSORDBOKA, ndla("Sj- og kj-lyden", "nb/r/norsk-kort-botid-yf/sj--og-kj-lyden/0b9823b226")),
    "etEllerEn" to listOf(BOKMAALSORDBOKA),
    "forEllerFaar" to listOf(ndla("For eller får?", "nb/r/norsk-sf-vg1/for-eller-far/c1eb3f9878")),
    "ogEllerAa" to listOf(spraakraadet("Å eller og", "a-eller-og")),
    "toBetydninger" to listOf(BOKMAALSORDBOKA, ETT_ELLER_FLERE_ORD),
    "nyeOrd" to listOf(BOKMAALSORDBOKA, snl("Slang", "slang"), Kilde("Wikipedia: Årets ord", "https://no.wikipedia.org/wiki/%C3%85rets_ord")),

    "koordinater" to listOf(snl("Koordinatsystem", "koordinatsystem")),
    "funksjonsverdi" to listOf(snl("Funksjon", "funksjon_-_matematikk"), LINEAERE_FUNKSJONER),
    "leseGraf" to listOf(snl("Graf", "graf"), LINEAERE_FUNKSJONER),
    "leddeneIFormelen" to listOf(RETTE_LINJER, STIGNINGSTALL),
    "stigningIGraf" to listOf(STIGNINGSTALL, RETTE_LINJER),
    "finnXIFunksjon" to listOf(LINEAERE_FUNKSJONER, LIKNING),
    "formelFraTekst" to listOf(LINEAERE_FUNKSJONER),
    "stigningToPunkter" to listOf(STIGNINGSTALL, RETTE_LINJER),
    "nullpunkt" to listOf(SKJAERINGSPUNKT, snl("Nullpunkt", "nullpunkt")),
    "skjaeringspunkt" to listOf(SKJAERINGSPUNKT, LIKNING),
    "grafTilFormel" to listOf(RETTE_LINJER, STIGNINGSTALL),

    "passerIkke" to listOf(BOKMAALSORDBOKA, HYPONYM),
    "fellesNavn" to listOf(BOKMAALSORDBOKA, HYPONYM),
    "motsattOrd" to listOf(BOKMAALSORDBOKA, snl("Antonym", "antonym")),
    "nestenSamme" to listOf(BOKMAALSORDBOKA, snl("Synonym", "synonym")),
    "ordpar" to listOf(BOKMAALSORDBOKA, snl("Analogi", "analogi")),
    "beggePlasser" to listOf(BOKMAALSORDBOKA, ETT_ELLER_FLERE_ORD),

    "oversettTilEngelsk" to listOf(WIKTIONARY),
    "oversettTilNorsk" to listOf(WIKTIONARY),
    "engelskStaving" to listOf(WIKTIONARY),
    "engelskFlertall" to listOf(WIKTIONARY, SUBSTANTIV, TELLELIGE),
    "aEllerAn" to listOf(WIKTIONARY, ndla("The Indefinite Articles: A/An", "r/engelsk-sf/aan-and-the-indefinite-and-definite-articles/df68c5d8e6/7904")),
    "engelskUregelrett" to listOf(WIKTIONARY, SUBSTANTIV, TELLELIGE),
    "engelskFortid" to listOf(WIKTIONARY, britishCouncil("Past simple", "past-simple"), britishCouncil("Irregular verbs", "irregular-verbs")),
    "falskeVenner" to listOf(WIKTIONARY),

    "rettEtter" to listOf(MAANED),
    "rettFoer" to listOf(MAANED),
    "framoverSammeAar" to listOf(MAANED),
    "bakover" to listOf(MAANED),
    "framoverForbiNyttaar" to listOf(MAANED),

    "dagerIMaaned" to listOf(DAGER_I_MAANEDEN),
    "datoMedTall" to listOf(TALL_TID_DATO),
    "kalenderblad" to listOf(snl("Kalender", "kalender"), HELLIGDAG),
    "rodeDager" to listOf(HELLIGDAG, HELLIGDAGSLOVEN, MAILOVEN),
    "fridager" to listOf(INNEKLEMT, HELLIGDAG, snl("Nyttårsaften", "nytt%C3%A5rsaften"), ARBEIDSMILJOLOVEN),
    "ukerOgDager" to listOf(UKE),
    "datoFram" to listOf(DAGER_I_MAANEDEN),
    "skuddaar" to listOf(SKUDDAAR),
    "ukedagIMaaned" to listOf(UKE),
    "ukenummer" to listOf(UKE),
    "rodeDagerFlytter" to listOf(HELLIGDAG, HELLIGDAGSLOVEN, snl("Påske", "p%C3%A5ske")),
    "inneklemt" to listOf(INNEKLEMT, HELLIGDAG),
    "dagerMellom" to listOf(DAGER_I_MAANEDEN, SKUDDAAR),
    "ukeEn" to listOf(UKE),
    "ukedagNesteAar" to listOf(SKUDDAAR, UKE),
    "skuddaarHundre" to listOf(SKUDDAAR),
    "fraPaasken" to listOf(HELLIGDAGSLOVEN, HIMMELFARTSDAG, PINSE),

    "muskelNavn" to listOf(MUSKLENE),
    "muskelSted" to listOf(MUSKLENE),
    "muskelJobb" to listOf(MUSKLENE),
    "muskelMakker" to listOf(MUSKLENE),
    "muskelIBruk" to listOf(MUSKLENE),
    "muskelFakta" to listOf(MUSKLENE, LILLE_MUSKLENE),

    "naeringHva" to listOf(NAERINGSSTOFFER, LILLE_PROTEINER, LILLE_FETT, LILLE_KARBOHYDRATER),
    "matMedMest" to listOf(MATVARETABELLEN),
    "naeringJobb" to listOf(LILLE_VITAMINER),
    "naeringMer" to listOf(NAERINGSSTOFFER, KOSTFIBER),
    "naeringstabell" to listOf(NAERINGSDEKLARASJON, MATVARETABELLEN),
    "matmerking" to listOf(INGREDIENSLISTE, NAERINGSDEKLARASJON, HOLDBARHET),

    "huskPluss" to listOf(HUKOMMELSE, HUSKETEKNIKK, REGNESTRATEGIER),
    "huskMinus" to listOf(HUKOMMELSE, HUSKETEKNIKK, REGNESTRATEGIER),
    "huskDobbelt" to listOf(HUKOMMELSE, HUSKETEKNIKK, REGNESTRATEGIER),
    "huskTilHundre" to listOf(HUKOMMELSE, HUSKETEKNIKK, REGNESTRATEGIER),
    "huskSum" to listOf(HUKOMMELSE, HUSKETEKNIKK, REGNESTRATEGIER),
    "huskToSteg" to listOf(HUKOMMELSE, HUSKETEKNIKK, REGNESTRATEGIER),

    "bokstavEtter" to listOf(NORSK_ALFABET),
    "bokstavFoer" to listOf(NORSK_ALFABET),
    "bokstavFlereFram" to listOf(NORSK_ALFABET),
    "sorterTreOrd" to listOf(NORSK_ALFABET),
    "bokstavFlereTilbake" to listOf(NORSK_ALFABET),
    "sorterMedNorskeBokstaver" to listOf(NORSK_ALFABET),

    "regelEnkel" to listOf(Regelverk.TRAFIKKREGLENE.kilde, Regelverk.VEGTRAFIKKLOVEN.kilde, TRAFIKKREGLER),
    "skiltBetydning" to listOf(Regelverk.SKILTFORSKRIFTEN.kilde, TRAFIKKSKILT),
    "vikepliktTo" to listOf(Regelverk.TRAFIKKREGLENE.kilde, VIKEPLIKT),
    "regelVidere" to listOf(Regelverk.TRAFIKKREGLENE.kilde, TRAFIKKREGLER),
    "skiltGruppe" to listOf(Regelverk.SKILTFORSKRIFTEN.kilde, TRAFIKKSKILT),
    "vikepliktAndre" to listOf(Regelverk.TRAFIKKREGLENE.kilde, VIKEPLIKT),
    "regelForbi" to listOf(Regelverk.TRAFIKKREGLENE.kilde, TRAFIKKREGLER),
    "skiltRegel" to listOf(Regelverk.SKILTFORSKRIFTEN.kilde, Regelverk.TRAFIKKREGLENE.kilde, TRAFIKKSKILT),
    "vikepliktTre" to listOf(Regelverk.TRAFIKKREGLENE.kilde, VIKEPLIKT),
)

val Oppgavetype.kilder: List<Kilde> get() = PER_TYPE.getValue(id)

/** Oppslaget på ordet eller paragrafen først, og så sidene om metoden eller regelen. Forsiden til ordboka eller hele regelverket trengs bare uten et oppslag. */
val Oppgave.kilder: List<Kilde>
    get() = listOfNotNull(oppslag) + oppgavetype.kilder.filter { oppslag == null || !oppslag.adresse.startsWith(it.adresse) && it !in REGELVERKENE }

val sudokukilder: List<Kilde> = listOf(
    matematikkOrg("Sudoku: Tips og strategier", "sudoku/tips_0.html"),
    matematikkOrg("Kolonne-, rad- og rektangelmetoden", "student/sudoku/tips_3.html"),
)

private val UNG_NO = Kilde("ung.no: Styrketrening hjemme", "https://www.ung.no/Trening-og-idrett/3695_Styrketrening_du_kan_gj%C3%B8re_hjemme.html")

val Ovelsestype.kilder: List<Kilde>
    get() = when (this) {
        Ovelsestype.KNEBOY -> listOf(
            UNG_NO,
            Kilde("Bergen kommune: Gode styrkeøvelser du kan gjøre hjemme", "https://www.bergen.kommune.no/hvaskjer/tema/senior/bedre-helse/gode-styrkeovelser-du-kan-gjore-hjemme"),
        )
        Ovelsestype.ARMHEVINGER -> listOf(
            ARMHEVINGER,
            UNG_NO,
        )
        Ovelsestype.TAAHEV -> listOf(Kilde("Helsenorge: Øvelser for å forebygge fall", "https://www.helsenorge.no/globalassets/dokumenter/ntnu_fallforebygging_1_2016-ny.pdf"))
        Ovelsestype.UTFALL -> listOf(Kilde("NHI: Utfall, korte steg", "https://nhi.no/trening/treningsovelser/hoftesete/utfall-korte-steg"))
        Ovelsestype.ETT_BEIN -> listOf(Kilde("NHI: Balansetrening", "https://nhi.no/trening/aktivitet-og-helse/ulike-typer-trening/balansetrening/balanseovelser"))
    }

/** Ordene er kontrollert mot disse. Lisensen til Norsk ordbank krever at vi nevner den. */
private val ordlister = listOf(
    Kilde("Språkbanken: Norsk ordbank – bokmål. Lisens: CC BY", "https://www.nb.no/sprakbanken/ressurskatalog/oai-nb-no-sbr-110/"),
    Kilde("Språkbanken: NB Uttale. Lisens: CC0", "https://www.nb.no/sprakbanken/ressurskatalog/oai-nb-no-sbr-79/"),
)

/** Kildene til én del av appen. [merknad] er noe man bør vite før man stoler på dem. */
data class Kildegruppe(val navn: String, val kilder: List<Kilde>, val merknad: String? = null)

/** Regler og matvarer endrer seg. Det gjør ikke gangetabellen. */
val Kategori.kildemerknad: String?
    get() = when (this) {
        Kategori.TRAFIKK -> "Vi sjekket reglene på Lovdata $REGLER_SJEKKET. De kan være endret siden da. Appen er repetisjon, og ikke føreropplæring."
        Kategori.KOSTHOLD -> "Dette forklarer maten, og sier ikke hva du bør spise. $MATVARETABELLEN_MERKNAD"
        else -> null
    }

/** Alle kildene i appen, hver av dem én gang i gruppa. */
val kildeliste: List<Kildegruppe> =
    Kategori.entries.map { kategori -> Kildegruppe(kategori.navn, Oppgavetype.alle.filter { it.kategori == kategori }.flatMap { it.kilder }.distinct(), kategori.kildemerknad) } +
        Kildegruppe("Sudoku", sudokukilder) +
        Kildegruppe("Bevegelse", Ovelsestype.entries.flatMap { it.kilder }.distinct()) +
        Kildegruppe("Ordlister vi har kontrollert ordene mot", ordlister)

/** Lisensen til Kotlin og Compose krever at teksten følger med. Den ligger i app/src/main/assets. */
val LISENSER = Kildegruppe(
    "Lisenser",
    listOf(
        Kilde("Topplue: PolyForm Noncommercial License 1.0.0", "https://polyformproject.org/licenses/noncommercial/1.0.0"),
        Kilde("Kotlin og Jetpack Compose: Apache License, Version 2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    ),
    "Appen er gratis. Du kan bruke, endre og dele den, men ikke tjene penger på den. Den er laget med Kotlin og Jetpack Compose, som har sin egen lisens.",
)

/** Det appen lover om personvern. PersonvernTest sjekker at det stemmer. */
val PERSONVERN = listOf(
    "Appen samler ikke inn noe om deg. Den har verken konto, reklame eller sporing.",
    "Appen bruker internett til én ting: å spørre GitHub om det finnes en ny versjon. Det skjer én gang om dagen, og når du åpner denne siden. GitHub ser IP-adressen din, slik alle nettsteder gjør, men appen sender ikke med noe om deg, telefonen eller svarene dine.",
    "Svarene, merkene og valgene dine lagres bare på telefonen, og blir borte hvis du avinstallerer appen. Under Statistikk kan du lagre fremgangen i en fil. Den havner der du selv velger, og i den står det ingenting om hvem du er.",
    "Trykker du på en kilde, åpnes nettsiden i nettleseren. Da gjelder personvernreglene til den siden.",
    "Vi vet altså ingenting om deg. Ikke engang om du liker brøk.",
)

/** Det vi har bestemt selv, og som kildene derfor ikke sier noe om. */
val EGNE_VALG = listOf(
    "Oppgavene, setningene og forklaringene. Vi har skrevet dem selv, etter reglene og metodene i kildene.",
    "De tre hintene, og hvor mye hvert av dem viser.",
    "Hva som er nivå 1, 2 og 3, og når appen foreslår et nytt nivå.",
    "Når en oppgave du har bommet på, kommer tilbake.",
    "Tallrekkene med to regler på skift.",
    "Hvor mange ganger du gjør hver øvelse.",
    "Hvilke muskler vi har tatt med, og tegningen av kroppen. Den er forenklet.",
    "Tegningene av skilt og kryss. Skiltene er tegnet etter bildene i skiltforskriften, men små detaljer kan være annerledes.",
)
