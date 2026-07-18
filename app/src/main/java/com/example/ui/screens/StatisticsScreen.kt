package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.TransactionItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val currencySymbol by viewModel.currency.collectAsState()
    val isPrivateMode by viewModel.isPrivateMode.collectAsState()

    val expenses by viewModel.expenses.collectAsState()
    val incomes by viewModel.incomes.collectAsState()

    val scrollState = rememberScrollState()

    // Calculations based on local date
    val todayStr = FinanceViewModel.getCurrentDateStr()
    val thisMonthPrefix = todayStr.substring(0, 7) // "yyyy-MM"
    val thisYearPrefix = todayStr.substring(0, 4) // "yyyy"

    // 1. Time interval aggregates
    val todayExpTotal = expenses.filter { it.date == todayStr }.sumOf { it.amount }
    val weekExpTotal = expenses.filter { FinanceViewModel.isWithinDays(it.date, 7) }.sumOf { it.amount }
    val monthExpTotal = expenses.filter { it.date.startsWith(thisMonthPrefix) }.sumOf { it.amount }
    val yearExpTotal = expenses.filter { it.date.startsWith(thisYearPrefix) }.sumOf { it.amount }

    // 2. Highest / Lowest Expense
    val highestExpense = expenses.maxOfOrNull { it.amount } ?: 0.0
    val lowestExpense = expenses.minOfOrNull { it.amount } ?: 0.0

    // 3. Average daily spending in current month
    val distinctDaysWithExpenses = expenses.filter { it.date.startsWith(thisMonthPrefix) }.map { it.date }.distinct().size
    val averageDailySpending = if (distinctDaysWithExpenses > 0) monthExpTotal / distinctDaysWithExpenses else monthExpTotal / 30.0

    // 4. Category-wise aggregates
    val categorySums = expenses
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }
        .toList()
        .sortedByDescending { it.second }

    // 5. Line chart points: Last 7 days daily spending trend
    val last7DaysPoints = remember(expenses) {
        val list = mutableListOf<Double>()
        for (i in 6 downTo 0) {
            val dateStr = FinanceViewModel.getRelativeDateStr(-i)
            val daySum = expenses.filter { it.date == dateStr }.sumOf { it.amount }
            list.add(daySum)
        }
        list
    }
    val last7DaysLabels = remember {
        val list = mutableListOf<String>()
        val sdf = SimpleDateFormat("E", Locale.getDefault()) // Tue, Wed, etc.
        for (i in 6 downTo 0) {
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -i)
            list.add(sdf.format(cal.time))
        }
        list
    }

    // 6. Bar chart: Monthly spending this year
    val monthlySpendingPoints = remember(expenses) {
        val list = mutableListOf<Double>()
        for (month in 1..12) {
            val mStr = String.format("%02d", month)
            val prefix = "$thisYearPrefix-$mStr"
            val monthSum = expenses.filter { it.date.startsWith(prefix) }.sumOf { it.amount }
            list.add(monthSum)
        }
        list
    }
    val monthLabels = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    // Formatting helpers
    fun formatAmt(amount: Double): String {
        return if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", amount)}"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Financial Statistics", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.surface)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Summary KPI Cards grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Avg card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Daily Average", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(formatAmt(averageDailySpending), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                    }
                }

                // Highest card
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Highest Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(formatAmt(highestExpense), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Trend Chart (Line Chart of Last 7 Days)
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Daily Spending Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Last 7 Days", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    if (last7DaysPoints.all { it == 0.0 }) {
                        Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                            Text("No spending data found for the last 7 days.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        BeautifulLineChart(points = last7DaysPoints, labels = last7DaysLabels)
                    }
                }
            }

            // Monthly breakdown (Yearly Bar Chart)
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Monthly Comparison ($thisYearPrefix)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))

                    if (monthlySpendingPoints.all { it == 0.0 }) {
                        Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                            Text("No transactions logged in $thisYearPrefix yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        val barData = monthLabels.zip(monthlySpendingPoints)
                        BeautifulBarChart(data = barData)
                    }
                }
            }

            // Category Wise Spending list
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Category Spending Breakdown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (categorySums.isEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                            Text("No categories tracked yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                        }
                    } else {
                        val colorsList = listOf(
                            Color(0xFFF59E0B), Color(0xFF2563EB), Color(0xFFEF4444),
                            Color(0xFF10B981), Color(0xFF8B5CF6), Color(0xFFEC4899),
                            Color(0xFF14B8A6), Color(0xFF84CC16)
                        )
                        val slices = categorySums.mapIndexed { index, pair ->
                            ChartSlice(
                                label = pair.first,
                                value = pair.second,
                                color = colorsList[index % colorsList.size]
                            )
                        }
                        BeautifulPieChart(slices = slices)

                        Spacer(modifier = Modifier.height(16.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(8.dp))

                        // Render as rank list
                        categorySums.take(5).forEachIndexed { index, pair ->
                            val percent = if (monthExpTotal > 0) (pair.second / monthExpTotal * 100).toInt() else 0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .background(colorsList[index % colorsList.size], RoundedCornerShape(2.dp))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(pair.first, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(
                                    text = "${formatAmt(pair.second)} ($percent%)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Income vs Expense Ratio card
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Income vs Expense Balance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    val totalIncAmount = incomes.sumOf { it.amount }
                    val totalExpAmount = expenses.sumOf { it.amount }
                    val overallTotal = totalIncAmount + totalExpAmount

                    if (overallTotal == 0.0) {
                        Text("No balance data recorded.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
                    } else {
                        val incPercent = (totalIncAmount / overallTotal * 100).toFloat()
                        val expPercent = (totalExpAmount / overallTotal * 100).toFloat()

                        Row(modifier = Modifier.fillMaxWidth().height(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(incPercent.coerceAtLeast(1f))
                                    .background(Color(0xFF22C55E), RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(expPercent.coerceAtLeast(1f))
                                    .background(Color(0xFFEF4444), RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).background(Color(0xFF22C55E), CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Income", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(formatAmt(totalIncAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).background(Color(0xFFEF4444), CircleShape))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Expenses", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(formatAmt(totalExpAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                            }
                        }
                    }
                }
            }
        }
    }
}
