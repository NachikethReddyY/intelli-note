package com.intellinote.engine.expenses

import com.intellinote.engine.currency.CurrencyCatalog
import com.intellinote.engine.currency.CurrencyInfo
import java.math.BigDecimal
import java.util.Currency

data class Payment(
    val payer: String,
    val amount: BigDecimal,
    val day: String?,
    val description: String,
    val split: Int,
)

data class PersonBalance(val name: String, val paid: BigDecimal, val share: BigDecimal) {
    /** Positive balances are owed to the payer. */
    val balance: BigDecimal get() = paid - share
}

data class ExpenseLedger(
    val currency: CurrencyInfo,
    val payments: List<Payment>,
    val people: List<PersonBalance>,
) {
    val total: BigDecimal = payments.sumOf { it.amount }
}

data class ExpenseBook(
    val ledgers: List<ExpenseLedger>,
    val issues: List<String>,
    val hasGuests: Boolean,
)

/**
 * A payment looks like "William + $20 / 6". A People line names the group from that point
 * onwards. Before the first People line, infer the group from payers and fill empty slots
 * with guests. Money stays in its original currency even when exchange rates change.
 */
object ExpenseParser {
    private val people = Regex("""^People\s*:\s*(.*)$""", RegexOption.IGNORE_CASE)
    private val name = Regex("""[\p{L}][\p{L}\p{M}\d .'’_-]*""")
    private val spaces = Regex("""\s+""")
    private val date = Regex(
        """(?:\d{1,2}\s+\p{L}{3,12}|\p{L}{3,12}\s+\d{1,2})(?:,?\s+\d{4})?|\d{1,4}[-/.]\d{1,2}[-/.]\d{1,4}""",
    )
    private val entry = Regex(
        """([^+]+)\+\s*([^\s\d]*)\s*([\d,.]+)\s*([^\s\d/÷=]*)\s*[/÷]\s*(\d+)\s*=?""",
    )
    private val money = Regex("""(?:\d+|\d{1,3}(?:,\d{3})+)(?:\.\d+)?""")
    private val currencies = buildMap {
        for (currency in CurrencyCatalog.currencies) {
            for (alias in currency.extraExactNames + currency.symbol + currency.code) {
                put(alias.lowercase(), currency)
            }
        }
    }

    private data class Entry(
        val line: Int, val currency: CurrencyInfo, val payment: Payment, val group: List<String>?,
    )

    fun isPaymentLine(text: String): Boolean = entry.matches(text.trim())

    fun parse(text: String): ExpenseBook {
        val lines = text.lines()
        val issues = mutableListOf<String>()
        val entries = mutableListOf<Entry>()
        val names = mutableMapOf<String, String>()
        fun display(raw: String): String {
            val clean = raw.trim().replace(spaces, " ")
            return names.getOrPut(clean.lowercase()) { clean }
        }

        var group: List<String>? = null
        var day: String? = null
        lines.forEachIndexed { index, raw ->
            val line = raw.trim()
            val header = line.trimStart('#').trim()
            val definition = people.matchEntire(header)
            if (definition != null) {
                val roster = definition.groupValues[1].split(',').map(::display)
                if (roster.any { !name.matches(it) } || roster.distinct().size != roster.size) {
                    issues += "Line ${index + 1} needs distinct names separated by commas."
                }
                group = roster
                return@forEachIndexed
            }
            if (line.startsWith('#') || date.matches(line)) {
                day = header
                return@forEachIndexed
            }
            if ('+' !in line) return@forEachIndexed
            val match = entry.matchEntire(line.substringBefore("//").trim()) ?: return@forEachIndexed
            val (label, prefix, number, suffix, count) = match.destructured
            if (!name.matches(label.trim()) || prefix.isNotEmpty() && suffix.isNotEmpty()) return@forEachIndexed
            val currency = currencies[(prefix + suffix).lowercase()] ?: return@forEachIndexed
            val split = count.toIntOrNull()
            // Bound automatically generated guest lists for accidental input like "/999999999".
            if (split == null || split !in 1..10_000) {
                issues += "Line ${index + 1} needs a split between 1 and 10,000."
                return@forEachIndexed
            }
            val places = Currency.getInstance(currency.code).defaultFractionDigits
            val amount = if (money.matches(number)) number.replace(",", "").toBigDecimalOrNull() else null
            if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > places) {
                issues += "Line ${index + 1} needs a positive ${currency.code} amount with up to $places decimal places."
                return@forEachIndexed
            }
            val description = line.substringAfter("//", "").trim().ifEmpty {
                lines.getOrNull(index + 1)?.trim()?.takeIf { it.startsWith('-') }?.drop(1)?.trim().orEmpty()
            }
            val payment = Payment(display(label), amount.setScale(places), day, description, split)
            entries += Entry(index + 1, currency, payment, group)
        }
        if (entries.isEmpty() && issues.isEmpty()) return ExpenseBook(emptyList(), emptyList(), false)
        val payers = entries.filter { it.group == null }.map { it.payment.payer }.distinct()
        val inferred = mutableMapOf<Int, List<String>>()
        val ledgers = entries.groupBy { it.currency }.map { (currency, transactions) ->
            val paid = linkedMapOf<String, BigDecimal>()
            val shares = mutableMapOf<String, BigDecimal>()
            val byGroup = mutableMapOf<List<String>, BigDecimal>()
            for ((line, _, payment, explicit) in transactions) {
                val roster = explicit ?: inferred.getOrPut(payment.split) {
                    val members = payers.toMutableList()
                    var guest = 1
                    while (members.size < payment.split) {
                        val label = "Guest ${guest++}"
                        if (label.lowercase() !in names) members.add(label)
                    }
                    members
                }
                if (roster.size != payment.split || payment.payer !in roster) {
                    issues += "Line $line needs a People list of ${payment.split} including ${payment.payer}."
                    continue
                }
                paid[payment.payer] = paid.getOrDefault(payment.payer, BigDecimal.ZERO) + payment.amount
                byGroup[roster] = byGroup.getOrDefault(roster, BigDecimal.ZERO) + payment.amount
            }

            // Pool payments first so rounding can never lose a cent or systematically round
            // every purchase against the same person. Distribute the final remainder in list order.
            for ((roster, amount) in byGroup) {
                val unit = amount.ulp()
                val (whole, remainder) = amount.unscaledValue().divideAndRemainder(roster.size.toBigInteger())
                val share = BigDecimal(whole, amount.scale())
                roster.forEachIndexed { index, person ->
                    val extra = if (index < remainder.toInt()) unit else BigDecimal.ZERO
                    shares[person] = shares.getOrDefault(person, BigDecimal.ZERO) + share + extra
                }
            }
            val balances = shares.map { (person, share) ->
                PersonBalance(person, paid[person] ?: BigDecimal.ZERO.setScale(share.scale()), share)
            }
            ExpenseLedger(currency, transactions.map { it.payment }, balances)
        }
        return ExpenseBook(ledgers, issues, inferred.keys.any { it > payers.size })
    }
}
