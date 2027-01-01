package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.AppUser
import com.example.data.model.AppScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DistributorsScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ProductionScreen
import com.example.ui.screens.ReportsSyncScreen
import com.example.ui.screens.RolesPermissionsScreen
import com.example.ui.screens.ShowroomScreen
import com.example.ui.screens.TreasuryScreen
import com.example.ui.screens.WarehouseScreen
import com.example.ui.screens.WorkersScreen
import com.example.ui.theme.AbuLaithErpTheme
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncPendingAmber
import com.example.ui.theme.SyncPendingBg
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen
import com.example.ui.viewmodel.ErpViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: ErpViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AbuLaithErpTheme {
                    AbuLaithAppRoot(viewModel = viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AbuLaithAppRoot(viewModel: ErpViewModel) {
    val isReady by viewModel.isReady.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val users by viewModel.users.collectAsStateWithLifecycle()
    val products by viewModel.products.collectAsStateWithLifecycle()
    val rawMaterials by viewModel.rawMaterials.collectAsStateWithLifecycle()
    val batches by viewModel.productionBatches.collectAsStateWithLifecycle()
    val movements by viewModel.stockMovements.collectAsStateWithLifecycle()
    val showroomTxs by viewModel.showroomTransactions.collectAsStateWithLifecycle()
    val distributors by viewModel.distributors.collectAsStateWithLifecycle()
    val distTxs by viewModel.distributorTransactions.collectAsStateWithLifecycle()
    val treasuryEntries by viewModel.treasuryEntries.collectAsStateWithLifecycle()
    val workers by viewModel.workers.collectAsStateWithLifecycle()
    val workerTxs by viewModel.workerTransactions.collectAsStateWithLifecycle()
    val conflicts by viewModel.syncConflicts.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val backups by viewModel.backups.collectAsStateWithLifecycle()
    val syncSummary by viewModel.syncSummary.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showMoreSheet by remember { mutableStateOf(false) }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearSnackbar()
        }
    }

    if (!isReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator()
                Text("جاري تهيئة قاعدة البيانات المحلية SQLite...")
            }
        }
        return
    }

    val user: AppUser? = currentUser
    if (user == null) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding)) {
                LoginScreen(
                    users = users,
                    errorMessage = authError,
                    onLogin = { u, p -> viewModel.login(u, p) },
                    onClearError = { viewModel.clearAuthError() }
                )
            }
        }
        return
    }

    val allowedScreens = viewModel.allowedScreens()
    val bottomBarScreens = if (allowedScreens.size <= 5) {
        allowedScreens
    } else {
        // Put GM's flagship screens up front
        val preferred = listOf(
            AppScreen.DASHBOARD,
            AppScreen.PRODUCTION,
            AppScreen.WAREHOUSE,
            AppScreen.USERS_ROLES
        ).filter { allowedScreens.contains(it) }
        preferred.ifEmpty { allowedScreens.take(4) }
    }
    val hasOverflow = allowedScreens.size > bottomBarScreens.size

    // Back handler on sub-screens returns to Dashboard
    BackHandler(enabled = currentScreen != AppScreen.DASHBOARD) {
        viewModel.navigateTo(AppScreen.DASHBOARD)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    title = {
                        Column {
                            Text(
                                text = if (currentScreen == AppScreen.DASHBOARD) "أبو ليث ERP" else currentScreen.titleAr,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${user.roleEnum.titleAr} • ${user.fullName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        // Sync status indicator pill
                        val (bg, fg, icon, label) = when {
                            syncSummary.conflictCount > 0 -> SyncPillStyle(ConflictBg, ConflictRed, Icons.Rounded.WarningAmber, "${syncSummary.conflictCount} تعارض")
                            syncSummary.pendingCount > 0 -> SyncPillStyle(SyncPendingBg, SyncPendingAmber, Icons.Rounded.CloudQueue, "${syncSummary.pendingCount}")
                            else -> SyncPillStyle(SyncedBg, SyncedGreen, Icons.Rounded.CloudDone, "متزامن")
                        }
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clickable(enabled = viewModel.canAccess(AppScreen.REPORTS_SYNC)) {
                                    viewModel.navigateTo(AppScreen.REPORTS_SYNC)
                                }
                                .testTag("topbar_sync_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(icon, contentDescription = "حالة المزامنة", tint = fg, modifier = Modifier.size(16.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = fg)
                            }
                        }
                        IconButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "تبديل المستخدم / خروج"
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        bottomBarScreens.forEach { screen ->
                            NavigationBarItem(
                                selected = currentScreen == screen,
                                onClick = { viewModel.navigateTo(screen) },
                                icon = { Icon(screenIcon(screen), contentDescription = screen.titleAr) },
                                label = { Text(screen.titleAr, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_${screen.route}")
                            )
                        }
                        if (hasOverflow) {
                            NavigationBarItem(
                                selected = !bottomBarScreens.contains(currentScreen),
                                onClick = { showMoreSheet = true },
                                icon = { Icon(Icons.Rounded.Menu, contentDescription = "المزيد") },
                                label = { Text("الأقسام", maxLines = 1) },
                                modifier = Modifier.testTag("nav_more")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        allowedScreens.forEach { screen ->
                            NavigationRailItem(
                                selected = currentScreen == screen,
                                onClick = { viewModel.navigateTo(screen) },
                                icon = { Icon(screenIcon(screen), contentDescription = screen.titleAr) },
                                label = { Text(screen.titleAr, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentScreen) {
                        AppScreen.DASHBOARD -> DashboardScreen(
                            user = user,
                            products = products,
                            rawMaterials = rawMaterials,
                            batches = batches,
                            showroomTxs = showroomTxs,
                            distributors = distributors,
                            treasuryEntries = treasuryEntries,
                            workers = workers,
                            auditLogs = auditLogs,
                            syncSummary = syncSummary,
                            allowedScreens = allowedScreens,
                            onNavigate = { viewModel.navigateTo(it) }
                        )

                        AppScreen.PRODUCTION -> ProductionScreen(
                            user = user,
                            products = products,
                            rawMaterials = rawMaterials,
                            batches = batches,
                            onAddBatch = viewModel::addProductionBatch
                        )

                        AppScreen.WAREHOUSE -> WarehouseScreen(
                            user = user,
                            products = products,
                            rawMaterials = rawMaterials,
                            movements = movements,
                            distributors = distributors,
                            onAddProduct = viewModel::addProduct,
                            onAddRawMaterial = viewModel::addRawMaterial,
                            onTransfer = viewModel::transferFinishedGoods,
                            onStocktakeRaw = viewModel::stocktakeRaw
                        )

                        AppScreen.SHOWROOM -> ShowroomScreen(
                            user = user,
                            products = products,
                            transactions = showroomTxs,
                            onAddTransaction = viewModel::addShowroomTx
                        )

                        AppScreen.DISTRIBUTORS -> DistributorsScreen(
                            user = user,
                            distributors = distributors,
                            products = products,
                            transactions = distTxs,
                            onAddDistributor = viewModel::addDistributor,
                            onAddTx = viewModel::addDistributorTx
                        )

                        AppScreen.TREASURY -> TreasuryScreen(
                            user = user,
                            entries = treasuryEntries,
                            onAddEntry = viewModel::addTreasuryEntry,
                            onApproveEntry = viewModel::approveTreasuryEntry
                        )

                        AppScreen.WORKERS -> WorkersScreen(
                            user = user,
                            workers = workers,
                            transactions = workerTxs,
                            onAddWorker = viewModel::addWorker,
                            onAddTx = viewModel::addWorkerTx
                        )

                        AppScreen.USERS_ROLES -> RolesPermissionsScreen(
                            currentUser = user,
                            users = users,
                            auditLogs = auditLogs,
                            onCreateUser = viewModel::createUser,
                            onUpdateUser = viewModel::updateUserPermissions,
                            onToggleActive = viewModel::toggleUserActive
                        )

                        AppScreen.REPORTS_SYNC -> ReportsSyncScreen(
                            user = user,
                            syncSummary = syncSummary,
                            conflicts = conflicts,
                            backups = backups,
                            auditLogs = auditLogs,
                            products = products,
                            batches = batches,
                            showroomTxs = showroomTxs,
                            treasuryEntries = treasuryEntries,
                            distributors = distributors,
                            onRunSync = viewModel::runSync,
                            onResolveConflict = viewModel::resolveConflict,
                            onCreateBackup = viewModel::createBackup
                        )
                    }
                }
            }
        }
    }

    if (showMoreSheet) {
        ModalBottomSheet(onDismissRequest = { showMoreSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "جميع الأقسام المصرح لك بها",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                allowedScreens.forEach { screen ->
                    val selected = currentScreen == screen
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoreSheet = false
                                viewModel.navigateTo(screen)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(MaterialTheme.colorScheme.surface, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(screenIcon(screen), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                            Text(screen.titleAr, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun screenIcon(screen: AppScreen): ImageVector = when (screen) {
    AppScreen.DASHBOARD -> Icons.Rounded.Dashboard
    AppScreen.PRODUCTION -> Icons.Rounded.BakeryDining
    AppScreen.WAREHOUSE -> Icons.Rounded.Inventory2
    AppScreen.SHOWROOM -> Icons.Rounded.Storefront
    AppScreen.DISTRIBUTORS -> Icons.Rounded.LocalShipping
    AppScreen.TREASURY -> Icons.Rounded.AccountBalanceWallet
    AppScreen.WORKERS -> Icons.Rounded.Groups
    AppScreen.USERS_ROLES -> Icons.Rounded.AdminPanelSettings
    AppScreen.REPORTS_SYNC -> Icons.Rounded.CloudSync
}

private data class SyncPillStyle(
    val bg: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val icon: ImageVector,
    val label: String
)
