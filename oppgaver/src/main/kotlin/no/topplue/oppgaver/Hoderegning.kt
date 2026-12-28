package no.topplue.oppgaver

import java.math.BigDecimal
import kotlin.math.abs
import kotlin.random.Random

/** Hoderegning etter kapittel 4 i docs/metodeguide.md. */
object Hoderegning {
    private val typer: Map<Nivaa, List<(Random) -> Oppgave>> = mapOf(
        Nivaa.EN to listOf(::plussTil100, ::minusTil100, ::gangetabellen),
        Nivaa.TO to listOf(::plussTresifret, ::minusTresifret, ::gangeTosifret, ::deling),
        Nivaa.TRE to listOf(::plussDesimaltall, ::minusDesimaltall, ::gangeNaerHundre, ::delAvTall),
    )

    /** Lager en runde der oppgavetypene fordeles jevnt og samme spørsmål ikke kommer to ganger. */
    fun lagRunde(nivaa: Nivaa, antall: Int, random: Random): List<Oppgave> {
        val lagere = typer.getValue(nivaa)
        val brukt = mutableSetOf<String>()
        return List(antall) { nr ->
            generateSequence { lagere[nr % lagere.size](random) }.first { brukt.add(it.sporsmal) }
        }.shuffled(random)
    }

    internal fun typer(nivaa: Nivaa) = typer.getValue(nivaa)
}

// Pluss

private fun plussTil100(random: Random): Oppgave {
    val a = random.tall(12..78) { it % 10 != 0 }
    val b = random.tall(5..(100 - a)) { it % 10 != 0 && (it > 10 || a % 10 + it > 10) }
    return pluss("plussTil100", Nivaa.EN, a, b)
}

private fun plussTresifret(random: Random): Oppgave {
    val a = random.tall(123..689) { it % 10 != 0 && it % 100 < 90 }
    val b = if (random.nextBoolean()) {
        random.nextInt(1, 4) * 100 - random.nextInt(1, 5)
    } else {
        random.tall(25..299) { it % 10 != 0 && it % 100 < 90 }
    }
    return pluss("plussTresifret", Nivaa.TO, a, b)
}

private fun pluss(type: String, nivaa: Nivaa, a: Int, b: Int): Oppgave {
    val svar = a + b
    val losninger = buildList {
        if (b < 10) {
            add(fyllOpp(a, b))
        } else {
            val rundB = rundtTall(b)
            val rundA = rundtTall(a)
            when {
                rundB != null -> add(rundAvOgJuster(a, b, rundtTall = rundB, rundetFoerst = false))
                rundA != null -> add(rundAvOgJuster(b, a, rundtTall = rundA, rundetFoerst = true))
            }
            add(plussHverPlass(a, b))
            if (size == 1) add(plussIStega(a, b))
        }
    }
    val feil = buildList {
        val rund = if (b >= 10) rundtTall(b)?.let { it to b } ?: rundtTall(a)?.let { it to a } else null
        if (rund != null) {
            val (r, tall) = rund
            val k = r - tall
            add(feil(svar + k, "Det ser ut som du rundet $tall opp til $r, men glemte å trekke fra $k igjen."))
            add(feil(svar + 2 * k, "Det ser ut som du rundet $tall opp til $r og la til $k. Du må trekke fra $k, fordi $r er $k for mye."))
        }
        if (a % 10 + b % 10 >= 10) {
            val enere = a % 10 + b % 10
            add(feil(svar - 10, "Det ser ut som du mistet en tier. ${a % 10} + ${b % 10} = $enere, og tieren i $enere må også være med."))
        }
        if (b >= 10) add(feil(svar - b % 10, "Det ser ut som du bare la til ${b - b % 10}. Du mangler de siste ${b % 10}."))
        add(feil(abs(a - b), "Det ser ut som du trakk fra. Her skal tallene legges sammen."))
    }
    return oppgave(type, nivaa, "$a + $b", svar.tall(), losninger, motsatt("$svar $MINUS $b = $a"), feil)
}

private fun fyllOpp(a: Int, b: Int): Losning {
    val k = 10 - a % 10
    val tier = a + k
    return Losning(
        navn = "Fyll opp til en hel tier",
        hint1 = "Hvor mye mangler $a på å bli en hel tier?",
        hint2 = "$a + $k = $tier. Hvor mye er igjen av $b?",
        linjer = listOf(
            Linje("$a + $b = $a + $k + ${b - k}", "Vi deler $b i $k og ${b - k}."),
            Linje("$a + $k = $tier", "${a % 10} og $k er tiervenner."),
            Linje("$tier + ${b - k} = ${a + b}", "Så legger vi til resten."),
        ),
    )
}

private fun rundAvOgJuster(annet: Int, tall: Int, rundtTall: Int, rundetFoerst: Boolean): Losning {
    val k = rundtTall - tall
    val foer = if (rundetFoerst) "$tall + $annet" else "$annet + $tall"
    val etter = if (rundetFoerst) "$rundtTall + $annet" else "$annet + $rundtTall"
    val sum = annet + rundtTall
    return Losning(
        navn = "Rund av og juster",
        hint1 = "$tall er nesten $rundtTall. Kan du bruke det?",
        hint2 = "$etter = $sum. Det er $k for mye.",
        linjer = listOf(
            Linje("$foer = $etter $MINUS $k", "Vi regner med $rundtTall i stedet for $tall. Det er $k for mye."),
            Linje("$etter = $sum"),
            Linje("$sum $MINUS $k = ${sum - k}", "Vi trekker fra $k igjen."),
        ),
    )
}

private fun plussHverPlass(a: Int, b: Int): Losning {
    val delsummer = mutableListOf<Int>()
    val linjer = mutableListOf<Linje>()
    for ((plass, navn) in listOf(100 to "hundrerne", 10 to "tierne", 1 to "enerne")) {
        val pa = a / plass % 10 * plass
        val pb = b / plass % 10 * plass
        if (pa + pb == 0) continue
        delsummer += pa + pb
        if (pa > 0 && pb > 0) {
            val start = if (linjer.isEmpty()) "Vi begynner med $navn." else "Så tar vi $navn."
            val venner = if (plass == 1 && pa + pb == 10) " $pa og $pb er tiervenner." else ""
            linjer += Linje("$pa + $pb = ${pa + pb}", start + venner)
        }
    }
    val foerste = linjer.first()
    if (delsummer.size > 1) {
        linjer += Linje("${delsummer.joinToString(" + ")} = ${a + b}", "Til slutt legger vi sammen delene.")
    }
    return Losning(
        navn = "Legg sammen hver plass for seg",
        hint1 = if (b >= 100) "Hva får du hvis du legger sammen hundrerne for seg?" else "Hva får du hvis du legger sammen tierne for seg?",
        hint2 = "Begynn med ${foerste.regning}.",
        linjer = linjer,
    )
}

private fun plussIStega(a: Int, b: Int): Losning {
    var sum = a
    val deler = plassdeler(b)
    val linjer = deler.map { del ->
        val foer = sum
        sum += del
        Linje("$foer + $del = $sum", "Vi legger til $del.")
    }
    return Losning(
        navn = "Legg til i steg",
        hint1 = "Kan du dele opp $b og legge til litt om gangen?",
        hint2 = "Begynn med ${linjer.first().regning}.",
        linjer = linjer,
    )
}

// Minus

private fun minusTil100(random: Random): Oppgave {
    val b = random.tall(13..79) { it % 10 != 0 }
    val a = random.tall((b + 6)..99) { it % 10 != 0 && it % 10 != b % 10 }
    return minus("minusTil100", Nivaa.EN, a, b)
}

private fun minusTresifret(random: Random): Oppgave {
    val b = if (random.nextBoolean()) {
        random.nextInt(1, 5) * 100 - random.nextInt(1, 5)
    } else {
        random.tall(112..489) { it % 10 != 0 && it % 100 in 11..89 }
    }
    val a = random.tall((b + 11)..(b + 450)) { it % 10 != 0 && it % 10 != b % 10 }
    return minus("minusTresifret", Nivaa.TO, a, b)
}

private fun minus(type: String, nivaa: Nivaa, a: Int, b: Int): Oppgave {
    val svar = a - b
    val steg = if (b >= 100) 100 else 10
    val neste = (b / steg + 1) * steg
    val rund = rundtTall(b, naerTier = 3)
    val kanTelle = neste < a && neste - b < steg / 2
    val littOverHundrer = steg == 100 && a % 100 <= 20
    val telleErBest = kanTelle && (a - neste < steg / 2 || littOverHundrer)

    val losninger = buildList {
        if (telleErBest) add(tellOppover(a, b, neste))
        if (rund != null && rund < a) add(endreLikt(a, b, rund))
        add(minusIStega(a, b))
        if (kanTelle && !telleErBest) add(tellOppover(a, b, neste))
    }.take(2)

    val feil = buildList {
        if (rund != null) {
            val k = rund - b
            add(feil(svar - k, "Det ser ut som du trakk fra $rund. Det er $k for mye, så du må legge til $k igjen."))
            add(feil(svar - 2 * k, "Det ser ut som du trakk fra $rund og så $k til. Når du har trukket fra $k for mye, må du legge til $k igjen."))
        }
        val plasser = listOf(100, 10, 1).map { Triple(it, a / it % 10, b / it % 10) }
        plasser.lastOrNull { (_, sa, sb) -> sa < sb }?.let { (_, sa, sb) ->
            val minsteFraStorste = plasser.sumOf { (plass, x, y) -> abs(x - y) * plass }
            add(feil(minsteFraStorste, "Det ser ut som du regnet $sb $MINUS $sa på en av plassene. Det øverste sifferet er minst, så her må du veksle."))
        }
        if (a % 10 < b % 10) {
            add(feil(svar + 10, "Det ser ut som du vekslet en tier til enere, men glemte at det da ble én tier mindre igjen."))
        }
        add(feil(a + b, "Det ser ut som du la sammen. Her skal du trekke fra."))
    }
    return oppgave(type, nivaa, "$a $MINUS $b", svar.tall(), losninger, motsatt("$svar + $b = $a"), feil)
}

private fun tellOppover(a: Int, b: Int, stopp: Int) = Losning(
    navn = "Tell oppover på tallinja",
    hint1 = "Hvor langt er det fra $b opp til $a på tallinja?",
    hint2 = "Fra $b til $stopp er det ${stopp - b}. Hvor langt er det videre til $a?",
    linjer = listOf(
        Linje("$b + ${stopp - b} = $stopp", "Vi hopper fra $b til nærmeste runde tall."),
        Linje("$stopp + ${a - stopp} = $a", "Så hopper vi videre til $a."),
        Linje("${stopp - b} + ${a - stopp} = ${a - b}", "Hoppene til sammen er forskjellen mellom tallene."),
    ),
)

private fun endreLikt(a: Int, b: Int, rund: Int): Losning {
    val k = rund - b
    return Losning(
        navn = "Endre begge tallene likt",
        hint1 = "Hvor mye må du legge til $b for å få $rund?",
        hint2 = "Legg $k til begge tallene. Da får du ${a + k} $MINUS $rund.",
        linjer = listOf(
            Linje("$a $MINUS $b = ${a + k} $MINUS $rund", "Vi legger $k til begge tallene. Da er forskjellen den samme."),
            Linje("${a + k} $MINUS $rund = ${a - b}"),
        ),
    )
}

private fun minusIStega(a: Int, b: Int): Losning {
    var rest = a
    val linjer = plassdeler(b).map { del ->
        val foer = rest
        rest -= del
        val overTier = del < 10 && foer % 10 in 1 until del
        val hjelp = if (overTier) {
            val k = foer % 10
            "Vi trekker fra $del: først $k ned til ${foer - k}, så ${del - k} til."
        } else {
            "Vi trekker fra $del."
        }
        Linje("$foer $MINUS $del = $rest", hjelp)
    }
    return Losning(
        navn = "Trekk fra i steg",
        hint1 = "Kan du dele opp $b og trekke fra litt om gangen?",
        hint2 = "Begynn med ${linjer.first().regning}.",
        linjer = linjer,
    )
}

// Gange og dele

private val tallord = mapOf(3 to "treer", 4 to "firer", 5 to "femmer", 6 to "sekser", 7 to "sjuer", 8 to "åtter", 9 to "nier")

private fun gangetabellen(random: Random): Oppgave {
    val a = random.nextInt(3, 10)
    val b = random.nextInt(3, 10)
    val svar = a * b
    val losning = gangetabellLosning(a, b)
    val feil = buildList {
        for ((antall, gruppe) in listOf(a to b, b to a)) {
            val ord = tallord.getValue(gruppe)
            add(feil(svar - gruppe, "Det ser ut som du fant ${antall - 1} · $gruppe. Da mangler det én $ord."))
            add(feil(svar + gruppe, "Det ser ut som du fant ${antall + 1} · $gruppe. Det er én $ord for mye."))
        }
        add(feil(a + b, "Det ser ut som du la sammen. $a · $b betyr $a grupper med $b i hver."))
    }
    return oppgave("gangetabellen", Nivaa.EN, "$a · $b", svar.tall(), listOf(losning), motsatt("$svar : $b = $a"), feil)
}

private fun gangetabellLosning(a: Int, b: Int): Losning {
    val noekkel = listOf(9, 5, 4, 3, 6, 8, 7).first { it == a || it == b }
    val n = if (noekkel == a) b else a
    val svar = a * b
    val ord = tallord.getValue(n)
    val bytt = if (noekkel == a) emptyList() else listOf(Linje("$a · $b = $b · $a", "Vi kan bytte om på faktorene."))
    fun losning(navn: String, hint1: String, hint2: String, vararg linjer: Linje) =
        Losning(navn, hint1, hint2, bytt + linjer)
    return when (noekkel) {
        9 -> losning(
            "Gå via 10", "9 er nesten 10. Hva er 10 · $n?", "10 · $n = ${10 * n}. Det er én $ord for mye.",
            Linje("10 · $n = ${10 * n}", "Vi regner med 10 i stedet for 9."),
            Linje("${10 * n} $MINUS $n = $svar", "Vi har tatt med én $ord for mye."),
        )
        5 -> losning(
            "Halvparten av 10-gangen", "5 er halvparten av 10. Hva er 10 · $n?", "10 · $n = ${10 * n}. Hva er halvparten?",
            Linje("10 · $n = ${10 * n}", "Vi begynner med 10-gangen."),
            Linje("${10 * n} : 2 = $svar", "5 er halvparten av 10, så vi tar halvparten."),
        )
        4 -> losning(
            "Doble to ganger", "Å gange med 4 er å doble to ganger. Hva er 2 · $n?", "2 · $n = ${2 * n}. Doble én gang til.",
            Linje("2 · $n = ${2 * n}", "Vi dobler én gang."),
            Linje("2 · ${2 * n} = $svar", "Vi dobler én gang til."),
        )
        3 -> losning(
            "Doble og legg til én gruppe", "Hva er 2 · $n?", "2 · $n = ${2 * n}. Nå mangler det én $ord.",
            Linje("2 · $n = ${2 * n}", "Vi begynner med det dobbelte."),
            Linje("${2 * n} + $n = $svar", "Så legger vi til én $ord."),
        )
        6 -> losning(
            "Gå via 5", "Hva er 5 · $n? Kan du bruke det?", "5 · $n = ${5 * n}. Nå mangler det én $ord.",
            Linje("5 · $n = ${5 * n}", "Vi begynner med 5-gangen."),
            Linje("${5 * n} + $n = $svar", "Så legger vi til én $ord."),
        )
        8 -> losning(
            "Gå via 10", "8 er 2 mindre enn 10. Hva er 10 · $n?", "10 · $n = ${10 * n}. Det er 2 · $n for mye.",
            Linje("10 · $n = ${10 * n}", "Vi regner med 10 i stedet for 8."),
            Linje("2 · $n = ${2 * n}", "Så mye har vi tatt med for mye."),
            Linje("${10 * n} $MINUS ${2 * n} = $svar"),
        )
        else -> losning(
            "Del 7 i 5 og 2", "7 er 5 + 2. Hva er 5 · $n?", "5 · $n = ${5 * n}. Nå mangler 2 · $n.",
            Linje("5 · $n = ${5 * n}", "Vi deler 7 i 5 og 2, og begynner med 5."),
            Linje("2 · $n = ${2 * n}"),
            Linje("${5 * n} + ${2 * n} = $svar"),
        )
    }
}

private fun gangeTosifret(random: Random): Oppgave {
    val f = random.nextInt(3, 10)
    val t = random.tall(12..59) { it % 10 != 0 }
    val svar = f * t
    val tiere = t / 10 * 10
    val enere = t % 10
    val rund = rundtTall(t)
    val losninger = buildList {
        if (rund != null) add(gangeRundtTall(f, t, rund))
        add(gangeDelOpp(f, t))
        if (rund == null && f == 4) {
            add(
                Losning(
                    "Doble to ganger", "Å gange med 4 er å doble to ganger. Hva er 2 · $t?", "2 · $t = ${2 * t}. Doble én gang til.",
                    listOf(
                        Linje("2 · $t = ${2 * t}", "Vi dobler én gang."),
                        Linje("2 · ${2 * t} = $svar", "Vi dobler én gang til."),
                    ),
                ),
            )
        }
    }
    val feil = buildList {
        if (rund != null) addAll(rundeFeil(f, t, rund, svar))
        add(feil(f * enere + tiere, "Det ser ut som du bare ganget enerne. Tierne må også ganges: $f · $tiere = ${f * tiere}."))
        add(feil(f * tiere, "Det ser ut som du bare ganget tierne. Du mangler $f · $enere = ${f * enere}."))
        add(feil(f * tiere + enere, "Det ser ut som du bare ganget tierne. Enerne må også ganges: $f · $enere = ${f * enere}."))
        add(feil(f + t, "Det ser ut som du la sammen. $f · $t betyr $f grupper med $t i hver."))
    }
    return oppgave("gangeTosifret", Nivaa.TO, "$f · $t", svar.tall(), losninger, motsatt("$svar : $f = $t"), feil)
}

private fun gangeDelOpp(f: Int, t: Int): Losning {
    val stor = t / 10 * 10
    val liten = t - stor
    return Losning(
        navn = "Del opp i tiere og enere",
        hint1 = "Kan du dele opp $t i tiere og enere?",
        hint2 = "$f · $stor = ${f * stor}. Nå mangler $f · $liten.",
        linjer = listOf(
            Linje("$f · $t = $f · $stor + $f · $liten", "Vi deler $t i $stor og $liten."),
            Linje("$f · $stor = ${f * stor}"),
            Linje("$f · $liten = ${f * liten}"),
            Linje("${f * stor} + ${f * liten} = ${f * t}"),
        ),
    )
}

private fun gangeRundtTall(f: Int, t: Int, rund: Int): Losning {
    val k = rund - t
    return Losning(
        navn = "Gå via et rundt tall",
        hint1 = "$t er nesten $rund. Hva er $f · $rund?",
        hint2 = "$f · $rund = ${f * rund}. Det er $f · $k for mye.",
        linjer = listOf(
            Linje("$f · $t = $f · $rund $MINUS $f · $k", "Vi regner med $rund i stedet for $t."),
            Linje("$f · $rund = ${f * rund}"),
            Linje("$f · $k = ${f * k}", "Så mye har vi tatt med for mye."),
            Linje("${f * rund} $MINUS ${f * k} = ${f * t}"),
        ),
    )
}

private fun rundeFeil(f: Int, t: Int, rund: Int, svar: Int): List<KjentFeil> {
    val k = rund - t
    return listOf(
        feil(f * rund, "Det ser ut som du fant $f · $rund. Det er $f · $k = ${f * k} for mye."),
        feil(f * rund - k, "Det ser ut som du trakk fra $k. Hver av de $f gruppene er $k for stor, så du må trekke fra $f · $k = ${f * k}."),
        feil(svar + 2 * f * k, "Det ser ut som du la til ${f * k}. $rund er mer enn $t, så du må trekke fra."),
    )
}

private fun deling(random: Random): Oppgave {
    val d = random.nextInt(3, 10)
    val q = random.tall(12..29) { it % 10 != 0 }
    val n = d * q
    val halvering = when (d) {
        4 -> 2
        8 -> 3
        else -> 0
    }
    val losninger = when (halvering) {
        2 -> listOf(halver(n, d, 2), delOppDeling(n, d, q))
        3 -> listOf(delOppDeling(n, d, q), halver(n, d, 3))
        else -> listOf(delOppDeling(n, d, q))
    }
    val storDel = q / 10 * 10
    val feil = buildList {
        add(feil(q - 1, "Sjekk med å gange: $d · ${q - 1} = ${n - d}. Det mangler $d for å komme til $n."))
        add(feil(q + 1, "Sjekk med å gange: $d · ${q + 1} = ${n + d}. Det er $d mer enn $n."))
        if (halvering > 0) add(feil(n / 2, "Det ser ut som du halverte bare én gang. Å dele på $d er å halvere ${if (halvering == 2) "to" else "tre"} ganger."))
        if (halvering == 3) add(feil(n / 4, "Det ser ut som du halverte to ganger. Å dele på 8 er å halvere tre ganger."))
        add(feil(q - storDel, "Det ser ut som du bare fant ${n - d * storDel} : $d = ${q - storDel}. Du mangler ${d * storDel} : $d = $storDel."))
        add(feil(storDel, "Det ser ut som du bare fant ${d * storDel} : $d = $storDel. Du mangler ${n - d * storDel} : $d = ${q - storDel}."))
    }
    return oppgave("deling", Nivaa.TO, "$n : $d", q.tall(), losninger, motsatt("$q · $d = $n"), feil)
}

private fun delOppDeling(n: Int, d: Int, q: Int): Losning {
    val storDel = q / 10 * 10
    val stor = d * storDel
    val rest = n - stor
    return Losning(
        navn = "Del opp tallet",
        hint1 = "Hva er $storDel · $d? Kan du bruke det til å dele opp $n?",
        hint2 = "Del opp $n i $stor og $rest. $stor : $d = $storDel.",
        linjer = listOf(
            Linje("$n = $stor + $rest", "Vi deler opp $n i to tall som er lette å dele på $d."),
            Linje("$stor : $d = $storDel"),
            Linje("$rest : $d = ${q - storDel}"),
            Linje("$storDel + ${q - storDel} = $q"),
        ),
    )
}

private fun halver(n: Int, d: Int, ganger: Int): Losning {
    val antall = if (ganger == 2) "to" else "tre"
    var tall = n
    val linjer = List(ganger) { nr ->
        val foer = tall
        tall /= 2
        Linje("$foer : 2 = $tall", if (nr == 0) "Vi halverer én gang." else "Vi halverer én gang til.")
    }
    return Losning(
        navn = "Halver $antall ganger",
        hint1 = "Å dele på $d er å halvere $antall ganger. Hva er halvparten av $n?",
        hint2 = "$n : 2 = ${n / 2}. ${if (ganger == 2) "Halver én gang til." else "Halver to ganger til."}",
        linjer = linjer,
    )
}

// Nivå 3

private fun plussDesimaltall(random: Random): Oppgave {
    val x = random.tall(12..99) { it % 10 != 0 }
    val y = random.tall(12..99) { it % 10 != 0 }
    val sum = x + y
    val a = tideler(x).norsk()
    val b = tideler(y).norsk()
    val naer = listOf(y, x).firstOrNull { it % 10 >= 8 }
    val hverForSeg = plussTideler(x, y)
    val losninger = if (naer == null) {
        listOf(hverForSeg)
    } else {
        val annet = tideler(x + y - naer).norsk()
        val rund = naer / 10 + 1
        val k = tideler(rund * 10 - naer).norsk()
        val rundSum = tideler(x + y - naer + rund * 10).norsk()
        val etter = if (naer == y) "$annet + $rund" else "$rund + $annet"
        listOf(
            Losning(
                navn = "Rund av og juster",
                hint1 = "${tideler(naer).norsk()} er nesten $rund. Kan du bruke det?",
                hint2 = "$etter = $rundSum. Det er $k for mye.",
                linjer = listOf(
                    Linje("$a + $b = $etter $MINUS $k", "Vi regner med $rund i stedet for ${tideler(naer).norsk()}. Det er $k for mye."),
                    Linje("$etter = $rundSum"),
                    Linje("$rundSum $MINUS $k = ${tideler(sum).norsk()}", "Vi trekker fra $k igjen."),
                ),
            ),
            hverForSeg,
        )
    }
    val tidelSum = x % 10 + y % 10
    val feil = buildList {
        if (tidelSum >= 10) {
            val heleSum = x / 10 + y / 10
            val galt = heleSum.tall() + BigDecimal.valueOf(tidelSum.toLong(), 2)
            val rest = tidelSum - 10
            val betyr = if (rest == 0) "1 hel" else "1 hel og ${antallTideler(rest)}"
            add(KjentFeil(galt, "Det ser ut som du skrev $tidelSum etter kommaet. $tidelSum tideler er det samme som $betyr."))
            add(KjentFeil(tideler(sum - 10), "Det ser ut som du mistet en hel. $tidelSum tideler er det samme som $betyr."))
        }
        if (naer != null) {
            val k = 10 - naer % 10
            add(KjentFeil(tideler(sum + k), "Det ser ut som du rundet opp, men glemte å trekke fra ${tideler(k).norsk()} igjen."))
        }
        addAll(kommafeil(tideler(sum)))
    }
    return oppgave(
        "plussDesimaltall", Nivaa.TRE, "$a + $b", tideler(sum), losninger,
        motsatt("${tideler(sum).norsk()} $MINUS $b = $a"), feil,
    )
}

private fun plussTideler(x: Int, y: Int): Losning {
    val hele = x / 10 + y / 10
    val tidelSum = x % 10 + y % 10
    val rest = tidelSum - 10
    val veksling = when {
        rest > 0 -> " Det er 1 hel og ${antallTideler(rest)}."
        rest == 0 -> " Det er 1 hel."
        else -> ""
    }
    return Losning(
        navn = "Hele og tideler hver for seg",
        hint1 = "Hva får du hvis du legger sammen de hele først?",
        hint2 = "${x / 10} + ${y / 10} = $hele. Så tar du tidelene.",
        linjer = listOf(
            Linje("${x / 10} + ${y / 10} = $hele", "Vi begynner med de hele."),
            Linje(
                "${tideler(x % 10).norsk()} + ${tideler(y % 10).norsk()} = ${tideler(tidelSum).norsk()}",
                "${x % 10} tideler og ${y % 10} tideler er $tidelSum tideler.$veksling",
            ),
            Linje("$hele + ${tideler(tidelSum).norsk()} = ${tideler(x + y).norsk()}"),
        ),
    )
}

private fun minusDesimaltall(random: Random): Oppgave {
    val y = random.tall(12..79) { it % 10 != 0 }
    val x = random.tall((y + 11)..99) { it % 10 != 0 && it % 10 != y % 10 }
    val differanse = x - y
    val a = tideler(x).norsk()
    val b = tideler(y).norsk()
    val svar = tideler(differanse)
    val hele = y / 10
    val del = tideler(y % 10).norsk()
    val mellom = tideler(x - hele * 10).norsk()
    val k = 10 - y % 10
    val losninger = buildList {
        if (k <= 3) {
            val nyA = tideler(x + k).norsk()
            val nyB = hele + 1
            val tillegg = tideler(k).norsk()
            add(
                Losning(
                    navn = "Endre begge tallene likt",
                    hint1 = "Hvor mye må du legge til $b for å få $nyB?",
                    hint2 = "Legg $tillegg til begge tallene. Da får du $nyA $MINUS $nyB.",
                    linjer = listOf(
                        Linje("$a $MINUS $b = $nyA $MINUS $nyB", "Vi legger $tillegg til begge tallene. Da er forskjellen den samme."),
                        Linje("$nyA $MINUS $nyB = ${svar.norsk()}"),
                    ),
                ),
            )
        }
        add(
            Losning(
                navn = "Trekk fra i steg",
                hint1 = "Kan du trekke fra de hele først?",
                hint2 = "$a $MINUS $hele = $mellom. Nå gjenstår $del.",
                linjer = listOf(
                    Linje("$a $MINUS $hele = $mellom", "Vi trekker fra de hele."),
                    Linje("$mellom $MINUS $del = ${svar.norsk()}", "Så trekker vi fra ${antallTideler(y % 10)}."),
                ),
            ),
        )
    }
    val feil = buildList {
        if (x % 10 < y % 10) {
            val galt = tideler((x / 10 - y / 10) * 10 + (y % 10 - x % 10))
            add(KjentFeil(galt, "Det ser ut som du regnet ${y % 10} $MINUS ${x % 10} på tidelsplassen. Du har bare ${antallTideler(x % 10)}, så du må veksle en hel til 10 tideler."))
            add(KjentFeil(tideler(differanse + 10), "Det ser ut som du vekslet en hel til tideler, men glemte at det da ble én hel mindre igjen."))
        }
        if (k <= 3) add(KjentFeil(tideler(differanse - k), "Det ser ut som du trakk fra ${hele + 1}. Det er ${tideler(k).norsk()} for mye, så du må legge til ${tideler(k).norsk()} igjen."))
        add(KjentFeil(tideler(x + y), "Det ser ut som du la sammen. Her skal du trekke fra."))
        addAll(kommafeil(svar))
    }
    return oppgave("minusDesimaltall", Nivaa.TRE, "$a $MINUS $b", svar, losninger, motsatt("${svar.norsk()} + $b = $a"), feil)
}

private fun gangeNaerHundre(random: Random): Oppgave {
    val f = random.nextInt(11, 26)
    val k = random.nextInt(1, 4)
    val under = random.nextBoolean()
    val t = if (under) 100 - k else 100 + k
    val svar = f * t
    val tegn = if (under) MINUS else '+'
    val losning = Losning(
        navn = "Gå via 100",
        hint1 = "$t er nesten 100. Hva er $f · 100?",
        hint2 = "$f · 100 = ${f * 100}. Det er $f · $k for ${if (under) "mye" else "lite"}.",
        linjer = listOf(
            Linje("$f · $t = $f · 100 $tegn $f · $k", "Vi regner med 100 i stedet for $t."),
            Linje("$f · 100 = ${f * 100}"),
            Linje("$f · $k = ${f * k}", if (under) "Så mye har vi tatt med for mye." else "Så mye mangler vi."),
            Linje("${f * 100} $tegn ${f * k} = $svar"),
        ),
    )
    val feil = if (under) {
        rundeFeil(f, t, 100, svar)
    } else {
        listOf(
            feil(f * 100, "Det ser ut som du fant $f · 100. Du mangler $f · $k = ${f * k}."),
            feil(f * 100 + k, "Det ser ut som du la til $k. Hver av de $f gruppene er $k større enn 100, så du må legge til $f · $k = ${f * k}."),
            feil(f * 100 - f * k, "Det ser ut som du trakk fra ${f * k}. $t er mer enn 100, så du må legge til."),
        )
    }
    val overslag = Linje("$f · 100 = ${f * 100}", "Overslag: svaret skal være litt ${if (under) "mindre" else "større"} enn ${f * 100}.")
    return oppgave("gangeNaerHundre", Nivaa.TRE, "$f · $t", svar.tall(), listOf(losning), overslag, feil)
}

private fun delAvTall(random: Random): Oppgave = when (random.nextInt(4)) {
    0 -> enFiredel(4 * random.nextInt(4, 26))
    1 -> treFiredeler(4 * random.nextInt(4, 26))
    2 -> enFemdel(5 * random.nextInt(4, 21))
    else -> enHalv(2 * random.nextInt(13, 50) + 1)
}

private fun enFiredel(n: Int): Oppgave {
    val svar = n / 4
    return delAvTallOppgave(
        "0,25 · $n", svar.tall(),
        Losning(
            "Tenk på 0,25 som en firedel", "0,25 er det samme som en firedel. Hva er en firedel av $n?",
            "$n : 2 = ${n / 2}. Halver én gang til.",
            listOf(
                Linje("0,25 · $n = $n : 4", "0,25 er det samme som en firedel."),
                Linje("$n : 2 = ${n / 2}", "Vi halverer én gang."),
                Linje("${n / 2} : 2 = $svar", "Vi halverer én gang til."),
            ),
        ),
        motsatt("4 · $svar = $n"),
        listOf(
            feil(n / 2, "Det ser ut som du fant halvparten. 0,25 er en firedel, så du må halvere én gang til."),
            feil(3 * svar, "Det ser ut som du fant tre firedeler. 0,25 er bare én firedel."),
        ),
    )
}

private fun treFiredeler(n: Int): Oppgave {
    val firedel = n / 4
    val svar = 3 * firedel
    return delAvTallOppgave(
        "0,75 · $n", svar.tall(),
        Losning(
            "Tenk på 0,75 som tre firedeler", "0,75 er det samme som tre firedeler. Hva er én firedel av $n?",
            "$n : 4 = $firedel. Du trenger tre slike.",
            listOf(
                Linje("$n : 4 = $firedel", "Vi finner én firedel."),
                Linje("3 · $firedel = $svar", "0,75 er tre firedeler."),
            ),
        ),
        Linje("$svar + $firedel = $n", "Sjekk: tre firedeler og én firedel er det hele."),
        listOf(
            feil(firedel, "Det ser ut som du fant én firedel. 0,75 er tre firedeler."),
            feil(n / 2, "Det ser ut som du fant halvparten. 0,75 er tre firedeler."),
        ),
    )
}

private fun enFemdel(n: Int): Oppgave {
    val svar = n / 5
    val tidel = n.tall().movePointLeft(1)
    return delAvTallOppgave(
        "0,2 · $n", svar.tall(),
        Losning(
            "Gå via en tidel", "0,2 er to tideler. Hva er én tidel av $n?",
            "$n : 10 = ${tidel.norsk()}. Du trenger to slike.",
            listOf(
                Linje("$n : 10 = ${tidel.norsk()}", "Vi finner én tidel."),
                Linje("2 · ${tidel.norsk()} = $svar", "0,2 er to tideler, så vi dobler."),
            ),
        ),
        motsatt("5 · $svar = $n"),
        listOf(
            KjentFeil(tidel, "Det ser ut som du fant én tidel. 0,2 er to tideler, så du må doble."),
            KjentFeil(n.tall().divide(2.tall()), "Det ser ut som du delte på 2. 0,2 er to tideler, ikke en halv."),
            feil(2 * n, "Det ser ut som du ganget med 2. 0,2 er mindre enn 1, så svaret må bli mindre enn $n."),
        ),
    )
}

private fun enHalv(n: Int): Oppgave {
    val svar = n.tall().divide(2.tall())
    return delAvTallOppgave(
        "0,5 · $n", svar,
        Losning(
            "Tenk på 0,5 som en halv", "0,5 er det samme som en halv. Hva er halvparten av ${n - 1}?",
            "${n - 1} : 2 = ${(n - 1) / 2}. Så mangler halvparten av 1.",
            listOf(
                Linje("0,5 · $n = $n : 2", "0,5 er det samme som en halv."),
                Linje("${n - 1} : 2 = ${(n - 1) / 2}", "Vi deler $n i ${n - 1} og 1."),
                Linje("1 : 2 = 0,5"),
                Linje("${(n - 1) / 2} + 0,5 = ${svar.norsk()}"),
            ),
        ),
        motsatt("2 · ${svar.norsk()} = $n"),
        listOf(
            feil((n - 1) / 2, "Det ser ut som du mistet halvparten av den siste eneren. $n er et oddetall, så svaret får 0,5 på slutten."),
            feil(2 * n, "Det ser ut som du ganget med 2. 0,5 er en halv, så svaret må bli mindre enn $n."),
        ) + kommafeil(svar),
    )
}

private fun delAvTallOppgave(sporsmal: String, svar: BigDecimal, losning: Losning, sjekk: Linje, feil: List<KjentFeil>) =
    oppgave("delAvTall", Nivaa.TRE, sporsmal, svar, listOf(losning), sjekk, feil)

// Hjelpere

private fun Random.tall(omraade: IntRange, krav: (Int) -> Boolean): Int = omraade.filter(krav).random(this)

private fun Int.tall(): BigDecimal = toBigDecimal()

private fun feil(svar: Int, forklaring: String) = KjentFeil(svar.tall(), forklaring)

private fun motsatt(regning: String) = Linje(regning, "Sjekk med motsatt regneart.")

private fun antallTideler(antall: Int) = if (antall == 1) "1 tidel" else "$antall tideler"

private fun kommafeil(svar: BigDecimal): List<KjentFeil> {
    val forklaring = "Sifrene er riktige, men kommaet har havnet på feil plass."
    return listOf(KjentFeil(svar.movePointRight(1), forklaring), KjentFeil(svar.movePointLeft(1), forklaring))
}

/** Deler et tall i hundrere, tiere og enere, uten nuller: 306 blir 300 og 6. */
private fun plassdeler(tall: Int): List<Int> =
    listOf(100, 10, 1).map { tall / it % 10 * it }.filter { it > 0 }

/**
 * Nærmeste runde tall over [tall] når det lønner seg å runde opp, ellers null. Tresifrede tall rundes
 * bare til en hel hundrer, fordi det er da regnestykket blir enklere.
 */
private fun rundtTall(tall: Int, naerTier: Int = 2): Int? {
    val hundrer = (tall / 100 + 1) * 100
    val tier = (tall / 10 + 1) * 10
    return when {
        tall > 90 && hundrer - tall <= 4 -> hundrer
        tall < 100 && tier - tall <= naerTier -> tier
        else -> null
    }
}
