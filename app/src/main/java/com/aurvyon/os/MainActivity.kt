package com.aurvyon.os

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.aurvyon.os.runtime.NativeCompositorBridge
import com.aurvyon.os.ui.AurvyonApp
import com.aurvyon.os.ui.theme.AurvyonTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = AndroidColor.rgb(23, 25, 35)
        window.navigationBarColor = AndroidColor.rgb(23, 25, 35)
        window.decorView.systemUiVisibility = 0

        // Keep the existing Xvfb display path independent of this optional
        // native-library probe. Missing/mismatched libraries must not prevent
        // the rest of AURVYON from starting.
        Log.i("AURVYON", "Smithay native library: ${NativeCompositorBridge.status}")

        setContent { AurvyonTheme { AurvyonApp() } }
    }
}
