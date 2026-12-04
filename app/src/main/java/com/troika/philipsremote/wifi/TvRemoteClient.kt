package com.troika.philipsremote.wifi

import com.troika.philipsremote.wifi.Pb.long
import com.troika.philipsremote.wifi.Pb.msg
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.OutputStream
import javax.net.ssl.SSLSocket

/** Клиент Android TV Remote Protocol v2 (порт 6466). */
class TvRemoteClient {
    enum class Conn { OK, UNREACHABLE, UNPAIRED }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Any()
    private val mutex = Mutex()

    @Volatile private var sock: SSLSocket? = null
    @Volatile private var out: OutputStream? = null
    @Volatile private var ready: CompletableDeferred<Unit> = CompletableDeferred()
    @Volatile private var host: String? = null
    @Volatile private var imeCounter = 0
    @Volatile private var fieldCounter = 0

    val connected: Boolean
        get() = sock?.isClosed == false && ready.isCompleted && !ready.isCancelled && host != null

    suspend fun ensure(h: String): Conn {
        return mutex.withLock {
            if (host == h && connected) return@withLock Conn.OK
            close()
            val rd = CompletableDeferred<Unit>()
            ready = rd
            val s = try {
                withContext(Dispatchers.IO) { TvTls.socket(h, 6466) }
            } catch (e: Exception) {
                return@withLock Conn.UNREACHABLE
            }
            s.soTimeout = 0
            sock = s
            out = s.outputStream
            host = h
            scope.launch { readLoop(s, rd) }
            try {
                withTimeout(6000) { rd.await() }
                Conn.OK
            } catch (e: Exception) {
                close()
                Conn.UNPAIRED
            }
        }
    }

    fun close() {
        try { sock?.close() } catch (_: Exception) {}
        sock = null; out = null; host = null
    }

    private fun readLoop(s: SSLSocket, rd: CompletableDeferred<Unit>) {
        try {
            val i = s.inputStream
            while (true) {
                val f = Pb.readFrame(i) ?: break
                handle(f, rd)
            }
        } catch (_: Exception) {
        } finally {
            try { s.close() } catch (_: Exception) {}
            if (!rd.isCompleted) rd.completeExceptionally(IllegalStateException("closed"))
        }
    }

    private fun devInfo() = Pb.W().s(1, "Philips Remote").s(2, "TR0IKA").v(3, 1).s(4, "1")
        .s(5, "com.troika.philipsremote").s(6, "1.0.0")

    private fun handle(p: ByteArray, rd: CompletableDeferred<Unit>) {
        val m = Pb.parse(p)
        if (m.containsKey(1)) send(Pb.W().m(1, Pb.W().v(1, 622).m(2, devInfo())).bytes())
        if (m.containsKey(2)) {
            send(Pb.W().m(2, Pb.W().v(1, 622)).bytes())
            rd.complete(Unit)
        }
        m.msg(8)?.let { send(Pb.W().m(9, Pb.W().v(1, it.long(1) ?: 0L)).bytes()) }
        m.msg(21)?.let {
            imeCounter = (it.long(1) ?: 0L).toInt()
            fieldCounter = (it.long(2) ?: 0L).toInt()
        }
        m.msg(20)?.let { it.msg(2)?.long(1)?.let { c -> fieldCounter = c.toInt() } }
    }

    private fun send(bytes: ByteArray): Boolean = synchronized(lock) {
        try {
            Pb.writeFrame(out ?: return false, bytes)
            true
        } catch (e: Exception) {
            close()
            false
        }
    }

    /** direction: 3 = короткое нажатие. */
    fun key(code: Int, direction: Int = 3): Boolean =
        send(Pb.W().m(10, Pb.W().v(1, code).v(2, direction)).bytes())

    fun text(t: String): Boolean {
        val n = (t.length - 1).coerceAtLeast(0)
        val edit = Pb.W().v(1, 1).m(2, Pb.W().v(1, n).v(2, n).s(3, t))
        return send(Pb.W().m(21, Pb.W().v(1, imeCounter).v(2, fieldCounter).m(3, edit)).bytes())
    }

    fun launch(link: String): Boolean =
        send(Pb.W().m(90, Pb.W().s(1, link)).bytes())
}
