package com.smaran.app.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.smaran.app.MainActivity
import com.smaran.app.data.AppDatabase
import com.smaran.app.data.TaskEntity
import com.smaran.app.ui.DateTimeUtils

class PlannedTasksWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dao = AppDatabase.getDatabase(context).taskDao()
        val initialTasks = dao.getPlannedTasksList()

        provideContent {
            val tasks by dao.getPlannedTasks().collectAsState(initial = initialTasks)
            PlannedTasksWidgetContent(tasks = tasks)
        }
    }

    override fun onCompositionError(
        context: Context,
        glanceId: GlanceId,
        appWidgetId: Int,
        throwable: Throwable,
    ) {
        val fallback = RemoteViews(context.packageName, android.R.layout.simple_list_item_1).apply {
            setTextViewText(android.R.id.text1, "Unable to load Smaran planned tasks")
        }
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, fallback)
    }
}

@Composable
private fun PlannedTasksWidgetContent(tasks: List<TaskEntity>) {
    val openAppAction = actionStartActivity<MainActivity>()

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(fixedColor(WidgetBgColor))
            .cornerRadius(16.dp)
            .padding(14.dp)
            .clickable(openAppAction),
    ) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(openAppAction),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Smaran — Planned (${tasks.size})",
                style = TextStyle(
                    color = fixedColor(TextPrimaryColor),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.height(10.dp))

        if (tasks.isEmpty()) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .clickable(openAppAction),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "All clear — no planned tasks",
                    style = TextStyle(
                        color = fixedColor(TextSecondaryColor),
                        fontSize = 13.sp,
                    ),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(items = tasks, itemId = { it.id }) { task ->
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        Column(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .background(fixedColor(CardBgColor))
                                .cornerRadius(12.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .clickable(openAppAction),
                        ) {
                            Text(
                                text = task.text,
                                style = TextStyle(
                                    color = fixedColor(TextPrimaryColor),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 2,
                            )
                            Spacer(modifier = GlanceModifier.height(4.dp))
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = task.plannedAt?.let { DateTimeUtils.formatPlannedDateTime(it) }
                                        ?: "Scheduled",
                                    style = TextStyle(
                                        color = fixedColor(AccentColor),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                )
                                if (task.postponeCount > 0) {
                                    Spacer(modifier = GlanceModifier.width(8.dp))
                                    Box(
                                        modifier = GlanceModifier
                                            .background(fixedColor(BadgeBgColor))
                                            .cornerRadius(6.dp)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = "Postponed ${task.postponeCount}x",
                                            style = TextStyle(
                                                color = fixedColor(BadgeTextColor),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun fixedColor(color: Color) = ColorProvider(day = color, night = color)

private val WidgetBgColor = Color(0xFF141218)
private val CardBgColor = Color(0xFF211F26)
private val TextPrimaryColor = Color(0xFFE6E0E9)
private val TextSecondaryColor = Color(0xFFCAC4D0)
private val AccentColor = Color(0xFFD0BCFF)
private val BadgeBgColor = Color(0xFF4A4458)
private val BadgeTextColor = Color(0xFFEADDFF)
