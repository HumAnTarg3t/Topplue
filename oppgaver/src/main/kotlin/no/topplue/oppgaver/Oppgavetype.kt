package no.topplue.oppgaver

/** En type oppgave. Hver type hører til én kategori og ett nivå. [id] lagres i historikken og må aldri endres. */
data class Oppgavetype(val id: String, val kategori: Kategori, val nivaa: Nivaa, val navn: String) {
    /** Står typene i samme rekkefølge som i [Kategori.lagere], er plassen den samme. */
    internal val lager: Oppgavelager get() = kategori.lagere(nivaa)[typer(kategori, nivaa).indexOf(this)]

    companion object {
        val alle: List<Oppgavetype> = typer(
            Kategori.MATTE,
            listOf(
                "negativeTall" to "Negative tall",
                "regnerekkefolge" to "Regnerekkefølge",
                "prosentAvTall" to "Prosent av et tall",
                "brokLikNevner" to "Brøk med lik nevner",
                "plussSkriftlig" to "Pluss på ark",
                "minusSkriftlig" to "Minus på ark",
            ),
            listOf(
                "brokUlikNevner" to "Brøk med ulike nevnere",
                "brokGange" to "Gange med brøk",
                "brokDele" to "Dele med brøk",
                "primtall" to "Primtall",
                "potens" to "Potenser",
                "kvadratrot" to "Kvadratrot",
                "likningEnSide" to "Likninger med x på én side",
                "avslag" to "Avslag i prosent",
                "gangeSkriftlig" to "Gange på ark",
            ),
            listOf(
                "likningBeggeSider" to "Likninger med x på begge sider",
                "likningMedBrok" to "Likninger med brøk",
                "ulikhet" to "Ulikheter",
                "potensregel" to "Regler for potenser",
                "gammelPris" to "Prisen før avslaget",
                "deleSkriftlig" to "Deling på ark",
            ),
        ) + typer(
            Kategori.HODEREGNING,
            listOf("plussTil100" to "Pluss til 100", "minusTil100" to "Minus til 100", "gangetabellen" to "Gangetabellen"),
            listOf(
                "plussTresifret" to "Pluss med tresifrede tall",
                "minusTresifret" to "Minus med tresifrede tall",
                "gangeTosifret" to "Gange med tosifrede tall",
                "deling" to "Deling i hodet",
                "overslag" to "Overslag",
            ),
            listOf(
                "plussDesimaltall" to "Pluss med desimaltall",
                "minusDesimaltall" to "Minus med desimaltall",
                "gangeNaerHundre" to "Gange med tall nær 100",
                "delAvTall" to "Del av et tall",
                "overslagDesimaltall" to "Overslag med desimaltall og priser",
            ),
        ) + typer(
            Kategori.TALLREKKER,
            listOf("fastHoppOpp" to "Like store hopp oppover", "fastHoppNed" to "Like store hopp nedover"),
            listOf("voksendeHopp" to "Hopp som vokser", "dobling" to "Tall som dobles"),
            listOf("kvadrattall" to "Kvadrattall", "toRegler" to "To regler på skift"),
        ) + typer(
            Kategori.FUNKSJONER,
            listOf("koordinater" to "Koordinater", "funksjonsverdi" to "Sette inn for x", "leseGraf" to "Lese av en graf"),
            listOf("leddeneIFormelen" to "Stigningstall og konstantledd", "stigningIGraf" to "Stigningstall i en graf", "finnXIFunksjon" to "Finne x", "formelFraTekst" to "Fra tekst til formel"),
            listOf("stigningToPunkter" to "Stigningstall fra to punkter", "nullpunkt" to "Nullpunkt", "skjaeringspunkt" to "Skjæringspunkt", "grafTilFormel" to "Fra graf til formel"),
        ) + typer(
            Kategori.MAAL,
            listOf("lengde" to "Gjøre om lengder", "masseOgVolum" to "Gjøre om gram og liter", "klokka" to "Klokke med visere", "timerOgMinutter" to "Timer og minutter"),
            listOf("lengdeMedKomma" to "Lengder med komma", "masseOgVolumMedKomma" to "Gram og liter med komma", "digitalklokke" to "Digital klokke med ord", "viserTilDigital" to "Fra visere til digital", "digitalTilViser" to "Fra digital til visere", "tidFram" to "Regne fram i tid"),
            listOf("toEnheter" to "To enheter i samme tall", "timerMedKomma" to "Timer med komma", "tidMellom" to "Tiden mellom to klokkeslett"),
        ) + typer(
            Kategori.NORSK,
            listOf("stavelser" to "Stavelser", "enkelEllerDobbel" to "Enkel eller dobbel konsonant"),
            listOf("ettEllerToOrd" to "Ett ord eller to", "kjEllerSj" to "Kj, sj og skj", "etEllerEn" to "Et eller en", "forEllerFaar" to "For eller får"),
            listOf("ogEllerAa" to "Og eller å", "toBetydninger" to "Uttrykk med to betydninger", "nyeOrd" to "Nye ord og slang"),
        ) + typer(
            Kategori.ORDLOGIKK,
            listOf("passerIkke" to "Ordet som ikke passer inn", "fellesNavn" to "Ett ord for alle"),
            listOf("motsattOrd" to "Motsatte ord", "nestenSamme" to "Nesten samme betydning"),
            listOf("ordpar" to "Ordpar", "beggePlasser" to "Ord på to plasser"),
        ) + typer(
            Kategori.ENGELSK,
            listOf("oversettTilEngelsk" to "Oversette til engelsk", "oversettTilNorsk" to "Oversette til norsk"),
            listOf("engelskStaving" to "Stave engelske ord", "engelskFlertall" to "Engelsk flertall", "aEllerAn" to "A eller an"),
            listOf("engelskUregelrett" to "Uregelrett flertall på engelsk", "engelskFortid" to "Engelske verb i fortid", "falskeVenner" to "Engelske ord som lurer oss"),
        ) + typer(
            Kategori.MAANEDER,
            listOf("rettEtter" to "Måneden rett etter", "rettFoer" to "Måneden rett før"),
            listOf("framoverSammeAar" to "Flere måneder fram"),
            listOf("bakover" to "Flere måneder tilbake", "framoverForbiNyttaar" to "Fram til neste år"),
        ) + typer(
            Kategori.KALENDER,
            listOf("dagerIMaaned" to "Dager i måneden", "datoMedTall" to "Datoer med tall", "kalenderblad" to "Lese kalenderen", "rodeDager" to "Røde dager", "fridager" to "Fridager"),
            listOf("ukerOgDager" to "Uker og dager", "datoFram" to "Datoen noen dager fram", "skuddaar" to "Skuddår", "ukedagIMaaned" to "Ukedagen senere i måneden", "ukenummer" to "Ukenummer", "rodeDagerFlytter" to "Røde dager som flytter seg", "inneklemt" to "Inneklemte dager og arbeidsdager"),
            listOf("dagerMellom" to "Dager mellom to datoer", "ukeEn" to "Når uke 1 begynner", "ukedagNesteAar" to "Ukedagen neste år", "skuddaarHundre" to "Skuddår og hundreår", "fraPaasken" to "Fra påske til pinse"),
        ) + typer(
            Kategori.ALFABET,
            listOf("bokstavEtter" to "Bokstaven rett etter", "bokstavFoer" to "Bokstaven rett før"),
            listOf("bokstavFlereFram" to "Flere bokstaver fram", "sorterTreOrd" to "Sortere tre ord"),
            listOf("bokstavFlereTilbake" to "Flere bokstaver tilbake", "sorterMedNorskeBokstaver" to "Sortere med æ, ø og å"),
        ) + typer(
            Kategori.MUSKLER,
            listOf("muskelNavn" to "Navn på muskler", "muskelSted" to "Hvor musklene sitter"),
            listOf("muskelJobb" to "Hva musklene gjør", "muskelMakker" to "Muskler som jobber i par"),
            listOf("muskelIBruk" to "Muskler i hverdagen", "muskelFakta" to "Hvordan muskler virker"),
        ) + typer(
            Kategori.KOSTHOLD,
            listOf("naeringHva" to "Hva maten er laget av", "matMedMest" to "Mat med mye protein, fett eller fiber"),
            listOf("naeringJobb" to "Vitaminer og mineraler", "naeringMer" to "Mer om fett, protein og fiber"),
            listOf("naeringstabell" to "Regne med næringsinnhold", "matmerking" to "Datoer, merker og ingredienser"),
        ) + typer(
            Kategori.HUKOMMELSE,
            listOf("huskPluss" to "Huske et tall og legge til", "huskMinus" to "Huske et tall og trekke fra"),
            listOf("huskDobbelt" to "Huske et tall og doble det", "huskTilHundre" to "Huske et tall og fylle opp til hundre"),
            listOf("huskSum" to "Huske to tall og legge sammen", "huskToSteg" to "Huske et tall og regne i to steg"),
        ) + typer(
            Kategori.TRAFIKK,
            listOf("regelEnkel" to "De viktigste reglene", "skiltBetydning" to "Vanlige skilt", "vikepliktTo" to "Vikeplikt med to biler"),
            listOf("regelVidere" to "Parkering, buss og utkjørsler", "skiltGruppe" to "Skiltgrupper", "vikepliktAndre" to "Vikeplikt for gående, syklende og buss"),
            listOf("regelForbi" to "Forbikjøring, lys og kjørefelt", "skiltRegel" to "Skilt og regel sammen", "vikepliktTre" to "Kryss med tre kjøretøy"),
        )

        private val etterId = alle.associateBy { it.id }
        private val etterPlass = alle.groupBy { it.kategori to it.nivaa }

        fun med(id: String): Oppgavetype? = etterId[id]

        fun typer(kategori: Kategori, nivaa: Nivaa): List<Oppgavetype> = etterPlass.getValue(kategori to nivaa)

        private fun typer(kategori: Kategori, vararg perNivaa: List<Pair<String, String>>) =
            Nivaa.entries.zip(perNivaa).flatMap { (nivaa, typer) -> typer.map { (id, navn) -> Oppgavetype(id, kategori, nivaa, navn) } }
    }
}

val Oppgave.oppgavetype: Oppgavetype get() = checkNotNull(Oppgavetype.med(type)) { "Ukjent type: $type" }
