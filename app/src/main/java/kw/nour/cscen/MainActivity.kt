package kw.nour.cscen

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(48, 48, 48, 48) }
        fun tv(s: String) = TextView(this).apply { text = s; textSize = 16f; setPadding(0, 16, 0, 16) }
        l.addView(tv("CSC English View\n\n1. Tap the button, find \"CSC English View\" under Installed/Downloaded apps, turn it on.\n2. Open the CSC KW app. English labels appear on top of the Arabic.\n\nThis app only works inside CSC KW. It never reads what you type and sends nothing anywhere."))
        l.addView(Button(this).apply { text = "Open Accessibility settings"; setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } })
        l.addView(Switch(this).apply { text = "Show English"; isChecked = Prefs.enabled(context); setOnCheckedChangeListener { _, v -> Prefs.setEnabled(context, v) } })
        l.addView(Button(this).apply {
            text = "Share list of untranslated labels"
            setOnClickListener {
                val u = Prefs.unmapped(context)
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, u.joinToString("\n").ifEmpty { "(none)" }), "Share"))
            }
        })
        setContentView(ScrollView(this).apply { addView(l) })
    }
}
