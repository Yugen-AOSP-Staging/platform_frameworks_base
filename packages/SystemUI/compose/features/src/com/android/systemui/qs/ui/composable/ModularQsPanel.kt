/*
 * Copyright (C) 2026 The YugenAOSP Project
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

package com.android.systemui.qs.ui.composable

import android.media.AudioManager
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.android.compose.animation.scene.ContentScope
import com.android.compose.lifecycle.LaunchedEffectWithLifecycle
import com.android.settingslib.volume.shared.model.AudioStream
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.qs.composefragment.viewmodel.QSFragmentComposeViewModel
import com.android.systemui.qs.panels.ui.compose.AxQuickSettingsHeader
import com.android.systemui.qs.panels.ui.compose.AxQsMixedGrid
import com.android.systemui.qs.panels.ui.compose.LocalAxQsExpansionProgress
import com.android.systemui.qs.panels.ui.viewmodel.AxMediaViewModel
import com.android.systemui.qs.panels.ui.viewmodel.AxQsViewModel
import com.android.systemui.qs.panels.ui.viewmodel.toolbar.ToolbarViewModel
import com.android.systemui.volume.panel.component.volume.slider.ui.viewmodel.AudioStreamSliderViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class ModularQsPanel
internal constructor(
    val viewModel: QSFragmentComposeViewModel,
    val axQsViewModel: AxQsViewModel,
    val axMediaViewModel: AxMediaViewModel,
    val toolbarViewModel: ToolbarViewModel,
    val volumeSliderViewModel: AudioStreamSliderViewModel,
)

@SysUISingleton
class ModularQsPanelFactory
@Inject
constructor(
    private val viewModelFactory: QSFragmentComposeViewModel.Factory,
    private val axQsViewModel: AxQsViewModel,
    private val axMediaViewModel: AxMediaViewModel,
    private val toolbarViewModelFactory: ToolbarViewModel.Factory,
    private val volumeSliderViewModelFactory: AudioStreamSliderViewModel.Factory,
) {
    fun create(coroutineScope: CoroutineScope): ModularQsPanel {
        return ModularQsPanel(
            viewModel = viewModelFactory.create(coroutineScope),
            axQsViewModel = axQsViewModel,
            axMediaViewModel = axMediaViewModel,
            toolbarViewModel = toolbarViewModelFactory.create(),
            volumeSliderViewModel =
                volumeSliderViewModelFactory.create(
                    AudioStreamSliderViewModel.FactoryAudioStreamWrapper(
                        AudioStream(AudioManager.STREAM_MUSIC)
                    ),
                    coroutineScope,
                ),
        )
    }
}

@Composable
fun rememberModularQsPanel(factory: ModularQsPanelFactory): ModularQsPanel {
    val coroutineScope = rememberCoroutineScope()
    val panel = remember(factory, coroutineScope) { factory.create(coroutineScope) }
    LaunchedEffectWithLifecycle(panel) {
        panel.viewModel.isPanelExpanded = true
        panel.viewModel.isQsVisible = true
        panel.viewModel.isQsExpanded = true
        panel.viewModel.setQsExpansionValue(1f)
        panel.viewModel.onQSOpen()
        coroutineScope {
            launch { panel.viewModel.activate() }
            launch { panel.axQsViewModel.activate() }
            launch { panel.toolbarViewModel.activate() }
        }
    }
    return panel
}

@Composable
fun ContentScope.ModularQsGrid(
    panel: ModularQsPanel,
    scrollState: ScrollState,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(
        LocalAxQsExpansionProgress provides { panel.viewModel.expansionState.progress }
    ) {
        if (showHeader) {
            val topPadding =
                WindowInsets.displayCutout.asPaddingValues().calculateTopPadding() +
                    panel.axQsViewModel.headerTopMargin.dp
            AxQuickSettingsHeader(
                viewModel = panel.viewModel.containerViewModel.shadeHeaderViewModel,
                isTransitioning = false,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(top = topPadding)
                        .onSizeChanged { size ->
                            if (size.height > 0) {
                                panel.axQsViewModel.overlayHeaderHeightPx = size.height
                            }
                        },
            )
        }
        AxQsMixedGrid(
            viewModel = panel.viewModel,
            toolbarViewModel = panel.toolbarViewModel,
            axQsViewModel = panel.axQsViewModel,
            mediaViewModel = panel.axMediaViewModel,
            qqs = false,
            listening = { true },
            brightnessSliderViewModel = panel.viewModel.containerViewModel.brightnessSliderViewModel,
            volumeSliderViewModel = panel.volumeSliderViewModel,
            scrollState = scrollState,
            modifier = modifier.fillMaxWidth(),
        )
    }
}
