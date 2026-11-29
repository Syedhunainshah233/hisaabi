package com.syedhunain.hisaabi.util

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.syedhunain.hisaabi.MainActivity
import com.syedhunain.hisaabi.R
import com.syedhunain.hisaabi.data.AppDatabase
import com.syedhunain.hisaabi.data.Prefs
import com.syedhunain.hisaabi.ui.Fmt
import com.syedhunain.hisaabi.ui.Str
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Home screen widget: total to get and to give for the current business. */
class HisaabiWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try {
                render(context.applicationContext, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        /** Redraws every Hisaabi widget on the home screen (call after data changes). */
        fun refresh(context: Context) {
            val ctx = context.applicationContext
            scope.launch {
                runCatching {
                    val manager = AppWidgetManager.getInstance(ctx) ?: return@runCatching
                    val ids = manager.getAppWidgetIds(ComponentName(ctx, HisaabiWidget::class.java))
                    if (ids.isNotEmpty()) render(ctx, manager, ids)
                }
            }
        }

        private suspend fun render(ctx: Context, manager: AppWidgetManager, ids: IntArray) {
            val sp = ctx.getSharedPreferences(Prefs.FILE, Context.MODE_PRIVATE)
            val s = Str(sp.getBoolean(Prefs.KEY_UR, true))
            val cur = sp.getString(Prefs.KEY_CUR, "Rs") ?: "Rs"
            val dao = AppDatabase.get(ctx).dao()
            val books = dao.booksOnce()
            val bookId = sp.getLong(Prefs.KEY_BOOK, 1L).let { id -> if (books.any { it.id == id }) id else books.firstOrNull()?.id ?: 1L }
            val khataIds = dao.khatasOnce().filter { it.bookId == bookId }.map { it.id }.toSet()
            val balances = dao.allTxnsOnce().filter { it.khataId in khataIds }
                .groupBy { it.khataId }
                .map { (_, list) -> list.sumOf { if (it.gave) it.amount else -it.amount } }
            val get = balances.filter { it > 0 }.sum()
            val give = -balances.filter { it < 0 }.sum()
            val title = books.firstOrNull { it.id == bookId }?.name?.takeIf { it.isNotBlank() } ?: "Hisaabi"

            val open = PendingIntent.getActivity(
                ctx, 0,
                Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val views = RemoteViews(ctx.packageName, R.layout.widget_summary).apply {
                setTextViewText(R.id.w_title, title)
                setTextViewText(R.id.w_get_label, s.youWillGet)
                setTextViewText(R.id.w_get, Fmt.money(get, cur))
                setTextViewText(R.id.w_give_label, s.youWillGive)
                setTextViewText(R.id.w_give, Fmt.money(give, cur))
                setOnClickPendingIntent(R.id.w_root, open)
            }
            manager.updateAppWidget(ids, views)
        }
    }
}
