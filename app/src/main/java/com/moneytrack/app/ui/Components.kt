package com.moneytrack.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moneytrack.app.data.Category
import com.moneytrack.app.data.Kind
import com.moneytrack.app.data.Txn
import com.moneytrack.app.ui.theme.CreditGreen
import com.moneytrack.app.ui.theme.ExpenseRed
import com.moneytrack.app.ui.theme.WarnAmber
import com.moneytrack.app.util.Dates
import com.moneytrack.app.util.Fmt

val LocalCurrency = compositionLocalOf { "\$" }
val LocalWarnPercent = compositionLocalOf { 80 }

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = modifier)
}

@Composable
fun TxnRow(t: Txn, cat: Category?, onClick: () -> Unit) {
    val cur = LocalCurrency.current
    val isExpense = t.kind == Kind.EXPENSE
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) { Text(cat?.emoji ?: "\uD83D\uDCB0", fontSize = 20.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                t.purpose.ifBlank { cat?.name ?: "Transaction" },
                fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            val sub = listOfNotNull(cat?.name, t.place.takeIf { it.isNotBlank() }).joinToString(" \u2022 ")
            Text(
                sub + " \u2022 " + Dates.label(t.dateMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            (if (isExpense) "-" else "+") + Fmt.money(t.amount, cur),
            color = if (isExpense) ExpenseRed else CreditGreen,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun LimitBar(label: String, spent: Double, limit: Double) {
    val cur = LocalCurrency.current
    val warn = LocalWarnPercent.current
    val ratio = (spent / limit).toFloat()
    val over = spent > limit
    val color = when {
        over -> ExpenseRed
        ratio * 100 >= warn -> WarnAmber
        else -> MaterialTheme.colorScheme.primary
    }
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(
                Fmt.money(spent, cur) + " / " + Fmt.money(limit, cur),
                style = MaterialTheme.typography.labelMedium,
                color = if (over) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
fun Switcher(title: String, onPrev: () -> Unit, onNext: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) { Icon(Icons.Filled.KeyboardArrowLeft, "Previous") }
        Text(
            title, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold
        )
        IconButton(onClick = onNext) { Icon(Icons.Filled.KeyboardArrowRight, "Next") }
    }
}

@Composable
fun Empty(text: String) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

@Composable
fun BarChart(values: List<Double>, modifier: Modifier = Modifier) {
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Row(
        modifier.fillMaxWidth().height(120.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        values.forEach { v ->
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight((v / max).toFloat().coerceAtLeast(0.03f))
                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                    .background(
                        if (v > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}
