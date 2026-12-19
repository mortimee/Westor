package com.example.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.vpn.NetRouteVpnService
import com.example.vpn.VpnRuntimeState

class NetRouteTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTileUi()
    }

    override fun onClick() {
        super.onClick()
        val isRunning = VpnRuntimeState.status.value.isRunning
        if (isRunning) {
            DebugLogger.i(DebugTag.TILE, "Quick Tile clicked -> stopping engine")
            NetRouteVpnService.stop(this)
            syncTileUi(forceState = false)
        } else {
            val prepareIntent = VpnService.prepare(this)
            if (prepareIntent == null) {
                DebugLogger.i(DebugTag.TILE, "Quick Tile clicked -> starting engine")
                NetRouteVpnService.start(this)
                syncTileUi(forceState = true)
            } else {
                DebugLogger.w(DebugTag.TILE, "Quick Tile clicked -> VPN consent needed, opening app")
                val launchIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    putExtra(EXTRA_REQUEST_VPN, true)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val pendingIntent = android.app.PendingIntent.getActivity(
                        this,
                        99,
                        launchIntent,
                        android.app.PendingIntent.FLAG_IMMUTABLE or
                            android.app.PendingIntent.FLAG_UPDATE_CURRENT
                    )
                    startActivityAndCollapse(pendingIntent)
                } else {
                    @Suppress("DEPRECATION")
                    startActivityAndCollapse(launchIntent)
                }
            }
        }
    }

    private fun syncTileUi(forceState: Boolean? = null) {
        val tile = qsTile ?: return
        val status = VpnRuntimeState.status.value
        val active = forceState ?: status.isRunning
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = "NetRoute"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (active) {
                "Active (${status.activeEnforcedTransport.displayName})"
            } else {
                "Paused"
            }
        }
        tile.updateTile()
    }

    companion object {
        const val EXTRA_REQUEST_VPN = "extra_request_vpn"

        fun requestTileRefresh(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, NetRouteTileService::class.java)
                )
            }
        }
    }
}
