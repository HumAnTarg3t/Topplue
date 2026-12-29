package no.topplue.oppgaver

import kotlin.random.Random

/**
 * Hvor mange ulike oppgaver det finnes av hver type med en liste så kort at man kan bli ferdig med den.
 * Resten lager appen med så mange ulike tall og ord at det ikke gir mening å telle ned. Testen teller på nytt.
 */
private val ANTALL_ULIKE = mapOf(
    "prosentAvTall" to 121, "primtall" to 54, "potens" to 196, "kvadratrot" to 13, "potensregel" to 144,
    "gangetabellen" to 49, "deling" to 119, "gangeNaerHundre" to 90, "delAvTall" to 98,
    "dobling" to 24, "kvadrattall" to 9,
    "lengde" to 146, "masseOgVolum" to 150, "klokka" to 144, "timerOgMinutter" to 97, "viserTilDigital" to 144, "timerMedKomma" to 88,
    "stavelser" to 80, "enkelEllerDobbel" to 40, "ettEllerToOrd" to 43, "kjEllerSj" to 32, "etEllerEn" to 40, "forEllerFaar" to 44, "ogEllerAa" to 40, "toBetydninger" to 28, "nyeOrd" to 31,
    "oversettTilEngelsk" to 81, "oversettTilNorsk" to 81, "engelskStaving" to 40, "engelskFlertall" to 52, "aEllerAn" to 30,
    "engelskUregelrett" to 22, "engelskFortid" to 38, "falskeVenner" to 26,
    "rettEtter" to 12, "rettFoer" to 12, "framoverSammeAar" to 34, "bakover" to 60, "framoverForbiNyttaar" to 27,
    "leseGraf" to 172, "stigningIGraf" to 36, "nullpunkt" to 192, "grafTilFormel" to 26,
    "passerIkke" to 60, "motsattOrd" to 112, "nestenSamme" to 112, "beggePlasser" to 32,
    "dagerIMaaned" to 13, "ukerOgDager" to 108, "skuddaar" to 24, "ukeEn" to 99, "skuddaarHundre" to 17, "rodeDager" to 27, "fridager" to 21, "rodeDagerFlytter" to 33, "fraPaasken" to 36,
    "bokstavEtter" to 28, "bokstavFoer" to 28, "bokstavFlereFram" to 102, "bokstavFlereTilbake" to 102, "sorterMedNorskeBokstaver" to 85,
    "muskelNavn" to 11, "muskelSted" to 16, "muskelJobb" to 22, "muskelMakker" to 20, "muskelIBruk" to 18, "muskelFakta" to 15,
    "naeringHva" to 16, "matMedMest" to 46, "naeringJobb" to 15, "naeringMer" to 13, "matmerking" to 18,
    "regelEnkel" to 13, "skiltBetydning" to 23, "vikepliktTo" to 89, "regelVidere" to 16, "skiltGruppe" to 46, "vikepliktAndre" to 127, "regelForbi" to 16, "vikepliktTre" to 150,
)

/** Null når det er så mange at appen ikke teller ned. */
val Oppgavetype.antallUlike: Int? get() = ANTALL_ULIKE[id]

/**
 * Det historikken husker oppgaven på. Må regnes ut likt i alle utgaver av appen, og `hashCode` for tekst er lik på alle telefoner.
 * Endrer vi teksten i en oppgave, regnes den som en ny.
 */
internal val Oppgave.kjennemerke: String get() = noekkel.hashCode().toUInt().toString(16)

/** Hvor mange ulike oppgaver av en type eleven har løst, med eller uten hjelp. [igjen] er null når appen ikke teller ned. */
data class Oppgavetelling(val type: Oppgavetype, val lost: Int) {
    val igjen: Int? get() = type.antallUlike?.minus(lost)
}

fun Historikk.telling(): List<Oppgavetelling> {
    val lost = losteOppgaver()
    // Er en oppgave tatt ut av appen etter at den ble løst, kan det være flere løste enn det finnes nå.
    return Oppgavetype.alle.map { type -> Oppgavetelling(type, minOf(lost[type].orEmpty().size, type.antallUlike ?: Int.MAX_VALUE)) }
}

/** Kjennemerkene til oppgavene eleven har løst. */
internal fun Historikk.losteOppgaver(): Map<Oppgavetype, Set<String>> =
    hendelser.filterIsInstance<Hendelse.Svar>().filter { it.utfall != Utfall.GALT && it.oppgave != null }.groupBy({ it.type }, { it.oppgave!! }).mapValues { it.value.toSet() }

/** Så mange ganger leter vi etter en oppgave eleven ikke har løst, før vi tar en gammel. */
private const val FORSOK = 300

/** Trekker en oppgave som ikke er i [brukt], og helst en som ikke er i [lost]. Legger den til i [brukt]. */
internal fun Oppgavetype.trekk(random: Random, brukt: MutableSet<String>, lost: Set<String>): Oppgave {
    var gammel: Oppgave? = null
    // Er alle løst, er det ingen vits i å lete.
    if (lost.size < (antallUlike ?: Int.MAX_VALUE)) for (nr in 1..FORSOK) {
        val oppgave = lager(random)
        if (oppgave.noekkel in brukt) continue
        if (oppgave.kjennemerke !in lost) return oppgave.also { brukt += it.noekkel }
        gammel = gammel ?: oppgave
    }
    return (gammel ?: generateSequence { lager(random) }.first { it.noekkel !in brukt }).also { brukt += it.noekkel }
}
