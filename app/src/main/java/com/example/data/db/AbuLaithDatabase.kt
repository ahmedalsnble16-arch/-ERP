package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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

@Database(
    entities = [
        AppUser::class,
        Product::class,
        RawMaterial::class,
        ProductionBatch::class,
        StockMovement::class,
        ShowroomTransaction::class,
        Distributor::class,
        DistributorTransaction::class,
        TreasuryEntry::class,
        Worker::class,
        WorkerTransaction::class,
        SyncConflict::class,
        AuditLogEntry::class,
        BackupRecord::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AbuLaithDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun productDao(): ProductDao
    abstract fun rawMaterialDao(): RawMaterialDao
    abstract fun productionDao(): ProductionDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun showroomDao(): ShowroomDao
    abstract fun distributorDao(): DistributorDao
    abstract fun treasuryDao(): TreasuryDao
    abstract fun workerDao(): WorkerDao
    abstract fun syncDao(): SyncDao

    companion object {
        @Volatile
        private var INSTANCE: AbuLaithDatabase? = null

        fun getInstance(context: Context): AbuLaithDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AbuLaithDatabase::class.java,
                    "abulaith_erp.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object SeedDataProvider {

    suspend fun seedIfEmpty(db: AbuLaithDatabase) {
        if (db.userDao().count() > 0) return

        val today = DateTimeHelper.todayDate()
        val time = "08:30:00"

        // 1. Seed 7 Role Users with salted SHA-256 PIN hashes
        fun createSeedUser(
            fullName: String,
            username: String,
            pin: String,
            role: UserRole,
            device: String,
            opNum: String,
            syncStatus: SyncStatus = SyncStatus.SYNCED
        ): AppUser {
            val salt = SecurityHelper.generateSaltHex()
            val hash = SecurityHelper.hashPin(pin, salt)
            return AppUser(
                fullName = fullName,
                username = username,
                pinHash = hash,
                pinSalt = salt,
                role = role.name,
                permissionsCsv = ModulePermission.toCsv(role.defaultPermissions),
                isActive = true,
                deviceName = device,
                lastLoginAt = "$today $time",
                demoHintPin = pin,
                opNumber = opNum,
                opTime = time,
                opDate = today,
                createdBy = "النظام الأساسي",
                syncStatus = syncStatus.name
            )
        }

        val users = listOf(
            createSeedUser("أبو ليث (المدير العام)", "admin", "1234", UserRole.GENERAL_MANAGER, "هاتف المدير العام", "USR-001"),
            createSeedUser("م. سامي العلي", "prod", "2222", UserRole.PRODUCTION_MANAGER, "جهاز قسم الإنتاج", "USR-002"),
            createSeedUser("خالد المنصور", "warehouse", "3333", UserRole.WAREHOUSE_MANAGER, "جهاز المخازن", "USR-003"),
            createSeedUser("عمر الحسن", "showroom", "4444", UserRole.SHOWROOM_ACCOUNTANT, "نقطة بيع المعرض", "USR-004"),
            createSeedUser("طارق يوسف", "treasury", "5555", UserRole.TREASURY_ACCOUNTANT, "جهاز الخزنة", "USR-005"),
            createSeedUser("فادي كمال", "dist", "6666", UserRole.DISTRIBUTOR_MANAGER, "جهاز الموزعين", "USR-006"),
            createSeedUser("ناصر إبراهيم", "workers", "7777", UserRole.WORKER_MANAGER, "جهاز شؤون العمال", "USR-007")
        )
        users.forEach { db.userDao().insert(it) }

        // 2. Seed Raw Materials (مخزن المواد الخام)
        val rawMaterials = listOf(
            RawMaterial(name = "دقيق فاخر", unit = "كغ", quantity = 850.0, minThreshold = 250.0, unitCost = 1.4, supplierName = "مطاحن البركة", opNumber = "RAW-101", opTime = "07:15:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.SYNCED.name),
            RawMaterial(name = "سكر أبيض ناعم", unit = "كغ", quantity = 420.0, minThreshold = 150.0, unitCost = 1.1, supplierName = "شركة السكر الوطنية", opNumber = "RAW-102", opTime = "07:20:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.SYNCED.name),
            RawMaterial(name = "زيت نباتي", unit = "لتر", quantity = 140.0, minThreshold = 80.0, unitCost = 2.6, supplierName = "معامل النور", opNumber = "RAW-103", opTime = "07:25:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.SYNCED.name),
            RawMaterial(name = "بيض طازج", unit = "بيضة", quantity = 2400.0, minThreshold = 900.0, unitCost = 0.22, supplierName = "مزارع الوادي", opNumber = "RAW-104", opTime = "07:35:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.PENDING.name),
            RawMaterial(name = "خميرة فورية", unit = "كغ", quantity = 18.0, minThreshold = 25.0, unitCost = 8.5, supplierName = "توريدات الشام", opNumber = "RAW-105", opTime = "07:45:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "رصيد افتتاحي", syncStatus = SyncStatus.SYNCED.name),
            RawMaterial(name = "كاكاو هولندي خام", unit = "كغ", quantity = 64.0, minThreshold = 20.0, unitCost = 9.0, supplierName = "شركة المذاق", opNumber = "RAW-106", opTime = "07:50:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.SYNCED.name),
            RawMaterial(name = "حليب بودرة كامل", unit = "كغ", quantity = 75.0, minThreshold = 30.0, unitCost = 6.2, supplierName = "مطاحن البركة", opNumber = "RAW-107", opTime = "08:00:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.SYNCED.name),
            RawMaterial(name = "زبدة طبيعية", unit = "كغ", quantity = 48.0, minThreshold = 25.0, unitCost = 7.5, supplierName = "مزارع الوادي", opNumber = "RAW-108", opTime = "08:05:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "توريد مواد خام", syncStatus = SyncStatus.PENDING.name)
        )
        rawMaterials.forEach { db.rawMaterialDao().insert(it) }

        // 3. Seed Finished Products (مخزن الإنتاج)
        val products = listOf(
            Product(name = "كيك رخامي فانيليا وكاكاو", category = "كيك", piecesPerBasket = 24, basketCost = 18.0, pieceCost = 0.75, wholesalePrice = 26.0, retailPrice = 32.0, minThreshold = 15, isActive = true, barcode = "629100100101", imageKey = "cake", stockBaskets = 42, showroomBaskets = 14, opNumber = "PRD-201", opTime = "08:10:00", opDate = today, userName = "أبو ليث (المدير العام)", deviceName = "هاتف المدير العام", operationType = "تعريف منتج", syncStatus = SyncStatus.SYNCED.name),
            Product(name = "كيك إسفنجي ذهبي", category = "كيك", piecesPerBasket = 20, basketCost = 15.0, pieceCost = 0.75, wholesalePrice = 22.0, retailPrice = 28.0, minThreshold = 12, isActive = true, barcode = "629100100102", imageKey = "cake", stockBaskets = 9, showroomBaskets = 8, opNumber = "PRD-202", opTime = "08:12:00", opDate = today, userName = "أبو ليث (المدير العام)", deviceName = "هاتف المدير العام", operationType = "تعريف منتج", syncStatus = SyncStatus.SYNCED.name),
            Product(name = "كعك بالسمسم مقرمش", category = "نواشف", piecesPerBasket = 40, basketCost = 14.0, pieceCost = 0.35, wholesalePrice = 21.0, retailPrice = 26.0, minThreshold = 20, isActive = true, barcode = "629100100201", imageKey = "nawashef", stockBaskets = 56, showroomBaskets = 18, opNumber = "PRD-203", opTime = "08:14:00", opDate = today, userName = "أبو ليث (المدير العام)", deviceName = "هاتف المدير العام", operationType = "تعريف منتج", syncStatus = SyncStatus.SYNCED.name),
            Product(name = "بسكويت شاي بالزبدة", category = "نواشف", piecesPerBasket = 36, basketCost = 16.2, pieceCost = 0.45, wholesalePrice = 24.0, retailPrice = 29.0, minThreshold = 18, isActive = true, barcode = "629100100202", imageKey = "nawashef", stockBaskets = 31, showroomBaskets = 12, opNumber = "PRD-204", opTime = "08:16:00", opDate = today, userName = "أبو ليث (المدير العام)", deviceName = "هاتف المدير العام", operationType = "تعريف منتج", syncStatus = SyncStatus.PENDING.name),
            Product(name = "معمول تمر فاخر", category = "معجنات", piecesPerBasket = 30, basketCost = 21.0, pieceCost = 0.70, wholesalePrice = 30.0, retailPrice = 36.0, minThreshold = 10, isActive = true, barcode = "629100100301", imageKey = "pastries", stockBaskets = 24, showroomBaskets = 10, opNumber = "PRD-205", opTime = "08:18:00", opDate = today, userName = "أبو ليث (المدير العام)", deviceName = "هاتف المدير العام", operationType = "تعريف منتج", syncStatus = SyncStatus.SYNCED.name),
            Product(name = "بف باف هش بالسكر", category = "نواشف", piecesPerBasket = 32, basketCost = 12.8, pieceCost = 0.40, wholesalePrice = 19.5, retailPrice = 24.0, minThreshold = 15, isActive = true, barcode = "629100100302", imageKey = "pastries", stockBaskets = 11, showroomBaskets = 6, opNumber = "PRD-206", opTime = "08:20:00", opDate = today, userName = "أبو ليث (المدير العام)", deviceName = "هاتف المدير العام", operationType = "تعريف منتج", syncStatus = SyncStatus.SYNCED.name)
        )
        val productIds = products.map { db.productDao().insert(it) }

        // 4. Seed Production Batches (دفعات الإنتاج + كشف المقارنة)
        val batches = listOf(
            ProductionBatch(productId = productIds[0], productName = "كيك رخامي فانيليا وكاكاو", plannedBaskets = 30, producedBaskets = 28, damagedBaskets = 2, rawFlourKg = 45.0, rawSugarKg = 24.0, rawOilL = 12.0, rawEggsCount = 240, rawYeastKg = 1.2, status = "مكتمل", notes = "نقص سلتين بسبب ارتفاع حرارة الفرن الثاني", opNumber = "BAT-301", opTime = "09:10:00", opDate = today, userName = "م. سامي العلي", deviceName = "جهاز قسم الإنتاج", operationType = "تسجيل دفعة إنتاج", syncStatus = SyncStatus.PENDING.name),
            ProductionBatch(productId = productIds[2], productName = "كعك بالسمسم مقرمش", plannedBaskets = 40, producedBaskets = 40, damagedBaskets = 0, rawFlourKg = 60.0, rawSugarKg = 18.0, rawOilL = 10.0, rawEggsCount = 80, rawYeastKg = 2.0, status = "مكتمل", notes = "إنتاج مطابق للخطة بالكامل", opNumber = "BAT-302", opTime = "10:05:00", opDate = today, userName = "م. سامي العلي", deviceName = "جهاز قسم الإنتاج", operationType = "تسجيل دفعة إنتاج", syncStatus = SyncStatus.SYNCED.name),
            ProductionBatch(productId = productIds[4], productName = "معمول تمر فاخر", plannedBaskets = 20, producedBaskets = 19, damagedBaskets = 1, rawFlourKg = 28.0, rawSugarKg = 10.0, rawOilL = 6.0, rawEggsCount = 60, rawYeastKg = 0.6, status = "مكتمل", notes = "تالف تغليف سلة واحدة", opNumber = "BAT-303", opTime = "11:00:00", opDate = today, userName = "م. سامي العلي", deviceName = "جهاز قسم الإنتاج", operationType = "تسجيل دفعة إنتاج", syncStatus = SyncStatus.PENDING.name)
        )
        batches.forEach { db.productionDao().insert(it) }

        // 5. Seed Stock Movements
        val movements = listOf(
            StockMovement(warehouseType = WarehouseType.FINISHED_GOODS.name, movementType = "تحويل للمعرض", itemName = "كيك رخامي فانيليا وكاكاو", quantity = 10.0, unit = "سلة", destination = "معرض البيع الرئيسي", notes = "تزويد صباحي", opNumber = "MOV-401", opTime = "09:30:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "تحويل للمعرض", syncStatus = SyncStatus.SYNCED.name),
            StockMovement(warehouseType = WarehouseType.FINISHED_GOODS.name, movementType = "تحويل للموزعين", itemName = "كعك بالسمسم مقرمش", quantity = 16.0, unit = "سلة", destination = "سيارة رقم 104 - أحمد سالم", notes = "خط الشمال", opNumber = "MOV-402", opTime = "09:50:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "تحويل للموزعين", syncStatus = SyncStatus.PENDING.name),
            StockMovement(warehouseType = WarehouseType.RAW_MATERIALS.name, movementType = "صرف للإنتاج", itemName = "دقيق فاخر", quantity = 133.0, unit = "كغ", destination = "قسم الإنتاج", notes = "دفعات الصباح", opNumber = "MOV-403", opTime = "08:40:00", opDate = today, userName = "خالد المنصور", deviceName = "جهاز المخازن", operationType = "صرف مواد خام", syncStatus = SyncStatus.SYNCED.name)
        )
        movements.forEach { db.stockMovementDao().insert(it) }

        // 6. Seed Showroom Transactions
        val showroomTxs = listOf(
            ShowroomTransaction(type = ShowroomOpType.SALE.name, productName = "كيك رخامي فانيليا وكاكاو", basketsCount = 6, amount = 192.0, paymentMethod = "نقدي", notes = "مبيعات الصباح", opNumber = "SHW-501", opTime = "10:15:00", opDate = today, userName = "عمر الحسن", deviceName = "نقطة بيع المعرض", operationType = "بيع معرض", syncStatus = SyncStatus.SYNCED.name),
            ShowroomTransaction(type = ShowroomOpType.SALE.name, productName = "كعك بالسمسم مقرمش", basketsCount = 8, amount = 208.0, paymentMethod = "نقدي", notes = "زبائن المعرض", opNumber = "SHW-502", opTime = "10:45:00", opDate = today, userName = "عمر الحسن", deviceName = "نقطة بيع المعرض", operationType = "بيع معرض", syncStatus = SyncStatus.PENDING.name),
            ShowroomTransaction(type = ShowroomOpType.EXPENSE.name, productName = "أكياس تغليف وضيافة", basketsCount = 0, amount = 28.0, paymentMethod = "نقدي", notes = "مصروف تشغيل يومي", opNumber = "SHW-503", opTime = "11:10:00", opDate = today, userName = "عمر الحسن", deviceName = "نقطة بيع المعرض", operationType = "مصروف معرض", syncStatus = SyncStatus.PENDING.name),
            ShowroomTransaction(type = ShowroomOpType.RETURN.name, productName = "بف باف هش بالسكر", basketsCount = 1, amount = 24.0, paymentMethod = "نقدي", notes = "علبة مفتوحة", opNumber = "SHW-504", opTime = "11:25:00", opDate = today, userName = "عمر الحسن", deviceName = "نقطة بيع المعرض", operationType = "مرتجع معرض", syncStatus = SyncStatus.SYNCED.name)
        )
        showroomTxs.forEach { db.showroomDao().insert(it) }

        // 7. Seed Distributors
        val d1 = db.distributorDao().insertDistributor(Distributor(name = "أحمد سالم", phone = "0501234501", routeArea = "خط الشمال", vehicleNumber = "فان-104", balanceDue = 420.0))
        val d2 = db.distributorDao().insertDistributor(Distributor(name = "محمد رشيد", phone = "0501234502", routeArea = "خط الشرق", vehicleNumber = "فان-208", balanceDue = 265.0))
        val d3 = db.distributorDao().insertDistributor(Distributor(name = "ياسر الخطيب", phone = "0501234503", routeArea = "خط وسط المدينة", vehicleNumber = "فان-312", balanceDue = 0.0))

        val distTxs = listOf(
            DistributorTransaction(distributorId = d1, distributorName = "أحمد سالم", type = DistributorOpType.VEHICLE_LOAD.name, productName = "كعك بالسمسم مقرمش", basketsCount = 16, amount = 336.0, notes = "تحميل الصباح", opNumber = "DST-601", opTime = "09:52:00", opDate = today, userName = "فادي كمال", deviceName = "جهاز الموزعين", operationType = "تحميل سيارة", syncStatus = SyncStatus.PENDING.name),
            DistributorTransaction(distributorId = d1, distributorName = "أحمد سالم", type = DistributorOpType.COLLECTION.name, productName = "تحصيل نقدي", basketsCount = 0, amount = 250.0, notes = "دفعة من الرصيد السابق", opNumber = "DST-602", opTime = "12:00:00", opDate = today, userName = "فادي كمال", deviceName = "جهاز الموزعين", operationType = "تحصيل موزع", syncStatus = SyncStatus.SYNCED.name),
            DistributorTransaction(distributorId = d2, distributorName = "محمد رشيد", type = DistributorOpType.VEHICLE_LOAD.name, productName = "بسكويت شاي بالزبدة", basketsCount = 12, amount = 288.0, notes = "تحميل خط الشرق", opNumber = "DST-603", opTime = "10:00:00", opDate = today, userName = "فادي كمال", deviceName = "جهاز الموزعين", operationType = "تحميل سيارة", syncStatus = SyncStatus.SYNCED.name),
            DistributorTransaction(distributorId = d2, distributorName = "محمد رشيد", type = DistributorOpType.RETURN.name, productName = "بسكويت شاي بالزبدة", basketsCount = 1, amount = 24.0, notes = "مرتجع سليم", opNumber = "DST-604", opTime = "12:20:00", opDate = today, userName = "فادي كمال", deviceName = "جهاز الموزعين", operationType = "مرتجع موزع", syncStatus = SyncStatus.CONFLICT.name)
        )
        distTxs.forEach { db.distributorDao().insertTransaction(it) }

        // 8. Seed Treasury Entries
        val treasury = listOf(
            TreasuryEntry(type = TreasuryVoucherType.RECEIPT.name, category = "توريد معرض", partyName = "معرض البيع الرئيسي", amount = 650.0, notes = "إغلاق وردية الأمس", isApproved = true, opNumber = "TRS-701", opTime = "08:45:00", opDate = today, userName = "طارق يوسف", deviceName = "جهاز الخزنة", operationType = "سند قبض", syncStatus = SyncStatus.SYNCED.name),
            TreasuryEntry(type = TreasuryVoucherType.RECEIPT.name, category = "تحصيل موزعين", partyName = "أحمد سالم", amount = 250.0, notes = "دفعة نقدية", isApproved = true, opNumber = "TRS-702", opTime = "12:05:00", opDate = today, userName = "طارق يوسف", deviceName = "جهاز الخزنة", operationType = "سند قبض", syncStatus = SyncStatus.SYNCED.name),
            TreasuryEntry(type = TreasuryVoucherType.PAYMENT.name, category = "مشتريات مواد خام", partyName = "مطاحن البركة", amount = 340.0, notes = "دفعة دقيق فاخر", isApproved = false, opNumber = "TRS-703", opTime = "12:15:00", opDate = today, userName = "طارق يوسف", deviceName = "جهاز الخزنة", operationType = "سند صرف", syncStatus = SyncStatus.PENDING.name),
            TreasuryEntry(type = TreasuryVoucherType.PAYMENT.name, category = "تشغيل وصيانة", partyName = "شركة الكهرباء والغاز", amount = 115.0, notes = "وقود أفران", isApproved = true, opNumber = "TRS-704", opTime = "12:30:00", opDate = today, userName = "طارق يوسف", deviceName = "جهاز الخزنة", operationType = "سند صرف", syncStatus = SyncStatus.SYNCED.name)
        )
        treasury.forEach { db.treasuryDao().insert(it) }

        // 9. Seed Workers
        val w1 = db.workerDao().insertWorker(Worker(name = "حسن محمود", roleTitle = "شيف كيك رئيسي", phone = "0552200101", dailyWage = 32.0, monthlySalary = 850.0, currentAdvance = 120.0, totalBonuses = 60.0))
        val w2 = db.workerDao().insertWorker(Worker(name = "بلال سعيد", roleTitle = "مسؤول أفران", phone = "0552200102", dailyWage = 26.0, monthlySalary = 700.0, currentAdvance = 50.0, totalBonuses = 40.0))
        val w3 = db.workerDao().insertWorker(Worker(name = "رامي عدنان", roleTitle = "تشكيل نواشف", phone = "0552200103", dailyWage = 22.0, monthlySalary = 600.0, currentAdvance = 0.0, totalBonuses = 35.0))
        val w4 = db.workerDao().insertWorker(Worker(name = "وليد صابر", roleTitle = "تغليف وتجهيز", phone = "0552200104", dailyWage = 18.0, monthlySalary = 500.0, currentAdvance = 80.0, totalBonuses = 25.0))

        val workerTxs = listOf(
            WorkerTransaction(workerId = w1, workerName = "حسن محمود", type = WorkerOpType.ADVANCE.name, amount = 120.0, notes = "سلفة منتصف الشهر", opNumber = "WRK-801", opTime = "09:00:00", opDate = today, userName = "ناصر إبراهيم", deviceName = "جهاز شؤون العمال", operationType = "تسجيل سلفة", syncStatus = SyncStatus.SYNCED.name),
            WorkerTransaction(workerId = w1, workerName = "حسن محمود", type = WorkerOpType.BONUS.name, amount = 60.0, notes = "برانية وردية إضافية", opNumber = "WRK-802", opTime = "09:10:00", opDate = today, userName = "ناصر إبراهيم", deviceName = "جهاز شؤون العمال", operationType = "تسجيل برانية", syncStatus = SyncStatus.PENDING.name),
            WorkerTransaction(workerId = w2, workerName = "بلال سعيد", type = WorkerOpType.BONUS.name, amount = 40.0, notes = "مكافأة جودة الخبز", opNumber = "WRK-803", opTime = "09:15:00", opDate = today, userName = "ناصر إبراهيم", deviceName = "جهاز شؤون العمال", operationType = "تسجيل برانية", syncStatus = SyncStatus.SYNCED.name),
            WorkerTransaction(workerId = w4, workerName = "وليد صابر", type = WorkerOpType.ADVANCE.name, amount = 80.0, notes = "سلفة طارئة", opNumber = "WRK-804", opTime = "10:20:00", opDate = today, userName = "ناصر إبراهيم", deviceName = "جهاز شؤون العمال", operationType = "تسجيل سلفة", syncStatus = SyncStatus.PENDING.name)
        )
        workerTxs.forEach { db.workerDao().insertTransaction(it) }

        // 10. Seed Realistic Sync Conflicts for GM resolution
        db.syncDao().insertConflict(
            SyncConflict(
                entityType = "مرتجع موزع",
                entityKey = "DST-604 • محمد رشيد",
                localSummary = "مرتجع بسكويت شاي: 1 سلة (24 وحدة نقدية)",
                localUser = "فادي كمال",
                localTime = "$today 12:20:00",
                remoteSummary = "مرتجع بسكويت شاي: 2 سلة (48 وحدة نقدية)",
                remoteUser = "خالد المنصور (المخزن)",
                remoteTime = "$today 12:22:14"
            )
        )
        db.syncDao().insertConflict(
            SyncConflict(
                entityType = "رصيد خام",
                entityKey = "RAW-105 • خميرة فورية",
                localSummary = "الكمية الحالية: 18 كغ بعد جرد الصباح",
                localUser = "خالد المنصور",
                localTime = "$today 10:05:11",
                remoteSummary = "الكمية الحالية: 21 كغ حسب صرف الإنتاج",
                remoteUser = "م. سامي العلي",
                remoteTime = "$today 10:07:45"
            )
        )

        // 11. Seed Initial Audit Log
        val logs = listOf(
            AuditLogEntry(opNumber = "AUD-901", opTime = "08:30:00", opDate = today, userName = "النظام الأساسي", deviceName = "هاتف المدير العام", operationType = "تهيئة النظام", details = "إنشاء قاعدة البيانات المحلية SQLite وحسابات الأدوار السبعة", syncStatus = SyncStatus.SYNCED.name),
            AuditLogEntry(opNumber = "AUD-902", opTime = "09:10:00", opDate = today, userName = "م. سامي العلي", deviceName = "جهاز قسم الإنتاج", operationType = "تسجيل دفعة إنتاج", details = "كيك رخامي فانيليا وكاكاو: مخطط 30 / منتج 28 / تالف 2", syncStatus = SyncStatus.PENDING.name),
            AuditLogEntry(opNumber = "AUD-903", opTime = "12:20:00", opDate = today, userName = "فادي كمال", deviceName = "جهاز الموزعين", operationType = "تنبيه تعارض مزامنة", details = "تعارض في مرتجع الموزع محمد رشيد (DST-604) بانتظار قرار المدير العام", syncStatus = SyncStatus.CONFLICT.name)
        )
        logs.forEach { db.syncDao().insertAuditLog(it) }
    }
}
