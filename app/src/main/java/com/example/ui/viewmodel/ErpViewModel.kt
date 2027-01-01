package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AbuLaithDatabase
import com.example.data.db.AppUser
import com.example.data.db.AuditLogEntry
import com.example.data.db.BackupRecord
import com.example.data.db.Distributor
import com.example.data.db.DistributorTransaction
import com.example.data.db.Product
import com.example.data.db.ProductionBatch
import com.example.data.db.RawMaterial
import com.example.data.db.ShowroomTransaction
import com.example.data.db.StockMovement
import com.example.data.db.SyncConflict
import com.example.data.db.TreasuryEntry
import com.example.data.db.Worker
import com.example.data.db.WorkerTransaction
import com.example.data.model.AppScreen
import com.example.data.model.DistributorOpType
import com.example.data.model.ErpDepartment
import com.example.data.model.ModulePermission
import com.example.data.model.ShowroomOpType
import com.example.data.model.SyncStatus
import com.example.data.model.TreasuryVoucherType
import com.example.data.model.UserRole
import com.example.data.model.WorkerOpType
import com.example.data.repository.AuthResult
import com.example.data.repository.ErpRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SyncSummary(
    val pendingCount: Int = 0,
    val syncedCount: Int = 0,
    val conflictCount: Int = 0
)

class ErpViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AbuLaithDatabase.getInstance(application)
    private val repo = ErpRepository(application, db)

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _currentUser = MutableStateFlow<AppUser?>(null)
    val currentUser: StateFlow<AppUser?> = _currentUser.asStateFlow()

    private val _currentScreen = MutableStateFlow(AppScreen.DASHBOARD)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val users: StateFlow<List<AppUser>> = repo.users.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val products: StateFlow<List<Product>> = repo.products.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val rawMaterials: StateFlow<List<RawMaterial>> = repo.rawMaterials.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val productionBatches: StateFlow<List<ProductionBatch>> = repo.productionBatches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val stockMovements: StateFlow<List<StockMovement>> = repo.stockMovements.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val showroomTransactions: StateFlow<List<ShowroomTransaction>> = repo.showroomTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val distributors: StateFlow<List<Distributor>> = repo.distributors.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val distributorTransactions: StateFlow<List<DistributorTransaction>> = repo.distributorTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val treasuryEntries: StateFlow<List<TreasuryEntry>> = repo.treasuryEntries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workers: StateFlow<List<Worker>> = repo.workers.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val workerTransactions: StateFlow<List<WorkerTransaction>> = repo.workerTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val syncConflicts: StateFlow<List<SyncConflict>> = repo.syncConflicts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val auditLogs: StateFlow<List<AuditLogEntry>> = repo.auditLogs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val backups: StateFlow<List<BackupRecord>> = repo.backups.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val syncSummary: StateFlow<SyncSummary> = combine(
        products,
        rawMaterials,
        productionBatches,
        showroomTransactions,
        combine(distributorTransactions, treasuryEntries, workerTransactions, syncConflicts, users) { d, t, w, c, u ->
            listOf(
                d.map { it.syncStatus },
                t.map { it.syncStatus },
                w.map { it.syncStatus },
                u.map { it.syncStatus }
            ).flatten() to c.count { !it.isResolved }
        }
    ) { prods, raws, bats, show, pair ->
        val allStatuses = buildList {
            addAll(prods.map { it.syncStatus })
            addAll(raws.map { it.syncStatus })
            addAll(bats.map { it.syncStatus })
            addAll(show.map { it.syncStatus })
            addAll(pair.first)
        }
        SyncSummary(
            pendingCount = allStatuses.count { it == SyncStatus.PENDING.name },
            syncedCount = allStatuses.count { it == SyncStatus.SYNCED.name },
            conflictCount = pair.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SyncSummary())

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            // Keep login gate ready so user experiences authentic RBAC sign-in!
            _isReady.value = true
        }
        // Keep active session synced when GM edits own or other users
        viewModelScope.launch {
            users.collect { list ->
                val active = _currentUser.value ?: return@collect
                val updated = list.firstOrNull { it.id == active.id }
                if (updated != null && updated != active) {
                    if (!updated.isActive) {
                        _currentUser.value = null
                        _authError.value = "تم تعطيل هذا الحساب."
                    } else {
                        _currentUser.value = updated
                    }
                }
            }
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearAuthError() {
        _authError.value = null
    }

    private fun showMsg(msg: String) {
        _snackbarMessage.value = msg
    }

    // ─── Auth ───
    fun login(username: String, pin: String) {
        viewModelScope.launch {
            _authError.value = null
            when (val res = repo.authenticate(username, pin)) {
                is AuthResult.Success -> {
                    _currentUser.value = res.user
                    _currentScreen.value = AppScreen.DASHBOARD
                    showMsg("أهلاً بك، ${res.user.fullName}")
                }
                is AuthResult.Error -> {
                    _authError.value = res.messageAr
                }
            }
        }
    }

    fun logout() {
        _currentUser.value = null
        _currentScreen.value = AppScreen.DASHBOARD
        _authError.value = null
    }

    // ─── RBAC Navigation Guard ───
    fun canAccess(screen: AppScreen): Boolean {
        val user = _currentUser.value ?: return false
        return when (screen) {
            AppScreen.DASHBOARD -> true
            AppScreen.PRODUCTION -> user.hasDepartmentView(ErpDepartment.PRODUCTION)
            AppScreen.WAREHOUSE -> user.hasDepartmentView(ErpDepartment.WAREHOUSE)
            AppScreen.SHOWROOM -> user.hasDepartmentView(ErpDepartment.SHOWROOM)
            AppScreen.DISTRIBUTORS -> user.hasDepartmentView(ErpDepartment.DISTRIBUTORS)
            AppScreen.TREASURY -> user.hasDepartmentView(ErpDepartment.ACCOUNTING)
            AppScreen.WORKERS -> user.hasDepartmentView(ErpDepartment.WORKERS)
            AppScreen.USERS_ROLES -> user.isGeneralManager
            AppScreen.REPORTS_SYNC -> user.isGeneralManager || user.hasPermission(ModulePermission.ACC_APPROVE)
        }
    }

    fun allowedScreens(): List<AppScreen> = AppScreen.entries.filter { canAccess(it) }

    fun navigateTo(screen: AppScreen) {
        if (canAccess(screen)) {
            _currentScreen.value = screen
        } else {
            showMsg("ليس لديك صلاحية للوصول إلى قسم ${screen.titleAr}")
        }
    }

    private fun requirePermission(permission: ModulePermission, action: suspend (AppUser) -> Unit) {
        val user = _currentUser.value ?: return
        if (!user.hasPermission(permission)) {
            showMsg("غير مصرح: تحتاج صلاحية «${permission.labelAr}»")
            return
        }
        viewModelScope.launch {
            action(user)
        }
    }

    // ─── Roles & Permissions CRUD (GM Only) ───
    fun createUser(
        fullName: String,
        username: String,
        pin: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val res = repo.createUser(actor, fullName, username, pin, role, permissions, isActive)
            res.fold(
                onSuccess = {
                    val msg = "تم إضافة المستخدم ${it.fullName} بنجاح وحفظ رمز الدخول مشفّراً."
                    showMsg(msg)
                    onResult(true, msg)
                },
                onFailure = {
                    val msg = it.message ?: "تعذّر إنشاء المستخدم."
                    onResult(false, msg)
                }
            )
        }
    }

    fun updateUserPermissions(
        target: AppUser,
        fullName: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean,
        newPin: String?,
        onResult: (Boolean, String) -> Unit
    ) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            val res = repo.updateUserPermissions(actor, target, fullName, role, permissions, isActive, newPin)
            res.fold(
                onSuccess = {
                    val msg = "تم تحديث صلاحيات ${it.fullName} وتسجيل العملية في سجل الأمان."
                    showMsg(msg)
                    onResult(true, msg)
                },
                onFailure = {
                    onResult(false, it.message ?: "تعذّر تحديث الصلاحيات.")
                }
            )
        }
    }

    fun toggleUserActive(target: AppUser) {
        val actor = _currentUser.value ?: return
        viewModelScope.launch {
            repo.toggleUserActive(actor, target).fold(
                onSuccess = {
                    showMsg(if (target.isActive) "تم تعطيل حساب ${target.fullName}" else "تم تفعيل حساب ${target.fullName}")
                },
                onFailure = {
                    showMsg(it.message ?: "تعذّر تغيير حالة الحساب.")
                }
            )
        }
    }

    // ─── Production Actions ───
    fun addProductionBatch(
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
    ) = requirePermission(ModulePermission.PROD_CREATE) { actor ->
        repo.recordProductionBatch(actor, product, planned, produced, damaged, flourKg, sugarKg, oilL, eggs, yeastKg, notes)
        showMsg("تم تسجيل دفعة الإنتاج وإضافة $produced سلة لمخزن الإنتاج")
    }

    // ─── Warehouse Actions ───
    fun addProduct(
        name: String,
        category: String,
        piecesPerBasket: Int,
        basketCost: Double,
        wholesalePrice: Double,
        retailPrice: Double,
        minThreshold: Int,
        barcode: String,
        imageKey: String,
        initialStock: Int
    ) = requirePermission(ModulePermission.WH_CREATE) { actor ->
        repo.addProduct(actor, name, category, piecesPerBasket, basketCost, wholesalePrice, retailPrice, minThreshold, barcode, imageKey, initialStock)
        showMsg("تم إضافة المنتج «$name» إلى مخزن الإنتاج")
    }

    fun addRawMaterial(
        name: String,
        unit: String,
        quantity: Double,
        minThreshold: Double,
        unitCost: Double,
        supplierName: String
    ) = requirePermission(ModulePermission.WH_CREATE) { actor ->
        repo.addRawMaterial(actor, name, unit, quantity, minThreshold, unitCost, supplierName)
        showMsg("تم توريد «$name» إلى مخزن المواد الخام")
    }

    fun transferFinishedGoods(
        product: Product,
        baskets: Int,
        toShowroom: Boolean,
        destination: String,
        notes: String
    ) = requirePermission(ModulePermission.WH_EDIT) { actor ->
        if (baskets > product.stockBaskets) {
            showMsg("الرصيد المتاح في مخزن الإنتاج غير كافٍ (${product.stockBaskets} سلة)")
            return@requirePermission
        }
        repo.transferFinishedGoods(actor, product, baskets, toShowroom, destination, notes)
        showMsg("تم تحويل $baskets سلة من ${product.name} إلى $destination")
    }

    fun stocktakeRaw(material: RawMaterial, actualQty: Double, notes: String) =
        requirePermission(ModulePermission.WH_EDIT) { actor ->
            repo.recordStocktakeRaw(actor, material, actualQty, notes)
            showMsg("تم تحديث جرد ${material.name} وحفظ الفرق في سجل الحركات")
        }

    // ─── Showroom Actions ───
    fun addShowroomTx(
        type: ShowroomOpType,
        product: Product?,
        baskets: Int,
        amount: Double,
        paymentMethod: String,
        notes: String
    ) = requirePermission(
        if (type == ShowroomOpType.SALE || type == ShowroomOpType.RETURN) ModulePermission.SHOWROOM_CREATE
        else ModulePermission.SHOWROOM_EDIT
    ) { actor ->
        repo.recordShowroomTx(actor, type, product, baskets, amount, paymentMethod, notes)
        showMsg("تم تسجيل ${type.labelAr} بقيمة $amount بنجاح")
    }

    // ─── Distributors Actions ───
    fun addDistributor(name: String, phone: String, routeArea: String, vehicleNumber: String) =
        requirePermission(ModulePermission.DIST_EDIT) { actor ->
            repo.addDistributor(actor, name, phone, routeArea, vehicleNumber)
            showMsg("تم إضافة الموزع $name بنجاح")
        }

    fun addDistributorTx(
        distributor: Distributor,
        type: DistributorOpType,
        product: Product?,
        baskets: Int,
        amount: Double,
        notes: String
    ) = requirePermission(
        if (type == DistributorOpType.COLLECTION) ModulePermission.DIST_EDIT else ModulePermission.DIST_CREATE
    ) { actor ->
        repo.recordDistributorTx(actor, distributor, type, product, baskets, amount, notes)
        showMsg("تم تسجيل ${type.labelAr} للموزع ${distributor.name}")
    }

    // ─── Treasury Actions ───
    fun addTreasuryEntry(type: TreasuryVoucherType, category: String, partyName: String, amount: Double, notes: String) =
        requirePermission(ModulePermission.ACC_CREATE) { actor ->
            repo.recordTreasuryEntry(actor, type, category, partyName, amount, notes)
            showMsg("تم حفظ ${type.labelAr} بقيمة $amount في الخزنة")
        }

    fun approveTreasuryEntry(entryId: Long) =
        requirePermission(ModulePermission.ACC_APPROVE) { actor ->
            repo.approveTreasuryEntry(actor, entryId)
            showMsg("تم اعتماد السند بنجاح")
        }

    // ─── Workers Actions ───
    fun addWorker(name: String, roleTitle: String, phone: String, dailyWage: Double, monthlySalary: Double) =
        requirePermission(ModulePermission.WORKERS_EDIT) { actor ->
            repo.addWorker(actor, name, roleTitle, phone, dailyWage, monthlySalary)
            showMsg("تم تسجيل العامل $name في كشف العمال")
        }

    fun addWorkerTx(worker: Worker, type: WorkerOpType, amount: Double, notes: String) =
        requirePermission(ModulePermission.WORKERS_CREATE) { actor ->
            repo.recordWorkerTx(actor, worker, type, amount, notes)
            showMsg("تم تسجيل ${type.labelAr} للعامل ${worker.name}")
        }

    // ─── Sync & Backup (GM) ───
    fun runSync() {
        val actor = _currentUser.value ?: return
        if (!actor.isGeneralManager) {
            showMsg("تنفيذ المزامنة المركزية متاح للمدير العام فقط")
            return
        }
        viewModelScope.launch {
            val count = repo.runSyncBatch(actor)
            showMsg("تمت المزامنة: تم تعليم $count سجل بحالة «متزامن» دون حذف أي بيانات محلية.")
        }
    }

    fun resolveConflict(conflict: SyncConflict, chooseLocal: Boolean) {
        val actor = _currentUser.value ?: return
        if (!actor.isGeneralManager) {
            showMsg("حل التعارضات متاح للمدير العام فقط")
            return
        }
        viewModelScope.launch {
            repo.resolveConflict(actor, conflict, chooseLocal)
            showMsg("تم حل التعارض واعتماد النسخة المختارة.")
        }
    }

    fun createBackup() {
        val actor = _currentUser.value ?: return
        if (!actor.isGeneralManager) {
            showMsg("النسخ الاحتياطي متاح للمدير العام فقط")
            return
        }
        viewModelScope.launch {
            val record = repo.createLocalBackup(actor)
            showMsg("تم حفظ النسخة الاحتياطية محلياً (${record.recordCount} سجل)")
        }
    }
}
