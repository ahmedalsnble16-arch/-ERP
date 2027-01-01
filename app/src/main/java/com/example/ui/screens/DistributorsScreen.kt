package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.AppUser
import com.example.data.db.Distributor
import com.example.data.db.DistributorTransaction
import com.example.data.db.Product
import com.example.data.model.DistributorOpType
import com.example.data.model.ModulePermission
import com.example.data.model.formatMoney
import com.example.ui.components.AuditMetaBar
import com.example.ui.components.InfoPill
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen

@Composable
fun DistributorsScreen(
    user: AppUser,
    distributors: List<Distributor>,
    products: List<Product>,
    transactions: List<DistributorTransaction>,
    onAddDistributor: (String, String, String, String) -> Unit,
    onAddTx: (Distributor, DistributorOpType, Product?, Int, Double, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedDistFilter by remember { mutableStateOf<Long?>(null) }
    var showAddDistDialog by remember { mutableStateOf(false) }
    var txDialogTarget by remember { mutableStateOf<Distributor?>(null) }

    val canCreateTx = user.hasPermission(ModulePermission.DIST_CREATE)
    val canEdit = user.hasPermission(ModulePermission.DIST_EDIT)
    val totalDue = distributors.sumOf { it.balanceDue }
    val totalCollected = transactions.filter { it.type == DistributorOpType.COLLECTION.name }.sumOf { it.amount }

    Scaffold(
        floatingActionButton = {
            if (canEdit && selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDistDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_distributor_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة موزع")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الموزعون والسيارات", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("كشف الحساب والحركات", maxLines = 1) })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiMetricCard("إجمالي الذمم", formatMoney(totalDue), "${distributors.size} موزعين", Icons.Rounded.LocalShipping, ConflictRed, ConflictBg, Modifier.weight(1f))
                                KpiMetricCard("التحصيل اليوم", formatMoney(totalCollected), "مرتبط بالخزنة", Icons.Rounded.Payments, SyncedGreen, SyncedBg, Modifier.weight(1f))
                            }
                        }
                        item { SectionHeader("سيارات التوزيع وأرصدة الموزعين") }
                        items(distributors, key = { it.id }) { dist ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(dist.name, style = MaterialTheme.typography.titleMedium)
                                            Text("${dist.routeArea} • ${dist.vehicleNumber} • ${dist.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        InfoPill(
                                            text = "الرصيد: ${formatMoney(dist.balanceDue)}",
                                            containerColor = if (dist.balanceDue > 0) ConflictBg else SyncedBg,
                                            contentColor = if (dist.balanceDue > 0) ConflictRed else SyncedGreen
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (canCreateTx || canEdit) {
                                            OutlinedButton(
                                                onClick = { txDialogTarget = dist },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.LocalShipping, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("تحميل / مرتجع / تحصيل")
                                            }
                                        }
                                        TextButton(onClick = {
                                            selectedDistFilter = dist.id
                                            selectedTab = 1
                                        }) {
                                            Text("كشف الحساب")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val filtered = if (selectedDistFilter == null) transactions else transactions.filter { it.distributorId == selectedDistFilter }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = selectedDistFilter == null, onClick = { selectedDistFilter = null }, label = { Text("الكل") })
                                distributors.forEach { d ->
                                    FilterChip(selected = selectedDistFilter == d.id, onClick = { selectedDistFilter = d.id }, label = { Text(d.name) })
                                }
                            }
                        }
                        items(filtered, key = { it.id }) { tx ->
                            val op = DistributorOpType.entries.firstOrNull { it.name == tx.type } ?: DistributorOpType.VEHICLE_LOAD
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text("${tx.distributorName} • ${op.labelAr}", style = MaterialTheme.typography.titleSmall)
                                            Text("${tx.productName}" + if (tx.basketsCount > 0) " (${tx.basketsCount} سلة)" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        InfoPill(
                                            formatMoney(tx.amount),
                                            if (op == DistributorOpType.COLLECTION || op == DistributorOpType.RETURN) SyncedBg else MaterialTheme.colorScheme.primaryContainer,
                                            if (op == DistributorOpType.COLLECTION || op == DistributorOpType.RETURN) SyncedGreen else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    AuditMetaBar(tx.opNumber, tx.opDate, tx.opTime, tx.userName, tx.deviceName, tx.syncStatus)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDistDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var route by remember { mutableStateOf("") }
        var vehicle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDistDialog = false },
            title = { Text("إضافة موزع جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("اسم الموزع") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(route, { route = it }, label = { Text("خط التوزيع") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(vehicle, { vehicle = it }, label = { Text("رقم السيارة") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onAddDistributor(name, phone, route.ifBlank { "خط جديد" }, vehicle.ifBlank { "فان جديد" })
                    showAddDistDialog = false
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddDistDialog = false }) { Text("إلغاء") } }
        )
    }

    txDialogTarget?.let { dist ->
        var opType by remember { mutableStateOf(DistributorOpType.VEHICLE_LOAD) }
        var product by remember { mutableStateOf(products.firstOrNull()) }
        var baskets by remember { mutableStateOf("10") }
        var amount by remember { mutableStateOf((product?.wholesalePrice?.times(10) ?: 0.0).toString()) }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { txDialogTarget = null },
            title = { Text("حركة للموزع: ${dist.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DistributorOpType.entries.forEach { t ->
                            FilterChip(selected = opType == t, onClick = { opType = t }, label = { Text(t.labelAr) })
                        }
                    }
                    if (opType != DistributorOpType.COLLECTION && products.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            products.forEach { p ->
                                FilterChip(selected = product?.id == p.id, onClick = {
                                    product = p
                                    val b = baskets.toIntOrNull() ?: 1
                                    amount = (p.wholesalePrice * b).toString()
                                }, label = { Text(p.name, maxLines = 1) })
                            }
                        }
                        OutlinedTextField(baskets, {
                            baskets = it.filter(Char::isDigit)
                            val b = baskets.toIntOrNull() ?: 0
                            product?.let { p -> amount = (p.wholesalePrice * b).toString() }
                        }, label = { Text("عدد السلات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    }
                    OutlinedTextField(amount, { amount = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddTx(dist, opType, if (opType == DistributorOpType.COLLECTION) null else product, baskets.toIntOrNull() ?: 0, amount.toDoubleOrNull() ?: 0.0, notes)
                    txDialogTarget = null
                }) { Text("حفظ الحركة") }
            },
            dismissButton = { TextButton(onClick = { txDialogTarget = null }) { Text("إلغاء") } }
        )
    }
}
