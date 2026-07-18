package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.entities.CategoryEntity
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.TransactionItem
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionScreen(
    viewModel: FinanceViewModel,
    transactionItem: TransactionItem?, // null if Add, non-null if Edit
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val categories by viewModel.categories.collectAsState()
    val paymentMethods by viewModel.paymentMethods.collectAsState()
    val currencySymbol by viewModel.currency.collectAsState()

    // Determine initial Tab
    val isEditMode = transactionItem != null
    var selectedTab by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Income) 1 else 0
        )
    }

    // Common fields
    var amountStr by remember {
        mutableStateOf(
            transactionItem?.amount?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() } ?: ""
        )
    }
    var titleStr by remember {
        mutableStateOf(
            transactionItem?.title ?: ""
        )
    }
    var dateStr by remember {
        mutableStateOf(
            transactionItem?.date ?: FinanceViewModel.getCurrentDateStr()
        )
    }
    var timeStr by remember {
        mutableStateOf(
            transactionItem?.time ?: FinanceViewModel.getCurrentTimeStr()
        )
    }
    var notesStr by remember {
        mutableStateOf(
            transactionItem?.notes ?: ""
        )
    }
    var tagsStr by remember {
        mutableStateOf(
            transactionItem?.tags ?: ""
        )
    }
    var selectedColorLabel by remember {
        mutableStateOf(
            transactionItem?.colorLabel ?: "#2563EB"
        )
    }

    // Expense specific fields
    var selectedCategory by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Expense) transactionItem.entity.category
            else "Food"
        )
    }
    var selectedPaymentMethod by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Expense) transactionItem.entity.paymentMethod
            else "Cash"
        )
    }
    var locationStr by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Expense) transactionItem.entity.location ?: ""
            else ""
        )
    }
    var repeatExpense by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Expense) transactionItem.entity.repeatExpense
            else false
        )
    }
    var receiptImagePath by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Expense) transactionItem.entity.receiptImagePath ?: ""
            else ""
        )
    }

    // Income specific fields
    var incomeSourceStr by remember {
        mutableStateOf(
            if (transactionItem is TransactionItem.Income) transactionItem.entity.incomeSource
            else ""
        )
    }

    // Dropdowns open/close states
    var categoryDropdownOpen by remember { mutableStateOf(false) }
    var paymentMethodDropdownOpen by remember { mutableStateOf(false) }

    // Validation states
    var amountError by remember { mutableStateOf(false) }
    var titleError by remember { mutableStateOf(false) }

    // Custom creation modals
    var customCategoryDialogOpen by remember { mutableStateOf(false) }
    var customCategoryName by remember { mutableStateOf("") }
    var customCategoryIcon by remember { mutableStateOf("star") }
    var customCategoryColor by remember { mutableStateOf("#EF4444") }

    var customMethodDialogOpen by remember { mutableStateOf(false) }
    var customMethodName by remember { mutableStateOf("") }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Transaction" else "Add Transaction",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Tab Header (only in Add Mode, in Edit Mode we lock the type)
            if (!isEditMode) {
                TabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Expense", fontWeight = FontWeight.SemiBold) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Income", fontWeight = FontWeight.SemiBold) }
                    )
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (transactionItem is TransactionItem.Income) "Type: Income" else "Type: Expense",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(scrollState)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // 1. AMOUNT FIELD (MANDATORY)
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = {
                        amountStr = it
                        amountError = false
                    },
                    label = { Text("Amount ($currencySymbol)") },
                    placeholder = { Text("Enter amount") },
                    isError = amountError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Paid,
                            contentDescription = "Amount Icon",
                            tint = if (selectedTab == 0) MaterialTheme.colorScheme.error else Color(0xFF22C55E)
                        )
                    },
                    trailingIcon = {
                        if (amountError) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = "Error",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (amountError) {
                    Text(
                        text = "Please enter a valid positive number",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. TITLE / INCOME SOURCE FIELD (MANDATORY)
                val titleLabel = if (selectedTab == 0) "Title / Description" else "Income Source"
                OutlinedTextField(
                    value = if (selectedTab == 0) titleStr else incomeSourceStr,
                    onValueChange = {
                        if (selectedTab == 0) titleStr = it else incomeSourceStr = it
                        titleError = false
                    },
                    label = { Text(titleLabel) },
                    placeholder = { Text("e.g. Lunch, Monthly Salary, Mobile bills") },
                    isError = titleError,
                    leadingIcon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Default.Description else Icons.Default.Work,
                            contentDescription = "Title Icon"
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (titleError) {
                    Text(
                        text = "This field cannot be empty",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp, top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 3. CATEGORY SELECTOR (EXPENSE ONLY)
                if (selectedTab == 0) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedCategory,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Category,
                                    contentDescription = "Category Icon"
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { categoryDropdownOpen = !categoryDropdownOpen }) {
                                    Icon(
                                        imageVector = if (categoryDropdownOpen) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Dropdown"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { categoryDropdownOpen = true },
                            shape = RoundedCornerShape(12.dp)
                        )

                        DropdownMenu(
                            expanded = categoryDropdownOpen,
                            onDismissRequest = { categoryDropdownOpen = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            val expCategories = categories.filter { it.type == "expense" }
                            expCategories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category.name) },
                                    onClick = {
                                        selectedCategory = category.name
                                        categoryDropdownOpen = false
                                    }
                                )
                            }
                            Divider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "+ Add Custom Category",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    categoryDropdownOpen = false
                                    customCategoryDialogOpen = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 4. PAYMENT METHOD SELECTOR (EXPENSE ONLY)
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = selectedPaymentMethod,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Method") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CreditCard,
                                    contentDescription = "Payment Icon"
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { paymentMethodDropdownOpen = !paymentMethodDropdownOpen }) {
                                    Icon(
                                        imageVector = if (paymentMethodDropdownOpen) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Dropdown"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethodDropdownOpen = true },
                            shape = RoundedCornerShape(12.dp)
                        )

                        DropdownMenu(
                            expanded = paymentMethodDropdownOpen,
                            onDismissRequest = { paymentMethodDropdownOpen = false },
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            paymentMethods.forEach { method ->
                                DropdownMenuItem(
                                    text = { Text(method.name) },
                                    onClick = {
                                        selectedPaymentMethod = method.name
                                        paymentMethodDropdownOpen = false
                                    }
                                )
                            }
                            Divider()
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "+ Add Custom Method",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                onClick = {
                                    paymentMethodDropdownOpen = false
                                    customMethodDialogOpen = true
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 5. DATE & TIME PICKERS (WITH LOCAL NATIVE DLGS)
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Date") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarToday,
                                contentDescription = "Date Picker"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val calendar = Calendar.getInstance()
                                // parse existing dateStr if possible
                                try {
                                    val parts = dateStr.split("-")
                                    if (parts.size == 3) {
                                        calendar.set(Calendar.YEAR, parts[0].toInt())
                                        calendar.set(Calendar.MONTH, parts[1].toInt() - 1)
                                        calendar.set(Calendar.DAY_OF_MONTH, parts[2].toInt())
                                    }
                                } catch (_: Exception) {
                                }

                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val mStr = String.format("%02d", month + 1)
                                        val dStr = String.format("%02d", dayOfMonth)
                                        dateStr = "$year-$mStr-$dStr"
                                    },
                                    calendar.get(Calendar.YEAR),
                                    calendar.get(Calendar.MONTH),
                                    calendar.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    OutlinedTextField(
                        value = timeStr,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Time") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Time Picker"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                val calendar = Calendar.getInstance()
                                try {
                                    val parts = timeStr.split(":")
                                    if (parts.size == 2) {
                                        calendar.set(Calendar.HOUR_OF_DAY, parts[0].toInt())
                                        calendar.set(Calendar.MINUTE, parts[1].toInt())
                                    }
                                } catch (_: Exception) {}

                                TimePickerDialog(
                                    context,
                                    { _, hourOfDay, minute ->
                                        val hStr = String.format("%02d", hourOfDay)
                                        val minStr = String.format("%02d", minute)
                                        timeStr = "$hStr:$minStr"
                                    },
                                    calendar.get(Calendar.HOUR_OF_DAY),
                                    calendar.get(Calendar.MINUTE),
                                    true
                                ).show()
                            },
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 6. LOCATION & REPEAT SWITCH (EXPENSE ONLY)
                if (selectedTab == 0) {
                    OutlinedTextField(
                        value = locationStr,
                        onValueChange = { locationStr = it },
                        label = { Text("Location (Optional)") },
                        placeholder = { Text("e.g. Dhanmondi, Dhaka") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Location"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Repeat Switch
                    Surface(
                        tonalElevation = 2.dp,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Repeat Expense Monthly",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Auto-adds transaction monthly",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            Switch(
                                checked = repeatExpense,
                                onCheckedChange = { repeatExpense = it }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Receipt simulator
                    OutlinedTextField(
                        value = receiptImagePath,
                        onValueChange = { receiptImagePath = it },
                        label = { Text("Receipt Image Path or Note (Optional)") },
                        placeholder = { Text("e.g. /receipts/shop_bill.jpg") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Receipt,
                                contentDescription = "Receipt"
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                }

                // 7. NOTES FIELD
                OutlinedTextField(
                    value = notesStr,
                    onValueChange = { notesStr = it },
                    label = { Text("Notes / Comments") },
                    placeholder = { Text("Add extra details...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Note,
                            contentDescription = "Notes"
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 2
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 8. TAGS FIELD
                OutlinedTextField(
                    value = tagsStr,
                    onValueChange = { tagsStr = it },
                    label = { Text("Tags (Comma-separated)") },
                    placeholder = { Text("e.g. food, office, weekend") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = "Tags"
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 9. COLOR LABEL SELECTOR
                Text(
                    text = "Transaction Color Accent Label",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                val colorsList = listOf("#2563EB", "#22C55E", "#F59E0B", "#EF4444", "#8B5CF6", "#EC4899", "#10B981")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    colorsList.forEach { colorHex ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(android.graphics.Color.parseColor(colorHex)))
                                .clickable { selectedColorLabel = colorHex }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColorLabel == colorHex) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // SAVE & CANCEL BUTTONS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val amount = amountStr.toDoubleOrNull()
                            val titleText = if (selectedTab == 0) titleStr else incomeSourceStr

                            if (amount == null || amount <= 0) {
                                amountError = true
                            }
                            if (titleText.trim().isEmpty()) {
                                titleError = true
                            }

                            if (amount != null && amount > 0 && titleText.trim().isNotEmpty()) {
                                if (selectedTab == 0) {
                                    // SAVE EXPENSE
                                    viewModel.saveExpense(
                                        id = if (isEditMode && transactionItem is TransactionItem.Expense) transactionItem.id else 0L,
                                        amount = amount,
                                        title = titleText.trim(),
                                        category = selectedCategory,
                                        date = dateStr,
                                        time = timeStr,
                                        paymentMethod = selectedPaymentMethod,
                                        notes = notesStr.trim(),
                                        receiptImagePath = receiptImagePath.trim().takeIf { it.isNotEmpty() },
                                        location = locationStr.trim().takeIf { it.isNotEmpty() },
                                        repeatExpense = repeatExpense,
                                        isFavorite = transactionItem?.isFavorite ?: false,
                                        tags = tagsStr.trim(),
                                        colorLabel = selectedColorLabel
                                    )
                                } else {
                                    // SAVE INCOME
                                    viewModel.saveIncome(
                                        id = if (isEditMode && transactionItem is TransactionItem.Income) transactionItem.id else 0L,
                                        amount = amount,
                                        incomeSource = titleText.trim(),
                                        date = dateStr,
                                        time = timeStr,
                                        notes = notesStr.trim(),
                                        isFavorite = transactionItem?.isFavorite ?: false,
                                        tags = tagsStr.trim(),
                                        colorLabel = selectedColorLabel
                                    )
                                }
                                onDismiss()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == 0) MaterialTheme.colorScheme.primary else Color(0xFF22C55E)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }

    // Modal to create Custom Category
    if (customCategoryDialogOpen) {
        AlertDialog(
            onDismissRequest = { customCategoryDialogOpen = false },
            title = { Text("Create Custom Category") },
            text = {
                Column {
                    OutlinedTextField(
                        value = customCategoryName,
                        onValueChange = { customCategoryName = it },
                        label = { Text("Category Name") },
                        placeholder = { Text("e.g. Pet Food, Car Loan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customCategoryName.trim().isNotEmpty()) {
                            viewModel.addCategory(
                                name = customCategoryName.trim(),
                                type = "expense",
                                iconName = customCategoryIcon,
                                colorHex = customCategoryColor
                            )
                            selectedCategory = customCategoryName.trim()
                            customCategoryName = ""
                            customCategoryDialogOpen = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { customCategoryDialogOpen = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Modal to create Custom Payment Method
    if (customMethodDialogOpen) {
        AlertDialog(
            onDismissRequest = { customMethodDialogOpen = false },
            title = { Text("Create Custom Payment Method") },
            text = {
                Column {
                    OutlinedTextField(
                        value = customMethodName,
                        onValueChange = { customMethodName = it },
                        label = { Text("Method Name") },
                        placeholder = { Text("e.g. PayPal, PocketPay") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (customMethodName.trim().isNotEmpty()) {
                            viewModel.addPaymentMethod(customMethodName.trim())
                            selectedPaymentMethod = customMethodName.trim()
                            customMethodName = ""
                            customMethodDialogOpen = false
                        }
                    }
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { customMethodDialogOpen = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
