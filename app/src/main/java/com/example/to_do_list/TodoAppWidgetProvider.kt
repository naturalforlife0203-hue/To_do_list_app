package com.example.to_do_list

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.*

class TodoAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_todo_layout)

            val intent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_MAIN
                addCategory(Intent.CATEGORY_LAUNCHER)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)
            views.setImageViewResource(R.id.widget_avatar, R.drawable.kokona)

            val userId = FirebaseAuth.getInstance().currentUser?.uid
            val vnTimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).apply { timeZone = vnTimeZone }
            val todayStr = sdf.format(Date())

            val dayViewIds = listOf(
                R.id.day_mon, R.id.day_tue, R.id.day_wed,
                R.id.day_thu, R.id.day_fri, R.id.day_sat, R.id.day_sun
            )
            val dayTextIds = listOf(
                R.id.day_text_mon, R.id.day_text_tue, R.id.day_text_wed,
                R.id.day_text_thu, R.id.day_text_fri, R.id.day_text_sat, R.id.day_text_sun
            )

            if (userId != null) {
                val db = FirebaseFirestore.getInstance()
                db.collection("user_streaks").document(userId).get().addOnSuccessListener { streakDoc ->
                    val penalty = (streakDoc?.getLong("penalty_pct_$todayStr") ?: 0L).toInt()
                    val archivedDone = (streakDoc?.getLong("archived_done_$todayStr") ?: 0L).toInt()
                    @Suppress("UNCHECKED_CAST")
                    val completedDates = streakDoc?.get("completedDates") as? List<String> ?: emptyList()

                    db.collection("tasks").whereEqualTo("userId", userId).get().addOnSuccessListener { taskSnap ->
                        val todayTasks = taskSnap.documents.filter { (it.getString("dateCreatedStr") ?: "") == todayStr }
                        val doneCount = todayTasks.count { it.getBoolean("isCompleted") == true } + archivedDone
                        val totalCount = todayTasks.size + archivedDone

                        val base = if (totalCount > 0) (doneCount.toFloat() / totalCount.toFloat() * 100f).toInt() else 0
                        val finalPercent = (base - penalty).coerceIn(0, 100)

                        views.setTextViewText(R.id.widget_percent_text, "$finalPercent%")
                        views.setProgressBar(R.id.widget_progress_bar, 100, finalPercent, false)

                        when {
                            finalPercent >= 100 -> {
                                views.setTextViewText(R.id.widget_slogan, "Xuất sắc! Đã hoàn thành trọn vẹn 🌟")
                                views.setTextColor(R.id.widget_percent_text, Color.parseColor("#10B981"))
                            }
                            finalPercent >= 50 -> {
                                views.setTextViewText(R.id.widget_slogan, "Đã hơn nửa chặng đường rồi, cố lên! 💪")
                                views.setTextColor(R.id.widget_percent_text, Color.parseColor("#059669"))
                            }
                            finalPercent > 0 -> {
                                views.setTextViewText(R.id.widget_slogan, "Khởi đầu tuyệt vời! Từng bước nào 🌱")
                                views.setTextColor(R.id.widget_percent_text, Color.parseColor("#F59E0B"))
                            }
                            else -> {
                                views.setTextViewText(R.id.widget_slogan, "Ngày mới tràn đầy năng lượng nhé! ☀️")
                                views.setTextColor(R.id.widget_percent_text, Color.parseColor("#64748B"))
                            }
                        }

                        val loopCal = Calendar.getInstance(vnTimeZone).apply {
                            firstDayOfWeek = Calendar.MONDAY
                            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
                        }

                        for (i in 0..6) {
                            val dStr = sdf.format(loopCal.time)
                            val isToday = (dStr == todayStr)
                            val isDone = dStr in completedDates

                            val iconViewId = dayViewIds[i]
                            val labelViewId = dayTextIds[i]

                            if (isToday) {
                                views.setTextColor(labelViewId, Color.parseColor("#C62828"))
                            } else {
                                views.setTextColor(labelViewId, Color.parseColor("#94A3B8"))
                            }

                            if (isDone) {
                                views.setTextViewText(iconViewId, "🧧")
                            } else {
                                views.setTextViewText(iconViewId, "•")
                                views.setTextColor(iconViewId, Color.parseColor("#CBD5E1"))
                            }
                            loopCal.add(Calendar.DAY_OF_MONTH, 1)
                        }

                        appWidgetManager.updateAppWidget(appWidgetId, views)
                    }
                }
            } else {
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        fun triggerWidgetUpdate(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(ComponentName(context, TodoAppWidgetProvider::class.java))
            for (id in ids) {
                updateAppWidget(context, appWidgetManager, id)
            }
        }
    }
}