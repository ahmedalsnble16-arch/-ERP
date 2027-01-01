package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.AppUser
import com.example.data.db.AuditLogEntry
import com.example.data.model.ErpDepartment
import com.example.data.model.ModulePermission
import com.example.data.model.PermissionAction
import com.example.data.model.UserRole
import com.example.ui.components.AuditMetaBar
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoPill
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.PermissionBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.SyncStatusBadge
import com.example.ui.theme.ConflictBg
import com.example.ui.theme.ConflictRed
import com.example.ui.theme.SyncPendingAmber
import com.example.ui.theme.SyncPendingBg
import com.example.ui.theme.SyncedBg
import com.example.ui.theme.SyncedGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RolesPermissionsScreen(
    currentUser: AppUser,
    users: List<AppUser>,
    auditLogs: List<AuditLogEntry>,
    onCreateUser: (
        fullName: String,
        username: String,
        pin: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onUpdateUser: (
        target: AppUser,
        fullName: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean,
        newPin: String?,
        onResult: (Boolean, String) -> Unit
    ) -> Unit,
    onToggleActive: (AppUser) -> Unit
) {
    if (!currentUser.isGeneralManager) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateCard(
                title = "منطقة محمية للمدير العام فقط",
                subtitle = "إدارة المستخدمين وتحديد الصلاحيات والأدوار متاحة حصرياً لحساب المدير العام.",
                icon = Icons.Rounded.Lock
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<AppUser?>(null) }

    val activeUsersCount = users.count { it.isActive }
    val disabledUsersCount = users.count { !it.isActive }
    val securityLogs = auditLogs.filter {
        it.operationType.contains("صلاحيات") ||
            it.operationType.contains("مستخدم") ||
            it.operationType.contains("حساب") ||
            it.operationType.contains("دخول")
    }

    Scaffold(
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_user_fab")
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = "إضافة مستخدم جديد")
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
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("المستخدمون (${users.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("مصفوفة الأدوار", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("سجل الأمان", maxLines = 1) }
                )
            }

            when (selectedTab) {
                0 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                KpiMetricCard(
                                    title = "حسابات نشطة",
                                    value = "$activeUsersCount",
                                    subtitle = "من أصل ${users.size} مستخدم",
                                    icon = Icons.Rounded.AdminPanelSettings,
                                    tint = SyncedGreen,
                                    containerBg = SyncedBg,
                                    modifier = Modifier.weight(1f)
                                )
                                KpiMetricCard(
                                    title = "حسابات معطّلة",
                                    value = "$disabledUsersCount",
                                    subtitle = "تشفير SHA-256 مفعّل",
                                    icon = Icons.Rounded.Shield,
                                    tint = if (disabledUsersCount > 0) ConflictRed else MaterialTheme.colorScheme.primary,
                                    containerBg = if (disabledUsersCount > 0) ConflictBg else MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "تُخزّن رموز الدخول (PIN) بتشفير SHA-256 مع Salt عشوائي فريد لكل مستخدم داخل SQLite، مع قفل تلقائي بعد 5 محاولات خاطئة.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        item {
                            SectionHeader(
                                title = "إدارة المستخدمين والصلاحيات",
                                subtitle = "اضغط تعديل لتخصيص صلاحيات كل قسم أو إعادة تعيين رمز PIN"
                            )
                        }

                        items(users, key = { it.id }) { target ->
                            UserRoleCard(
                                user = target,
                                isSelf = target.id == currentUser.id,
                                onEdit = { editingUser = target },
                                onToggleActive = { onToggleActive(target) }
                            )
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
                            SectionHeader(
                                title = "مصفوفة صلاحيات الأدوار القياسية",
                                subtitle = "مرجع سريع للأقسام المسموحة والمحجوبة لكل دور حسب الوثيقة (1)"
                            )
                        }
                        items(UserRole.entries.filter { it != UserRole.CUSTOM }) { role ->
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
                                        Text(
                                            text = role.titleAr,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        InfoPill(
                                            text = "${role.defaultPermissions.size} صلاحية",
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                    Text(
                                        text = role.descriptionAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ErpDepartment.entries.forEach { dept ->
                                            val hasAccess = role.defaultPermissions.any { it.department == dept }
                                            PermissionBadge(
                                                allowed = hasAccess,
                                                label = dept.titleAr
                                            )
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
                                title = "سجل الأمان وتعديلات الصلاحيات",
                                subtitle = "توثيق غير قابل للحذف لكل إضافة أو تعديل أو دخول"
                            )
                        }
                        if (securityLogs.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    title = "لا توجد أحداث أمنية بعد",
                                    subtitle = "ستظهر هنا عمليات إضافة المستخدمين وتغيير الصلاحيات.",
                                    icon = Icons.Rounded.Security
                                )
                            }
                        } else {
                            items(securityLogs) { entry ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = entry.operationType,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            SyncStatusBadge(statusName = entry.syncStatus)
                                        }
                                        Text(
                                            text = entry.details,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${entry.opNumber} • ${entry.opDate} ${entry.opTime} • ${entry.userName}",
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
    }

    if (showAddDialog) {
        UserEditorDialog(
            existingUser = null,
            isSelf = false,
            onDismiss = { showAddDialog = false },
            onSave = { fullName, username, pin, role, perms, isActive, onResult ->
                onCreateUser(fullName, username, pin, role, perms, isActive) { ok, msg ->
                    onResult(ok, msg)
                    if (ok) showAddDialog = false
                }
            }
        )
    }

    editingUser?.let { target ->
        UserEditorDialog(
            existingUser = target,
            isSelf = target.id == currentUser.id,
            onDismiss = { editingUser = null },
            onSave = { fullName, _, newPin, role, perms, isActive, onResult ->
                onUpdateUser(
                    target,
                    fullName,
                    role,
                    perms,
                    isActive,
                    newPin.ifBlank { null }
                ) { ok, msg ->
                    onResult(ok, msg)
                    if (ok) editingUser = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserRoleCard(
    user: AppUser,
    isSelf: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("user_card_${user.username}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (!user.isActive) ConflictRed.copy(alpha = 0.35f)
            else if (isSelf) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (user.isActive) MaterialTheme.colorScheme.primaryContainer
                                else ConflictBg,
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = user.fullName.take(2),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (user.isActive) MaterialTheme.colorScheme.primary else ConflictRed
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = user.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isSelf) {
                                InfoPill(
                                    text = "أنت",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Text(
                            text = "${user.roleEnum.titleAr}  •  @${user.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                InfoPill(
                    text = if (user.isActive) "نشط" else "معطّل",
                    containerColor = if (user.isActive) SyncedBg else ConflictBg,
                    contentColor = if (user.isActive) SyncedGreen else ConflictRed,
                    icon = if (user.isActive) Icons.Rounded.CheckCircle else Icons.Rounded.Block
                )
            }

            // Allowed departments summary
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ErpDepartment.entries.forEach { dept ->
                    val hasView = user.hasDepartmentView(dept)
                    val countInDept = user.permissions.count { it.department == dept }
                    val label = if (hasView) "${dept.titleAr} ($countInDept)" else "${dept.titleAr} (محجوب)"
                    PermissionBadge(allowed = hasView, label = label)
                }
            }

            AuditMetaBar(
                opNumber = user.opNumber,
                opDate = user.opDate,
                opTime = user.opTime,
                userName = user.createdBy,
                deviceName = user.deviceName,
                syncStatus = user.syncStatus
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("edit_user_${user.username}"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تعديل الصلاحيات")
                }
                if (!isSelf) {
                    TextButton(
                        onClick = onToggleActive,
                        modifier = Modifier.testTag("toggle_user_${user.username}")
                    ) {
                        Text(
                            text = if (user.isActive) "تعطيل" else "تفعيل",
                            color = if (user.isActive) ConflictRed else SyncedGreen
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserEditorDialog(
    existingUser: AppUser?,
    isSelf: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        username: String,
        pin: String,
        role: UserRole,
        permissions: Set<ModulePermission>,
        isActive: Boolean,
        onResult: (Boolean, String) -> Unit
    ) -> Unit
) {
    val isEditing = existingUser != null
    var fullName by remember { mutableStateOf(existingUser?.fullName.orEmpty()) }
    var username by remember { mutableStateOf(existingUser?.username.orEmpty()) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var selectedRole by remember { mutableStateOf(existingUser?.roleEnum ?: UserRole.CUSTOM) }
    var selectedPerms by remember {
        mutableStateOf(existingUser?.permissions ?: setOf(ModulePermission.SHOWROOM_VIEW))
    }
    var isActive by remember { mutableStateOf(existingUser?.isActive ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isEditing) Icons.Rounded.Security else Icons.Rounded.PersonAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isEditing) "تعديل الصلاحيات: ${existingUser?.username}" else "إضافة مستخدم جديد",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("الاسم الكامل") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_user_fullname")
                )

                if (!isEditing) {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().filter { c -> c.isLetterOrDigit() || c == '_' || c == '.' }; errorMsg = null },
                        label = { Text("اسم المستخدم (حروف إنجليزية/أرقام)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_user_username")
                    )
                }

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) { pin = it; errorMsg = null } },
                    label = {
                        Text(if (isEditing) "رمز PIN جديد (اختياري للتغيير)" else "رمز الدخول السري PIN (4-8 أرقام)")
                    },
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                if (showPin) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "إظهار أو إخفاء الرمز"
                            )
                        }
                    },
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_user_pin")
                )

                if (!isEditing || pin.isNotEmpty()) {
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 8 && it.all { c -> c.isDigit() }) { confirmPin = it; errorMsg = null } },
                        label = { Text("تأكيد رمز الدخول PIN") },
                        visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_user_pin_confirm")
                    )
                }

                HorizontalDivider()

                // Role Preset Picker
                Text(
                    text = "اختيار الدور الوظيفي (قالب صلاحيات جاهز):",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRole.entries.forEach { role ->
                        val enabled = !(isSelf && role != UserRole.GENERAL_MANAGER)
                        FilterChip(
                            selected = selectedRole == role,
                            enabled = enabled,
                            onClick = {
                                selectedRole = role
                                if (role != UserRole.CUSTOM) {
                                    selectedPerms = role.defaultPermissions
                                }
                            },
                            label = { Text(role.titleAr, maxLines = 1) }
                        )
                    }
                }
                Text(
                    text = selectedRole.descriptionAr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Granular Department Permission Matrix
                Text(
                    text = "تحديد الصلاحيات التفصيلية لكل قسم (${selectedPerms.size} من ${ModulePermission.entries.size}):",
                    style = MaterialTheme.typography.titleSmall
                )

                ErpDepartment.entries.forEach { dept ->
                    val deptPerms = ModulePermission.byDepartment(dept)
                    val allSelected = deptPerms.all { selectedPerms.contains(it) }
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dept.titleAr,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                TextButton(
                                    enabled = selectedRole != UserRole.GENERAL_MANAGER,
                                    onClick = {
                                        selectedRole = UserRole.CUSTOM
                                        selectedPerms = if (allSelected) {
                                            selectedPerms - deptPerms.toSet()
                                        } else {
                                            selectedPerms + deptPerms.toSet()
                                        }
                                    }
                                ) {
                                    Text(if (allSelected) "إلغاء الكل" else "تحديد الكل", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                deptPerms.forEach { perm ->
                                    val checked = selectedRole == UserRole.GENERAL_MANAGER || selectedPerms.contains(perm)
                                    FilterChip(
                                        selected = checked,
                                        enabled = selectedRole != UserRole.GENERAL_MANAGER,
                                        onClick = {
                                            selectedRole = UserRole.CUSTOM
                                            val updated = selectedPerms.toMutableSet()
                                            if (checked) {
                                                updated.remove(perm)
                                                // If VIEW is unchecked, clear dependent actions in same dept
                                                if (perm.action == PermissionAction.VIEW) {
                                                    updated.removeAll(deptPerms.toSet())
                                                }
                                            } else {
                                                updated.add(perm)
                                                // Auto-grant VIEW when granting CREATE/EDIT/APPROVE
                                                if (perm.action != PermissionAction.VIEW) {
                                                    deptPerms.firstOrNull { it.action == PermissionAction.VIEW }?.let { updated.add(it) }
                                                }
                                            }
                                            selectedPerms = updated
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = SyncedBg,
                                            selectedLabelColor = SyncedGreen
                                        ),
                                        label = {
                                            Text(perm.action.labelAr, style = MaterialTheme.typography.labelSmall)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Active Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("حالة الحساب", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (isActive) "نشط ويمكنه تسجيل الدخول" else "معطّل وممنوع من الدخول",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isActive,
                        enabled = !isSelf,
                        onCheckedChange = { isActive = it }
                    )
                }

                AnimatedVisibility(visible = errorMsg != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                modifier = Modifier.testTag("dialog_user_save_btn"),
                onClick = {
                    if (!isEditing && pin.length < 4) {
                        errorMsg = "يرجى إدخال رمز PIN مكوّن من 4 أرقام على الأقل."
                        return@Button
                    }
                    if ((!isEditing || pin.isNotEmpty()) && pin != confirmPin) {
                        errorMsg = "تأكيد رمز PIN غير متطابق."
                        return@Button
                    }
                    if (selectedRole != UserRole.GENERAL_MANAGER && selectedPerms.isEmpty()) {
                        errorMsg = "يرجى منح صلاحية واحدة على الأقل أو اختيار قالب دور."
                        return@Button
                    }
                    onSave(fullName, username, pin, selectedRole, selectedPerms, isActive) { ok, msg ->
                        if (!ok) errorMsg = msg
                    }
                }
            ) {
                Text(if (isEditing) "حفظ الصلاحيات" else "إضافة المستخدم")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}
