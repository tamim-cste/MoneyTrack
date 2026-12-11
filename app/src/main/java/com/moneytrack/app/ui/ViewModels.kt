package com.moneytrack.app.ui

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.app.AppContainer
import com.moneytrack.app.MoneyApp
import com.moneytrack.app.data.*
import com.moneytrack.app.util.Dates
import com.moneytrack.app.util.Fmt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth

@Composable
inline fun <reified T : ViewModel> appVm(crossinline build: (AppContainer) -> T): T {
    val container = (LocalContext.current.applicationContext as MoneyApp).container
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <V : ViewModel> create(modelClass: Class<V>): V = build(container) as V
    })
}

private fun <T> Flow<T>.hot(scope: kotlinx.coroutines.CoroutineScope, initial: T) =
    stateIn(scope, SharingStarted.WhileSubscribed(5000), initial)

// ---------------- Home ----------------
class HomeVm(repo: Repository) : ViewModel() {
    data class BudgetRow(val cat: Category, val weekSpent: Double, val monthSpent: Double)
    data class State(
        val balance: Double = 0.0,
        val monthCredit: Double = 0.0,
        val monthExpense: Double = 0.0,
        val budgets: List<BudgetRow> = emptyList(),
        val recent: List<Txn> = emptyList(),
        val cats: Map<Long, Category> = emptyMap()
    )

    private val month = Dates.monthRange(YearMonth.now())
    private val week = Dates.weekRange(LocalDate.now())

    val state: StateFlow<State> = combine(
        repo.balance,
        repo.txns(month.first, month.second),
        repo.txns(week.first, week.second),
        repo.allCategories,
        repo.recent(8)
    ) { bal, m, w, cats, rec ->
        fun spent(list: List<Txn>, id: Long) =
            list.filter { it.kind == Kind.EXPENSE && it.categoryId == id }.sumOf { it.amount }
        val rows = cats.filter {
            !it.archived && it.kind == Kind.EXPENSE && (it.weeklyLimit != null || it.monthlyLimit != null)
        }.map { BudgetRow(it, spent(w, it.id), spent(m, it.id)) }
        State(
            balance = bal,
            monthCredit = m.filter { it.kind == Kind.CREDIT }.sumOf { it.amount },
            monthExpense = m.filter { it.kind == Kind.EXPENSE }.sumOf { it.amount },
            budgets = rows,
            recent = rec,
            cats = cats.associateBy { it.id }
        )
    }.hot(viewModelScope, State())
}

// ---------------- History ----------------
class HistoryVm(repo: Repository) : ViewModel() {
    val month = MutableStateFlow(YearMonth.now())
    val filter = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val txns: StateFlow<List<Txn>> = month
        .flatMapLatest { val r = Dates.monthRange(it); repo.txns(r.first, r.second) }
        .combine(filter) { list, f -> if (f == null) list else list.filter { it.kind == f } }
        .hot(viewModelScope, emptyList())

    val cats = repo.categoryMap.hot(viewModelScope, emptyMap())
}

// ---------------- Reports ----------------
class ReportsVm(repo: Repository) : ViewModel() {
    val yearMode = MutableStateFlow(false)      // false = days of a month, true = months of a year
    val month = MutableStateFlow(YearMonth.now())

    @OptIn(ExperimentalCoroutinesApi::class)
    val txns: StateFlow<List<Txn>> = combine(yearMode, month) { y, m -> y to m }
        .flatMapLatest { (isYear, ym) ->
            val r = if (isYear) Dates.yearRange(ym.year) else Dates.monthRange(ym)
            repo.txns(r.first, r.second)
        }.hot(viewModelScope, emptyList())

    val cats = repo.categoryMap.hot(viewModelScope, emptyMap())

    fun shift(d: Long) {
        month.value = if (yearMode.value) month.value.plusYears(d) else month.value.plusMonths(d)
    }
}

// ---------------- Add / edit ----------------
class TxnFormVm(private val repo: Repository, private val id: Long, initialKind: String) : ViewModel() {
    var kind by mutableStateOf(initialKind)
    var amount by mutableStateOf("")
    var categoryId by mutableStateOf<Long?>(null)
    var purpose by mutableStateOf("")
    var place by mutableStateOf("")
    var date by mutableStateOf(LocalDate.now())
    var error by mutableStateOf<String?>(null)
    private var time: LocalTime = LocalTime.now()
    private var original: Txn? = null

    val categories = repo.categories.hot(viewModelScope, emptyList())
    val isEdit get() = id > 0

    init {
        if (id > 0) viewModelScope.launch {
            repo.getTxn(id)?.let { t ->
                original = t
                kind = t.kind
                amount = if (t.amount % 1.0 == 0.0) t.amount.toLong().toString() else t.amount.toString()
                categoryId = t.categoryId
                purpose = t.purpose
                place = t.place
                date = Dates.toDate(t.dateMillis)
                time = Dates.toTime(t.dateMillis)
            }
        }
    }

    fun save(onDone: () -> Unit) {
        val a = Fmt.parse(amount)
        if (a == null || a <= 0) { error = "Enter a valid amount"; return }
        val c = categoryId ?: run { error = "Pick a category"; return }
        error = null
        viewModelScope.launch {
            repo.saveTxn(
                Txn(
                    id = if (isEdit) id else 0,
                    kind = kind, amount = a, categoryId = c,
                    purpose = purpose.trim(), place = place.trim(),
                    dateMillis = Dates.millis(date, time)
                )
            )
            onDone()
        }
    }

    fun delete(onDone: () -> Unit) {
        val t = original ?: return
        viewModelScope.launch { repo.deleteTxn(t); onDone() }
    }
}

// ---------------- Categories ----------------
class CategoriesVm(private val repo: Repository) : ViewModel() {
    val cats = repo.categories.hot(viewModelScope, emptyList())
    fun save(c: Category) { viewModelScope.launch { repo.saveCategory(c) } }
    fun remove(c: Category) { viewModelScope.launch { repo.removeCategory(c) } }
}
