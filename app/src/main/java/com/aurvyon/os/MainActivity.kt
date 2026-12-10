package com.aurvyon.os

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.aurvyon.os.ui.AurvyonApp
import com.aurvyon.os.ui.theme.AurvyonTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = AndroidColor.rgb(23, 25, 35)
        window.navigationBarColor = AndroidColor.rgb(23, 25, 35)
        window.decorView.systemUiVisibility = 0
        setContent { AurvyonTheme { AurvyonApp() } }
    }
}
