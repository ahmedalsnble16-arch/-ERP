package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.AppUser
import com.example.data.db.AuditLogEntry
import com.example.data.db.Distributor
import com.example.data.db.Product
import com.example.data.db.ProductionBatch
import com.example.data.db.RawMaterial
import com.example.data.db.ShowroomTransaction
import com.example.data.db.TreasuryEntry
import com.example.data.db.Worker
import com.example.data.model.AppScreen
import com.example.data.model.ErpDepartment
import com.example.data.model.ShowroomOpType
import com.example.data.model.TreasuryVoucherType
import com.example.data.model.formatMoney
import com.example.ui.components.InfoPill
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStatusBadge
import com.example.ui.theme.BrandEspressoHero
import com.example.ui.theme.BrandGoldAccent
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncPendingAmber
import com.example.ui.theme.SyncPendingBg
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen
import com.example.ui.viewmodel.SyncSummary

@Composable
fun DashboardScreen(
    user: AppUser,
    products: List<Product>,
    rawMaterials: List<RawMaterial>,
    batches: List<ProductionBatch>,
    showroomTxs: List<ShowroomTransaction>,
    distributors: List<Distributor>,
    treasuryEntries: List<TreasuryEntry>,
    workers: List<Worker>,
    auditLogs: List<AuditLogEntry>,
    syncSummary: SyncSummary,
    allowedScreens: List<AppScreen>,
    onNavigate: (AppScreen) -> Unit
) {
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_bakery_hero) else null

    val producedTotal = batches.sumOf { it.producedBaskets }
    val damagedTotal = batches.sumOf { it.damagedBaskets }
    val finishedBaskets = products.sumOf { it.stockBaskets }
    val lowRawCount = rawMaterials.count { it.quantity <= it.minThreshold }
    val showroomSales = showroomTxs.filter { it.type == ShowroomOpType.SALE.name }.sumOf { it.amount }
    val treasuryReceipts = treasuryEntries.filter { it.type == TreasuryVoucherType.RECEIPT.name }.sumOf { it.amount }
    val treasuryPayments = treasuryEntries.filter { it.type == TreasuryVoucherType.PAYMENT.name }.sumOf { it.amount }
    val treasuryBalance = treasuryReceipts - treasuryPayments
    val distDebt = distributors.sumOf { it.balanceDue }
    val totalAdvances = workers.sumOf { it.currentAdvance }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = BrandEspressoHero),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_bakery_hero,
                        contentDescription = "معمل أبو ليث",
                        placeholder = heroPreview,
                        error = heroPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        BrandEspressoHero.copy(alpha = 0.92f),
                                        BrandEspressoHero.copy(alpha = 0.62f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InfoPill(
                                text = user.roleEnum.titleAr,
                                containerColor = BrandGoldAccent.copy(alpha = 0.25f),
                                contentColor = BrandGoldAccent,
                                icon = Icons.Rounded.Security
                            )
                            Text(
                                text = "${user.permissions.size} صلاحية مفعّلة",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "مرحباً، ${user.fullName}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = user.roleEnum.descriptionAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // GM Sync & Conflict Alert Banner
        if (user.isGeneralManager && (syncSummary.pendingCount > 0 || syncSummary.conflictCount > 0)) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigate(AppScreen.REPORTS_SYNC) }
                        .testTag("dashboard_sync_alert_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = if (syncSummary.conflictCount > 0) ConflictBg else SyncPendingBg
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (syncSummary.conflictCount > 0) ConflictRed.copy(alpha = 0.4f)
                        else SyncPendingAmber.copy(alpha = 0.4f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (syncSummary.conflictCount > 0) Icons.Rounded.WarningAmber else Icons.Rounded.CloudSync,
                            contentDescription = null,
                            tint = if (syncSummary.conflictCount > 0) ConflictRed else SyncPendingAmber,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (syncSummary.conflictCount > 0)
                                    "توجد ${syncSummary.conflictCount} تعارضات مزامنة تحتاج قرار المدير العام"
                                else
                                    "توجد ${syncSummary.pendingCount} عملية بانتظار المزامنة",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (syncSummary.conflictCount > 0) ConflictRed else SyncPendingAmber
                            )
                            Text(
                                text = "متزامن: ${syncSummary.syncedCount}  •  معلّق: ${syncSummary.pendingCount}  •  اضغط للمراجعة والمزامنة",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "فتح المزامنة",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Strict Permission-Scoped KPIs
        item {
            SectionHeader(
                title = "ملخص المؤشرات المصرح لك بها",
                subtitle = "تُعرض الأرقام فقط حسب الصلاحيات الممنوحة لدورك"
            )
        }

        item {
            val kpiList = buildList<@Composable (Modifier) -> Unit> {
                if (user.hasDepartmentView(ErpDepartment.PRODUCTION)) {
                    add { m ->
                        KpiMetricCard(
                            title = "إنتاج اليوم",
                            value = "$producedTotal سلة",
                            subtitle = "التالف: $damagedTotal سلة",
                            icon = Icons.Rounded.BakeryDining,
                            tint = MaterialTheme.colorScheme.primary,
                            containerBg = MaterialTheme.colorScheme.primaryContainer,
                            modifier = m
                        )
                    }
                }
                if (user.hasDepartmentView(ErpDepartment.WAREHOUSE)) {
                    add { m ->
                        KpiMetricCard(
                            title = "مخزن الإنتاج",
                            value = "$finishedBaskets سلة",
                            subtitle = "خام دون الحد: $lowRawCount",
                            icon = Icons.Rounded.Inventory2,
                            tint = MaterialTheme.colorScheme.secondary,
                            containerBg = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = m
                        )
                    }
                }
                if (user.hasDepartmentView(ErpDepartment.SHOWROOM)) {
                    add { m ->
                        KpiMetricCard(
                            title = "مبيعات المعرض",
                            value = formatMoney(showroomSales),
                            subtitle = "${showroomTxs.size} حركة مسجّلة",
                            icon = Icons.Rounded.Storefront,
                            tint = SyncedGreen,
                            containerBg = SyncedBg,
                            modifier = m
                        )
                    }
                }
                if (user.hasDepartmentView(ErpDepartment.ACCOUNTING)) {
                    add { m ->
                        KpiMetricCard(
                            title = "رصيد الخزنة",
                            value = formatMoney(treasuryBalance),
                            subtitle = "قبض: ${formatMoney(treasuryReceipts)}",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            tint = SyncedGreen,
                            containerBg = SyncedBg,
                            modifier = m
                        )
                    }
                }
                if (user.hasDepartmentView(ErpDepartment.DISTRIBUTORS)) {
                    add { m ->
                        KpiMetricCard(
                            title = "ذمم الموزعين",
                            value = formatMoney(distDebt),
                            subtitle = "${distributors.size} موزعين نشطين",
                            icon = Icons.Rounded.LocalShipping,
                            tint = MaterialTheme.colorScheme.primary,
                            containerBg = MaterialTheme.colorScheme.primaryContainer,
                            modifier = m
                        )
                    }
                }
                if (user.hasDepartmentView(ErpDepartment.WORKERS)) {
                    add { m ->
                        KpiMetricCard(
                            title = "سلف العمال",
                            value = formatMoney(totalAdvances),
                            subtitle = "${workers.size} عمال مسجّلين",
                            icon = Icons.Rounded.Groups,
                            tint = SyncPendingAmber,
                            containerBg = SyncPendingBg,
                            modifier = m
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                kpiList.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { card ->
                            card(Modifier.weight(1f))
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Business Cycle Pipeline Ribbon
        item {
            SectionHeader(title = "دورة العمل داخل المعمل")
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val steps = listOf("مواد خام", "إنتاج", "مخزن الإنتاج", "المعرض / الموزعون", "البيع والتحصيل", "الخزنة", "التقارير")
                steps.forEachIndexed { idx, step ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = step,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    if (idx != steps.lastIndex) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Quick Module Access (ONLY authorized modules!)
        item {
            SectionHeader(
                title = "الأقسام المتاحة لصلاحياتك",
                subtitle = "الأقسام غير المصرح بها مخفية تلقائياً"
            )
            Spacer(modifier = Modifier.height(8.dp))
            val quickScreens = allowedScreens.filter { it != AppScreen.DASHBOARD }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickScreens.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { screen ->
                            QuickModuleTile(
                                screen = screen,
                                onClick = { onNavigate(screen) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Recent Audit Trail (GM or own summary)
        item {
            SectionHeader(
                title = "آخر العمليات المسجّلة",
                trailing = {
                    if (user.isGeneralManager) {
                        TextButton(onClick = { onNavigate(AppScreen.REPORTS_SYNC) }) {
                            Text("السجل الكامل")
                        }
                    }
                }
            )
        }

        val visibleLogs = if (user.isGeneralManager) auditLogs.take(5)
        else auditLogs.filter { it.userName == user.fullName }.take(4)

        items(visibleLogs) { log ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = log.operationType,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        SyncStatusBadge(statusName = log.syncStatus)
                    }
                    Text(
                        text = log.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${log.opNumber}  •  ${log.opDate} ${log.opTime}  •  ${log.userName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun QuickModuleTile(
    screen: AppScreen,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, desc, tint, bg) = when (screen) {
        AppScreen.PRODUCTION -> Quad(Icons.Rounded.BakeryDining, "الدفعات، التالف، المقارنة", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        AppScreen.WAREHOUSE -> Quad(Icons.Rounded.Inventory2, "المواد الخام والمنتجات", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
        AppScreen.SHOWROOM -> Quad(Icons.Rounded.Storefront, "المبيعات والمرتجعات", SyncedGreen, SyncedBg)
        AppScreen.DISTRIBUTORS -> Quad(Icons.Rounded.LocalShipping, "تحميل السيارات والتحصيل", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
        AppScreen.TREASURY -> Quad(Icons.Rounded.AccountBalanceWallet, "القبض والصرف واليومية", SyncedGreen, SyncedBg)
        AppScreen.WORKERS -> Quad(Icons.Rounded.Groups, "السلف والبرانيات والرواتب", SyncPendingAmber, SyncPendingBg)
        AppScreen.USERS_ROLES -> Quad(Icons.Rounded.AdminPanelSettings, "إضافة مستخدمين وصلاحيات", ConflictRed, ConflictBg)
        AppScreen.REPORTS_SYNC -> Quad(Icons.Rounded.CloudSync, "المزامنة، التعارض، النسخ", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer)
        AppScreen.DASHBOARD -> Quad(Icons.Rounded.Security, "", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
    }

    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("quick_tile_${screen.route}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(bg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = screen.titleAr, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(
                text = screen.titleAr,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
