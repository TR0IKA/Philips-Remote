package com.troika.philipsremote.wifi

import com.troika.philipsremote.wifi.Pb.long
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.math.BigInteger
import java.security.MessageDigest
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPublicKey
import javax.net.ssl.SSLSocket

/** Сопряжение с PIN-кодом (порт 6467). Код отображается на экране телевизора. */
class TvPairing(private val host: String) {
    private var sock: SSLSocket? = null
    private var o: OutputStream? = null
    private var i: InputStream? = null

    private fun frame(inner: Pb.W): ByteArray = inner.bytes()
    private fun outer(f: Int, body: Pb.W) = Pb.W().v(1, 2).v(2, 200).m(f, body)

    private fun expectOk(i: InputStream) {
        val m = Pb.parse(Pb.readFrame(i) ?: error("closed"))
        if (m.long(2) != 200L) error("status")
    }

    /** Запускает сопряжение; true — телевизор показал код. */
    suspend fun begin(): Boolean = withContext(Dispatchers.IO) {
        try {
            val s = TvTls.socket(host, 6467)
            s.soTimeout = 20_000
            sock = s; o = s.outputStream; i = s.inputStream
            val enc = { Pb.W().v(1, 3).v(2, 6) }   // HEXADECIMAL, 6 символов
            Pb.writeFrame(o!!, outer(10, Pb.W().s(1, "androidtvremote2").s(2, "Philips Remote")).bytes())
            expectOk(i!!)
            Pb.writeFrame(o!!, outer(20, Pb.W().m(1, enc()).m(2, enc()).v(3, 1)).bytes())
            expectOk(i!!)
            Pb.writeFrame(o!!, outer(30, Pb.W().m(1, enc()).v(2, 1)).bytes())
            expectOk(i!!)
            true
        } catch (e: Exception) {
            close(); false
        }
    }

    private fun unsigned(b: BigInteger): ByteArray {
        val a = b.toByteArray()
        return if (a.size > 1 && a[0] == 0.toByte()) a.copyOfRange(1, a.size) else a
    }

    suspend fun finish(codeRaw: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val code = codeRaw.trim().uppercase()
            if (!Regex("[0-9A-F]{6}").matches(code)) return@withContext false
            val codeBytes = ByteArray(3) { code.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
            val s = sock ?: return@withContext false
            val server = (s.session.peerCertificates[0] as X509Certificate).publicKey as RSAPublicKey
            val client = TvTls.clientCert().publicKey as RSAPublicKey
            val md = MessageDigest.getInstance("SHA-256")
            md.update(unsigned(client.modulus))
            md.update(unsigned(client.publicExponent))
            md.update(unsigned(server.modulus))
            md.update(unsigned(server.publicExponent))
            md.update(codeBytes.copyOfRange(1, 3))
            val hash = md.digest()
            if (hash[0] != codeBytes[0]) return@withContext false   // неверный код
            Pb.writeFrame(o!!, outer(40, Pb.W().m(1, hash)).bytes())
            expectOk(i!!)
            true
        } catch (e: Exception) {
            false
        } finally {
            close()
        }
    }

    fun close() {
        try { sock?.close() } catch (_: Exception) {}
        sock = null
    }
}
