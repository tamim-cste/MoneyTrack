@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.moneytrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.moneytrack.app.data.Kind
import com.moneytrack.app.ui.*
import com.moneytrack.app.ui.theme.CreditGreen
import com.moneytrack.app.ui.theme.ExpenseRed
import com.moneytrack.app.util.Fmt

@Composable
fun HomeScreen(nav: NavController) {
    val vm = appVm { HomeVm(it.repo) }
    val s by vm.state.collectAsStateWithLifecycle()
    val cur = LocalCurrency.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("MoneyTrack", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { nav.navigate(Routes.SETTINGS) }) {
                        Icon(Icons.Filled.Settings, "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { nav.navigate(Routes.form(Kind.EXPENSE)) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Add") }
            )
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text("Wallet balance", style = MaterialTheme.typography.labelLarge)
                        Text(
                            Fmt.money(s.balance, cur),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth()) {
                            Column(Modifier.weight(1f)) {
                                Text("Credit this month", style = MaterialTheme.typography.labelMedium)
                                Text(Fmt.money(s.monthCredit, cur), color = CreditGreen, fontWeight = FontWeight.SemiBold)
                            }
                            Column(Modifier.weight(1f)) {
                                Text("Spent this month", style = MaterialTheme.typography.labelMedium)
                                Text(Fmt.money(s.monthExpense, cur), color = ExpenseRed, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item { SectionTitle("Spending limits") }
            if (s.budgets.isEmpty()) {
                item {
                    Card { Empty("No limits yet.\nOpen the Sources tab and set a weekly or monthly limit to get alerts.") }
                }
            } else {
                items(s.budgets, key = { it.cat.id }) { row ->
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(row.cat.emoji + "  " + row.cat.name, fontWeight = FontWeight.SemiBold)
                            row.cat.weeklyLimit?.let { LimitBar("This week", row.weekSpent, it) }
                            row.cat.monthlyLimit?.let { LimitBar("This month", row.monthSpent, it) }
                        }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    SectionTitle("Recent")
                    TextButton(onClick = { nav.navigate(Routes.HISTORY) }) { Text("See all") }
                }
            }
            if (s.recent.isEmpty()) {
                item { Card { Empty("Nothing yet. Tap Add to record your first expense.") } }
            } else {
                item {
                    Card {
                        Column {
                            s.recent.forEach { t ->
                                TxnRow(t, s.cats[t.categoryId]) { nav.navigate(Routes.form(t.kind, t.id)) }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }
}
