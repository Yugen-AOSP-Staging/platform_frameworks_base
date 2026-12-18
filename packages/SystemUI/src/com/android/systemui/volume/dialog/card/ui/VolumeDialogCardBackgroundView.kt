package com.android.systemui.volume.dialog.card.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import com.android.internal.graphics.drawable.BackgroundBlurDrawable
import com.android.systemui.common.shared.colors.BlurPanelColors.panelWithSE0
import com.android.systemui.res.R
import com.android.systemui.shared.system.BlurUtils.isVolumeAndPowerBlurEnabled
import kotlin.math.roundToInt

class VolumeDialogCardBackgroundView
@JvmOverloads
constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val shape: GradientDrawable =
        context.getDrawable(R.drawable.volume_dialog_background)!!.mutate() as GradientDrawable
    private val button = GradientDrawable()
    private var hasButton = false
    private var shapeRadius = 0f
    private var blurDrawable: BackgroundBlurDrawable? = null
    private var blurSupported = false
    private var aggregatedVisible = false

    val isBlurEnabled: Boolean = isVolumeAndPowerBlurEnabled()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!isBlurEnabled) return
        blurDrawable =
            viewRootImpl.createBackgroundBlurDrawable().apply {
                setBlurRadius(
                    context.resources.getDimensionPixelSize(
                        R.dimen.volume_dialog_background_surface_blur_radius
                    )
                )
                setCornerRadius(shapeRadius)
                setBounds(shape.bounds)
                setVisible(false, false)
            }
        updateBlurState()
    }

    override fun onDetachedFromWindow() {
        blurDrawable?.apply {
            setVisible(false, false)
            setBounds(0, 0, 0, 0)
        }
        blurDrawable = null
        super.onDetachedFromWindow()
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        aggregatedVisible = isVisible
        updateBlurState()
    }

    fun setBlurSupported(supported: Boolean) {
        if (blurSupported == supported) return
        blurSupported = supported
        updateBlurState()
    }

    fun setShapeBounds(left: Float, top: Float, right: Float, bottom: Float, radius: Float) {
        val leftPx = left.toInt()
        val topPx = top.toInt()
        val rightPx = right.toInt()
        val bottomPx = bottom.toInt()
        shape.setBounds(leftPx, topPx, rightPx, bottomPx)
        shape.cornerRadius = radius
        shapeRadius = radius
        blurDrawable?.let {
            it.setBounds(leftPx, topPx, rightPx, bottomPx)
            it.setCornerRadius(radius)
        }
        invalidate()
    }

    fun setButtonShape(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        radii: FloatArray,
        color: Int,
    ) {
        button.setBounds(left.roundToInt(), top.roundToInt(), right.roundToInt(), bottom.roundToInt())
        button.cornerRadii = radii
        button.setColor(color)
        hasButton = true
        invalidate()
    }

    fun clearButtonShape() {
        if (!hasButton) return
        hasButton = false
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        blurDrawable?.draw(canvas)
        shape.draw(canvas)
        if (hasButton) button.draw(canvas)
    }

    private fun updateBlurState() {
        if (!isBlurEnabled) return
        val blur = blurDrawable ?: return
        val enabled = blurSupported && aggregatedVisible && isAttachedToWindow
        blur.setVisible(enabled, false)
        if (enabled) {
            // Visibility changes do not rebuild the blur path, so reapply bounds when enabling.
            blur.setBounds(shape.bounds)
        }
        shape.setColor(panelWithSE0(context, enabled))
        invalidate()
    }
}
