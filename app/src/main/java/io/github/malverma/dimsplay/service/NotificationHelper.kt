package io.github.malverma.dimsplay.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.core.app.NotificationCompat
import io.github.malverma.dimsplay.MainActivity
import io.github.malverma.dimsplay.R
import io.github.malverma.dimsplay.data.MAX_LEVEL
import io.github.malverma.dimsplay.data.ScreenFilter

/**
 * Builds the dimming notification. Notifications can't hold real sliders, so each control is a bar
 * of [SEGMENTS] tappable steps: tapping a step sets the level to that step's value.
 */
class NotificationHelper(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun createChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun build(level: Int, filter: ScreenFilter, filterStrength: Int): Notification {
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val stop = serviceIntent(REQUEST_STOP, DimService.ACTION_STOP)

        val collapsed = RemoteViews(context.packageName, R.layout.notification_collapsed).apply {
            setTextViewText(R.id.dim_value, percent(level))
            fillBar(R.id.dim_bar, level, R.drawable.segment_on, DimService.ACTION_SET_LEVEL, REQUEST_DIM)
            setOnClickPendingIntent(R.id.stop, stop)
        }
        val expanded = RemoteViews(context.packageName, R.layout.notification_expanded).apply {
            setTextViewText(R.id.dim_value, percent(level))
            fillBar(R.id.dim_bar, level, R.drawable.segment_on, DimService.ACTION_SET_LEVEL, REQUEST_DIM)
            val filterName = filterName(filter)
            if (filterName == null) {
                setViewVisibility(R.id.filter_section, android.view.View.GONE)
            } else {
                setTextViewText(R.id.filter_label, context.getString(R.string.filter_strength_label, filterName))
                setTextViewText(R.id.filter_value, percent(filterStrength))
                val segment = if (filter == ScreenFilter.RED_LIGHT) R.drawable.segment_red else R.drawable.segment_blue
                fillBar(R.id.filter_bar, filterStrength, segment, DimService.ACTION_SET_FILTER_STRENGTH, REQUEST_FILTER)
            }
            setOnClickPendingIntent(R.id.stop, stop)
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(context.getColor(R.color.accent))
            // Title and text are what the lock screen and accessibility services read.
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text(level, filter))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun update(level: Int, filter: ScreenFilter, filterStrength: Int) {
        manager.notify(NOTIFICATION_ID, build(level, filter, filterStrength))
    }

    /** Fills [barId] with segments; those at or below [value] are drawn with [onSegment]. */
    private fun RemoteViews.fillBar(@IdRes barId: Int, value: Int, @DrawableRes onSegment: Int, action: String, requestBase: Int) {
        removeAllViews(barId)
        for (step in 1..SEGMENTS) {
            val stepValue = step * MAX_LEVEL / SEGMENTS
            val segment = RemoteViews(context.packageName, R.layout.notification_segment).apply {
                setImageViewResource(R.id.segment_bar, if (stepValue <= value) onSegment else R.drawable.segment_off)
                setContentDescription(R.id.segment, percent(stepValue))
                setOnClickPendingIntent(R.id.segment, serviceIntent(requestBase + step, action, stepValue))
            }
            addView(barId, segment)
        }
    }

    private fun percent(value: Int) = context.getString(R.string.percent, value)

    private fun filterName(filter: ScreenFilter): String? = when (filter) {
        ScreenFilter.OFF -> null
        ScreenFilter.BLUE_LIGHT -> context.getString(R.string.filter_blue)
        ScreenFilter.RED_LIGHT -> context.getString(R.string.filter_red)
    }

    private fun text(level: Int, filter: ScreenFilter): String {
        val dim = context.getString(R.string.notification_text, level)
        val name = filterName(filter) ?: return dim
        return context.getString(R.string.notification_text_filter, dim, name)
    }

    private fun serviceIntent(requestCode: Int, action: String, value: Int = 0): PendingIntent =
        PendingIntent.getService(
            context,
            requestCode,
            DimService.intent(context, action, value),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    companion object {
        const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "dimming"
        private const val SEGMENTS = 10
        private const val REQUEST_STOP = 1
        private const val REQUEST_DIM = 100
        private const val REQUEST_FILTER = 200
    }
}
