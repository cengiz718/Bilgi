package com.bilgebahce.core.ui

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import com.bilgebahce.core.model.DeviceFormFactor

object DeviceUtils {
    fun detectFormFactor(context: Context): DeviceFormFactor {
        val uiModeManager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        if (uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) {
            return DeviceFormFactor.TV
        }
        val screenLayout = context.resources.configuration.screenLayout and Configuration.SCREENLAYOUT_SIZE_MASK
        return if (screenLayout >= Configuration.SCREENLAYOUT_SIZE_LARGE) {
            DeviceFormFactor.TABLET
        } else {
            DeviceFormFactor.PHONE
        }
    }
}
