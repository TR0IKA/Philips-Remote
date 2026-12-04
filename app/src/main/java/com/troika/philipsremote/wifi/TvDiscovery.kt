package com.troika.philipsremote.wifi

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import com.troika.philipsremote.data.Tv
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** Поиск телевизоров Android TV в сети через mDNS (_androidtvremote2._tcp). */
class TvDiscovery(ctx: Context) {
    private val nsd = ctx.getSystemService(Context.NSD_SERVICE) as NsdManager

    fun discover(): Flow<Tv> = callbackFlow {
        val lock = Any()
        val queue = ArrayDeque<NsdServiceInfo>()
        var busy = false

        fun next() {
            val info = synchronized(lock) {
                if (busy || queue.isEmpty()) null else { busy = true; queue.removeFirst() }
            } ?: return
            @Suppress("DEPRECATION")
            nsd.resolveService(info, object : NsdManager.ResolveListener {
                override fun onResolveFailed(si: NsdServiceInfo, code: Int) {
                    synchronized(lock) { busy = false }
                    next()
                }
                override fun onServiceResolved(si: NsdServiceInfo) {
                    @Suppress("DEPRECATION")
                    val h = si.host?.hostAddress
                    if (h != null && !h.contains(':')) trySend(Tv(si.serviceName, h))
                    synchronized(lock) { busy = false }
                    next()
                }
            })
        }

        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(t: String) {}
            override fun onStartDiscoveryFailed(t: String, code: Int) { close() }
            override fun onStopDiscoveryFailed(t: String, code: Int) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onServiceFound(si: NsdServiceInfo) {
                synchronized(lock) { queue.addLast(si) }
                next()
            }
            override fun onServiceLost(si: NsdServiceInfo) {}
        }
        nsd.discoverServices("_androidtvremote2._tcp", NsdManager.PROTOCOL_DNS_SD, listener)
        awaitClose { try { nsd.stopServiceDiscovery(listener) } catch (_: Exception) {} }
    }

    suspend fun findByName(name: String, ms: Long): Tv? =
        withTimeoutOrNull(ms) { discover().first { it.name == name } }
}
