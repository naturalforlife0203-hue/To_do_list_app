package com.example.to_do_list

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// ========================================================
// 1. DIALOG CHÚC MỪNG HOÀN THÀNH 100% STREAK (KOKONA)
// ========================================================
@Composable
fun AnimeCongratDialog(
    isComeback: Boolean,
    isTetTheme: Boolean,
    isWeeklyMaster: Boolean = false,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ảnh Kokona full gọn gàng
                Image(
                    painter = painterResource(id = R.drawable.kokona),
                    contentDescription = "Kokona Congrat",
                    modifier = Modifier
                        .size(110.dp)
                        .padding(2.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (isComeback) "(*＾▽＾)ノ" else if (isTetTheme) "🏮 (≧◡≦)" else "🪷 (◕‿◕｡)",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isComeback) Color(0xFF059669) else if (isTetTheme) Color(0xFFC62828) else Color(0xFF047857),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isComeback) "LỘI NGƯỢC DÒNG XUẤT SẮC!" else if (isTetTheme) "THẮP SÁNG STREAK ĐÓN TẾT 2027! 🎆" else "HOÀN THÀNH 100% MỤC TIÊU!",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Mục tiêu hôm nay đã cán đích trọn vẹn.\nGiữ vững ngọn lửa phong độ này nhé! ✨",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isComeback) Color(0xFF059669) else if (isTetTheme) Color(0xFFC62828) else Color(0xFF047857)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Text("Tiếp tục thôi ✨", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

// ========================================================
// 2. DIALOG HỎI LÝ DO KHI BẤM XÓA TASK CHƯA XONG
// ========================================================
@Composable
fun DeleteReasonDialog(
    task: Task,
    onDismiss: () -> Unit,
    onSelectExempt: () -> Unit,
    onSelectGiveUp: () -> Unit
) {
    var selectedReason by remember { mutableStateOf(1) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text(
                    text = "Điều chỉnh nhiệm vụ",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Text(
                    text = "Chọn lý do bạn chưa hoàn thành việc này:",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = { selectedReason = 1 },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedReason == 1) Color(0xFFECFDF5) else Color(0xFFF8FAFC),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(
                            if (selectedReason == 1) Color(0xFF059669) else Color(0xFFE2E8F0)
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = (selectedReason == 1),
                            onClick = { selectedReason = 1 },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF059669))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Kế hoạch đổi / Việc đột xuất",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                text = "👉 Giữ nguyên tiến độ hoàn thành cho bạn",
                                fontSize = 11.sp,
                                color = Color(0xFF10B981)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = { selectedReason = 2 },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedReason == 2) Color(0xFFFEF2F2) else Color(0xFFF8FAFC),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(
                            if (selectedReason == 2) Color(0xFFEF4444) else Color(0xFFE2E8F0)
                        )
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = (selectedReason == 2),
                            onClick = { selectedReason = 2 },
                            colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFEF4444))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Quá sức hôm nay / Tạm gác lại",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E293B)
                            )
                            Text(
                                text = "👉 Tạm trừ 10% (Có thể làm bù sau)",
                                fontSize = 11.sp,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Hủy")
                    }
                    Button(
                        onClick = { if (selectedReason == 1) onSelectExempt() else onSelectGiveUp() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedReason == 1) Color(0xFF059669) else Color(0xFFEF4444)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tiếp tục", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ========================================================
// 3. DIALOG YVETTE AN ỦI (GỌN GÀNG, LẤY MẶT YVETTE RÕ NÉT)
// ========================================================
// 3. DIALOG YVETTE AN ỦI (FULL HÌNH TỰ NHIÊN, KHÔNG KHUNG TRÒN)
@Composable
fun DisciplineWarningDialog(
    task: Task,
    onDismiss: () -> Unit,
    onRescueTask: () -> Unit,
    onConfirmPenalty: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Ảnh Yvette đứng độc lập tự nhiên, không bị nhốt trong khung tròn
                Image(
                    painter = painterResource(id = R.drawable.yvette),
                    contentDescription = "Yvette Comfort",
                    modifier = Modifier
                        .size(115.dp)
                        .padding(2.dp),
                    contentScale = ContentScale.Fit
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "(っ´ω`)ﾉ",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "KHÔNG SAO CẢ, BẠN ĐÃ CỐ HẾT SỨC RỒI!",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF1E293B),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Thật lòng với chính mình luôn đáng trân trọng hơn là gượng ép.\nHôm nay tạm nghỉ để mai đi xa hơn nhé!",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Button(
                    onClick = onRescueTask,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Text("🌱 Đổi việc nhẹ nhàng hơn nhé", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onConfirmPenalty,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF64748B)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    Text("Bỏ task này!", fontSize = 12.sp)
                }
            }
        }
    }
}

// ========================================================
// 4. DIALOG CHỈNH SỬA TASK
// ========================================================
@Composable
fun EditTaskDialog(
    task: Task,
    isTetTheme: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var editTitle by remember { mutableStateOf(task.title) }
    var editDesc by remember { mutableStateOf(task.description) }
    var editPriority by remember { mutableStateOf(task.priority) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                Text(
                    text = "Chỉnh sửa công việc",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = editTitle,
                    onValueChange = { editTitle = it },
                    label = { Text("Tiêu đề") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = editDesc,
                    onValueChange = { editDesc = it },
                    label = { Text("Ghi chú") },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Độ ưu tiên:", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(6.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Thấp", "Trung bình", "Cao").forEach { item ->
                        val chipColor = when (item) {
                            "Cao" -> Color(0xFFEF4444)
                            "Trung bình" -> Color(0xFFF59E0B)
                            else -> Color(0xFF10B981)
                        }
                        FilterChip(
                            selected = (editPriority == item),
                            onClick = { editPriority = item },
                            label = { Text(text = item, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = chipColor.copy(alpha = 0.2f),
                                selectedLabelColor = chipColor
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f)) {
                        Text("Hủy")
                    }
                    Button(
                        onClick = { if (editTitle.isNotBlank()) onSave(editTitle.trim(), editDesc.trim(), editPriority) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isTetTheme) Color(0xFFC62828) else Color(0xFF059669)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Lưu lại", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ========================================================
// 5. MODAL TỔNG KẾT CHI TIẾT
// ========================================================
@Composable
fun StreakDetailDialog(
    taskList: List<Task>,
    completedDays: Set<String>,
    isTetTheme: Boolean,
    onDismiss: () -> Unit
) {
    val vnTimeZone = remember { TimeZone.getTimeZone("Asia/Ho_Chi_Minh") }
    var currentTime by remember { mutableStateOf(Date()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Date()
            delay(1000L)
        }
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).apply { timeZone = vnTimeZone } }
    val dateFormat = remember { SimpleDateFormat("EEEE, dd/MM/yyyy", Locale("vi", "VN")).apply { timeZone = vnTimeZone } }
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = vnTimeZone } }

    val calendar = Calendar.getInstance(vnTimeZone)
    calendar.firstDayOfWeek = Calendar.MONDAY
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    var currentStreak = 0
    for (i in 0..6) {
        val dStr = sdf.format(calendar.time)
        if (dStr in completedDays) currentStreak++
        calendar.add(Calendar.DAY_OF_MONTH, 1)
    }

    val (animeMood, animeQuote) = when {
        currentStreak >= 7 -> Pair("👑 (ﾉ◕ヮ◕)ﾉ*:・ﾟ✧", "Đỉnh cao tuyệt đối! Bạn đã chinh phục toàn bộ 7 ngày tuần này!")
        currentStreak in 4..6 -> Pair("(ง •̀_•́)ง", "Rất xuất sắc! Chuỗi phong độ của bạn đang bùng cháy rực rỡ!")
        currentStreak in 1..3 -> Pair("(^◡^)", "Khởi đầu vững vàng! Tiếp tục thắp sáng các ngày tiếp theo nhé!")
        else -> Pair("(づ｡◕‿‿◕｡)づ", "Hôm nay là cơ hội tuyệt vời,\nđể bắt đầu chuỗi ngày bất bại!")
    }

    val highTotal = taskList.count { it.priority == "Cao" }
    val highDone = taskList.count { it.priority == "Cao" && it.isCompleted }
    val medTotal = taskList.count { it.priority == "Trung bình" }
    val medDone = taskList.count { it.priority == "Trung bình" && it.isCompleted }
    val lowTotal = taskList.count { it.priority == "Thấp" }
    val lowDone = taskList.count { it.priority == "Thấp" && it.isCompleted }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).background(if (isTetTheme) Color(0xFFFFEBEE) else Color(0xFFDCFCE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = if (currentStreak >= 7) "👑" else if (isTetTheme) "🧧" else "🪷", fontSize = 28.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(text = animeMood, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (isTetTheme) Color(0xFFC62828) else Color(0xFF047857))
                Text(text = animeQuote, fontSize = 11.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 8.dp))

                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F5F9))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = timeFormat.format(currentTime), fontSize = 24.sp, fontWeight = FontWeight.Black, color = if (isTetTheme) Color(0xFFC62828) else Color(0xFF059669))
                        Text(text = dateFormat.format(currentTime).replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = Color(0xFF475569), fontWeight = FontWeight.Medium)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "📊 Phân bổ hoàn thành công việc", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B), modifier = Modifier.align(Alignment.Start))

                Spacer(modifier = Modifier.height(6.dp))
                PriorityBarChartItem(label = "Cao", done = highDone, total = highTotal, color = Color(0xFFEF4444))
                Spacer(modifier = Modifier.height(4.dp))
                PriorityBarChartItem(label = "Trung bình", done = medDone, total = medTotal, color = Color(0xFFF59E0B))
                Spacer(modifier = Modifier.height(4.dp))
                PriorityBarChartItem(label = "Thấp", done = lowDone, total = lowTotal, color = Color(0xFF10B981))

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (isTetTheme) Color(0xFFC62828) else Color(0xFF059669)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Đóng", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PriorityBarChartItem(label: String, done: Int, total: Int, color: Color) {
    val progress = if (total > 0) done.toFloat() / total.toFloat() else 0f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "chartAnim")

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text = label, fontSize = 11.sp, color = Color(0xFF64748B), modifier = Modifier.width(70.dp))
        Box(modifier = Modifier.weight(1f).height(12.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFFE2E8F0))) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoundRect(color = color, size = Size(width = size.width * animatedProgress, height = size.height), cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()))
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "$done/$total", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.width(32.dp), textAlign = TextAlign.End)
    }
}