package kw.nour.cscen

import android.accessibilityservice.AccessibilityService
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import android.view.View
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/** Draws English labels over Arabic labels of the CSC KW app. Never reads input fields, never stores or sends text. */
class OverlayService : AccessibilityService() {
    private class Item(val r: Rect, val text: String)
    private var items = listOf<Item>()
    private lateinit var wm: WindowManager
    private var view: View? = null
    private val h = Handler(Looper.getMainLooper())
    private val refresh = Runnable { scan() }

    override fun onServiceConnected() {
        Dictionary.load(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val v = object : View(this) {
            val bg = Paint().apply { color = Color.rgb(255, 250, 235) }
            val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(20, 20, 20); isFakeBoldText = true }
            override fun onDraw(c: Canvas) {
                if (!Prefs.enabled(context)) return
                for (i in items) {
                    c.drawRect(i.r, bg)
                    var size = i.r.height() * 0.62f
                    fg.textSize = size
                    val w = fg.measureText(i.text)
                    if (w > i.r.width() - 8) { size *= (i.r.width() - 8) / w; fg.textSize = maxOf(size, 18f) }
                    c.drawText(i.text, i.r.left + 4f, i.r.centerY() + fg.textSize * 0.35f, fg)
                }
            }
        }
        val lp = WindowManager.LayoutParams(
            -1, -1, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        wm.addView(v, lp); view = v
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e?.packageName != "kw.gov.csc.diwani") { if (items.isNotEmpty()) { items = listOf(); view?.invalidate() }; return }
        h.removeCallbacks(refresh); h.postDelayed(refresh, 120)
    }

    private fun scan() {
        val root = rootInActiveWindow ?: return
        if (root.packageName != "kw.gov.csc.diwani") return
        val out = ArrayList<Item>()
        walk(root, out, 0)
        items = out; view?.invalidate()
    }

    private fun walk(n: AccessibilityNodeInfo, out: MutableList<Item>, depth: Int) {
        if (depth > 40) return
        if (n.isVisibleToUser && !n.isEditable && !n.isPassword) {
            val t = (n.text ?: n.contentDescription)?.toString()
            if (t != null && t.length < 200 && Dictionary.hasArabic(t)) {
                val en = Dictionary.translate(t)
                if (en != null) { val r = Rect(); n.getBoundsInScreen(r); if (r.width() > 20 && r.height() > 10) out.add(Item(r, en)) }
                else Prefs.noteUnmapped(this, t)
            }
        }
        for (i in 0 until n.childCount) n.getChild(i)?.let { walk(it, out, depth + 1) }
    }

    override fun onInterrupt() {}
    override fun onDestroy() { view?.let { wm.removeView(it) }; super.onDestroy() }
}
