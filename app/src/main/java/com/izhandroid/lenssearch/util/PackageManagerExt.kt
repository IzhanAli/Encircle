package com.izhandroid.lenssearch.util

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build

@Suppress("DEPRECATION")
fun PackageManager.queryActivities(intent: Intent): List<ResolveInfo> =
    if (Build.VERSION.SDK_INT >= 33) {
        queryIntentActivities(
            intent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
        )
    } else {
        queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }

@Suppress("DEPRECATION")
fun PackageManager.queryServices(intent: Intent): List<ResolveInfo> =
    if (Build.VERSION.SDK_INT >= 33) {
        queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        queryIntentServices(intent, 0)
    }
