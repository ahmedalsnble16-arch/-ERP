package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoneyOff
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.AppUser
import com.example.data.db.Product
import com.example.data.db.ShowroomTransaction
import com.example.data.model.ModulePermission
import com.example.data.model.ShowroomOpType
import com.example.data.model.formatMoney
import com.example.ui.components.AuditMetaBar
import com.example.ui.components.InfoPill
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncPendingAmber
import com.example.ui.theme.SyncPendingBg
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen

@Composable
fun ShowroomScreen(
    user: AppUser,
    products: List<Product>,
    transactions: List<ShowroomTransaction>,
    onAddTransaction: (ShowroomOpType, Product?, Int, Double, String, String) -> Unit
) {
    var filterType by remember { mutableStateOf<ShowroomOpType?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val canCreate = user.hasPermission(ModulePermission.SHOWROOM_CREATE) ||
        user.hasPermission(ModulePermission.SHOWROOM_EDIT)

    val sales = transactions.filter { it.type == ShowroomOpType.SALE.name }.sumOf { it.amount }
    val returns = transactions.filter { it.type == ShowroomOpType.RETURN.name }.sumOf { it.amount }
    val expenses = transactions.filter { it.type == ShowroomOpType.EXPENSE.name }.sumOf { it.amount }
    val deposits = transactions.filter { it.type == ShowroomOpType.DEPOSIT_TREASURY.name }.sumOf { it.amount }
    val netBalance = sales - returns - expenses - deposits

    val filtered = if (filterType == null) transactions else transactions.filter { it.type == filterType?.name }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("showroom_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "تسجيل حركة معرض")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard(
                        title = "مبيعات المعرض",
                        value = formatMoney(sales),
                        subtitle = "مرتجعات: ${formatMoney(returns)}",
                        icon = Icons.Rounded.PointOfSale,
                        tint = SyncedGreen,
                        containerBg = SyncedBg,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "صافي رصيد المعرض",
                        value = formatMoney(netBalance),
                        subtitle = "مصروفات: ${formatMoney(expenses)}",
                        icon = Icons.Rounded.Storefront,
                        tint = MaterialTheme.colorScheme.primary,
                        containerBg = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("الكل") })
                    ShowroomOpType.entries.forEach { t ->
                        FilterChip(
                            selected = filterType == t,
                            onClick = { filterType = t },
                            label = { Text(t.labelAr, maxLines = 1) }
                        )
                    }
                }
            }

            item {
                SectionHeader(
                    title = "كشف حساب وحركات المعرض",
                    subtitle = "مبيعات، مرتجعات، مصروفات، تحصيل، وتوريد للخزنة"
                )
            }

            items(filtered, key = { it.id }) { tx ->
                val op = ShowroomOpType.entries.firstOrNull { it.name == tx.type } ?: ShowroomOpType.SALE
                val (bg, fg) = when (op) {
                    ShowroomOpType.SALE, ShowroomOpType.COLLECTION -> SyncedBg to SyncedGreen
                    ShowroomOpType.RETURN, ShowroomOpType.EXPENSE -> ConflictBg to ConflictRed
                    ShowroomOpType.DEPOSIT_TREASURY -> SyncPendingBg to SyncPendingAmber
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.productName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${op.labelAr} • ${tx.paymentMethod}" + if (tx.basketsCount > 0) " • ${tx.basketsCount} سلة" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            InfoPill(text = formatMoney(tx.amount), containerColor = bg, contentColor = fg)
                        }
                        if (tx.notes.isNotBlank()) {
                            Text(tx.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        AuditMetaBar(tx.opNumber, tx.opDate, tx.opTime, tx.userName, tx.deviceName, tx.syncStatus)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var opType by remember { mutableStateOf(ShowroomOpType.SALE) }
        var selectedProduct by remember { mutableStateOf(products.firstOrNull()) }
        var baskets by remember { mutableStateOf("1") }
        var amount by remember { mutableStateOf(selectedProduct?.retailPrice?.toString() ?: "0") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("تسجيل حركة معرض جديدة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShowroomOpType.entries.forEach { t ->
                            val allowed = if (t == ShowroomOpType.SALE || t == ShowroomOpType.RETURN)
                                user.hasPermission(ModulePermission.SHOWROOM_CREATE)
                            else user.hasPermission(ModulePermission.SHOWROOM_EDIT)
                            FilterChip(
                                selected = opType == t,
                                enabled = allowed,
                                onClick = { opType = t },
                                label = { Text(t.labelAr, maxLines = 1) }
                            )
                        }
                    }
                    if ((opType == ShowroomOpType.SALE || opType == ShowroomOpType.RETURN) && products.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            products.forEach { p ->
                                FilterChip(
                                    selected = selectedProduct?.id == p.id,
                                    onClick = {
                                        selectedProduct = p
                                        val b = baskets.toIntOrNull() ?: 1
                                        amount = (p.retailPrice * b).toString()
                                    },
                                    label = { Text(p.name, maxLines = 1) }
                                )
                            }
                        }
                        OutlinedTextField(
                            baskets,
                            {
                                baskets = it.filter(Char::isDigit)
                                val b = baskets.toIntOrNull() ?: 0
                                selectedProduct?.let { p -> amount = (p.retailPrice * b).toString() }
                            },
                            label = { Text("عدد السلات") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        amount,
                        { amount = it },
                        label = { Text("المبلغ الإجمالي") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddTransaction(
                        opType,
                        if (opType == ShowroomOpType.SALE || opType == ShowroomOpType.RETURN) selectedProduct else null,
                        baskets.toIntOrNull() ?: 0,
                        amount.toDoubleOrNull() ?: 0.0,
                        "نقدي",
                        notes
                    )
                    showAddDialog = false
                }) { Text("حفظ الحركة") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("إلغاء") } }
        )
    }
}
