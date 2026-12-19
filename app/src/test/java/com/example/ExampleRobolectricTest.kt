package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.ActiveTransportState
import com.example.data.model.TransportType
import com.example.debug.DebugLevel
import com.example.debug.DebugLogger
import com.example.debug.DebugTag
import com.example.vpn.ScanDiagnostics
import com.example.vpn.VpnRuntimeStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("NetRoute", appName)
  }

  @Test
  fun `debug logger respects verbose toggle and formats report`() {
    DebugLogger.clear()
    DebugLogger.verboseEnabled = false
    DebugLogger.d(DebugTag.VPN, "Hidden verbose event")
    DebugLogger.i(DebugTag.VPN, "Visible info event")
    assertEquals(1, DebugLogger.logs.value.size)
    assertEquals(DebugLevel.INFO, DebugLogger.logs.value.first().level)

    DebugLogger.verboseEnabled = true
    DebugLogger.d(DebugTag.NET, "Visible debug event")
    assertEquals(2, DebugLogger.logs.value.size)

    val report = DebugLogger.buildDiagnosticsReport(
      vpnStatus = VpnRuntimeStatus(isRunning = true, capturedAppCount = 1, capturedPackages = listOf("com.samsung.android.lool")),
      transportState = ActiveTransportState(activeTransport = TransportType.WIFI, isWifiConnected = true, transportDetail = "Wi-Fi"),
      scanDiagnostics = ScanDiagnostics(launcherAppCount = 10, deviceServiceCount = 2, deviceServicePackages = listOf("com.samsung.android.lool", "com.google.android.gms")),
      hasVpnPermission = true,
      hasNotificationPermission = true,
      totalRuleCount = 1,
      entries = DebugLogger.logs.value
    )
    assertTrue(report.contains("NetRoute Debug Report"))
    assertTrue(report.contains("com.samsung.android.lool"))
    assertTrue(report.contains("Visible debug event"))
  }
}
