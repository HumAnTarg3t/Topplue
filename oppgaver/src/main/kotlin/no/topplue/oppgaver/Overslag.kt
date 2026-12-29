package no.topplue.oppgaver

import kotlin.math.abs
import kotlin.random.Random

// Overslag etter kapittel 4 i docs/metodeguide.md.

private const val INSTRUKS = "Gjør et overslag. Hvilket tall er nærmest?"
private const val TILNAERMET = "Tegnet ≈ betyr «tilnærmet lik»."

/** Så mange ganger lenger unna må hvert galt svar være. Da holder det å runde av, og ingen trenger å regne nøyaktig. */
private const val TYDELIG = 3

internal fun overslag(random: Random): Oppgave = when (random.nextInt(4)) {
    0 -> tydelig { overslagPluss(random) }
    1 -> tydelig { overslagMinus(random) }
    2 -> tydelig { if (random.nextBoolean()) overslagGange(random) else overslagGangeTosifret(random) }
    else -> tydelig { overslagDeling(random) }
}

internal fun overslagDesimaltall(random: Random): Oppgave =
    if (random.nextBoolean()) tydelig { handletur(random) } else tydelig { gangeDesimaltall(random) }

/** Et overslag vi kanskje kan bruke. [noyaktig] er det riktige svaret, i hundredeler. */
private class Forslag(val svar: Int, val noyaktig: Int, val gale: List<KjentFeil>, val enhet: String = "", val lag: (List<KjentFeil>) -> Oppgave)

/** Prøver til de gale svarene er ulike og langt nok unna. */
private fun tydelig(forslag: () -> Forslag): Oppgave = generateSequence(forslag).firstNotNullOf { f ->
    fun avstand(svar: Int) = abs(100 * svar - f.noyaktig)
    fun tall(feil: KjentFeil) = lesTall(feil.svar.removeSuffix(f.enhet))!!.toInt()
    val gale = f.gale.distinctBy { it.svar }.filter { tall(it) > 0 && avstand(tall(it)) >= maxOf(TYDELIG * avstand(f.svar), 100) }
    if (gale.size < 3) null else f.lag(gale.take(3))
}

/** To av naboene til svaret. Svaret kan være både det minste, det midterste og det største, så man ikke kan gjette på det i midten. */
private fun naboer(random: Random): List<Int> = listOf(listOf(-1, 1), listOf(1, 2), listOf(-2, -1)).random(random)

private fun forMyeEllerLite(steg: Int) = "Det er for ${if (steg > 0) "mye" else "lite"}."

/** Et tall som er nesten [rundt]. */
private fun Random.naer(rundt: Int, avstand: IntRange) = rundt + avstand.random(this) * if (nextBoolean()) 1 else -1

private fun overslagPluss(random: Random): Forslag {
    val ra = 100 * random.nextInt(2, 8)
    val rb = 100 * random.nextInt(1, 6)
    return hundrere(random, random.naer(ra, 3..28), random.naer(rb, 3..28), ra, rb, pluss = true)
}

private fun overslagMinus(random: Random): Forslag {
    val rb = 100 * random.nextInt(1, 6)
    val ra = rb + 100 * random.nextInt(1, 5)
    return hundrere(random, random.naer(ra, 3..28), random.naer(rb, 3..28), ra, rb, pluss = false)
}

private fun hundrere(random: Random, a: Int, b: Int, ra: Int, rb: Int, pluss: Boolean): Forslag {
    val tegn = if (pluss) '+' else MINUS
    val svar = if (pluss) ra + rb else ra - rb
    val noyaktig = if (pluss) a + b else a - b
    val motsatt = if (pluss) feil(ra - rb, "Det ser ut som du trakk fra. Her skal tallene legges sammen.") else feil(ra + rb, "Det ser ut som du la sammen. Her skal du trekke fra.")
    val gale = naboer(random).map { feil(svar + 100 * it, "${forMyeEllerLite(it)} $a er nærmest $ra, og $b er nærmest $rb.") } +
        listOf(motsatt, feil(10 * svar, "Det er ti ganger for mye. $ra $tegn $rb = $svar."))
    return Forslag(svar, 100 * noyaktig, gale) { valgte ->
        flervalg(
            "overslag", Nivaa.TO, "$a $tegn $b", svar.norsk(), valgte,
            Losning(
                "Rund av til hele hundrere", "Hvilken hel hundrer er $a nærmest?",
                "$a er nærmest $ra. Rund av $b på samme måte, og ${if (pluss) "legg sammen" else "trekk fra"}.",
                listOf(
                    Linje("$a $tegn $b ≈ $ra $tegn $rb", "Vi runder av hvert tall til nærmeste hele hundrer. $TILNAERMET"),
                    Linje("$ra $tegn $rb = $svar"),
                ),
            ),
            random, Linje("$a $tegn $b = $noyaktig", "Dette er det nøyaktige svaret."), INSTRUKS,
        )
    }
}

private fun overslagGange(random: Random): Forslag {
    val f = random.nextInt(3, 10)
    val tier = 10 * random.nextInt(2, 10)
    val tall = random.naer(tier, 1..2)
    val svar = f * tier
    val gale = naboer(random).filter { tier + 10 * it > 0 }.map { feil(f * (tier + 10 * it), "${forMyeEllerLite(it)} $tall er nærmest $tier, og ikke ${tier + 10 * it}.") } +
        tiGangerFeil(random, "$f · $tier", svar)
    return Forslag(svar, 100 * f * tall, gale) { valgte ->
        gange("overslag", Nivaa.TO, "$f", "$tall", "$f", tier, svar, (f * tall).norsk(), "$tall er nærmest $tier. Hva blir $f · $tier?", valgte, random)
    }
}

private fun overslagGangeTosifret(random: Random): Forslag {
    val ra = 10 * random.nextInt(2, 7)
    val rb = 10 * random.nextInt(2, 10)
    val a = random.naer(ra, 1..2)
    val b = random.naer(rb, 1..2)
    val svar = ra * rb
    val gale = naboer(random).filter { ra + 10 * it > 0 }.map { feil((ra + 10 * it) * rb, "${forMyeEllerLite(it)} $a er nærmest $ra, og ikke ${ra + 10 * it}.") } +
        tiGangerFeil(random, "$ra · $rb", svar)
    return Forslag(svar, 100 * a * b, gale) { valgte ->
        gange("overslag", Nivaa.TO, "$a", "$b", "$ra", rb, svar, (a * b).norsk(), "$a er nærmest $ra, og $b er nærmest $rb. Hva blir $ra · $rb?", valgte, random)
    }
}

private fun gangeDesimaltall(random: Random): Forslag {
    val hel = random.nextInt(2, 10)
    val tier = 10 * random.nextInt(2, 10)
    val a = random.naer(10 * hel, 1..2)
    val b = random.naer(tier, 1..2)
    val svar = hel * tier
    val desimaltall = tideler(a).norsk()
    val gale = naboer(random).filter { hel + it > 0 }.map { feil((hel + it) * tier, "${forMyeEllerLite(it)} $desimaltall er nærmest $hel, og ikke ${hel + it}.") } +
        tiGangerFeil(random, "$hel · $tier", svar)
    return Forslag(svar, 10 * a * b, gale) { valgte ->
        gange(
            "overslagDesimaltall", Nivaa.TRE, desimaltall, "$b", "$hel", tier, svar, tideler(a * b).norsk(),
            "$desimaltall er nesten $hel, og $b er nesten $tier. Hva blir $hel · $tier?", valgte, random,
        )
    }
}

/** Ti ganger for mye eller for lite. Begge er vanlige når man teller nuller. */
private fun tiGangerFeil(random: Random, stykke: String, svar: Int): List<KjentFeil> = listOf(
    feil(10 * svar, "Det er ti ganger for mye. $stykke = ${svar.norsk()}."),
    feil(svar / 10, "Det er ti ganger for lite. $stykke = ${svar.norsk()}."),
).shuffled(random)

/** [a] · [b], rundet av til [ra] · [rb]. */
private fun gange(type: String, nivaa: Nivaa, a: String, b: String, ra: String, rb: Int, svar: Int, noyaktig: String, hint2: String, gale: List<KjentFeil>, random: Random) = flervalg(
    type, nivaa, "$a · $b", svar.norsk(), gale,
    Losning(
        "Rund av til tall som er lette å gange", if (a == ra) "Hvilken hel tier er $b nærmest?" else "Hvilke runde tall er nesten like store som $a og $b?", hint2,
        listOf(Linje("$a · $b ≈ $ra · $rb", "Vi runder av, så stykket blir lett å regne ut. $TILNAERMET"), Linje("$ra · $rb = ${svar.norsk()}")),
    ),
    random, Linje("$a · $b = $noyaktig", "Dette er det nøyaktige svaret."), INSTRUKS,
)

private fun overslagDeling(random: Random): Forslag {
    val f = random.nextInt(3, 10)
    val k = random.nextInt(2, 10)
    val svar = 10 * k
    val rundt = f * svar
    val tall = random.naer(rundt, 1..minOf(f - 1, 4))
    val gale = naboer(random).filter { svar + 10 * it > 0 }.map {
        val nabo = svar + 10 * it
        feil(nabo, "${forMyeEllerLite(it)} $f · $nabo = ${f * nabo}, og det er langt fra $tall.")
    } + listOf(
        feil(10 * svar, "Det er ti ganger for mye. $f · $svar = $rundt, og det er nesten $tall."),
        feil(k, "Det er ti ganger for lite. $f · $k = ${f * k}, men $f · $svar = $rundt."),
    ).shuffled(random)
    // Avrundet nedover til hele hundredeler. Det er nøyaktig nok til å se hva som er nærmest.
    return Forslag(svar, 100 * tall / f, gale) { valgte ->
        flervalg(
            "overslag", Nivaa.TO, "$tall : $f", "$svar", valgte,
            Losning(
                "Rund av til et tall som er lett å dele", "Hvilket tall nær $tall er lett å dele på $f?", "${f * k} : $f = $k. Hva blir da $rundt : $f?",
                listOf(
                    Linje("$tall : $f ≈ $rundt : $f", "$rundt er ti ganger så mye som ${f * k}, og ${f * k} er i $f-gangen. $TILNAERMET"),
                    Linje("$rundt : $f = $svar"),
                ),
            ),
            random, Linje("$f · $svar = $rundt", "Sjekk: $rundt er nesten $tall."), INSTRUKS,
        )
    }
}

/** Varer med en rund pris i kroner. Prisen i oppgaven er litt over eller under. */
private val butikk = listOf("boller" to 20, "poser chips" to 30, "brød" to 40, "pizzaer" to 60, "pakker kaffe" to 80, "sjokolader" to 30, "poser epler" to 40, "håndkler" to 90, "plakater" to 70)

/** Fra den runde prisen til den på lappen, i øre. */
private val fraRund = listOf(-210, -150, -110, -50, -10, 50, 90, 150)

private fun kroner(oere: Int) = "${oere / 100},${"${oere % 100}".padStart(2, '0')} kr"

private fun handletur(random: Random): Forslag {
    val (vare1, vare2) = butikk.shuffled(random)
    val (navn1, r1) = vare1
    val (navn2, r2) = vare2
    val n1 = random.nextInt(2, 6)
    val n2 = random.nextInt(2, 6)
    val p1 = 100 * r1 + fraRund.random(random)
    val p2 = 100 * r2 + fraRund.random(random)
    val svar = n1 * r1 + n2 * r2
    val dyrest = maxOf(r1, r2)
    fun kr(tall: Int, forklaring: String) = KjentFeil("${tall.norsk()} kr", forklaring)
    val gale = listOf(
        kr(n1 * r1, "Det er bare prisen på $n1 $navn1. Du skal kjøpe $n2 $navn2 også."),
        kr(n2 * r2, "Det er bare prisen på $n2 $navn2. Du skal kjøpe $n1 $navn1 også."),
        kr(r1 + r2, "Det er prisen for én av hver. Du skal kjøpe $n1 $navn1 og $n2 $navn2."),
        kr((n1 + n2) * dyrest, "Da må alle ${n1 + n2} varene koste $dyrest kr. Den ene varen er billigere."),
        kr((n1 + n2) * (r1 + r2), "Det er for mye. Gang hver pris med antallet av den varen, ikke med antallet av alle varene."),
    ).shuffled(random)
    return Forslag(svar, n1 * p1 + n2 * p2, gale, " kr") { valgte ->
        flervalg(
            "overslagDesimaltall", Nivaa.TRE, "Du kjøper $n1 $navn1 til ${kroner(p1)} og $n2 $navn2 til ${kroner(p2)}. Omtrent hvor mye koster det?", "${svar.norsk()} kr", valgte,
            Losning(
                "Regn med runde priser", "Hvilke runde priser er nesten det samme?", "Regn med $r1 kr i stedet for ${kroner(p1)}, og $r2 kr i stedet for ${kroner(p2)}.",
                listOf(
                    Linje("$n1 · $r1 kr = ${n1 * r1} kr", "${kroner(p1)} er nesten $r1 kr."),
                    Linje("$n2 · $r2 kr = ${n2 * r2} kr", "${kroner(p2)} er nesten $r2 kr."),
                    Linje("${n1 * r1} kr + ${n2 * r2} kr = $svar kr", "Til slutt legger vi sammen."),
                ),
            ),
            random, Linje("$n1 · ${kroner(p1)} + $n2 · ${kroner(p2)} = ${kroner(n1 * p1 + n2 * p2)}", "Så mye koster det helt nøyaktig."), INSTRUKS,
        )
    }
}
