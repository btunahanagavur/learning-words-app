package com.snapword.app.domain

/**
 * Pure Kotlin Multiplatform SHA-256, SHA-512, hex codec, and RFC 8032 Ed25519 signature verification.
 * Zero JVM/Android dependencies so identical verification works across Android, Desktop, and iOS.
 */
object HexCodec {
    private const val DIGITS = "0123456789abcdef"

    fun encode(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xff
            out[i * 2] = DIGITS[v ushr 4]
            out[i * 2 + 1] = DIGITS[v and 0x0f]
        }
        return out.concatToString()
    }

    fun decode(hex: String): ByteArray? {
        val clean = hex.trim()
        if (clean.isEmpty() || clean.length % 2 != 0) return null
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            val hi = nibble(clean[i * 2])
            val lo = nibble(clean[i * 2 + 1])
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    private fun nibble(ch: Char): Int = when (ch) {
        in '0'..'9' -> ch - '0'
        in 'a'..'f' -> ch - 'a' + 10
        in 'A'..'F' -> ch - 'A' + 10
        else -> -1
    }
}

object Sha256 {
    private val K = intArrayOf(
        0x428a2f98, 0x71374491, -0x4a3f0431, -0x164a245b, 0x3956c25b, 0x59f111f1, -0x6dc07d5c, -0x54e3a12b,
        -0x27f85568, 0x12835b01, 0x243185be, 0x550c7dc3, 0x72be5d74, -0x7f214e02, -0x6423f959, -0x3e640e8c,
        -0x1b64963f, -0x1041b87a, 0x0fc19dc6, 0x240ca1cc, 0x2de92c6f, 0x4a7484aa, 0x5cb0a9dc, 0x76f988da,
        -0x67c1aeae, -0x57ce3993, -0x4ffcd838, -0x40a68039, -0x391ff40d, -0x2a586eb9, 0x06ca6351, 0x14292967,
        0x27b70a85, 0x2e1b2138, 0x4d2c6dfc, 0x53380d13, 0x650a7354, 0x766a0abb, -0x7e3d36d2, -0x6d8dd37b,
        -0x5d40175f, -0x57e599b5, -0x3db47490, -0x3893ae5d, -0x2e6d17e7, -0x2966f9dc, -0x0bf1ca7b, 0x106aa070,
        0x19a4c116, 0x1e376c08, 0x2748774c, 0x34b0bcb5, 0x391c0cb3, 0x4ed8aa4a, 0x5b9cca4f, 0x682e6ff3,
        0x748f82ee, 0x78a5636f, -0x7b3787ec, -0x7338fdf8, -0x6f410006, -0x5baf9315, -0x41065c09, -0x398e870e
    )

    fun hex(data: ByteArray): String = HexCodec.encode(digest(data))

    fun digest(data: ByteArray): ByteArray {
        val bitLen = data.size.toLong() * 8L
        val padLen = ((56 - (data.size + 1) % 64) + 64) % 64
        val msg = ByteArray(data.size + 1 + padLen + 8)
        data.copyInto(msg)
        msg[data.size] = 0x80.toByte()
        for (i in 0 until 8) {
            msg[msg.size - 1 - i] = (bitLen ushr (i * 8)).toByte()
        }

        var h0 = 0x6a09e667
        var h1 = -0x4498517b
        var h2 = 0x3c6ef372
        var h3 = -0x5ab00ac6
        var h4 = 0x510e527f
        var h5 = -0x64fa9774
        var h6 = 0x1f83d9ab
        var h7 = 0x5be0cd19
        val w = IntArray(64)

        var off = 0
        while (off < msg.size) {
            for (i in 0 until 16) {
                val p = off + i * 4
                w[i] = ((msg[p].toInt() and 0xff) shl 24) or
                    ((msg[p + 1].toInt() and 0xff) shl 16) or
                    ((msg[p + 2].toInt() and 0xff) shl 8) or
                    (msg[p + 3].toInt() and 0xff)
            }
            for (i in 16 until 64) {
                val x = w[i - 15]
                val y = w[i - 2]
                val s0 = x.rotateRight(7) xor x.rotateRight(18) xor (x ushr 3)
                val s1 = y.rotateRight(17) xor y.rotateRight(19) xor (y ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = h0
            var b = h1
            var c = h2
            var d = h3
            var e = h4
            var f = h5
            var g = h6
            var h = h7
            for (i in 0 until 64) {
                val s1 = e.rotateRight(6) xor e.rotateRight(11) xor e.rotateRight(25)
                val ch = (e and f) xor (e.inv() and g)
                val temp1 = h + s1 + ch + K[i] + w[i]
                val s0 = a.rotateRight(2) xor a.rotateRight(13) xor a.rotateRight(22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val temp2 = s0 + maj
                h = g
                g = f
                f = e
                e = d + temp1
                d = c
                c = b
                b = a
                a = temp1 + temp2
            }
            h0 += a
            h1 += b
            h2 += c
            h3 += d
            h4 += e
            h5 += f
            h6 += g
            h7 += h
            off += 64
        }

        val out = ByteArray(32)
        val hs = intArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)
        for (i in 0 until 8) {
            val v = hs[i]
            out[i * 4] = (v ushr 24).toByte()
            out[i * 4 + 1] = (v ushr 16).toByte()
            out[i * 4 + 2] = (v ushr 8).toByte()
            out[i * 4 + 3] = v.toByte()
        }
        return out
    }
}

object Sha512 {
    private val K = longArrayOf(
        0x428a2f98d728ae22UL.toLong(), 0x7137449123ef65cdUL.toLong(), 0xb5c0fbcfec4d3b2fUL.toLong(), 0xe9b5dba58189dbbcUL.toLong(),
        0x3956c25bf348b538UL.toLong(), 0x59f111f1b605d019UL.toLong(), 0x923f82a4af194f9bUL.toLong(), 0xab1c5ed5da6d8118UL.toLong(),
        0xd807aa98a3030242UL.toLong(), 0x12835b0145706fbeUL.toLong(), 0x243185be4ee4b28cUL.toLong(), 0x550c7dc3d5ffb4e2UL.toLong(),
        0x72be5d74f27b896fUL.toLong(), 0x80deb1fe3b1696b1UL.toLong(), 0x9bdc06a725c71235UL.toLong(), 0xc19bf174cf692694UL.toLong(),
        0xe49b69c19ef14ad2UL.toLong(), 0xefbe4786384f25e3UL.toLong(), 0x0fc19dc68b8cd5b5UL.toLong(), 0x240ca1cc77ac9c65UL.toLong(),
        0x2de92c6f592b0275UL.toLong(), 0x4a7484aa6ea6e483UL.toLong(), 0x5cb0a9dcbd41fbd4UL.toLong(), 0x76f988da831153b5UL.toLong(),
        0x983e5152ee66dfabUL.toLong(), 0xa831c66d2db43210UL.toLong(), 0xb00327c898fb213fUL.toLong(), 0xbf597fc7beef0ee4UL.toLong(),
        0xc6e00bf33da88fc2UL.toLong(), 0xd5a79147930aa725UL.toLong(), 0x06ca6351e003826fUL.toLong(), 0x142929670a0e6e70UL.toLong(),
        0x27b70a8546d22ffcUL.toLong(), 0x2e1b21385c26c926UL.toLong(), 0x4d2c6dfc5ac42aedUL.toLong(), 0x53380d139d95b3dfUL.toLong(),
        0x650a73548baf63deUL.toLong(), 0x766a0abb3c77b2a8UL.toLong(), 0x81c2c92e47edaee6UL.toLong(), 0x92722c851482353bUL.toLong(),
        0xa2bfe8a14cf10364UL.toLong(), 0xa81a664bbc423001UL.toLong(), 0xc24b8b70d0f89791UL.toLong(), 0xc76c51a30654be30UL.toLong(),
        0xd192e819d6ef5218UL.toLong(), 0xd69906245565a910UL.toLong(), 0xf40e35855771202aUL.toLong(), 0x106aa07032bbd1b8UL.toLong(),
        0x19a4c116b8d2d0c8UL.toLong(), 0x1e376c085141ab53UL.toLong(), 0x2748774cdf8eeb99UL.toLong(), 0x34b0bcb5e19b48a8UL.toLong(),
        0x391c0cb3c5c95a63UL.toLong(), 0x4ed8aa4ae3418acbUL.toLong(), 0x5b9cca4f7763e373UL.toLong(), 0x682e6ff3d6b2b8a3UL.toLong(),
        0x748f82ee5defb2fcUL.toLong(), 0x78a5636f43172f60UL.toLong(), 0x84c87814a1f0ab72UL.toLong(), 0x8cc702081a6439ecUL.toLong(),
        0x90befffa23631e28UL.toLong(), 0xa4506cebde82bde9UL.toLong(), 0xbef9a3f7b2c67915UL.toLong(), 0xc67178f2e372532bUL.toLong(),
        0xca273eceea26619cUL.toLong(), 0xd186b8c721c0c207UL.toLong(), 0xeada7dd6cde0eb1eUL.toLong(), 0xf57d4f7fee6ed178UL.toLong(),
        0x06f067aa72176fbaUL.toLong(), 0x0a637dc5a2c898a6UL.toLong(), 0x113f9804bef90daeUL.toLong(), 0x1b710b35131c471bUL.toLong(),
        0x28db77f523047d84UL.toLong(), 0x32caab7b40c72493UL.toLong(), 0x3c9ebe0a15c9bebcUL.toLong(), 0x431d67c49c100d4cUL.toLong(),
        0x4cc5d4becb3e42b6UL.toLong(), 0x597f299cfc657e2aUL.toLong(), 0x5fcb6fab3ad6faecUL.toLong(), 0x6c44198c4a475817UL.toLong()
    )

    fun digest(data: ByteArray): ByteArray {
        val bitLenLo = data.size.toLong() shl 3
        val bitLenHi = data.size.toLong() ushr 61
        val padLen = ((112 - (data.size + 1) % 128) + 128) % 128
        val msg = ByteArray(data.size + 1 + padLen + 16)
        data.copyInto(msg)
        msg[data.size] = 0x80.toByte()
        for (i in 0 until 8) {
            msg[msg.size - 1 - i] = (bitLenLo ushr (i * 8)).toByte()
            msg[msg.size - 9 - i] = (bitLenHi ushr (i * 8)).toByte()
        }

        var h0 = 0x6a09e667f3bcc908UL.toLong()
        var h1 = 0xbb67ae8584caa73bUL.toLong()
        var h2 = 0x3c6ef372fe94f82bUL.toLong()
        var h3 = 0xa54ff53a5f1d36f1UL.toLong()
        var h4 = 0x510e527fade682d1UL.toLong()
        var h5 = 0x9b05688c2b3e6c1fUL.toLong()
        var h6 = 0x1f83d9abfb41bd6bUL.toLong()
        var h7 = 0x5be0cd19137e2179UL.toLong()
        val w = LongArray(80)

        var off = 0
        while (off < msg.size) {
            for (i in 0 until 16) {
                val p = off + i * 8
                w[i] = ((msg[p].toLong() and 0xffL) shl 56) or
                    ((msg[p + 1].toLong() and 0xffL) shl 48) or
                    ((msg[p + 2].toLong() and 0xffL) shl 40) or
                    ((msg[p + 3].toLong() and 0xffL) shl 32) or
                    ((msg[p + 4].toLong() and 0xffL) shl 24) or
                    ((msg[p + 5].toLong() and 0xffL) shl 16) or
                    ((msg[p + 6].toLong() and 0xffL) shl 8) or
                    (msg[p + 7].toLong() and 0xffL)
            }
            for (i in 16 until 80) {
                val x = w[i - 15]
                val y = w[i - 2]
                val s0 = x.rotateRight(1) xor x.rotateRight(8) xor (x ushr 7)
                val s1 = y.rotateRight(19) xor y.rotateRight(61) xor (y ushr 6)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = h0
            var b = h1
            var c = h2
            var d = h3
            var e = h4
            var f = h5
            var g = h6
            var h = h7
            for (i in 0 until 80) {
                val s1 = e.rotateRight(14) xor e.rotateRight(18) xor e.rotateRight(41)
                val ch = (e and f) xor (e.inv() and g)
                val temp1 = h + s1 + ch + K[i] + w[i]
                val s0 = a.rotateRight(28) xor a.rotateRight(34) xor a.rotateRight(39)
                val maj = (a and b) xor (a and c) xor (b and c)
                val temp2 = s0 + maj
                h = g
                g = f
                f = e
                e = d + temp1
                d = c
                c = b
                b = a
                a = temp1 + temp2
            }
            h0 += a
            h1 += b
            h2 += c
            h3 += d
            h4 += e
            h5 += f
            h6 += g
            h7 += h
            off += 128
        }

        val out = ByteArray(64)
        val hs = longArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)
        for (i in 0 until 8) {
            val v = hs[i]
            for (j in 0 until 8) {
                out[i * 8 + j] = (v ushr ((7 - j) * 8)).toByte()
            }
        }
        return out
    }
}

/**
 * Pure Kotlin RFC 8032 Ed25519 signature verifier (TweetNaCl 16-limb field arithmetic mod 2^255 - 19).
 */
object Ed25519 {
    private val GF0 = LongArray(16)
    private val GF1 = LongArray(16).also { it[0] = 1L }
    private val D = longArrayOf(
        0x78a3, 0x1359, 0x4dca, 0x75eb, 0xd8ab, 0x4141, 0x0a4d, 0x0070,
        0xe898, 0x7779, 0x4079, 0x8cc7, 0xfe73, 0x2b6f, 0x6cee, 0x5203
    )
    private val D2 = longArrayOf(
        0xf159, 0x26b2, 0x9b94, 0xebd6, 0xb156, 0x8283, 0x149a, 0x00e0,
        0xd130, 0xeef3, 0x80f2, 0x198e, 0xfce7, 0x56df, 0xd9dc, 0x2406
    )
    private val X = longArrayOf(
        0xd51a, 0x8f25, 0x2d60, 0xc956, 0xa7b2, 0x9525, 0xc760, 0x692c,
        0xdc5c, 0xfdd6, 0xe231, 0xc0a4, 0x53fe, 0xcd6e, 0x36d3, 0x2169
    )
    private val Y = longArrayOf(
        0x6658, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666,
        0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666, 0x6666
    )
    private val I = longArrayOf(
        0xa0b0, 0x4a0e, 0x1b27, 0xc4ee, 0xe478, 0xad2f, 0x1806, 0x2f43,
        0xd7a7, 0x3dfb, 0x0099, 0x2b4d, 0xdf0b, 0x4fc1, 0x2480, 0x2b83
    )
    private val L = longArrayOf(
        0xed, 0xd3, 0xf5, 0x5c, 0x1a, 0x63, 0x12, 0x58,
        0xd6, 0x9c, 0xf7, 0xa2, 0xde, 0xf9, 0xde, 0x14,
        0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0x10
    )

    fun verify(publicKey32: ByteArray, message: ByteArray, signature64: ByteArray): Boolean {
        if (publicKey32.size != 32 || signature64.size != 64) return false
        if (!isCanonicalScalar(signature64, 32)) return false

        val q = Array(4) { LongArray(16) }
        if (unpackneg(q, publicKey32) != 0) return false

        val hashInput = ByteArray(64 + message.size)
        signature64.copyInto(hashInput, destinationOffset = 0, startIndex = 0, endIndex = 32)
        publicKey32.copyInto(hashInput, destinationOffset = 32, startIndex = 0, endIndex = 32)
        message.copyInto(hashInput, destinationOffset = 64)
        val hRaw = Sha512.digest(hashInput)
        val h = ByteArray(32)
        reduce(h, hRaw)

        val p = Array(4) { LongArray(16) }
        val r = Array(4) { LongArray(16) }
        scalarmult(p, q, h)
        val sScalar = signature64.copyOfRange(32, 64)
        scalarbase(r, sScalar)
        add(p, r)

        val t = ByteArray(32)
        pack(t, p)
        return constantTimeEquals32(t, signature64)
    }

    private fun isCanonicalScalar(buf: ByteArray, offset: Int): Boolean {
        for (i in 31 downTo 0) {
            val sb = buf[offset + i].toInt() and 0xff
            val lb = L[i].toInt() and 0xff
            if (sb < lb) return true
            if (sb > lb) return false
        }
        return false
    }

    private fun constantTimeEquals32(a: ByteArray, b: ByteArray): Boolean {
        var diff = 0
        for (i in 0 until 32) {
            diff = diff or ((a[i].toInt() xor b[i].toInt()) and 0xff)
        }
        return diff == 0
    }

    private fun set25519(r: LongArray, a: LongArray) {
        for (i in 0 until 16) r[i] = a[i]
    }

    private fun car25519(o: LongArray) {
        for (i in 0 until 16) {
            o[i] += 65536L
            val c = o[i] shr 16
            if (i < 15) {
                o[i + 1] += c - 1L
            } else {
                o[0] += 38L * (c - 1L)
            }
            o[i] -= c shl 16
        }
    }

    private fun sel25519(p: LongArray, q: LongArray, b: Int) {
        val c = (-(b.toLong()))
        for (i in 0 until 16) {
            val t = c and (p[i] xor q[i])
            p[i] = p[i] xor t
            q[i] = q[i] xor t
        }
    }

    private fun pack25519(o: ByteArray, n: LongArray) {
        val t = LongArray(16)
        val m = LongArray(16)
        for (i in 0 until 16) t[i] = n[i]
        car25519(t)
        car25519(t)
        car25519(t)
        for (j in 0 until 2) {
            m[0] = t[0] - 0xffedL
            for (i in 1 until 15) {
                m[i] = t[i] - 0xffffL - ((m[i - 1] shr 16) and 1L)
                m[i - 1] = m[i - 1] and 0xffffL
            }
            m[15] = t[15] - 0x7fffL - ((m[14] shr 16) and 1L)
            val b = ((m[15] shr 16) and 1L).toInt()
            m[14] = m[14] and 0xffffL
            sel25519(t, m, 1 - b)
        }
        for (i in 0 until 16) {
            o[2 * i] = (t[i] and 0xffL).toByte()
            o[2 * i + 1] = (t[i] shr 8).toByte()
        }
    }

    private fun neq25519(a: LongArray, b: LongArray): Int {
        val c = ByteArray(32)
        val d = ByteArray(32)
        pack25519(c, a)
        pack25519(d, b)
        var diff = 0
        for (i in 0 until 32) {
            diff = diff or ((c[i].toInt() xor d[i].toInt()) and 0xff)
        }
        return if (diff == 0) 0 else -1
    }

    private fun par25519(a: LongArray): Int {
        val d = ByteArray(32)
        pack25519(d, a)
        return d[0].toInt() and 1
    }

    private fun unpack25519(o: LongArray, n: ByteArray) {
        for (i in 0 until 16) {
            o[i] = (n[2 * i].toInt() and 0xff).toLong() + ((n[2 * i + 1].toInt() and 0xff).toLong() shl 8)
        }
        o[15] = o[15] and 0x7fffL
    }

    private fun A(o: LongArray, a: LongArray, b: LongArray) {
        for (i in 0 until 16) o[i] = a[i] + b[i]
    }

    private fun Z(o: LongArray, a: LongArray, b: LongArray) {
        for (i in 0 until 16) o[i] = a[i] - b[i]
    }

    private fun M(o: LongArray, a: LongArray, b: LongArray) {
        val t = LongArray(31)
        for (i in 0 until 16) {
            val ai = a[i]
            for (j in 0 until 16) {
                t[i + j] += ai * b[j]
            }
        }
        for (i in 0 until 15) t[i] += 38L * t[i + 16]
        for (i in 0 until 16) o[i] = t[i]
        car25519(o)
        car25519(o)
    }

    private fun S(o: LongArray, a: LongArray) {
        M(o, a, a)
    }

    private fun inv25519(o: LongArray, i: LongArray) {
        val c = LongArray(16)
        for (a in 0 until 16) c[a] = i[a]
        for (a in 253 downTo 0) {
            S(c, c)
            if (a != 2 && a != 4) M(c, c, i)
        }
        for (a in 0 until 16) o[a] = c[a]
    }

    private fun pow2523(o: LongArray, i: LongArray) {
        val c = LongArray(16)
        for (a in 0 until 16) c[a] = i[a]
        for (a in 250 downTo 0) {
            S(c, c)
            if (a != 1) M(c, c, i)
        }
        for (a in 0 until 16) o[a] = c[a]
    }

    private fun pack(r: ByteArray, p: Array<LongArray>) {
        val tx = LongArray(16)
        val ty = LongArray(16)
        val zi = LongArray(16)
        inv25519(zi, p[2])
        M(tx, p[0], zi)
        M(ty, p[1], zi)
        pack25519(r, ty)
        r[31] = (r[31].toInt() xor (par25519(tx) shl 7)).toByte()
    }

    private fun unpackneg(r: Array<LongArray>, p: ByteArray): Int {
        val t = LongArray(16)
        val chk = LongArray(16)
        val num = LongArray(16)
        val den = LongArray(16)
        val den2 = LongArray(16)
        val den4 = LongArray(16)
        val den6 = LongArray(16)
        set25519(r[2], GF1)
        unpack25519(r[1], p)
        S(num, r[1])
        M(den, num, D)
        Z(num, num, r[2])
        A(den, r[2], den)

        S(den2, den)
        S(den4, den2)
        M(den6, den4, den2)
        M(t, den6, num)
        M(t, t, den)

        pow2523(t, t)
        M(t, t, num)
        M(t, t, den)
        M(t, t, den)
        M(r[0], t, den)

        S(chk, r[0])
        M(chk, chk, den)
        if (neq25519(chk, num) != 0) M(r[0], r[0], I)

        S(chk, r[0])
        M(chk, chk, den)
        if (neq25519(chk, num) != 0) return -1

        if (par25519(r[0]) == ((p[31].toInt() and 0xff) ushr 7)) Z(r[0], GF0, r[0])
        M(r[3], r[0], r[1])
        return 0
    }

    private fun add(p: Array<LongArray>, q: Array<LongArray>) {
        val a = LongArray(16)
        val b = LongArray(16)
        val c = LongArray(16)
        val d = LongArray(16)
        val t = LongArray(16)
        val e = LongArray(16)
        val f = LongArray(16)
        val g = LongArray(16)
        val h = LongArray(16)

        Z(a, p[1], p[0])
        Z(t, q[1], q[0])
        M(a, a, t)
        A(b, p[0], p[1])
        A(t, q[0], q[1])
        M(b, b, t)
        M(c, p[3], q[3])
        M(c, c, D2)
        M(d, p[2], q[2])
        A(d, d, d)
        Z(e, b, a)
        Z(f, d, c)
        A(g, d, c)
        A(h, b, a)

        M(p[0], e, f)
        M(p[1], h, g)
        M(p[2], g, f)
        M(p[3], e, h)
    }

    private fun cswap(p: Array<LongArray>, q: Array<LongArray>, b: Int) {
        for (i in 0 until 4) sel25519(p[i], q[i], b)
    }

    private fun scalarmult(p: Array<LongArray>, q: Array<LongArray>, s: ByteArray) {
        set25519(p[0], GF0)
        set25519(p[1], GF1)
        set25519(p[2], GF1)
        set25519(p[3], GF0)
        for (i in 255 downTo 0) {
            val b = ((s[i ushr 3].toInt() and 0xff) ushr (i and 7)) and 1
            cswap(p, q, b)
            add(q, p)
            add(p, p)
            cswap(p, q, b)
        }
    }

    private fun scalarbase(p: Array<LongArray>, s: ByteArray) {
        val q = Array(4) { LongArray(16) }
        set25519(q[0], X)
        set25519(q[1], Y)
        set25519(q[2], GF1)
        M(q[3], X, Y)
        scalarmult(p, q, s)
    }

    private fun modL(r: ByteArray, x: LongArray) {
        for (i in 63 downTo 32) {
            var carry = 0L
            val jStart = i - 32
            val jEnd = i - 12
            for (j in jStart until jEnd) {
                x[j] += carry - 16L * x[i] * L[j - jStart]
                carry = (x[j] + 128L) shr 8
                x[j] -= carry shl 8
            }
            x[jEnd] += carry
            x[i] = 0L
        }
        var carry = 0L
        for (j in 0 until 32) {
            x[j] += carry - (x[31] shr 4) * L[j]
            carry = x[j] shr 8
            x[j] = x[j] and 255L
        }
        for (j in 0 until 32) x[j] -= carry * L[j]
        for (i in 0 until 32) {
            x[i + 1] += x[i] shr 8
            r[i] = (x[i] and 255L).toByte()
        }
    }

    private fun reduce(r: ByteArray, hash64: ByteArray) {
        val x = LongArray(64)
        for (i in 0 until 64) x[i] = (hash64[i].toInt() and 0xff).toLong()
        modL(r, x)
    }
}
