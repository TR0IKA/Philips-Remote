package com.troika.philipsremote.wifi

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/** Минимальный protobuf-кодек, достаточный для Android TV Remote Protocol v2. */
object Pb {
    class W {
        private val b = ByteArrayOutputStream()
        private fun varint(v0: Long) {
            var v = v0
            while ((v and 0x7FL.inv()) != 0L) {
                b.write(((v and 0x7F) or 0x80).toInt())
                v = v ushr 7
            }
            b.write(v.toInt())
        }
        fun v(f: Int, x: Long): W { varint((f shl 3).toLong()); varint(x); return this }
        fun v(f: Int, x: Int): W = v(f, x.toLong())
        fun m(f: Int, bytes: ByteArray): W {
            varint(((f shl 3) or 2).toLong()); varint(bytes.size.toLong()); b.write(bytes); return this
        }
        fun m(f: Int, w: W): W = m(f, w.bytes())
        fun s(f: Int, s: String): W = m(f, s.toByteArray(Charsets.UTF_8))
        fun bytes(): ByteArray = b.toByteArray()
    }

    /** Значения: Long (varint) или ByteArray (вложенное сообщение/строка/bytes). */
    fun parse(d: ByteArray): Map<Int, List<Any>> {
        val res = HashMap<Int, MutableList<Any>>()
        var i = 0
        fun rv(): Long {
            var r = 0L
            var s = 0
            while (true) {
                val x = d[i++].toInt()
                r = r or ((x and 0x7F).toLong() shl s)
                if ((x and 0x80) == 0) break
                s += 7
            }
            return r
        }
        try {
            while (i < d.size) {
                val t = rv()
                val f = (t shr 3).toInt()
                when ((t and 7).toInt()) {
                    0 -> res.getOrPut(f) { mutableListOf() }.add(rv())
                    2 -> {
                        val n = rv().toInt()
                        res.getOrPut(f) { mutableListOf() }.add(d.copyOfRange(i, i + n))
                        i += n
                    }
                    1 -> i += 8
                    5 -> i += 4
                    else -> return res
                }
            }
        } catch (e: Exception) { /* обрезанное сообщение */ }
        return res
    }

    fun Map<Int, List<Any>>.long(f: Int): Long? = this[f]?.firstOrNull() as? Long
    fun Map<Int, List<Any>>.msg(f: Int): Map<Int, List<Any>>? =
        (this[f]?.firstOrNull() as? ByteArray)?.let { parse(it) }

    fun writeFrame(o: OutputStream, p: ByteArray) {
        val h = ByteArrayOutputStream()
        var n = p.size
        while (n >= 0x80) { h.write((n and 0x7F) or 0x80); n = n ushr 7 }
        h.write(n)
        o.write(h.toByteArray())
        o.write(p)
        o.flush()
    }

    fun readFrame(i: InputStream): ByteArray? {
        var len = 0
        var s = 0
        while (true) {
            val b = i.read()
            if (b < 0) return null
            len = len or ((b and 0x7F) shl s)
            if ((b and 0x80) == 0) break
            s += 7
        }
        val buf = ByteArray(len)
        var off = 0
        while (off < len) {
            val r = i.read(buf, off, len - off)
            if (r < 0) return null
            off += r
        }
        return buf
    }
}
