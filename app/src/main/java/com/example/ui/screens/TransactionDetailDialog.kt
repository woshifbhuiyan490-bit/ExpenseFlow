package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.viewmodel.FinanceViewModel
import com.example.viewmodel.TransactionItem

@Composable
fun TransactionDetailDialog(
    viewModel: FinanceViewModel,
    item: TransactionItem,
    onDismiss: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currencySymbol by viewModel.currency.collectAsState()
    val isPrivateMode by viewModel.isPrivateMode.collectAsState()

    var showDeleteConfirm by remember { mutableStateOf(false) }

    val formattedAmount = if (isPrivateMode) {
        "••••"
    } else {
        "$currencySymbol${String.format("%,.2f", item.amount)}"
    }

    val isExpense = item is TransactionItem.Expense
    val typeName = if (isExpense) "Expense" else "Income"
    val accentColor = if (isExpense) MaterialTheme.colorScheme.error else Color(0xFF22C55E)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(item.colorLabel?.let { Color(android.graphics.Color.parseColor(it)) } ?: accentColor)
                )
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { viewModel.toggleFavorite(item) }
                ) {
                    Icon(
                        imageVector = if (item.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (item.isFavorite) Color(0xFFEF4444) else MaterialTheme.colorScheme.outline
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Amount Badge
                Surface(
                    color = accentColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = typeName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formattedAmount,
                            style = MaterialTheme.typography.headlineLarge,
                            color = accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Row Grid Details
                DetailRow(label = "Category", value = item.category, icon = Icons.Default.Category)
                DetailRow(label = "Date", value = item.date, icon = Icons.Default.CalendarToday)
                DetailRow(label = "Time", value = item.time, icon = Icons.Default.AccessTime)

                if (item is TransactionItem.Expense) {
                    DetailRow(label = "Payment Method", value = item.entity.paymentMethod, icon = Icons.Default.CreditCard)
                    
                    item.entity.location?.let {
                        if (it.isNotEmpty()) {
                            DetailRow(label = "Location", value = it, icon = Icons.Default.LocationOn)
                        }
                    }

                    if (item.entity.repeatExpense) {
                        DetailRow(label = "Repeat Mode", value = "Repeats Monthly", icon = Icons.Default.Replay)
                    }

                    item.entity.receiptImagePath?.let {
                        if (it.isNotEmpty()) {
                            DetailRow(label = "Receipt Reference", value = it, icon = Icons.Default.Receipt)
                        }
                    }
                }

                if (item.tags.isNotEmpty()) {
                    DetailRow(label = "Tags", value = item.tags, icon = Icons.Default.LocalOffer)
                }

                if (item.notes.isNotEmpty()) {
                    Divider()
                    Column {
                        Text(
                            text = "Notes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Edit
                    Button(
                        onClick = {
                            onDismiss()
                            onEditClick()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit")
                    }

                    // Duplicate
                    OutlinedButton(
                        onClick = {
                            viewModel.duplicateTransaction(item)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Duplicate")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Share
                    OutlinedButton(
                        onClick = {
                            shareTransaction(context, item, currencySymbol)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share")
                    }

                    // Delete
                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Confirm Deletion", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to permanently delete this transaction? This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteTransaction(item)
                        showDeleteConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun DetailRow(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private fun shareTransaction(context: Context, item: TransactionItem, currency: String) {
    val details = StringBuilder()
    val isExpense = item is TransactionItem.Expense
    details.append("--- ExpenseFlow Transaction ---\n")
    details.append("Type: ${if (isExpense) "Expense" else "Income"}\n")
    details.append("Title: ${item.title}\n")
    details.append("Amount: $currency${String.format("%,.2f", item.amount)}\n")
    details.append("Category: ${item.category}\n")
    details.append("Date: ${item.date} ${item.time}\n")
    if (isExpense) {
        details.append("Payment Method: ${(item as TransactionItem.Expense).entity.paymentMethod}\n")
    }
    if (item.notes.isNotEmpty()) {
        details.append("Notes: ${item.notes}\n")
    }
    if (item.tags.isNotEmpty()) {
        details.append("Tags: ${item.tags}\n")
    }
    details.append("-----------------------------\n")

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Transaction Details: ${item.title}")
        putExtra(Intent.EXTRA_TEXT, details.toString())
    }
    context.startActivity(Intent.createChooser(intent, "Share Transaction via"))
}
