package com.example.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.example.data.model.CircleEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

data class CalendarBusyBlock(
    val startMs: Long,
    val endMs: Long,
    val dayKey: String
)

data class DeviceCalendarEvent(
    val id: Long,
    val title: String,
    val location: String,
    val startMs: Long,
    val endMs: Long,
    val allDay: Boolean,
    val dayKey: String,
    val colorInt: Int?
)

object DeviceContextHelper {

    fun readBatteryPercent(context: Context): Int? {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    return@runCatching ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
                }
            }
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val prop = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (prop in 0..100) prop else null
        }.getOrNull()
    }

    fun formatBatteryFreshness(batteryPercent: Int?, updatedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String? {
        if (batteryPercent == null || batteryPercent !in 0..100) return null
        if (updatedAtMs <= 0L) return "$batteryPercent%"
        val diffMin = ((nowMs - updatedAtMs).coerceAtLeast(0L) / 60_000L)
        val ago = when {
            diffMin < 1L -> "just now"
            diffMin < 60L -> "${diffMin}m ago"
            diffMin < 1_440L -> "${diffMin / 60L}h ago"
            else -> "${diffMin / 1_440L}d ago"
        }
        return "$batteryPercent% · $ago"
    }

    fun addEventToDeviceCalendar(context: Context, event: CircleEvent): Boolean {
        val startMs = event.eventDateEpochMs.takeIf { it > 0L }
            ?: event.leadingProposedDateEpochMs()
            ?: return false
        val endMs = startMs + TimeUnit.HOURS.toMillis(2)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, event.title)
            putExtra(CalendarContract.Events.DESCRIPTION, event.description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, event.locationName)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openNavigation(context: Context, latitude: Double, longitude: Double, label: String): Boolean {
        val encoded = Uri.encode(label.ifBlank { "Location" })
        val uri = if (latitude != 0.0 || longitude != 0.0) {
            Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encoded)")
        } else {
            Uri.parse("geo:0,0?q=$encoded")
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun hasCalendarReadPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun loadBusyBlocks(
        context: Context,
        startMs: Long,
        endMs: Long
    ): List<CalendarBusyBlock> = withContext(Dispatchers.IO) {
        if (!hasCalendarReadPermission(context)) return@withContext emptyList()
        val blocks = mutableListOf<CalendarBusyBlock>()
        runCatching {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMs)
            ContentUris.appendId(builder, endMs)
            val projection = arrayOf(
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.AVAILABILITY
            )
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val availIdx = cursor.getColumnIndex(CalendarContract.Instances.AVAILABILITY)
                val cal = Calendar.getInstance()
                while (cursor.moveToNext() && blocks.size < 160) {
                    val avail = if (availIdx >= 0) cursor.getInt(availIdx) else CalendarContract.Events.AVAILABILITY_BUSY
                    if (avail == CalendarContract.Events.AVAILABILITY_FREE) continue
                    val b = if (beginIdx >= 0) cursor.getLong(beginIdx) else continue
                    val e = if (endIdx >= 0) cursor.getLong(endIdx) else b + TimeUnit.HOURS.toMillis(1)
                    cal.timeInMillis = b
                    val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                    blocks += CalendarBusyBlock(startMs = b, endMs = e, dayKey = dayKey)
                }
            }
        }
        blocks
    }

    suspend fun loadPersonalCalendarEvents(
        context: Context,
        startMs: Long,
        endMs: Long
    ): List<DeviceCalendarEvent> = withContext(Dispatchers.IO) {
        if (!hasCalendarReadPermission(context)) return@withContext emptyList()
        val events = mutableListOf<DeviceCalendarEvent>()
        runCatching {
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startMs)
            ContentUris.appendId(builder, endMs)
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.DISPLAY_COLOR
            )
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val locIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Instances.DISPLAY_COLOR)
                val cal = Calendar.getInstance()
                while (cursor.moveToNext() && events.size < 200) {
                    val b = if (beginIdx >= 0) cursor.getLong(beginIdx) else continue
                    val e = if (endIdx >= 0) cursor.getLong(endIdx) else b + TimeUnit.HOURS.toMillis(1)
                    val title = if (titleIdx >= 0) cursor.getString(titleIdx).orEmpty().ifBlank { "Untitled event" } else "Untitled event"
                    val loc = if (locIdx >= 0) cursor.getString(locIdx).orEmpty() else ""
                    val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                    val color = if (colorIdx >= 0 && !cursor.isNull(colorIdx)) cursor.getInt(colorIdx) else null
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else b
                    cal.timeInMillis = b
                    val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                    events += DeviceCalendarEvent(
                        id = id,
                        title = title,
                        location = loc,
                        startMs = b,
                        endMs = e,
                        allDay = allDay,
                        dayKey = dayKey,
                        colorInt = color
                    )
                }
            }
        }
        events
    }

    fun dayKeyForEpoch(epochMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }
}
