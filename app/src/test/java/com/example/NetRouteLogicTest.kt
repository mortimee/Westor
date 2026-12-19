package com.example

import com.example.data.model.NetworkMode
import com.example.data.model.TransportType
import com.example.data.repository.AppScannerRepository
import com.example.vpn.PacketParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NetRouteLogicTest {

    @Test
    fun `network mode allowance rules enforce wifi and mobile properly`() {
        assertTrue(NetworkMode.AUTO.isAllowedOn(TransportType.WIFI))
        assertTrue(NetworkMode.AUTO.isAllowedOn(TransportType.CELLULAR))
        assertFalse(NetworkMode.AUTO.isAllowedOn(TransportType.NONE))

        assertTrue(NetworkMode.WIFI_ONLY.isAllowedOn(TransportType.WIFI))
        assertFalse(NetworkMode.WIFI_ONLY.isAllowedOn(TransportType.CELLULAR))

        assertFalse(NetworkMode.MOBILE_ONLY.isAllowedOn(TransportType.WIFI))
        assertTrue(NetworkMode.MOBILE_ONLY.isAllowedOn(TransportType.CELLULAR))

        assertFalse(NetworkMode.BLOCKED.isAllowedOn(TransportType.WIFI))
        assertFalse(NetworkMode.BLOCKED.isAllowedOn(TransportType.CELLULAR))
    }

    @Test
    fun `packet parser extracts ipv4 tcp headers accurately`() {
        // Minimal IPv4 (20 bytes) + TCP ports (4 bytes)
        val packet = ByteArray(24)
        packet[0] = 0x45.toByte() // IPv4, IHL = 5 (20 bytes)
        packet[9] = PacketParser.PROTO_TCP.toByte()
        // Src IP: 10.215.173.1
        packet[12] = 10
        packet[13] = 215.toByte()
        packet[14] = 173.toByte()
        packet[15] = 1
        // Dst IP: 142.250.72.14
        packet[16] = 142.toByte()
        packet[17] = 250.toByte()
        packet[18] = 72
        packet[19] = 14
        // Src port: 54321 (0xD431)
        packet[20] = 0xD4.toByte()
        packet[21] = 0x31
        // Dst port: 443 (0x01BB)
        packet[22] = 0x01
        packet[23] = 0xBB.toByte()

        val parsed = PacketParser.parse(packet, packet.size)
        assertNotNull(parsed)
        assertEquals(4, parsed!!.ipVersion)
        assertEquals("TCP", parsed.protocolName)
        assertEquals("10.215.173.1", parsed.sourceIp)
        assertEquals("142.250.72.14", parsed.destinationIp)
        assertEquals(54321, parsed.sourcePort)
        assertEquals(443, parsed.destinationPort)
    }

    @Test
    fun `packet parser rejects truncated buffers`() {
        assertNull(PacketParser.parse(ByteArray(10), 10))
    }

    @Test
    fun `device service package list includes samsung and android core services`() {
        assertTrue(AppScannerRepository.DEVICE_SERVICE_PACKAGES.contains("com.samsung.android.svcagent"))
        assertTrue(AppScannerRepository.DEVICE_SERVICE_PACKAGES.contains("com.samsung.android.lool"))
        assertTrue(AppScannerRepository.DEVICE_SERVICE_PACKAGES.contains("com.samsung.android.sm.devicesecurity"))
        assertTrue(AppScannerRepository.DEVICE_SERVICE_PACKAGES.contains("com.google.android.gms"))
    }
}
