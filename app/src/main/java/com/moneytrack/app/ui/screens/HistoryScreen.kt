@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.moneytrack.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.moneytrack.app.data.Kind
import com.moneytrack.app.ui.*
import com.moneytrack.app.util.Dates

@Composable
fun HistoryScreen(nav: NavController) {
    val vm = appVm { HistoryVm(it.repo) }
    val month by vm.month.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val txns by vm.txns.collectAsStateWithLifecycle()
    val cats by vm.cats.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { TopAppBar(title = { Text("History") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { nav.navigate(Routes.form(Kind.EXPENSE)) }) {
                Icon(Icons.Filled.Add, "Add")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            Switcher(
                Dates.monthTitle(month),
                onPrev = { vm.month.value = month.minusMonths(1) },
                onNext = { vm.month.value = month.plusMonths(1) }
            )
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == null, onClick = { vm.filter.value = null }, label = { Text("All") })
                FilterChip(selected = filter == Kind.EXPENSE, onClick = { vm.filter.value = Kind.EXPENSE }, label = { Text("Expenses") })
                FilterChip(selected = filter == Kind.CREDIT, onClick = { vm.filter.value = Kind.CREDIT }, label = { Text("Credits") })
            }
            if (txns.isEmpty()) {
                Empty("No entries for this month.")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(txns, key = { it.id }) { t ->
                        TxnRow(t, cats[t.categoryId]) { nav.navigate(Routes.form(t.kind, t.id)) }
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}
