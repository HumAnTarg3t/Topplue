package no.topplue.oppgaver

// Rutearkene for pluss, minus og gange, satt opp som i kapittel 3 i docs/metodeguide.md.

private val bestemt = listOf("enerne", "tierne", "hundrerne", "tusenerne", "titusenerne")

private const val MOT_VENSTRE = "Du skriver fra høyre mot venstre."

/** Sifrene i [tall], med det siste i [slutt]. */
private fun rad(slutt: Rute, tall: Int): Map<Rute, Char> =
    tall.sifre().mapIndexed { i, siffer -> slutt.venstre(i) to siffer.digitToChar() }.reversed().toMap()

private fun Rute.venstre(antall: Int) = copy(kolonne = kolonne - antall)

internal fun gangetips(a: Int, b: Int): String = when {
    a == 0 || b == 0 -> "Når vi ganger med 0, blir svaret 0."
    a == 1 || b == 1 -> "Når vi ganger et tall med 1, får vi det samme tallet."
    else -> "Du kan starte med ${a - 1} · $b = ${(a - 1) * b} og legge til $b."
}

/** Rad 0 er til mente, rad 1 og 2 er tallene, og rad 3 er svaret. Det er alltid plass til ett siffer ekstra i svaret. */
internal fun plussark(a: Int, b: Int): Ruteark {
    require(a > 9 && "$a".length == "$b".length) { "$a + $b kan ikke stilles opp" }
    val antall = "$a".length
    val ener = antall + 1
    val svarruter = (1..ener).map { Rute(3, it) }
    val menteruter = (1 until ener).map { Rute(0, it) }
    val kolonner = a.sifre().zip(b.sifre()).mapIndexed { i, (x, y) -> listOf(Rute(1, ener - i) to x, Rute(2, ener - i) to y) }
    return Ruteark(
        stykke = "$a + $b",
        faste = rad(Rute(1, ener), a) + (Rute(2, 0) to '+') + rad(Rute(2, ener), b) + (Rute(3, 0) to '='),
        rader = 4,
        kolonner = ener + 1,
        navn = svarruter.associateWith { "Svaret, ${plasser[ener - it.kolonne]}" } + menteruter.associateWith { "Mente over ${bestemt[ener - it.kolonne]}" },
        svarruter = svarruter,
        start = svarruter.last(),
        motVenstre = true,
        veiledning = "$MOT_VENSTRE De små rutene er til mente.",
        steg = summer(kolonner, svarruter.last(), menterad = 0) { true },
        smaa = menteruter.associateWith { 1 },
        fasteStreker = mapOf(2 to 0..ener),
    )
}

/**
 * Stegene for å legge sammen [kolonner], fra enerne og mot venstre. Hver kolonne er sifrene som står under hverandre.
 * [klar] sier om tallene over streken er på plass, så vi vet hva eleven har lagt sammen.
 */
private fun summer(kolonner: List<List<Pair<Rute, Int>>>, enersvar: Rute, menterad: Int, klar: (Map<Rute, String>) -> Boolean): List<Steg> {
    var mente = 0
    return kolonner.flatMapIndexed { i, kolonne ->
        val sist = i == kolonner.lastIndex
        val harMente = mente > 0
        val ledd = (if (harMente) listOf(mente) else emptyList()) + kolonne.map { it.second }
        val sum = ledd.sum()
        mente = sum / 10
        val rute = enersvar.venstre(i)
        val menterute = Rute(menterad, rute.kolonne)
        val nesteMente = menterute.venstre(1)
        val regning = if (ledd.size > 1) "${ledd.joinToString(" + ")} = $sum" else "Her er det bare $sum"
        listOf(
            Steg(
                ruter = if (sist && sum > 9) listOf(rute, rute.venstre(1)) else listOf(rute),
                svar = if (sist) sum else sum % 10,
                sporsmal = (if (i == 0) "Start med enerne. " else "") + when {
                    ledd.size == 1 -> "Hvor mange ${plasser[i]} er det til sammen?"
                    harMente -> "Du har 1 i mente. Hva er ${ledd.joinToString(" + ")}?"
                    else -> "Hva er ${ledd.joinToString(" + ")}?"
                },
                tips = sumtips(ledd) + if (sist || ledd.size == 1) "" else " Blir det 10 eller mer, skriver du bare det siste sifferet her.",
                uthevet = kolonne.map { it.first } + if (harMente) listOf(menterute) else emptyList(),
                finn = { skrevet ->
                    when {
                        rute !in skrevet || !klar(skrevet) -> emptyList()
                        sist -> skrevet.motVenstreFra(rute)
                        else -> listOf(rute)
                    }
                },
            ) { gitt -> sumfeil(gitt, regning, sum, sist, harMente) },
            Steg(
                ruter = listOf(nesteMente),
                svar = sum / 10,
                sporsmal = "Til sammen er det $sum ${plasser[i]}. Hva har du i mente?",
                tips = if (sum > 9) "$sum ${plasser[i]} er 1 ${enPlass[i + 1]} og ${antall(sum % 10, i)}. Skriv 1 over ${bestemt[i + 1]}." else "",
                uthevet = kolonne.map { it.first } + rute,
                finn = { skrevet -> if (nesteMente in skrevet && klar(skrevet)) listOf(nesteMente) else emptyList() },
                valgfri = sist || sum < 10,
            ) { gitt -> if (sum > 9) "$regning. Da er det 1 i mente, ikke $gitt." else "$regning. Da er det ikke noe i mente." },
        )
    }
}

private fun sumtips(ledd: List<Int>): String {
    val stoerst = ledd.max()
    val minst = ledd.min()
    return when {
        ledd.size == 1 -> "Her er det bare ${ledd[0]}."
        ledd.size == 3 -> "Du kan starte med ${ledd[0]} + ${ledd[1]} = ${ledd[0] + ledd[1]} og legge til ${ledd[2]}."
        minst == 0 -> "Når vi legger til 0, blir tallet det samme."
        stoerst + minst > 10 && stoerst < 10 -> "Du kan fylle opp til 10 først: $stoerst + ${10 - stoerst} = 10. Så legger du til ${minst - (10 - stoerst)}."
        else -> "Du kan starte på $stoerst og telle $minst videre."
    }
}

private fun sumfeil(gitt: Int, regning: String, sum: Int, sist: Boolean, harMente: Boolean): String {
    val glemte = harMente && gitt == if (sist) sum - 1 else (sum - 1) % 10
    val skriv = if (sum > 9 && !sist) "Vi skriver ${sum % 10} og har 1 i mente." else "Vi skriver $sum."
    return when {
        sum > 9 && !sist && gitt == 1 -> "$regning. Det er ${sum % 10} som skal stå her, og 1 som skal i mente."
        sum > 9 && sist && gitt == sum % 10 -> "$regning. Her skal hele $sum stå, for det er ikke flere tall å legge sammen."
        glemte -> "Det ser ut som du glemte det du hadde i mente. $regning. $skriv"
        else -> "$regning. $skriv"
    }
}

/** Rad 0 er til veksling, rad 1 og 2 er tallene, og rad 3 er svaret. */
internal fun minusark(a: Int, b: Int): Ruteark {
    val antall = "$a".length
    require(antall > 1 && "$b".length == antall && "${a - b}".length == antall) { "$a $MINUS $b kan ikke stilles opp" }
    val svarruter = (1..antall).map { Rute(3, it) }
    val veksleruter = (1..antall).map { Rute(0, it) }
    val oeverst = rad(Rute(1, antall), a)
    return Ruteark(
        stykke = "$a $MINUS $b",
        faste = oeverst + (Rute(2, 0) to MINUS) + rad(Rute(2, antall), b) + (Rute(3, 0) to '='),
        rader = 4,
        kolonner = antall + 1,
        navn = svarruter.associateWith { "Svaret, ${plasser[antall - it.kolonne]}" } + veksleruter.associateWith { "Veksling over ${bestemt[antall - it.kolonne]}" },
        svarruter = svarruter,
        start = svarruter.last(),
        motVenstre = true,
        veiledning = "$MOT_VENSTRE Når du veksler, kan du trykke på et siffer for å stryke det og skrive i den lille ruta over.",
        // Det eleven skriver over tallene, er bare en huskelapp. Der finnes det flere riktige måter, så vi retter det ikke.
        steg = minusplasser(a.sifre(), b.sifre()).map { p ->
            val rute = svarruter[antall - 1 - p.plass]
            val siste = when {
                p.nede == 0 -> "Når vi trekker fra 0, blir tallet det samme."
                p.oppe == p.nede -> "Når vi trekker et tall fra seg selv, er det ingenting igjen."
                else -> "Hvor langt er det fra ${p.nede} til ${p.oppe}?"
            }
            Steg(
                ruter = listOf(rute),
                svar = p.svar,
                sporsmal = when {
                    p.plass == 0 -> "Start med enerne. "
                    p.vekslet -> "Etter vekslingen er det ${antall(p.foer, p.plass)} her. "
                    else -> ""
                } + "Kan du trekke ${p.nede} fra ${p.foer}, eller må du veksle?",
                tips = if (p.vekslinger.isEmpty()) siste else "${p.vekseltekst} Nå er det ${antall(p.oppe, p.plass)} her. $siste",
                uthevet = listOf(Rute(0, rute.kolonne), Rute(1, rute.kolonne), Rute(2, rute.kolonne)),
                finn = { skrevet -> if (rute in skrevet) listOf(rute) else emptyList() },
            ) { p.feil(it) }
        },
        smaa = veksleruter.associateWith { 2 },
        strykbare = oeverst.mapValues { (rute, siffer) -> "Øverst, ${antall(siffer.digitToInt(), antall - rute.kolonne)}" },
        fasteStreker = mapOf(2 to 0..antall),
    )
}

private fun Minusplass.feil(gitt: Int): String {
    // Eleven kan ha regnet med sifferet slik det sto fra starten, eller etter vekslingen.
    val snudd = listOf(foer, oeverst).firstOrNull { it < nede && gitt == nede - it }
    val glemte = vekslet && gitt == (svar + 1) % 10
    val etter = "Etter vekslingen er det ${antall(oppe, plass)} her, og $oppe $MINUS $nede = $svar."
    return when {
        snudd != null && !glemte && vekslinger.isEmpty() -> "Det ser ut som du regnet $nede $MINUS $snudd. $etter"
        snudd != null && !glemte -> "Det ser ut som du regnet $nede $MINUS $snudd. Men det er $nede som skal trekkes fra $snudd, og da må vi veksle. $etter"
        glemte && snudd == null -> "Det ser ut som du glemte at du har vekslet. $etter"
        else -> {
            val foerst = if (oppe == oeverst) "" else "Etter vekslingen er det ${antall(oppe, plass)} her. "
            "$foerst$oppe $MINUS $nede er $svar, ikke $gitt. Du kan sjekke med pluss: $nede + $svar = $oppe."
        }
    }
}

/**
 * Rad 0 er til mente, og rad 1 er regnestykket. Rad 3 og 4 er delsvarene, med mente i rad 2 når de legges sammen.
 * Rad 5 er svaret. Enerne i svaret står under det siste sifferet i regnestykket.
 */
internal fun gangeark(a: Int, b: Int): Ruteark {
    require(a > 9 && b in 11..99 && b % 10 != 0) { "$a · $b kan ikke stilles opp" }
    val antall = "$a".length
    val ener = antall + 2
    val svarruter = (1..ener).map { Rute(5, it) }
    val delruter = listOf(3, 4).map { rad -> (1..ener).map { Rute(rad, it) } }
    val menteruter = (0 until antall - 1).map { Rute(0, it) }
    val summenteruter = (1 until ener).map { Rute(2, it) }
    val delsvar = Delsvar(rad1 = b % 10 * a, rad2 = b / 10 * a, ener)

    val kolonner = "${a * b}".indices.map { i ->
        listOfNotNull(
            delsvar.rad1.sifre().getOrNull(i)?.let { Rute(3, ener - i) to it },
            if (i == 0) null else delsvar.rad2.sifre().getOrNull(i - 1)?.let { Rute(4, ener - i) to it },
        )
    }.filter { it.isNotEmpty() }
    return Ruteark(
        stykke = "$a · $b",
        faste = rad(Rute(1, antall - 1), a) + (Rute(1, antall) to '·') + rad(Rute(1, ener), b) + (Rute(5, 0) to '='),
        rader = 6,
        kolonner = ener + 1,
        navn = delruter[0].associateWith { "Første delsvar, ${plasser[ener - it.kolonne]}" } +
            delruter[1].associateWith { "Andre delsvar, ${plasser[ener - it.kolonne]}" } +
            svarruter.associateWith { "Svaret, ${plasser[ener - it.kolonne]}" } +
            menteruter.associateWith { "Mente over ${bestemt[antall - 1 - it.kolonne]} i $a" } +
            summenteruter.associateWith { "Mente over ${bestemt[ener - it.kolonne]} i delsvarene" },
        svarruter = svarruter,
        start = delruter[0].last(),
        motVenstre = true,
        veiledning = "$MOT_VENSTRE De små rutene er til mente.",
        // Menten over regnestykket brukes to ganger, så vi vet ikke hvilken rad den hører til. Derfor retter vi den ikke.
        steg = gangesteg(a, b % 10, Rute(1, ener), Rute(3, ener)) { delsvar.foerste(it) } +
            delsvar.flyttsteg(b / 10) +
            gangesteg(a, b / 10, Rute(1, ener - 1), Rute(4, ener - 1)) { delsvar.andre(it) } +
            summer(kolonner, svarruter.last(), menterad = 2) { delsvar.klar(it) },
        smaa = (menteruter + summenteruter).associateWith { 1 },
        fasteStreker = mapOf(1 to 0..ener, 4 to 0..ener),
    )
}

/** Leser de to delsvarene slik eleven har skrevet dem. Står de på en annen måte enn vi venter, leser vi dem ikke. */
private class Delsvar(val rad1: Int, val rad2: Int, private val ener: Int) {
    private fun Map<Rute, String>.ruter(rad: Int): List<Rute> =
        keys.filter { it.rad == rad }.sortedBy { it.kolonne }.takeIf { r -> r.zipWithNext().all { (a, b) -> b.kolonne == a.kolonne + 1 } }.orEmpty()

    private fun Map<Rute, String>.tekst(ruter: List<Rute>) = ruter.joinToString("") { getValue(it) }

    /** Rutene i den første raden. Tom hvis eleven har begynt med tierne. */
    fun foerste(skrevet: Map<Rute, String>): List<Rute> {
        val ruter = skrevet.ruter(3)
        return if (ruter.lastOrNull()?.kolonne != ener || skrevet.tekst(ruter) == "${rad2}0") emptyList() else ruter
    }

    /** Den andre raden, når vi vet at det er tierne som er ganget der. */
    private fun andreRad(skrevet: Map<Rute, String>): List<Rute> = if (foerste(skrevet).isEmpty()) emptyList() else skrevet.ruter(4)

    /** Det eleven har skrevet for langt til høyre i den andre raden. En 0 under enerne er riktig. */
    private fun forLangtTilHoeyre(skrevet: Map<Rute, String>): List<Rute> {
        val ruter = andreRad(skrevet)
        val under = ruter.lastOrNull()?.takeIf { it.kolonne == ener } ?: return emptyList()
        return when {
            skrevet.tekst(ruter) == "$rad2" -> ruter
            skrevet[under] != "0" -> listOf(under)
            else -> emptyList()
        }
    }

    /** Rutene i den andre raden, fra tierne og mot venstre. */
    fun andre(skrevet: Map<Rute, String>): List<Rute> {
        val ruter = andreRad(skrevet).filter { it.kolonne < ener }
        return if (ruter.lastOrNull()?.kolonne != ener - 1 || forLangtTilHoeyre(skrevet).isNotEmpty()) emptyList() else ruter
    }

    fun klar(skrevet: Map<Rute, String>) = skrevet.tekst(foerste(skrevet)) == "$rad1" && skrevet.tekst(andre(skrevet)) == "$rad2"

    fun flyttsteg(tiere: Int) = Steg(
        ruter = listOf(Rute(4, ener - 1)),
        svar = 0,
        sporsmal = "Hvor skal den andre raden begynne?",
        tips = "Vi ganger med ${antall(tiere, 1)}, og da får vi tiere. Derfor begynner vi under tierne. Slett det som står under enerne.",
        uthevet = listOf(Rute(1, ener - 1)),
        finn = ::forLangtTilHoeyre,
        valgfri = true,
    ) { gitt ->
        val derfor = "Vi ganger med ${antall(tiere, 1)}, så raden skal begynne under tierne."
        if (gitt == rad2) "Det ser ut som du glemte å flytte den andre raden én plass til venstre. $derfor" else "$derfor Under enerne kan det være tomt eller stå 0."
    }
}

/** Stegene for å gange [tall] med ett siffer. [gangerute] er plassen til sifferet, og svaret slutter i [slutt]. */
private fun gangesteg(tall: Int, ganger: Int, gangerute: Rute, slutt: Rute, finn: (Map<Rute, String>) -> List<Rute>): List<Steg> {
    val sifre = tall.sifre()
    var mente = 0
    return sifre.mapIndexed { i, siffer ->
        val sist = i == sifre.lastIndex
        val iMente = mente
        val produkt = ganger * siffer
        val sum = produkt + iMente
        mente = sum / 10
        val rute = slutt.venstre(i)
        val regning = "$ganger · $siffer = $produkt" + if (iMente > 0) ", og $produkt + $iMente = $sum" else ""
        Steg(
            ruter = if (sist && sum > 9) listOf(rute, rute.venstre(1)) else listOf(rute),
            svar = if (sist) sum else sum % 10,
            sporsmal = when {
                i > 0 -> ""
                slutt.rad == 3 -> "Gang med enerne først. "
                else -> "Nå ganger du med tierne, så du begynner under tierne. "
            } + "Hva er $ganger · $siffer?" + if (iMente > 0) " Legg til $iMente, som du har i mente." else "",
            tips = gangetips(ganger, siffer) + (if (iMente > 0) " Så legger du til $iMente." else "") +
                if (sist) "" else " Blir det 10 eller mer, skriver du bare det siste sifferet og har det første i mente.",
            uthevet = listOf(Rute(1, sifre.lastIndex - i), gangerute),
            finn = { skrevet ->
                val rad = finn(skrevet).filter { if (sist) it.kolonne <= rute.kolonne else it == rute }
                if (rute in rad) rad else emptyList()
            },
        ) { gitt ->
            val glemte = iMente > 0 && gitt == if (sist) produkt else produkt % 10
            val lagtSammen = iMente == 0 && gitt == ganger + siffer
            val skriv = if (sum > 9 && !sist) "Vi skriver ${sum % 10} og har ${sum / 10} i mente." else "Vi skriver $sum."
            when {
                sum > 9 && !sist && gitt == sum / 10 -> "$regning. Det er ${sum % 10} som skal stå her, og ${sum / 10} som skal i mente."
                sum > 9 && sist && gitt == sum % 10 -> "$regning. Her skal hele $sum stå, for det er ikke flere sifre å gange."
                glemte -> "Det ser ut som du glemte det du hadde i mente. $regning. $skriv"
                lagtSammen -> "Det ser ut som du la sammen $ganger og $siffer. Her skal du gange: $regning. $skriv"
                else -> "$regning. $skriv"
            }
        }
    }
}
