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

package com.android.systemui.volume.dialog.settings.ui.binder

import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import android.widget.ImageButton
import com.android.app.tracing.coroutines.launchInTraced
import com.android.app.tracing.coroutines.launchTraced
import com.android.systemui.common.shared.colors.BlurPanelColors.panelWithSE0
import com.android.systemui.res.R
import com.android.systemui.shared.system.BlurUtils.isVolumeAndPowerBlurEnabled
import com.android.systemui.volume.dialog.dagger.scope.VolumeDialogScope
import com.android.systemui.volume.dialog.settings.ui.viewmodel.VolumeDialogSettingsButtonViewModel
import com.android.systemui.volume.dialog.ui.binder.ViewBinder
import com.android.systemui.volume.dialog.ui.viewmodel.VolumeDialogViewModel
import com.android.systemui.window.domain.interactor.WindowRootViewBlurInteractor
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.onEach

@VolumeDialogScope
class VolumeDialogSettingsButtonViewBinder
@Inject
constructor(
    private val viewModel: VolumeDialogSettingsButtonViewModel,
    private val dialogViewModel: VolumeDialogViewModel,
    private val windowRootViewBlurInteractor: WindowRootViewBlurInteractor,
) : ViewBinder {

    override fun CoroutineScope.bind(view: View) {
        val button = view.requireViewById<ImageButton>(R.id.volume_dialog_settings)
        launchTraced("VDSBVB#addTouchableBounds") { dialogViewModel.addTouchableBounds(button) }
        viewModel.isVisible
            .onEach { isVisible -> button.visibility = if (isVisible) View.VISIBLE else View.GONE }
            .launchInTraced("VDSBVB#isVisible", this)

        val hasCard = view.findViewById<View>(R.id.volume_dialog_card) != null
        if (hasCard) {
            if (isVolumeAndPowerBlurEnabled()) {
                bindButtonBlur(button)
            }
            viewModel.icon
                .onEach { button.setImageDrawable(it) }
                .launchInTraced("VDSBVB#icon", this)
            viewModel.isExpanded
                .onEach { isExpanded ->
                    button.contentDescription =
                        button.context.getString(
                            if (isExpanded) {
                                R.string.volume_dialog_card_collapse
                            } else {
                                R.string.volume_dialog_card_expand
                            }
                        )
                }
                .launchInTraced("VDSBVB#isExpanded", this)
        } else {
            button.setImageResource(R.drawable.ic_settings_24dp)
        }

        button.setOnClickListener {
            if (hasCard) viewModel.onButtonClicked() else viewModel.onSettingsClicked()
        }
        view.findViewById<View>(R.id.volume_dialog_card_settings)?.setOnClickListener {
            viewModel.onSettingsClicked()
        }
        view.findViewById<View>(R.id.volume_dialog_card_collapse)?.setOnClickListener {
            viewModel.onButtonClicked()
        }
    }

    private fun CoroutineScope.bindButtonBlur(button: ImageButton) {
        val original = button.background?.mutate() ?: return
        val shape = original.findGradientDrawable() ?: return
        val originalPadding = Rect()
        original.getPadding(originalPadding)
        val inset = button.resources.getDimensionPixelSize(R.dimen.volume_dialog_pill_button_inset)
        val cornerRadius =
            button.resources.getDimensionPixelSize(R.dimen.volume_dialog_button_size) / 2f - inset
        val blurRadius =
            button.resources.getDimensionPixelSize(
                R.dimen.volume_dialog_background_surface_blur_radius
            )
        val blurDrawable =
            button.viewRootImpl?.createBackgroundBlurDrawable()?.apply {
                setCornerRadius(cornerRadius)
                setBlurRadius(0)
                setVisible(false, false)
            } ?: return

        val layers = LayerDrawable(arrayOf<Drawable>(blurDrawable, original))
        layers.setLayerInset(0, inset, inset, inset, inset)
        layers.setPadding(
            originalPadding.left,
            originalPadding.top,
            originalPadding.right,
            originalPadding.bottom,
        )
        button.background = layers

        fun update(supported: Boolean) {
            blurDrawable.setBlurRadius(if (supported) blurRadius else 0)
            blurDrawable.setVisible(supported, false)
            shape.setColor(panelWithSE0(button.context, supported))
            button.invalidate()
        }

        update(windowRootViewBlurInteractor.isBlurCurrentlySupported.value)
        launchTraced("VDSBVB#isBlurCurrentlySupported") {
            windowRootViewBlurInteractor.isBlurCurrentlySupported.collect { supported ->
                update(supported)
            }
        }
    }
}

private fun Drawable.findGradientDrawable(): GradientDrawable? =
    when (this) {
        is GradientDrawable -> this
        is InsetDrawable -> drawable?.findGradientDrawable()
        is LayerDrawable ->
            (0 until numberOfLayers).firstNotNullOfOrNull { getDrawable(it)?.findGradientDrawable() }
        else -> null
    }
