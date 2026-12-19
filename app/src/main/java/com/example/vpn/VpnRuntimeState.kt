package com.example.vpn

import com.example.data.model.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScanDiagnostics(
    val launcherAppCount: Int = 0,
    val deviceServiceCount: Int = 0,
    val deviceServicePackages: List<String> = emptyList(),
    val lastScanDurationMs: Long = 0L,
    val lastScannedAt: Long = 0L
)

data class VpnRuntimeStatus(
    val isRunning: Boolean = false,
    val capturedAppCount: Int = 0,
    val capturedPackages: List<String> = emptyList(),
    val activeEnforcedTransport: TransportType = TransportType.NONE,
    val blockedPacketCount: Long = 0L,
    val blockedBytes: Long = 0L,
    val tunEstablishedCount: Int = 0,
    val lastReconfiguredAt: Long = 0L,
    val lastError: String? = null,
    val scanDiagnostics: ScanDiagnostics = ScanDiagnostics()
)

object VpnRuntimeState {
    private val _status = MutableStateFlow(VpnRuntimeStatus())
    val status: StateFlow<VpnRuntimeStatus> = _status.asStateFlow()

    fun setRunning(
        running: Boolean,
        capturedCount: Int,
        transport: TransportType,
        capturedPackages: List<String> = emptyList()
    ) {
        _status.update {
            it.copy(
                isRunning = running,
                capturedAppCount = capturedCount,
                capturedPackages = capturedPackages,
                activeEnforcedTransport = transport,
                tunEstablishedCount = if (running) it.tunEstablishedCount + 1 else it.tunEstablishedCount,
                lastReconfiguredAt = System.currentTimeMillis(),
                lastError = if (running) null else it.lastError
            )
        }
    }

    fun recordError(message: String) {
        _status.update {
            it.copy(lastError = message)
        }
    }

    fun updateScanDiagnostics(diagnostics: ScanDiagnostics) {
        _status.update {
            it.copy(scanDiagnostics = diagnostics)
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
