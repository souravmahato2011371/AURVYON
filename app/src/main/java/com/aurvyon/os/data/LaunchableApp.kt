package com.aurvyon.os.data

import android.graphics.Bitmap

data class LaunchableApp(
    val packageName: String,
    val label: String,
    val icon: Bitmap?,
    val isSystemApp: Boolean
)
