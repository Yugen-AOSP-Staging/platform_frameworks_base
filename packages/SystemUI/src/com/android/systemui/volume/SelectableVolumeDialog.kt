/*
 * Copyright (C) 2025-2026 AxionOS
 * Copyright (C) 2026 YugenProject
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.systemui.volume

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.android.systemui.axion.volume.AxionVolumeDialogPlugin
import com.android.systemui.plugins.VolumeDialog
import com.android.systemui.volume.dialog.VolumeDialogPlugin
import javax.inject.Provider

/**
 * Switches between the AOSP and Axion volume dialog plugins at runtime when the
 * `volume_panel_style` system setting changes.
 */
class SelectableVolumeDialog(
    private val context: Context,
    private val axionDependency: Provider<AxionVolumeDialogPlugin>,
    private val aospDependency: Provider<VolumeDialogPlugin>,
) : VolumeDialog {

    private val handler = Handler(Looper.getMainLooper())
    private var windowType = 0
    private var callback: VolumeDialog.Callback? = null
    private var delegate: VolumeDialog? = null
    private var delegateType = TYPE_NONE
    private var initialized = false

    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) {
            if (initialized) {
                updateDelegate(readStyle())
            }
        }
    }

    override fun init(windowType: Int, callback: VolumeDialog.Callback?) {
        this.windowType = windowType
        this.callback = callback
        if (!initialized) {
            initialized = true
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(STYLE_KEY),
                false,
                observer,
            )
        }
        updateDelegate(readStyle())
    }

    private fun updateDelegate(style: Int) {
        val newType = if (style == STYLE_AOSP) TYPE_AOSP else TYPE_AXION
        if (delegate != null && delegateType == newType) {
            return
        }
        delegate?.destroy()
        val newDelegate: VolumeDialog =
            if (newType == TYPE_AOSP) {
                aospDependency.get()
            } else {
                axionDependency.get()
            }
        delegate = newDelegate
        delegateType = newType
        newDelegate.init(windowType, callback)
    }

    override fun destroy() {
        if (initialized) {
            context.contentResolver.unregisterContentObserver(observer)
            initialized = false
        }
        delegate?.destroy()
        delegate = null
        delegateType = TYPE_NONE
        callback = null
    }

    private fun readStyle(): Int =
        Settings.System.getInt(context.contentResolver, STYLE_KEY, STYLE_DEFAULT)

    companion object {
        private const val STYLE_KEY = "volume_panel_style"
        private const val STYLE_DEFAULT = 1
        private const val STYLE_AOSP = 0
        private const val TYPE_NONE = -1
        private const val TYPE_AOSP = 0
        private const val TYPE_AXION = 1
    }
}
