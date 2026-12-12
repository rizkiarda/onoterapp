package com.example.ourdraft.multitasking

import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import com.example.ourdraft.MainActivity

/**
 * Quick Settings Tile di panel notifikasi Android untuk membuka Quick Memo secara instan.
 */
@RequiresApi(Build.VERSION_CODES.N)
class QuickMemoTileService : TileService() {

    override fun onClick() {
        super.onClick()
        if (OverlayPermissionHelper.canDrawOverlays(this)) {
            FloatingNoteService.start(this)
        } else {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
