package no.topplue.oppgaver

/**
 * Ett av de tre hintene til et steg. Skjermen uthever [omraade], merker tallene som er [grunner],
 * setter [kryss] i rutene som er utelukket, og peker på [rute].
 */
data class Sudokuhint(
    val tekst: String,
    val omraade: Set<Int> = emptySet(),
    val grunner: Set<Int> = emptySet(),
    val kryss: Set<Int> = emptySet(),
    val rute: Int? = null,
)

/** Det neste tallet det går an å finne uten å gjette, og hintene som leder dit. */
internal data class Sudokusteg(val rute: Int, val tall: Int, val hint: List<Sudokuhint>)

/** De tre hintene til det enkleste neste steget. Alle tallene på brettet må være riktige. */
internal fun nesteSteg(storrelse: Sudokustorrelse, tall: List<Int>): Sudokusteg? {
    val tomme = tall.indices.filter { tall[it] == 0 }
    if (tomme.isEmpty()) return null
    storrelse.omraader.firstOrNull { o -> o.ruter.count { tall[it] == 0 } == 1 }?.let { return sisteRute(storrelse, tall, it) }
    return storrelse.omraader.flatMap { enestePlasser(storrelse, tall, it) }.minByOrNull { it.first }?.second
        ?: tomme.firstNotNullOfOrNull { enesteTall(storrelse, tall, it) }
}

/** Tallene som ikke står i raden, kolonnen eller boksen fra før. */
internal fun mulige(storrelse: Sudokustorrelse, tall: List<Int>, rute: Int): Set<Int> =
    (1..storrelse.side).toSet() - storrelse.omraaderFor[rute].flatMap { it.ruter }.map { tall[it] }.toSet()

private fun sisteRute(storrelse: Sudokustorrelse, tall: List<Int>, omraade: Omraade): Sudokusteg {
    val rute = omraade.ruter.first { tall[it] == 0 }
    val finnes = omraade.ruter.map { tall[it] }.filter { it > 0 }.sorted()
    val svar = (1..storrelse.side).first { it !in finnes }
    val alle = omraade.ruter.toSet()
    return Sudokusteg(
        rute, svar,
        listOf(
            Sudokuhint("${storForbokstav(omraade.navn)} har bare én tom rute. Hvilket tall mangler?", alle),
            Sudokuhint("${storForbokstav(omraade.navn)} har ${ramseOpp(finnes)} fra før. Tell deg fram til tallet som mangler.", alle, grunner = alle - rute),
            Sudokuhint("Tallet som mangler, er $svar. Skriv $svar i ${storrelse.plass(rute)}.", alle, rute = rute),
        ),
    )
}

/** Tall som bare har én mulig plass i området, sammen med antall grunner. Færre grunner er lettere å se. */
private fun enestePlasser(storrelse: Sudokustorrelse, tall: List<Int>, omraade: Omraade): List<Pair<Int, Sudokusteg>> {
    val tomme = omraade.ruter.filter { tall[it] == 0 }
    val finnes = omraade.ruter.map { tall[it] }.toSet()
    return (1..storrelse.side).filter { it !in finnes }.mapNotNull { t ->
        val rute = tomme.singleOrNull { t in mulige(storrelse, tall, it) } ?: return@mapNotNull null
        val sperrer = sperrer(storrelse, tall, tomme - rute, t)
        val iOmraade = "i ${omraade.navn}"
        val grunner = sperrer.flatMap { o -> o.ruter.filter { tall[it] == t } }.toSet()
        val alle = omraade.ruter.toSet()
        sperrer.size to Sudokusteg(
            rute, t,
            listOf(
                Sudokuhint("Hvor kan $t stå $iOmraade?", alle),
                Sudokuhint("Kryss ut rutene der $t ikke kan stå. Tallet $t står allerede i ${ramseOpp(sperrer.map { it.navn })}.", alle, grunner),
                Sudokuhint("Da har $t bare én mulig plass $iOmraade. Skriv $t i ${storrelse.plass(rute)}.", alle, grunner, (tomme - rute).toSet(), rute),
            ),
        )
    }
}

/** Så få områder som mulig som til sammen hindrer tallet i å stå i [ruter]. */
private fun sperrer(storrelse: Sudokustorrelse, tall: List<Int>, ruter: List<Int>, t: Int): List<Omraade> {
    val medTallet = storrelse.omraader.filter { o -> o.ruter.any { tall[it] == t } }
    val igjen = ruter.toMutableSet()
    return buildList {
        while (igjen.isNotEmpty()) {
            val beste = medTallet.maxBy { o -> o.ruter.count { it in igjen } }
            add(beste)
            igjen -= beste.ruter.toSet()
        }
    }
}

private fun enesteTall(storrelse: Sudokustorrelse, tall: List<Int>, rute: Int): Sudokusteg? {
    val svar = mulige(storrelse, tall, rute).singleOrNull() ?: return null
    val sett = mutableSetOf<Int>()
    // Et område tas bare med hvis det stryker tall de andre ikke har strøket.
    val linjer = storrelse.omraaderFor[rute].sortedByDescending { o -> o.ruter.count { tall[it] > 0 } }.mapNotNull { o ->
        val tallene = o.ruter.map { tall[it] }.filter { it > 0 }.sorted()
        if (sett.addAll(tallene)) o to tallene else null
    }
    val grunner = linjer.flatMap { (o, _) -> o.ruter.filter { tall[it] > 0 } }.toSet()
    val plass = storrelse.plass(rute)
    return Sudokusteg(
        rute, svar,
        listOf(
            Sudokuhint("Hvilke tall kan stå i $plass?", rute = rute),
            Sudokuhint(
                "Stryk tallene som finnes fra før. " + linjer.joinToString(" ") { (o, t) -> "${storForbokstav(o.navn)} har ${ramseOpp(t)}." },
                grunner = grunner, rute = rute,
            ),
            Sudokuhint("Da er bare $svar igjen. Skriv $svar i $plass.", grunner = grunner, rute = rute),
        ),
    )
}

// Feil på brettet

/** Hintene når et av tallene eleven har skrevet, er galt. */
internal fun hintTilFeil(brett: Sudokubrett, tall: List<Int>, gale: Set<Int>): List<Sudokuhint> {
    val storrelse = brett.storrelse
    val (rute, like) = foersteFeil(storrelse, tall, gale)
    val t = tall[rute]
    val grunner = like?.ruter.orEmpty().filter { tall[it] == t }.toSet()
    val hvorfor = if (like != null) "Det står flere enn én $t i ${like.navn}." else UTEN_REGELBRUDD
    return listOf(
        Sudokuhint("Se på ${storrelse.plass(rute)} en gang til. Kan $t stå der?", rute = rute),
        Sudokuhint(hvorfor, like?.ruter.orEmpty().toSet(), grunner, rute = rute),
        Sudokuhint("Slett $t i ${storrelse.plass(rute)}, og finn ut hvilke andre tall som kan stå der.", rute = rute),
    )
}

private const val UTEN_REGELBRUDD = "Tallet bryter ingen regel ennå, men da går ikke resten av brettet opp."

/** Feilene som ble funnet da eleven trykket på «Sjekk svaret». */
internal fun forklarFeil(storrelse: Sudokustorrelse, tall: List<Int>, gale: Set<Int>): String {
    val (rute, like) = foersteFeil(storrelse, tall, gale)
    val t = tall[rute]
    val antall = if (gale.size == 1) "Ett tall er galt." else "${TALLORD.getOrNull(gale.size - 2) ?: gale.size} tall er gale."
    return if (like != null) {
        "$antall Det står flere enn én $t i ${like.navn}."
    } else {
        "$antall Se på $t i ${storrelse.plass(rute)}. $UTEN_REGELBRUDD"
    }
}

/** Den feilen som er lettest å se: helst et tall som står to ganger i samme område. */
private fun foersteFeil(storrelse: Sudokustorrelse, tall: List<Int>, gale: Set<Int>): Pair<Int, Omraade?> =
    gale.sorted().firstNotNullOfOrNull { rute ->
        storrelse.omraaderFor[rute].firstOrNull { o -> o.ruter.any { it != rute && tall[it] == tall[rute] } }?.let { rute to it }
    } ?: (gale.min() to null)

/** Tallene fra to til tolv, som vi skriver med bokstaver først i en setning. */
private val TALLORD = listOf("To", "Tre", "Fire", "Fem", "Seks", "Sju", "Åtte", "Ni", "Ti", "Elleve", "Tolv")
