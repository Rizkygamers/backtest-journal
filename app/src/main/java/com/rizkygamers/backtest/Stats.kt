package com.rizkygamers.backtest

import kotlin.math.roundToInt

data class Stats(
    val total: Int,
    val wins: Int,
    val losses: Int,
    val winRate: Int,
    val streak: Int,
    val lastWin: Boolean?
)

/** Statistik murni dari daftar hasil trade (true = win). Bisa dites tanpa Android. */
fun computeStats(results: List<Boolean>): Stats {
    val total = results.size
    val wins = results.count { it }
    val losses = total - wins
    val winRate = if (total == 0) 0 else (wins * 100f / total).roundToInt()

    var streak = 0
    var last: Boolean? = null
    for (i in results.indices.reversed()) {
        val r = results[i]
        if (last == null) last = r
        if (r == last) streak++ else break
    }
    return Stats(total, wins, losses, winRate, streak, last)
}