package com.example.data.model

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SyncStatus(val labelAr: String) {
    PENDING("بانتظار المزامنة"),
    SYNCED("متزامن"),
    CONFLICT("تعارض")
}

enum class ErpDepartment(
    val titleAr: String,
    val subtitleAr: String
) {
    PRODUCTION("الإنتاج", "خطة الإنتاج، المواد الخام المطلوبة، التالف، كشف المقارنة"),
    WAREHOUSE("المخازن", "مخزن الإنتاج، المواد الخام، الجرد، التحويلات"),
    SHOWROOM("المعرض", "المبيعات، المرتجعات، المصروفات، التحصيل، كشف الحساب"),
    ACCOUNTING("المحاسبة والخزنة", "القبض، الصرف، اليومية، التقارير المالية والأرباح"),
    DISTRIBUTORS("الموزعين", "تحميل السيارات، المرتجعات، التحصيل، كشف كل موزع"),
    WORKERS("العمال", "العمال، السلف، البرانيات، الرواتب، كشف الحساب")
}

enum class PermissionAction(val labelAr: String) {
    VIEW("عرض"),
    CREATE("إضافة"),
    EDIT("تعديل"),
    APPROVE("اعتماد")
}

enum class ModulePermission(
    val department: ErpDepartment,
    val action: PermissionAction,
    val labelAr: String
) {
    PROD_VIEW(ErpDepartment.PRODUCTION, PermissionAction.VIEW, "عرض الإنتاج"),
    PROD_CREATE(ErpDepartment.PRODUCTION, PermissionAction.CREATE, "تسجيل إنتاج وتالف"),
    PROD_EDIT(ErpDepartment.PRODUCTION, PermissionAction.EDIT, "تعديل خطة الإنتاج"),
    PROD_APPROVE(ErpDepartment.PRODUCTION, PermissionAction.APPROVE, "اعتماد كشف المقارنة"),

    WH_VIEW(ErpDepartment.WAREHOUSE, PermissionAction.VIEW, "عرض المخازن"),
    WH_CREATE(ErpDepartment.WAREHOUSE, PermissionAction.CREATE, "إضافة أصناف ومواد"),
    WH_EDIT(ErpDepartment.WAREHOUSE, PermissionAction.EDIT, "الجرد والتحويل"),
    WH_APPROVE(ErpDepartment.WAREHOUSE, PermissionAction.APPROVE, "اعتماد الجرد"),

    SHOWROOM_VIEW(ErpDepartment.SHOWROOM, PermissionAction.VIEW, "عرض المعرض"),
    SHOWROOM_CREATE(ErpDepartment.SHOWROOM, PermissionAction.CREATE, "مبيعات ومرتجعات"),
    SHOWROOM_EDIT(ErpDepartment.SHOWROOM, PermissionAction.EDIT, "مصروفات وتحويل للخزنة"),
    SHOWROOM_APPROVE(ErpDepartment.SHOWROOM, PermissionAction.APPROVE, "اعتماد حساب المعرض"),

    ACC_VIEW(ErpDepartment.ACCOUNTING, PermissionAction.VIEW, "عرض الخزنة والمحاسبة"),
    ACC_CREATE(ErpDepartment.ACCOUNTING, PermissionAction.CREATE, "سند قبض وصرف"),
    ACC_EDIT(ErpDepartment.ACCOUNTING, PermissionAction.EDIT, "تعديل القيود"),
    ACC_APPROVE(ErpDepartment.ACCOUNTING, PermissionAction.APPROVE, "اعتماد التقارير والأرباح"),

    DIST_VIEW(ErpDepartment.DISTRIBUTORS, PermissionAction.VIEW, "عرض الموزعين"),
    DIST_CREATE(ErpDepartment.DISTRIBUTORS, PermissionAction.CREATE, "تحميل سيارة ومرتجع"),
    DIST_EDIT(ErpDepartment.DISTRIBUTORS, PermissionAction.EDIT, "تحصيل وتعديل بيانات"),
    DIST_APPROVE(ErpDepartment.DISTRIBUTORS, PermissionAction.APPROVE, "اعتماد كشف الموزع"),

    WORKERS_VIEW(ErpDepartment.WORKERS, PermissionAction.VIEW, "عرض العمال"),
    WORKERS_CREATE(ErpDepartment.WORKERS, PermissionAction.CREATE, "سلفة وبرانية وراتب"),
    WORKERS_EDIT(ErpDepartment.WORKERS, PermissionAction.EDIT, "تعديل بيانات العامل"),
    WORKERS_APPROVE(ErpDepartment.WORKERS, PermissionAction.APPROVE, "اعتماد مسير الرواتب");

    companion object {
        fun byDepartment(dept: ErpDepartment): List<ModulePermission> =
            entries.filter { it.department == dept }

        fun fromCsv(csv: String): Set<ModulePermission> {
            if (csv.isBlank()) return emptySet()
            return csv.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .toSet()
        }

        fun toCsv(perms: Set<ModulePermission>): String =
            perms.sortedBy { it.ordinal }.joinToString(",") { it.name }
    }
}

enum class UserRole(
    val titleAr: String,
    val descriptionAr: String,
    val defaultPermissions: Set<ModulePermission>
) {
    GENERAL_MANAGER(
        titleAr = "المدير العام",
        descriptionAr = "كامل الصلاحيات، إدارة المستخدمين، المزامنة، النسخ الاحتياطي، اعتماد التقارير",
        defaultPermissions = ModulePermission.entries.toSet()
    ),
    PRODUCTION_MANAGER(
        titleAr = "مدير الإنتاج",
        descriptionAr = "الإنتاج وخطته والمواد المطلوبة والتالف وكشف المقارنة فقط",
        defaultPermissions = setOf(
            ModulePermission.PROD_VIEW,
            ModulePermission.PROD_CREATE,
            ModulePermission.PROD_EDIT,
            ModulePermission.PROD_APPROVE
        )
    ),
    WAREHOUSE_MANAGER(
        titleAr = "مدير المخزن",
        descriptionAr = "مخزن الإنتاج والمواد الخام والجرد والتحويل للمعرض والموزعين فقط",
        defaultPermissions = setOf(
            ModulePermission.WH_VIEW,
            ModulePermission.WH_CREATE,
            ModulePermission.WH_EDIT,
            ModulePermission.WH_APPROVE
        )
    ),
    SHOWROOM_ACCOUNTANT(
        titleAr = "محاسب المعرض",
        descriptionAr = "مبيعات المعرض ومرتجعاته ومصروفاته والتحصيل وكشف حسابه فقط",
        defaultPermissions = setOf(
            ModulePermission.SHOWROOM_VIEW,
            ModulePermission.SHOWROOM_CREATE,
            ModulePermission.SHOWROOM_EDIT
        )
    ),
    TREASURY_ACCOUNTANT(
        titleAr = "محاسب الخزنة",
        descriptionAr = "القبض والصرف واليومية والتقارير المالية فقط",
        defaultPermissions = setOf(
            ModulePermission.ACC_VIEW,
            ModulePermission.ACC_CREATE,
            ModulePermission.ACC_EDIT
        )
    ),
    DISTRIBUTOR_MANAGER(
        titleAr = "مسؤول الموزعين",
        descriptionAr = "تحميل السيارات والمرتجعات والتحصيل وكشف حساب كل موزع فقط",
        defaultPermissions = setOf(
            ModulePermission.DIST_VIEW,
            ModulePermission.DIST_CREATE,
            ModulePermission.DIST_EDIT
        )
    ),
    WORKER_MANAGER(
        titleAr = "مسؤول العمال",
        descriptionAr = "العمال والسلف والبرانيات والرواتب وكشف الحساب فقط",
        defaultPermissions = setOf(
            ModulePermission.WORKERS_VIEW,
            ModulePermission.WORKERS_CREATE,
            ModulePermission.WORKERS_EDIT
        )
    ),
    CUSTOM(
        titleAr = "صلاحية مخصصة",
        descriptionAr = "تحديد مخصص لصلاحيات كل قسم بواسطة المدير العام",
        defaultPermissions = emptySet()
    )
}

enum class WarehouseType(val titleAr: String) {
    RAW_MATERIALS("مخزن المواد الخام"),
    FINISHED_GOODS("مخزن الإنتاج")
}

enum class ShowroomOpType(val labelAr: String) {
    SALE("بيع معرض"),
    RETURN("مرتجع معرض"),
    EXPENSE("مصروف معرض"),
    COLLECTION("تحصيل"),
    DEPOSIT_TREASURY("توريد للخزنة")
}

enum class DistributorOpType(val labelAr: String) {
    VEHICLE_LOAD("تحميل سيارة"),
    SALE("مبيعات موزع"),
    RETURN("مرتجع"),
    COLLECTION("تحصيل")
}

enum class TreasuryVoucherType(val labelAr: String) {
    RECEIPT("سند قبض"),
    PAYMENT("سند صرف")
}

enum class WorkerOpType(val labelAr: String) {
    ADVANCE("سلفة"),
    BONUS("برانية"),
    SALARY("راتب")
}

enum class AppScreen(val route: String, val titleAr: String) {
    DASHBOARD("dashboard", "الرئيسية"),
    PRODUCTION("production", "الإنتاج"),
    WAREHOUSE("warehouse", "المخازن"),
    SHOWROOM("showroom", "المعرض"),
    DISTRIBUTORS("distributors", "الموزعين"),
    TREASURY("treasury", "الخزنة"),
    WORKERS("workers", "العمال"),
    USERS_ROLES("users_roles", "الصلاحيات"),
    REPORTS_SYNC("reports_sync", "المزامنة والتقارير")
}

object SecurityHelper {
    private const val ITERATIONS = 1200

    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        var digestBytes = "$saltHex:$pin:abulaith_erp".toByteArray(Charsets.UTF_8)
        val md = MessageDigest.getInstance("SHA-256")
        repeat(ITERATIONS) {
            md.reset()
            md.update(digestBytes)
            digestBytes = md.digest()
        }
        return digestBytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
        val actual = hashPin(pin, saltHex)
        return MessageDigest.isEqual(
            actual.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }

    fun isPinValid(pin: String): Boolean = pin.length in 4..8 && pin.all { it.isDigit() }
}

object DateTimeHelper {
    fun todayDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun nowTime(): String = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
    fun backupStamp(): String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}

fun formatMoney(value: Double): String {
    val rounded = kotlin.math.round(value * 100.0) / 100.0
    return if (rounded == rounded.toLong().toDouble()) {
        String.format(Locale.US, "%,d", rounded.toLong())
    } else {
        String.format(Locale.US, "%,.2f", rounded)
    }
}
