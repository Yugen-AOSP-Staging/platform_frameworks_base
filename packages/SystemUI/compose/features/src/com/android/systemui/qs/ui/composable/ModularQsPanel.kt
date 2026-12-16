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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.android.compose.animation.scene.ContentScope
import com.android.compose.lifecycle.LaunchedEffectWithLifecycle
import com.android.settingslib.volume.shared.model.AudioStream
import com.android.systemui.dagger.SysUISingleton
import com.android.systemui.qs.composefragment.viewmodel.QSFragmentComposeViewModel
import com.android.systemui.qs.panels.domain.interactor.EditTilesResetInteractor
import com.android.systemui.qs.panels.ui.compose.AxQuickSettingsHeader
import com.android.systemui.qs.panels.ui.compose.AxQsControlPreview
import com.android.systemui.qs.panels.ui.compose.AxQsMixedGrid
import com.android.systemui.qs.panels.ui.compose.LocalAxQsExpansionProgress
import com.android.systemui.qs.panels.ui.edit.AxQsEditUi
import com.android.systemui.qs.panels.ui.viewmodel.AxMediaViewModel
import com.android.systemui.qs.panels.ui.viewmodel.AxQsViewModel
import com.android.systemui.qs.panels.ui.viewmodel.toolbar.ToolbarViewModel
import com.android.systemui.qs.tiles.ringer.LocalRingerSliderViewModel
import com.android.systemui.qs.tiles.ringer.RingerSliderViewModel
import com.android.systemui.qs.ui.viewmodel.QuickSettingsContainerViewModel
import com.android.systemui.volume.panel.component.volume.slider.ui.viewmodel.AudioStreamSliderViewModel
import javax.inject.Inject
import javax.inject.Provider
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
    val ringerSliderViewModel: RingerSliderViewModel,
    val editTilesResetInteractor: EditTilesResetInteractor,
)

@SysUISingleton
class ModularQsPanelFactory
@Inject
constructor(
    private val viewModelFactory: QSFragmentComposeViewModel.Factory,
    private val axQsViewModelProvider: Provider<AxQsViewModel>,
    private val axMediaViewModel: AxMediaViewModel,
    private val toolbarViewModelFactory: ToolbarViewModel.Factory,
    private val volumeSliderViewModelFactory: AudioStreamSliderViewModel.Factory,
    private val ringerSliderViewModel: RingerSliderViewModel,
    private val editTilesResetInteractor: EditTilesResetInteractor,
) {
    fun create(coroutineScope: CoroutineScope): ModularQsPanel {
        return ModularQsPanel(
            viewModel = viewModelFactory.create(coroutineScope),
            axQsViewModel = axQsViewModelProvider.get(),
            axMediaViewModel = axMediaViewModel,
            toolbarViewModel = toolbarViewModelFactory.create(),
            volumeSliderViewModel =
                volumeSliderViewModelFactory.create(
                    AudioStreamSliderViewModel.FactoryAudioStreamWrapper(
                        AudioStream(AudioManager.STREAM_MUSIC)
                    ),
                    coroutineScope,
                ),
            ringerSliderViewModel = ringerSliderViewModel,
            editTilesResetInteractor = editTilesResetInteractor,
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
    containerViewModel: QuickSettingsContainerViewModel? = null,
    qqs: Boolean = false,
    fullyExpanded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val activeContainerViewModel = containerViewModel ?: panel.viewModel.containerViewModel
    LaunchedEffectWithLifecycle(panel, fullyExpanded) {
        panel.viewModel.isQsExpanded = fullyExpanded
        panel.viewModel.setQsExpansionValue(if (fullyExpanded) 1f else 0f)
    }
    CompositionLocalProvider(
        LocalAxQsExpansionProgress provides { panel.viewModel.expansionState.progress },
        LocalRingerSliderViewModel provides panel.ringerSliderViewModel,
    ) {
        Column(modifier = modifier) {
            if (showHeader) {
                val topPadding =
                    WindowInsets.displayCutout.asPaddingValues().calculateTopPadding() +
                        panel.axQsViewModel.headerTopMargin.dp
                AxQuickSettingsHeader(
                    viewModel = activeContainerViewModel.shadeHeaderViewModel,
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
                containerViewModel = activeContainerViewModel,
                qqs = qqs,
                listening = { true },
                brightnessSliderViewModel = activeContainerViewModel.brightnessSliderViewModel,
                volumeSliderViewModel = panel.volumeSliderViewModel,
                scrollState = scrollState,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ContentScope.ModularQsEdit(
    panel: ModularQsPanel,
    containerViewModel: QuickSettingsContainerViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    CompositionLocalProvider(LocalRingerSliderViewModel provides panel.ringerSliderViewModel) {
        AxQsEditUi(
            editModeViewModel = containerViewModel.editModeViewModel,
            axQsViewModel = panel.axQsViewModel,
            controlPreview = { control, span, columns, style ->
                AxQsControlPreview(
                    control = control,
                    span = span,
                    maxColumns = columns,
                    verticalSliderStyle = style,
                    brightnessViewModel = containerViewModel.brightnessSliderViewModel,
                    volumeViewModel = panel.volumeSliderViewModel,
                    mediaViewModel = panel.axMediaViewModel,
                    modifier = Modifier.fillMaxSize(),
                )
            },
            onOpenPanelSettings = {
                containerViewModel.editModeViewModel.stopEditing()
                val intent =
                    android.content.Intent().apply {
                        setClassName(
                            "com.android.settings",
                            "com.android.settings.Settings\$ConfigureNotificationSettingsActivity",
                        )
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                runCatching { context.startActivity(intent) }
            },
            animateItemBounds = true,
            splitShade = panel.viewModel.isInSplitShade,
            onResetTiles = { panel.editTilesResetInteractor.reset() },
            modifier = modifier,
        )
    }
}
