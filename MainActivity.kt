package com.example.pharmacydebt // သင့် Project ၏ Package Name ဖြင့် အစားထိုးပါ

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.UUID

// --- Data Models ---
data class DebtItem(
    val id: String = UUID.randomUUID().toString(),
    val supplierName: String, // ဆေးကုမ္ပဏီ သို့မဟုတ် ပွဲရုံအမည်
    val totalDebt: Double,
    val paidFromRevenue: Double = 0.0,
    val paidFromExternalLoan: Double = 0.0
) {
    val remainingDebt: Double
        get() = totalDebt - (paidFromRevenue + paidFromExternalLoan)
}

// --- Main Activity ---
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PharmacyDebtApp()
                }
            }
        }
    }
}

// --- App UI & Logic ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PharmacyDebtApp() {
    // State to hold the list of debts
    var debtList by remember { mutableStateOf(listOf<DebtItem>()) }
    var showAddDebtDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pharmacy Payables", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDebtDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Debt")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Dashboard Summary
            val totalRemaining = debtList.sumOf { it.remainingDebt }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Outstanding Debt", fontSize = 16.sp)
                    Text(
                        text = "Ks ${String.format("%,.0f", totalRemaining)}",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Debt List
            Text("Supplier Debts", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            if (debtList.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No debts recorded yet.", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(debtList) { debt ->
                        DebtCard(debt = debt, onPaymentMade = { updatedDebt ->
                            debtList = debtList.map { if (it.id == updatedDebt.id) updatedDebt else it }
                        })
                    }
                }
            }
        }

        // Add Debt Dialog
        if (showAddDebtDialog) {
            AddDebtDialog(
                onDismiss = { showAddDebtDialog = false },
                onAdd = { supplier, amount ->
                    debtList = debtList + DebtItem(supplierName = supplier, totalDebt = amount)
                    showAddDebtDialog = false
                }
            )
        }
    }
}

@Composable
fun DebtCard(debt: DebtItem, onPaymentMade: (DebtItem) -> Unit) {
    var showPaymentDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(debt.supplierName, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Remaining: Ks ${String.format("%,.0f", debt.remainingDebt)}",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Total: Ks ${String.format("%,.0f", debt.totalDebt)}", fontSize = 14.sp)
                Column(horizontalAlignment = Alignment.End) {
                    Text("Paid (Revenue): Ks ${String.format("%,.0f", debt.paidFromRevenue)}", fontSize = 12.sp, color = Color.Gray)
                    Text("Paid (External Loan): Ks ${String.format("%,.0f", debt.paidFromExternalLoan)}", fontSize = 12.sp, color = Color.Gray)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (debt.remainingDebt > 0) {
                Button(
                    onClick = { showPaymentDialog = true },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Make Payment")
                }
            }
        }
    }

    if (showPaymentDialog) {
        PaymentDialog(
            debt = debt,
            onDismiss = { showPaymentDialog = false },
            onPay = { amount, isFromRevenue ->
                val updatedDebt = if (isFromRevenue) {
                    debt.copy(paidFromRevenue = debt.paidFromRevenue + amount)
                } else {
                    debt.copy(paidFromExternalLoan = debt.paidFromExternalLoan + amount)
                }
                onPaymentMade(updatedDebt)
                showPaymentDialog = false
            }
        )
    }
}

@Composable
fun AddDebtDialog(onDismiss: () -> Unit, onAdd: (String, Double) -> Unit) {
    var supplier by remember { mutableStateOf("") }
    var amountString by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Debt") },
        text = {
            Column {
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Supplier Name") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountString,
                    onValueChange = { amountString = it },
                    label = { Text("Total Amount (Ks)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = amountString.toDoubleOrNull()
                if (supplier.isNotBlank() && amount != null && amount > 0) {
                    onAdd(supplier, amount)
                }
            }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PaymentDialog(debt: DebtItem, onDismiss: () -> Unit, onPay: (Double, Boolean) -> Unit) {
    var amountString by remember { mutableStateOf("") }
    var isFromRevenue by remember { mutableStateOf(true) } // true = Revenue, false = External Loan

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pay ${debt.supplierName}") },
        text = {
            Column {
                Text("Remaining: Ks ${String.format("%,.0f", debt.remainingDebt)}")
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountString,
                    onValueChange = { amountString = it },
                    label = { Text("Payment Amount (Ks)") },
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("Payment Source:", fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = isFromRevenue, onClick = { isFromRevenue = true })
                    Text("Pharmacy Revenue")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !isFromRevenue, onClick = { isFromRevenue = false })
                    Text("External Loan")
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amount = amountString.toDoubleOrNull()
                if (amount != null && amount > 0 && amount <= debt.remainingDebt) {
                    onPay(amount, isFromRevenue)
                }
            }) { Text("Confirm Payment") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
