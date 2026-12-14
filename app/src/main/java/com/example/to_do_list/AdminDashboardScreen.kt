package com.example.to_do_list

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.*

private data class FirestoreUserDoc(
    val uid: String,
    val name: String,
    val email: String,
    val role: String
)

private data class UserStreakDoc(
    val uid: String,
    val streakDays: Int
)

data class UserProgressSummary(
    val uid: String,
    val name: String,
    val email: String,
    val role: String,
    val totalTasks: Int,
    val completedTasks: Int,
    val streakDays: Int,
    val tasks: List<Task>
) {
    val completionRate: Int
        get() = if (totalTasks > 0) (completedTasks * 100) / totalTasks else 0
}

@Composable
fun AdminDashboardScreen(
    adminEmail: String,
    isTetTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    val rawUsersList = remember { mutableStateListOf<FirestoreUserDoc>() }
    val allTasksList = remember { mutableStateListOf<Task>() }
    val streakDocsList = remember { mutableStateListOf<UserStreakDoc>() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Tổng quan, 1: Thống kê, 2: Người dùng
    var searchQuery by remember { mutableStateOf("") }
    var selectedUserForDetail by remember { mutableStateOf<UserProgressSummary?>(null) }
    var userToDelete by remember { mutableStateOf<UserProgressSummary?>(null) }
    var userToEdit by remember { mutableStateOf<UserProgressSummary?>(null) }
    var showSyncOldUserDialog by remember { mutableStateOf(false) }

    // Bảng màu tối giản hiện đại (Monochrome Clean UI)
    val bgLight = Color(0xFFF8FAFC)
    val cardWhite = Color.White
    val darkPrimary = Color(0xFF111827)
    val textPrimary = Color(0xFF0F172A)
    val textMuted = Color(0xFF64748B)
    val borderLight = Color(0xFFE2E8F0)
    val accentGreen = Color(0xFF10B981)
    val accentBlue = Color(0xFF3B82F6)
    val accentPink = Color(0xFFEC4899)

    DisposableEffect(Unit) {
        val sub = db.collection("users").addSnapshotListener { snap, _ ->
            if (snap != null) {
                rawUsersList.clear()
                for (doc in snap.documents) {
                    rawUsersList.add(
                        FirestoreUserDoc(
                            uid = doc.id,
                            name = doc.getString("name") ?: "",
                            email = doc.getString("email") ?: "",
                            role = doc.getString("role") ?: "user"
                        )
                    )
                }
            }
        }
        onDispose { sub.remove() }
    }

    DisposableEffect(Unit) {
        val sub = db.collection("tasks").addSnapshotListener { snap, _ ->
            if (snap != null) {
                val loaded = snap.documents.map { doc ->
                    Task(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        description = doc.getString("description") ?: "",
                        priority = doc.getString("priority") ?: "Trung bình",
                        isCompleted = doc.getBoolean("isCompleted") ?: false,
                        userId = doc.getString("userId") ?: "",
                        createdAt = doc.getLong("createdAt") ?: 0L,
                        completedAt = doc.getLong("completedAt") ?: 0L,
                        dateCreatedStr = doc.getString("dateCreatedStr") ?: ""
                    )
                }.sortedByDescending { it.createdAt }
                allTasksList.clear()
                allTasksList.addAll(loaded)
            }
        }
        onDispose { sub.remove() }
    }

    DisposableEffect(Unit) {
        val sub = db.collection("user_streaks").addSnapshotListener { snap, _ ->
            if (snap != null) {
                streakDocsList.clear()
                for (doc in snap.documents) {
                    @Suppress("UNCHECKED_CAST")
                    val dates = doc.get("completedDates") as? List<String>
                    streakDocsList.add(
                        UserStreakDoc(
                            uid = doc.id,
                            streakDays = dates?.size ?: 0
                        )
                    )
                }
            }
        }
        onDispose { sub.remove() }
    }

    val adminUids = rawUsersList.filter { it.role == "admin" }.map { it.uid }.toSet()
    val userUids = rawUsersList.filter { it.role != "admin" }.map { it.uid }
    val taskUids = allTasksList.map { it.userId }.filter { it.isNotBlank() && it !in adminUids }
    val streakUids = streakDocsList.map { it.uid }.filter { it !in adminUids }
    val allDistinctUids = (userUids + taskUids + streakUids).distinct()

    val userSummaries = allDistinctUids.map { uid ->
        val info = rawUsersList.find { it.uid == uid }
        val userTasks = allTasksList.filter { it.userId == uid }
        val completed = userTasks.count { it.isCompleted }
        val streakCount = streakDocsList.find { it.uid == uid }?.streakDays ?: 0

        val email = info?.email?.takeIf { it.isNotBlank() } ?: "Chưa đồng bộ (${uid.take(6)}...)"
        val name = info?.name?.takeIf { it.isNotBlank() }
            ?: if (email.contains("@")) email.substringBefore("@") else "User #${uid.take(5)}"

        UserProgressSummary(
            uid = uid,
            name = name,
            email = email,
            role = "user",
            totalTasks = userTasks.size,
            completedTasks = completed,
            streakDays = streakCount,
            tasks = userTasks
        )
    }.sortedByDescending { it.totalTasks }

    val filteredUsers = if (searchQuery.isBlank()) {
        userSummaries
    } else {
        userSummaries.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.email.contains(searchQuery, ignoreCase = true) ||
                    it.uid.contains(searchQuery, ignoreCase = true)
        }
    }

    val userOnlyTasks = allTasksList.filter { it.userId !in adminUids }
    val totalSystemTasks = userOnlyTasks.size
    val completedSystemTasks = userOnlyTasks.count { it.isCompleted }
    val pendingSystemTasks = totalSystemTasks - completedSystemTasks
    val systemCompletionRate = if (totalSystemTasks > 0) (completedSystemTasks * 100) / totalSystemTasks else 0

    // Dữ liệu biểu đồ 7 ngày gần nhất
    val last7DaysStats = remember(userOnlyTasks) {
        val vnTz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        val sdfKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = vnTz }
        val sdfLabel = SimpleDateFormat("dd/MM", Locale.getDefault()).apply { timeZone = vnTz }
        val cal = Calendar.getInstance(vnTz)
        cal.add(Calendar.DAY_OF_MONTH, -6)

        val list = mutableListOf<Triple<String, Int, Int>>() // Label, Created, Completed
        for (i in 0..6) {
            val key = sdfKey.format(cal.time)
            val label = sdfLabel.format(cal.time)
            val dayTasks = userOnlyTasks.filter { it.dateCreatedStr == key }
            list.add(Triple(label, dayTasks.size, dayTasks.count { it.isCompleted }))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    // Dialog xem chi tiết công việc của user
    selectedUserForDetail?.let { targetUser ->
        UserProgressDetailDialog(
            user = targetUser,
            onDismiss = { selectedUserForDetail = null }
        )
    }

    // Dialog sửa thông tin user cũ
    userToEdit?.let { targetUser ->
        var editName by remember { mutableStateOf(if (targetUser.name.startsWith("User #")) "" else targetUser.name) }
        var editEmail by remember { mutableStateOf(if (targetUser.email.contains("@")) targetUser.email else "") }

        AlertDialog(
            onDismissRequest = { userToEdit = null },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            title = { Text("Cập nhật hồ sơ User", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("UID: ${targetUser.uid}", fontSize = 11.sp, color = textMuted)
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Tên hiển thị") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editEmail,
                        onValueChange = { editEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val data = hashMapOf(
                            "uid" to targetUser.uid,
                            "name" to editName.trim().ifBlank { editEmail.substringBefore("@") },
                            "email" to editEmail.trim(),
                            "role" to "user"
                        )
                        db.collection("users").document(targetUser.uid).set(data, SetOptions.merge())
                            .addOnSuccessListener {
                                Toast.makeText(context, "Đã cập nhật!", Toast.LENGTH_SHORT).show()
                                userToEdit = null
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = darkPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Lưu", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToEdit = null }) {
                    Text("Hủy", color = textMuted)
                }
            }
        )
    }

    // Dialog đồng bộ thêm user cũ
    if (showSyncOldUserDialog) {
        var inputUid by remember { mutableStateOf("") }
        var inputEmail by remember { mutableStateOf("") }
        var inputName by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSyncOldUserDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            title = { Text("Đồng bộ User từ Auth", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Nhập UID và Email từ Firebase Authentication:", fontSize = 12.sp, color = textMuted)
                    OutlinedTextField(
                        value = inputUid,
                        onValueChange = { inputUid = it },
                        label = { Text("User UID *") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = inputEmail,
                        onValueChange = { inputEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = inputName,
                        onValueChange = { inputName = it },
                        label = { Text("Tên hiển thị") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = inputUid.trim().isNotEmpty(),
                    onClick = {
                        val cleanUid = inputUid.trim()
                        val cleanEmail = inputEmail.trim()
                        val cleanName = inputName.trim().ifBlank {
                            if (cleanEmail.contains("@")) cleanEmail.substringBefore("@") else "User #${cleanUid.take(5)}"
                        }
                        val data = hashMapOf(
                            "uid" to cleanUid,
                            "name" to cleanName,
                            "email" to cleanEmail,
                            "role" to "user",
                            "createdAt" to System.currentTimeMillis()
                        )
                        db.collection("users").document(cleanUid).set(data, SetOptions.merge())
                            .addOnSuccessListener {
                                Toast.makeText(context, "Đã đồng bộ $cleanName!", Toast.LENGTH_SHORT).show()
                                showSyncOldUserDialog = false
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = darkPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Thêm", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSyncOldUserDialog = false }) {
                    Text("Hủy", color = textMuted)
                }
            }
        )
    }

    // Dialog xác nhận xóa user
    userToDelete?.let { targetUser ->
        AlertDialog(
            onDismissRequest = { userToDelete = null },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            title = { Text("Xóa tài khoản này?", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color(0xFFDC2626)) },
            text = {
                Text(
                    "Toàn bộ hồ sơ và ${targetUser.totalTasks} công việc của \"${targetUser.name}\" sẽ bị xóa vĩnh viễn khỏi hệ thống.",
                    fontSize = 13.sp,
                    color = textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        db.collection("users").document(targetUser.uid).delete()
                        db.collection("user_streaks").document(targetUser.uid).delete()
                        targetUser.tasks.forEach { task ->
                            if (task.id.isNotBlank()) db.collection("tasks").document(task.id).delete()
                        }
                        Toast.makeText(context, "Đã xóa ${targetUser.name}", Toast.LENGTH_SHORT).show()
                        userToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Xóa vĩnh viễn", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { userToDelete = null }) {
                    Text("Hủy", color = textMuted)
                }
            }
        )
    }

    Scaffold(
        containerColor = bgLight,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp,
                modifier = Modifier.height(68.dp)
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "Tổng quan", modifier = Modifier.size(22.dp)) },
                    label = { Text("Tổng quan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = darkPrimary,
                        selectedTextColor = darkPrimary,
                        indicatorColor = Color(0xFFF1F5F9),
                        unselectedIconColor = textMuted,
                        unselectedTextColor = textMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Rounded.Analytics, contentDescription = "Thống kê", modifier = Modifier.size(22.dp)) },
                    label = { Text("Thống kê", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = darkPrimary,
                        selectedTextColor = darkPrimary,
                        indicatorColor = Color(0xFFF1F5F9),
                        unselectedIconColor = textMuted,
                        unselectedTextColor = textMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Rounded.People, contentDescription = "Người dùng", modifier = Modifier.size(22.dp)) },
                    label = { Text("Người dùng", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = darkPrimary,
                        selectedTextColor = darkPrimary,
                        indicatorColor = Color(0xFFF1F5F9),
                        unselectedIconColor = textMuted,
                        unselectedTextColor = textMuted
                    )
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp)
        ) {
            // Top Header tối giản giống mẫu Dashboard
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = when (selectedTab) {
                                0 -> "Dashboard"
                                1 -> "Analytics"
                                else -> "Users"
                            },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = adminEmail,
                            fontSize = 12.sp,
                            color = textMuted
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(darkPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("AD", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        IconButton(
                            onClick = onLogout,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = "Đăng xuất",
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // TAB 0: TỔNG QUAN (4 thẻ Bento đen/trắng + Biểu đồ tuần + Top User)
            if (selectedTab == 0) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Thẻ đen nổi bật giống mẫu
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(18.dp),
                                color = darkPrimary
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("$systemCompletionRate%", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text("Tỷ lệ hoàn thành", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("0%", fontSize = 10.sp, color = Color(0xFF9CA3AF))
                                        Text("$systemCompletionRate%", fontSize = 10.sp, color = Color.White)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { (systemCompletionRate / 100f).coerceIn(0f, 1f) },
                                        color = Color.White,
                                        trackColor = Color(0xFF374151),
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }

                            // Thẻ trắng 2
                            CleanBentoStatCard(
                                value = "${userSummaries.size}",
                                label = "Tổng người dùng",
                                progress = if (userSummaries.isNotEmpty()) 1f else 0f,
                                barColor = accentBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CleanBentoStatCard(
                                value = "$completedSystemTasks",
                                label = "Việc đã xong",
                                progress = if (totalSystemTasks > 0) completedSystemTasks.toFloat() / totalSystemTasks else 0f,
                                barColor = accentGreen,
                                modifier = Modifier.weight(1f)
                            )
                            CleanBentoStatCard(
                                value = "$pendingSystemTasks",
                                label = "Việc đang chờ",
                                progress = if (totalSystemTasks > 0) pendingSystemTasks.toFloat() / totalSystemTasks else 0f,
                                barColor = accentPink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Biểu đồ hoạt động 7 ngày
                item {
                    WeeklyBarChartCard(
                        data = last7DaysStats,
                        darkPrimary = darkPrimary,
                        accentPink = accentPink,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        borderLight = borderLight
                    )
                }

                // Danh sách nhanh người dùng gần đây
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Người dùng tích cực", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                        TextButton(onClick = { selectedTab = 2 }) {
                            Text("Xem tất cả →", fontSize = 12.sp, color = textMuted)
                        }
                    }
                }

                items(userSummaries.take(3), key = { it.uid }) { user ->
                    MinimalUserRowCard(
                        user = user,
                        onClick = { selectedUserForDetail = user },
                        onEdit = { userToEdit = user },
                        onDelete = { userToDelete = user }
                    )
                }
            }

            // TAB 1: THỐNG KÊ CHI TIẾT (Analytics)
            if (selectedTab == 1) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = cardWhite,
                            border = BorderStroke(1.dp, borderLight)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Icon(Icons.Outlined.TaskAlt, contentDescription = null, tint = textPrimary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("$totalSystemTasks", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text("Tổng công việc tạo", fontSize = 12.sp, color = textMuted)
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = cardWhite,
                            border = BorderStroke(1.dp, borderLight)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Icon(Icons.Outlined.LocalFireDepartment, contentDescription = null, tint = accentPink, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                val totalStreaks = userSummaries.sumOf { it.streakDays }
                                Text("$totalStreaks", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                Text("Tổng ngày đạt 100%", fontSize = 12.sp, color = textMuted)
                            }
                        }
                    }
                }

                item {
                    WeeklyBarChartCard(
                        data = last7DaysStats,
                        darkPrimary = darkPrimary,
                        accentPink = accentPink,
                        textPrimary = textPrimary,
                        textMuted = textMuted,
                        borderLight = borderLight
                    )
                }

                item {
                    Text("Bảng xếp hạng hiệu suất", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                }

                items(userSummaries.sortedByDescending { it.completionRate }, key = { "rank_${it.uid}" }) { user ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { selectedUserForDetail = user },
                        shape = RoundedCornerShape(14.dp),
                        color = cardWhite,
                        border = BorderStroke(1.dp, borderLight)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0xFFF1F5F9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(user.name.take(2).uppercase(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = textPrimary)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = textPrimary)
                                Text("${user.completedTasks}/${user.totalTasks} việc • ${user.streakDays} ngày streak", fontSize = 11.sp, color = textMuted)
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (user.completionRate >= 80) Color(0xFFDCFCE7) else Color(0xFFF1F5F9)
                            ) {
                                Text(
                                    text = "${user.completionRate}%",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (user.completionRate >= 80) Color(0xFF15803D) else textPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // TAB 2: DANH SÁCH & QUẢN LÝ NGƯỜI DÙNG
            if (selectedTab == 2) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Danh sách (${filteredUsers.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                            Surface(
                                onClick = { showSyncOldUserDialog = true },
                                shape = RoundedCornerShape(8.dp),
                                color = darkPrimary
                            ) {
                                Text(
                                    text = "+ Đồng bộ User cũ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Tìm tên, email hoặc UID...", fontSize = 13.sp, color = textMuted) },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = textMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = darkPrimary,
                                unfocusedBorderColor = borderLight
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                items(filteredUsers, key = { "manage_${it.uid}" }) { user ->
                    MinimalUserRowCard(
                        user = user,
                        onClick = { selectedUserForDetail = user },
                        onEdit = { userToEdit = user },
                        onDelete = { userToDelete = user }
                    )
                }
            }
        }
    }
}

@Composable
private fun CleanBentoStatCard(
    value: String,
    label: String,
    progress: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val pct = (progress * 100).toInt().coerceIn(0, 100)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Text(label, fontSize = 12.sp, color = Color(0xFF64748B))
            Spacer(modifier = Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("0%", fontSize = 10.sp, color = Color(0xFF94A3B8))
                Text("$pct%", fontSize = 10.sp, color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = barColor,
                trackColor = barColor.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    data: List<Triple<String, Int, Int>>,
    darkPrimary: Color,
    accentPink: Color,
    textPrimary: Color,
    textMuted: Color,
    borderLight: Color
) {
    val maxVal = (data.maxOfOrNull { maxOf(it.second, it.third) } ?: 1).coerceAtLeast(1)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, borderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tiến độ 7 ngày qua", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(darkPrimary))
                        Spacer(Modifier.width(4.dp))
                        Text("Tạo mới", fontSize = 10.sp, color = textMuted)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(accentPink))
                        Spacer(Modifier.width(4.dp))
                        Text("Hoàn thành", fontSize = 10.sp, color = textMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                val barGroupWidth = size.width / data.size
                val barWidth = (barGroupWidth * 0.24f).coerceAtMost(14.dp.toPx())

                data.forEachIndexed { idx, (_, created, completed) ->
                    val centerX = barGroupWidth * idx + barGroupWidth / 2f
                    val createdH = (created.toFloat() / maxVal) * (size.height - 10.dp.toPx())
                    val completedH = (completed.toFloat() / maxVal) * (size.height - 10.dp.toPx())

                    // Cột tạo mới (đen)
                    drawRoundRect(
                        color = darkPrimary,
                        topLeft = Offset(centerX - barWidth - 2.dp.toPx(), size.height - createdH),
                        size = Size(barWidth, createdH.coerceAtLeast(4.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )

                    // Cột hoàn thành (hồng pastel)
                    drawRoundRect(
                        color = accentPink.copy(alpha = 0.7f),
                        topLeft = Offset(centerX + 2.dp.toPx(), size.height - completedH),
                        size = Size(barWidth, completedH.coerceAtLeast(4.dp.toPx())),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                data.forEach { (label, _, _) ->
                    Text(label, fontSize = 10.sp, color = textMuted)
                }
            }
        }
    }
}

@Composable
private fun MinimalUserRowCard(
    user: UserProgressSummary,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFF1F5F9)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.name.take(2).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF0F172A)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Sửa", tint = Color(0xFF64748B), modifier = Modifier.size(17.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${user.completedTasks}/${user.totalTasks} việc • ${user.streakDays} ngày streak",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B)
                )
                Text(
                    text = "${user.completionRate}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            LinearProgressIndicator(
                progress = { (user.completionRate / 100f).coerceIn(0f, 1f) },
                color = Color(0xFF111827),
                trackColor = Color(0xFFF1F5F9),
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
private fun UserProgressDetailDialog(
    user: UserProgressSummary,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = Color.White,
        title = {
            Column {
                Text(user.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Text(user.email, fontSize = 12.sp, color = Color(0xFF64748B))
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF8FAFC), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${user.totalTasks}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Tổng", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${user.completedTasks}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF10B981))
                            Text("Xong", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${user.completionRate}%", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Tỷ lệ", fontSize = 11.sp, color = Color(0xFF64748B))
                        }
                    }
                }

                if (user.tasks.isEmpty()) {
                    Text("Chưa có công việc nào.", fontSize = 12.sp, color = Color(0xFF94A3B8))
                } else {
                    user.tasks.forEach { task ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(if (task.isCompleted) "✓" else "○", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Text(
                                        text = "${task.dateCreatedStr.ifBlank { "Không rõ" }} • ${task.priority}",
                                        fontSize = 10.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Đóng", fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
            }
        }
    )
}