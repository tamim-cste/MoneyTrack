package com.moneytrack.app.data

import com.moneytrack.app.notify.BudgetNotifier
import com.moneytrack.app.util.Dates
import com.moneytrack.app.util.Fmt
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

/**
 * Single entry point for all data + business rules. UI never touches DAOs directly,
 * so you can later swap in cloud sync / backup without touching screens.
 */
class Repository(
    db: AppDatabase,
    val settings: SettingsStore,
    private val notifier: BudgetNotifier
) {
    private val cd = db.categoryDao()
    private val td = db.txnDao()

    val categories: Flow<List<Category>> = cd.observeActive()
    val categoryMap: Flow<Map<Long, Category>> = cd.observeAll().map { l -> l.associateBy { it.id } }
    val allCategories: Flow<List<Category>> = cd.observeAll()
    val balance: Flow<Double> = td.observeBalance()

    fun txns(from: Long, to: Long) = td.observeRange(from, to)
    fun recent(n: Int) = td.observeRecent(n)
    suspend fun getTxn(id: Long) = td.get(id)

    suspend fun saveTxn(t: Txn) {
        val id = if (t.id == 0L) td.insert(t) else { td.update(t); t.id }
        if (t.kind == Kind.EXPENSE) checkBudget(t.copy(id = id))
    }

    suspend fun deleteTxn(t: Txn) = td.delete(t)

    suspend fun saveCategory(c: Category) {
        if (c.id == 0L) cd.insert(c) else cd.update(c)
    }

    /** Keeps history intact: used categories are archived, unused ones are deleted. */
    suspend fun removeCategory(c: Category) {
        if (cd.usage(c.id) > 0) cd.update(c.copy(archived = true)) else cd.delete(c)
    }

    suspend fun seedIfEmpty() {
        if (cd.count() > 0) return
        val e = Kind.EXPENSE
        val c = Kind.CREDIT
        cd.insertAll(
            listOf(
                Category(name = "Metro / Transport", emoji = "\uD83D\uDE87", kind = e),
                Category(name = "Internet Bill", emoji = "\uD83C\uDF10", kind = e),
                Category(name = "Lunch", emoji = "\uD83C\uDF71", kind = e),
                Category(name = "Groceries", emoji = "\uD83D\uDED2", kind = e),
                Category(name = "Mobile Recharge", emoji = "\uD83D\uDCF1", kind = e),
                Category(name = "Utilities", emoji = "\uD83D\uDCA1", kind = e),
                Category(name = "Health", emoji = "\uD83D\uDC8A", kind = e),
                Category(name = "Shopping", emoji = "\uD83D\uDECD\uFE0F", kind = e),
                Category(name = "Other", emoji = "\uD83D\uDCE6", kind = e),
                Category(name = "Salary", emoji = "\uD83D\uDCBC", kind = c),
                Category(name = "From Someone", emoji = "\uD83E\uDD1D", kind = c),
                Category(name = "Refund", emoji = "\u21A9\uFE0F", kind = c),
                Category(name = "Other Income", emoji = "\uD83D\uDCB0", kind = c)
            )
        )
    }

    // ---------- Limit alerts ----------
    private suspend fun checkBudget(t: Txn) {
        val cat = cd.get(t.categoryId) ?: return
        cat.weeklyLimit?.takeIf { it > 0 }?.let { limit ->
            val (from, to) = Dates.weekRange(LocalDate.now())
            if (t.dateMillis in from..to) evaluate(cat, "week", td.spent(cat.id, from, to), limit, 0)
        }
        cat.monthlyLimit?.takeIf { it > 0 }?.let { limit ->
            val (from, to) = Dates.monthRange(YearMonth.now())
            if (t.dateMillis in from..to) evaluate(cat, "month", td.spent(cat.id, from, to), limit, 1)
        }
    }

    private fun evaluate(cat: Category, period: String, spent: Double, limit: Double, slot: Int) {
        val cur = settings.currency
        val warn = settings.warnPercent
        val notifId = 1000 + cat.id.toInt() * 2 + slot   // one live notification per category+period
        when {
            spent > limit -> notifier.show(
                notifId,
                "${cat.emoji} ${cat.name}: $period limit crossed",
                "Spent ${Fmt.money(spent, cur)} of ${Fmt.money(limit, cur)} this $period " +
                    "(over by ${Fmt.money(spent - limit, cur)})."
            )
            spent >= limit * warn / 100.0 -> notifier.show(
                notifId,
                "${cat.emoji} ${cat.name}: nearing $period limit",
                "${(spent / limit * 100).toInt()}% used - ${Fmt.money(spent, cur)} of ${Fmt.money(limit, cur)} this $period."
            )
        }
    }
}
