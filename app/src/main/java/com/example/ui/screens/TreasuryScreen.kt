package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Verified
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
import com.example.data.db.TreasuryEntry
import com.example.data.model.ModulePermission
import com.example.data.model.TreasuryVoucherType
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
fun TreasuryScreen(
    user: AppUser,
    entries: List<TreasuryEntry>,
    onAddEntry: (TreasuryVoucherType, String, String, Double, String) -> Unit,
    onApproveEntry: (Long) -> Unit
) {
    var filter by remember { mutableStateOf<TreasuryVoucherType?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    val canCreate = user.hasPermission(ModulePermission.ACC_CREATE)
    val canApprove = user.hasPermission(ModulePermission.ACC_APPROVE)

    val receipts = entries.filter { it.type == TreasuryVoucherType.RECEIPT.name }.sumOf { it.amount }
    val payments = entries.filter { it.type == TreasuryVoucherType.PAYMENT.name }.sumOf { it.amount }
    val balance = receipts - payments
    val filtered = if (filter == null) entries else entries.filter { it.type == filter?.name }

    Scaffold(
        floatingActionButton = {
            if (canCreate) {
                FloatingActionButton(
                    onClick = { showAdd = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("treasury_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "سند قبض أو صرف")
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                KpiMetricCard(
                    title = "الرصيد الصافي للخزنة",
                    value = formatMoney(balance),
                    subtitle = "القبض: ${formatMoney(receipts)}  •  الصرف: ${formatMoney(payments)}",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    tint = if (balance >= 0) SyncedGreen else ConflictRed,
                    containerBg = if (balance >= 0) SyncedBg else ConflictBg
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiMetricCard("إجمالي القبض", formatMoney(receipts), "وارد الخزنة", Icons.Rounded.ArrowDownward, SyncedGreen, SyncedBg, Modifier.weight(1f))
                    KpiMetricCard("إجمالي الصرف", formatMoney(payments), "منصرف الخزنة", Icons.Rounded.ArrowUpward, ConflictRed, ConflictBg, Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("اليومية الكاملة") })
                    FilterChip(selected = filter == TreasuryVoucherType.RECEIPT, onClick = { filter = TreasuryVoucherType.RECEIPT }, label = { Text("القبض") })
                    FilterChip(selected = filter == TreasuryVoucherType.PAYMENT, onClick = { filter = TreasuryVoucherType.PAYMENT }, label = { Text("الصرف") })
                }
            }
            item { SectionHeader("سندات القبض والصرف واليومية") }
            items(filtered, key = { it.id }) { entry ->
                val isReceipt = entry.type == TreasuryVoucherType.RECEIPT.name
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.partyName, style = MaterialTheme.typography.titleSmall)
                                Text("${if (isReceipt) "سند قبض" else "سند صرف"} • ${entry.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            InfoPill(
                                text = (if (isReceipt) "+" else "-") + formatMoney(entry.amount),
                                containerColor = if (isReceipt) SyncedBg else ConflictBg,
                                contentColor = if (isReceipt) SyncedGreen else ConflictRed
                            )
                        }
                        if (entry.notes.isNotBlank()) {
                            Text(entry.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            InfoPill(
                                text = if (entry.isApproved) "معتمد" else "بانتظار الاعتماد",
                                containerColor = if (entry.isApproved) SyncedBg else SyncPendingBg,
                                contentColor = if (entry.isApproved) SyncedGreen else SyncPendingAmber,
                                icon = if (entry.isApproved) Icons.Rounded.Verified else null
                            )
                            if (!entry.isApproved && canApprove) {
                                OutlinedButton(onClick = { onApproveEntry(entry.id) }) {
                                    Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("اعتماد")
                                }
                            }
                        }
                        AuditMetaBar(entry.opNumber, entry.opDate, entry.opTime, entry.userName, entry.deviceName, entry.syncStatus)
                    }
                }
            }
        }
    }

    if (showAdd) {
        var type by remember { mutableStateOf(TreasuryVoucherType.RECEIPT) }
        var category by remember { mutableStateOf("توريد معرض") }
        var party by remember { mutableStateOf("") }
        var amount by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("إضافة سند خزنة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TreasuryVoucherType.entries.forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.labelAr) })
                        }
                    }
                    OutlinedTextField(party, { party = it }, label = { Text("الجهة / الشخص") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(category, { category = it }, label = { Text("البند / التصنيف") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(amount, { amount = it }, label = { Text("المبلغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("البيان / ملاحظات") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(enabled = party.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0, onClick = {
                    onAddEntry(type, category, party, amount.toDoubleOrNull() ?: 0.0, notes)
                    showAdd = false
                }) { Text("حفظ السند") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("إلغاء") } }
        )
    }
}
