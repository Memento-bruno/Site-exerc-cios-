package br.com.rumoaos5km.kmp

import kotlin.math.pow

/** O java.lang.Math, só com o que o app usa. */
object Math {
    const val PI: Double = kotlin.math.PI
    const val E: Double = kotlin.math.E
    fun floor(x: Double): Double = kotlin.math.floor(x)
    fun ceil(x: Double): Double = kotlin.math.ceil(x)
    fun round(x: Double): Long = kotlin.math.floor(x + 0.5).toLong()
    fun round(x: Float): Int = kotlin.math.floor(x + 0.5f).toInt()
    fun floorMod(x: Int, y: Int): Int = ((x % y) + y) % y
    fun floorMod(x: Long, y: Long): Long = ((x % y) + y) % y
    fun floorMod(x: Long, y: Int): Int = (((x % y) + y) % y).toInt()
    fun floorDiv(x: Int, y: Int): Int = x.floorDiv(y)
    fun toRadians(deg: Double): Double = deg / 180.0 * kotlin.math.PI
    fun toDegrees(rad: Double): Double = rad * 180.0 / kotlin.math.PI
    fun pow(a: Double, b: Double): Double = a.pow(b)
    fun sqrt(x: Double): Double = kotlin.math.sqrt(x)
    fun abs(x: Double): Double = kotlin.math.abs(x)
    fun abs(x: Int): Int = kotlin.math.abs(x)
    fun max(a: Int, b: Int): Int = kotlin.math.max(a, b)
    fun min(a: Int, b: Int): Int = kotlin.math.min(a, b)
    fun max(a: Double, b: Double): Double = kotlin.math.max(a, b)
    fun min(a: Double, b: Double): Double = kotlin.math.min(a, b)
    fun sin(x: Double): Double = kotlin.math.sin(x)
    fun cos(x: Double): Double = kotlin.math.cos(x)
    fun atan2(y: Double, x: Double): Double = kotlin.math.atan2(y, x)
}
