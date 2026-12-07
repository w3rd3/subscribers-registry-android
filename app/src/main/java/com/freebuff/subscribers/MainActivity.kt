package com.freebuff.subscribers

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.freebuff.subscribers.ui.SubscribersApp
import com.freebuff.subscribers.ui.theme.SubscribersTheme

private const val PREFS_NAME = "subscribers_theme_v1"
private const val KEY_MODE = "mode"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
            // -1 = اتباع إعداد النظام، 0 = فاتح، 1 = مظلم
            var themeMode by rememberSaveable { mutableStateOf(prefs.getInt(KEY_MODE, -1)) }
            val systemDark = isSystemInDarkTheme()
            val dark = when (themeMode) {
                0 -> false
                1 -> true
                else -> systemDark
            }

            SubscribersTheme(darkTheme = dark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SubscribersApp(
                        dark = dark,
                        onSetDark = { enabled ->
                            themeMode = if (enabled) 1 else 0
                            prefs.edit().putInt(KEY_MODE, themeMode).apply()
                        }
                    )
                }
            }
        }
    }
}
