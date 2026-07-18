package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entities.BudgetEntity
import com.example.viewmodel.FinanceViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val currencySymbol by viewModel.currency.collectAsState()
    val isPrivateMode by viewModel.isPrivateMode.collectAsState()

    val budgets by viewModel.budgets.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val categories by viewModel.categories.collectAsState()

    // Dialog state for adding/editing a budget
    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var selectedCategoryForBudget by remember { mutableStateOf("Overall") }
    var budgetAmountStr by remember { mutableStateOf("") }
    var budgetAmountError by remember { mutableStateOf(false) }

    // Dropdown state
    var categoryDropdownOpen by remember { mutableStateOf(false) }

    val currentMonth = remember {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        sdf.format(Date())
    }

    // Calculations: Overall monthly stats
    val overallBudgetEntity = budgets.find { it.category == "Overall" && it.month == currentMonth }
    val overallBudgetAmount = overallBudgetEntity?.amount ?: 0.0

    // Overall month spending sum
    val overallMonthlySpending = expenses
        .filter { it.date.startsWith(currentMonth) }
        .sumOf { it.amount }

    // Map of spending per category for current month
    val categorySpendingMap = expenses
        .filter { it.date.startsWith(currentMonth) }
        .groupBy { it.category }
        .mapValues { entry -> entry.value.sumOf { it.amount } }

    fun formatAmt(amount: Double): String {
        return if (isPrivateMode) "••••" else "$currencySymbol${String.format("%,.0f", amount)}"
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Budget Planner", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    budgetAmountStr = ""
                    selectedCategoryForBudget = "Overall"
                    showAddBudgetDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_budget_fab")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Budget")
            }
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
            // 1. Overall Monthly Budget Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Total Budget",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = currentMonth,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (overallBudgetAmount == 0.0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "No overall monthly budget set",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    TextButton(onClick = {
                                        budgetAmountStr = ""
                                        selectedCategoryForBudget = "Overall"
                                        showAddBudgetDialog = true
                                    }) {
                                        Text("Set Monthly Budget")
                                    }
                                }
                            }
                        } else {
                            val percent = (overallMonthlySpending / overallBudgetAmount).coerceIn(0.0, 1.0)
                            val percentInt = (overallMonthlySpending / overallBudgetAmount * 100).toInt()
                            val remaining = (overallBudgetAmount - overallMonthlySpending).coerceAtLeast(0.0)

                            // Warnings color selection
                            // Green Below 70%, Yellow 70%-90%, Red Above 90%
                            val progressColor = when {
                                percent < 0.7 -> Color(0xFF22C55E)  // Success Green
                                percent < 0.9 -> Color(0xFFF59E0B)  // Warning Yellow
                                else -> Color(0xFFEF4444)           // Danger Red
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text("Spent so far", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text(
                                        text = "${formatAmt(overallMonthlySpending)} / ${formatAmt(overallBudgetAmount)}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(
                                    text = "$percentInt%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = progressColor
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            LinearProgressIndicator(
                                progress = { percent.toFloat() },
                                color = progressColor,
                                trackColor = progressColor.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Remaining Budget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                    Text(formatAmt(remaining), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = progressColor)
                                }

                                if (percent >= 0.9) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Warning, contentDescription = "Limit Alert", tint = progressColor, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Over 90% Spent!", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = progressColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Section Header: Category Budgets
            item {
                Text(
                    text = "Category Limits & Targets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // 3. Category Budgets List
            val categoryBudgets = budgets.filter { it.category != "Overall" && it.month == currentMonth }
            if (categoryBudgets.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Savings,
                            contentDescription = "Empty Budgets",
                            tint = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No category budgets set yet",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add limits on specific categories (e.g. Food, Travel) to track spending limits.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 4.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(categoryBudgets) { budget ->
                    val spent = categorySpendingMap[budget.category] ?: 0.0
                    val percent = (spent / budget.amount).coerceIn(0.0, 1.0)
                    val percentInt = (spent / budget.amount * 100).toInt()
                    val remaining = (budget.amount - spent).coerceAtLeast(0.0)

                    val itemColor = when {
                        percent < 0.7 -> Color(0xFF22C55E)
                        percent < 0.9 -> Color(0xFFF59E0B)
                        else -> Color(0xFFEF4444)
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(budget.category, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { viewModel.deleteBudget(budget) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Budget", tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(18.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text("Limit: ${formatAmt(budget.amount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                                Text("Remaining: ${formatAmt(remaining)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = itemColor)
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { percent.toFloat() },
                                color = itemColor,
                                trackColor = itemColor.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )

                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Spent: ${formatAmt(spent)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                Text("$percentInt% Used", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = itemColor)
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal budget adding dialog
    if (showAddBudgetDialog) {
        AlertDialog(
            onDismissRequest = { showAddBudgetDialog = false },
            title = { Text("Set Financial Budget Target", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Category dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedCategoryForBudget,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Budget Target Category") },
                            trailingIcon = {
                                IconButton(onClick = { categoryDropdownOpen = !categoryDropdownOpen }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        DropdownMenu(
                            expanded = categoryDropdownOpen,
                            onDismissRequest = { categoryDropdownOpen = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DropdownMenuItem(
                                text = { Text("Overall Month Budget") },
                                onClick = {
                                    selectedCategoryForBudget = "Overall"
                                    categoryDropdownOpen = false
                                }
                            )
                            Divider()
                            categories.filter { it.type == "expense" }.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = {
                                        selectedCategoryForBudget = cat.name
                                        categoryDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Amount input field
                    OutlinedTextField(
                        value = budgetAmountStr,
                        onValueChange = {
                            budgetAmountStr = it
                            budgetAmountError = false
                        },
                        label = { Text("Limit Amount ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = budgetAmountError,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = budgetAmountStr.toDoubleOrNull()
                        if (amt == null || amt <= 0) {
                            budgetAmountError = true
                        } else {
                            viewModel.saveBudget(
                                category = selectedCategoryForBudget,
                                amount = amt,
                                month = currentMonth
                            )
                            showAddBudgetDialog = false
                        }
                    }
                ) {
                    Text("Save Target")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddBudgetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
