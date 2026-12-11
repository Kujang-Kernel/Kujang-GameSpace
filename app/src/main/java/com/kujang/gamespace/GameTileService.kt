package com.kujang.gamespace

import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast

class GameTileService : TileService() {
    override fun onClick() {
        super.onClick()
        val prefs = getSharedPreferences("gs", Context.MODE_PRIVATE)
        val current = prefs.getInt("mode", 1)
        val next = when (current) {
            1 -> 2
            2 -> 3
            else -> 1
        }
        prefs.edit().putInt("mode", next).apply()
        val result = RootBridge.setMode(next)
        Toast.makeText(this, result, Toast.LENGTH_SHORT).show()
        updateTile()
    }

    override fun onTileAdded() {
        super.onTileAdded()
        updateTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        updateTile()
    }

    private fun updateTile() {
        val mode = getSharedPreferences("gs", Context.MODE_PRIVATE).getInt("mode", 1)
        qsTile?.let {
            it.state = Tile.STATE_ACTIVE
            it.label = when (mode) {
                1 -> "GS: Battery"
                2 -> "GS: Balanced"
                else -> "GS: Performance"
            }
            it.updateTile()
        }
    }
}
