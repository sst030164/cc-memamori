package com.sst030164.memamori.core

/** 直近 [windowSize] 個の値の中央値を返す。検出のばらつきや一瞬の誤検出を抑える。 */
class MedianSmoother(private val windowSize: Int = 5) {
    init {
        require(windowSize >= 1) { "windowSize must be >= 1" }
    }

    private val values = ArrayDeque<Float>(windowSize)

    fun add(value: Float): Float {
        if (values.size == windowSize) values.removeFirst()
        values.addLast(value)
        return current()!!
    }

    fun current(): Float? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2f
    }

    fun reset() = values.clear()
}
