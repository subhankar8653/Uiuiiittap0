package com.system.app

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class Guard : AccessibilityService() {
    private var lastAtt = 0L
    private var lastToast = 0L

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pk = e.packageName?.toString() ?: return
        if (pk == packageName) return
        val p = getSharedPreferences("sys", 0)
        val bl = JSONArray(p.getString("blocks", "[]"))
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        var active = false
        var hit: String? = null
        for (i in 0 until bl.length()) {
            val o = bl.getJSONObject(i)
            val once = o.optString("once")
            if (once.isNotEmpty() && once != today) continue
            if (inWin(o.getString("f"), o.getString("to"))) {
                active = true
                if (o.optString("pkg") == pk) hit = o.getString("app")
            }
        }
        if (hit == null && active && p.getBoolean("strict", false) && pk in LOCK) hit = "Settings"
        if (hit == null) return
        performGlobalAction(GLOBAL_ACTION_HOME)
        val now = System.currentTimeMillis()
        if (now - lastToast > 2500) {
            Toast.makeText(this, "SYSTEM: $hit abhi band hai!", Toast.LENGTH_LONG).show()
            lastToast = now
        }
        if (now - lastAtt >= 8000) {
            lastAtt = now
            val a = JSONArray(p.getString("att", "[]"))
            a.put(JSONObject().put("app", hit).put("t", now))
            p.edit().putString("att", a.toString()).apply()
        }
    }

    override fun onInterrupt() {}

    companion object {
        val LOCK = setOf("com.android.settings", "com.google.android.packageinstaller", "com.android.packageinstaller")
        fun inWin(f: String, t: String): Boolean {
            val c = Calendar.getInstance()
            val n = "%02d:%02d".format(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
            return if (f <= t) n >= f && n <= t else n >= f || n <= t
        }
    }
}
