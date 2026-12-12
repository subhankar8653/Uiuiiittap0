package com.system.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.webkit.*
import android.widget.EditText
import org.json.JSONArray

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val w = WebView(this)
        setContentView(w)
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.addJavascriptInterface(Bridge(this), "Native")
        w.webViewClient = WebViewClient()
        w.webChromeClient = object : WebChromeClient() {
            override fun onJsAlert(v: WebView, u: String, m: String, r: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity).setMessage(m)
                    .setPositiveButton("OK") { _, _ -> r.confirm() }.setOnCancelListener { r.cancel() }.show()
                return true
            }
            override fun onJsConfirm(v: WebView, u: String, m: String, r: JsResult): Boolean {
                AlertDialog.Builder(this@MainActivity).setMessage(m)
                    .setPositiveButton("OK") { _, _ -> r.confirm() }
                    .setNegativeButton("Cancel") { _, _ -> r.cancel() }.setOnCancelListener { r.cancel() }.show()
                return true
            }
            override fun onJsPrompt(v: WebView, u: String, m: String, d: String?, r: JsPromptResult): Boolean {
                val e = EditText(this@MainActivity); e.setText(d)
                AlertDialog.Builder(this@MainActivity).setMessage(m).setView(e)
                    .setPositiveButton("OK") { _, _ -> r.confirm(e.text.toString()) }
                    .setNegativeButton("Cancel") { _, _ -> r.cancel() }.setOnCancelListener { r.cancel() }.show()
                return true
            }
        }
        w.loadUrl("file:///android_asset/index.html")
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }
}

class Bridge(private val c: Activity) {
    private val p = c.getSharedPreferences("sys", 0)

    @JavascriptInterface fun apps(): String {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val a = JSONArray()
        c.packageManager.queryIntentActivities(i, 0)
            .map { it.loadLabel(c.packageManager).toString() to it.activityInfo.packageName }
            .filter { it.second != c.packageName }
            .sortedBy { it.first.lowercase() }
            .forEach { a.put(JSONArray().put(it.first).put(it.second)) }
        return a.toString()
    }
    @JavascriptInterface fun setBlocks(j: String, strict: Boolean) {
        p.edit().putString("blocks", j).putBoolean("strict", strict).apply()
    }
    @JavascriptInterface fun setAlarms(j: String) {
        p.edit().putString("alarms", j).apply(); AlarmReceiver.scheduleAll(c)
    }
    @JavascriptInterface fun attempts(): String {
        val a = p.getString("att", "[]")!!
        p.edit().putString("att", "[]").apply(); return a
    }
    @JavascriptInterface fun guardOn(): Boolean {
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
        return s.contains(c.packageName + "/")
    }
    @JavascriptInterface fun elapsed(): Long = SystemClock.elapsedRealtime()
    @JavascriptInterface fun openAccess() { c.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    @JavascriptInterface fun openBattery() { c.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
}
