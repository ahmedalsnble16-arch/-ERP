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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.AppUser
import com.example.data.db.Distributor
import com.example.data.db.Product
import com.example.data.db.RawMaterial
import com.example.data.db.StockMovement
import com.example.data.model.ModulePermission
import com.example.data.model.formatMoney
import com.example.ui.components.AuditMetaBar
import com.example.ui.components.InfoPill
import com.example.ui.components.ProductThumbnail
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen

@Composable
fun WarehouseScreen(
    user: AppUser,
    products: List<Product>,
    rawMaterials: List<RawMaterial>,
    movements: List<StockMovement>,
    distributors: List<Distributor>,
    onAddProduct: (String, String, Int, Double, Double, Double, Int, String, String, Int) -> Unit,
    onAddRawMaterial: (String, String, Double, Double, Double, String) -> Unit,
    onTransfer: (Product, Int, Boolean, String, String) -> Unit,
    onStocktakeRaw: (RawMaterial, Double, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddProduct by remember { mutableStateOf(false) }
    var showAddRaw by remember { mutableStateOf(false) }
    var transferTarget by remember { mutableStateOf<Product?>(null) }
    var stocktakeTarget by remember { mutableStateOf<RawMaterial?>(null) }

    val canCreate = user.hasPermission(ModulePermission.WH_CREATE)
    val canEdit = user.hasPermission(ModulePermission.WH_EDIT)

    Scaffold(
        floatingActionButton = {
            if (canCreate && selectedTab != 2) {
                FloatingActionButton(
                    onClick = { if (selectedTab == 0) showAddProduct = true else showAddRaw = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("warehouse_add_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = if (selectedTab == 0) "إضافة منتج" else "إضافة مادة خام")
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
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("مخزن الإنتاج", maxLines = 1) })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("المواد الخام", maxLines = 1) })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("الحركات والجرد", maxLines = 1) })
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            SectionHeader(
                                title = "مخزن الإنتاج (المنتجات الجاهزة فقط)",
                                subtitle = "يعرض جميع بيانات المنتج: السلة، التكلفة، الجملة، التجزئة، الباركود والحد الأدنى"
                            )
                        }
                        items(products, key = { it.id }) { prod ->
                            val lowStock = prod.stockBaskets <= prod.minThreshold
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (lowStock) ConflictRed.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                                        ProductThumbnail(
                                            imageKey = prod.imageKey,
                                            contentDescription = prod.name,
                                            modifier = Modifier.size(74.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = prod.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                InfoPill(
                                                    text = if (prod.isActive) prod.category else "متوقف",
                                                    containerColor = if (prod.isActive) MaterialTheme.colorScheme.primaryContainer else ConflictBg,
                                                    contentColor = if (prod.isActive) MaterialTheme.colorScheme.primary else ConflictRed
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(prod.barcode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("• ${prod.piecesPerBasket} قطعة/سلة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                InfoPill(
                                                    text = "مخزن: ${prod.stockBaskets} سلة",
                                                    containerColor = if (lowStock) ConflictBg else SyncedBg,
                                                    contentColor = if (lowStock) ConflictRed else SyncedGreen
                                                )
                                                InfoPill(
                                                    text = "معرض: ${prod.showroomBaskets}",
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            }
                                        }
                                    }

                                    // Pricing Grid
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        PriceMiniCell("تكلفة السلة", formatMoney(prod.basketCost))
                                        PriceMiniCell("تكلفة القطعة", formatMoney(prod.pieceCost))
                                        PriceMiniCell("الجملة", formatMoney(prod.wholesalePrice))
                                        PriceMiniCell("التجزئة", formatMoney(prod.retailPrice))
                                    }

                                    Text(
                                        text = "الحد الأدنى: ${prod.minThreshold} سلة" + if (lowStock) "  •  تنبيه نقص مخزون!" else "  •  الحالة: متوفر",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (lowStock) ConflictRed else MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    AuditMetaBar(
                                        opNumber = prod.opNumber,
                                        opDate = prod.opDate,
                                        opTime = prod.opTime,
                                        userName = prod.userName,
                                        deviceName = prod.deviceName,
                                        syncStatus = prod.syncStatus
                                    )

                                    if (canEdit) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { transferTarget = prod },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("تحويل للمعرض / الموزعين")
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
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SectionHeader(
                                title = "مخزن المواد الخام",
                                subtitle = "دقيق، سكر، زيت، بيض، خميرة، كاكاو، حليب، زبدة"
                            )
                        }
                        items(rawMaterials, key = { it.id }) { mat ->
                            val low = mat.quantity <= mat.minThreshold
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, if (low) ConflictRed.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant)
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
                                        Column {
                                            Text(mat.name, style = MaterialTheme.typography.titleSmall)
                                            Text("المورد: ${mat.supplierName}  •  التكلفة: ${formatMoney(mat.unitCost)}/${mat.unit}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        InfoPill(
                                            text = "${mat.quantity} ${mat.unit}",
                                            containerColor = if (low) ConflictBg else SyncedBg,
                                            contentColor = if (low) ConflictRed else SyncedGreen
                                        )
                                    }
                                    AuditMetaBar(
                                        opNumber = mat.opNumber,
                                        opDate = mat.opDate,
                                        opTime = mat.opTime,
                                        userName = mat.userName,
                                        deviceName = mat.deviceName,
                                        syncStatus = mat.syncStatus
                                    )
                                    if (canEdit) {
                                        OutlinedButton(
                                            onClick = { stocktakeTarget = mat },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("تسجيل جرد فعلي")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            SectionHeader(
                                title = "سجل التحويلات والجرد",
                                subtitle = "جميع حركات المخزنين (المواد الخام ومخزن الإنتاج)"
                            )
                        }
                        items(movements, key = { it.id }) { mov ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${mov.movementType}: ${mov.itemName}", style = MaterialTheme.typography.titleSmall)
                                        InfoPill("${mov.quantity} ${mov.unit}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                    }
                                    Text("الوجهة: ${mov.destination}  •  ${mov.notes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    AuditMetaBar(mov.opNumber, mov.opDate, mov.opTime, mov.userName, mov.deviceName, mov.syncStatus)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddProduct) {
        AddProductDialog(
            onDismiss = { showAddProduct = false },
            onSave = { name, cat, pcs, cost, whs, ret, minT, bc, imgKey, initStock ->
                onAddProduct(name, cat, pcs, cost, whs, ret, minT, bc, imgKey, initStock)
                showAddProduct = false
            }
        )
    }

    if (showAddRaw) {
        AddRawMaterialDialog(
            onDismiss = { showAddRaw = false },
            onSave = { name, unit, qty, minT, cost, supplier ->
                onAddRawMaterial(name, unit, qty, minT, cost, supplier)
                showAddRaw = false
            }
        )
    }

    transferTarget?.let { prod ->
        TransferDialog(
            product = prod,
            distributors = distributors,
            onDismiss = { transferTarget = null },
            onConfirm = { baskets, toShowroom, dest, notes ->
                onTransfer(prod, baskets, toShowroom, dest, notes)
                transferTarget = null
            }
        )
    }

    stocktakeTarget?.let { mat ->
        StocktakeDialog(
            material = mat,
            onDismiss = { stocktakeTarget = null },
            onConfirm = { actual, notes ->
                onStocktakeRaw(mat, actual, notes)
                stocktakeTarget = null
            }
        )
    }
}

@Composable
private fun PriceMiniCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun TransferDialog(
    product: Product,
    distributors: List<Distributor>,
    onDismiss: () -> Unit,
    onConfirm: (Int, Boolean, String, String) -> Unit
) {
    var toShowroom by remember { mutableStateOf(true) }
    var selectedDist by remember { mutableStateOf(distributors.firstOrNull()) }
    var baskets by remember { mutableStateOf("5") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تحويل: ${product.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الرصيد المتاح في مخزن الإنتاج: ${product.stockBaskets} سلة", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = toShowroom,
                        onClick = { toShowroom = true },
                        leadingIcon = { Icon(Icons.Rounded.Storefront, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("للمعرض") }
                    )
                    FilterChip(
                        selected = !toShowroom,
                        onClick = { toShowroom = false },
                        leadingIcon = { Icon(Icons.Rounded.LocalShipping, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("لموزع") }
                    )
                }
                if (!toShowroom && distributors.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        distributors.forEach { d ->
                            FilterChip(selected = selectedDist?.id == d.id, onClick = { selectedDist = d }, label = { Text(d.name) })
                        }
                    }
                }
                OutlinedTextField(baskets, { baskets = it.filter(Char::isDigit) }, label = { Text("عدد السلات") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val dest = if (toShowroom) "معرض البيع الرئيسي" else (selectedDist?.let { "${it.vehicleNumber} - ${it.name}" } ?: "الموزعين")
                onConfirm(baskets.toIntOrNull() ?: 0, toShowroom, dest, notes)
            }) { Text("تأكيد التحويل") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun StocktakeDialog(
    material: RawMaterial,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var actual by remember { mutableStateOf(material.quantity.toString()) }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("جرد فعلي: ${material.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("الرصيد الدفتري الحالي: ${material.quantity} ${material.unit}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(actual, { actual = it }, label = { Text("الكمية الفعلية (${material.unit})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("سبب الفرق / ملاحظات") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onConfirm(actual.toDoubleOrNull() ?: material.quantity, notes) }) { Text("حفظ الجرد") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AddProductDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Double, Double, Double, Int, String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("كيك") }
    var pcs by remember { mutableStateOf("24") }
    var cost by remember { mutableStateOf("16") }
    var whs by remember { mutableStateOf("24") }
    var ret by remember { mutableStateOf("30") }
    var minT by remember { mutableStateOf("10") }
    var bc by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة منتج جاهز جديد") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم المنتج") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("كيك", "نواشف", "معجنات").forEach { c ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(pcs, { pcs = it.filter(Char::isDigit) }, label = { Text("قطع/سلة") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(stock, { stock = it.filter(Char::isDigit) }, label = { Text("الرصيد") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cost, { cost = it }, label = { Text("تكلفة السلة") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(whs, { whs = it }, label = { Text("سعر الجملة") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ret, { ret = it }, label = { Text("التجزئة") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(minT, { minT = it.filter(Char::isDigit) }, label = { Text("الحد الأدنى") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(bc, { bc = it }, label = { Text("الباركود (اختياري)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                val img = when (category) {
                    "نواشف" -> "nawashef"
                    "معجنات" -> "pastries"
                    else -> "cake"
                }
                onSave(name, category, pcs.toIntOrNull() ?: 24, cost.toDoubleOrNull() ?: 0.0, whs.toDoubleOrNull() ?: 0.0, ret.toDoubleOrNull() ?: 0.0, minT.toIntOrNull() ?: 10, bc, img, stock.toIntOrNull() ?: 0)
            }) { Text("إضافة المنتج") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}

@Composable
private fun AddRawMaterialDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, Double, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("كغ") }
    var qty by remember { mutableStateOf("50") }
    var minT by remember { mutableStateOf("20") }
    var cost by remember { mutableStateOf("2.0") }
    var supplier by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة / توريد مادة خام") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("اسم المادة الخام") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(qty, { qty = it }, label = { Text("الكمية") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(unit, { unit = it }, label = { Text("الوحدة") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cost, { cost = it }, label = { Text("تكلفة الوحدة") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(minT, { minT = it }, label = { Text("الحد الأدنى") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(supplier, { supplier = it }, label = { Text("اسم المورد") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank(), onClick = {
                onSave(name, unit, qty.toDoubleOrNull() ?: 0.0, minT.toDoubleOrNull() ?: 0.0, cost.toDoubleOrNull() ?: 0.0, supplier.ifBlank { "مورد محلي" })
            }) { Text("حفظ المادة") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
