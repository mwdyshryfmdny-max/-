package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AlMorakmeenDatabase
import com.example.data.model.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class WidgetSnapshot(
    val roomName: String,
    val myPoints: Int,
    val competitorPoints: Int,
    val leaderName: String,
    val myRank: Int,
    val completedTasks: Int,
    val pendingTasks: Int,
    val progressPct: Int,
    val latestAchievement: String,
    val leaderboardText: String,
    val activeChallenge: String,
    val recentActivity: String,
)

object WidgetDataUpdater {
    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            val db = AlMorakmeenDatabase.getInstance(appContext)
            val saved = db.communityAdminDao().getAllWidgetSettings().associateBy { it.appWidgetId }

            updateProvider(
                appContext, manager, SmallMorakmeenWidgetProvider::class.java, saved, "SMALL"
            )
            updateProvider(
                appContext, manager, MediumMorakmeenWidgetProvider::class.java, saved, "MEDIUM"
            )
            updateProvider(
                appContext, manager, LargeMorakmeenWidgetProvider::class.java, saved, "LARGE"
            )
        }
    }

    fun updateSingleWidget(context: Context, appWidgetId: Int, size: String) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        CoroutineScope(Dispatchers.IO).launch {
            val db = AlMorakmeenDatabase.getInstance(appContext)
            val setting = db.communityAdminDao().getWidgetSetting(appWidgetId)
            val snap = loadSnapshot(db, setting?.roomId, setting?.userId)
            val views = buildViews(appContext, size, snap)
            manager.updateAppWidget(appWidgetId, views)
        }
    }

    private suspend fun updateProvider(
        context: Context,
        manager: AppWidgetManager,
        providerClass: Class<*>,
        saved: Map<Int, com.example.data.local.WidgetSettingsEntity>,
        size: String,
    ) {
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        if (ids.isEmpty()) return
        val db = AlMorakmeenDatabase.getInstance(context)
        ids.forEach { widgetId ->
            val setting = saved[widgetId]
            val snap = loadSnapshot(db, setting?.roomId, setting?.userId)
            manager.updateAppWidget(widgetId, buildViews(context, size, snap))
        }
    }

    private suspend fun loadSnapshot(
        db: AlMorakmeenDatabase,
        roomId: String?,
        userId: String?,
    ): WidgetSnapshot {
        if (roomId.isNullOrBlank() || userId.isNullOrBlank()) {
            return WidgetSnapshot(
                roomName = "المراكمين",
                myPoints = 0,
                competitorPoints = 0,
                leaderName = "اختر غرفة من التطبيق",
                myRank = 0,
                completedTasks = 0,
                pendingTasks = 0,
                progressPct = 0,
                latestAchievement = "افتح التطبيق لإعداد الويدجت",
                leaderboardText = "1. —\n2. —\n3. —",
                activeChallenge = "لا يوجد تحدٍ مرتبط",
                recentActivity = "اضغط لفتح التطبيق واختيار الغرفة",
            )
        }
        val room = db.authRoomDao().getRoomById(roomId) ?: return loadSnapshot(db, null, null)
        val members = db.authRoomDao().getRoomMembersOnce(roomId)
        val users = db.authRoomDao().getUsersByIds(members.map { it.userId }).associateBy { it.id }
        val ranked = members.map { m ->
            val pts = db.taskPointsDao().getUserPointsInRoom(roomId, m.userId)
            val name = users[m.userId]?.displayName ?: "عضو"
            Triple(m.userId, name, pts)
        }.sortedByDescending { it.third }

        val myIdx = ranked.indexOfFirst { it.first == userId }
        val myPts = ranked.getOrNull(myIdx)?.third ?: 0
        val competitor = ranked.firstOrNull { it.first != userId }
        val leader = ranked.firstOrNull()

        val tasks = db.taskPointsDao().getTasksForRoomOnce(roomId)
        val completed = tasks.count { it.status == TaskStatus.COMPLETED.name }
        val pending = tasks.count {
            it.status == TaskStatus.NOT_STARTED.name ||
                it.status == TaskStatus.IN_PROGRESS.name ||
                it.status == TaskStatus.OVERDUE.name
        }
        val total = (completed + pending).coerceAtLeast(1)
        val pct = ((completed * 100f) / total).toInt()

        val latestAch = db.taskPointsDao().getAchievementsInRoomOnce(roomId, userId).firstOrNull()?.titleArabic
            ?: "ابدأ أول مهمة لتحصل على وسامك"
        val topChallenge = db.taskPointsDao().getTopActiveChallengeOnce(roomId)?.title ?: "لا يوجد تحدٍ نشط"
        val recentAct = db.communityAdminDao().getRecentActivityLogsOnce(roomId).firstOrNull()?.summaryArabic
            ?: "جاهز للانطلاق اليوم!"

        val lbText = (0 until 3).joinToString("\n") { idx ->
            val entry = ranked.getOrNull(idx)
            if (entry != null) "${idx + 1}. ${entry.second} — ${entry.third} ن" else "${idx + 1}. —"
        }

        return WidgetSnapshot(
            roomName = room.name,
            myPoints = myPts,
            competitorPoints = competitor?.third ?: 0,
            leaderName = leader?.second ?: "—",
            myRank = if (myIdx >= 0) myIdx + 1 else 0,
            completedTasks = completed,
            pendingTasks = pending,
            progressPct = pct,
            latestAchievement = latestAch,
            leaderboardText = lbText,
            activeChallenge = topChallenge,
            recentActivity = recentAct,
        )
    }

    private fun buildViews(context: Context, size: String, snap: WidgetSnapshot): RemoteViews {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            size.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return when (size) {
            "SMALL" -> RemoteViews(context.packageName, R.layout.widget_small).apply {
                setTextViewText(R.id.tv_room_name, snap.roomName)
                setTextViewText(R.id.tv_my_points, snap.myPoints.toString())
                setTextViewText(R.id.tv_competitor_points, snap.competitorPoints.toString())
                setTextViewText(R.id.tv_leader, "المتصدر: ${snap.leaderName}")
                setOnClickPendingIntent(R.id.widget_root_small, pi)
            }
            "MEDIUM" -> RemoteViews(context.packageName, R.layout.widget_medium).apply {
                setTextViewText(R.id.tv_med_room_name, snap.roomName)
                setTextViewText(
                    R.id.tv_med_rank,
                    if (snap.myRank > 0) "المركز #${snap.myRank}" else "المركز —"
                )
                setTextViewText(R.id.tv_med_points, snap.myPoints.toString())
                setTextViewText(R.id.tv_med_pending, snap.pendingTasks.toString())
                setTextViewText(R.id.tv_med_achievement, "آخر إنجاز: ${snap.latestAchievement}")
                setOnClickPendingIntent(R.id.widget_root_medium, pi)
            }
            else -> RemoteViews(context.packageName, R.layout.widget_large).apply {
                setTextViewText(R.id.tv_lg_room_name, snap.roomName)
                setTextViewText(R.id.tv_lg_progress_pct, "${snap.progressPct}%")
                setTextViewText(
                    R.id.tv_lg_tasks_summary,
                    "المهام: ${snap.completedTasks} مكتملة • ${snap.pendingTasks} معلقة"
                )
                setTextViewText(R.id.tv_lg_leaderboard, snap.leaderboardText)
                setTextViewText(R.id.tv_lg_challenge, "التحدي النشط: ${snap.activeChallenge}")
                setTextViewText(R.id.tv_lg_activity, "آخر نشاط: ${snap.recentActivity}")
                setOnClickPendingIntent(R.id.widget_root_large, pi)
            }
        }
    }
}
