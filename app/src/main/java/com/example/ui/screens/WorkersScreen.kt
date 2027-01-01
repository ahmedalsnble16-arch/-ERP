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
import androidx.compose.material.icons.rounded.Groups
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
import com.example.data.db.Worker
import com.example.data.db.WorkerTransaction
import com.example.data.model.ModulePermission
import com.example.data.model.WorkerOpType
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
fun WorkersScreen(
    user: AppUser,
    workers: List<Worker>,
    transactions: List<WorkerTransaction>,
    onAddWorker: (String, String, String, Double, Double) -> Unit,
    onAddTx: (Worker, WorkerOpType, Double, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedWorkerFilter by remember { mutableStateOf<Long?>(null) }
    var showAddWorker by remember { mutableStateOf(false) }
    var txTarget by remember { mutableStateOf<Worker?>(null) }

    val canCreateTx = user.hasPermission(ModulePermission.WORKERS_CREATE)
    val canEdit = user.hasPermission(ModulePermission.WORKERS_EDIT)
    val totalAdvances = workers.sumOf { it.currentAdvance }
    val totalBonuses = workers.sumOf { it.totalBonuses }

    Scaffold(
        floatingActionButton = {
            if (canEdit && selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddWorker = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_worker_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "إضافة عامل")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("العمال والرواتب", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("كشف الحساب", maxLines = 1) })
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
                                KpiMetricCard("إجمالي السلف", formatMoney(totalAdvances), "${workers.size} عمال", Icons.Rounded.Groups, ConflictRed, ConflictBg, Modifier.weight(1f))
                                KpiMetricCard("البرانيات والمكافآت", formatMoney(totalBonuses), "الحوافز الإضافية", Icons.Rounded.Payments, SyncedGreen, SyncedBg, Modifier.weight(1f))
                            }
                        }
                        item { SectionHeader("سجل العمال (السلف • البرانيات • الرواتب)") }
                        items(workers, key = { it.id }) { worker ->
                            val netDue = (worker.monthlySalary + worker.totalBonuses - worker.currentAdvance).coerceAtLeast(0.0)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(worker.name, style = MaterialTheme.typography.titleMedium)
                                            Text("${worker.roleTitle} • ${worker.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        InfoPill("صافي: ${formatMoney(netDue)}", SyncedBg, SyncedGreen)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        InfoPill("راتب: ${formatMoney(worker.monthlySalary)}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                        InfoPill("سلفة: ${formatMoney(worker.currentAdvance)}", ConflictBg, ConflictRed)
                                        InfoPill("برانية: ${formatMoney(worker.totalBonuses)}", SyncPendingBg, SyncPendingAmber)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (canCreateTx) {
                                            OutlinedButton(onClick = { txTarget = worker }, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Rounded.Payments, null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("سلفة / برانية / راتب")
                                            }
                                        }
                                        TextButton(onClick = {
                                            selectedWorkerFilter = worker.id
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
                    val filtered = if (selectedWorkerFilter == null) transactions else transactions.filter { it.workerId == selectedWorkerFilter }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = selectedWorkerFilter == null, onClick = { selectedWorkerFilter = null }, label = { Text("الكل") })
                                workers.forEach { w ->
                                    FilterChip(selected = selectedWorkerFilter == w.id, onClick = { selectedWorkerFilter = w.id }, label = { Text(w.name) })
                                }
                            }
                        }
                        items(filtered, key = { it.id }) { tx ->
                            val op = WorkerOpType.entries.firstOrNull { it.name == tx.type } ?: WorkerOpType.ADVANCE
                            val (bg, fg) = when (op) {
                                WorkerOpType.ADVANCE -> ConflictBg to ConflictRed
                                WorkerOpType.BONUS -> SyncPendingBg to SyncPendingAmber
                                WorkerOpType.SALARY -> SyncedBg to SyncedGreen
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${tx.workerName} • ${op.labelAr}", style = MaterialTheme.typography.titleSmall)
                                        InfoPill(formatMoney(tx.amount), bg, fg)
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
            }
        }
    }

    if (showAddWorker) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var daily by remember { mutableStateOf("25") }
        var monthly by remember { mutableStateOf("650") }
        AlertDialog(
            onDismissRequest = { showAddWorker = false },
            title = { Text("إضافة عامل جديد") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("اسم العامل") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(role, { role = it }, label = { Text("المسمى / القسم") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("رقم الهاتف") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(daily, { daily = it }, label = { Text("اليومية") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(monthly, { monthly = it }, label = { Text("الراتب الشهري") }, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(enabled = name.isNotBlank(), onClick = {
                    onAddWorker(name, role.ifBlank { "عامل إنتاج" }, phone, daily.toDoubleOrNull() ?: 0.0, monthly.toDoubleOrNull() ?: 0.0)
                    showAddWorker = false
                }) { Text("إضافة") }
            },
            dismissButton = { TextButton(onClick = { showAddWorker = false }) { Text("إلغاء") } }
        )
    }

    txTarget?.let { worker ->
        var type by remember { mutableStateOf(WorkerOpType.ADVANCE) }
        var amount by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { txTarget = null },
            title = { Text("تسجيل حركة: ${worker.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WorkerOpType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = {
                                type = t
                                if (t == WorkerOpType.SALARY) {
                                    amount = (worker.monthlySalary + worker.totalBonuses - worker.currentAdvance).coerceAtLeast(0.0).toString()
                                }
                            }, label = { Text(t.labelAr) })
                        }
                    }
                    OutlinedTextField(amount, { amount = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = (amount.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                    onAddTx(worker, type, amount.toDoubleOrNull() ?: 0.0, notes)
                    txTarget = null
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { txTarget = null }) { Text("إلغاء") } }
        )
    }
}
