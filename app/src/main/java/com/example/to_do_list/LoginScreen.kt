package com.example.to_do_list

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

@Composable
fun LoginScreen(
    isTetTheme: Boolean,
    onToggleTheme: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val prefs = remember { context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE) }

    var isSignUpMode by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(prefs.getString("saved_email", "") ?: "") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var rememberMe by remember { mutableStateOf(prefs.getBoolean("remember_me", true)) }
    var isLoading by remember { mutableStateOf(false) }

    var showForgotDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var isSendingReset by remember { mutableStateOf(false) }

    // Bảng màu: Vàng Amber (Theme Tết) / Xanh Ngọc (Theme mặc định)
    val accentColor = if (isTetTheme) Color(0xFFFBC02D) else Color(0xFF10B981)
    val accentDark = if (isTetTheme) Color(0xFFF59E0B) else Color(0xFF059669)
    val softGlowColor = if (isTetTheme) Color(0xFFFFF3C4) else Color(0xFFD1FAE5)
    val goldTrimColor = if (isTetTheme) Color(0xFFFFB300) else Color(0xFFFBBF24) // Viền vàng ánh kim

    // Dialog Khôi phục mật khẩu
    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSendingReset) showForgotDialog = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            title = {
                Text(
                    text = "Khôi phục mật khẩu",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E293B)
                )
            },
            text = {
                Column {
                    Text(
                        text = "Nhập email đã đăng ký, hệ thống sẽ gửi liên kết đặt lại mật khẩu mới:",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        placeholder = { Text("example@gmail.com") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSendingReset,
                    onClick = {
                        val target = resetEmail.trim()
                        if (target.isBlank()) {
                            Toast.makeText(context, "Vui lòng nhập Email!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        isSendingReset = true
                        auth.sendPasswordResetEmail(target)
                            .addOnSuccessListener {
                                isSendingReset = false
                                showForgotDialog = false
                                Toast.makeText(context, "Đã gửi link đặt lại mật khẩu tới $target!", Toast.LENGTH_LONG).show()
                            }
                            .addOnFailureListener { e ->
                                isSendingReset = false
                                Toast.makeText(context, "Lỗi: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isSendingReset) "Đang gửi..." else "Gửi ngay",
                        color = Color(0xFF1E293B),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(enabled = !isSendingReset, onClick = { showForgotDialog = false }) {
                    Text("Hủy", color = Color(0xFF64748B))
                }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // 1. Nền dải sóng lượn + viền vàng mảnh bám sát
        WaveAuthBackground(
            accentColor = accentColor,
            softGlowColor = softGlowColor,
            goldTrimColor = goldTrimColor,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Hiệu ứng pháo hoa bắn lên khi bật Theme Tết
        if (isTetTheme) {
            TetFireworksCanvas(modifier = Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 20.dp)
        ) {
            // Top Bar: Logo & Nút 3 gạch chuyển Theme
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTetTheme) "🧨" else "🌿",
                    fontSize = 26.sp
                )

                Column(
                    modifier = Modifier
                        .clickable { onToggleTheme() }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Box(Modifier.width(22.dp).height(2.5.dp).background(Color(0xFF1E293B), RoundedCornerShape(2.dp)))
                    Box(Modifier.width(16.dp).height(2.5.dp).background(Color(0xFF1E293B), RoundedCornerShape(2.dp)))
                    Box(Modifier.width(22.dp).height(2.5.dp).background(Color(0xFF1E293B), RoundedCornerShape(2.dp)))
                }
            }

            // Đẩy khoảng cách xuống đủ rộng để viền sóng hoàn toàn nằm phía trên chữ Login
            Spacer(modifier = Modifier.height(if (isSignUpMode) 96.dp else 135.dp))

            // Tiêu đề chính
            Text(
                text = if (isSignUpMode) "Create an account" else "Login",
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )

            Spacer(modifier = Modifier.height(26.dp))

            if (isSignUpMode) {
                UnderlineAuthField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    placeholder = "Name",
                    icon = Icons.Outlined.Person,
                    accentColor = accentDark,
                    imeAction = ImeAction.Next,
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
                Spacer(modifier = Modifier.height(20.dp))
            }

            UnderlineAuthField(
                value = email,
                onValueChange = { email = it },
                placeholder = "Email",
                icon = Icons.Outlined.Email,
                accentColor = accentDark,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            UnderlineAuthField(
                value = password,
                onValueChange = { password = it },
                placeholder = "Password",
                icon = Icons.Outlined.Lock,
                accentColor = accentDark,
                isPassword = true,
                passwordVisible = passwordVisible,
                onTogglePassword = { passwordVisible = !passwordVisible },
                imeAction = if (isSignUpMode) ImeAction.Next else ImeAction.Done,
                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                onDone = { focusManager.clearFocus() }
            )

            if (isSignUpMode) {
                Spacer(modifier = Modifier.height(20.dp))
                UnderlineAuthField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    placeholder = "Confirm Password",
                    icon = Icons.Outlined.Lock,
                    accentColor = accentDark,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onTogglePassword = { passwordVisible = !passwordVisible },
                    imeAction = ImeAction.Done,
                    onDone = { focusManager.clearFocus() }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hàng Remember me & Forgot password?
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { rememberMe = !rememberMe }
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(
                                color = if (rememberMe) accentColor else Color(0xFFE2E8F0),
                                shape = RoundedCornerShape(4.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (rememberMe) {
                            Text("✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Remember me",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }

                Text(
                    text = "Forgot password?",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    modifier = Modifier.clickable {
                        resetEmail = email
                        showForgotDialog = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Nút LOGIN / SIGN UP
            Button(
                enabled = !isLoading,
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanEmail = email.trim()
                    val cleanPass = password.trim()

                    if (cleanEmail.isBlank() || cleanPass.isBlank()) {
                        Toast.makeText(context, "Vui lòng nhập Email và Mật khẩu!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanPass.length < 6) {
                        Toast.makeText(context, "Mật khẩu tối thiểu 6 ký tự!", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    prefs.edit()
                        .putBoolean("remember_me", rememberMe)
                        .putString("saved_email", if (rememberMe) cleanEmail else "")
                        .apply()

                    if (isSignUpMode) {
                        if (cleanName.isBlank()) {
                            Toast.makeText(context, "Vui lòng nhập họ tên!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (cleanPass != confirmPassword.trim()) {
                            Toast.makeText(context, "Mật khẩu xác nhận không khớp!", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isLoading = true
                        auth.createUserWithEmailAndPassword(cleanEmail, cleanPass)
                            .addOnSuccessListener { result ->
                                val uid = result.user?.uid ?: ""
                                val userMap = hashMapOf(
                                    "uid" to uid,
                                    "name" to cleanName,
                                    "email" to cleanEmail,
                                    "role" to "user",
                                    "createdAt" to System.currentTimeMillis()
                                )
                                db.collection("users").document(uid)
                                    .set(userMap, SetOptions.merge())
                                    .addOnCompleteListener {
                                        isLoading = false
                                        Toast.makeText(context, "Tạo tài khoản thành công!", Toast.LENGTH_SHORT).show()
                                        onLoginSuccess()
                                    }
                            }
                            .addOnFailureListener { e ->
                                isLoading = false
                                Toast.makeText(context, "Lỗi: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                    } else {
                        isLoading = true
                        auth.signInWithEmailAndPassword(cleanEmail, cleanPass)
                            .addOnSuccessListener { result ->
                                val uid = result.user?.uid ?: ""
                                db.collection("users").document(uid)
                                    .set(mapOf("uid" to uid, "email" to cleanEmail), SetOptions.merge())
                                isLoading = false
                                onLoginSuccess()
                            }
                            .addOnFailureListener {
                                isLoading = false
                                Toast.makeText(context, "Sai Email hoặc Mật khẩu!", Toast.LENGTH_SHORT).show()
                            }
                    }
                },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(color = Color(0xFF0F172A), strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text(
                        text = if (isSignUpMode) "SIGN UP" else "LOGIN",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF0F172A),
                        letterSpacing = 0.8.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSignUpMode) "Already have an account ? " else "Don't have an account ? ",
                    fontSize = 12.sp,
                    color = Color(0xFF475569)
                )
                Text(
                    text = if (isSignUpMode) "Login" else "Sign Up",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentDark,
                    modifier = Modifier.clickable {
                        isSignUpMode = !isSignUpMode
                        confirmPassword = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun UnderlineAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    accentColor: Color,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onNext: (() -> Unit)? = null,
    onDone: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = placeholder,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 14.sp,
                        color = accentColor.copy(alpha = 0.75f)
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = Color(0xFF0F172A),
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(accentColor),
                    visualTransformation = if (isPassword && !passwordVisible) {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { onNext?.invoke() },
                        onDone = { onDone?.invoke() }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // Icon mắt tối giản thay cho emoji
            if (isPassword && onTogglePassword != null) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = "Ẩn/Hiện mật khẩu",
                    tint = Color(0xFF64748B),
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onTogglePassword() }
                )
            }
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = Color(0xFFE2E8F0)
        )
    }
}

@Composable
private fun WaveAuthBackground(
    accentColor: Color,
    softGlowColor: Color,
    goldTrimColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 1. Quầng sáng mềm góc dưới bên phải
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(softGlowColor.copy(alpha = 0.85f), Color.Transparent),
                center = Offset(w * 0.95f, h * 0.88f),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * 0.95f, h * 0.88f)
        )

        // 2. Mảng sóng nền góc trên bên trái (thu gọn chiều cao để không đè vào chữ Login)
        val mainWave = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.68f, 0f)
            cubicTo(
                w * 0.54f, h * 0.06f,
                w * 0.38f, h * 0.05f,
                w * 0.30f, h * 0.11f
            )
            cubicTo(
                w * 0.21f, h * 0.17f,
                w * 0.10f, h * 0.14f,
                0f, h * 0.22f
            )
            close()
        }
        drawPath(
            path = mainWave,
            brush = Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.65f),
                    softGlowColor.copy(alpha = 0.35f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.45f, h * 0.2f)
            )
        )

        // 3. Dải viền sóng chính chạy song song
        val ribbonWave = Path().apply {
            moveTo(w * 0.77f, 0f)
            cubicTo(
                w * 0.63f, h * 0.07f,
                w * 0.44f, h * 0.06f,
                w * 0.35f, h * 0.13f
            )
            cubicTo(
                w * 0.25f, h * 0.20f,
                w * 0.12f, h * 0.17f,
                0f, h * 0.25f
            )
        }
        drawPath(
            path = ribbonWave,
            color = accentColor,
            style = Stroke(width = 20f, cap = StrokeCap.Round)
        )

        // 4. Đường chỉ vàng mảnh bám sát mép ngoài dải sóng tạo điểm nhấn sang trọng
        val goldThinLine = Path().apply {
            moveTo(w * 0.81f, 0f)
            cubicTo(
                w * 0.67f, h * 0.08f,
                w * 0.47f, h * 0.07f,
                w * 0.38f, h * 0.14f
            )
            cubicTo(
                w * 0.28f, h * 0.21f,
                w * 0.14f, h * 0.18f,
                0f, h * 0.268f
            )
        }
        drawPath(
            path = goldThinLine,
            color = goldTrimColor.copy(alpha = 0.85f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}