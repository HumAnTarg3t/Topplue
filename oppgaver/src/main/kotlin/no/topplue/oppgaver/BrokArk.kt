package no.topplue.oppgaver

// Utregning av brøk linje for linje, etter kapittel 6 i docs/metodeguide.md.

private const val MAKS_SIFRE = 3
private const val MAKS_LEDD = 3

private val tegnnavn = mapOf('+' to "pluss", MINUS to "minus", '·' to "gange", ':' to "deling")

private fun navnPaaTegn(tegn: Char): String = tegnnavn.getValue(tegn)

/** Et tall eller en brøk slik eleven har skrevet det. Hele tall har ingen nevner. */
internal data class Broktall(val teller: Int, val nevner: Int?) {
    val verdi: Brok get() = Brok.av(teller, nevner ?: 1)

    override fun toString() = if (nevner == null) "$teller" else "$teller/$nevner"
}

/** Ett eller flere ledd med regnetegn mellom, for eksempel 3/12 + 2/12. */
internal data class Uttrykk(val ledd: List<Broktall>, val tegn: List<Char>) {
    /** Null når vi deler på 0. */
    val verdi: Brok? by lazy {
        // Gange og deling først, og så pluss og minus.
        val summer = mutableListOf(ledd[0].verdi)
        val fortegn = mutableListOf('+')
        for ((nr, t) in tegn.withIndex()) {
            val neste = ledd[nr + 1].verdi
            when (t) {
                '·' -> summer[summer.lastIndex] = summer.last() * neste
                ':' -> summer[summer.lastIndex] = summer.last().delt(neste) ?: return@lazy null
                else -> { summer += neste; fortegn += t }
            }
        }
        summer.zip(fortegn).fold(Brok.av(0, 1)) { sum, (s, t) -> if (t == '+') sum + s else sum - s }
    }

    override fun toString() = ledd.drop(1).zip(tegn).fold("${ledd[0]}") { tekst, (l, t) -> "$tekst $t $l" }
}

private val gyldigUttrykk = Regex("""\d+(/\d+)?([+−·:]\d+(/\d+)?)*""")

/** Leser en linje. Gir null hvis den ikke er skrevet ferdig, eller hvis en nevner er 0. */
internal fun lesUttrykk(linje: String): Uttrykk? {
    val tekst = linje.replace(" ", "")
    if (!gyldigUttrykk.matches(tekst)) return null
    val ledd = tekst.split('+', MINUS, '·', ':').map { l -> Broktall(l.substringBefore('/').toInt(), l.substringAfter('/', "").ifEmpty { null }?.toInt()) }
    return if (ledd.any { it.nevner == 0 }) null else Uttrykk(ledd, tekst.filter { it in tegnnavn }.toList())
}

/** Hver linje skal være lik linja over. [kjenteFeil] er gale svar på hele oppgaven, for elever som hopper rett til svaret. */
internal class Brokark(override val stykke: String, private val kjenteFeil: List<KjentFeil>) : Linjeark() {
    private val fasit = les(stykke).verdi
    override val veiledning = "Skriv utregningen, og trykk på = for ny linje. Den siste linja er svaret."
    override val taster = Linjetaster.BROK
    override val start = stykke
    override val maksLinjer = 6
    override val uferdigSvar = "Den siste linja er ikke ferdig regnet ut. Trykk på = og fortsett."

    private fun les(linje: String): Uttrykk = checkNotNull(lesUttrykk(linje)) { "Kan ikke lese $linje" }

    override fun skriv(linje: String, tegn: Char): String {
        val ledd = linje.takeLastWhile { it !in tegnnavn }
        val tall = ledd.substringAfter('/')
        return when {
            // En nevner kan ikke begynne med 0.
            tegn == '0' && ledd.endsWith('/') -> linje
            tegn in '0'..'9' && tall == "0" -> linje.dropLast(1) + tegn
            tegn in '0'..'9' -> if (tall.length < MAKS_SIFRE) linje + tegn else linje
            tegn == '/' -> if (ledd.isEmpty() || '/' in ledd) linje else linje + tegn
            tegn !in tegnnavn || linje.isEmpty() || linje.endsWith('/') -> linje
            // Et nytt regnetegn erstatter det forrige.
            linje.last() in tegnnavn -> linje.dropLast(1) + tegn
            else -> if (linje.count { it in tegnnavn } < MAKS_LEDD - 1) linje + tegn else linje
        }
    }

    override fun erFerdig(linje: String) = lesUttrykk(linje) != null

    override fun erRiktig(linje: String) = les(linje).verdi == fasit

    override fun forklar(forrige: String, linje: String): String {
        val ny = les(linje)
        val kjent = if (forrige == start && ny.ledd.size == 1) kjenteFeil.firstOrNull { lesBrok(it.svar) == ny.verdi } else null
        return kjent?.forklaring ?: brokfeil(les(forrige), ny)
    }

    override fun hint(forrige: String) = brokhint(les(forrige))

    override fun vis(linje: String, tomPlass: Char) =
        linje.map { if (it in tegnnavn) " $it " else "$it" }.joinToString("") + if (linje.endsWith('/')) "$tomPlass" else ""
}

/** Forklarer hvorfor [ny] ikke er lik [forrige]. Kjenner vi ikke igjen feilen, sier vi bare at de ikke er like. */
private fun brokfeil(forrige: Uttrykk, ny: Uttrykk): String {
    if (ny.verdi == null) return "Vi kan ikke dele på 0."
    val forklaring = when {
        forrige.ledd.size == 1 && ny.ledd.size == 1 -> omskrivingsfeil(forrige.ledd[0], ny.ledd[0])
        forrige.ledd.size == 2 && ny.ledd.size == 2 -> toLeddfeil(forrige, ny)
        forrige.ledd.size == 2 && ny.ledd.size == 1 -> if (forrige.tegn[0] in "+$MINUS") sumfeil(forrige, ny.ledd[0]) else produktfeil(forrige, ny.ledd[0])
        else -> null
    }
    return forklaring ?: "$forrige er ikke lik $ny."
}

/** Eleven har utvidet eller forkortet [fra] til [til], og de er ikke like. */
private fun omskrivingsfeil(fra: Broktall, til: Broktall): String? {
    val (p, n) = fra
    val (u, v) = til
    return when {
        n == null -> null
        v == null -> when {
            p % n == 0 -> "$fra er det samme som $p : $n = ${p / n}."
            u == p -> "Telleren er riktig, men nevneren mangler. Den skal være $n."
            else -> "$n går ikke opp i $p, så $fra er ikke et helt tall."
        }
        u == n && v == p -> "Det ser ut som du snudde brøken. $fra er ikke lik $til."
        v == n && u > 0 && p % u == 0 && n % (p / u) == 0 ->
            "Det ser ut som du bare forkortet telleren. Når vi deler telleren med ${p / u}, må vi dele nevneren med ${p / u} også: $fra = $u/${n / (p / u)}."
        v == n -> "$fra er ikke lik $til. Når nevneren er den samme, skal telleren også være den samme."
        v % n == 0 -> {
            val f = v / n
            when (u) {
                p -> "Det ser ut som du bare utvidet nevneren. Når vi ganger nevneren med $f, må vi gange telleren med $f også: $fra = ${p * f}/$v."
                p + v - n -> "Det ser ut som du la til ${v - n} i både teller og nevner. Vi må gange begge med $f: $fra = ${p * f}/$v."
                else -> "Når vi ganger nevneren med $f, må vi gange telleren med $f også: $p · $f = ${p * f}, ikke $u."
            }
        }
        // Nevneren 1 tyder ikke på forkorting når telleren ikke går opp.
        n % v == 0 && (v > 1 || p % n == 0) -> {
            val f = n / v
            when {
                p % f != 0 -> "Vi kan ikke forkorte $fra med $f, for $f går ikke opp i $p."
                u == p -> "Det ser ut som du bare forkortet nevneren. Når vi deler nevneren med $f, må vi dele telleren med $f også: $fra = ${p / f}/$v."
                else -> "Når vi deler nevneren med $f, må vi dele telleren med $f også: $p : $f = ${p / f}, ikke $u."
            }
        }
        p - u == n - v && u < p -> "Det ser ut som du trakk ${p - u} fra både teller og nevner. Når vi forkorter, må vi dele begge med det samme tallet."
        storsteFellesFaktor(p, n) == 1 -> "$fra kan ikke få nevneren $v, for $n går ikke opp i $v."
        v < n -> "$fra er ikke lik $til. Når vi forkorter, må vi dele teller og nevner med det samme tallet."
        else -> "$fra er ikke lik $til. Når vi utvider, må vi gange teller og nevner med det samme tallet."
    }
}

private fun toLeddfeil(forrige: Uttrykk, ny: Uttrykk): String? {
    val (a, b) = forrige.ledd
    val (c, d) = ny.ledd
    val foer = forrige.tegn[0]
    val naa = ny.tegn[0]
    return when {
        foer == ':' && naa == '·' -> snufeil(a, b, c, d)
        foer != naa -> "I linja over står det ${navnPaaTegn(foer)}, og her står det ${navnPaaTegn(naa)}."
        foer == '·' -> if (c.verdi == a.verdi && d.verdi == b.snudd()?.verdi) "Det ser ut som du snudde den andre brøken. Det gjør vi bare når vi deler." else null
        foer != '+' && c.verdi == b.verdi && d.verdi == a.verdi -> "Det ser ut som du byttet om på brøkene. Det kan vi ikke gjøre i ${navnPaaTegn(foer)}."
        c.verdi != a.verdi -> omskrivingsfeil(a, c)
        else -> omskrivingsfeil(b, d)
    }
}

private fun Broktall.snudd(): Broktall? = if (teller == 0) null else Broktall(nevner ?: 1, teller)

/** [a] : [b] er gjort om til [c] · [d], men ikke riktig. */
private fun snufeil(a: Broktall, b: Broktall, c: Broktall, d: Broktall): String? {
    val snudd = b.snudd() ?: return null
    val foersteStaar = c.verdi == a.verdi
    val foersteSnudd = c.verdi == a.snudd()?.verdi
    return when {
        foersteStaar && d.verdi == b.verdi -> "Det ser ut som du ikke snudde den andre brøken. Når vi gjør om deling til gange, blir $b til $snudd."
        foersteSnudd && d.verdi == b.verdi -> "Det ser ut som du snudde den første brøken. Det er den andre som skal snus: $b blir til $snudd."
        foersteSnudd && d.verdi == snudd.verdi -> "Det ser ut som du snudde begge brøkene. Det er bare den andre som skal snus."
        foersteStaar -> "Når vi snur $b, får vi $snudd, ikke $d."
        d.verdi == snudd.verdi -> "Den første brøken skal ikke endres. Den er $a, ikke $c."
        else -> "Den første brøken skal ikke endres, og den andre skal snus. Da får vi $a · $snudd."
    }
}

private fun sumfeil(forrige: Uttrykk, svar: Broktall): String? {
    val (a, b) = forrige.ledd
    val n = a.nevner ?: return null
    val m = b.nevner ?: return null
    val pluss = forrige.tegn[0] == '+'
    val tegn = forrige.tegn[0]
    fun regn(x: Int, y: Int) = if (pluss) x + y else x - y
    val (u, v) = svar
    if (n != m) {
        if (v == null || v % n != 0 || v % m != 0) return "Vi må finne fellesnevneren først. $forrige er ikke lik $svar."
        val (x, y) = a.teller * (v / n) to b.teller * (v / m)
        return "Nevneren $v kan brukes, men da blir det $x/$v $tegn $y/$v = ${regn(x, y)}/$v, ikke $svar."
    }
    val riktig = regn(a.teller, b.teller)
    val motsatt = if (pluss) a.teller - b.teller else a.teller + b.teller
    return when {
        v == n && u == motsatt -> "Det ser ut som du ${if (pluss) "trakk fra" else "la sammen"}. Her står det ${navnPaaTegn(tegn)}: ${a.teller} $tegn ${b.teller} = $riktig."
        v == n -> "${a.teller} $tegn ${b.teller} = $riktig, ikke $u."
        u == riktig && v == null -> "Telleren er riktig, men nevneren mangler. Den skal være $n."
        u == riktig && pluss && v == 2 * n -> "Det ser ut som du la sammen nevnerne også. Nevneren sier hvor store delene er, og den endrer seg ikke. Svaret blir $riktig/$n."
        else -> "Nevnerne er like, så vi regner med tellerne og beholder nevneren $n. ${a.teller} $tegn ${b.teller} = $riktig, så svaret blir $riktig/$n."
    }
}

private fun produktfeil(forrige: Uttrykk, svar: Broktall): String? {
    val deling = forrige.tegn[0] == ':'
    val a = forrige.ledd[0]
    val b = if (deling) forrige.ledd[1].snudd() ?: return null else forrige.ledd[1]
    val (n, m) = (a.nevner ?: return null) to (b.nevner ?: return null)
    val teller = a.teller * b.teller
    val nevner = n * m
    val (u, v) = svar
    return when {
        deling -> "Når vi deler med en brøk, snur vi den og ganger: $a · $b = $teller/$nevner."
        u == teller && v != null -> "Telleren er riktig. Nevner gange nevner er $n · $m = $nevner, ikke $v."
        v == nevner -> "Nevneren er riktig. Teller gange teller er ${a.teller} · ${b.teller} = $teller, ikke $u."
        else -> "Teller gange teller er ${a.teller} · ${b.teller} = $teller. Nevner gange nevner er $n · $m = $nevner. Da får vi $teller/$nevner."
    }
}

/** Hint til neste steg etter en riktig linje. Null når svaret er ferdig forkortet. */
internal fun brokhint(etter: Uttrykk): Linjehint? {
    if (etter.ledd.size == 1) {
        val (p, n) = etter.ledd[0]
        val faktor = storsteFellesFaktor(p, n ?: return null)
        return when {
            n == faktor -> Linjehint("Hvor mange ganger går $n i $p?", "$p/$n er det samme som $p : $n. Da får du et helt tall, og nevneren kan stå tom.")
            faktor > 1 -> Linjehint("Finnes det et tall som går opp i både $p og $n?", "$faktor går opp i begge. Del telleren og nevneren med $faktor.")
            else -> null
        }
    }
    val (a, b) = etter.ledd
    val (n, m) = a.nevner to b.nevner
    if (etter.ledd.size > 2 || n == null || m == null) {
        return Linjehint("Hva kan du regne ut først?", "Regn ut ett regnetegn om gangen. Gange og deling kommer før pluss og minus.")
    }
    return when (val tegn = etter.tegn[0]) {
        '·' -> Linjehint(
            "Hva gjør du med tellerne, og hva gjør du med nevnerne, når du ganger brøker?",
            "Teller gange teller: ${a.teller} · ${b.teller}. Nevner gange nevner: $n · $m.",
        )
        ':' -> Linjehint("Hvordan kan du gjøre om delingen til gange?", "Snu den andre brøken: $b blir ${b.snudd()}. Så ganger du.")
        else -> if (n == m) {
            Linjehint("Nevnerne er like. Hva gjør du med tellerne?", "Regn ${a.teller} $tegn ${b.teller}, og behold nevneren $n.")
        } else {
            val felles = minsteFellesnevner(n, m)
            Linjehint("Hvilket tall går både $n og $m opp i?", "Fellesnevneren er $felles. Utvid brøkene så begge får nevneren $felles.")
        }
    }
}
