package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DateTimeFormatters {
    private val dateFormat = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    private val time24Format = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val time12Format = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val fullDateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
    private val dayOfWeekShortFormat = SimpleDateFormat("EEE", Locale.getDefault())
    private val dayNumberFormat = SimpleDateFormat("d", Locale.getDefault())

    fun startOfDayMillis(timeMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayMillis(timeMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val offsetMillis = cal.timeZone.getOffset(nowMillis).toLong()
        return TimeUnit.MILLISECONDS.toDays(nowMillis + offsetMillis)
    }

    fun addDaysAtHour(daysFromToday: Int, hourOfDay: Int = 18, minute: Int = 0): Long {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysFromToday)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun combineDateAndTime(dateMillis: Long, hourOfDay: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dateMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun minutesOfDayAt(timeMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun addHoursFromNow(hours: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        return nowMillis + TimeUnit.HOURS.toMillis(hours.toLong())
    }

    fun greetingForCurrentTime(
        nowMillis: Long = System.currentTimeMillis(),
        languageName: String = Locale.getDefault().displayLanguage
    ): String {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }
            .get(Calendar.HOUR_OF_DAY)
        val lang = languageName.trim().lowercase(Locale.ROOT)
        return when {
            lang.startsWith("fr") -> when (hour) {
                in 5..11 -> "Bonjour"
                in 12..17 -> "Bon après-midi"
                in 18..22 -> "Bonsoir"
                else -> "Bonne soirée"
            }
            lang.startsWith("es") || lang.startsWith("sp") || lang.startsWith("españ") -> when (hour) {
                in 5..11 -> "Buenos días"
                in 12..18 -> "Buenas tardes"
                else -> "Buenas noches"
            }
            lang.startsWith("de") || lang.startsWith("germ") -> when (hour) {
                in 5..11 -> "Guten Morgen"
                in 12..17 -> "Guten Tag"
                else -> "Guten Abend"
            }
            lang.startsWith("it") -> when (hour) {
                in 5..11 -> "Buongiorno"
                in 12..17 -> "Buon pomeriggio"
                else -> "Buonasera"
            }
            lang.startsWith("pt") || lang.startsWith("port") -> when (hour) {
                in 5..11 -> "Bom dia"
                in 12..17 -> "Boa tarde"
                else -> "Boa noite"
            }
            else -> when (hour) {
                in 5..11 -> "Good morning"
                in 12..16 -> "Good afternoon"
                in 17..21 -> "Good evening"
                else -> "Welcome back"
            }
        }
    }

    fun greetingSubtitle(
        nowMillis: Long = System.currentTimeMillis(),
        languageName: String = Locale.getDefault().displayLanguage
    ): String {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }
            .get(Calendar.HOUR_OF_DAY)
        val lang = languageName.trim().lowercase(Locale.ROOT)
        return when {
            lang.startsWith("fr") -> when (hour) {
                in 5..11 -> "Faisons de cette journée une réussite"
                in 12..17 -> "Gardez le cap sur l'essentiel"
                else -> "Clôturez la journée en toute sérénité"
            }
            lang.startsWith("es") || lang.startsWith("sp") || lang.startsWith("españ") -> when (hour) {
                in 5..11 -> "Hagamos que hoy cuente"
                in 12..17 -> "Mantén el enfoque en lo importante"
                else -> "Cierra el día con calma"
            }
            lang.startsWith("de") || lang.startsWith("germ") -> when (hour) {
                in 5..11 -> "Machen wir heute das Beste daraus"
                in 12..17 -> "Bleib fokussiert auf das Wesentliche"
                else -> "Lass den Tag entspannt ausklingen"
            }
            else -> when (hour) {
                in 5..11 -> "Let's make today count"
                in 12..16 -> "Stay focused on what matters most"
                in 17..21 -> "Wrap up smoothly and look ahead"
                else -> "Take stock calmly and plan tomorrow"
            }
        }
    }

    fun formatHeaderDate(nowMillis: Long = System.currentTimeMillis()): String =
        fullDateFormat.format(Date(nowMillis))

    fun formatShortDate(timeMillis: Long): String = dateFormat.format(Date(timeMillis))

    fun formatDayOfWeekShort(timeMillis: Long): String = dayOfWeekShortFormat.format(Date(timeMillis))

    fun formatDayNumber(timeMillis: Long): String = dayNumberFormat.format(Date(timeMillis))

    fun formatTime(timeMillis: Long, use24Hour: Boolean = true): String =
        if (use24Hour) time24Format.format(Date(timeMillis)) else time12Format.format(Date(timeMillis))

    fun formatMinutesOfDay(minutesOfDay: Int, use24Hour: Boolean = true): String {
        val clamped = minutesOfDay.coerceIn(0, 1439)
        val hour = clamped / 60
        val min = clamped % 60
        return if (use24Hour) {
            String.format(Locale.getDefault(), "%02d:%02d", hour, min)
        } else {
            val amPm = if (hour < 12) "AM" else "PM"
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            String.format(Locale.getDefault(), "%d:%02d %s", h12, min, amPm)
        }
    }

    fun formatRelativeDue(
        dueAtMillis: Long?,
        nowMillis: Long = System.currentTimeMillis(),
        use24Hour: Boolean = true
    ): String {
        if (dueAtMillis == null) return "No due date"
        val startToday = startOfDayMillis(nowMillis)
        val endToday = endOfDayMillis(nowMillis)
        val endTomorrow = endToday + TimeUnit.DAYS.toMillis(1)

        return when {
            dueAtMillis < startToday -> {
                val daysLate = ((startToday - startOfDayMillis(dueAtMillis)) / TimeUnit.DAYS.toMillis(1)).coerceAtLeast(1)
                if (daysLate == 1L) "Overdue • Yesterday" else "Overdue • ${daysLate}d ago"
            }
            dueAtMillis < nowMillis && dueAtMillis <= endToday -> {
                "Overdue today • ${formatTime(dueAtMillis, use24Hour)}"
            }
            dueAtMillis <= endToday -> "Today • ${formatTime(dueAtMillis, use24Hour)}"
            dueAtMillis <= endTomorrow -> "Tomorrow • ${formatTime(dueAtMillis, use24Hour)}"
            else -> {
                val daysAhead = ((startOfDayMillis(dueAtMillis) - startToday) / TimeUnit.DAYS.toMillis(1))
                if (daysAhead <= 6) {
                    "In ${daysAhead}d • ${formatShortDate(dueAtMillis)}"
                } else {
                    formatShortDate(dueAtMillis)
                }
            }
        }
    }

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val hours = safe / 60
        val mins = safe % 60
        return when {
            hours == 0 -> "${mins}m"
            mins == 0 -> "${hours}h"
            else -> "${hours}h ${mins}m"
        }
    }
}
