package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.data.database.FinanceDatabase
import com.example.data.repository.FinanceRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.FinanceViewModelFactory
import com.example.viewmodel.TransactionItem

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize Room Database & Repository
        val database = FinanceDatabase.getDatabase(applicationContext, lifecycleScope)
        val repository = FinanceRepository(database.financeDao())

        // 2. Build ViewModel Factory & Provider
        val factory = FinanceViewModelFactory(application, repository)
        val viewModel = FinanceViewModel(application, repository)

        setContent {
            val themeSetting by viewModel.currentTheme.collectAsState()
            val systemTheme = isSystemInDarkTheme()
            val darkTheme = when (themeSetting) {
                "Dark Mode" -> true
                "Light Mode" -> false
                else -> systemTheme
            }

            MyApplicationTheme(darkTheme = darkTheme) {
                val isAppLockedSetting by viewModel.isAppLockedSetting.collectAsState()
                val appPin by viewModel.appPin.collectAsState()

                var isUnlocked by remember { mutableStateOf(false) }

                // Check if app lock is enabled. If disabled, let them enter straight.
                val needsLock = isAppLockedSetting && appPin.isNotEmpty() && !isUnlocked

                if (needsLock) {
                    PINLockScreen(
                        correctPin = appPin,
                        onUnlocked = { isUnlocked = true }
                    )
                } else {
                    AppContent(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun AppContent(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    // Current Active Tab
    var currentTab by remember { mutableStateOf("home") }

    // Dialog trigger for adding/editing transactions
    var showAddEditOverlay by remember { mutableStateOf(false) }
    var selectedTransactionForEdit by remember { mutableStateOf<TransactionItem?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            val navColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.secondary,
                unselectedTextColor = MaterialTheme.colorScheme.secondary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer
            )
            NavigationBar(
                modifier = Modifier.testTag("bottom_nav"),
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                tonalElevation = 0.dp
            ) {
                // HOME Tab
                NavigationBarItem(
                    selected = currentTab == "home",
                    onClick = { currentTab = "home" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "home") Icons.Default.Home else Icons.Outlined.Home,
                            contentDescription = "Home"
                        )
                    },
                    label = { Text("Home") },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_home")
                )

                // TRANSACTIONS Tab
                NavigationBarItem(
                    selected = currentTab == "transactions",
                    onClick = { currentTab = "transactions" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "transactions") Icons.Default.ReceiptLong else Icons.Outlined.ReceiptLong,
                            contentDescription = "Transactions"
                        )
                    },
                    label = { Text("Transactions") },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_transactions")
                )

                // STATISTICS Tab
                NavigationBarItem(
                    selected = currentTab == "statistics",
                    onClick = { currentTab = "statistics" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "statistics") Icons.Default.BarChart else Icons.Outlined.BarChart,
                            contentDescription = "Statistics"
                        )
                    },
                    label = { Text("Stats") },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_statistics")
                )

                // BUDGET Tab
                NavigationBarItem(
                    selected = currentTab == "budget",
                    onClick = { currentTab = "budget" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "budget") Icons.Default.Savings else Icons.Outlined.Savings,
                            contentDescription = "Budget"
                        )
                    },
                    label = { Text("Budget") },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_budget")
                )

                // SETTINGS Tab
                NavigationBarItem(
                    selected = currentTab == "settings",
                    onClick = { currentTab = "settings" },
                    icon = {
                        Icon(
                            imageVector = if (currentTab == "settings") Icons.Default.Settings else Icons.Outlined.Settings,
                            contentDescription = "Settings"
                        )
                    },
                    label = { Text("Settings") },
                    colors = navColors,
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                "home" -> HomeScreen(
                    viewModel = viewModel,
                    onNavigateToTransactions = { currentTab = "transactions" },
                    onAddTransactionClick = {
                        selectedTransactionForEdit = null
                        showAddEditOverlay = true
                    },
                    onEditTransactionClick = { item ->
                        selectedTransactionForEdit = item
                        showAddEditOverlay = true
                    }
                )

                "transactions" -> TransactionsScreen(
                    viewModel = viewModel,
                    onEditTransactionClick = { item ->
                        selectedTransactionForEdit = item
                        showAddEditOverlay = true
                    }
                )

                "statistics" -> StatisticsScreen(
                    viewModel = viewModel
                )

                "budget" -> BudgetScreen(
                    viewModel = viewModel
                )

                "settings" -> SettingsScreen(
                    viewModel = viewModel
                )
            }
        }
    }

    // Interactive Transaction creation overlay
    if (showAddEditOverlay) {
        AddEditTransactionScreen(
            viewModel = viewModel,
            transactionItem = selectedTransactionForEdit,
            onDismiss = {
                showAddEditOverlay = false
                selectedTransactionForEdit = null
            }
        )
    }
}
