package com.lukman.katakati

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.i18n.stringsFor
import com.lukman.katakati.ui.navigation.AppNavHost
import com.lukman.katakati.ui.theme.KatakatiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val container = (application as KatakatiApp).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            KatakatiTheme {
                CompositionLocalProvider(LocalStrings provides stringsFor(settings.language)) {
                    AppNavHost()
                }
            }
        }
    }

    // Friends see this player as "online" while the app is on the screen.
    override fun onStart() {
        super.onStart()
        (application as KatakatiApp).container.online.setForeground(true)
    }

    override fun onStop() {
        (application as KatakatiApp).container.online.setForeground(false)
        super.onStop()
    }
}
