package com.parallelc.mixfliptool

import android.content.Context
import android.content.Intent
import android.os.Bundle

object WallpaperSettings {
    const val FILE = "wallpaper_module"
    const val POSITION = "free_position"
    const val ROTATION = "free_rotation"
    const val SCALE = "free_scale"
    const val CONFIG_ACTION = "com.parallelc.mixfliptool.WALLPAPER_CONFIG"

    @JvmStatic fun preferences(context: Context) = runCatching {
        @Suppress("DEPRECATION")
        context.getSharedPreferences(FILE, Context.MODE_WORLD_READABLE)
    }.getOrElse { context.getSharedPreferences(FILE, Context.MODE_PRIVATE) }

    @JvmStatic fun configuration(context: Context): Bundle {
        val prefs = preferences(context)
        return Bundle().apply {
            putBoolean(POSITION, prefs.getBoolean(POSITION, false))
            putBoolean(ROTATION, prefs.getBoolean(ROTATION, false))
            putBoolean(SCALE, prefs.getBoolean(SCALE, false))
        }
    }

    fun set(context: Context, key: String, value: Boolean) {
        preferences(context).edit().putBoolean(key, value).commit()
        sync(context)
    }

    fun sync(context: Context) {
        context.sendBroadcast(Intent(CONFIG_ACTION).setPackage("com.miui.aod")
            .putExtras(configuration(context)), android.Manifest.permission.DUMP)
    }
}
