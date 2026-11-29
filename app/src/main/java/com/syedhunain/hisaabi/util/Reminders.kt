package com.syedhunain.hisaabi.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.syedhunain.hisaabi.MainActivity
import com.syedhunain.hisaabi.R
import com.syedhunain.hisaabi.data.AppDatabase
import com.syedhunain.hisaabi.data.Prefs
import com.syedhunain.hisaabi.ui.Fmt
import com.syedhunain.hisaabi.ui.Str
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** Runs once a day (around 10 AM) and shows a notification for every khata whose due date has come. */
class DueReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runCatching { Reminders.notifyDue(applicationContext) }
        return Result.success()
    }
}

object Reminders {
    const val EXTRA_KHATA = "open_khata"
    private const val CHANNEL = "due_reminders"
    private const val WORK = "due_reminders"

    fun schedule(ctx: Context) {
        runCatching {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(10, 0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val req = PeriodicWorkRequestBuilder<DueReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }

    fun canNotify(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(ctx: Context, s: Str) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, s.dueChannel, NotificationManager.IMPORTANCE_DEFAULT)
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun notifyDue(ctx: Context) {
        if (!canNotify(ctx)) return
        val sp = ctx.getSharedPreferences(Prefs.FILE, Context.MODE_PRIVATE)
        val s = Str(sp.getBoolean(Prefs.KEY_UR, true))
        val cur = sp.getString(Prefs.KEY_CUR, "Rs") ?: "Rs"
        val dao = AppDatabase.get(ctx).dao()
        val khatas = dao.khatasOnce()
        val txns = dao.allTxnsOnce().groupBy { it.khataId }
        val zone = ZoneId.systemDefault()
        val startToday = LocalDate.now().atStartOfDay(zone).toInstant().toEpochMilli()
        val endToday = LocalDate.now().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        ensureChannel(ctx, s)
        val nm = NotificationManagerCompat.from(ctx)
        for (k in khatas) {
            val due = k.dueDate ?: continue
            if (due >= endToday) continue
            val balance = txns[k.id].orEmpty().sumOf { if (it.gave) it.amount else -it.amount }
            if (balance == 0L) continue
            val money = Fmt.money(balance, cur)
            val title = if (due < startToday) s.dueOverdueTitle else s.dueTodayTitle
            val text = if (balance > 0) s.dueGetText(k.name, money) else s.dueGiveText(k.name, money)
            val open = Intent(ctx, MainActivity::class.java)
                .putExtra(EXTRA_KHATA, k.id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pi = PendingIntent.getActivity(
                ctx, k.id.toInt(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(R.drawable.ic_bell)
                .setColor(0xFF0E5E4E.toInt())
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify(k.id.toInt(), n) }
        }
    }
}
