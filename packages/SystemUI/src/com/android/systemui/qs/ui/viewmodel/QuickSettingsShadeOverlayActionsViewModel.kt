/*
 * Copyright (C) 2024 The Android Open Source Project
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

package com.android.systemui.qs.ui.viewmodel

import com.android.compose.animation.scene.Back
import com.android.compose.animation.scene.Swipe
import com.android.compose.animation.scene.UserAction
import com.android.compose.animation.scene.UserActionResult
import com.android.compose.animation.scene.UserActionResult.HideOverlay
import com.android.compose.animation.scene.UserActionResult.ShowOverlay
import com.android.compose.animation.scene.UserActionResult.ShowOverlay.HideCurrentOverlays
import com.android.systemui.plugins.statusbar.StatusBarStateController
import com.android.systemui.qs.panels.data.repository.AxQsSettingsRepository
import com.android.systemui.qs.panels.ui.viewmodel.EditModeViewModel
import com.android.systemui.scene.shared.model.Overlays
import com.android.systemui.scene.shared.model.TransitionKeys.ShadePanelSwipe
import com.android.systemui.scene.shared.model.TransitionKeys.ShadePanelSwipeReverse
import com.android.systemui.scene.ui.viewmodel.SceneContainerArea.BottomEdge
import com.android.systemui.scene.ui.viewmodel.SceneContainerArea.TopEdgeEndHalf
import com.android.systemui.scene.ui.viewmodel.SceneContainerArea.TopEdgeStartHalf
import com.android.systemui.scene.ui.viewmodel.UserActionsViewModel
import com.android.systemui.statusbar.StatusBarState
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/** Models the UI state for the user actions for navigating to other scenes or overlays. */
class QuickSettingsShadeOverlayActionsViewModel
@AssistedInject
constructor(
    private val editModeViewModel: EditModeViewModel,
    private val axQsSettingsRepository: AxQsSettingsRepository,
    private val statusBarStateController: StatusBarStateController,
) : UserActionsViewModel() {

    override suspend fun hydrateActions(setActions: (Map<UserAction, UserActionResult>) -> Unit) {
        combine(
            editModeViewModel.isEditingFlow,
            axQsSettingsRepository.quickPanelOnLeft,
            statusBarStateController.stateChanges(),
        ) { isEditing, quickPanelOnLeft, statusBarState ->
            val hideQuickSettings = HideOverlay(Overlays.QuickSettingsShade)
            buildMap {
                if (isEditing) {
                    // When editing, the back gesture is handled outside of this view-model.
                    put(Swipe.Up(fromSource = BottomEdge), hideQuickSettings)
                } else {
                    put(Back, hideQuickSettings)
                    put(Swipe.Up, hideQuickSettings)
                }

                put(
                    Swipe.Down(
                        fromSource = if (quickPanelOnLeft) TopEdgeEndHalf else TopEdgeStartHalf
                    ),
                    ShowOverlay(
                        Overlays.NotificationsShade,
                        hideCurrentOverlays =
                            HideCurrentOverlays.Some(Overlays.QuickSettingsShade),
                    ),
                )

                if (!isEditing && statusBarState == StatusBarState.SHADE) {
                    // Swipe toward the side where the notifications panel lives.
                    val showNotifications =
                        ShowOverlay(
                            Overlays.NotificationsShade,
                            transitionKey =
                                if (quickPanelOnLeft) ShadePanelSwipeReverse else ShadePanelSwipe,
                            hideCurrentOverlays =
                                HideCurrentOverlays.Some(Overlays.QuickSettingsShade),
                        )
                    if (quickPanelOnLeft) {
                        put(Swipe.Left, showNotifications)
                    } else {
                        put(Swipe.Right, showNotifications)
                    }
                }
            }
        }
            .collect { actions -> setActions(actions) }
    }

    private fun StatusBarStateController.stateChanges() =
        callbackFlow {
                trySend(state)
                val listener =
                    object : StatusBarStateController.StateListener {
                        override fun onStateChanged(newState: Int) {
                            trySend(newState)
                        }
                    }
                addCallback(listener)
                awaitClose { removeCallback(listener) }
            }
            .distinctUntilChanged()

    @AssistedFactory
    interface Factory {
        fun create(): QuickSettingsShadeOverlayActionsViewModel
    }
}
