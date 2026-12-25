package com.ishaai.app.phonecontrol

import android.content.*

class AppLauncher(private val context: Context) {
    fun open(name: String): Boolean {
        val pm = context.packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
        val match = apps.firstOrNull { it.first.equals(name, true) }
            ?: apps.filter { it.first.contains(name, true) }.singleOrNull() ?: return false
        val intent = pm.getLaunchIntentForPackage(match.second) ?: return false
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return true
    }
}
