package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.TransactionItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    viewModel: FinanceViewModel,
    onEditTransactionClick: (TransactionItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val transactions by viewModel.filteredTransactions.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val currencySymbol by viewModel.currency.collectAsState()
    val undoAvailable by viewModel.undoAvailable.collectAsState()

    // ViewModel State flows
    val query by viewModel.searchQuery.collectAsState()
    val sort by viewModel.sortBy.collectAsState()
    val type by viewModel.typeFilter.collectAsState()
    val categoryF by viewModel.categoryFilter.collectAsState()
    val dateF by viewModel.dateFilter.collectAsState()
    val customStart by viewModel.customStartDate.collectAsState()
    val customEnd by viewModel.customEndDate.collectAsState()

    // Dialog state
    var selectedTransactionForDetail by remember { mutableStateOf<TransactionItem?>(null) }
    var filterBottomSheetOpen by remember { mutableStateOf(false) }

    // SnackBar for undo deletes
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(undoAvailable) {
        if (undoAvailable) {
            val result = snackbarHostState.showSnackbar(
                message = "Transaction deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            } else {
                viewModel.clearUndo()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp))
                    .statusBarsPadding()
            ) {
                // Search field row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { viewModel.searchQuery.value = it },
                        placeholder = { Text("Search title, category, notes, tags...") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.searchQuery.value = "" }) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("search_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { filterBottomSheetOpen = true },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                            .size(52.dp)
                            .testTag("filter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filters",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                // Quick horizontal Filter Chips (Type)
                ScrollableTabRow(
                    selectedTabIndex = when (type) {
                        "all" -> 0
                        "expense" -> 1
                        "income" -> 2
                        else -> 0
                    },
                    edgePadding = 16.dp,
                    divider = {},
                    indicator = {}
                ) {
                    val types = listOf("all" to "All", "expense" to "Expenses", "income" to "Income")
                    types.forEachIndexed { index, pair ->
                        val isSelected = type == pair.first
                        Tab(
                            selected = isSelected,
                            onClick = { viewModel.typeFilter.value = pair.first },
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            SuggestionChip(
                                onClick = { viewModel.typeFilter.value = pair.first },
                                label = { Text(pair.second, fontWeight = FontWeight.Bold) },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                    labelColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                ),
                                border = if (isSelected) null else SuggestionChipDefaults.suggestionChipBorder(true),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // Show Active filter chips indicators
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (categoryF != "all") {
                    InputChip(
                        selected = true,
                        onClick = { viewModel.categoryFilter.value = "all" },
                        label = { Text("Category: $categoryF") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove") }
                    )
                }

                if (dateF != "all") {
                    val dateLabel = when (dateF) {
                        "today" -> "Today"
                        "yesterday" -> "Yesterday"
                        "week" -> "Last 7 Days"
                        "month" -> "Last 30 Days"
                        "this_month" -> "This Month"
                        "last_month" -> "Last Month"
                        "this_year" -> "This Year"
                        "custom" -> "$customStart to $customEnd"
                        else -> dateF
                    }
                    InputChip(
                        selected = true,
                        onClick = {
                            viewModel.dateFilter.value = "all"
                            viewModel.customStartDate.value = ""
                            viewModel.customEndDate.value = ""
                        },
                        label = { Text("Date: $dateLabel") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove") }
                    )
                }

                if (sort != "newest") {
                    val sortLabel = when (sort) {
                        "oldest" -> "Oldest"
                        "highest" -> "Highest Amount"
                        "lowest" -> "Lowest Amount"
                        else -> sort
                    }
                    InputChip(
                        selected = true,
                        onClick = { viewModel.sortBy.value = "newest" },
                        label = { Text("Sort: $sortLabel") },
                        trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Remove") }
                    )
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = "No results",
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No transactions found matching your criteria",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Try adjusting your filters, search keywords, or add a new entry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { when (it) {
                        is TransactionItem.Expense -> "exp_${it.id}"
                        is TransactionItem.Income -> "inc_${it.id}"
                    } }) { item ->
                        TransactionListItem(
                            item = item,
                            currency = currencySymbol,
                            isPrivate = viewModel.isPrivateMode.collectAsState().value,
                            onClick = { selectedTransactionForDetail = item }
                        )
                    }
                }
            }
        }
    }

    // Modal bottom sheet / dialog for sorting & filtering
    if (filterBottomSheetOpen) {
        AlertDialog(
            onDismissRequest = { filterBottomSheetOpen = false },
            title = {
                Text(
                    text = "Sort & Filter Settings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 450.dp)
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Sorting selector
                    Column {
                        Text(
                            text = "Sort By",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val sorts = listOf("newest" to "Newest", "oldest" to "Oldest", "highest" to "Highest", "lowest" to "Lowest")
                            sorts.forEach { item ->
                                FilterChip(
                                    selected = sort == item.first,
                                    onClick = { viewModel.sortBy.value = item.first },
                                    label = { Text(item.second) }
                                )
                            }
                        }
                    }

                    // Category Filter selector
                    Column {
                        Text(
                            text = "Filter by Category",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = categoryF == "all",
                                onClick = { viewModel.categoryFilter.value = "all" },
                                label = { Text("All") }
                            )

                            // Dropdown or scroll list for some basic ones
                            var categoryDropdownOpen by remember { mutableStateOf(false) }
                            Box {
                                FilterChip(
                                    selected = categoryF != "all",
                                    onClick = { categoryDropdownOpen = true },
                                    label = { Text(if (categoryF == "all") "Select Category" else categoryF) },
                                    trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = "Open") }
                                )

                                DropdownMenu(
                                    expanded = categoryDropdownOpen,
                                    onDismissRequest = { categoryDropdownOpen = false }
                                ) {
                                    categories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.name) },
                                            onClick = {
                                                viewModel.categoryFilter.value = cat.name
                                                categoryDropdownOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Date Filters
                    Column {
                        Text(
                            text = "Filter by Date Interval",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(selected = dateF == "all", onClick = { viewModel.dateFilter.value = "all" }, label = { Text("All Time") })
                                FilterChip(selected = dateF == "today", onClick = { viewModel.dateFilter.value = "today" }, label = { Text("Today") })
                                FilterChip(selected = dateF == "yesterday", onClick = { viewModel.dateFilter.value = "yesterday" }, label = { Text("Yesterday") })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(selected = dateF == "week", onClick = { viewModel.dateFilter.value = "week" }, label = { Text("Last 7 Days") })
                                FilterChip(selected = dateF == "month", onClick = { viewModel.dateFilter.value = "month" }, label = { Text("Last 30 Days") })
                                FilterChip(selected = dateF == "this_month", onClick = { viewModel.dateFilter.value = "this_month" }, label = { Text("This Month") })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                FilterChip(selected = dateF == "last_month", onClick = { viewModel.dateFilter.value = "last_month" }, label = { Text("Last Month") })
                                FilterChip(selected = dateF == "this_year", onClick = { viewModel.dateFilter.value = "this_year" }, label = { Text("This Year") })
                                FilterChip(selected = dateF == "custom", onClick = { viewModel.dateFilter.value = "custom" }, label = { Text("Custom...") })
                            }
                        }

                        // Custom date picker rows if custom is selected
                        AnimatedVisibility(visible = dateF == "custom") {
                            Column(modifier = Modifier.padding(top = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val c = Calendar.getInstance()
                                            DatePickerDialog(context, { _, y, m, d ->
                                                viewModel.customStartDate.value = "$y-${String.format("%02d", m + 1)}-${String.format("%02d", d)}"
                                            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (customStart.isEmpty()) "Start Date" else "Start: $customStart", fontSize = 11.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val c = Calendar.getInstance()
                                            DatePickerDialog(context, { _, y, m, d ->
                                                viewModel.customEndDate.value = "$y-${String.format("%02d", m + 1)}-${String.format("%02d", d)}"
                                            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (customEnd.isEmpty()) "End Date" else "End: $customEnd", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { filterBottomSheetOpen = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Apply Filter Settings")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.searchQuery.value = ""
                        viewModel.sortBy.value = "newest"
                        viewModel.typeFilter.value = "all"
                        viewModel.categoryFilter.value = "all"
                        viewModel.dateFilter.value = "all"
                        viewModel.customStartDate.value = ""
                        viewModel.customEndDate.value = ""
                        filterBottomSheetOpen = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset All Filter Criteria", color = MaterialTheme.colorScheme.error)
                }
            }
        )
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
