package com.example.weatherwidget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.widget.Toast

/**
 * Màn hình trung gian trong suốt: thử lần lượt nhiều cách để mở app Đồng hồ của máy,
 * rồi tự đóng. Nếu không cách nào được thì báo bằng thông báo ngắn.
 */
class ClockLauncherActivity : Activity() {

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        if (!openClock()) {
            Toast.makeText(this, "Không tìm thấy app Đồng hồ trên máy", Toast.LENGTH_LONG).show()
        }
        finish()
    }

    private fun tryStart(i: Intent): Boolean = try {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(i)
        true
    } catch (e: Exception) {
        false
    }

    private fun openClock(): Boolean {
        // 1) Cách chuẩn của Android: mở app đồng hồ mặc định (tab báo thức)
        if (tryStart(Intent(AlarmClock.ACTION_SHOW_ALARMS))) return true

        // 2) Mở thẳng app đồng hồ theo tên gói của các hãng phổ biến
        val pkgs = listOf(
            "com.google.android.deskclock", "com.sec.android.app.clockpackage",
            "com.coloros.alarmclock", "com.oplus.alarmclock", "com.heytap.alarmclock",
            "com.android.deskclock", "com.miui.clock", "com.android.alarmclock",
            "com.huawei.deskclock", "com.vivo.alarmclock", "com.bbk.alarmclock"
        )
        for (pkg in pkgs) {
            val i = packageManager.getLaunchIntentForPackage(pkg)
            if (i != null && tryStart(i)) return true
        }

        // 3) Quét các app có biểu tượng trên màn hình, tìm app có tên "Đồng hồ"/"Clock"
        try {
            val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val hit = packageManager.queryIntentActivities(main, 0).firstOrNull { ri ->
                val label = ri.loadLabel(packageManager).toString().lowercase()
                val pkg = ri.activityInfo.packageName.lowercase()
                label.contains("đồng hồ") || label.contains("clock") || pkg.contains("clock")
            }
            if (hit != null) {
                val i = packageManager.getLaunchIntentForPackage(hit.activityInfo.packageName)
                if (i != null && tryStart(i)) return true
            }
        } catch (e: Exception) { /* bỏ qua */ }

        // 4) Cách cuối: mở tab hẹn giờ
        return tryStart(Intent(AlarmClock.ACTION_SHOW_TIMERS))
    }
}
