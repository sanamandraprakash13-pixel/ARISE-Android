package com.dayflow.timetable.widget

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.dayflow.timetable.R
import com.dayflow.timetable.data.AppDatabase
import com.dayflow.timetable.data.model.ScheduleTask
import kotlinx.coroutines.runBlocking
import java.time.LocalDate

class TimetableWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return TimetableWidgetFactory(applicationContext)
    }
}

private class TimetableWidgetFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var tasks: List<ScheduleTask> = emptyList()

    override fun onCreate() = Unit

    override fun onDataSetChanged() {
        val todayIso = LocalDate.now().toString()
        tasks = runBlocking {
            AppDatabase.getInstance(context).scheduleTaskDao().getTasksForDate(todayIso)
        }
    }

    override fun onDestroy() {
        tasks = emptyList()
    }

    override fun getCount(): Int = tasks.size

    override fun getViewAt(position: Int): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_task_item)
        if (position !in tasks.indices) return views

        val task = tasks[position]
        val step = position + 1
        views.setTextViewText(R.id.widget_item_title, "#$step ${task.title}")
        views.setTextViewText(
            R.id.widget_item_time,
            "${task.circadianPhase.displayName} • ${task.formattedDuration()} • ${task.category.displayName}"
        )

        if (task.isCompleted) {
            views.setImageViewResource(R.id.widget_item_check, R.drawable.ic_widget_checked)
            views.setTextColor(R.id.widget_item_title, Color.parseColor("#64748B"))
            views.setTextColor(R.id.widget_item_time, Color.parseColor("#475569"))
            views.setInt(
                R.id.widget_item_title,
                "setPaintFlags",
                Paint.STRIKE_THRU_TEXT_FLAG or Paint.ANTI_ALIAS_FLAG
            )
        } else {
            views.setImageViewResource(R.id.widget_item_check, R.drawable.ic_widget_unchecked)
            views.setTextColor(R.id.widget_item_title, Color.parseColor("#F8FAFC"))
            views.setTextColor(R.id.widget_item_time, Color.parseColor("#94A3B8"))
            views.setInt(
                R.id.widget_item_title,
                "setPaintFlags",
                Paint.ANTI_ALIAS_FLAG
            )
        }

        val fillInIntent = Intent().apply {
            putExtra(TimetableWidgetProvider.EXTRA_TASK_ID, task.id)
        }
        views.setOnClickFillInIntent(R.id.widget_item_root, fillInIntent)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = tasks.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
