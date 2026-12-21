/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.shade.ui

import android.content.Context
import android.content.res.Configuration
import android.provider.Settings
import com.android.internal.graphics.ColorUtils
import com.android.systemui.common.shared.colors.BlurPanelColors.panelColor
import com.android.systemui.common.shared.colors.SurfaceEffectColors
import com.android.systemui.res.R

object ShadeColors {
    private const val PURE_BLACK = 0xFF000000.toInt()
    private const val PURE_BLACK_TILE_BACKGROUND = 0xFF1B1B1B.toInt()
    private const val PURE_BLACK_DEFAULT = 1

    private fun isDarkTheme(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    /** Whether pure black is enabled and the dark theme is active. */
    @JvmStatic
    fun isPureBlackEnabled(context: Context): Boolean =
        isDarkTheme(context) &&
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.AX_QS_PURE_BLACK,
                PURE_BLACK_DEFAULT,
            ) != 0

    private fun isQsBlurEnabled(context: Context): Boolean =
        Settings.System.getInt(
            context.contentResolver,
            Settings.System.QS_BLUR_ENABLED,
            1,
        ) != 0

    /** Whether pure black mode is active: enabled and Quick Settings blur is disabled. */
    @JvmStatic
    fun isPureBlackModeEnabled(context: Context): Boolean =
        isPureBlackEnabled(context) && !isQsBlurEnabled(context)

    /**
     * Resolve the notification card background. Normally this keeps the notification
     * surfaceEffect1 color; in pure black mode it matches the #1B1B1B tile surface.
     */
    @JvmStatic
    fun notificationBackgroundColor(context: Context): Int {
        if (isPureBlackModeEnabled(context)) {
            return PURE_BLACK_TILE_BACKGROUND
        }
        return SurfaceEffectColors.surfaceEffect1(context)
    }

    /**
     * Calculate notification shade panel color.
     *
     * @param context Context to resolve colors.
     * @param blurSupported Whether blur is enabled (can be off due to battery saver)
     * @param withScrim Whether to composite a scrim when blur is enabled (used by legacy shade).
     * @return color for the shade panel.
     */
    @JvmStatic
    fun shadePanel(context: Context, blurSupported: Boolean, withScrim: Boolean): Int {
        return shadePanel(context, blurSupported, withScrim, isPureBlackEnabled(context))
    }

    @JvmStatic
    fun shadePanel(
        context: Context,
        blurSupported: Boolean,
        withScrim: Boolean,
        pureBlackEnabled: Boolean,
    ): Int {
        if (!blurSupported && pureBlackEnabled && !isQsBlurEnabled(context)) {
            return PURE_BLACK
        }
        return if (blurSupported) {
            if (withScrim) {
                ColorUtils.compositeColors(
                    panelColor(context, true),
                    shadePanelScrimBehind(context),
                )
            } else {
                panelColor(context, true)
            }
        } else {
            panelColor(context, false)
        }
    }

    @JvmStatic
    fun notificationScrim(context: Context, blurSupported: Boolean): Int {
        if (!blurSupported && isPureBlackEnabled(context) && !isQsBlurEnabled(context)) {
            return PURE_BLACK
        }
        return if (blurSupported) {
            notificationScrimStandard(context)
        } else {
            notificationScrimFallback(context)
        }
    }

    @JvmStatic
    fun shadePanelScrimBehind(context: Context): Int {
        return context.resources.getColor(
            com.android.internal.R.color.shade_panel_scrim,
            context.theme,
        )
    }

    @JvmStatic
    private fun notificationScrimStandard(context: Context): Int {
        return ColorUtils.setAlphaComponent(
            context.getColor(R.color.notification_scrim_base),
            (0.5f * 255).toInt(),
        )
    }

    @JvmStatic
    private fun notificationScrimFallback(context: Context): Int {
        return context.getColor(R.color.notification_scrim_fallback)
    }
}
