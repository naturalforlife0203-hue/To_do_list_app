package com.example.to_do_list

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    userId: String,
    userEmail: String,
    isTetTheme: Boolean,
    isMusicPlaying: Boolean,
    musicTrackTitle: String,
    availableTracks: List<String>,
    musicCurrentPosition: Int,
    musicDuration: Int,
    onToggleMusic: () -> Unit,
    onSelectTrack: (String) -> Unit,
    onSeekByOffset: (Int) -> Unit,
    onSeekMusic: (Int) -> Unit,
    onToggleTheme: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }

    val tasksList = remember { mutableStateListOf<Task>() }
    val completedDaysSet = remember { mutableStateListOf<String>() }

    // 0: Tổng quan | 1: Tiến trình | 2: Hồ sơ
    var selectedBottomTab by remember { mutableIntStateOf(0) }

    val vnTimeZone = remember { TimeZone.getTimeZone("Asia/Ho_Chi_Minh") }
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = vnTimeZone } }
    val todayStr = remember { sdf.format(Calendar.getInstance(vnTimeZone).time) }

    // weekOffset = 0: tuần hiện tại (T2 -> CN) | -1: tuần trước | +1: tuần sau
    var weekOffset by remember { mutableIntStateOf(0) }
    var selectedDayIndex by remember {
        mutableIntStateOf((Calendar.getInstance(vnTimeZone).get(Calendar.DAY_OF_WEEK) + 5) % 7)
    }

    var searchQuery by remember { mutableStateOf("") }
    var homeFilterStatus by remember { mutableIntStateOf(1) }

    // Modal Bottom Sheet thêm công việc
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var titleInput by remember { mutableStateOf("") }
    var descInput by remember { mutableStateOf("") }
    var priorityInput by remember { mutableStateOf("Trung bình") }
    var targetCreateDateStr by remember { mutableStateOf(todayStr) }

    var taskToEdit by remember { mutableStateOf<Task?>(null) }
    var taskToDelete by remember { mutableStateOf<Task?>(null) }

    var showStreakCelebration by remember { mutableStateOf(false) }
    var showStreakDetails by remember { mutableStateOf(false) }
    var hasCelebratedToday by remember { mutableStateOf(false) }

    val dayOptions = remember(weekOffset) {
        val list = mutableListOf<Triple<String, String, String>>()
        val dayNames = listOf("CN", "T2", "T3", "T4", "T5", "T6", "T7")
        val cal = Calendar.getInstance(vnTimeZone)
        val diffToMonday = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
        cal.add(Calendar.DAY_OF_MONTH, -diffToMonday + (weekOffset * 7))

        for (i in 0..6) {
            val key = sdf.format(cal.time)
            val dName = dayNames[cal.get(Calendar.DAY_OF_WEEK) - 1]
            val dNum = cal.get(Calendar.DAY_OF_MONTH).toString()
            list.add(Triple(key, dName, dNum))
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    val selectedDayStr = dayOptions.getOrElse(selectedDayIndex) { dayOptions[0] }.first

    fun jumpToToday() {
        weekOffset = 0
        val cal = Calendar.getInstance(vnTimeZone)
        selectedDayIndex = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7
    }

    // Bảng màu Tối Giản & Concept Tết Sơn Mài Hiện Đại
    val brandPrimary = if (isTetTheme) Color(0xFF991B1B) else Color(0xFF111827)
    val screenBgColor = if (isTetTheme) Color(0xFFFAF8F5) else Color(0xFFF8FAFC)
    val cardPrimaryBg = if (isTetTheme) Color(0xFF7F1D1D) else Color(0xFF111827)
    val cardAccentBg = if (isTetTheme) Color(0xFFB45309) else Color(0xFFEC4899)
    val textPrimary = if (isTetTheme) Color(0xFF1C1917) else Color(0xFF0F172A)
    val textMuted = if (isTetTheme) Color(0xFF78716C) else Color(0xFF64748B)
    val borderLight = if (isTetTheme) Color(0xFFE7E5E4) else Color(0xFFE2E8F0)

    fun refreshAppWidget() {
        val intent = Intent(context, TodoAppWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        }
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, TodoAppWidgetProvider::class.java))
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(intent)
    }

    DisposableEffect(userId) {
        val subscription = db.collection("tasks")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                if (snapshot != null) {
                    val loaded = snapshot.documents.map { doc ->
                        Task(
                            id = doc.id,
                            title = doc.getString("title") ?: "",
                            description = doc.getString("description") ?: "",
                            priority = doc.getString("priority") ?: "Trung bình",
                            isCompleted = doc.getBoolean("isCompleted") ?: false,
                            userId = doc.getString("userId") ?: "",
                            createdAt = doc.getLong("createdAt") ?: 0L,
                            completedAt = doc.getLong("completedAt") ?: 0L,
                            dateCreatedStr = doc.getString("dateCreatedStr") ?: todayStr
                        )
                    }.sortedWith(compareBy<Task> { it.isCompleted }.thenByDescending { it.createdAt })

                    tasksList.clear()
                    tasksList.addAll(loaded)
                }
            }
        onDispose { subscription.remove() }
    }

    DisposableEffect(userId) {
        val streakSub = db.collection("user_streaks").document(userId)
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    @Suppress("UNCHECKED_CAST")
                    val dates = doc.get("completedDates") as? List<String> ?: emptyList()
                    completedDaysSet.clear()
                    completedDaysSet.addAll(dates)
                    if (todayStr in dates) hasCelebratedToday = true
                }
            }
        onDispose { streakSub.remove() }
    }

    val todayTasks = tasksList.filter { it.dateCreatedStr == todayStr }
    val selectedDayTasks = tasksList.filter { it.dateCreatedStr == selectedDayStr }

    val totalToday = todayTasks.size
    val completedToday = todayTasks.count { it.isCompleted }
    val percentInt = if (totalToday > 0) (completedToday * 100) / totalToday else 0

    LaunchedEffect(totalToday, completedToday, percentInt, todayStr) {
        val currentSet = completedDaysSet.toMutableSet()
        var changed = false
        if (totalToday > 0 && percentInt >= 100) {
            if (todayStr !in currentSet) {
                currentSet.add(todayStr)
                changed = true
                if (!hasCelebratedToday) {
                    hasCelebratedToday = true
                    showStreakCelebration = true
                }
            }
        } else {
            if (todayStr in currentSet) {
                currentSet.remove(todayStr)
                changed = true
                hasCelebratedToday = false
            }
        }

        if (changed) {
            completedDaysSet.clear()
            completedDaysSet.addAll(currentSet)
            db.collection("user_streaks").document(userId)
                .set(hashMapOf("completedDates" to currentSet.toList()), SetOptions.merge())
        }
    }

    // Popup chúc mừng đạt 100% giữ chuỗi Streak
    if (showStreakCelebration) {
        AlertDialog(
            onDismissRequest = { showStreakCelebration = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = Color.White,
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = "Streak",
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tuyệt vời! Chuỗi ${completedDaysSet.size} ngày",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = brandPrimary
                    )
                }
            },
            text = {
                Text(
                    text = "Bạn đã hoàn thành 100% mục tiêu hôm nay ($completedToday/$totalToday việc) và giữ vững chuỗi Streak!",
                    fontSize = 13.sp,
                    color = textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = { showStreakCelebration = false },
                    colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tiếp tục phát huy!", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Popup xem danh sách các ngày đạt chuỗi 100%
    if (showStreakDetails) {
        AlertDialog(
            onDismissRequest = { showStreakDetails = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(20.dp)
                    )
                    Text("Chuỗi Streak của bạn", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textPrimary)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Bạn đã hoàn thành 100% công việc trong ${completedDaysSet.size} ngày.",
                        fontSize = 13.sp,
                        color = textMuted
                    )
                    if (completedDaysSet.isEmpty()) {
                        Text("Hoàn thành hết việc hôm nay để bắt đầu ngày đầu tiên nhé!", fontSize = 12.sp, color = brandPrimary)
                    } else {
                        completedDaysSet.sortedDescending().take(6).forEach { date ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFF8FAFC),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Đạt 100% • Ngày $date",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStreakDetails = false }) {
                    Text("Đóng", color = brandPrimary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Bottom Sheet thêm công việc mới
    if (showAddTaskSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddTaskSheet = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Thêm công việc mới",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = textPrimary
                )

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    placeholder = { Text("Tên công việc...", fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = descInput,
                    onValueChange = { descInput = it },
                    placeholder = { Text("Mô tả chi tiết (không bắt buộc)", fontSize = 13.sp) },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                val tomorrowStr = remember(todayStr) {
                    val cal = Calendar.getInstance(vnTimeZone).apply { add(Calendar.DAY_OF_MONTH, 1) }
                    sdf.format(cal.time)
                }
                val dayAfterTomorrowStr = remember(todayStr) {
                    val cal = Calendar.getInstance(vnTimeZone).apply { add(Calendar.DAY_OF_MONTH, 2) }
                    sdf.format(cal.time)
                }

                val dateChips = remember(todayStr, tomorrowStr, dayAfterTomorrowStr, selectedDayStr) {
                    val list = mutableListOf(
                        todayStr to "Hôm nay",
                        tomorrowStr to "Ngày mai",
                        dayAfterTomorrowStr to "Ngày kia"
                    )
                    if (selectedDayStr > dayAfterTomorrowStr) {
                        val parts = selectedDayStr.split("-")
                        list.add(selectedDayStr to "${parts[2]}/${parts[1]}")
                    }
                    list
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dateChips.forEach { (dateVal, label) ->
                        val isSelected = targetCreateDateStr == dateVal
                        Surface(
                            onClick = { targetCreateDateStr = dateVal },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) brandPrimary else Color(0xFFF1F5F9),
                            modifier = Modifier.weight(1f).height(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else textMuted
                                )
                            }
                        }
                    }
                }

                PrioritySelectorRow(
                    selected = priorityInput,
                    activeColor = brandPrimary,
                    onSelect = { priorityInput = it }
                )

                Button(
                    onClick = {
                        if (titleInput.isNotBlank()) {
                            val newTask = hashMapOf(
                                "title" to titleInput.trim(),
                                "description" to descInput.trim(),
                                "priority" to priorityInput,
                                "isCompleted" to false,
                                "userId" to userId,
                                "createdAt" to System.currentTimeMillis(),
                                "completedAt" to 0L,
                                "dateCreatedStr" to targetCreateDateStr
                            )
                            db.collection("tasks").add(newTask).addOnSuccessListener {
                                titleInput = ""
                                descInput = ""
                                refreshAppWidget()
                                showAddTaskSheet = false
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Lưu công việc", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    // Dialog chỉnh sửa nội dung công việc (Khóa tuyệt đối nếu đã hoàn thành)
    taskToEdit?.takeIf { !it.isCompleted }?.let { editingTask ->
        var editTitle by remember { mutableStateOf(editingTask.title) }
        var editDesc by remember { mutableStateOf(editingTask.description) }
        var editPriority by remember { mutableStateOf(editingTask.priority) }

        AlertDialog(
            onDismissRequest = { taskToEdit = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = { Text("Chỉnh sửa công việc", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it },
                        label = { Text("Tên công việc") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editDesc,
                        onValueChange = { editDesc = it },
                        label = { Text("Ghi chú chi tiết") },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    PrioritySelectorRow(
                        selected = editPriority,
                        activeColor = brandPrimary,
                        onSelect = { editPriority = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editTitle.isNotBlank() && !editingTask.isCompleted) {
                            db.collection("tasks").document(editingTask.id).update(
                                mapOf(
                                    "title" to editTitle.trim(),
                                    "description" to editDesc.trim(),
                                    "priority" to editPriority
                                )
                            )
                            refreshAppWidget()
                            taskToEdit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Lưu thay đổi")
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToEdit = null }) { Text("Hủy", color = textMuted) }
            }
        )
    }

    // Dialog xác nhận xóa công việc
    taskToDelete?.let { deletingTask ->
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = {
                Text("Xóa công việc?", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textPrimary)
            },
            text = {
                Text(
                    text = "Bạn có chắc muốn xóa \"${deletingTask.title}\" khỏi danh sách không?",
                    fontSize = 13.sp,
                    color = textMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        db.collection("tasks").document(deletingTask.id).delete()
                        refreshAppWidget()
                        taskToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) { Text("Hủy", color = textMuted) }
            }
        )
    }

    Scaffold(
        containerColor = screenBgColor,
        bottomBar = {
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 2.dp,
                modifier = Modifier.height(66.dp)
            ) {
                NavigationBarItem(
                    selected = selectedBottomTab == 0,
                    onClick = { selectedBottomTab = 0 },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.Home,
                            contentDescription = "Tổng quan",
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    label = { Text("Tổng quan", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = brandPrimary,
                        selectedTextColor = brandPrimary,
                        indicatorColor = brandPrimary.copy(alpha = 0.08f),
                        unselectedIconColor = textMuted,
                        unselectedTextColor = textMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedBottomTab == 1,
                    onClick = { selectedBottomTab = 1 },
                    icon = {
                        WaterDropProgressIcon(
                            progress = percentInt / 100f,
                            isSelected = selectedBottomTab == 1,
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    label = { Text("Tiến trình", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF0EA5E9),
                        selectedTextColor = Color(0xFF0EA5E9),
                        indicatorColor = Color(0xFF0EA5E9).copy(alpha = 0.1f),
                        unselectedIconColor = textMuted,
                        unselectedTextColor = textMuted
                    )
                )
                NavigationBarItem(
                    selected = selectedBottomTab == 2,
                    onClick = { selectedBottomTab = 2 },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.PersonOutline,
                            contentDescription = "Hồ sơ",
                            modifier = Modifier.size(21.dp)
                        )
                    },
                    label = { Text("Hồ sơ", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = brandPrimary,
                        selectedTextColor = brandPrimary,
                        indicatorColor = brandPrimary.copy(alpha = 0.08f),
                        unselectedIconColor = textMuted,
                        unselectedTextColor = textMuted
                    )
                )
            }
        }
    ) { innerPadding ->
        when (selectedBottomTab) {
            // =========================================================================
            // CỬA SỔ 1: TỔNG QUAN
            // =========================================================================
            0 -> {
                val displayName = userEmail.substringBefore("@").replaceFirstChar { it.uppercase() }
                val pendingTodayCount = todayTasks.count { !it.isCompleted }

                val homeFilteredTasks = remember(todayTasks, searchQuery, homeFilterStatus) {
                    todayTasks.filter { task ->
                        val matchSearch = searchQuery.isBlank() ||
                                task.title.contains(searchQuery, ignoreCase = true) ||
                                task.description.contains(searchQuery, ignoreCase = true)
                        val matchStatus = when (homeFilterStatus) {
                            1 -> !task.isCompleted
                            2 -> task.isCompleted
                            else -> true
                        }
                        matchSearch && matchStatus
                    }
                }

                var topAvatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
                LaunchedEffect(userId) {
                    val file = java.io.File(context.filesDir, "avatar_$userId.jpg")
                    if (file.exists()) {
                        topAvatarBitmap = android.graphics.BitmapFactory.decodeFile(file.absolutePath)
                    }
                }

                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (isTetTheme) TetFireworksCanvas(modifier = Modifier.fillMaxSize())

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(top = 18.dp, bottom = 28.dp)
                    ) {
                        // 1. Top Bar
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        jumpToToday()
                                        selectedBottomTab = 1
                                    },
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = BorderStroke(1.dp, borderLight),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Notes,
                                            contentDescription = "Tiến trình",
                                            tint = textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = { showStreakDetails = true },
                                        shape = CircleShape,
                                        color = Color.White,
                                        border = BorderStroke(1.dp, borderLight),
                                        shadowElevation = 1.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocalFireDepartment,
                                                contentDescription = "Streak",
                                                tint = Color(0xFFD97706),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "${completedDaysSet.size}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = textPrimary
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = { selectedBottomTab = 2 },
                                        shape = CircleShape,
                                        color = Color(0xFFF1F5F9),
                                        border = BorderStroke(1.dp, borderLight),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        val bmp = topAvatarBitmap
                                        if (bmp != null) {
                                            androidx.compose.foundation.Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Avatar",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = displayName.take(2).uppercase(),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Lời chào & Tiêu đề
                        item {
                            Column(modifier = Modifier.padding(top = 2.dp)) {
                                Text(
                                    text = "Chào buổi tốt lành, $displayName!",
                                    fontSize = 13.sp,
                                    color = textMuted,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = buildAnnotatedString {
                                        append("Bạn có ")
                                        pushStyle(SpanStyle(color = brandPrimary, fontWeight = FontWeight.ExtraBold))
                                        append("$pendingTodayCount việc")
                                        pop()
                                        append("\nhôm nay 👍")
                                    },
                                    fontSize = 22.sp,
                                    lineHeight = 29.sp,
                                    letterSpacing = (-0.4).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                            }
                        }

                        // 3. Thanh tìm kiếm
                        item {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Tìm kiếm công việc...", fontSize = 13.sp, color = textMuted) },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = textMuted, modifier = Modifier.size(19.dp)) },
                                trailingIcon = if (searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Xóa", tint = textMuted, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = if (isTetTheme) Color(0xFFF3EFEA) else Color(0xFFF1F5F9),
                                    focusedBorderColor = brandPrimary,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            )
                        }

                        // 4. 3 Thẻ lọc danh mục
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                CategoryIconFilter(
                                    label = "Chưa làm",
                                    icon = Icons.Outlined.Assignment,
                                    iconTint = if (isTetTheme) Color(0xFFB91C1C) else Color(0xFFDB2777),
                                    bgColor = if (isTetTheme) Color(0xFFFEE2E2) else Color(0xFFFCE7F3),
                                    isSelected = homeFilterStatus == 1,
                                    activeBorderColor = brandPrimary,
                                    onClick = { homeFilterStatus = if (homeFilterStatus == 1) 0 else 1 }
                                )
                                CategoryIconFilter(
                                    label = "Tiến trình",
                                    icon = Icons.Outlined.WaterDrop,
                                    iconTint = Color(0xFF0284C7),
                                    bgColor = Color(0xFFE0F2FE),
                                    isSelected = false,
                                    activeBorderColor = brandPrimary,
                                    onClick = {
                                        jumpToToday()
                                        selectedBottomTab = 1
                                    }
                                )
                                CategoryIconFilter(
                                    label = "Đã xong",
                                    icon = Icons.Rounded.CheckCircleOutline,
                                    iconTint = Color(0xFF059669),
                                    bgColor = Color(0xFFDCFCE7),
                                    isSelected = homeFilterStatus == 2,
                                    activeBorderColor = brandPrimary,
                                    onClick = { homeFilterStatus = if (homeFilterStatus == 2) 0 else 2 }
                                )
                            }
                        }

                        // 5. Header "Công việc hôm nay"
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Công việc hôm nay",
                                    fontSize = 16.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textPrimary
                                )
                                Text(
                                    text = "Xem lịch trình →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = textMuted,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            jumpToToday()
                                            selectedBottomTab = 1
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 6. 2 Thẻ Card nổi bật
                        item {
                            val nextTask = todayTasks.firstOrNull { !it.isCompleted }
                            val nextTaskTitle = nextTask?.title ?: "Tất cả đã hoàn tất!"
                            val nextTaskDesc = if (nextTask != null) {
                                nextTask.description.ifBlank { "Ưu tiên: ${nextTask.priority} • Nhấn để thêm mới" }
                            } else {
                                "Bạn đã hoàn thành toàn bộ mục tiêu ngày."
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    onClick = { showStreakDetails = true },
                                    shape = RoundedCornerShape(22.dp),
                                    color = cardPrimaryBg,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(15.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Tiến độ ngày",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.TrackChanges,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        Text(
                                            text = "Hoàn thành $completedToday/$totalToday mục tiêu trong hôm nay.",
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            color = Color.White.copy(alpha = 0.78f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = "Chuỗi ${completedDaysSet.size} ngày 100%",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFDE68A)
                                        )

                                        Column {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Tiến độ", fontSize = 10.sp, color = Color.White.copy(alpha = 0.75f))
                                                Text("$percentInt%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            LinearProgressIndicator(
                                                progress = { (percentInt / 100f).coerceIn(0f, 1f) },
                                                color = Color.White,
                                                trackColor = Color.White.copy(alpha = 0.25f),
                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = {
                                        targetCreateDateStr = todayStr
                                        showAddTaskSheet = true
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    color = cardAccentBg,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(15.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Việc tiếp theo",
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color.White.copy(alpha = 0.9f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        Text(
                                            text = "$nextTaskTitle • $nextTaskDesc",
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Text(
                                            text = "+ Thêm mục tiêu mới",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )

                                        Column {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("Còn lại", fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f))
                                                Text("$pendingTodayCount việc", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                            Spacer(modifier = Modifier.height(5.dp))
                                            LinearProgressIndicator(
                                                progress = { if (totalToday > 0) (pendingTodayCount.toFloat() / totalToday) else 0f },
                                                color = Color.White,
                                                trackColor = Color.White.copy(alpha = 0.25f),
                                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp))
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 7. Danh sách công việc bên dưới (có hoạt ảnh rung nhẹ + gạch ngang + biến mất & khóa sửa nếu đã xong)
                        if (homeFilteredTasks.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, borderLight),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Celebration,
                                            contentDescription = null,
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (homeFilterStatus == 1) {
                                                "Tuyệt vời! Bạn đã hoàn tất việc hôm nay."
                                            } else {
                                                "Không tìm thấy công việc phù hợp."
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        } else {
                            items(homeFilteredTasks, key = { "home_${it.id}" }) { task ->
                                AnimatedHomeTaskItem(
                                    task = task,
                                    brandPrimary = brandPrimary,
                                    textPrimary = textPrimary,
                                    textMuted = textMuted,
                                    borderLight = borderLight,
                                    shouldDisappearOnComplete = (homeFilterStatus == 1),
                                    onCompleteConfirmed = {
                                        db.collection("tasks").document(task.id).update(
                                            mapOf("isCompleted" to true, "completedAt" to System.currentTimeMillis())
                                        )
                                        refreshAppWidget()
                                    },
                                    onEditClick = {
                                        if (!task.isCompleted) {
                                            taskToEdit = task
                                        }
                                    },
                                    onDeleteClick = { taskToDelete = task }
                                )
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // CỬA SỔ 2: TIẾN TRÌNH
            // =========================================================================
            1 -> {
                val isPastDay = selectedDayStr < todayStr
                val isFutureDay = selectedDayStr > todayStr
                val dayCompletedCount = selectedDayTasks.count { it.isCompleted }
                val dayPercent = if (selectedDayTasks.isNotEmpty()) (dayCompletedCount * 100) / selectedDayTasks.size else 0

                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (isTetTheme) {
                        TetCornerOrnament(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .statusBarsPadding()
                        )
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { selectedBottomTab = 0 },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, borderLight),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Quay lại", tint = textPrimary, modifier = Modifier.size(20.dp))
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Tiến trình", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = textPrimary)

                                    if (isTetTheme) {
                                        Surface(
                                            onClick = onToggleMusic,
                                            shape = CircleShape,
                                            color = if (isMusicPlaying) Color(0xFFFEE2E2) else Color.White,
                                            border = BorderStroke(1.dp, if (isMusicPlaying) Color(0xFFFCA5A5) else borderLight),
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isMusicPlaying) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                                    contentDescription = "Nhạc Tết",
                                                    tint = if (isMusicPlaying) Color(0xFF991B1B) else textMuted,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        targetCreateDateStr = if (selectedDayStr >= todayStr) selectedDayStr else todayStr
                                        showAddTaskSheet = true
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = brandPrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                                ) {
                                    Text("+ Thêm việc", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        if (isTetTheme) {
                            item {
                                TetCountdownCard()
                                Spacer(modifier = Modifier.height(14.dp))
                            }
                        }

                        // Thanh tua tuần
                        item {
                            val firstParts = dayOptions.first().first.split("-")
                            val lastParts = dayOptions.last().first.split("-")
                            val rangeTitle = "${firstParts[2]}/${firstParts[1]} - ${lastParts[2]}/${lastParts[1]}/${lastParts[0]}"

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { weekOffset -= 1 },
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = BorderStroke(1.dp, borderLight),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Tuần trước", tint = textPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = rangeTitle,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = textPrimary
                                    )
                                    if (weekOffset != 0 || selectedDayStr != todayStr) {
                                        Surface(
                                            onClick = { jumpToToday() },
                                            shape = RoundedCornerShape(8.dp),
                                            color = brandPrimary.copy(alpha = 0.1f)
                                        ) {
                                            Text(
                                                text = "Hôm nay",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = brandPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = { weekOffset += 1 },
                                    shape = CircleShape,
                                    color = Color.White,
                                    border = BorderStroke(1.dp, borderLight),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Tuần sau", tint = textPrimary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                dayOptions.forEachIndexed { idx, (dateKey, dName, dNum) ->
                                    val isSelected = selectedDayIndex == idx
                                    val isToday = dateKey == todayStr
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) brandPrimary.copy(alpha = 0.1f) else Color.Transparent)
                                            .clickable { selectedDayIndex = idx }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (isToday) "Nay" else dName,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) brandPrimary else textMuted
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = dNum,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            color = if (isSelected) brandPrimary else textPrimary
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isSelected -> brandPrimary
                                                        isToday -> Color(0xFF10B981)
                                                        else -> Color.Transparent
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        if (isPastDay || isFutureDay) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, borderLight),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(
                                                imageVector = if (isPastDay) Icons.Outlined.History else Icons.Outlined.Event,
                                                contentDescription = null,
                                                tint = textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (isPastDay) "Lịch sử ngày $selectedDayStr" else "Kế hoạch ngày $selectedDayStr",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = textPrimary
                                            )
                                        }
                                        Text(
                                            text = if (isPastDay) {
                                                "Đạt $dayPercent% ($dayCompletedCount/${selectedDayTasks.size})"
                                            } else {
                                                "${selectedDayTasks.size} việc dự kiến"
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPastDay && dayPercent >= 100 && selectedDayTasks.isNotEmpty()) Color(0xFF10B981) else brandPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedDayTasks.isEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.EventNote,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = when {
                                            isPastDay -> "Không có dữ liệu công việc ngày này"
                                            isFutureDay -> "Chưa có kế hoạch cho ngày này"
                                            else -> "Chưa có công việc hôm nay"
                                        },
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMuted
                                    )
                                    if (!isPastDay) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Bấm nút \"+ Thêm việc\" ở góc trên để lên lịch", fontSize = 12.sp, color = Color(0xFF94A3B8))
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(selectedDayTasks, key = { _, t -> "tl_${t.id}" }) { index, task ->
                                val isFirstActive = index == 0 && !task.isCompleted && !isPastDay
                                val cardBg = when {
                                    isFirstActive -> if (isTetTheme) Color(0xFF991B1B) else Color(0xFFE11D48)
                                    task.priority == "Cao" -> Color(0xFFFEE2E2)
                                    task.priority == "Trung bình" -> Color(0xFFEEF2FF)
                                    else -> Color(0xFFECFDF5)
                                }
                                val titleColor = if (isFirstActive) Color.White else textPrimary
                                val subColor = if (isFirstActive) Color.White.copy(alpha = 0.85f) else textMuted

                                Row(
                                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.width(24.dp).fillMaxHeight()
                                    ) {
                                        if (index > 0) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .height(14.dp)
                                                    .background(Color(0xFFFDA4AF))
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.height(14.dp))
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(if (isFirstActive) 16.dp else 10.dp)
                                                .clip(CircleShape)
                                                .background(if (isFirstActive) Color(0xFFE11D48).copy(alpha = 0.25f) else Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isFirstActive) 8.dp else 6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (task.isCompleted) Color(0xFF10B981) else Color(0xFFE11D48))
                                            )
                                        }

                                        if (index < selectedDayTasks.lastIndex) {
                                            Box(
                                                modifier = Modifier
                                                    .width(2.dp)
                                                    .weight(1f)
                                                    .background(Color(0xFFFDA4AF))
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Surface(
                                        onClick = {
                                            if (!task.isCompleted && selectedDayStr == todayStr) {
                                                db.collection("tasks").document(task.id).update(
                                                    mapOf("isCompleted" to true, "completedAt" to System.currentTimeMillis())
                                                )
                                                refreshAppWidget()
                                            }
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        color = cardBg,
                                        modifier = Modifier.weight(1f).padding(bottom = 12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = task.title,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                                    color = titleColor,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                if (!isPastDay) {
                                                    Row {
                                                        // Khóa không cho sửa khi đã hoàn thành
                                                        if (!task.isCompleted) {
                                                            IconButton(onClick = { taskToEdit = task }, modifier = Modifier.size(26.dp)) {
                                                                Icon(Icons.Outlined.Edit, contentDescription = "Sửa", tint = subColor, modifier = Modifier.size(15.dp))
                                                            }
                                                        }
                                                        IconButton(onClick = { taskToDelete = task }, modifier = Modifier.size(26.dp)) {
                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Xóa", tint = subColor, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }

                                            if (task.description.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = task.description,
                                                    fontSize = 12.sp,
                                                    color = subColor,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = when {
                                                    task.isCompleted -> "✓ Đã hoàn thành"
                                                    isPastDay -> "Chưa hoàn thành"
                                                    isFutureDay -> "Kế hoạch • Ưu tiên: ${task.priority}"
                                                    else -> "Ưu tiên: ${task.priority}"
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = subColor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =========================================================================
            // CỬA SỔ 3: HỒ SƠ & CÀI ĐẶT
            // =========================================================================
            else -> {
                UserProfileScreen(
                    userId = userId,
                    userEmail = userEmail,
                    totalTasks = tasksList.size,
                    completedTasks = tasksList.count { it.isCompleted },
                    completedDaysCount = completedDaysSet.size,
                    todayPercent = percentInt,
                    isTetTheme = isTetTheme,
                    isMusicPlaying = isMusicPlaying,
                    musicTrackTitle = musicTrackTitle,
                    availableTracks = availableTracks,
                    onToggleMusic = onToggleMusic,
                    onSelectTrack = onSelectTrack,
                    onOpenStreakDetails = { showStreakDetails = true },
                    onToggleTheme = onToggleTheme,
                    onBackToTasks = { selectedBottomTab = 0 },
                    onLogout = onLogout,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun AnimatedHomeTaskItem(
    task: Task,
    brandPrimary: Color,
    textPrimary: Color,
    textMuted: Color,
    borderLight: Color,
    shouldDisappearOnComplete: Boolean,
    onCompleteConfirmed: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var isCompletingAnim by remember(task.id) { mutableStateOf(false) }
    var isVisible by remember(task.id) { mutableStateOf(true) }
    val shakeOffset = remember(task.id) { Animatable(0f) }

    val visualCompleted = task.isCompleted || isCompletingAnim

    AnimatedVisibility(
        visible = isVisible,
        exit = shrinkVertically(animationSpec = tween(260)) + fadeOut(animationSpec = tween(220))
    ) {
        Surface(
            onClick = {
                if (!task.isCompleted && !isCompletingAnim) {
                    isCompletingAnim = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        // 1. Nhịp rung ngang nhẹ
                        val shakeSteps = listOf(-6f, 6f, -4f, 4f, -2f, 0f)
                        for (pos in shakeSteps) {
                            shakeOffset.animateTo(pos, animationSpec = tween(38))
                        }
                        // 2. Giữ nhịp ngắn để thấy chữ bị gạch ngang
                        delay(220L)
                        // 3. Nếu đang ở tab "Chưa làm", thu nhỏ & biến mất mượt trước khi cập nhật DB
                        if (shouldDisappearOnComplete) {
                            isVisible = false
                            delay(250L)
                        }
                        onCompleteConfirmed()
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            color = if (isCompletingAnim) Color(0xFFF0FDF4) else Color.White,
            border = BorderStroke(
                width = 1.dp,
                color = if (isCompletingAnim) Color(0xFF86EFAC) else borderLight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .offset(x = shakeOffset.value.dp)
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (visualCompleted) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (visualCompleted) Color(0xFF10B981) else brandPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (visualCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (visualCompleted) textMuted else textPrimary
                    )
                    if (task.description.isNotBlank()) {
                        Text(
                            text = task.description,
                            fontSize = 11.sp,
                            color = textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Khóa không cho chỉnh sửa nếu task đã hoàn thành
                if (!visualCompleted) {
                    IconButton(onClick = onEditClick, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Chỉnh sửa",
                            tint = textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                IconButton(onClick = onDeleteClick, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Xóa",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PrioritySelectorRow(
    selected: String,
    activeColor: Color,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("Thấp", "Trung bình", "Cao").forEach { level ->
            val isSelected = selected == level
            Surface(
                onClick = { onSelect(level) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) activeColor.copy(alpha = 0.12f) else Color.White,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) activeColor else Color(0xFFE2E8F0)
                ),
                modifier = Modifier.weight(1f).height(38.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = level,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) activeColor else Color(0xFF475569),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryIconFilter(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    bgColor: Color,
    isSelected: Boolean,
    activeBorderColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) activeBorderColor else Color(0xFFE2E8F0)
        ),
        shadowElevation = 1.dp,
        modifier = Modifier.width(96.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = bgColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) activeBorderColor else Color(0xFF1E293B)
            )
        }
    }
}

@Composable
private fun UserProfileScreen(
    userId: String,
    userEmail: String,
    totalTasks: Int,
    completedTasks: Int,
    completedDaysCount: Int,
    todayPercent: Int,
    isTetTheme: Boolean,
    isMusicPlaying: Boolean,
    musicTrackTitle: String,
    availableTracks: List<String>,
    onToggleMusic: () -> Unit,
    onSelectTrack: (String) -> Unit,
    onOpenStreakDetails: () -> Unit,
    onToggleTheme: () -> Unit,
    onBackToTasks: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val db = remember { FirebaseFirestore.getInstance() }
    val auth = remember { FirebaseAuth.getInstance() }

    var userName by remember { mutableStateOf(userEmail.substringBefore("@")) }
    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    var showEditNameDialog by remember { mutableStateOf(false) }
    var showNotificationDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showTrackMenu by remember { mutableStateOf(false) }

    val reminderPrefs = remember { context.getSharedPreferences("reminder_settings", Context.MODE_PRIVATE) }
    var isReminderEnabled by remember { mutableStateOf(reminderPrefs.getBoolean("is_enabled", true)) }
    var reminderHour by remember { mutableIntStateOf(reminderPrefs.getInt("reminder_hour", 20)) }
    var reminderMinute by remember { mutableIntStateOf(reminderPrefs.getInt("reminder_minute", 0)) }

    val darkPrimary = if (isTetTheme) Color(0xFF7F1D1D) else Color(0xFF111827)
    val textPrimary = if (isTetTheme) Color(0xFF1C1917) else Color(0xFF0F172A)
    val textMuted = if (isTetTheme) Color(0xFF78716C) else Color(0xFF64748B)
    val borderLight = if (isTetTheme) Color(0xFFE7E5E4) else Color(0xFFE2E8F0)

    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val original = android.graphics.BitmapFactory.decodeStream(inputStream)
                inputStream?.close()

                if (original != null) {
                    val size = minOf(original.width, original.height)
                    val xOffset = (original.width - size) / 2
                    val yOffset = (original.height - size) / 2
                    val squared = android.graphics.Bitmap.createBitmap(original, xOffset, yOffset, size, size)
                    val scaled = android.graphics.Bitmap.createScaledBitmap(squared, 256, 256, true)

                    val avatarFile = java.io.File(context.filesDir, "avatar_$userId.jpg")
                    java.io.FileOutputStream(avatarFile).use { out ->
                        scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, out)
                    }
                    avatarBitmap = scaled
                    Toast.makeText(context, "Đã cập nhật ảnh đại diện!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Không thể đọc ảnh này!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(userId) {
        val avatarFile = java.io.File(context.filesDir, "avatar_$userId.jpg")
        if (avatarFile.exists()) {
            avatarBitmap = android.graphics.BitmapFactory.decodeFile(avatarFile.absolutePath)
        }
        db.collection("users").document(userId).get().addOnSuccessListener { doc ->
            val fetchedName = doc.getString("name")
            if (!fetchedName.isNullOrBlank()) userName = fetchedName
        }
    }

    if (showEditNameDialog) {
        var tempName by remember { mutableStateOf(userName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = { Text("Đổi tên hiển thị", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    label = { Text("Tên của bạn") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = tempName.trim()
                        if (clean.isNotEmpty()) {
                            userName = clean
                            db.collection("users").document(userId)
                                .set(hashMapOf("name" to clean), SetOptions.merge())
                            Toast.makeText(context, "Đã lưu tên mới!", Toast.LENGTH_SHORT).show()
                            showEditNameDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = darkPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Lưu")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text("Hủy", color = textMuted)
                }
            }
        )
    }

    if (showNotificationDialog) {
        val formattedTime = String.format(Locale.getDefault(), "%02d:%02d", reminderHour, reminderMinute)
        AlertDialog(
            onDismissRequest = { showNotificationDialog = false },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White,
            title = {
                Text("Nhắc nhở công việc hằng ngày", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Bật thông báo đẩy", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = textPrimary)
                            Text("Nhắc kiểm tra công việc mỗi ngày", fontSize = 11.sp, color = textMuted)
                        }
                        Switch(
                            checked = isReminderEnabled,
                            onCheckedChange = { checked ->
                                isReminderEnabled = checked
                                reminderPrefs.edit().putBoolean("is_enabled", checked).apply()
                                DailyReminderWorker.scheduleDailyReminders(context)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = darkPrimary)
                        )
                    }

                    HorizontalDivider(color = borderLight)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF8FAFC))
                            .clickable(enabled = isReminderEnabled) {
                                android.app.TimePickerDialog(
                                    context,
                                    { _, selectedH, selectedM ->
                                        reminderHour = selectedH
                                        reminderMinute = selectedM
                                        reminderPrefs.edit()
                                            .putInt("reminder_hour", selectedH)
                                            .putInt("reminder_minute", selectedM)
                                            .apply()
                                        DailyReminderWorker.scheduleDailyReminders(context)
                                        Toast.makeText(
                                            context,
                                            "Đã đặt lịch nhắc lúc ${String.format(Locale.getDefault(), "%02d:%02d", selectedH, selectedM)}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    reminderHour,
                                    reminderMinute,
                                    true
                                ).show()
                            }
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Khung giờ nhắc mỗi ngày", fontSize = 12.sp, color = textMuted)
                            Text(
                                text = formattedTime,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isReminderEnabled) textPrimary else textMuted
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isReminderEnabled) darkPrimary else Color(0xFFE2E8F0)
                        ) {
                            Text(
                                text = "Chọn giờ",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isReminderEnabled) Color.White else textMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val nowTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                            val pendingNow = (totalTasks - completedTasks).coerceAtLeast(0)
                            DailyReminderWorker.sendNotification(
                                context,
                                "🔔 Thử nghiệm thông báo lúc $nowTime",
                                "Xin chào $userName! Hiện bạn còn $pendingNow/$totalTasks việc chưa xong (Hôm nay đạt $todayPercent%)."
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, darkPrimary),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("🔔 Test thông báo ngay bây giờ", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = darkPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationDialog = false }) {
                    Text("Xong", fontWeight = FontWeight.Bold, color = darkPrimary)
                }
            }
        )
    }

    if (showSecurityDialog) {
        var newPassword by remember { mutableStateOf("") }
        var isUpdatingPass by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showSecurityDialog = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = Color.White,
            title = { Text("Đổi mật khẩu", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    placeholder = { Text("Mật khẩu mới (>= 6 ký tự)", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !isUpdatingPass && newPassword.trim().length >= 6,
                    onClick = {
                        isUpdatingPass = true
                        auth.currentUser?.updatePassword(newPassword.trim())
                            ?.addOnSuccessListener {
                                isUpdatingPass = false
                                Toast.makeText(context, "Đổi mật khẩu thành công!", Toast.LENGTH_SHORT).show()
                                showSecurityDialog = false
                            }
                            ?.addOnFailureListener { e ->
                                isUpdatingPass = false
                                Toast.makeText(context, "Lỗi: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = darkPrimary),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (isUpdatingPass) "Đang lưu..." else "Cập nhật")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSecurityDialog = false }) {
                    Text("Hủy", color = textMuted)
                }
            }
        )
    }

    val pendingCount = (totalTasks - completedTasks).coerceAtLeast(0)
    val timeSummary = if (isReminderEnabled) {
        "Bật • Nhắc lúc ${String.format(Locale.getDefault(), "%02d:%02d", reminderHour, reminderMinute)} hằng ngày"
    } else {
        "Đang tắt thông báo đẩy"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBackToTasks,
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, borderLight),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Quay lại",
                            tint = textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                MinimalLogoutButton(isTetTheme = isTetTheme, onLogout = onLogout, modifier = Modifier.size(38.dp))
            }
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clickable { imagePickerLauncher.launch("image/*") },
                    contentAlignment = Alignment.BottomEnd
                ) {
                    val currentBmp = avatarBitmap
                    if (currentBmp != null) {
                        androidx.compose.foundation.Image(
                            bitmap = currentBmp.asImageBitmap(),
                            contentDescription = "Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(darkPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userName.take(2).uppercase(),
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, borderLight),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = "Đổi ảnh",
                                tint = textPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(text = userName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                Text(text = userEmail, fontSize = 13.sp, color = textMuted)
            }
        }

        // 3 Thẻ chỉ số tối giản
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onOpenStreakDetails,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = darkPrimary
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "$completedDaysCount",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Chuỗi ngày", fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, borderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d", pendingCount),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Chưa xong", fontSize = 11.sp, color = textMuted)
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, borderLight)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d", completedTasks),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("Đã xong", fontSize = 11.sp, color = textMuted)
                    }
                }
            }
        }

        // Danh sách cài đặt
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, borderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    ProfileMenuIconRow(
                        icon = Icons.Outlined.PersonOutline,
                        iconTint = Color(0xFF0F172A),
                        iconBg = Color(0xFFF1F5F9),
                        title = "Tên hiển thị",
                        subtitle = "@$userName",
                        onClick = { showEditNameDialog = true }
                    )

                    HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(horizontal = 16.dp))

                    ProfileMenuIconRow(
                        icon = if (isTetTheme) Icons.Rounded.Celebration else Icons.Outlined.Palette,
                        iconTint = if (isTetTheme) Color(0xFF991B1B) else Color(0xFF4F46E5),
                        iconBg = if (isTetTheme) Color(0xFFFEE2E2) else Color(0xFFEEF2FF),
                        title = "Giao diện ứng dụng",
                        subtitle = if (isTetTheme) "Đang bật: Xuân Sơn Mài (Nhấn về Mặc định)" else "Đang bật: Tối giản (Nhấn bật Xuân Tết)",
                        onClick = onToggleTheme
                    )

                    if (isTetTheme) {
                        HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(horizontal = 16.dp))
                        Box {
                            ProfileMenuIconRow(
                                icon = if (isMusicPlaying) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                                iconTint = Color(0xFF991B1B),
                                iconBg = Color(0xFFFEE2E2),
                                title = "Nhạc nền Xuân Tết",
                                subtitle = "${musicTrackTitle.removeSuffix(".mp3")} • ${if (isMusicPlaying) "Đang phát" else "Đang tắt"}",
                                onClick = { showTrackMenu = true }
                            )
                            DropdownMenu(
                                expanded = showTrackMenu,
                                onDismissRequest = { showTrackMenu = false },
                                containerColor = Color.White
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isMusicPlaying) "Tạm dừng nhạc" else "Phát nhạc nền",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color(0xFF991B1B)
                                        )
                                    },
                                    onClick = {
                                        onToggleMusic()
                                        showTrackMenu = false
                                    }
                                )
                                HorizontalDivider()
                                availableTracks.forEach { track ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = track.removeSuffix(".mp3"),
                                                fontSize = 13.sp,
                                                fontWeight = if (track == musicTrackTitle) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSelectTrack(track)
                                            showTrackMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(horizontal = 16.dp))

                    ProfileMenuIconRow(
                        icon = Icons.Outlined.NotificationsNone,
                        iconTint = Color(0xFF0284C7),
                        iconBg = Color(0xFFE0F2FE),
                        title = "Thông báo nhắc nhở",
                        subtitle = timeSummary,
                        onClick = { showNotificationDialog = true }
                    )

                    HorizontalDivider(color = Color(0xFFF1F5F9), modifier = Modifier.padding(horizontal = 16.dp))

                    ProfileMenuIconRow(
                        icon = Icons.Outlined.Lock,
                        iconTint = Color(0xFF059669),
                        iconBg = Color(0xFFDCFCE7),
                        title = "Bảo mật & Mật khẩu",
                        subtitle = "Đổi mật khẩu đăng nhập",
                        onClick = { showSecurityDialog = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileMenuIconRow(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(20.dp)
        )
    }
}