package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object BirthdayDateUtils {

    val arabicMonths = listOf(
        "يناير",
        "فبراير",
        "مارس",
        "أبريل",
        "مايو",
        "يونيو",
        "يوليو",
        "أغسطس",
        "سبتمبر",
        "أكتوبر",
        "نوفمبر",
        "ديسمبر"
    )

    private val arabicWeekdays = mapOf(
        Calendar.SUNDAY to "الأحد",
        Calendar.MONDAY to "الإثنين",
        Calendar.TUESDAY to "الثلاثاء",
        Calendar.WEDNESDAY to "الأربعاء",
        Calendar.THURSDAY to "الخميس",
        Calendar.FRIDAY to "الجمعة",
        Calendar.SATURDAY to "السبت"
    )

    fun monthName(month: Int): String =
        arabicMonths.getOrElse((month - 1).coerceIn(0, 11)) { arabicMonths.first() }

    fun daysInMonth(month: Int, year: Int?): Int {
        return when (month) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> {
                val y = year ?: 2024 // Allow Feb 29 if birth year is unknown
                if (isLeapYear(y)) 29 else 28
            }
            else -> 31
        }
    }

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun toUiModel(entity: BirthdayEntity, nowMillis: Long = System.currentTimeMillis()): BirthdayUiModel {
        val todayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentYear = todayCal.get(Calendar.YEAR)

        val candidateYear = currentYear
        val safeDayThisYear = coerceDayForYear(entity.birthDay, entity.birthMonth, candidateYear)
        val nextCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, candidateYear)
            set(Calendar.MONTH, entity.birthMonth - 1)
            set(Calendar.DAY_OF_MONTH, safeDayThisYear)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (nextCal.before(todayCal)) {
            val followingYear = currentYear + 1
            val safeDayNextYear = coerceDayForYear(entity.birthDay, entity.birthMonth, followingYear)
            nextCal.set(Calendar.YEAR, followingYear)
            nextCal.set(Calendar.MONTH, entity.birthMonth - 1)
            nextCal.set(Calendar.DAY_OF_MONTH, safeDayNextYear)
        }

        val diffMillis = (nextCal.timeInMillis - todayCal.timeInMillis).coerceAtLeast(0L)
        val daysUntil = TimeUnit.MILLISECONDS.toDays(diffMillis).toInt()
        val isToday = daysUntil == 0

        val turningAge = entity.birthYear?.let { birthYr ->
            val ageAtNext = nextCal.get(Calendar.YEAR) - birthYr
            if (ageAtNext in 0..150) ageAtNext else null
        }

        val currentAge = entity.birthYear?.let { birthYr ->
            val age = if (isToday) {
                currentYear - birthYr
            } else {
                val nextAge = nextCal.get(Calendar.YEAR) - birthYr
                (nextAge - 1).coerceAtLeast(0)
            }
            if (age in 0..150) age else null
        }

        val birthDateFormatted = if (entity.birthYear != null) {
            "${entity.birthDay} ${monthName(entity.birthMonth)} ${entity.birthYear}"
        } else {
            "${entity.birthDay} ${monthName(entity.birthMonth)}"
        }

        val nextWeekday = arabicWeekdays[nextCal.get(Calendar.DAY_OF_WEEK)] ?: ""
        val (zodiacName, zodiacSymbol) = zodiacFor(entity.birthDay, entity.birthMonth)

        return BirthdayUiModel(
            id = entity.id,
            name = entity.name,
            birthDay = entity.birthDay,
            birthMonth = entity.birthMonth,
            birthYear = entity.birthYear,
            relationship = RelationshipType.fromRaw(entity.relationship),
            colorHex = entity.colorHex,
            notes = entity.notes,
            reminderDaysBefore = entity.reminderDaysBefore,
            daysUntilNext = daysUntil,
            currentAge = currentAge,
            turningAge = turningAge,
            isBirthdayToday = isToday,
            formattedBirthDate = birthDateFormatted,
            nextWeekdayArabic = nextWeekday,
            zodiacArabic = zodiacName,
            zodiacSymbol = zodiacSymbol,
            localUpdatedAtMillis = entity.localUpdatedAtMillis
        )
    }

    private fun coerceDayForYear(day: Int, month: Int, year: Int): Int {
        val maxDay = daysInMonth(month, year)
        return day.coerceIn(1, maxDay)
    }

    fun zodiacFor(day: Int, month: Int): Pair<String, String> {
        return when (month) {
            1 -> if (day <= 19) "الجدي" to "♑" else "الدلو" to "♒"
            2 -> if (day <= 18) "الدلو" to "♒" else "الحوت" to "♓"
            3 -> if (day <= 20) "الحوت" to "♓" else "الحمل" to "♈"
            4 -> if (day <= 19) "الحمل" to "♈" else "الثور" to "♉"
            5 -> if (day <= 20) "الثور" to "♉" else "الجوزاء" to "♊"
            6 -> if (day <= 20) "الجوزاء" to "♊" else "السرطان" to "♋"
            7 -> if (day <= 22) "السرطان" to "♋" else "الأسد" to "♌"
            8 -> if (day <= 22) "الأسد" to "♌" else "العذراء" to "♍"
            9 -> if (day <= 22) "العذراء" to "♍" else "الميزان" to "♎"
            10 -> if (day <= 22) "الميزان" to "♎" else "العقرب" to "♏"
            11 -> if (day <= 21) "العقرب" to "♏" else "القوس" to "♐"
            12 -> if (day <= 21) "القوس" to "♐" else "الجدي" to "♑"
            else -> "الحمل" to "♈"
        }
    }

    fun formatBackupTimestamp(date: Date?): String {
        if (date == null) return ""
        val formatter = SimpleDateFormat("d MMM yyyy • hh:mm a", Locale.forLanguageTag("ar"))
        return formatter.format(date)
    }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun currentMonth(): Int = Calendar.getInstance().get(Calendar.MONTH) + 1
}
