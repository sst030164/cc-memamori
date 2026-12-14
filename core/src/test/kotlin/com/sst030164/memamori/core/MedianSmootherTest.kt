package com.sst030164.memamori.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MedianSmootherTest {
    @Test
    fun emptyIsNull() {
        assertNull(MedianSmoother().current())
    }

    @Test
    fun rejectsSingleOutlier() {
        val s = MedianSmoother(5)
        listOf(40f, 41f, 39f, 10f, 40f).forEach { s.add(it) }
        assertEquals(40f, s.current()!!, 0.001f)
    }

    @Test
    fun keepsOnlyLatestWindow() {
        val s = MedianSmoother(3)
        listOf(1f, 2f, 3f, 100f, 101f).forEach { s.add(it) }
        assertEquals(100f, s.current()!!, 0.001f)
    }

    @Test
    fun evenCountAveragesMiddle() {
        val s = MedianSmoother(4)
        listOf(10f, 20f).forEach { s.add(it) }
        assertEquals(15f, s.current()!!, 0.001f)
    }

    @Test
    fun resetClears() {
        val s = MedianSmoother()
        s.add(1f)
        s.reset()
        assertNull(s.current())
    }
}
