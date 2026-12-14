package com.sst030164.memamori.data

import android.content.Context

/** 校正定数（距離 × 目の間隔px）を端末内に保存する。 */
class CalibrationStore(context: Context) {
    private val prefs = context.getSharedPreferences("memamori", Context.MODE_PRIVATE)

    fun load(): Float? = prefs.getFloat(KEY, 0f).takeIf { it > 0f }

    fun save(constant: Float) = prefs.edit().putFloat(KEY, constant).apply()

    fun clear() = prefs.edit().remove(KEY).apply()

    private companion object {
        const val KEY = "calibration_constant"
    }
}
