package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.ErpDepartment
import com.example.data.model.ModulePermission
import com.example.data.model.PermissionAction
import com.example.data.model.UserRole

@Entity(
    tableName = "users",
    indices = [Index(value = ["username"], unique = true)]
)
data class AppUser(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fullName: String,
    val username: String,
    val pinHash: String,
    val pinSalt: String,
    val role: String,
    val permissionsCsv: String,
    val isActive: Boolean = true,
    val deviceName: String = "هاتف المعمل",
    val failedAttempts: Int = 0,
    val lockedUntilMillis: Long = 0L,
    val lastLoginAt: String = "—",
    val demoHintPin: String = "",
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val createdBy: String,
    val syncStatus: String = "PENDING"
) {
    val roleEnum: UserRole
        get() = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.CUSTOM

    val isGeneralManager: Boolean
        get() = roleEnum == UserRole.GENERAL_MANAGER

    val permissions: Set<ModulePermission>
        get() = if (isGeneralManager) ModulePermission.entries.toSet()
        else ModulePermission.fromCsv(permissionsCsv)

    fun hasPermission(permission: ModulePermission): Boolean =
        isGeneralManager || permissions.contains(permission)

    fun hasDepartmentView(department: ErpDepartment): Boolean =
        isGeneralManager || permissions.any {
            it.department == department && it.action == PermissionAction.VIEW
        }

    fun allowedDepartments(): List<ErpDepartment> =
        ErpDepartment.entries.filter { hasDepartmentView(it) }
}

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val piecesPerBasket: Int,
    val basketCost: Double,
    val pieceCost: Double,
    val wholesalePrice: Double,
    val retailPrice: Double,
    val minThreshold: Int,
    val isActive: Boolean = true,
    val barcode: String,
    val imageKey: String = "cake",
    val stockBaskets: Int = 0,
    val showroomBaskets: Int = 0,
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "raw_materials")
data class RawMaterial(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String,
    val quantity: Double,
    val minThreshold: Double,
    val unitCost: Double,
    val supplierName: String,
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "production_batches")
data class ProductionBatch(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val productName: String,
    val plannedBaskets: Int,
    val producedBaskets: Int,
    val damagedBaskets: Int,
    val rawFlourKg: Double,
    val rawSugarKg: Double,
    val rawOilL: Double,
    val rawEggsCount: Int,
    val rawYeastKg: Double,
    val status: String = "مكتمل",
    val notes: String = "",
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "stock_movements")
data class StockMovement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val warehouseType: String,
    val movementType: String,
    val itemName: String,
    val quantity: Double,
    val unit: String,
    val destination: String,
    val notes: String = "",
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "showroom_transactions")
data class ShowroomTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val productName: String,
    val basketsCount: Int = 0,
    val amount: Double,
    val paymentMethod: String = "نقدي",
    val notes: String = "",
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "distributors")
data class Distributor(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val routeArea: String,
    val vehicleNumber: String,
    val balanceDue: Double = 0.0,
    val isActive: Boolean = true
)

@Entity(tableName = "distributor_transactions")
data class DistributorTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val distributorId: Long,
    val distributorName: String,
    val type: String,
    val productName: String,
    val basketsCount: Int = 0,
    val amount: Double,
    val notes: String = "",
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "treasury_entries")
data class TreasuryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val category: String,
    val partyName: String,
    val amount: Double,
    val notes: String = "",
    val isApproved: Boolean = false,
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "workers")
data class Worker(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val roleTitle: String,
    val phone: String,
    val dailyWage: Double,
    val monthlySalary: Double,
    val currentAdvance: Double = 0.0,
    val totalBonuses: Double = 0.0,
    val isActive: Boolean = true
)

@Entity(tableName = "worker_transactions")
data class WorkerTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workerId: Long,
    val workerName: String,
    val type: String,
    val amount: Double,
    val notes: String = "",
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "sync_conflicts")
data class SyncConflict(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityKey: String,
    val localSummary: String,
    val localUser: String,
    val localTime: String,
    val remoteSummary: String,
    val remoteUser: String,
    val remoteTime: String,
    val resolvedChoice: String = "",
    val isResolved: Boolean = false
)

@Entity(tableName = "audit_logs")
data class AuditLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opNumber: String,
    val opTime: String,
    val opDate: String,
    val userName: String,
    val deviceName: String,
    val operationType: String,
    val details: String,
    val syncStatus: String = "PENDING"
)

@Entity(tableName = "backup_records")
data class BackupRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val createdAt: String,
    val sizeBytes: Long,
    val recordCount: Int,
    val createdBy: String
)
