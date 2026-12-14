package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class TaskPriority(
    val code: String,
    val rankOrder: Int,
    val labelMalay: String
) {
    A("A", 0, "KRITIKAL"),
    B("B", 1, "TINGGI"),
    C("C", 2, "SEDERHANA"),
    D("D", 3, "TERJADUAL"),
    E("E", 4, "JANGKA PANJANG");

    companion object {
        fun fromCode(raw: String): TaskPriority {
            val normalized = raw.trim().uppercase(Locale.ROOT)
            return entries.firstOrNull { it.code == normalized } ?: C
        }
    }
}

@Keep
@IgnoreExtraProperties
data class WorkTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val priority: String = TaskPriority.C.code,
    val deadlineEpochMillis: Long = 0L,
    val deadlineLabel: String = "",
    val previousDeadlineLabel: String? = null,
    val notes: String = "",
    val completed: Boolean = false,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priorityEnum: TaskPriority
        get() = TaskPriority.fromCode(priority)
}

@Keep
@IgnoreExtraProperties
data class UserMeta(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seeded: Boolean = false,
    val sfxEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object DeadlineDateUtils {
    private val malayMonthsShort = arrayOf(
        "Jan", "Feb", "Mac", "Apr", "Mei", "Jun",
        "Jul", "Ogos", "Sep", "Okt", "Nov", "Dis"
    )

    private val malayMonthsFull = arrayOf(
        "Januari", "Februari", "Mac", "April", "Mei", "Jun",
        "Julai", "Ogos", "September", "Oktober", "November", "Disember"
    )

    fun utcMidnightMillis(year: Int, monthOneBased: Int, dayOfMonth: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(year, monthOneBased - 1, dayOfMonth, 0, 0, 0)
        return cal.timeInMillis
    }

    fun todayUtcMidnightMillis(): Long {
        val local = Calendar.getInstance()
        return utcMidnightMillis(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH) + 1,
            local.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatShortDate(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochMillis
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        return if (year > currentYear + 1) {
            "${malayMonthsShort[monthIdx]} $year"
        } else {
            "$day ${malayMonthsShort[monthIdx]}"
        }
    }

    fun formatFullDateWithYear(epochMillis: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = epochMillis
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        return "$day ${malayMonthsShort[monthIdx]} $year"
    }

    fun formatTodayHeader(): String {
        val cal = Calendar.getInstance()
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val monthIdx = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        return "$day ${malayMonthsFull[monthIdx]} $year".uppercase(Locale.ROOT)
    }

    fun daysUntil(deadlineEpochMillis: Long): Long {
        val today = todayUtcMidnightMillis()
        val diff = deadlineEpochMillis - today
        return diff / (24L * 60L * 60L * 1000L)
    }

    fun shiftDays(epochMillis: Long, deltaDays: Int): Long {
        return epochMillis + (deltaDays.toLong() * 24L * 60L * 60L * 1000L)
    }

    fun countdownText(deadlineEpochMillis: Long, completed: Boolean): String {
        if (completed) return "SELESAI"
        val days = daysUntil(deadlineEpochMillis)
        return when {
            days < 0L -> "LEWAT ${-days} HARI"
            days == 0L -> "HARI INI"
            days == 1L -> "ESOK"
            days <= 90L -> "$days HARI LAGI"
            else -> {
                val months = (days / 30L).coerceAtLeast(1L)
                "$months BLN LAGI"
            }
        }
    }
}
