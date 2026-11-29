package com.aster.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * APK 覆盖安装完成后，系统会发 MY_PACKAGE_REPLACED。这里尽力把 Aster 重新拉到前台，
 * 达到“更新完自动重启”的体验；若系统限制后台启动，用户仍可从桌面图标打开。
 */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        try {
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            context.startActivity(launch)
        } catch (error: Exception) {
            Log.w("AsterUpdate", "auto open after install failed", error)
        }
    }
}
