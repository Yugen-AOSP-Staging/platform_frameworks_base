package com.android.systemui.volume.dialog.utils

import android.content.Context
import android.provider.Settings
import com.android.systemui.res.R

fun Context.isVolumeDialogOnLeft(): Boolean {
    val defaultVolumePanelOnLeft = resources.getBoolean(R.bool.config_audioPanelOnLeftSide)
    return Settings.System.getInt(
        contentResolver,
        Settings.System.VOLUME_PANEL_ON_LEFT,
        if (defaultVolumePanelOnLeft) 1 else 0,
    ) == 1
}
