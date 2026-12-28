package no.topplue.oppgaver

import kotlin.random.Random

// Deling med oppstilling etter «Dele» i kapittel 3 i docs/metodeguide.md.

internal fun deleSkriftlig(random: Random): Oppgave {
    while (true) {
        val deler = random.nextInt(3, 10)
        val svar = (124..989).random(random)
        val tall = svar * deler
        val steg = delesteg(tall, deler)
        // Uten rest underveis blir det ingenting å trekke ned sammen med.
        if ('0' in "$svar" || tall < 1000 || steg.dropLast(1).none { it.rest > 0 }) continue
        val foerste = steg.first()
        val utenRest = (listOf(foerste.kvotient) + "$tall".drop(foerste.slutt + 1).map { it.digitToInt() / deler }).fold(0) { t, s -> 10 * t + s }
        return skriftlig(
            "deleSkriftlig", Nivaa.TRE, "$tall : $deler", svar,
            Losning(
                "Del ett siffer om gangen", "Hvor mange ganger går $deler i ${foerste.tall}?",
                "$deler går ${foerste.kvotient} ganger i ${foerste.tall}. Hva blir resten?".replace(" 1 ganger", " 1 gang"),
                steg.mapIndexed { nr, s -> s.linje(deler, foerst = nr == 0) } + Linje("$tall : $deler = $svar", "Resten er 0, så delingen går opp."),
                oppstilling = deleoppstilling(tall, deler, svar, steg),
            ),
            Linje("$svar · $deler = $tall", "Sjekk med motsatt regneart."),
            listOf(
                feil(utenRest, "Det ser ut som du glemte å ta med resten når du trakk ned neste siffer."),
                feil(svar / 10, "Det mangler et siffer i svaret. Alle sifrene i $tall må trekkes ned."),
                feil(svar * 10, "Det er et siffer for mye i svaret. Når alle sifrene i $tall er trukket ned og resten er 0, er du ferdig."),
            ),
            deleark(tall, deler),
        )
    }
}

/** Ett steg i delingen: [tall] deles, og [slutt] er plassen til det siste sifferet vi har brukt. */
internal class Delesteg(val tall: Int, val kvotient: Int, val produkt: Int, val slutt: Int) {
    val rest get() = tall - produkt

    fun linje(deler: Int, foerst: Boolean): Linje {
        val ned = if (foerst) "" else "Vi trekker ned ${tall % 10} og får $tall. "
        val ganger = if (kvotient == 1) "1 gang" else "$kvotient ganger"
        return Linje("$kvotient · $deler = $produkt", "$ned$deler går $ganger i $tall. Resten er $tall $MINUS $produkt = $rest.")
    }
}

internal fun delesteg(tall: Int, deler: Int): List<Delesteg> {
    val steg = mutableListOf<Delesteg>()
    var naa = 0
    for ((i, siffer) in "$tall".withIndex()) {
        naa = naa * 10 + siffer.digitToInt()
        if (steg.isEmpty() && naa < deler) continue
        steg += Delesteg(naa, naa / deler, naa / deler * deler, i)
        naa %= deler
    }
    return steg
}

private fun deleoppstilling(tall: Int, deler: Int, svar: Int, steg: List<Delesteg>): List<String> = buildList {
    add("$tall : $deler = $svar")
    steg.forEachIndexed { nr, s ->
        // Resten står foran sifferet vi trekker ned, også når den er 0.
        val overst = if (nr == 0) "${s.tall}" else "${steg[nr - 1].rest}${s.tall % 10}"
        if (nr > 0) add(overst.padStart(s.slutt + 1))
        add("${s.produkt}".padStart(s.slutt + 1))
        add("-".repeat(overst.length).padStart(s.slutt + 1))
    }
    add("0".padStart(steg.last().slutt + 1))
}

/**
 * Rutearket for en deling. Rad 0 er regnestykket. Etter det har hvert steg i metodeguiden én rad
 * for produktet og én for resten, med neste siffer trukket ned ved siden av.
 */
internal fun deleark(tall: Int, deler: Int): Ruteark {
    require(deler in 2..9 && tall >= deler && tall % deler == 0) { "$tall : $deler kan ikke stilles opp" }
    val sifre = "$tall"
    val delerute = Rute(0, sifre.length + 1)
    // Arket har alltid plass til like mange sifre i svaret som i tallet, så størrelsen ikke røper noe.
    val svarruter = sifre.indices.map { Rute(0, sifre.length + 3 + it) }
    val faste = sifre.mapIndexed { i, c -> Rute(0, i) to c } +
        listOf(Rute(0, sifre.length) to ':', delerute to deler.digitToChar(), Rute(0, sifre.length + 2) to '=')

    val deling = delesteg(tall, deler)
    val steg = deling.flatMapIndexed { nr, s ->
        val neste = deling.getOrNull(nr + 1)?.let { sifre[it.slutt].digitToInt() }
        val tallruter = ((if (nr == 0) 0 else s.slutt - 1)..s.slutt).map { Rute(2 * nr, it) }
        val produktruter = ruterFramTil(2 * nr + 1, s.slutt, s.produkt)
        val restrute = Rute(2 * nr + 2, s.slutt)
        listOfNotNull(
            Steg(
                listOf(svarruter[nr]), s.kvotient,
                when {
                    nr > 0 -> ""
                    s.slutt == 0 -> "Vi starter med det første sifferet. "
                    else -> "${sifre[0]} er mindre enn $deler, så vi tar med neste siffer. "
                } + "Hvor mange ganger går $deler i ${s.tall}?",
                "$deler-gangen er ${(1..9).joinToString { "${it * deler}" }}. Finn det største tallet som ikke er større enn ${s.tall}.",
                tallruter + delerute,
                finn = { skrevet -> svarsiffer(skrevet, svarruter, nr) },
            ) { s.kvotientfeil(it, deler) },
            Steg(
                produktruter, s.produkt,
                "Hva er ${s.kvotient} · $deler?",
                gangetips(s.kvotient, deler),
                listOf(svarruter[nr], delerute),
                finn = { skrevet -> tallFramTil(skrevet, produktruter[0].rad, sifre.indices, s.slutt) },
            ) { s.produktfeil(it, deler) },
            Steg(
                listOf(restrute), s.rest,
                "Hva er ${s.tall} $MINUS ${s.produkt}?",
                "Hvor langt er det fra ${s.produkt} til ${s.tall}?",
                tallruter + produktruter,
                finn = { skrevet ->
                    val ruter = tallFramTil(skrevet, restrute.rad, 0..s.slutt, s.slutt)
                    val lest = ruter.map { skrevet.getValue(it) }.joinToString("")
                    // Står neste siffer her og ikke på plassen sin, er raden bare skrevet litt for langt til venstre.
                    val forskjoevet = neste != null && restrute.copy(kolonne = s.slutt + 1) !in skrevet && (lest == "${s.rest}$neste" || s.rest == 0 && lest == "$neste")
                    if (forskjoevet) emptyList() else ruter
                },
            ) { s.restfeil(it) },
            neste?.let { siffer ->
                val brukt = sifre.take(s.slutt + 1)
                val nedrute = restrute.copy(kolonne = s.slutt + 1)
                Steg(
                    listOf(nedrute), siffer,
                    "Hva gjør du med neste siffer i $tall?",
                    "Du har brukt $brukt. Trekk ned sifferet som kommer rett etter, og skriv det ved siden av resten.",
                    listOf(restrute),
                    finn = { skrevet -> skrevet.keys.filter { it.rad == nedrute.rad && it.kolonne in nedrute.kolonne..sifre.lastIndex }.takeIf { it == listOf(nedrute) }.orEmpty() },
                ) { "Her skulle du trekke ned $siffer, som er neste siffer i $tall." }
            },
        )
    }
    val rader = 2 * sifre.length + 1
    val kolonner = 2 * sifre.length + 3
    val frie = (0 until rader).flatMap { rad -> (0 until kolonner).map { Rute(rad, it) } } - faste.map { it.first }.toSet()
    return Ruteark(
        stykke = "$tall : $deler",
        faste = faste.toMap(),
        rader = rader,
        kolonner = kolonner,
        navn = frie.associateWith { if (it.rad == 0) "Svaret, siffer ${svarruter.indexOf(it) + 1}" else "Rad ${it.rad}, rute ${it.kolonne + 1}" },
        svarruter = svarruter,
        start = svarruter.first(),
        motVenstre = false,
        veiledning = "Trykk på en rute for å skrive der.",
        steg = steg,
        strekrader = sifre.indices.map { 2 * it + 1 }.toSet(),
        strekkolonner = sifre.indices,
    )
}

private fun ruterFramTil(rad: Int, slutt: Int, tall: Int): List<Rute> = (slutt - "$tall".length + 1..slutt).map { Rute(rad, it) }

private fun List<Rute>.henger() = zipWithNext().all { (a, b) -> b.kolonne == a.kolonne + 1 }

/** Tallet eleven har skrevet i [rad], men bare når det henger sammen og slutter i kolonne [slutt]. */
private fun tallFramTil(skrevet: Map<Rute, String>, rad: Int, kolonner: IntRange, slutt: Int): List<Rute> =
    skrevet.keys.filter { it.rad == rad && it.kolonne in kolonner }.sortedBy { it.kolonne }
        .takeIf { it.lastOrNull()?.kolonne == slutt && it.henger() }.orEmpty()

/** Siffer nummer [nr] i svaret. Starter svaret med 0 eller har hull, vet vi ikke hvilket steg sifrene hører til. */
private fun svarsiffer(skrevet: Map<Rute, String>, svarruter: List<Rute>, nr: Int): List<Rute> {
    val brukt = svarruter.filter { it in skrevet }
    return if (brukt.isEmpty() || !brukt.henger() || skrevet[brukt[0]] == "0") emptyList() else listOfNotNull(brukt.getOrNull(nr))
}

private fun Delesteg.kvotientfeil(gitt: Int, deler: Int): String {
    val gang = "$gitt · $deler = ${gitt * deler}"
    return when {
        gitt > kvotient -> "$gitt er for mye. $gang, og det er mer enn $tall."
        gitt == 0 -> "0 er for lite. $deler går minst 1 gang i $tall."
        else -> "$gitt er for lite. $gang, og $tall $MINUS ${gitt * deler} = ${tall - gitt * deler}. Det er plass til $deler minst én gang til."
    }
}

private fun Delesteg.produktfeil(gitt: Int, deler: Int): String {
    val riktig = "$kvotient · $deler = $produkt"
    return when {
        gitt == kvotient + deler -> "Det ser ut som du la sammen $kvotient og $deler. Her skulle du gange: $riktig."
        gitt == tall -> "$tall er tallet du deler. Under det skulle du skrive $riktig."
        gitt > 0 && gitt % deler == 0 && gitt / deler < 10 -> "$gitt er ${gitt / deler} · $deler. Her skulle du regne ut $riktig."
        gitt > 0 && kvotient > 0 && gitt % kvotient == 0 && gitt / kvotient < 10 -> "$gitt er $kvotient · ${gitt / kvotient}. Her skulle du regne ut $riktig."
        else -> "$kvotient · $deler er $produkt, ikke $gitt."
    }
}

private fun Delesteg.restfeil(gitt: Int): String {
    val oppe = tall % 10
    val nede = produkt % 10
    return if (oppe < nede && gitt == nede - oppe) {
        "Det ser ut som du regnet $nede $MINUS $oppe. Men $oppe står øverst, og $oppe $MINUS $nede går ikke. Da må vi veksle 1 tier til 10 enere."
    } else {
        "$tall $MINUS $produkt er $rest, ikke $gitt. Du kan sjekke med pluss: $produkt + $rest = $tall."
    }
}
