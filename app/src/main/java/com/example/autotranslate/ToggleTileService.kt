package com.example.autotranslate

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

class ToggleTileService : TileService() {

    override fun onStartListening() {
        refresh()
    }

    override fun onClick() {
        Prefs.setEnabled(this, !Prefs.isEnabled(this))
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        tile.state = if (Prefs.isEnabled(this)) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "Tự Động Dịch"
        tile.updateTile()
    }
}
