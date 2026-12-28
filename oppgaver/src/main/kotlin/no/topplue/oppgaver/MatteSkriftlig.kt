package no.topplue.oppgaver

import kotlin.random.Random

// Skriftlig regning med oppstilling etter kapittel 3 i docs/metodeguide.md.

internal val plasser = listOf("enere", "tiere", "hundrere", "tusenere", "titusenere")
internal val enPlass = listOf("ener", "tier", "hundrer", "tusener", "titusener")

internal fun antall(tall: Int, plass: Int) = "$tall ${if (tall == 1) enPlass[plass] else plasser[plass]}"

/** Sifrene fra høyre, slik at indeks 0 er enerne. */
internal fun Int.sifre(): List<Int> = toString().reversed().map { it.digitToInt() }

private fun List<Int>.tilTall(): Int = foldRight(0) { siffer, tall -> tall * 10 + siffer }

internal fun skriftlig(type: String, nivaa: Nivaa, sporsmal: String, svar: Int, losning: Losning, sjekk: Linje, feil: List<KjentFeil>, ark: Ruteark) =
    oppgave(type, nivaa, sporsmal, svar.norsk(), listOf(losning), sjekk, feil).copy(ark = ark)

/** Tallene under hverandre med regnetegn, strek og svar. */
private fun underHverandre(a: Int, tegn: Char, b: Int, svar: Int): List<String> {
    val bredde = maxOf(a, b, svar).toString().length + 1
    return listOf(" " + "$a".padStart(bredde), "$tegn" + "$b".padStart(bredde), "-".repeat(bredde + 1), "=" + "$svar".padStart(bredde))
}

internal fun plussSkriftlig(random: Random): Oppgave {
    val siffer = random.nextInt(3, 5)
    val omraade = if (siffer == 3) 125..979 else 1125..7979
    while (true) {
        val a = omraade.random(random)
        val b = omraade.random(random)
        val utenMente = a.sifre().zip(b.sifre()) { x, y -> (x + y) % 10 }.tilTall()
        val menter = a.sifre().zip(b.sifre()).dropLast(1).count { (x, y) -> x + y >= 10 }
        if (menter == 0 || a % 10 == 0 || b % 10 == 0 || a + b >= 10_000) continue
        val linjer = plussLinjer(a.sifre(), b.sifre())
        return skriftlig(
            "plussSkriftlig", Nivaa.EN, "$a + $b", a + b,
            Losning(
                "Still opp og start med enerne", "Hvor mange enere er det til sammen?",
                "${linjer.first().regning}. ${linjer.first().forklaring!!.substringAfter(": ")}",
                linjer + Linje("$a + $b = ${a + b}"),
                oppstilling = underHverandre(a, '+', b, a + b),
            ),
            Linje("${a + b} $MINUS $b = $a", "Sjekk med motsatt regneart."),
            listOf(
                feil(utenMente, "Det ser ut som du glemte det du hadde i mente."),
                feil("${a + b}".drop(1).toInt(), "Det mangler et siffer lengst til venstre i svaret."),
                feil(a + b - 10, "Det mangler én tier. Se om du glemte noe i mente."),
                feil(a + b - 100, "Det mangler én hundrer. Se om du glemte noe i mente."),
            ),
            plussark(a, b),
        )
    }
}

private fun plussLinjer(a: List<Int>, b: List<Int>): List<Linje> {
    var mente = 0
    return a.indices.map { i ->
        val sum = a[i] + b[i] + mente
        val regning = (if (mente > 0) "$mente + " else "") + "${a[i]} + ${b[i]} = $sum"
        val sist = i == a.lastIndex
        val skriv = if (sum >= 10 && !sist) "Vi skriver ${sum % 10} og har 1 i mente." else "Vi skriver $sum."
        val med = if (mente > 0) ", med 1 i mente" else ""
        mente = if (sum >= 10) 1 else 0
        Linje(regning, "${plasser[i].replaceFirstChar { it.uppercase() }}$med: $skriv")
    }
}

internal fun minusSkriftlig(random: Random): Oppgave {
    val siffer = random.nextInt(3, 5)
    val omraade = if (siffer == 3) 203..985 else 2003..9850
    while (true) {
        val a = omraade.random(random)
        val b = omraade.random(random) / 2
        if (b.toString().length != siffer || a - b < if (siffer == 3) 100 else 1000) continue
        val (sa, sb) = a.sifre() to b.sifre()
        if (sa.zip(sb).none { (x, y) -> x < y } || b % 10 == 0) continue
        val linjer = minusLinjer(sa, sb)
        return skriftlig(
            "minusSkriftlig", Nivaa.EN, "$a $MINUS $b", a - b,
            Losning(
                "Still opp og veksle", "Kan du trekke ${antall(sb[0], 0)} fra ${antall(sa[0], 0)}, eller må du veksle?",
                if (sa[0] < sb[0]) linjer.first().forklaring!!.substringAfter(": ") else "Enerne går: ${linjer.first().regning}. Må du veksle på noen av de andre plassene?",
                linjer + Linje("$a $MINUS $b = ${a - b}"),
                oppstilling = underHverandre(a, MINUS, b, a - b),
            ),
            Linje("${a - b} + $b = $a", "Sjekk med motsatt regneart."),
            listOf(
                feil(sa.zip(sb) { x, y -> kotlin.math.abs(x - y) }.tilTall(), "Det ser ut som du trakk det minste sifferet fra det største på hver plass. Når det øverste sifferet er minst, må vi veksle."),
                feil(sa.zip(sb) { x, y -> (x - y).mod(10) }.tilTall(), "Det ser ut som du vekslet, men glemte at det da ble én mindre på neste plass."),
            ),
            minusark(a, b),
        )
    }
}

/** Én plass i et minusstykke. [foer] er det som er igjen øverst når vi kommer hit, og [vekslinger] er det vi må veksle her. */
internal class Minusplass(val plass: Int, val oeverst: Int, val foer: Int, val nede: Int, val vekslinger: List<String>) {
    val oppe get() = if (vekslinger.isEmpty()) foer else foer + 10
    val svar get() = oppe - nede

    /** Sann når vi har vekslet bort noe herfra på en tidligere plass. */
    val vekslet get() = foer != oeverst

    val vekseltekst get() = if (vekslinger.size == 1) {
        "$foer $MINUS $nede går ikke, så vi veksler ${vekslinger.single()}."
    } else {
        "$foer $MINUS $nede går ikke, og det er ingen ${plasser[plass + 1]} å veksle. Vi veksler først ${vekslinger.joinToString(", så ")}."
    }
}

internal fun minusplasser(a: List<Int>, b: List<Int>): List<Minusplass> {
    val igjen = a.toMutableList()
    return a.indices.map { i ->
        val foer = igjen[i]
        if (foer >= b[i]) return@map Minusplass(i, a[i], foer, b[i], emptyList())
        val fra = (i + 1..a.lastIndex).first { igjen[it] > 0 }
        igjen[fra] -= 1
        for (k in i + 1 until fra) igjen[k] = 9
        Minusplass(i, a[i], foer, b[i], (fra downTo i + 1).map { "1 ${enPlass[it]} til 10 ${plasser[it - 1]}" })
    }
}

private fun minusLinjer(a: List<Int>, b: List<Int>): List<Linje> = minusplasser(a, b).map { p ->
    val tekst = listOfNotNull(
        "Etter vekslingen er det ${antall(p.foer, p.plass)} her.".takeIf { p.vekslet },
        if (p.vekslinger.isEmpty()) null else p.vekseltekst,
    )
    Linje("${p.oppe} $MINUS ${p.nede} = ${p.svar}", "${plasser[p.plass].replaceFirstChar { it.uppercase() }}: ${tekst.joinToString(" ").ifEmpty { "Vi skriver ${p.svar}." }}")
}

internal fun gangeSkriftlig(random: Random): Oppgave {
    val b = random.tall(23..89) { it % 10 > 1 }
    // Det største tallet skal stå til venstre.
    val a = random.tall(b + 1..289) { it % 10 != 0 }
    val enere = b % 10
    val tiere = b / 10
    val rad1 = enere * a
    val rad2 = tiere * a
    val svar = a * b
    val sporsmal = "$a · $b"
    val bredde = maxOf(sporsmal.length, "$svar".length + 2)
    val rundA = if (a < 100) (a + 5) / 10 * 10 else (a + 50) / 100 * 100
    val rundB = (b + 5) / 10 * 10
    return skriftlig(
        "gangeSkriftlig", Nivaa.TO, sporsmal, svar,
        Losning(
            "Gang med enerne og tierne hver for seg", "Hvordan kan du dele opp $b i tiere og enere?", "Gang med enerne først: $enere · $a = ${rad1.norsk()}.",
            listOf(
                Linje("$enere · $a = ${rad1.norsk()}", "Vi ganger med enerne først."),
                Linje("${10 * tiere} · $a = ${(10 * rad2).norsk()}", "$tiere tiere ganger $a er ${rad2.norsk()} tiere. Derfor står ${rad2.norsk()} én plass til venstre."),
                Linje("${rad1.norsk()} + ${(10 * rad2).norsk()} = ${svar.norsk()}", "Vi legger sammen de to radene."),
            ),
            oppstilling = listOf(
                sporsmal.padStart(bredde), "-".repeat(bredde), "$rad1".padStart(bredde), "$rad2".padStart(bredde - 1),
                "-".repeat(bredde), "=" + "$svar".padStart(bredde - 1),
            ),
        ),
        Linje("$rundA · $rundB = ${(rundA * rundB).norsk()}", "Sjekk med overslag: Svaret skal være i nærheten av dette."),
        listOf(
            feil(rad1 + rad2, "Det ser ut som du glemte å flytte den andre raden én plass til venstre. Vi ganger med $tiere tiere, ikke $tiere enere."),
            feil(rad1, "Du har ganget med enerne. Nå må du også gange med tierne."),
            feil(10 * rad2, "Du har ganget med tierne. Du må også ta med enerne."),
        ),
        gangeark(a, b),
    )
}
