package com.pbo.ar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pbo.ar.di.AppModule
import com.pbo.ar.domain.model.Customer
import com.pbo.ar.domain.model.Invoice
import com.pbo.ar.domain.model.InvoiceStatus
import com.pbo.ar.ui.components.*
import com.pbo.ar.ui.util.FormatUtils
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceScreen() {
    val scope = rememberCoroutineScope()
    var isCreating by remember { mutableStateOf(false) }
    
    // List Data
    var invoices by remember { mutableStateOf<List<Invoice>>(emptyList()) }
    var customers by remember { mutableStateOf<List<Customer>>(emptyList()) }
    
    // Create Form Data
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }
    var expandedCustomerDropdown by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var lineItems by remember { mutableStateOf(mutableListOf<LineItemEntry>()) }

    fun loadData() {
        scope.launch {
            try {
                invoices = AppModule.invoiceService.getAllInvoices()
                customers = AppModule.customerService.getAllCustomers()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    // Helper to translate status
    fun translateStatus(status: InvoiceStatus): String {
        return when(status) {
            InvoiceStatus.DRAFT -> "Konsep"
            InvoiceStatus.SENT -> "Terkirim"
            InvoiceStatus.PARTIAL_PAID -> "Dibayar Sebagian"
            InvoiceStatus.PAID -> "Lunas"
            InvoiceStatus.OVERDUE -> "Jatuh Tempo"
            InvoiceStatus.CANCELLED -> "Batal"
        }
    }

    if (isCreating) {
        // CREATE INVOICE FORM
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isCreating = false }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                }
                Text("Buat Faktur Baru", style = MaterialTheme.typography.headlineSmall)
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Customer Selection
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
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Catatan") },
                modifier = Modifier.fillMaxWidth()
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Item Faktur", style = MaterialTheme.typography.titleMedium)
            
            // Line Items List
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(lineItems) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = item.description,
                            onValueChange = { item.description = it },
                            label = { Text("Deskripsi") },
                            modifier = Modifier.weight(2f)
                        )
                        OutlinedTextField(
                            value = item.qty,
                            onValueChange = { item.qty = it },
                            label = { Text("Qty") },
                            modifier = Modifier.weight(0.7f)
                        )
                        OutlinedTextField(
                            value = item.price,
                            onValueChange = { item.price = it },
                            label = { Text("Harga") },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { lineItems.remove(item) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            
            Button(onClick = { lineItems.add(LineItemEntry()) }) {
                Text("Tambah Item")
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                if (selectedCustomer != null) {
                                    val invoiceResult = AppModule.invoiceService.createInvoice(
                                        customerId = selectedCustomer!!.customerId,
                                        dueDate = LocalDate.now().plusDays(30),
                                        notes = notes
                                    )
                                    
                                    val invoiceId = (invoiceResult as? com.pbo.ar.domain.model.Result.Success)?.data?.invoiceId
                                    if (invoiceId != null) {
                                        lineItems.forEach { item ->
                                            val qty = item.qty.toIntOrNull() ?: 1
                                            val price = item.price.toDoubleOrNull() ?: 0.0
                                            if (item.description.isNotEmpty()) {
                                                AppModule.invoiceService.addLineItem(invoiceId, item.description, qty, price)
                                            }
                                        }
                                        isCreating = false
                                        loadData()
                                    }
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    },
                    enabled = selectedCustomer != null && lineItems.isNotEmpty()
                ) {
                    Text("Simpan Faktur")
                }
            }
        }
    } else {
        // LIST VIEW
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Daftar Faktur", style = MaterialTheme.typography.headlineMedium)
                Button(onClick = { 
                    lineItems.clear()
                    selectedCustomer = null
                    notes = ""
                    isCreating = true 
                }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Buat Faktur")
                }
            }
            
            DataTable(
                columns = listOf(
                    DataColumn("No. Faktur", 0.8f),
                    DataColumn("Tanggal", 1f),
                    DataColumn("Pelanggan", 1.5f),
                    DataColumn("Total", 1f),
                    DataColumn("Status", 1f)
                ),
                data = invoices
            ) { invoice ->
                DataRow {
                    DataCell(invoice.invoiceNumber, 0.8f, fontWeight = FontWeight.Bold)
                    DataCell(FormatUtils.formatDate(invoice.invoiceDate), 1f)
                    val customerName = customers.find { it.customerId == invoice.customerId }?.name ?: "Unknown"
                    DataCell(customerName, 1.5f)
                    
                    DataCell(FormatUtils.formatCurrency(invoice.totalAmount), 1f)
                    DataCell(
                        translateStatus(invoice.status), 
                        1f,
                        color = if (invoice.status == InvoiceStatus.PAID) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

// Mutable class for form state
class LineItemEntry {
    var description by mutableStateOf("")
    var qty by mutableStateOf("1")
    var price by mutableStateOf("0")
}
