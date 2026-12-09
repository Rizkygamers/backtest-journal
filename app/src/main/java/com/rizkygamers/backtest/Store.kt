package com.rizkygamers.backtest

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

fun uid(): String = UUID.randomUUID().toString()

data class Trade(
    val id: String,
    val win: Boolean,
    val note: String,
    val ts: Long
)

data class Session(
    val id: String,
    var name: String,
    val createdAt: Long,
    var targetWR: Int,
    var targetNT: Int,
    var note: String,
    val trades: SnapshotStateList<Trade>
)

/** Persistensi lokal sederhana: SharedPreferences + JSON (tanpa Room). */
object Store {
    private const val PREF = "backtest_v1"
    private const val KEY = "sessions"

    fun load(ctx: Context): List<Session> {
        val raw = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val ts = o.optJSONArray("trades") ?: JSONArray()
                Session(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    createdAt = o.optLong("createdAt"),
                    targetWR = o.optInt("targetWR", 60),
                    targetNT = o.optInt("targetNT", 20),
                    note = o.optString("note"),
                    trades = mutableStateListOf<Trade>().apply {
                        for (j in 0 until ts.length()) {
                            val t = ts.getJSONObject(j)
                            add(Trade(t.getString("id"), t.getBoolean("win"), t.optString("note"), t.optLong("ts")))
                        }
                    }
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(ctx: Context, sessions: List<Session>) {
        val arr = JSONArray()
        sessions.forEach { s ->
            val o = JSONObject()
                .put("id", s.id).put("name", s.name).put("createdAt", s.createdAt)
                .put("targetWR", s.targetWR).put("targetNT", s.targetNT).put("note", s.note)
            val ts = JSONArray()
            s.trades.forEach { t ->
                ts.put(JSONObject().put("id", t.id).put("win", t.win).put("note", t.note).put("ts", t.ts))
            }
            o.put("trades", ts)
            arr.put(o)
        }
        ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putString(KEY, arr.toString()).apply()
    }
}