@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.moneytrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moneytrack.app.data.Kind
import com.moneytrack.app.ui.*
import com.moneytrack.app.ui.theme.CreditGreen
import com.moneytrack.app.ui.theme.ExpenseRed
import com.moneytrack.app.util.Dates
import com.moneytrack.app.util.Fmt
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private data class PeriodRow(val label: String, val expense: Double, val credit: Double)

@Composable
fun ReportsScreen() {
    val vm = appVm { ReportsVm(it.repo) }
    val yearMode by vm.yearMode.collectAsStateWithLifecycle()
    val ym by vm.month.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()
    val cur = LocalCurrency.current

    val expenses = remember(txns) { txns.filter { it.kind == Kind.EXPENSE } }
    val credits = remember(txns) { txns.filter { it.kind == Kind.CREDIT } }
    val totalExp = expenses.sumOf { it.amount }
    val totalCr = credits.sumOf { it.amount }

    val periods = remember(txns, yearMode, ym) {
        val slots = if (yearMode) 12 else ym.lengthOfMonth()
        fun slot(ms: Long): Int {
            val d = Dates.toDate(ms)
            return if (yearMode) d.monthValue else d.dayOfMonth
        }
        (1..slots).map { k ->
            val inSlot = txns.filter { slot(it.dateMillis) == k }
            val label = if (yearMode) Month.of(k).getDisplayName(TextStyle.SHORT, Locale.getDefault())
            else ym.atDay(k).format(DateTimeFormatter.ofPattern("EEE, dd MMM", Locale.getDefault()))
            PeriodRow(
                label,
                inSlot.filter { it.kind == Kind.EXPENSE }.sumOf { it.amount },
                inSlot.filter { it.kind == Kind.CREDIT }.sumOf { it.amount }
            )
        }
    }
    val byCategory = remember(expenses) {
        expenses.groupBy { it.categoryId }.map { it.key to it.value.sumOf { t -> t.amount } }
            .sortedByDescending { it.second }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Reports") }) }) { pad ->
        LazyColumn(
            Modifier.padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = !yearMode, onClick = { vm.yearMode.value = false }, label = { Text("Daily (by month)") })
                    FilterChip(selected = yearMode, onClick = { vm.yearMode.value = true }, label = { Text("Monthly (by year)") })
                }
            }
            item {
                Switcher(
                    if (yearMode) ym.year.toString() else Dates.monthTitle(ym),
                    onPrev = { vm.shift(-1) }, onNext = { vm.shift(1) }
                )
            }
            item {
                Card {
                    Row(Modifier.fillMaxWidth().padding(16.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Spent", style = MaterialTheme.typography.labelMedium)
                            Text(Fmt.money(totalExp, cur), color = ExpenseRed, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Credit", style = MaterialTheme.typography.labelMedium)
                            Text(Fmt.money(totalCr, cur), color = CreditGreen, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Net", style = MaterialTheme.typography.labelMedium)
                            Text(Fmt.money(totalCr - totalExp, cur), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                Card {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle(if (yearMode) "Spending per month" else "Spending per day")
                        Spacer(Modifier.height(12.dp))
                        BarChart(periods.map { it.expense })
                        Spacer(Modifier.height(4.dp))
                        if (yearMode) {
                            Row(Modifier.fillMaxWidth()) {
                                "JFMAMJJASOND".forEach {
                                    Text(it.toString(), Modifier.weight(1f), textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("1", style = MaterialTheme.typography.labelSmall)
                                Text(periods.size.toString(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            item { SectionTitle("Where the money went") }
            if (byCategory.isEmpty()) item { Card { Empty("No expenses in this period.") } }
            else item {
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        byCategory.forEach { (id, sum) ->
                            val c = cats[id]
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text((c?.emoji ?: "") + " " + (c?.name ?: "Unknown"))
                                    Text(Fmt.money(sum, cur), fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (sum / totalExp).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { SectionTitle(if (yearMode) "Month by month" else "Day by day") }
            val active = periods.filter { it.expense > 0 || it.credit > 0 }.reversed()
            if (active.isEmpty()) item { Card { Empty("Nothing recorded.") } }
            else item {
                Card {
                    Column {
                        active.forEach { r ->
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(r.label, Modifier.weight(1f))
                                if (r.credit > 0) Text("+" + Fmt.money(r.credit, cur), color = CreditGreen)
                                Spacer(Modifier.width(12.dp))
                                Text("-" + Fmt.money(r.expense, cur), color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}
