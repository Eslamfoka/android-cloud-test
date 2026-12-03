package kw.nour.cscen

import android.content.Context

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("p", Context.MODE_PRIVATE)
    fun enabled(c: Context) = p(c).getBoolean("on", true)
    fun setEnabled(c: Context, v: Boolean) = p(c).edit().putBoolean("on", v).apply()

    /** Only pure label-like text is kept (no digits, short). Names/IDs/dates with digits are skipped. Stays on the phone until the user taps Share. */
    fun noteUnmapped(c: Context, t: String) {
        if (t.length > 40 || t.any { it.isDigit() || it in '\u0660'..'\u0669' }) return
        val s = p(c).getStringSet("unm", emptySet())!!.toMutableSet()
        if (s.size < 300 && s.add(t.trim())) p(c).edit().putStringSet("unm", s).apply()
    }
    fun unmapped(c: Context): List<String> = p(c).getStringSet("unm", emptySet())!!.sorted()
    fun clearUnmapped(c: Context) = p(c).edit().remove("unm").apply()
}
