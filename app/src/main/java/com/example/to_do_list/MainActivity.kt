package com.example.to_do_list

import android.content.Context
import android.media.MediaPlayer
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private val playlist = listOf(
        R.raw.nhac_tet_xua to "nhac_tet_xua.mp3",
        R.raw.nhac_tuoi_tho to "nhac_tuoi_tho.mp3"
    )
    private var currentTrackIndex = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        DailyReminderWorker.scheduleDailyReminders(this)

        val prefs = getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val savedTetTheme = prefs.getBoolean("is_tet_theme", true)

        setContent {
            var isTetTheme by remember { mutableStateOf(savedTetTheme) }
            val auth = FirebaseAuth.getInstance()
            val db = remember { FirebaseFirestore.getInstance() }
            val currentUser = auth.currentUser
            val context = LocalContext.current

            // Trạng thái phân quyền: null = đang kiểm tra, "admin" hoặc "user"
            var userRole by remember { mutableStateOf<String?>(null) }

            DisposableEffect(currentUser?.uid) {
                if (currentUser == null) {
                    userRole = null
                    onDispose { }
                } else {
                    val sub = db.collection("users").document(currentUser.uid)
                        .addSnapshotListener { doc, error ->
                            if (error != null) {
                                Toast.makeText(
                                    context,
                                    "Lỗi Firestore: ${error.message}",
                                    Toast.LENGTH_LONG
                                ).show()
                                userRole = "user"
                                return@addSnapshotListener
                            }
                            if (doc != null && doc.exists()) {
                                userRole = doc.getString("role")?.trim()?.lowercase() ?: "user"
                            } else {
                                Toast.makeText(
                                    context,
                                    "Không thấy users/${currentUser.uid}",
                                    Toast.LENGTH_LONG
                                ).show()
                                userRole = "user"
                            }
                        }
                    onDispose { sub.remove() }
                }
            }

            var isMusicPlaying by remember { mutableStateOf(false) }
            var currentPos by remember { mutableIntStateOf(0) }
            var totalDuration by remember { mutableIntStateOf(0) }
            var currentTrackTitle by remember { mutableStateOf(playlist[currentTrackIndex].second) }

            LaunchedEffect(isTetTheme, userRole) {
                if (!isTetTheme || userRole == "admin") {
                    stopMusic()
                    isMusicPlaying = false
                    currentPos = 0
                    totalDuration = 0
                }
            }

            LaunchedEffect(isMusicPlaying) {
                while (isMusicPlaying) {
                    currentPos = mediaPlayer?.currentPosition ?: 0
                    totalDuration = mediaPlayer?.duration ?: 0
                    delay(500)
                }
            }

            if (currentUser != null) {
                when (userRole) {
                    null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (isTetTheme) Color(0xFFFFFBEB) else Color(0xFFF0FDF4)),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = if (isTetTheme) Color(0xFFD97706) else Color(0xFF059669)
                            )
                        }
                    }
                    "admin" -> {
                        AdminDashboardScreen(
                            adminEmail = currentUser.email ?: "",
                            isTetTheme = isTetTheme,
                            onToggleTheme = {
                                val newTheme = !isTetTheme
                                isTetTheme = newTheme
                                prefs.edit().putBoolean("is_tet_theme", newTheme).apply()
                            },
                            onLogout = {
                                stopMusic()
                                auth.signOut()
                                recreate()
                            }
                        )
                    }
                    else -> {
                        TodoScreen(
                            userId = currentUser.uid,
                            userEmail = currentUser.email ?: "",
                            isTetTheme = isTetTheme,
                            isMusicPlaying = isMusicPlaying,
                            musicTrackTitle = currentTrackTitle,
                            availableTracks = playlist.map { it.second },
                            musicCurrentPosition = currentPos,
                            musicDuration = totalDuration,
                            onToggleMusic = {
                                if (mediaPlayer?.isPlaying == true) {
                                    mediaPlayer?.pause()
                                    isMusicPlaying = false
                                } else {
                                    if (mediaPlayer == null) {
                                        startTrack(currentTrackIndex)
                                    } else {
                                        mediaPlayer?.start()
                                    }
                                    isMusicPlaying = true
                                    totalDuration = mediaPlayer?.duration ?: 0
                                    currentTrackTitle = playlist[currentTrackIndex].second
                                }
                            },
                            onSelectTrack = { trackName: String ->
                                val idx = playlist.indexOfFirst { it.second == trackName }
                                if (idx != -1) {
                                    currentTrackIndex = idx
                                    startTrack(currentTrackIndex)
                                    isMusicPlaying = true
                                    totalDuration = mediaPlayer?.duration ?: 0
                                    currentTrackTitle = playlist[currentTrackIndex].second
                                }
                            },
                            onSeekByOffset = { offsetMs: Int ->
                                val cur = mediaPlayer?.currentPosition ?: 0
                                val dur = mediaPlayer?.duration ?: 0
                                val target = (cur + offsetMs).coerceIn(0, dur)
                                mediaPlayer?.seekTo(target)
                                currentPos = target
                            },
                            onSeekMusic = { newPosMs: Int ->
                                mediaPlayer?.seekTo(newPosMs)
                                currentPos = newPosMs
                            },
                            onToggleTheme = {
                                val newTheme = !isTetTheme
                                isTetTheme = newTheme
                                prefs.edit().putBoolean("is_tet_theme", newTheme).apply()
                            },
                            onLogout = {
                                stopMusic()
                                auth.signOut()
                                recreate()
                            }
                        )
                    }
                }
            } else {
                stopMusic()
                LoginScreen(
                    isTetTheme = isTetTheme,
                    onToggleTheme = {
                        val newTheme = !isTetTheme
                        isTetTheme = newTheme
                        prefs.edit().putBoolean("is_tet_theme", newTheme).apply()
                    },
                    onLoginSuccess = { recreate() }
                )
            }
        }
    }

    private fun startTrack(index: Int) {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer.create(this, playlist[index].first).apply {
                isLooping = true
                setVolume(0.5f, 0.5f)
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun stopMusic() {
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onPause() {
        super.onPause()
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.pause()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopMusic()
    }
}