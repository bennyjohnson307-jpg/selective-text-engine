package com.selectivetext

import android.content.Context
import com.selectivetext.engine.MatchMode
import com.selectivetext.engine.Phrase
import org.json.JSONArray
import org.json.JSONObject

/** Stores phrases privately on the device (app-private storage, never sent anywhere). */
class PhraseStore(context: Context) {
    private val prefs = context.getSharedPreferences("phrases", Context.MODE_PRIVATE)

    fun load(): List<Phrase> {
        val raw = prefs.getString("list", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Phrase(
                    id = o.getLong("id"),
                    text = o.getString("text"),
                    category = o.optString("category", ""),
                    enabled = o.optBoolean("enabled", true),
                    mode = try { MatchMode.valueOf(o.optString("mode", "IGNORE_CASE")) } catch (e: Exception) { MatchMode.IGNORE_CASE },
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(list: List<Phrase>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("text", it.text).put("category", it.category)
                .put("enabled", it.enabled).put("mode", it.mode.name))
        }
        prefs.edit().putString("list", arr.toString()).apply()
    }
}
