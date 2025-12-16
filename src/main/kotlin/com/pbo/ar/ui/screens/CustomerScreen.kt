package com.pbo.ar.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pbo.ar.di.AppModule
import com.pbo.ar.domain.model.Customer
import com.pbo.ar.ui.components.*
import com.pbo.ar.ui.util.FormatUtils
import kotlinx.coroutines.launch

@Composable
fun CustomerScreen() {
    val scope = rememberCoroutineScope()
    var customers by remember { mutableStateOf<List<Customer>>(emptyList()) }
    var balances by remember { mutableStateOf<Map<Int, Double>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(false) }
    
    // Dialog State
    var showDialog by remember { mutableStateOf(false) }
    var selectedCustomer by remember { mutableStateOf<Customer?>(null) }

    fun loadData() {
        scope.launch {
            isLoading = true
            try {
                val list = AppModule.customerService.getAllCustomers()
                customers = list
                
                // Fetch balances
                val balanceMap = list.associate { 
                    it.customerId to AppModule.customerService.getCustomerBalance(it.customerId) 
                }
                balances = balanceMap
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadData()
    }

    if (showDialog) {
        CustomerDialog(
            customer = selectedCustomer,
            onDismiss = { 
                showDialog = false
                selectedCustomer = null 
            },
            onConfirm = { name, email, phone, address, limit ->
                scope.launch {
                    try {
                        if (selectedCustomer == null) {
                            AppModule.customerService.createCustomer(name, email, phone, address, limit)
                        } else {
                            AppModule.customerService.updateCustomer(selectedCustomer!!.customerId, name, email, phone, address, limit)
                        }
                        showDialog = false
                        selectedCustomer = null
                        loadData()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Kelola Pelanggan",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { loadData() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Refresh")
                }
                
                Button(onClick = { 
                    selectedCustomer = null
                    showDialog = true 
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Tambah Pelanggan")
                }
            }
        }

        if (isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            // Data Table
            DataTable(
                columns = listOf(
                    DataColumn("Kode", 0.5f),
                    DataColumn("Nama Lengkap", 1.5f),
                    DataColumn("Email", 1.5f),
                    DataColumn("Telepon", 1f),
                    DataColumn("Batas Kredit", 1f),
                    DataColumn("Saldo", 1f)
                ),
                data = customers,
                onRowClick = { 
                    selectedCustomer = it
                    showDialog = true 
                }
            ) { customer ->
                DataRow {
                    DataCell(customer.code, 0.5f)
                    DataCell(customer.name, 1.5f, fontWeight = FontWeight.Medium)
                    DataCell(customer.email, 1.5f)
                    DataCell(customer.phone, 1f)
                    DataCell(FormatUtils.formatCurrency(customer.creditLimit), 1f)
                    
                    val balance = balances[customer.customerId] ?: 0.0
                    DataCell(
                        text = FormatUtils.formatCurrency(balance),
                        weight = 1f,
                        color = if (balance > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = if (balance > 0) FontWeight.Bold else null
                    )
                }
            }
        }
    }
}
