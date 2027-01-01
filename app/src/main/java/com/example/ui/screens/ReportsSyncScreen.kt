package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.AppUser
import com.example.data.db.AuditLogEntry
import com.example.data.db.BackupRecord
import com.example.data.db.Distributor
import com.example.data.db.Product
import com.example.data.db.ProductionBatch
import com.example.data.db.ShowroomTransaction
import com.example.data.db.SyncConflict
import com.example.data.db.TreasuryEntry
import com.example.data.model.ShowroomOpType
import com.example.data.model.TreasuryVoucherType
import com.example.data.model.formatMoney
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoPill
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStatusBadge
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncPendingAmber
import com.example.ui.theme.SyncPendingBg
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen
import com.example.ui.viewmodel.SyncSummary

@Composable
fun ReportsSyncScreen(
    user: AppUser,
    syncSummary: SyncSummary,
    conflicts: List<SyncConflict>,
    backups: List<BackupRecord>,
    auditLogs: List<AuditLogEntry>,
    products: List<Product>,
    batches: List<ProductionBatch>,
    showroomTxs: List<ShowroomTransaction>,
    treasuryEntries: List<TreasuryEntry>,
    distributors: List<Distributor>,
    onRunSync: () -> Unit,
    onResolveConflict: (SyncConflict, Boolean) -> Unit,
    onCreateBackup: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.surface) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("المزامنة", maxLines = 1) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("النسخ", maxLines = 1) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الأرباح", maxLines = 1) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("السجل", maxLines = 1) })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            KpiMetricCard("معلّق", "${syncSummary.pendingCount}", "Pending", Icons.Rounded.CloudQueue, SyncPendingAmber, SyncPendingBg, Modifier.weight(1f))
                            KpiMetricCard("متزامن", "${syncSummary.syncedCount}", "Synced", Icons.Rounded.CloudDone, SyncedGreen, SyncedBg, Modifier.weight(1f))
                            KpiMetricCard("تعارض", "${syncSummary.conflictCount}", "Conflict", Icons.Rounded.WarningAmber, ConflictRed, ConflictBg, Modifier.weight(1f))
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "قاعدة المزامنة الآمنة (Offline-First)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "لا يتم حذف أي سجل من جهاز المستخدم عند المزامنة، بل يُعلّم السجل بحالة «متزامن». وفي حال تعديل مستخدمين لنفس السجل يظهر هنا للمدير العام لاختيار النسخة الصحيحة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (user.isGeneralManager) {
                                    Button(
                                        onClick = onRunSync,
                                        enabled = syncSummary.pendingCount > 0,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("run_sync_button")
                                    ) {
                                        Icon(Icons.Rounded.CloudSync, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (syncSummary.pendingCount > 0) "مزامنة السجلات المعلّقة (${syncSummary.pendingCount})" else "جميع السجلات متزامنة")
                                    }
                                }
                            }
                        }
                    }

                    item { SectionHeader("حل تعارضات المزامنة") }

                    if (conflicts.isEmpty()) {
                        item {
                            EmptyStateCard("لا توجد تعارضات", "جميع نسخ الأجهزة متطابقة.", Icons.Rounded.CloudDone)
                        }
                    } else {
                        items(conflicts, key = { it.id }) { conflict ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (conflict.isResolved) SyncedGreen.copy(alpha = 0.4f) else ConflictRed.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(conflict.entityType, style = MaterialTheme.typography.titleSmall)
                                            Text(conflict.entityKey, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        InfoPill(
                                            text = if (conflict.isResolved) "تم الحل" else "بانتظار القرار",
                                            containerColor = if (conflict.isResolved) SyncedBg else ConflictBg,
                                            contentColor = if (conflict.isResolved) SyncedGreen else ConflictRed
                                        )
                                    }

                                    // Side-by-side comparison cards
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("النسخة المحلية • ${conflict.localUser}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        Text(conflict.localSummary, style = MaterialTheme.typography.bodySmall)
                                        Text(conflict.localTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text("النسخة الأخرى • ${conflict.remoteUser}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                        Text(conflict.remoteSummary, style = MaterialTheme.typography.bodySmall)
                                        Text(conflict.remoteTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }

                                    if (conflict.isResolved) {
                                        InfoPill(
                                            text = "النسخة المعتمدة: ${conflict.resolvedChoice}",
                                            containerColor = SyncedBg,
                                            contentColor = SyncedGreen,
                                            icon = Icons.Rounded.CheckCircle
                                        )
                                    } else if (user.isGeneralManager) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { onResolveConflict(conflict, true) }, modifier = Modifier.weight(1f)) {
                                                Text("اعتماد المحلية")
                                            }
                                            OutlinedButton(onClick = { onResolveConflict(conflict, false) }, modifier = Modifier.weight(1f)) {
                                                Text("اعتماد الأخرى")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("النسخ الاحتياطي المحلي (JSON Snapshot)", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "ينشئ التطبيق نسخة احتياطية كاملة محفوظة محلياً داخل تخزين التطبيق الآمن لحماية بيانات المعمل دون إنترنت.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (user.isGeneralManager) {
                                    Button(
                                        onClick = onCreateBackup,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("create_backup_button")
                                    ) {
                                        Icon(Icons.Rounded.Backup, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("إنشاء نسخة احتياطية الآن")
                                    }
                                }
                            }
                        }
                    }

                    if (backups.isEmpty()) {
                        item {
                            EmptyStateCard(
                                "لا توجد نسخ احتياطية بعد",
                                "اضغط الزر أعلاه لإنشاء أول نسخة احتياطية محلية.",
                                Icons.Rounded.Backup
                            )
                        }
                    } else {
                        items(backups, key = { it.id }) { b ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(b.fileName, style = MaterialTheme.typography.titleSmall)
                                        Text("${b.createdAt} • ${b.createdBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    InfoPill("${b.recordCount} سجل", SyncedBg, SyncedGreen)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                val showroomSales = showroomTxs.filter { it.type == ShowroomOpType.SALE.name }.sumOf { it.amount }
                val showroomExpenses = showroomTxs.filter { it.type == ShowroomOpType.EXPENSE.name }.sumOf { it.amount }
                val receipts = treasuryEntries.filter { it.type == TreasuryVoucherType.RECEIPT.name }.sumOf { it.amount }
                val payments = treasuryEntries.filter { it.type == TreasuryVoucherType.PAYMENT.name }.sumOf { it.amount }
                val stockValue = products.sumOf { it.stockBaskets * it.basketCost }
                val netProfitEstimate = showroomSales + receipts - payments - showroomExpenses
                val totalProduced = batches.sumOf { it.producedBaskets }
                val totalDamaged = batches.sumOf { it.damagedBaskets }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader("ملخص التقارير والأرباح", "متاح للمدير العام ومن يملك صلاحية الاعتماد المالي")
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiMetricCard("مبيعات المعرض", formatMoney(showroomSales), "مصروفات: ${formatMoney(showroomExpenses)}", Icons.Rounded.Assessment, SyncedGreen, SyncedBg, Modifier.weight(1f))
                            KpiMetricCard("قيمة المخزون الجاهز", formatMoney(stockValue), "${products.sumOf { it.stockBaskets }} سلة", Icons.Rounded.Assessment, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiMetricCard("صافي التدفق التقديري", formatMoney(netProfitEstimate), "قبض - صرف - مصروفات", Icons.Rounded.Assessment, if (netProfitEstimate >= 0) SyncedGreen else ConflictRed, if (netProfitEstimate >= 0) SyncedBg else ConflictBg, Modifier.weight(1f))
                            KpiMetricCard("ذمم الموزعين", formatMoney(distributors.sumOf { it.balanceDue }), "${distributors.size} موزعين", Icons.Rounded.Assessment, SyncPendingAmber, SyncPendingBg, Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("كفاءة دورة الإنتاج", style = MaterialTheme.typography.titleSmall)
                                Text("إجمالي السلات المنتجة: $totalProduced سلة", style = MaterialTheme.typography.bodyMedium)
                                Text("إجمالي التالف: $totalDamaged سلة", style = MaterialTheme.typography.bodyMedium, color = if (totalDamaged > 0) ConflictRed else SyncedGreen)
                                Text("إجمالي السندات المعتمدة: ${treasuryEntries.count { it.isApproved }} من ${treasuryEntries.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        SectionHeader("سجل العمليات الكامل (Audit Trail)", "رقم العملية، الوقت، التاريخ، المستخدم، الجهاز، الحالة")
                    }
                    items(auditLogs, key = { it.id }) { log ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(log.operationType, style = MaterialTheme.typography.titleSmall)
                                    SyncStatusBadge(log.syncStatus)
                                }
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        "${log.opNumber} • ${log.opDate} ${log.opTime} • ${log.userName} • ${log.deviceName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
