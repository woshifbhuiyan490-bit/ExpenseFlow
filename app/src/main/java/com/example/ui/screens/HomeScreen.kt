package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entities.CategoryEntity
import com.example.ui.components.BeautifulPieChart
import com.example.ui.components.ChartSlice
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.TransactionItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: FinanceViewModel,
    onNavigateToTransactions: () -> Unit,
    onAddTransactionClick: () -> Unit,
    onEditTransactionClick: (TransactionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencySymbol by viewModel.currency.collectAsState()
    val isPrivateMode by viewModel.isPrivateMode.collectAsState()

    val totalInc by viewModel.totalIncome.collectAsState()
    val totalExp by viewModel.totalExpenses.collectAsState()
    val balance by viewModel.remainingBalance.collectAsState()
    val savingsVal by viewModel.savings.collectAsState()

    val todayExp by viewModel.todayExpenses.collectAsState()
    val weekExp by viewModel.thisWeekExpenses.collectAsState()
    val monthExp by viewModel.thisMonthExpenses.collectAsState()

    val transactions by viewModel.filteredTransactions.collectAsState()
    val categories by viewModel.categories.collectAsState()

    // Dialog state
    var selectedTransactionForDetail by remember { mutableStateOf<TransactionItem?>(null) }

    // Helpers to format currency securely
    val displayBalance = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", balance)}"
    val displayIncome = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", totalInc)}"
    val displayExpense = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", totalExp)}"
    val displaySavings = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", savingsVal)}"

    val displayToday = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", todayExp)}"
    val displayWeek = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", weekExp)}"
    val displayMonth = if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", monthExp)}"

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = "Wallet",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ExpenseFlow",
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.saveSetting("private_mode", if (isPrivateMode) "false" else "true") }
                    ) {
                        Icon(
                            imageVector = if (isPrivateMode) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Toggle Private Mode"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.surface),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Balance and Finance Status Card
            item {
                Card(
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                        Color(0xFF1D4ED8)
                                    )
                                )
                            )
                            .padding(24.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CURRENT BALANCE",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.7f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Offline Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.6f)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = displayBalance,
                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                                color = Color.White,
                                modifier = Modifier.testTag("current_balance")
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Income
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(Color(0xFF22C55E), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Income",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                    }
                                    Text(
                                        text = displayIncome,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Expense
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(Color(0xFFEF4444), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Expenses",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                    }
                                    Text(
                                        text = displayExpense,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Savings
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(Color(0xFFF59E0B), CircleShape)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Savings",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.7f)
                                        )
                                    }
                                    Text(
                                        text = displaySavings,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quick Interval Spending Stats
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(displayToday, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("This Week", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(displayWeek, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("This Month", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(displayMonth, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            // 3. Quick Action Buttons (+ Expense, + Income)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = onAddTransactionClick,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("quick_add_expense_button")
                    ) {
                        Icon(imageVector = Icons.Default.TrendingDown, contentDescription = "Add Expense")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Expense", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onAddTransactionClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E)),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("quick_add_income_button")
                    ) {
                        Icon(imageVector = Icons.Default.TrendingUp, contentDescription = "Add Income")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Income", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // 4. Category Spending Chart Preview
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Expense by Category",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // Calculate Category aggregates
                        val categorySums = transactions
                            .filterIsInstance<TransactionItem.Expense>()
                            .groupBy { it.entity.category }
                            .mapValues { entry -> entry.value.sumOf { it.amount } }

                        if (categorySums.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No expenses recorded yet to show breakdown.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        } else {
                            val colorsList = listOf(
                                Color(0xFFF59E0B), Color(0xFF2563EB), Color(0xFFEF4444),
                                Color(0xFF10B981), Color(0xFF8B5CF6), Color(0xFFEC4899),
                                Color(0xFF14B8A6), Color(0xFF84CC16)
                            )
                            val slices = categorySums.entries.mapIndexed { index, entry ->
                                ChartSlice(
                                    label = entry.key,
                                    value = entry.value,
                                    color = colorsList[index % colorsList.size]
                                )
                            }
                            BeautifulPieChart(slices = slices)
                        }
                    }
                }
            }

            // 5. Recent Transactions Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = onNavigateToTransactions) {
                        Text("See All", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 6. Recent Transactions List
            val recentList = transactions.take(10)
            if (recentList.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = "Empty",
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No transactions recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            } else {
                items(recentList) { item ->
                    TransactionListItem(
                        item = item,
                        currency = currencySymbol,
                        isPrivate = isPrivateMode,
                        onClick = { selectedTransactionForDetail = item }
                    )
                }
            }
        }
    }

    // Detail dialog popups
    selectedTransactionForDetail?.let { item ->
        TransactionDetailDialog(
            viewModel = viewModel,
            item = item,
            onDismiss = { selectedTransactionForDetail = null },
            onEditClick = { onEditTransactionClick(item) }
        )
    }
}

@Composable
fun TransactionListItem(
    item: TransactionItem,
    currency: String,
    isPrivate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isExpense = item is TransactionItem.Expense
    val formattedAmount = if (isPrivate) "••••" else {
        val sign = if (isExpense) "-" else "+"
        "$sign$currency${String.format("%,.0f", item.amount)}"
    }
    val amountColor = if (isExpense) MaterialTheme.colorScheme.error else Color(0xFF22C55E)

    // Match icons or colors
    val accentColor = item.colorLabel?.let { Color(android.graphics.Color.parseColor(it)) }
        ?: if (isExpense) MaterialTheme.colorScheme.primary else Color(0xFF22C55E)

    val icon = when (item.category.lowercase()) {
        "food" -> Icons.Default.Restaurant
        "transport" -> Icons.Default.Commute
        "shopping" -> Icons.Default.ShoppingBag
        "education" -> Icons.Default.School
        "medical" -> Icons.Default.MedicalServices
        "bills" -> Icons.Default.ReceiptLong
        "rent" -> Icons.Default.Home
        "travel" -> Icons.Default.Flight
        "entertainment" -> Icons.Default.SportsEsports
        "family" -> Icons.Default.People
        "gift" -> Icons.Default.Redeem
        "investment" -> Icons.Default.TrendingUp
        "business" -> Icons.Default.BusinessCenter
        "salary" -> Icons.Default.Payments
        "mobile recharge" -> Icons.Default.Smartphone
        "internet" -> Icons.Default.Wifi
        "electricity" -> Icons.Default.Bolt
        "water" -> Icons.Default.WaterDrop
        "gas" -> Icons.Default.LocalFireDepartment
        "fuel" -> Icons.Default.LocalGasStation
        else -> if (isExpense) Icons.Default.LocalMall else Icons.Default.AttachMoney
    }

    Surface(
        onClick = onClick,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .animateContentSize()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.category,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${item.date} ${item.time}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedAmount,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.bodyLarge,
                    color = amountColor
                )
                if (item.isFavorite) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Favorite",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
