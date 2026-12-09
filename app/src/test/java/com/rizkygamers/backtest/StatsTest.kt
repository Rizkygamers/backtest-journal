package com.rizkygamers.backtest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsTest {
    @Test
    fun empty() {
        val s = computeStats(emptyList())
        assertEquals(0, s.total)
        assertEquals(0, s.winRate)
        assertNull(s.lastWin)
    }

    @Test
    fun mixed() {
        val s = computeStats(listOf(true, false, true, true))
        assertEquals(4, s.total)
        assertEquals(3, s.wins)
        assertEquals(1, s.losses)
        assertEquals(75, s.winRate)
        assertEquals(2, s.streak)
        assertEquals(true, s.lastWin)
    }

    @Test
    fun allLose() {
        val s = computeStats(listOf(false, false))
        assertEquals(0, s.wins)
        assertEquals(2, s.streak)
        assertEquals(false, s.lastWin)
    }

    @Test
    fun oneWin() {
        assertEquals(100, computeStats(listOf(true)).winRate)
    }
}