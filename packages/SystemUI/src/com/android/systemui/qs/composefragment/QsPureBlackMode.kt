/*
 * SPDX-FileCopyrightText: 2026 YugenProject
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.qs.composefragment

import android.content.res.Configuration
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.android.compose.theme.LocalAndroidColorScheme
import com.android.systemui.shade.ui.ShadeColors

/** Whether the modular Quick Settings and shade are rendered in pure black mode. */
val LocalQsPureBlackMode = staticCompositionLocalOf { false }

/** Observes the Quick Settings blur and pure black preferences. */
@Composable
fun rememberQsPureBlackMode(): Boolean {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val uiMode = LocalConfiguration.current.uiMode and Configuration.UI_MODE_NIGHT_MASK
    var enabled by remember(context, uiMode) {
        mutableStateOf(ShadeColors.isPureBlackModeEnabled(context))
    }
    DisposableEffect(context, resolver, uiMode) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    enabled = ShadeColors.isPureBlackModeEnabled(context)
                }
            }
        resolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.AX_QS_PURE_BLACK),
            false,
            observer,
        )
        resolver.registerContentObserver(
            Settings.System.getUriFor(Settings.System.QS_BLUR_ENABLED),
            false,
            observer,
        )
        enabled = ShadeColors.isPureBlackModeEnabled(context)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return enabled
}

/**
 * Applies the neutral pure black color palette to Quick Settings and shade content while blur is
 * disabled. Accent colors are left untouched.
 */
@Composable
fun ProvideQsPureBlackMode(content: @Composable () -> Unit) {
    val pureBlackMode = rememberQsPureBlackMode()
    CompositionLocalProvider(LocalQsPureBlackMode provides pureBlackMode) {
        if (!pureBlackMode) {
            content()
        } else {
            val colorScheme = MaterialTheme.colorScheme
            val androidColorScheme = LocalAndroidColorScheme.current
            val pureBlackColorScheme =
                remember(colorScheme) {
                    colorScheme.copy(
                        background = Color.Black,
                        surface = Color.Black,
                        surfaceDim = Color.Black,
                        surfaceBright = Color(0xFF1B1B1B),
                        surfaceContainerLowest = Color.Black,
                        surfaceContainerLow = Color(0xFF141414),
                        surfaceContainer = Color(0xFF1B1B1B),
                        surfaceContainerHigh = Color(0xFF1F1F1F),
                        surfaceContainerHighest = Color(0xFF1F1F1F),
                        surfaceVariant = Color(0xFF1F1F1F),
                        onSurface = Color.White,
                        onSurfaceVariant = Color(0xFFB3B3B3),
                        outline = Color(0xFF474747),
                        outlineVariant = Color(0xFF303030),
                    )
                }
            val pureBlackAndroidColorScheme =
                remember(androidColorScheme) {
                    androidColorScheme.copy(
                        shadeInactive = Color(0xFF1B1B1B),
                        shadeDisabled = Color(0xFF1F1F1F),
                        underSurface = Color(0xFF1B1B1B),
                        // Keep the translucent notification scrim layer over the pure black
                        // panel so combined shade retains the same dual-tone look as the
                        // blur and non-pure-black fallback paths.
                        surfaceEffect0 = Color(0x801B1B1B),
                        surfaceEffect0Fallback = Color(0x801B1B1B),
                        surfaceEffect1 = Color(0xFF1B1B1B),
                        surfaceEffect2 = Color(0xFF1F1F1F),
                        surfaceEffect3 = Color(0xFF1F1F1F),
                        surfaceEffect4 = Color(0xFF1F1F1F),
                    )
                }

            CompositionLocalProvider(
                LocalAndroidColorScheme provides pureBlackAndroidColorScheme
            ) {
                MaterialTheme(colorScheme = pureBlackColorScheme, content = content)
            }
        }
    }
}
