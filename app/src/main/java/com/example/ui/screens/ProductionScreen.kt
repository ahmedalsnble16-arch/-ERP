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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.db.AppUser
import com.example.data.db.Product
import com.example.data.db.ProductionBatch
import com.example.data.db.RawMaterial
import com.example.data.model.ModulePermission
import com.example.ui.components.AuditMetaBar
import com.example.ui.components.EmptyStateCard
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
fun ProductionScreen(
    user: AppUser,
    products: List<Product>,
    rawMaterials: List<RawMaterial>,
    batches: List<ProductionBatch>,
    onAddBatch: (
        product: Product,
        planned: Int,
        produced: Int,
        damaged: Int,
        flourKg: Double,
        sugarKg: Double,
        oilL: Double,
        eggs: Int,
        yeastKg: Double,
        notes: String
    ) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }

    val canCreate = user.hasPermission(ModulePermission.PROD_CREATE)
    val totalPlanned = batches.sumOf { it.plannedBaskets }
    val totalProduced = batches.sumOf { it.producedBaskets }
    val totalDamaged = batches.sumOf { it.damagedBaskets }

    Scaffold(
        floatingActionButton = {
            if (canCreate && products.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_production_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "تسجيل دفعة إنتاج")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("الإنتاج والخطة", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("المواد المطلوبة", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("كشف المقارنة", maxLines = 1) })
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
                                KpiMetricCard(
                                    title = "إجمالي الإنتاج",
                                    value = "$totalProduced سلة",
                                    subtitle = "المخطط: $totalPlanned سلة",
                                    icon = Icons.Rounded.BakeryDining,
                                    tint = MaterialTheme.colorScheme.primary,
                                    containerBg = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    title = "التالف",
                                    value = "$totalDamaged سلة",
                                    subtitle = "نسبة الفاقد: ${if (totalPlanned > 0) (totalDamaged * 100 / totalPlanned) else 0}%",
                                    icon = Icons.Rounded.WarningAmber,
                                    tint = if (totalDamaged > 0) ConflictRed else SyncedGreen,
                                    containerBg = if (totalDamaged > 0) ConflictBg else SyncedBg,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        item {
                            SectionHeader(
                                title = "دفعات الإنتاج اليومية",
                                subtitle = "ملاحظة صلاحيات: لا يظهر في هذا القسم الخزنة أو الأرباح أو العمال أو الموردين"
                            )
                        }
                        if (batches.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "لا توجد دفعات إنتاج بعد",
                                    subtitle = "اضغط زر الإضافة لتسجيل أول دفعة إنتاج.",
                                    icon = Icons.Rounded.BakeryDining
                                )
                            }
                        } else {
                            items(batches, key = { it.id }) { batch ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(batch.productName, style = MaterialTheme.typography.titleSmall)
                                            InfoPill(
                                                text = batch.status,
                                                containerColor = SyncedBg,
                                                contentColor = SyncedGreen,
                                                icon = Icons.Rounded.CheckCircle
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            InfoPill("مخطط: ${batch.plannedBaskets}", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                                            InfoPill("منتج: ${batch.producedBaskets}", SyncedBg, SyncedGreen)
                                            InfoPill(
                                                "تالف: ${batch.damagedBaskets}",
                                                if (batch.damagedBaskets > 0) ConflictBg else MaterialTheme.colorScheme.surfaceVariant,
                                                if (batch.damagedBaskets > 0) ConflictRed else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = "خامات مستخدمة: دقيق ${batch.rawFlourKg} كغ • سكر ${batch.rawSugarKg} كغ • زيت ${batch.rawOilL} لتر • بيض ${batch.rawEggsCount} • خميرة ${batch.rawYeastKg} كغ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (batch.notes.isNotBlank()) {
                                            Text(
                                                text = "ملاحظة: ${batch.notes}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        AuditMetaBar(
                                            opNumber = batch.opNumber,
                                            opDate = batch.opDate,
                                            opTime = batch.opTime,
                                            userName = batch.userName,
                                            deviceName = batch.deviceName,
                                            syncStatus = batch.syncStatus
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Required Raw Materials view (strictly hides supplier & unitCost!)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SectionHeader(
                                title = "المواد الخام المطلوبة والمتوفرة",
                                subtitle = "مخفي عن قسم الإنتاج: أسعار الموردين والتكاليف المالية"
                            )
                        }
                        items(rawMaterials, key = { it.id }) { mat ->
                            val low = mat.quantity <= mat.minThreshold
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (low) ConflictRed.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(mat.name, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "الحد الأدنى المطلوب: ${mat.minThreshold} ${mat.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    InfoPill(
                                        text = "${mat.quantity} ${mat.unit}" + if (low) " • منخفض" else "",
                                        containerColor = if (low) ConflictBg else SyncedBg,
                                        contentColor = if (low) ConflictRed else SyncedGreen,
                                        icon = Icons.Rounded.Grain
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Comparison Report (كشف المقارنة)
                    val efficiency = if (totalPlanned > 0) totalProduced.toFloat() / totalPlanned.toFloat() else 0f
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
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("نسبة تحقيق خطة الإنتاج", style = MaterialTheme.typography.titleMedium)
                                        InfoPill(
                                            text = "${(efficiency * 100).toInt()}%",
                                            containerColor = if (efficiency >= 0.9f) SyncedBg else SyncPendingBg,
                                            contentColor = if (efficiency >= 0.9f) SyncedGreen else SyncPendingAmber,
                                            icon = Icons.Rounded.CompareArrows
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { efficiency.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    Text(
                                        text = "المخطط: $totalPlanned سلة  •  المنتج الفعلي: $totalProduced سلة  •  التالف/الفارق: $totalDamaged سلة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        items(batches, key = { it.id }) { batch ->
                            val diff = batch.producedBaskets - batch.plannedBaskets
                            val ratio = if (batch.plannedBaskets > 0) batch.producedBaskets.toFloat() / batch.plannedBaskets else 0f
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(batch.productName, style = MaterialTheme.typography.titleSmall)
                                        InfoPill(
                                            text = if (diff == 0) "مطابق 100%" else "فارق: $diff سلة",
                                            containerColor = if (diff == 0) SyncedBg else ConflictBg,
                                            contentColor = if (diff == 0) SyncedGreen else ConflictRed
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { ratio.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                    )
                                    Text(
                                        text = "${batch.opNumber} • مخطط ${batch.plannedBaskets} / منتج ${batch.producedBaskets} / تالف ${batch.damagedBaskets}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddProductionBatchDialog(
            products = products,
            onDismiss = { showAddDialog = false },
            onSave = { product, planned, produced, damaged, flour, sugar, oil, eggs, yeast, notes ->
                onAddBatch(product, planned, produced, damaged, flour, sugar, oil, eggs, yeast, notes)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddProductionBatchDialog(
    products: List<Product>,
    onDismiss: () -> Unit,
    onSave: (Product, Int, Int, Int, Double, Double, Double, Int, Double, String) -> Unit
) {
    var selectedProduct by remember { mutableStateOf(products.first()) }
    var planned by remember { mutableStateOf("20") }
    var produced by remember { mutableStateOf("20") }
    var damaged by remember { mutableStateOf("0") }
    var flour by remember { mutableStateOf("30") }
    var sugar by remember { mutableStateOf("14") }
    var oil by remember { mutableStateOf("6") }
    var eggs by remember { mutableStateOf("120") }
    var yeast by remember { mutableStateOf("1") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تسجيل دفعة إنتاج جديدة") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("اختر المنتج:", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    products.forEach { prod ->
                        FilterChip(
                            selected = selectedProduct.id == prod.id,
                            onClick = { selectedProduct = prod },
                            label = { Text(prod.name, maxLines = 1) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(planned, { planned = it.filter(Char::isDigit) }, label = { Text("المخطط (سلة)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(produced, { produced = it.filter(Char::isDigit) }, label = { Text("المنتج") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(damaged, { damaged = it.filter(Char::isDigit) }, label = { Text("التالف") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                }
                Text("المواد الخام المستهلكة:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(flour, { flour = it }, label = { Text("دقيق كغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(sugar, { sugar = it }, label = { Text("سكر كغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(oil, { oil = it }, label = { Text("زيت لتر") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(eggs, { eggs = it.filter(Char::isDigit) }, label = { Text("بيض") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(yeast, { yeast = it }, label = { Text("خميرة كغ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات / سبب التالف") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    selectedProduct,
                    planned.toIntOrNull() ?: 0,
                    produced.toIntOrNull() ?: 0,
                    damaged.toIntOrNull() ?: 0,
                    flour.toDoubleOrNull() ?: 0.0,
                    sugar.toDoubleOrNull() ?: 0.0,
                    oil.toDoubleOrNull() ?: 0.0,
                    eggs.toIntOrNull() ?: 0,
                    yeast.toDoubleOrNull() ?: 0.0,
                    notes
                )
            }) { Text("حفظ الدفعة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
