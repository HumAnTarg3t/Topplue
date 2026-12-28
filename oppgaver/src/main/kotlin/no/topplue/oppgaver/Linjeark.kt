package no.topplue.oppgaver

const val MAKS_LINJER = 6

private const val MAKS_SIFRE = 3
private const val MAKS_LEDD = 3

private val tegnnavn = mapOf('+' to "pluss", MINUS to "minus", '·' to "gange", ':' to "deling")

internal fun navnPaaTegn(tegn: Char): String = tegnnavn.getValue(tegn)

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

/** Hint 1 er et spørsmål, og hint 2 hjelper til med å regne det ut. */
internal data class Linjehint(val sporsmal: String, val tips: String)

/** Et ark der eleven skriver utregningen linje for linje. Hver linje skal være lik linja over. */
class Linjeark internal constructor(
    override val stykke: String,
    /** Forklarer hvorfor en linje ikke er lik den forrige, som er riktig. */
    internal val forklar: (forrige: Uttrykk, linje: Uttrykk) -> String,
    /** Hint til hva man gjør etter en riktig linje. Null når det ikke er mer å regne ut. */
    internal val hint: (forrige: Uttrykk) -> Linjehint?,
) : Ark {
    internal val start: Uttrykk = checkNotNull(lesUttrykk(stykke)) { "Kan ikke lese $stykke" }
    override val veiledning = "Skriv utregningen, og trykk på = for ny linje. Den siste linja er svaret."

    override fun tomt() = Linjeutregning(this)
}

/** Det eleven har skrevet på linjearket. */
data class Linjeutregning(
    override val ark: Linjeark,
    val linjer: List<String> = listOf(""),
    /** Linja eleven skriver på. */
    val valgt: Int = 0,
    override val antallHint: Int = 0,
    /** Tekstene i hintet. Tom når det ikke vises noe hint, eller når utregningen er ferdig. */
    val hinttekster: List<String> = emptyList(),
    override val brukteHjelp: Boolean = false,
) : Utregning {
    private val brukte get() = linjer.filter { it.isNotEmpty() }

    /** Er en linje ikke skrevet ferdig, er det den vi får her. Da regnes svaret som uferdig. */
    override val svar: String get() = brukte.firstOrNull { lesUttrykk(it) == null } ?: brukte.lastOrNull().orEmpty()

    override val harMellomregning: Boolean get() = brukte.size > 1

    override val feil: Regnefeil?
        get() = foersteFeil()?.let { (nr, forrige, linje) -> Regnefeil(listOf(Rute(nr, 0)), ark.forklar(forrige, linje)) }

    /** Den første linja som ikke er lik oppgaven, sammen med den siste riktige før den. */
    private fun foersteFeil(): Triple<Int, Uttrykk, Uttrykk>? {
        var forrige = ark.start
        for ((nr, tekst) in linjer.withIndex()) {
            val linje = lesUttrykk(tekst) ?: continue
            if (linje.verdi != ark.start.verdi) return Triple(nr, forrige, linje)
            forrige = linje
        }
        return null
    }

    override fun tast(tegn: Char): Linjeutregning {
        val linje = linjer[valgt]
        val ledd = linje.takeLastWhile { it !in tegnnavn }
        val tall = ledd.substringAfter('/')
        val ny = when {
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
        return medLinje(ny)
    }

    /** Sletter det siste tegnet, eller hele linja når den er tom. */
    override fun slett(): Linjeutregning = when {
        linjer[valgt].isNotEmpty() -> medLinje(linjer[valgt].dropLast(1))
        linjer.size > 1 -> copy(linjer = linjer.filterIndexed { nr, _ -> nr != valgt }, valgt = maxOf(valgt - 1, 0)).utenHint()
        else -> this
    }

    /** Går til neste linje, og lager den hvis den ikke finnes. */
    fun nyLinje(): Linjeutregning = when {
        lesUttrykk(linjer[valgt]) == null -> this
        valgt < linjer.lastIndex -> velg(valgt + 1)
        linjer.size == MAKS_LINJER -> this
        else -> copy(linjer = linjer + "", valgt = linjer.size).utenHint()
    }

    fun velg(linje: Int): Linjeutregning = if (linje == valgt || linje !in linjer.indices) this else copy(valgt = linje).utenHint()

    /** Hintet gjelder den første gale linja. Er alt riktig så langt, gjelder det neste steg. */
    override fun visHint(): Linjeutregning {
        if (antallHint > 0) return copy(antallHint = HINT_PER_STEG)
        val gal = foersteFeil()
        val uferdig = linjer.indexOfFirst { it.isNotEmpty() && lesUttrykk(it) == null }
        if (gal != null && (uferdig == -1 || gal.first < uferdig)) {
            val hint = ark.hint(gal.second) ?: Linjehint("Linja over er ferdig regnet ut.", "Slett denne linja.")
            return copy(valgt = gal.first).medHint(hint.copy(sporsmal = "Se på denne linja en gang til. ${hint.sporsmal}"))
        }
        val riktige = linjer.take(if (uferdig == -1) linjer.size else uferdig)
        val siste = riktige.indexOfLast { it.isNotEmpty() }
        val hint = ark.hint(if (siste == -1) ark.start else lesUttrykk(riktige[siste])!!)
            ?: return copy(antallHint = HINT_PER_STEG, hinttekster = emptyList(), brukteHjelp = true)
        // Det neste steget skrives på linja etter den siste riktige.
        val paaNeste = when {
            siste + 1 < linjer.size -> copy(valgt = siste + 1)
            linjer.size < MAKS_LINJER -> copy(linjer = linjer + "", valgt = linjer.size)
            else -> this
        }
        return paaNeste.medHint(hint)
    }

    private fun medHint(hint: Linjehint) = copy(antallHint = 1, hinttekster = listOf(hint.sporsmal, hint.tips), brukteHjelp = true)

    private fun utenHint() = copy(antallHint = 0, hinttekster = emptyList())

    /** Et hint om neste steg blir stående mens eleven skriver. Var utregningen ferdig, gjelder hintet ikke lenger. */
    private fun medLinje(ny: String): Linjeutregning {
        val endret = copy(linjer = linjer.mapIndexed { nr, l -> if (nr == valgt) ny else l })
        return if (hinttekster.isEmpty()) endret.utenHint() else endret
    }
}

/** En linje slik den skal vises, med mellomrom rundt regnetegnene. Mangler nevneren, vises en tom plass. */
fun visLinje(linje: String, tomPlass: Char): String =
    linje.map { if (it in tegnnavn) " $it " else "$it" }.joinToString("") + if (linje.endsWith('/')) "$tomPlass" else ""
