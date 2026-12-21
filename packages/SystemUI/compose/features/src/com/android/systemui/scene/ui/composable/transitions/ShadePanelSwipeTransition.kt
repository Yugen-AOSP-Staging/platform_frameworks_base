/*
 * Copyright (C) 2026 The Android Open Source Project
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

package com.android.systemui.scene.ui.composable.transitions

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import com.android.compose.animation.scene.Edge
import com.android.compose.animation.scene.TransitionBuilder
import com.android.systemui.notifications.ui.composable.NotificationsShade
import com.android.systemui.qs.ui.composable.QuickSettingsShade
import kotlin.time.Duration.Companion.milliseconds

/** Horizontal swipe between the separate notifications and Quick Settings panels. */
fun TransitionBuilder.notificationsShadeToQuickSettingsShadeTransition(
    quickSettingsOnLeft: Boolean = false,
) {
    spec = tween(durationMillis = ShadePanelSwipeDuration.inWholeMilliseconds.toInt())

    translate(
        NotificationsShade.Elements.Root,
        if (quickSettingsOnLeft) Edge.Right else Edge.Left,
    )
    translate(
        QuickSettingsShade.Elements.Root,
        if (quickSettingsOnLeft) Edge.Left else Edge.Right,
    )
    fractionRange(easing = Easing { smoothStep(it) }) {
        fade(NotificationsShade.Elements.Root)
        fade(QuickSettingsShade.Elements.Root)
    }
}

private fun smoothStep(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private val ShadePanelSwipeDuration = 320.milliseconds
