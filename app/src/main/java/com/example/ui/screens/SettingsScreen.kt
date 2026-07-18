package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.FinanceViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: FinanceViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Preferences collected states
    val settingsMap by viewModel.settingsMap.collectAsState()
    val currencySymbol by viewModel.currency.collectAsState()
    val currentTheme by viewModel.currentTheme.collectAsState()
    val isPrivateMode by viewModel.isPrivateMode.collectAsState()

    // PIN lock local states
    val pinLocked = settingsMap["app_lock"] == "true"
    val existingPin = settingsMap["app_lock_pin"] ?: ""

    // Dialog controllers
    var showImportBackupDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var pinSetupText by remember { mutableStateOf("") }
    var pinSetupError by remember { mutableStateOf(false) }

    var pastedBackupStr by remember { mutableStateOf("") }

    // Dropdowns selectors
    var currencyDropdownOpen by remember { mutableStateOf(false) }
    var languageDropdownOpen by remember { mutableStateOf(false) }
    var themeDropdownOpen by remember { mutableStateOf(false) }

    val currencyOptions = listOf("৳", "$", "€", "£", "₹", "¥")
    val languageOptions = listOf("English", "Bengali", "Spanish", "French")
    val themeOptions = listOf("System Theme", "Light Mode", "Dark Mode")

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("App Preferences", fontWeight = FontWeight.Bold) },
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
            // 1. General Preferences
            Text("General Preferences", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Currency
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AttachMoney, contentDescription = "Currency")
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Currency Symbol", fontWeight = FontWeight.SemiBold)
                        }
                        Box {
                            TextButton(onClick = { currencyDropdownOpen = true }) {
                                Text(currencySymbol)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                            }
                            DropdownMenu(expanded = currencyDropdownOpen, onDismissRequest = { currencyDropdownOpen = false }) {
                                currencyOptions.forEach { symbol ->
                                    DropdownMenuItem(text = { Text(symbol) }, onClick = {
                                        viewModel.saveSetting("currency", symbol)
                                        currencyDropdownOpen = false
                                    })
                                }
                            }
                        }
                    }
                    Divider()

                    // Language
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = "Language")
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Language", fontWeight = FontWeight.SemiBold)
                        }
                        Box {
                            TextButton(onClick = { languageDropdownOpen = true }) {
                                Text(settingsMap["language"] ?: "English")
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                            }
                            DropdownMenu(expanded = languageDropdownOpen, onDismissRequest = { languageDropdownOpen = false }) {
                                languageOptions.forEach { lang ->
                                    DropdownMenuItem(text = { Text(lang) }, onClick = {
                                        viewModel.saveSetting("language", lang)
                                        languageDropdownOpen = false
                                    })
                                }
                            }
                        }
                    }
                    Divider()

                    // Theme Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Palette, contentDescription = "Theme")
                            Spacer(modifier = Modifier.width(12.dp))
                            Text("Theme Style", fontWeight = FontWeight.SemiBold)
                        }
                        Box {
                            TextButton(onClick = { themeDropdownOpen = true }) {
                                Text(currentTheme)
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Dropdown")
                            }
                            DropdownMenu(expanded = themeDropdownOpen, onDismissRequest = { themeDropdownOpen = false }) {
                                themeOptions.forEach { themeItem ->
                                    DropdownMenuItem(text = { Text(themeItem) }, onClick = {
                                        viewModel.saveSetting("theme", themeItem)
                                        themeDropdownOpen = false
                                    })
                                }
                            }
                        }
                    }
                }
            }

            // 2. Security Preferences
            Text("Security & Privacy", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // App lock toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = "App Lock")
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("PIN Access Security", fontWeight = FontWeight.SemiBold)
                                if (pinLocked && existingPin.isNotEmpty()) {
                                    Text("Status: PIN Configured", style = MaterialTheme.typography.labelSmall, color = Color(0xFF22C55E))
                                }
                            }
                        }
                        Switch(
                            checked = pinLocked,
                            onCheckedChange = { active ->
                                if (active) {
                                    pinSetupText = ""
                                    pinSetupError = false
                                    showPinSetupDialog = true
                                } else {
                                    viewModel.saveSetting("app_lock", "false")
                                    viewModel.saveSetting("app_lock_pin", "")
                                }
                            }
                        )
                    }

                    // Toggle private mode (hide amounts)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = "Hide Amounts")
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Privacy Mode", fontWeight = FontWeight.SemiBold)
                                Text("Obfuscates balances & list sums", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                        Switch(
                            checked = isPrivateMode,
                            onCheckedChange = { active ->
                                viewModel.saveSetting("private_mode", if (active) "true" else "false")
                                viewModel.saveSetting("hide_amounts", if (active) "true" else "false")
                            }
                        )
                    }
                }
            }

            // 3. Backup and Reports Actions
            Text("Backup & Data Operations", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Card(
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Export CSV
                    Button(
                        onClick = {
                            val csvReport = viewModel.exportToCSV()
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/comma-separated-values"
                                putExtra(Intent.EXTRA_SUBJECT, "ExpenseFlow Finance Report")
                                putExtra(Intent.EXTRA_TEXT, csvReport)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share CSV Report via"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "CSV")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Financial CSV Report", fontWeight = FontWeight.Bold)
                    }

                    // Export JSON Backup
                    OutlinedButton(
                        onClick = {
                            val jsonBackup = viewModel.exportBackup(context)
                            if (jsonBackup != null) {
                                // Copy to clipboard for easy manual saving
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("ExpenseFlow Backup", jsonBackup)
                                clipboard.setPrimaryClip(clip)
                                Toast.makeText(context, "Backup copied to clipboard!", Toast.LENGTH_SHORT).show()

                                // Share via Intent
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "ExpenseFlow Safe Backup File")
                                    putExtra(Intent.EXTRA_TEXT, jsonBackup)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share JSON Backup via"))
                            } else {
                                Toast.makeText(context, "Failed to create backup", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = "Backup")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generate & Copy Backup File", fontWeight = FontWeight.Bold)
                    }

                    // Import JSON Backup
                    OutlinedButton(
                        onClick = {
                            pastedBackupStr = ""
                            showImportBackupDialog = true
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF59E0B)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = "Restore")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import & Restore from Backup", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Modal PIN Access setup dialog
    if (showPinSetupDialog) {
        AlertDialog(
            onDismissRequest = {
                viewModel.saveSetting("app_lock", "false")
                showPinSetupDialog = false
            },
            title = { Text("App Pin Lock Setup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter a numeric 4-digit PIN to lock your financial entries.")
                    OutlinedTextField(
                        value = pinSetupText,
                        onValueChange = {
                            if (it.length <= 4 && it.all { c -> c.isDigit() }) {
                                pinSetupText = it
                                pinSetupError = false
                            }
                        },
                        label = { Text("Enter Numeric PIN") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordTransformationHelper(),
                        isError = pinSetupError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (pinSetupError) {
                        Text("PIN must be exactly 4 digits.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pinSetupText.length == 4) {
                            viewModel.saveSetting("app_lock", "true")
                            viewModel.saveSetting("app_lock_pin", pinSetupText)
                            showPinSetupDialog = false
                            Toast.makeText(context, "PIN Configured Successfully!", Toast.LENGTH_SHORT).show()
                        } else {
                            pinSetupError = true
                        }
                    }
                ) {
                    Text("Enable Lock")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.saveSetting("app_lock", "false")
                        showPinSetupDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    // Modal Backup paste dialog
    if (showImportBackupDialog) {
        AlertDialog(
            onDismissRequest = { showImportBackupDialog = false },
            title = { Text("Paste JSON Backup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Paste your exported ExpenseFlow backup string below. It will merge and restore all settings, categories, and entries.")
                    OutlinedTextField(
                        value = pastedBackupStr,
                        onValueChange = { pastedBackupStr = it },
                        label = { Text("JSON Backup String") },
                        placeholder = { Text("Paste backup code here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        minLines = 4
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pastedBackupStr.trim().isNotEmpty()) {
                            coroutineScope.launch {
                                val success = viewModel.importBackup(pastedBackupStr.trim())
                                if (success) {
                                    Toast.makeText(context, "Restore completed successfully!", Toast.LENGTH_LONG).show()
                                    showImportBackupDialog = false
                                } else {
                                    Toast.makeText(context, "Invalid backup string format!", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                ) {
                    Text("Restore Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportBackupDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PasswordTransformationHelper() = remember { PasswordVisualTransformation() }
