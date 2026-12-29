package no.topplue.oppgaver

/** Hint 1 er et spørsmål, og hint 2 hjelper til med å regne det ut. */
internal data class Linjehint(val sporsmal: String, val tips: String)

/** Hvilke taster eleven trenger på et linjeark. */
enum class Linjetaster { BROK, LIKNING, ULIKHET, GAMMEL_PRIS }

/** Et ark der eleven skriver utregningen linje for linje. En linje er teksten eleven har tastet, uten mellomrom. */
abstract class Linjeark internal constructor() : Ark {
    abstract val taster: Linjetaster

    /** Linja vi begynner med. Tom når eleven må sette opp stykket selv. */
    internal abstract val start: String
    internal abstract val maksLinjer: Int

    /** Beskjeden når den siste linja ikke er et ferdig svar. */
    internal abstract val uferdigSvar: String

    /** Linja etter et tastetrykk. Tegn som ikke passer inn, blir ikke med. */
    internal abstract fun skriv(linje: String, tegn: Char): String

    /** Sann når linja er skrevet ferdig, så den kan leses. */
    internal abstract fun erFerdig(linje: String): Boolean

    internal open fun uferdigLinje(linje: String): String = "En av linjene er ikke skrevet ferdig."

    internal abstract fun erRiktig(linje: String): Boolean

    /** Usann for riktige regnestykker som bare er kladd. Da regner vi videre fra linja før. */
    internal open fun erSteg(linje: String): Boolean = true

    /** Forklarer hvorfor linja er gal, når [forrige] er det siste riktige steget. */
    internal abstract fun forklar(forrige: String, linje: String): String

    /** Hint til hva man gjør etter et riktig steg. Null når det ikke er mer å regne ut. */
    internal abstract fun hint(forrige: String): Linjehint?

    /** Hint til en linje som er gal. */
    internal open fun hintTilFeil(forrige: String, linje: String): Linjehint =
        hint(forrige) ?: Linjehint("Linja over er ferdig regnet ut.", "Slett denne linja.")

    /** Svaret i den siste linja, slik oppgaven leser det. */
    internal open fun svaret(linje: String): String = linje

    /** Linja slik den skal vises. [tomPlass] står der eleven mangler et tall. */
    abstract fun vis(linje: String, tomPlass: Char): String

    override fun tomt() = Linjeutregning(this)

    override fun hentFram(tekst: String): Linjeutregning {
        val (valgt, hjelp, skrevet) = tekst.split(";")
        val linjer = skrevet.split("|").take(maksLinjer)
        return Linjeutregning(this, linjer, valgt.toInt().coerceIn(linjer.indices), brukteHjelp = hjelp.toBooleanStrict())
    }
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
    override val svar: String get() = brukte.firstOrNull { !ark.erFerdig(it) } ?: brukte.lastOrNull()?.let(ark::svaret).orEmpty()

    /** Hva som mangler når svaret er uferdig. */
    val mangel: String get() = brukte.firstOrNull { !ark.erFerdig(it) }?.let(ark::uferdigLinje) ?: ark.uferdigSvar

    override val harMellomregning: Boolean get() = brukte.size > 1

    override val feil: Regnefeil?
        get() = foersteFeil()?.let { (nr, forrige) -> Regnefeil(listOf(Rute(nr, 0)), ark.forklar(forrige, linjer[nr])) }

    /** Nummeret på den første gale linja, og det siste riktige steget før den. */
    private fun foersteFeil(): Pair<Int, String>? {
        for ((nr, linje) in linjer.withIndex()) {
            if (linje.isNotEmpty() && ark.erFerdig(linje) && !ark.erRiktig(linje)) return nr to stegFoer(nr)
        }
        return null
    }

    /** Det siste steget før linje [nr], når linjene før den er riktige. */
    private fun stegFoer(nr: Int): String = linjer.take(nr).lastOrNull { it.isNotEmpty() && ark.erFerdig(it) && ark.erSteg(it) } ?: ark.start

    override fun tast(tegn: Char): Linjeutregning = medLinje(ark.skriv(linjer[valgt], tegn))

    /** Sletter det siste tegnet, eller hele linja når den er tom. */
    override fun slett(): Linjeutregning = when {
        linjer[valgt].isNotEmpty() -> medLinje(linjer[valgt].dropLast(1))
        linjer.size > 1 -> copy(linjer = linjer.filterIndexed { nr, _ -> nr != valgt }, valgt = maxOf(valgt - 1, 0)).utenHint()
        else -> this
    }

    /** Går til neste linje, og lager den hvis den ikke finnes. */
    fun nyLinje(): Linjeutregning = when {
        !ark.erFerdig(linjer[valgt]) -> this
        valgt < linjer.lastIndex -> velg(valgt + 1)
        linjer.size == ark.maksLinjer -> this
        else -> copy(linjer = linjer + "", valgt = linjer.size).utenHint()
    }

    fun velg(linje: Int): Linjeutregning = if (linje == valgt || linje !in linjer.indices) this else copy(valgt = linje).utenHint()

    /** Hintet gjelder den første gale linja. Er alt riktig så langt, gjelder det neste steg. */
    override fun visHint(): Linjeutregning {
        if (antallHint > 0) return copy(antallHint = HINT_PER_STEG)
        val gal = foersteFeil()
        val uferdig = linjer.indexOfFirst { it.isNotEmpty() && !ark.erFerdig(it) }.let { if (it == -1) linjer.size else it }
        if (gal != null && gal.first < uferdig) {
            val hint = ark.hintTilFeil(gal.second, linjer[gal.first])
            return copy(valgt = gal.first).medHint(hint.copy(sporsmal = "Se på denne linja en gang til. ${hint.sporsmal}"))
        }
        val siste = linjer.take(uferdig).indexOfLast { it.isNotEmpty() }
        val hint = ark.hint(stegFoer(uferdig)) ?: return copy(antallHint = HINT_PER_STEG, hinttekster = emptyList(), brukteHjelp = true)
        // Det neste steget skrives på linja etter den siste riktige.
        val paaNeste = when {
            siste + 1 < linjer.size -> copy(valgt = siste + 1)
            linjer.size < ark.maksLinjer -> copy(linjer = linjer + "", valgt = linjer.size)
            else -> this
        }
        return paaNeste.medHint(hint)
    }

    override fun tilTekst(): String = "$valgt;$brukteHjelp;${linjer.joinToString("|")}"

    private fun medHint(hint: Linjehint) = copy(antallHint = 1, hinttekster = listOf(hint.sporsmal, hint.tips), brukteHjelp = true)

    private fun utenHint() = copy(antallHint = 0, hinttekster = emptyList())

    /** Et hint om neste steg blir stående mens eleven skriver. Var utregningen ferdig, gjelder hintet ikke lenger. */
    private fun medLinje(ny: String): Linjeutregning {
        val endret = copy(linjer = linjer.mapIndexed { nr, l -> if (nr == valgt) ny else l })
        return if (hinttekster.isEmpty()) endret.utenHint() else endret
    }
}
