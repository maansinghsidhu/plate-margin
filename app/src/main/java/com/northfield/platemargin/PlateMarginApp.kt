package com.northfield.platemargin

import android.app.Application
import android.content.Intent
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.google.firebase.FirebaseApp

class PlateMarginApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
        publishDynamicShortcuts()
    }

    private fun publishDynamicShortcuts() {
        runCatching {
            val newDishShortcut = ShortcutInfoCompat.Builder(this, "dyn_new_dish")
                .setShortLabel(getString(R.string.shortcut_new_dish_short))
                .setLongLabel(getString(R.string.shortcut_new_dish_long))
                .setIcon(IconCompat.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(
                    Intent(this, MainActivity::class.java).apply {
                        action = ACTION_NEW_DISH
                    },
                )
                .build()

            val importCsvShortcut = ShortcutInfoCompat.Builder(this, "dyn_import_csv")
                .setShortLabel(getString(R.string.shortcut_import_csv_short))
                .setLongLabel(getString(R.string.shortcut_import_csv_long))
                .setIcon(IconCompat.createWithResource(this, R.mipmap.ic_launcher))
                .setIntent(
                    Intent(this, MainActivity::class.java).apply {
                        action = ACTION_IMPORT_VENDOR
                    },
                )
                .build()

            ShortcutManagerCompat.setDynamicShortcuts(this, listOf(newDishShortcut, importCsvShortcut))
        }
    }

    companion object {
        const val ACTION_NEW_DISH = "com.northfield.platemargin.ACTION_NEW_DISH"
        const val ACTION_IMPORT_VENDOR = "com.northfield.platemargin.ACTION_IMPORT_VENDOR"
        const val ACTION_MATRIX = "com.northfield.platemargin.ACTION_MATRIX"
    }
}
