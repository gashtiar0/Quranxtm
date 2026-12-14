package app.professor.khatm.data

import android.content.Context
import java.time.LocalDate
import kotlin.math.*

/**
 * Official Kurdistan Region prayer-time tables (same times as the mosques).
 * Data: kurdistan-prayer-times by ahmadsoran (MIT licence), one row per calendar day, minutes of day.
 */
object KurdTables {
    class TCity(val key: String, val name: String, val lat: Double, val lng: Double)

    val CITIES = listOf(
        TCity("erbil", "هەولێر", 36.1911, 44.0092),
        TCity("sulaymaniyah", "سلێمانی", 35.5613, 45.4306),
        TCity("duhok", "دهۆک", 36.8669, 42.9503),
        TCity("kirkuk", "کەرکووک", 35.4681, 44.3922),
        TCity("halabja", "هەڵەبجە", 35.1778, 45.9861),
        TCity("zakho", "زاخۆ", 37.1436, 42.6819),
        TCity("akre", "ئاکرێ", 36.7411, 43.8933),
        TCity("khanaqin", "خانەقین", 34.3486, 45.3867),
        TCity("taqtaq", "تەقتەق", 35.8858, 44.5869),
        TCity("jalawla", "جەلەولا", 34.2722, 45.1617),
        TCity("qara_hanjir", "قەرەهەنجیر", 35.4706, 44.6200),
        TCity("shekhan", "شێخان", 36.6931, 43.3528),
        TCity("tuz_khurma", "دووزخورماتوو", 34.8833, 44.6333),
    )

    private var app: Context? = null
    private val cache = HashMap<String, Map<Int, IntArray>>()
    fun init(ctx: Context) { app = ctx.applicationContext }

    private fun load(key: String): Map<Int, IntArray>? = cache[key] ?: try {
        val m = HashMap<Int, IntArray>()
        app!!.assets.open("kurdistan/$key.txt").bufferedReader().forEachLine { line ->
            if (line.contains(':')) {
                val (md, t) = line.split(':', limit = 2); val (mo, d) = md.split('/')
                m[mo.toInt() * 100 + d.toInt()] = t.split(',').map { it.toInt() }.toIntArray()
            }
        }
        cache[key] = m; m
    } catch (e: Exception) { null }

    fun table(key: String, date: LocalDate): IntArray? = load(key)?.get(date.monthValue * 100 + date.dayOfMonth)

    fun distKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1); val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return 6371 * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Nearest official city and its distance in km */
    fun nearest(lat: Double, lng: Double): Pair<TCity, Double> =
        CITIES.map { it to distKm(lat, lng, it.lat, it.lng) }.minBy { it.second }
}
