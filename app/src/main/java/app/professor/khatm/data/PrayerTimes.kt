package app.professor.khatm.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.*

object PrayerTimes {
    class Method(val name: String, val fajr: Double, val isha: Double, val ishaMinutes: Int = 0)

    val METHODS = listOf(
        Method("هەرێمی کوردستان (بەیانی ١٤°)", 14.0, 17.0),
        Method("ڕابیتەی جیهانی ئیسلامی (MWL)", 18.0, 17.0),
        Method("ئوم القرى (مەککە)", 18.5, 0.0, 90),
        Method("دەزگای میسری", 19.5, 17.5),
        Method("زانکۆی کەراچی", 18.0, 18.0),
        Method("ئەمریکای باکوور (ISNA)", 15.0, 15.0),
        Method("دیانەتی تورکیا", 18.0, 17.0),
    )

    val NAMES = arrayOf("بەیانی", "خۆرهەڵاتن", "نیوەڕۆ", "عەسر", "ئێوارە", "خەوتنان")
    val PRAYER_IDX = intArrayOf(0, 2, 3, 4, 5)

    private fun dsin(d: Double) = sin(Math.toRadians(d))
    private fun dcos(d: Double) = cos(Math.toRadians(d))
    private fun dtan(d: Double) = tan(Math.toRadians(d))
    private fun darcsin(x: Double) = Math.toDegrees(asin(x))
    private fun darccos(x: Double) = Math.toDegrees(acos(x))
    private fun darctan2(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun darccot(x: Double) = Math.toDegrees(atan(1 / x))
    private fun fixAngle(a: Double) = a - 360.0 * floor(a / 360.0)
    private fun fixHour(a: Double) = a - 24.0 * floor(a / 24.0)

    private fun julian(y0: Int, m0: Int, d: Int): Double {
        var y = y0; var m = m0
        if (m <= 2) { y -= 1; m += 12 }
        val a = floor(y / 100.0); val b = 2 - a + floor(a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    /** returns Pair(declination, equation of time) */
    private fun sunPos(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    /** Times in hours (local) for: fajr, sunrise, dhuhr, asr, maghrib, isha */
    fun compute(date: LocalDate, lat: Double, lng: Double, method: Method, hanafi: Boolean, adjust: IntArray): DoubleArray {
        val zone = ZoneId.systemDefault()
        val tz = zone.rules.getOffset(date.atTime(12, 0)).totalSeconds / 3600.0
        val jDate = julian(date.year, date.monthValue, date.dayOfMonth) - lng / (15.0 * 24.0)

        fun midDay(t: Double): Double = fixHour(12 - sunPos(jDate + t).second)
        fun angleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sunPos(jDate + t).first
            val noon = midDay(t)
            val x = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat))
            val tt = darccos(x.coerceIn(-1.0, 1.0)) / 15.0
            return noon + if (ccw) -tt else tt
        }
        fun asrTime(factor: Double, t: Double): Double {
            val decl = sunPos(jDate + t).first
            val angle = -darccot(factor + dtan(abs(lat - decl)))
            return angleTime(angle, t, false)
        }

        val fajr = angleTime(method.fajr, 5 / 24.0, true)
        val sunrise = angleTime(0.833, 6 / 24.0, true)
        val dhuhr = midDay(12 / 24.0)
        val asr = asrTime(if (hanafi) 2.0 else 1.0, 13 / 24.0)
        val maghrib = angleTime(0.833, 18 / 24.0, false)
        val isha = if (method.ishaMinutes > 0) maghrib + method.ishaMinutes / 60.0 else angleTime(method.isha, 18 / 24.0, false)

        val times = doubleArrayOf(fajr, sunrise, dhuhr + 1 / 60.0, asr, maghrib + 1 / 60.0, isha)
        for (i in times.indices) times[i] = fixHour(times[i] + tz - lng / 15.0 + adjust[i] / 60.0)
        return times
    }

    private val ZERO = IntArray(6)

    /** "official" when the Kurdistan table is used, else null */
    fun officialSource(): String? {
        if (!Prefs.useOfficial) return null
        val (c, d) = KurdTables.nearest(Prefs.lat.toDouble(), Prefs.lng.toDouble())
        return when {
            d < 20 -> "خشتەی فەرمیی ${c.name}"
            d < 160 -> "خشتەی فەرمیی ${c.name} (ڕێکخراو بۆ شوێنەکەت)"
            else -> null
        }
    }

    fun today(date: LocalDate = LocalDate.now()): DoubleArray {
        val lat = Prefs.lat.toDouble(); val lng = Prefs.lng.toDouble(); val adj = Prefs.adjustArr()
        val calc = compute(date, lat, lng, METHODS.getOrElse(Prefs.method) { METHODS[0] }, Prefs.asrHanafi, adj)
        if (!Prefs.useOfficial) return calc
        val (c, d) = KurdTables.nearest(lat, lng)
        if (d >= 160) return calc
        val tab = KurdTables.table(c.key, date) ?: return calc
        if (d < 20) return DoubleArray(6) { (tab[it] + adj[it]) / 60.0 }
        // Apply the official city's offsets (ministry convention) to the astronomical times of this location
        val mwl = METHODS[1]
        val here = compute(date, lat, lng, mwl, false, ZERO)
        val there = compute(date, c.lat, c.lng, mwl, false, ZERO)
        return DoubleArray(6) { here[it] + (tab[it] / 60.0 - there[it]) + adj[it] / 60.0 }
    }

    /** minutes of day, rounded */
    fun minutes(h: Double): Int = ((h * 60.0) + 0.5).toInt().coerceIn(0, 24 * 60 - 1)

    fun todayMinutes(date: LocalDate = LocalDate.now()): IntArray = today(date).map { minutes(it) }.toIntArray()

    /** Next prayer (index in 0..5 excluding sunrise) and DateTime */
    fun next(now: LocalDateTime = LocalDateTime.now()): Pair<Int, LocalDateTime> {
        val t = todayMinutes(now.toLocalDate())
        val nowMin = now.hour * 60 + now.minute
        for (i in PRAYER_IDX) if (t[i] > nowMin) return i to now.toLocalDate().atStartOfDay().plusMinutes(t[i].toLong())
        val tm = todayMinutes(now.toLocalDate().plusDays(1))
        return 0 to now.toLocalDate().plusDays(1).atStartOfDay().plusMinutes(tm[0].toLong())
    }

    /** 0 = night (after isha / before fajr), 1 = morning (fajr..dhuhr), 2 = day (dhuhr..asr), 3 = evening (asr..isha) */
    fun period(now: LocalDateTime = LocalDateTime.now()): Int {
        val t = todayMinutes(now.toLocalDate()); val m = now.hour * 60 + now.minute
        return when {
            m < t[0] || m >= t[5] -> 0
            m < t[2] -> 1
            m < t[3] -> 2
            else -> 3
        }
    }

    // Qibla
    private const val KAABA_LAT = 21.422487
    private const val KAABA_LNG = 39.826206
    fun qibla(lat: Double = Prefs.lat.toDouble(), lng: Double = Prefs.lng.toDouble()): Double {
        val y = dsin(KAABA_LNG - lng)
        val x = dcos(lat) * dtan(KAABA_LAT) - dsin(lat) * dcos(KAABA_LNG - lng)
        return fixAngle(darctan2(y, x))
    }

    fun distanceToKaabaKm(lat: Double = Prefs.lat.toDouble(), lng: Double = Prefs.lng.toDouble()): Int {
        val dLat = Math.toRadians(KAABA_LAT - lat); val dLng = Math.toRadians(KAABA_LNG - lng)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat)) * cos(Math.toRadians(KAABA_LAT)) * sin(dLng / 2).pow(2)
        return (6371 * 2 * atan2(sqrt(a), sqrt(1 - a))).toInt()
    }

    class City(val name: String, val lat: Float, val lng: Float)
    val CITIES = listOf(
        City("هەولێر", 36.1911f, 44.0092f), City("سلێمانی", 35.5613f, 45.4306f), City("دهۆک", 36.8669f, 42.9503f),
        City("کەرکووک", 35.4681f, 44.3922f), City("هەڵەبجە", 35.1778f, 45.9861f), City("زاخۆ", 37.1436f, 42.6819f),
        City("ڕانیە", 36.2550f, 44.8828f), City("کۆیە", 36.0828f, 44.6286f), City("سۆران", 36.6528f, 44.5444f),
        City("کەلار", 34.6297f, 45.3222f), City("ئاکرێ", 36.7411f, 43.8933f), City("چەمچەماڵ", 35.5306f, 44.8297f),
        City("خانەقین", 34.3486f, 45.3867f), City("تەقتەق", 35.8858f, 44.5869f), City("جەلەولا", 34.2722f, 45.1617f),
        City("قەرەهەنجیر", 35.4706f, 44.6200f), City("شێخان", 36.6931f, 43.3528f), City("دووزخورماتوو", 34.8833f, 44.6333f),
        City("دەربەندیخان٢", 0f, 0f), City("شەقڵاوە", 36.4044f, 44.3214f), City("قەڵادزێ", 36.1825f, 45.1278f),
        City("پێنجوێن", 35.6186f, 45.9447f), City("دەربەندیخان", 35.1131f, 45.6858f), City("مووسڵ", 36.3400f, 43.1300f),
        City("بەغدا", 33.3152f, 44.3661f), City("سنە", 35.3110f, 46.9960f), City("ورمێ", 37.5527f, 45.0761f),
        City("کرماشان", 34.3142f, 47.0650f), City("مەهاباد", 36.7631f, 45.7222f), City("دیاربەکر", 37.9144f, 40.2306f),
        City("وان", 38.5012f, 43.3729f), City("قامیشلۆ", 37.0522f, 41.2311f), City("کۆبانێ", 36.8908f, 38.3536f),
        City("ئیستەنبوڵ", 41.0082f, 28.9784f), City("لەندەن", 51.5072f, -0.1276f), City("بەرلین", 52.5200f, 13.4050f),
        City("ستۆکهۆڵم", 59.3293f, 18.0686f),
    )
}
