package com.pbo.ar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pbo.ar.di.AppModule
import com.pbo.ar.domain.model.Customer
import com.pbo.ar.domain.model.Payment
import com.pbo.ar.domain.model.PaymentMethod
import com.pbo.ar.ui.components.*
import com.pbo.ar.ui.util.FormatUtils
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen() {
    val scope = rememberCoroutineScope()
    var isCreating by remember { mutableStateOf(false) }
    
    var payments by remember { mutableStateOf<List<Payment>>(emptyList()) }
    var customers by remember { mutableStateOf<List<Customer>>(emptyList()) }
    
    // Form Data
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var expandedCustomerDropdown by remember { mutableStateOf(false) }
    var amountStr by remember { mutableStateOf("") }
    var referenceNumber by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    fun loadData() {
        scope.launch {
            try {
                // Assuming getAllPayments exists. If not, I might need to implement query or fetch per customer.
                // Assuming generic fetch
                 payments = AppModule.paymentService.getAllPayments() 
                customers = AppModule.customerService.getAllCustomers()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    if (isCreating) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isCreating = false }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text("Catat Pembayaran Baru", style = MaterialTheme.typography.headlineSmall)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(modifier = Modifier.width(600.dp)) {
                Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Customer
                    ExposedDropdownMenuBox(
                        expanded = expandedCustomerDropdown,
                        onExpandedChange = { expandedCustomerDropdown = !expandedCustomerDropdown }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.name ?: "Pilih Pelanggan",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCustomerDropdown) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = expandedCustomerDropdown,
                            onDismissRequest = { expandedCustomerDropdown = false }
                        ) {
                            customers.forEach { customer ->
                                DropdownMenuItem(
                                    text = { Text(customer.name) },
                                    onClick = {
                                        selectedCustomer = customer
                                        expandedCustomerDropdown = false
                                    }
                                )
                            }
                        }
                    }
                    
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' }) amountStr = it },
                        label = { Text("Jumlah Pembayaran (Rp)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    OutlinedTextField(
                        value = referenceNumber,
                        onValueChange = { referenceNumber = it },
                        label = { Text("No. Referensi / Bukti Transfer") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Catatan") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    if (selectedCustomer != null) {
                                        val amount = amountStr.toDoubleOrNull() ?: 0.0
                                        if (amount > 0) {
                                            AppModule.paymentService.createPayment(
                                                selectedCustomer!!.customerId,
                                                amount,
                                                PaymentMethod.BANK_TRANSFER,
                                                LocalDate.now(),
                                                referenceNumber,
                                                notes
                                            )
                                            // Reset
                                            isCreating = false
                                            amountStr = ""
                                            referenceNumber = ""
                                            notes = ""
                                            selectedCustomer = null
                                            loadData()
                                        }
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = selectedCustomer != null && amountStr.isNotEmpty()
                    ) {
                        Text("Simpan Pembayaran")
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Riwayat Pembayaran", style = MaterialTheme.typography.headlineMedium)
                Button(onClick = { isCreating = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Catat Pembayaran")
                }
            }
            
            DataTable(
                columns = listOf(
                    DataColumn("No. Pembayaran", 0.5f), // ID
                    DataColumn("Tanggal", 1f),
                    DataColumn("Pelanggan", 1.5f),
                    DataColumn("Metode", 1f),
                    DataColumn("Referensi", 1f),
                    DataColumn("Jumlah", 1f)
                ),
                data = payments
            ) { payment ->
                DataRow {
                    DataCell(payment.paymentId.toString(), 0.5f)
                    DataCell(FormatUtils.formatDate(payment.paymentDate), 1f)
                    val customerName = customers.find { it.customerId == payment.customerId }?.name ?: "Unknown"
                    DataCell(customerName, 1.5f)
                    DataCell(payment.paymentMethod.toDisplayString(), 1f)
                    DataCell(payment.reference, 1f)
                    DataCell(FormatUtils.formatCurrency(payment.amount), 1f, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
