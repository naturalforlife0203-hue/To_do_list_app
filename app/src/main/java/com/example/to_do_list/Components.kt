package com.example.to_do_list

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SparkleDot(
    val xRatio: Float,
    val yRatio: Float,
    val driftX: Float,
    val driftY: Float,
    val radiusDp: Float,
    val color: Color,
    val delayOffset: Float
)

private data class TwinFirework(
    val xRatio: Float,
    val yRatio: Float,
    val maxRadiusDp: Float,
    val primaryColor: Color,
    val secondaryColor: Color
)

@Composable
fun TetFireworksCanvas(modifier: Modifier = Modifier) {
    val fwPalettes = remember {
        listOf(
            Color(0xFFD97706) to Color(0xFFB91C1C),
            Color(0xFFB91C1C) to Color(0xFFF59E0B),
            Color(0xFF991B1B) to Color(0xFFD97706)
        )
    }
    val dotColors = remember {
        listOf(
            Color(0xFFD97706),
            Color(0xFFB91C1C),
            Color(0xFFF59E0B),
            Color(0xFFDC2626)
        )
    }

    fun randomFirework(): TwinFirework {
        val pair = fwPalettes.random()
        return TwinFirework(
            xRatio = Random.nextFloat() * 0.64f + 0.18f,
            yRatio = Random.nextFloat() * 0.15f + 0.06f,
            maxRadiusDp = Random.nextFloat() * 14f + 32f,
            primaryColor = pair.first,
            secondaryColor = pair.second
        )
    }

    fun randomSparkles(): List<SparkleDot> {
        return List(12) { idx ->
            SparkleDot(
                xRatio = Random.nextFloat() * 0.84f + 0.08f,
                yRatio = Random.nextFloat() * 0.26f + 0.04f,
                driftX = (Random.nextFloat() - 0.5f) * 16f,
                driftY = Random.nextFloat() * 12f + 4f,
                radiusDp = Random.nextFloat() * 1.4f + 1.2f,
                color = dotColors[idx % dotColors.size],
                delayOffset = (idx % 5) * 0.12f
            )
        }
    }

    var currentFw by remember { mutableStateOf(randomFirework()) }
    var sparkles by remember { mutableStateOf(randomSparkles()) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            currentFw = randomFirework()
            sparkles = randomSparkles()
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1.5f,
                animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
            )
            delay(400L)
        }
    }

    val globalT = progress.value

    Canvas(modifier = modifier) {
        val fwT = globalT.coerceIn(0f, 1f)
        if (fwT > 0f && fwT < 1f) {
            val easeOut = 1f - (1f - fwT) * (1f - fwT) * (1f - fwT)
            val fwAlpha = if (fwT < 0.7f) 0.42f else ((1f - fwT) / 0.3f) * 0.42f
            val center = Offset(size.width * currentFw.xRatio, size.height * currentFw.yRatio)
            val maxR = currentFw.maxRadiusDp.dp.toPx()

            val outerR = maxR * easeOut
            val outerInnerR = outerR * (0.28f + 0.55f * fwT)
            for (i in 0 until 16) {
                val angle = Math.toRadians(i * 22.5)
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()

                val pStart = Offset(center.x + outerInnerR * cosA, center.y + outerInnerR * sinA)
                val pEnd = Offset(center.x + outerR * cosA, center.y + outerR * sinA)

                drawLine(
                    color = currentFw.primaryColor.copy(alpha = fwAlpha),
                    start = pStart,
                    end = pEnd,
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = currentFw.primaryColor.copy(alpha = fwAlpha),
                    radius = 1.2.dp.toPx(),
                    center = pEnd
                )
            }

            val innerR = maxR * 0.58f * easeOut
            val innerStartR = innerR * (0.2f + 0.5f * fwT)
            for (i in 0 until 16) {
                val angle = Math.toRadians(i * 22.5 + 11.25)
                val cosA = cos(angle).toFloat()
                val sinA = sin(angle).toFloat()

                drawLine(
                    color = currentFw.secondaryColor.copy(alpha = fwAlpha * 0.8f),
                    start = Offset(center.x + innerStartR * cosA, center.y + innerStartR * sinA),
                    end = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        sparkles.forEach { dot ->
            val dotT = (globalT - dot.delayOffset).coerceIn(0f, 1f)
            if (dotT <= 0f || dotT >= 1f) return@forEach

            val dotAlpha = when {
                dotT < 0.25f -> (dotT / 0.25f) * 0.38f
                else -> ((1f - dotT) / 0.75f) * 0.38f
            }

            val cx = size.width * dot.xRatio + dot.driftX.dp.toPx() * dotT
            val cy = size.height * dot.yRatio + dot.driftY.dp.toPx() * dotT

            drawCircle(
                color = dot.color.copy(alpha = dotAlpha),
                radius = dot.radiusDp.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Hoa văn chỉ vàng & đỏ sơn mài tinh tế ở 2 góc trên màn hình Tiến trình
 */
@Composable
fun TetCornerOrnament(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val redLine = Color(0xFF991B1B).copy(alpha = 0.28f)
        val goldLine = Color(0xFFD97706).copy(alpha = 0.35f)
        val strokeW = 1.2.dp.toPx()

        val outerLen = 58.dp.toPx()
        val innerOffset = 10.dp.toPx()
        val boxSize = 14.dp.toPx()

        // --- Góc trên bên trái ---
        // Đường đỏ ngoài
        drawLine(redLine, Offset(innerOffset, innerOffset), Offset(innerOffset + outerLen, innerOffset), strokeW)
        drawLine(redLine, Offset(innerOffset, innerOffset), Offset(innerOffset, innerOffset + outerLen), strokeW)
        // Đường vàng lồng trong
        drawLine(goldLine, Offset(innerOffset + 6.dp.toPx(), innerOffset + 6.dp.toPx()), Offset(innerOffset + outerLen * 0.72f, innerOffset + 6.dp.toPx()), strokeW)
        drawLine(goldLine, Offset(innerOffset + 6.dp.toPx(), innerOffset + 6.dp.toPx()), Offset(innerOffset + 6.dp.toPx(), innerOffset + outerLen * 0.72f), strokeW)
        // Ô vuông họa tiết nhỏ ở đỉnh góc
        drawRect(
            color = goldLine,
            topLeft = Offset(innerOffset + 3.dp.toPx(), innerOffset + 3.dp.toPx()),
            size = Size(boxSize, boxSize),
            style = Stroke(width = strokeW)
        )

        // --- Góc trên bên phải ---
        val rightX = size.width - innerOffset
        drawLine(redLine, Offset(rightX, innerOffset), Offset(rightX - outerLen, innerOffset), strokeW)
        drawLine(redLine, Offset(rightX, innerOffset), Offset(rightX, innerOffset + outerLen), strokeW)

        drawLine(goldLine, Offset(rightX - 6.dp.toPx(), innerOffset + 6.dp.toPx()), Offset(rightX - outerLen * 0.72f, innerOffset + 6.dp.toPx()), strokeW)
        drawLine(goldLine, Offset(rightX - 6.dp.toPx(), innerOffset + 6.dp.toPx()), Offset(rightX - 6.dp.toPx(), innerOffset + outerLen * 0.72f), strokeW)

        drawRect(
            color = goldLine,
            topLeft = Offset(rightX - 3.dp.toPx() - boxSize, innerOffset + 3.dp.toPx()),
            size = Size(boxSize, boxSize),
            style = Stroke(width = strokeW)
        )
    }
}

@Composable
fun MinimalLogoutButton(
    isTetTheme: Boolean,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onLogout,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (isTetTheme) Color(0xFFE7E5E4) else Color(0xFFE2E8F0)
        ),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Logout,
                contentDescription = "Đăng xuất",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun TetCountdownCard() {
    var remainingMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        val vnTz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        val targetCal = Calendar.getInstance(vnTz).apply {
            set(2027, Calendar.FEBRUARY, 6, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetTime = targetCal.timeInMillis

        while (true) {
            val now = System.currentTimeMillis()
            remainingMillis = (targetTime - now).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val totalSeconds = remainingMillis / 1000L
    val days = totalSeconds / (24 * 3600)
    val hours = (totalSeconds % (24 * 3600)) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    val lacquerRed = Color(0xFF991B1B)
    val mutedGold = Color(0xFFB45309)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFFECACA)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ĐẾM NGƯỢC TẾT ĐINH MÙI 2027",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = mutedGold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TetTimeBox(
                    value = String.format(Locale.getDefault(), "%02d", days),
                    label = "Ngày",
                    boxColor = lacquerRed,
                    labelColor = Color(0xFF78716C)
                )
                TetTimeBox(
                    value = String.format(Locale.getDefault(), "%02d", hours),
                    label = "Giờ",
                    boxColor = lacquerRed,
                    labelColor = Color(0xFF78716C)
                )
                TetTimeBox(
                    value = String.format(Locale.getDefault(), "%02d", minutes),
                    label = "Phút",
                    boxColor = lacquerRed,
                    labelColor = Color(0xFF78716C)
                )
                TetTimeBox(
                    value = String.format(Locale.getDefault(), "%02d", seconds),
                    label = "Giây",
                    boxColor = lacquerRed,
                    labelColor = Color(0xFF78716C)
                )
            }
        }
    }
}

@Composable
private fun TetTimeBox(
    value: String,
    label: String,
    boxColor: Color,
    labelColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = boxColor,
            modifier = Modifier.width(56.dp).height(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = value,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor
        )
    }
}

/**
 * Icon giọt nước dáng thon gọn, mảnh mai (đồng bộ nét 1.5dp với icon Home và Profile)
 */
@Composable
fun WaterDropProgressIcon(
    progress: Float,
    isSelected: Boolean = false,
    modifier: Modifier = Modifier.size(21.dp)
) {
    val clampedProgress = progress.coerceIn(0f, 1f)
    val waterBlue = Color(0xFF0EA5E9)
    val strokeColor = if (isSelected) waterBlue else Color(0xFF64748B)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Tỷ lệ chiều ngang 0.21 -> 0.79 giúp giọt nước thon dài, thanh thoát
        val dropPath = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            cubicTo(
                w * 0.5f, h * 0.08f,
                w * 0.79f, h * 0.45f,
                w * 0.79f, h * 0.65f
            )
            cubicTo(
                w * 0.79f, h * 0.83f,
                w * 0.66f, h * 0.92f,
                w * 0.5f, h * 0.92f
            )
            cubicTo(
                w * 0.34f, h * 0.92f,
                w * 0.21f, h * 0.83f,
                w * 0.21f, h * 0.65f
            )
            cubicTo(
                w * 0.21f, h * 0.45f,
                w * 0.5f, h * 0.08f,
                w * 0.5f, h * 0.08f
            )
            close()
        }

        clipPath(dropPath) {
            if (clampedProgress > 0f) {
                val fillTop = h * (0.92f - 0.84f * clampedProgress)
                drawRect(
                    color = waterBlue.copy(alpha = 0.85f),
                    topLeft = Offset(0f, fillTop),
                    size = Size(w, h - fillTop)
                )
            }
        }

        drawPath(
            path = dropPath,
            color = if (clampedProgress > 0f) waterBlue else strokeColor,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

fun formatMusicTime(milliseconds: Int): String {
    val totalSeconds = (milliseconds / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}