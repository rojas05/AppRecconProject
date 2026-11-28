package com.rojasdev.apprecconproject.domain.model


/** Legacy limit: AlertAddPriceWork refuses a new work price once 5 active ones exist. */
const val WORK_PRICE_LIMIT = 5

fun canAddWorkPrice(activeWorkPrices: Int) = activeWorkPrices < WORK_PRICE_LIMIT

fun remainingWorkPrices(activeWorkPrices: Int) = (WORK_PRICE_LIMIT - activeWorkPrices).coerceAtLeast(0)

enum class PriceKind { WITH_FEEDING, WITHOUT_FEEDING, WORK }

/** "yes"/"no" are the per-kilo prices; any other name is a jornal activity. */
val PriceSetting.kind: PriceKind
    get() = when (name) {
        "yes" -> PriceKind.WITH_FEEDING
        "no" -> PriceKind.WITHOUT_FEEDING
        else -> PriceKind.WORK
    }

/**
 * One price over time. [endDate] is the day before the next price with the same name started
 * (null for the latest); [rise] is the change against the previous price (null for the first one).
 */
data class PriceHistoryEntry(val price: PriceSetting, val endDate: String?, val rise: Int?) {
    val isCurrent: Boolean get() = price.status == "active"
}

data class PriceMonth(val key: String, val entries: List<PriceHistoryEntry>)

enum class PriceFilter { ALL, COLLECTION, LABOR }

/** "yyyy-MM-dd" of the day before [date] ("yyyy-MM-dd..."). */
fun dayBefore(date: String): String = parseDay(date).minusDays(1).toIso()

/** Active + archived prices -> history entries, newest first. */
fun buildPriceHistory(prices: List<PriceSetting>): List<PriceHistoryEntry> =
    prices.groupBy { it.name }.values.flatMap { sameName ->
        val ordered = sameName.sortedWith(compareBy({ it.date }, { it.id ?: 0 }))
        ordered.mapIndexed { i, price ->
            PriceHistoryEntry(
                price = price,
                endDate = ordered.getOrNull(i + 1)?.let { dayBefore(it.date) },
                rise = ordered.getOrNull(i - 1)?.let { price.cost - it.cost }
            )
        }
    }.sortedWith(compareByDescending<PriceHistoryEntry> { it.price.date }.thenByDescending { it.price.id ?: 0 })

/** Groups newest-first [entries] by the month the price started ("yyyy-MM"). */
fun groupByMonth(entries: List<PriceHistoryEntry>): List<PriceMonth> =
    entries.groupBy { it.price.date.take(7) }.map { (key, list) -> PriceMonth(key, list) }

fun List<PriceHistoryEntry>.filterBy(filter: PriceFilter): List<PriceHistoryEntry> = when (filter) {
    PriceFilter.ALL -> this
    PriceFilter.COLLECTION -> filter { it.price.kind != PriceKind.WORK }
    PriceFilter.LABOR -> filter { it.price.kind == PriceKind.WORK }
}

// ---- V18 keypad ----

const val PRICE_MAX_DIGITS = 8
const val KEY_BACKSPACE = "<"

/** Applies a keypad key ("0".."9", "000" or [KEY_BACKSPACE]) to the typed digits. */
fun keypadInput(current: String, key: String): String {
    if (key == KEY_BACKSPACE) return current.dropLast(1)
    if (current.isEmpty() && key.all { it == '0' }) return current
    return (current + key).takeIf { it.length <= PRICE_MAX_DIGITS } ?: current
}

/** The typed digits as a price, or null while empty or zero. */
fun parsePrice(input: String): Int? = input.toIntOrNull()?.takeIf { it > 0 }

/** Text-field input of a price: digits only. */
fun priceDigits(input: String): String = input.filter { it.isDigit() }.take(7)

/** The app cannot register a collection without both per-kilo prices (legacy AlertSettings rule). */
fun needsPriceSetup(withFeeding: Int?, withoutFeeding: Int?): Boolean =
    (withFeeding ?: 0) <= 0 || (withoutFeeding ?: 0) <= 0

/** Theme chosen in V10. */
enum class ThemeMode(val key: String) {
    SYSTEM("system"), LIGHT("light"), DARK("dark");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}
