package com.example.data.repository

import android.content.Context
import android.os.Build
import com.example.data.db.AbuLaithDatabase
import com.example.data.db.AppUser
import com.example.data.db.AuditLogEntry
import com.example.data.db.BackupRecord
import com.example.data.db.Distributor
import com.example.data.db.DistributorTransaction
import com.example.data.db.Product
import com.example.data.db.ProductionBatch
import com.example.data.db.RawMaterial
import com.example.data.db.SeedDataProvider
import com.example.data.db.ShowroomTransaction
import com.example.data.db.StockMovement
import com.example.data.db.SyncConflict
import com.example.data.db.TreasuryEntry
import com.example.data.db.Worker
import com.example.data.db.WorkerTransaction
import com.example.data.model.DateTimeHelper
import com.example.data.model.DistributorOpType
import com.example.data.model.ModulePermission
import com.example.data.model.SecurityHelper
import com.example.data.model.ShowroomOpType
import com.example.data.model.SyncStatus
import com.example.data.model.TreasuryVoucherType
import com.example.data.model.UserRole
import com.example.data.model.WarehouseType
import com.example.data.model.WorkerOpType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

sealed class AuthResult {
    data class Success(val user: AppUser) : AuthResult()
    data class Error(val messageAr: String) : AuthResult()
}

class ErpRepository(
    private val context: Context,
    private val db: AbuLaithDatabase
) {
    private val seqCounter = AtomicInteger(1000)

    private val deviceLabel: String = "${Build.MANUFACTURER} ${Build.MODEL}".take(28)

    val users: Flow<List<AppUser>> = db.userDao().observeAllUsers()
    val products: Flow<List<Product>> = db.productDao().observeAll()
    val rawMaterials: Flow<List<RawMaterial>> = db.rawMaterialDao().observeAll()
    val productionBatches: Flow<List<ProductionBatch>> = db.productionDao().observeAll()
    val stockMovements: Flow<List<StockMovement>> = db.stockMovementDao().observeAll()
    val showroomTransactions: Flow<List<ShowroomTransaction>> = db.showroomDao().observeAll()
    val distributors: Flow<List<Distributor>> = db.distributorDao().observeDistributors()
    val distributorTransactions: Flow<List<DistributorTransaction>> = db.distributorDao().observeTransactions()
    val treasuryEntries: Flow<List<TreasuryEntry>> = db.treasuryDao().observeAll()
    val workers: Flow<List<Worker>> = db.workerDao().observeWorkers()
    val workerTransactions: Flow<List<WorkerTransaction>> = db.workerDao().observeTransactions()
    val syncConflicts: Flow<List<SyncConflict>> = db.syncDao().observeConflicts()
    val auditLogs: Flow<List<AuditLogEntry>> = db.syncDao().observeAuditLogs()
    val backups: Flow<List<BackupRecord>> = db.syncDao().observeBackups()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        SeedDataProvider.seedIfEmpty(db)
    }

    private fun nextOp(prefix: String): String = "$prefix-${seqCounter.incrementAndGet()}"

    private suspend fun logAudit(
        user: AppUser,
        operationType: String,
        details: String,
        opNumber: String = nextOp("AUD"),
        syncStatus: SyncStatus = SyncStatus.PENDING
    ) {
        db.syncDao().insertAuditLog(
            AuditLogEntry(
                opNumber = opNumber,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = user.fullName,
                deviceName = deviceLabel,
                operationType = operationType,
                details = details,
                syncStatus = syncStatus.name
            )
        )
    }

    // ─── Auth & Security ───
    suspend fun authenticate(username: String, pin: String): AuthResult = withContext(Dispatchers.IO) {
        val cleanUser = username.trim().lowercase()
        val user = db.userDao().getByUsername(cleanUser)
            ?: return@withContext AuthResult.Error("اسم المستخدم غير موجود في قاعدة البيانات المحلية.")

        if (!user.isActive) {
            return@withContext AuthResult.Error("تم تعطيل هذا الحساب بواسطة المدير العام.")
        }

        val now = System.currentTimeMillis()
        if (user.lockedUntilMillis > now) {
            val remainingSec = ((user.lockedUntilMillis - now) / 1000L).coerceAtLeast(1L)
            return@withContext AuthResult.Error("الحساب مقفل مؤقتاً بعد محاولات خاطئة. انتظر $remainingSec ثانية.")
        }

        if (!SecurityHelper.verifyPin(pin, user.pinSalt, user.pinHash)) {
            val attempts = user.failedAttempts + 1
            val lockUntil = if (attempts >= 5) now + 30_000L else 0L
            db.userDao().update(user.copy(failedAttempts = attempts, lockedUntilMillis = lockUntil))
            val msg = if (attempts >= 5) {
                "رمز PIN خاطئ (5 محاولات). تم قفل الحساب لمدة 30 ثانية."
            } else {
                "رمز PIN غير صحيح. المحاولة $attempts من 5."
            }
            return@withContext AuthResult.Error(msg)
        }

        val loginStamp = "${DateTimeHelper.todayDate()} ${DateTimeHelper.nowTime()}"
        val updated = user.copy(
            failedAttempts = 0,
            lockedUntilMillis = 0L,
            lastLoginAt = loginStamp
        )
        db.userDao().update(updated)
        logAudit(updated, "تسجيل دخول", "دخول المستخدم ${updated.username} بدور ${updated.roleEnum.titleAr}")
        AuthResult.Success(updated)
    }

    suspend fun getUserById(id: Long): AppUser? = db.userDao().getById(id)

    // ─── Roles & Users Management (GM Only) ───
    suspend fun createUser(
        actor: AppUser,
        fullName: String,
        username: String,
        pin: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean
    ): Result<AppUser> = withContext(Dispatchers.IO) {
        if (!actor.isGeneralManager) {
            return@withContext Result.failure(SecurityException("هذه العملية متاحة للمدير العام فقط."))
        }
        val cleanUser = username.trim().lowercase()
        if (cleanUser.length < 3 || !cleanUser.all { it.isLetterOrDigit() || it == '_' || it == '.' }) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستخدم يجب أن يكون 3 أحرف إنجليزية أو أرقام على الأقل."))
        }
        if (fullName.trim().length < 2) {
            return@withContext Result.failure(IllegalArgumentException("يرجى إدخال الاسم الكامل للمستخدم."))
        }
        if (!SecurityHelper.isPinValid(pin)) {
            return@withContext Result.failure(IllegalArgumentException("رمز الدخول (PIN) يجب أن يتكون من 4 إلى 8 أرقام."))
        }
        if (db.userDao().getByUsername(cleanUser) != null) {
            return@withContext Result.failure(IllegalArgumentException("اسم المستخدم مستخدم مسبقاً."))
        }

        val salt = SecurityHelper.generateSaltHex()
        val hash = SecurityHelper.hashPin(pin, salt)
        val effectivePerms = if (role == UserRole.GENERAL_MANAGER) ModulePermission.entries.toSet() else permissions
        val op = nextOp("USR")
        val newUser = AppUser(
            fullName = fullName.trim(),
            username = cleanUser,
            pinHash = hash,
            pinSalt = salt,
            role = role.name,
            permissionsCsv = ModulePermission.toCsv(effectivePerms),
            isActive = isActive,
            deviceName = deviceLabel,
            demoHintPin = "",
            opNumber = op,
            opTime = DateTimeHelper.nowTime(),
            opDate = DateTimeHelper.todayDate(),
            createdBy = actor.fullName,
            syncStatus = SyncStatus.PENDING.name
        )
        val id = db.userDao().insert(newUser)
        val saved = newUser.copy(id = id)
        logAudit(
            actor,
            "إضافة مستخدم وصلاحيات",
            "إضافة ${saved.fullName} (@${saved.username}) بدور ${role.titleAr} (${effectivePerms.size} صلاحية)",
            op
        )
        Result.success(saved)
    }

    suspend fun updateUserPermissions(
        actor: AppUser,
        target: AppUser,
        fullName: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean,
        newPin: String? = null
    ): Result<AppUser> = withContext(Dispatchers.IO) {
        if (!actor.isGeneralManager) {
            return@withContext Result.failure(SecurityException("تعديل الصلاحيات متاح للمدير العام فقط."))
        }
        if (target.id == actor.id && !isActive) {
            return@withContext Result.failure(IllegalArgumentException("لا يمكن للمدير العام تعطيل حسابه الحالي."))
        }
        if (target.id == actor.id && role != UserRole.GENERAL_MANAGER) {
            return@withContext Result.failure(IllegalArgumentException("لا يمكن إزالة صلاحية المدير العام من الحساب الحالي."))
        }

        var pinHash = target.pinHash
        var pinSalt = target.pinSalt
        var hintPin = target.demoHintPin
        if (!newPin.isNullOrBlank()) {
            if (!SecurityHelper.isPinValid(newPin)) {
                return@withContext Result.failure(IllegalArgumentException("رمز الدخول الجديد يجب أن يتكون من 4 إلى 8 أرقام."))
            }
            pinSalt = SecurityHelper.generateSaltHex()
            pinHash = SecurityHelper.hashPin(newPin, pinSalt)
            hintPin = ""
        }

        val effectivePerms = if (role == UserRole.GENERAL_MANAGER) ModulePermission.entries.toSet() else permissions
        val op = nextOp("PRM")
        val updated = target.copy(
            fullName = fullName.trim().ifEmpty { target.fullName },
            role = role.name,
            permissionsCsv = ModulePermission.toCsv(effectivePerms),
            isActive = isActive,
            pinHash = pinHash,
            pinSalt = pinSalt,
            demoHintPin = hintPin,
            opNumber = op,
            opTime = DateTimeHelper.nowTime(),
            opDate = DateTimeHelper.todayDate(),
            syncStatus = SyncStatus.PENDING.name
        )
        db.userDao().update(updated)
        val statusText = if (isActive) "نشط" else "معطّل"
        val pinChangedText = if (!newPin.isNullOrBlank()) " • تم تغيير رمز PIN" else ""
        logAudit(
            actor,
            "تعديل صلاحيات مستخدم",
            "${updated.fullName} (@${updated.username}) ← ${role.titleAr} (${effectivePerms.size} صلاحية) • $statusText$pinChangedText",
            op
        )
        Result.success(updated)
    }

    suspend fun toggleUserActive(actor: AppUser, target: AppUser): Result<Unit> = withContext(Dispatchers.IO) {
        if (!actor.isGeneralManager) return@withContext Result.failure(SecurityException("متاح للمدير العام فقط."))
        if (target.id == actor.id) return@withContext Result.failure(IllegalArgumentException("لا يمكن تعطيل حسابك الحالي."))
        val updated = target.copy(
            isActive = !target.isActive,
            syncStatus = SyncStatus.PENDING.name,
            opNumber = nextOp("USR"),
            opTime = DateTimeHelper.nowTime(),
            opDate = DateTimeHelper.todayDate()
        )
        db.userDao().update(updated)
        logAudit(
            actor,
            if (updated.isActive) "تفعيل حساب" else "تعطيل حساب",
            "${updated.fullName} (@${updated.username})"
        )
        Result.success(Unit)
    }

    // ─── Production ───
    suspend fun recordProductionBatch(
        actor: AppUser,
        product: Product,
        plannedBaskets: Int,
        producedBaskets: Int,
        damagedBaskets: Int,
        rawFlourKg: Double,
        rawSugarKg: Double,
        rawOilL: Double,
        rawEggsCount: Int,
        rawYeastKg: Double,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("BAT")
        val time = DateTimeHelper.nowTime()
        val date = DateTimeHelper.todayDate()
        db.productionDao().insert(
            ProductionBatch(
                productId = product.id,
                productName = product.name,
                plannedBaskets = plannedBaskets,
                producedBaskets = producedBaskets,
                damagedBaskets = damagedBaskets,
                rawFlourKg = rawFlourKg,
                rawSugarKg = rawSugarKg,
                rawOilL = rawOilL,
                rawEggsCount = rawEggsCount,
                rawYeastKg = rawYeastKg,
                status = "مكتمل",
                notes = notes.trim(),
                opNumber = op,
                opTime = time,
                opDate = date,
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "تسجيل دفعة إنتاج",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        // Update finished goods warehouse stock
        db.productDao().update(
            product.copy(
                stockBaskets = product.stockBaskets + producedBaskets,
                opNumber = op,
                opTime = time,
                opDate = date,
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "إضافة من الإنتاج",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        // Deduct basic raw materials if found
        val rawList = db.rawMaterialDao().getAllOnce()
        val rawToUpdate = mutableListOf<RawMaterial>()
        fun deduct(namePart: String, amount: Double) {
            if (amount <= 0) return
            val mat = rawList.firstOrNull { it.name.contains(namePart) } ?: return
            val newQty = (mat.quantity - amount).coerceAtLeast(0.0)
            rawToUpdate.add(
                mat.copy(
                    quantity = newQty,
                    syncStatus = SyncStatus.PENDING.name,
                    opNumber = op,
                    opTime = time,
                    opDate = date,
                    userName = actor.fullName,
                    deviceName = deviceLabel,
                    operationType = "صرف للإنتاج"
                )
            )
        }
        deduct("دقيق", rawFlourKg)
        deduct("سكر", rawSugarKg)
        deduct("زيت", rawOilL)
        deduct("بيض", rawEggsCount.toDouble())
        deduct("خميرة", rawYeastKg)
        rawToUpdate.forEach { db.rawMaterialDao().update(it) }

        logAudit(
            actor,
            "تسجيل دفعة إنتاج",
            "${product.name}: مخطط $plannedBaskets / منتج $producedBaskets / تالف $damagedBaskets",
            op
        )
    }

    // ─── Warehouse ───
    suspend fun addProduct(
        actor: AppUser,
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
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("PRD")
        val pieceCost = if (piecesPerBasket > 0) basketCost / piecesPerBasket else basketCost
        db.productDao().insert(
            Product(
                name = name.trim(),
                category = category,
                piecesPerBasket = piecesPerBasket.coerceAtLeast(1),
                basketCost = basketCost,
                pieceCost = pieceCost,
                wholesalePrice = wholesalePrice,
                retailPrice = retailPrice,
                minThreshold = minThreshold,
                isActive = true,
                barcode = barcode.trim().ifEmpty { "629100${(100000..999999).random()}" },
                imageKey = imageKey,
                stockBaskets = initialStock,
                showroomBaskets = 0,
                opNumber = op,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "إضافة منتج جديد",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        logAudit(actor, "إضافة منتج", "$name ($category) • رصيد افتتاحي $initialStock سلة", op)
    }

    suspend fun addRawMaterial(
        actor: AppUser,
        name: String,
        unit: String,
        quantity: Double,
        minThreshold: Double,
        unitCost: Double,
        supplierName: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("RAW")
        db.rawMaterialDao().insert(
            RawMaterial(
                name = name.trim(),
                unit = unit.trim(),
                quantity = quantity,
                minThreshold = minThreshold,
                unitCost = unitCost,
                supplierName = supplierName.trim(),
                opNumber = op,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "توريد مادة خام",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        logAudit(actor, "توريد مادة خام", "$name: $quantity $unit من $supplierName", op)
    }

    suspend fun transferFinishedGoods(
        actor: AppUser,
        product: Product,
        baskets: Int,
        toShowroom: Boolean,
        destination: String,
        notes: String
    ) = withContext(Dispatchers.IO) {
        if (baskets <= 0 || baskets > product.stockBaskets) return@withContext
        val op = nextOp("MOV")
        val time = DateTimeHelper.nowTime()
        val date = DateTimeHelper.todayDate()
        db.productDao().update(
            product.copy(
                stockBaskets = product.stockBaskets - baskets,
                showroomBaskets = if (toShowroom) product.showroomBaskets + baskets else product.showroomBaskets,
                opNumber = op,
                opTime = time,
                opDate = date,
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = if (toShowroom) "تحويل للمعرض" else "تحويل للموزعين",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        db.stockMovementDao().insert(
            StockMovement(
                warehouseType = WarehouseType.FINISHED_GOODS.name,
                movementType = if (toShowroom) "تحويل للمعرض" else "تحويل للموزعين",
                itemName = product.name,
                quantity = baskets.toDouble(),
                unit = "سلة",
                destination = destination,
                notes = notes.trim(),
                opNumber = op,
                opTime = time,
                opDate = date,
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = if (toShowroom) "تحويل للمعرض" else "تحويل للموزعين",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        logAudit(actor, if (toShowroom) "تحويل للمعرض" else "تحويل للموزعين", "${product.name}: $baskets سلة إلى $destination", op)
    }

    suspend fun recordStocktakeRaw(
        actor: AppUser,
        material: RawMaterial,
        actualQty: Double,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("INV")
        val diff = actualQty - material.quantity
        db.rawMaterialDao().update(
            material.copy(
                quantity = actualQty,
                opNumber = op,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "جرد مواد خام",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        db.stockMovementDao().insert(
            StockMovement(
                warehouseType = WarehouseType.RAW_MATERIALS.name,
                movementType = "جرد فعلي",
                itemName = material.name,
                quantity = diff,
                unit = material.unit,
                destination = "مخزن المواد الخام",
                notes = "الرصيد الفعلي $actualQty (الفرق $diff) ${notes.trim()}",
                opNumber = op,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "جرد مواد خام",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        logAudit(actor, "جرد مواد خام", "${material.name}: تعديل الرصيد إلى $actualQty ${material.unit}", op)
    }

    // ─── Showroom ───
    suspend fun recordShowroomTx(
        actor: AppUser,
        type: ShowroomOpType,
        product: Product?,
        basketsCount: Int,
        amount: Double,
        paymentMethod: String,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("SHW")
        val time = DateTimeHelper.nowTime()
        val date = DateTimeHelper.todayDate()
        db.showroomDao().insert(
            ShowroomTransaction(
                type = type.name,
                productName = product?.name ?: type.labelAr,
                basketsCount = basketsCount,
                amount = amount,
                paymentMethod = paymentMethod,
                notes = notes.trim(),
                opNumber = op,
                opTime = time,
                opDate = date,
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = type.labelAr,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        if (product != null && basketsCount > 0) {
            val delta = when (type) {
                ShowroomOpType.SALE -> -basketsCount
                ShowroomOpType.RETURN -> basketsCount
                else -> 0
            }
            if (delta != 0) {
                db.productDao().update(
                    product.copy(
                        showroomBaskets = (product.showroomBaskets + delta).coerceAtLeast(0),
                        opNumber = op,
                        opTime = time,
                        opDate = date,
                        userName = actor.fullName,
                        deviceName = deviceLabel,
                        operationType = type.labelAr,
                        syncStatus = SyncStatus.PENDING.name
                    )
                )
            }
        }
        if (type == ShowroomOpType.DEPOSIT_TREASURY) {
            db.treasuryDao().insert(
                TreasuryEntry(
                    type = TreasuryVoucherType.RECEIPT.name,
                    category = "توريد معرض",
                    partyName = "معرض البيع الرئيسي",
                    amount = amount,
                    notes = notes.trim().ifEmpty { "توريد نقدي من المعرض" },
                    isApproved = false,
                    opNumber = nextOp("TRS"),
                    opTime = time,
                    opDate = date,
                    userName = actor.fullName,
                    deviceName = deviceLabel,
                    operationType = "توريد للخزنة",
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }
        logAudit(actor, type.labelAr, "${product?.name ?: "المعرض"} • المبلغ $amount", op)
    }

    // ─── Distributors ───
    suspend fun addDistributor(actor: AppUser, name: String, phone: String, routeArea: String, vehicleNumber: String) =
        withContext(Dispatchers.IO) {
            db.distributorDao().insertDistributor(
                Distributor(name = name.trim(), phone = phone.trim(), routeArea = routeArea.trim(), vehicleNumber = vehicleNumber.trim())
            )
            logAudit(actor, "إضافة موزع", "$name • $routeArea ($vehicleNumber)")
        }

    suspend fun recordDistributorTx(
        actor: AppUser,
        distributor: Distributor,
        type: DistributorOpType,
        product: Product?,
        basketsCount: Int,
        amount: Double,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("DST")
        val time = DateTimeHelper.nowTime()
        val date = DateTimeHelper.todayDate()
        db.distributorDao().insertTransaction(
            DistributorTransaction(
                distributorId = distributor.id,
                distributorName = distributor.name,
                type = type.name,
                productName = product?.name ?: type.labelAr,
                basketsCount = basketsCount,
                amount = amount,
                notes = notes.trim(),
                opNumber = op,
                opTime = time,
                opDate = date,
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = type.labelAr,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        val balanceDelta = when (type) {
            DistributorOpType.VEHICLE_LOAD, DistributorOpType.SALE -> amount
            DistributorOpType.RETURN, DistributorOpType.COLLECTION -> -amount
        }
        db.distributorDao().updateDistributor(
            distributor.copy(balanceDue = (distributor.balanceDue + balanceDelta).coerceAtLeast(0.0))
        )
        if (type == DistributorOpType.VEHICLE_LOAD && product != null && basketsCount > 0) {
            db.productDao().update(
                product.copy(
                    stockBaskets = (product.stockBaskets - basketsCount).coerceAtLeast(0),
                    syncStatus = SyncStatus.PENDING.name,
                    opNumber = op,
                    opTime = time,
                    opDate = date,
                    userName = actor.fullName,
                    deviceName = deviceLabel,
                    operationType = "تحميل سيارة"
                )
            )
        }
        if (type == DistributorOpType.COLLECTION) {
            db.treasuryDao().insert(
                TreasuryEntry(
                    type = TreasuryVoucherType.RECEIPT.name,
                    category = "تحصيل موزعين",
                    partyName = distributor.name,
                    amount = amount,
                    notes = notes.trim().ifEmpty { "تحصيل من الموزع" },
                    isApproved = false,
                    opNumber = nextOp("TRS"),
                    opTime = time,
                    opDate = date,
                    userName = actor.fullName,
                    deviceName = deviceLabel,
                    operationType = "سند قبض",
                    syncStatus = SyncStatus.PENDING.name
                )
            )
        }
        logAudit(actor, type.labelAr, "${distributor.name} • $amount", op)
    }

    // ─── Treasury ───
    suspend fun recordTreasuryEntry(
        actor: AppUser,
        type: TreasuryVoucherType,
        category: String,
        partyName: String,
        amount: Double,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("TRS")
        db.treasuryDao().insert(
            TreasuryEntry(
                type = type.name,
                category = category.trim(),
                partyName = partyName.trim(),
                amount = amount,
                notes = notes.trim(),
                isApproved = actor.isGeneralManager,
                opNumber = op,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = type.labelAr,
                syncStatus = SyncStatus.PENDING.name
            )
        )
        logAudit(actor, type.labelAr, "$partyName ($category) • $amount", op)
    }

    suspend fun approveTreasuryEntry(actor: AppUser, entryId: Long) = withContext(Dispatchers.IO) {
        db.treasuryDao().approveEntry(entryId)
        logAudit(actor, "اعتماد سند خزنة", "تم اعتماد السند رقم #$entryId")
    }

    // ─── Workers ───
    suspend fun addWorker(actor: AppUser, name: String, roleTitle: String, phone: String, dailyWage: Double, monthlySalary: Double) =
        withContext(Dispatchers.IO) {
            db.workerDao().insertWorker(
                Worker(name = name.trim(), roleTitle = roleTitle.trim(), phone = phone.trim(), dailyWage = dailyWage, monthlySalary = monthlySalary)
            )
            logAudit(actor, "إضافة عامل", "$name • $roleTitle")
        }

    suspend fun recordWorkerTx(
        actor: AppUser,
        worker: Worker,
        type: WorkerOpType,
        amount: Double,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val op = nextOp("WRK")
        db.workerDao().insertTransaction(
            WorkerTransaction(
                workerId = worker.id,
                workerName = worker.name,
                type = type.name,
                amount = amount,
                notes = notes.trim(),
                opNumber = op,
                opTime = DateTimeHelper.nowTime(),
                opDate = DateTimeHelper.todayDate(),
                userName = actor.fullName,
                deviceName = deviceLabel,
                operationType = "تسجيل ${type.labelAr}",
                syncStatus = SyncStatus.PENDING.name
            )
        )
        val updated = when (type) {
            WorkerOpType.ADVANCE -> worker.copy(currentAdvance = worker.currentAdvance + amount)
            WorkerOpType.BONUS -> worker.copy(totalBonuses = worker.totalBonuses + amount)
            WorkerOpType.SALARY -> worker.copy(currentAdvance = 0.0)
        }
        db.workerDao().updateWorker(updated)
        logAudit(actor, "تسجيل ${type.labelAr}", "${worker.name} • $amount", op)
    }

    // ─── Sync & Conflict Resolution (NEVER deletes user records!) ───
    suspend fun runSyncBatch(actor: AppUser): Int = withContext(Dispatchers.IO) {
        var total = 0
        total += db.userDao().markPendingSynced()
        total += db.productDao().markPendingSynced()
        total += db.rawMaterialDao().markPendingSynced()
        total += db.productionDao().markPendingSynced()
        total += db.stockMovementDao().markPendingSynced()
        total += db.showroomDao().markPendingSynced()
        total += db.distributorDao().markPendingSynced()
        total += db.treasuryDao().markPendingSynced()
        total += db.workerDao().markPendingSynced()
        total += db.syncDao().markAuditSynced()
        logAudit(actor, "مزامنة البيانات", "تم تعليم $total سجل بحالة متزامن (دون حذف أي بيانات محلية)", nextOp("SYN"), SyncStatus.SYNCED)
        total
    }

    suspend fun resolveConflict(actor: AppUser, conflict: SyncConflict, chooseLocal: Boolean) =
        withContext(Dispatchers.IO) {
            val choice = if (chooseLocal) "النسخة المحلية (${conflict.localUser})" else "النسخة الأخرى (${conflict.remoteUser})"
            db.syncDao().resolveConflict(conflict.id, choice)
            logAudit(actor, "حل تعارض مزامنة", "تم اعتماد $choice للسجل ${conflict.entityKey}")
        }

    // ─── Local JSON Backup & Restore ───
    suspend fun createLocalBackup(actor: AppUser): BackupRecord = withContext(Dispatchers.IO) {
        val root = JSONObject()
        val usersList = db.userDao().getAllUsersOnce()
        val productsList = db.productDao().getAllOnce()
        val rawList = db.rawMaterialDao().getAllOnce()
        val batchesList = db.productionDao().getAllOnce()
        val movementsList = db.stockMovementDao().getAllOnce()
        val showroomList = db.showroomDao().getAllOnce()
        val distList = db.distributorDao().getDistributorsOnce()
        val distTxList = db.distributorDao().getTransactionsOnce()
        val treasuryList = db.treasuryDao().getAllOnce()
        val workersList = db.workerDao().getWorkersOnce()
        val workerTxList = db.workerDao().getTransactionsOnce()
        val auditList = db.syncDao().getAuditLogsOnce()

        root.put("app", "AbuLaith ERP")
        root.put("version", "1.0")
        root.put("createdAt", "${DateTimeHelper.todayDate()} ${DateTimeHelper.nowTime()}")
        root.put("createdBy", actor.fullName)

        root.put("users", JSONArray(usersList.map { JSONObject().put("username", it.username).put("fullName", it.fullName).put("role", it.role).put("isActive", it.isActive) }))
        root.put("productsCount", productsList.size)
        root.put("rawMaterialsCount", rawList.size)
        root.put("productionBatchesCount", batchesList.size)
        root.put("movementsCount", movementsList.size)
        root.put("showroomTxCount", showroomList.size)
        root.put("distributorsCount", distList.size)
        root.put("distributorTxCount", distTxList.size)
        root.put("treasuryCount", treasuryList.size)
        root.put("workersCount", workersList.size)
        root.put("workerTxCount", workerTxList.size)
        root.put("auditLogsCount", auditList.size)

        val backupDir = File(context.filesDir, "backups").apply { mkdirs() }
        val fileName = "abulaith_backup_${DateTimeHelper.backupStamp()}.json"
        val file = File(backupDir, fileName)
        val payload = root.toString(2)
        file.writeText(payload, Charsets.UTF_8)

        val count = usersList.size + productsList.size + rawList.size + batchesList.size +
            movementsList.size + showroomList.size + distList.size + distTxList.size +
            treasuryList.size + workersList.size + workerTxList.size + auditList.size

        val record = BackupRecord(
            fileName = fileName,
            createdAt = "${DateTimeHelper.todayDate()} ${DateTimeHelper.nowTime()}",
            sizeBytes = file.length(),
            recordCount = count,
            createdBy = actor.fullName
        )
        db.syncDao().insertBackup(record)
        logAudit(actor, "نسخة احتياطية محلية", "تم إنشاء النسخة $fileName ($count سجل)")
        record
    }
}
