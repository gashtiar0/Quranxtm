package app.professor.khatm.data

import android.icu.util.IslamicCalendar
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Calendar

object Dates {
    val HIJRI_MONTHS = arrayOf(
        "موحەڕڕەم", "سەفەر", "ڕەبیعولئەووەڵ", "ڕەبیعولئاخیر", "جومادەلئوولا", "جومادەلئاخیرە",
        "ڕەجەب", "شەعبان", "ڕەمەزان", "شەوواڵ", "زولقەعدە", "زولحیججە"
    )
    val MONTHS = arrayOf(
        "کانوونی دووەم", "شوبات", "ئازار", "نیسان", "ئایار", "حوزەیران",
        "تەممووز", "ئاب", "ئەیلوول", "تشرینی یەکەم", "تشرینی دووەم", "کانوونی یەکەم"
    )

    fun weekday(d: LocalDate): String = when (d.dayOfWeek) {
        DayOfWeek.SATURDAY -> "شەممە"
        DayOfWeek.SUNDAY -> "یەکشەممە"
        DayOfWeek.MONDAY -> "دووشەممە"
        DayOfWeek.TUESDAY -> "سێشەممە"
        DayOfWeek.WEDNESDAY -> "چوارشەممە"
        DayOfWeek.THURSDAY -> "پێنجشەممە"
        else -> "هەینی"
    }

    /** Triple(day, month 0-based, year) */
    fun hijri(d: LocalDate = LocalDate.now()): Triple<Int, Int, Int> = try {
        val cal = IslamicCalendar()
        cal.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        val g = Calendar.getInstance()
        g.set(d.year, d.monthValue - 1, d.dayOfMonth, 12, 0, 0)
        cal.timeInMillis = g.timeInMillis
        Triple(cal.get(IslamicCalendar.DAY_OF_MONTH), cal.get(IslamicCalendar.MONTH), cal.get(IslamicCalendar.YEAR))
    } catch (e: Throwable) { Triple(1, 0, 1448) }

    fun hijriText(d: LocalDate = LocalDate.now()): String {
        val (day, m, y) = hijri(d)
        return "${Ku.num(day)}ی ${HIJRI_MONTHS[m]} ${Ku.num(y)}"
    }

    fun gregText(d: LocalDate = LocalDate.now()): String =
        "${weekday(d)}، ${Ku.num(d.dayOfMonth)}ی ${MONTHS[d.monthValue - 1]} ${Ku.num(d.year)}"

    /** Special day message, if any */
    fun occasion(d: LocalDate = LocalDate.now()): String? {
        val (day, m, _) = hijri(d)
        return when {
            m == 8 -> "مانگی ڕەمەزانی پیرۆز 🌙"
            m == 9 && day <= 3 -> "جەژنی ڕەمەزان پیرۆز بێت"
            m == 11 && day == 9 -> "ڕۆژی عەرەفە — ڕۆژووی سوننەتە"
            m == 11 && day in 10..13 -> "جەژنی قوربان پیرۆز بێت"
            m == 11 && day < 9 -> "دە ڕۆژە پیرۆزەکەی زولحیججە"
            m == 0 && day in 9..10 -> "ڕۆژانی تاسووعا و عاشووڕا — ڕۆژووی سوننەتە"
            day in 13..15 -> "ڕۆژانی بیض — ڕۆژووی سوننەتە"
            d.dayOfWeek == DayOfWeek.FRIDAY -> "هەینییەکی پیرۆز — سورەتی کەهف و صەلەوات"
            d.dayOfWeek == DayOfWeek.MONDAY || d.dayOfWeek == DayOfWeek.THURSDAY -> "ڕۆژووی سوننەتی ${weekday(d)}"
            else -> null
        }
    }
}
