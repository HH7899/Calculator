package com.calculator.app.data.remote

import okhttp3.Dns
import java.net.Inet4Address
import java.net.InetAddress

/**
 * 仅解析 IPv4 的 DNS。
 *
 * 部分 WiFi（如当前真机所在网络）只下发链路本地 v6 地址，公网 IPv6 出口不通；
 * 而后端域名是 v6/v4 双栈，OkHttp 默认优先尝试 AAAA，会在不通的 v6 连接上长时间
 * 挂起，迟迟不回退 IPv4，表现为视频列表 / 详情一直转圈。这里过滤掉 AAAA，
 * 直接走 IPv4，规避该网络问题。若过滤后无 v4 地址则回退系统解析结果。
 */
object V4OnlyDns : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val all = runCatching { InetAddress.getAllByName(hostname) }.getOrDefault(emptyArray())
        val v4 = all.filterIsInstance<Inet4Address>()
        return v4.ifEmpty { all.toList() }
    }
}
