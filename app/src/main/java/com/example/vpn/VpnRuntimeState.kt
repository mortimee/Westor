package com.example.vpn

import com.example.data.model.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class VpnRuntimeStatus(
    val isRunning: Boolean = false,
    val capturedAppCount: Int = 0,
    val activeEnforcedTransport: TransportType = TransportType.NONE,
    val blockedPacketCount: Long = 0L,
    val blockedBytes: Long = 0L,
    val lastReconfiguredAt: Long = 0L
)

object VpnRuntimeState {
    private val _status = MutableStateFlow(VpnRuntimeStatus())
    val status: StateFlow<VpnRuntimeStatus> = _status.asStateFlow()

    fun setRunning(running: Boolean, capturedCount: Int, transport: TransportType) {
        _status.update {
            it.copy(
                isRunning = running,
                capturedAppCount = capturedCount,
                activeEnforcedTransport = transport,
                lastReconfiguredAt = System.currentTimeMillis()
            )
        }
    }

    fun recordBlockedPacket(bytes: Int) {
        _status.update {
            it.copy(
                blockedPacketCount = it.blockedPacketCount + 1L,
                blockedBytes = it.blockedBytes + bytes.toLong()
            )
        }
    }

    fun resetSessionCounters() {
        _status.update {
            it.copy(blockedPacketCount = 0L, blockedBytes = 0L)
        }
    }
}
