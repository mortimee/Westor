package com.example.vpn

import java.net.InetAddress

data class ParsedPacket(
    val ipVersion: Int,
    val protocolNumber: Int,
    val protocolName: String,
    val sourceIp: String,
    val sourcePort: Int,
    val destinationIp: String,
    val destinationPort: Int,
    val totalLength: Int
)

object PacketParser {

    const val PROTO_ICMP = 1
    const val PROTO_TCP = 6
    const val PROTO_UDP = 17
    const val PROTO_ICMPV6 = 58

    fun parse(buffer: ByteArray, length: Int): ParsedPacket? {
        if (length < 20) return null
        val version = (buffer[0].toInt() ushr 4) and 0x0F
        return when (version) {
            4 -> parseIpv4(buffer, length)
            6 -> parseIpv6(buffer, length)
            else -> null
        }
    }

    private fun parseIpv4(buffer: ByteArray, length: Int): ParsedPacket? {
        val ihl = (buffer[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl) return null

        val protocol = buffer[9].toInt() and 0xFF
        val srcIp = runCatching {
            InetAddress.getByAddress(buffer.copyOfRange(12, 16)).hostAddress
        }.getOrNull() ?: return null
        val dstIp = runCatching {
            InetAddress.getByAddress(buffer.copyOfRange(16, 20)).hostAddress
        }.getOrNull() ?: return null

        var srcPort = 0
        var dstPort = 0
        if ((protocol == PROTO_TCP || protocol == PROTO_UDP) && length >= ihl + 4) {
            srcPort = ((buffer[ihl].toInt() and 0xFF) shl 8) or (buffer[ihl + 1].toInt() and 0xFF)
            dstPort = ((buffer[ihl + 2].toInt() and 0xFF) shl 8) or (buffer[ihl + 3].toInt() and 0xFF)
        }

        return ParsedPacket(
            ipVersion = 4,
            protocolNumber = protocol,
            protocolName = protocolLabel(protocol),
            sourceIp = srcIp,
            sourcePort = srcPort,
            destinationIp = dstIp,
            destinationPort = dstPort,
            totalLength = length
        )
    }

    private fun parseIpv6(buffer: ByteArray, length: Int): ParsedPacket? {
        if (length < 40) return null
        val protocol = buffer[6].toInt() and 0xFF
        val srcIp = runCatching {
            InetAddress.getByAddress(buffer.copyOfRange(8, 24)).hostAddress
        }.getOrNull() ?: return null
        val dstIp = runCatching {
            InetAddress.getByAddress(buffer.copyOfRange(24, 40)).hostAddress
        }.getOrNull() ?: return null

        var srcPort = 0
        var dstPort = 0
        if ((protocol == PROTO_TCP || protocol == PROTO_UDP) && length >= 44) {
            srcPort = ((buffer[40].toInt() and 0xFF) shl 8) or (buffer[41].toInt() and 0xFF)
            dstPort = ((buffer[42].toInt() and 0xFF) shl 8) or (buffer[43].toInt() and 0xFF)
        }

        return ParsedPacket(
            ipVersion = 6,
            protocolNumber = protocol,
            protocolName = protocolLabel(protocol),
            sourceIp = srcIp,
            sourcePort = srcPort,
            destinationIp = dstIp,
            destinationPort = dstPort,
            totalLength = length
        )
    }

    private fun protocolLabel(protocol: Int): String = when (protocol) {
        PROTO_TCP -> "TCP"
        PROTO_UDP -> "UDP"
        PROTO_ICMP -> "ICMP"
        PROTO_ICMPV6 -> "ICMPv6"
        else -> "IP($protocol)"
    }
}
