package com.example.to_do_list

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class DailyReminderWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = context.getSharedPreferences("reminder_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("is_enabled", true)) {
            return Result.success()
        }

        val currentUser = FirebaseAuth.getInstance().currentUser ?: return Result.success()
        val vnTimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = vnTimeZone }
        val todayStr = sdf.format(Calendar.getInstance(vnTimeZone).time)

        return try {
            val db = FirebaseFirestore.getInstance()
            val snapshot = db.collection("tasks")
                .whereEqualTo("userId", currentUser.uid)
                .whereEqualTo("dateCreatedStr", todayStr)
                .get(Source.SERVER)
                .await()

            val total = snapshot.size()
            val pending = snapshot.documents.count { it.getBoolean("isCompleted") != true }

            val title: String
            val message: String

            if (total == 0) {
                title = "📅 Kế hoạch hôm nay"
                message = "Bạn chưa lên danh sách công việc cho hôm nay. Dành 1 phút lập mục tiêu nhé!"
            } else if (pending > 0) {
                title = "⏳ Còn $pending công việc chưa xong!"
                message = "Hoàn thành nốt $pending/$total việc hôm nay để giữ vững chuỗi ngày 100% nhé 🔥"
            } else {
                title = "🎉 Tuyệt vời! Đã đạt 100% hôm nay"
                message = "Bạn đã hoàn thành toàn bộ $total công việc trong ngày. Giữ vững phong độ nhé!"
            }

            sendNotification(context, title, message)
            Result.success()
        } catch (e: Exception) {
            sendNotification(
                context,
                "📌 Nhắc nhở công việc hằng ngày",
                "Đừng quên kiểm tra và hoàn thành danh sách việc cần làm hôm nay nhé!"
            )
            Result.success()
        }
    }

    companion object {
        private const val CHANNEL_ID = "todo_daily_reminder_channel"
        private const val WORK_NAME = "daily_custom_reminder_work"

        fun sendNotification(context: Context, title: String, content: String) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc nhở công việc hằng ngày",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Thông báo nhắc nhở tiến độ công việc mỗi ngày"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle(title)
                .setContentText(content)
                .setStyle(NotificationCompat.BigTextStyle().bigText(content))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            manager.notify(System.currentTimeMillis().toInt(), notification)
        }

        fun scheduleDailyReminders(context: Context) {
            val prefs = context.getSharedPreferences("reminder_settings", Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean("is_enabled", true)
            val workManager = WorkManager.getInstance(context)

            if (!isEnabled) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val hour = prefs.getInt("reminder_hour", 20)
            val minute = prefs.getInt("reminder_minute", 0)

            val vnTz = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            val now = Calendar.getInstance(vnTz)
            val target = Calendar.getInstance(vnTz).apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            if (target.timeInMillis <= now.timeInMillis) {
                target.add(Calendar.DAY_OF_MONTH, 1)
            }

            val initialDelayMs = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}