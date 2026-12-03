package kw.nour.cscen

import android.content.Context
import org.json.JSONObject

object Dictionary {
    private var exact = HashMap<String, String>()
    private var parts = listOf<Pair<String, String>>()

    fun norm(s: String): String = s
        .replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace(Regex("[\\u0623\\u0625\\u0622]"), "\u0627")
        .replace('\u0649', '\u064A')
        .replace(Regex("\\s+"), " ").trim()

    fun load(ctx: Context) {
        val o = JSONObject(ctx.assets.open("dictionary.json").bufferedReader().readText())
        val e = HashMap<String, String>()
        for (k in o.keys()) e[norm(k)] = o.getString(k)
        exact = e
        parts = e.entries.map { it.key to it.value }.filter { it.first.length >= 3 }.sortedByDescending { it.first.length }
    }

    private fun digits(s: String): String = buildString {
        for (c in s) append(if (c in '\u0660'..'\u0669') ('0' + (c - '\u0660')) else if (c in '\u06F0'..'\u06F9') ('0' + (c - '\u06F0')) else c)
    }

    /** Returns English text, or null if nothing known. Exact match first, then phrase replacement. */
    fun translate(raw: String): String? {
        val n = norm(digits(raw))
        if (n.isEmpty()) return null
        exact[n]?.let { return it }
        var out = n; var hit = false
        for ((ar, en) in parts) if (out.contains(ar)) { out = out.replace(ar, en); hit = true }
        return if (hit) out else null
    }

    fun hasArabic(s: String) = s.any { it in '\u0600'..'\u06FF' }
}
