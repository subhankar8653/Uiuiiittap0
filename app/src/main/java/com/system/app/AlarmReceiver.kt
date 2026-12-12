package com.system.app

import android.app.*
import android.content.*
import android.media.AudioAttributes
import android.media.RingtoneManager
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.*

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) { scheduleAll(c); return }
        val id = i.getIntExtra("id", 0)
        val arr = JSONArray(c.getSharedPreferences("sys", 0).getString("alarms", "[]"))
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        for (k in 0 until arr.length()) {
            val o = arr.getJSONObject(k)
            if (o.getInt("id") == id && o.optString("dn") != today) notify(c, id, o.getString("t"))
        }
        scheduleAll(c)
    }

    private fun notify(c: Context, id: Int, t: String) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel("al", "Quest Alarms", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
        ch.enableVibration(true)
        nm.createNotificationChannel(ch)
        val pi = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(id, Notification.Builder(c, "al").setContentTitle("SYSTEM")
            .setContentText("$t ka time ho gaya!").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pi).setAutoCancel(true).build())
    }

    companion object {
        fun scheduleAll(c: Context) {
            val am = c.getSystemService(AlarmManager::class.java)
            val arr = JSONArray(c.getSharedPreferences("sys", 0).getString("alarms", "[]"))
            for (k in 0 until arr.length()) {
                val o = arr.getJSONObject(k)
                val id = o.getInt("id")
                val hm = o.getString("time").split(":")
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hm[0].toInt()); set(Calendar.MINUTE, hm[1].toInt())
                    set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                }
                val pi = PendingIntent.getBroadcast(c, id, Intent(c, AlarmReceiver::class.java).putExtra("id", id),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                try { am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi) }
                catch (e: SecurityException) { am.set(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi) }
            }
        }
    }
}
