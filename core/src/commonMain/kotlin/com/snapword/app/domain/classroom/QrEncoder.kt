package com.snapword.app.domain.classroom

import kotlin.math.abs

enum class QrEcc(val formatBits: Int) {
    LOW(1),    // 01
    MEDIUM(0)  // 00
}

class QrMatrix(
    val size: Int,
    private val modules: BooleanArray
) {
    fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

/**
 * Pure Kotlin Multiplatform ISO/IEC 18004 QR Code encoder (UTF-8 Byte mode, versions 1..40, ECC L/M).
 * Zero JVM/Android dependencies so it runs identically on Android, Desktop, and iOS.
 */
object QrEncoder {
    private const val MIN_VERSION = 1
    private const val MAX_VERSION = 40

    // Index 0 unused; indices 1..40 match QR version.
    private val EC_CODEWORDS_L = intArrayOf(
        0,
        7, 10, 15, 20, 26, 18, 20, 24, 30, 18,
        20, 24, 26, 30, 22, 24, 28, 30, 28, 28,
        28, 28, 30, 30, 26, 28, 30, 30, 30, 30,
        30, 30, 30, 30, 30, 30, 30, 30, 30, 30
    )
    private val NUM_BLOCKS_L = intArrayOf(
        0,
        1, 1, 1, 1, 1, 2, 2, 2, 2, 4,
        4, 4, 4, 4, 6, 6, 6, 6, 7, 8,
        8, 9, 9, 10, 12, 12, 12, 13, 14, 15,
        16, 17, 18, 19, 19, 20, 21, 22, 24, 25
    )

    private val EC_CODEWORDS_M = intArrayOf(
        0,
        10, 16, 26, 18, 24, 16, 18, 22, 22, 26,
        30, 22, 22, 24, 24, 28, 28, 26, 26, 26,
        26, 28, 28, 28, 28, 28, 28, 28, 28, 28,
        28, 28, 28, 28, 28, 28, 28, 28, 28, 28
    )
    private val NUM_BLOCKS_M = intArrayOf(
        0,
        1, 1, 1, 2, 2, 4, 4, 4, 5, 5,
        5, 8, 9, 9, 10, 10, 11, 13, 14, 16,
        17, 17, 18, 20, 21, 23, 25, 26, 28, 29,
        31, 33, 35, 37, 38, 40, 43, 45, 47, 49
    )

    private const val PENALTY_N1 = 3
    private const val PENALTY_N2 = 3
    private const val PENALTY_N3 = 40
    private const val PENALTY_N4 = 10

    fun encode(text: String, ecc: QrEcc = QrEcc.LOW): QrMatrix {
        val bytes = text.encodeToByteArray()
        val hasNonAscii = bytes.any { (it.toInt() and 0xFF) >= 0x80 }
        val version = chooseVersion(bytes.size, ecc, extraHeaderBits = if (hasNonAscii) 12 else 0)
        val dataBits = BitBuffer()
        if (hasNonAscii) {
            dataBits.appendBits(0b0111, 4) // ECI mode indicator
            dataBits.appendBits(26, 8)     // UTF-8 ECI assignment number
        }
        dataBits.appendBits(0b0100, 4) // Byte mode indicator
        val countBits = if (version <= 9) 8 else 16
        dataBits.appendBits(bytes.size, countBits)
        for (b in bytes) {
            dataBits.appendBits(b.toInt() and 0xFF, 8)
        }

        val dataCapacityBits = getNumDataCodewords(version, ecc) * 8
        val terminatorLen = minOf(4, dataCapacityBits - dataBits.bitLength)
        dataBits.appendBits(0, terminatorLen)
        val alignZeroes = (8 - (dataBits.bitLength % 8)) % 8
        dataBits.appendBits(0, alignZeroes)

        var padByte = 0xEC
        while (dataBits.bitLength < dataCapacityBits) {
            dataBits.appendBits(padByte, 8)
            padByte = if (padByte == 0xEC) 0x11 else 0xEC
        }

        val dataCodewords = dataBits.toByteArray()
        val allCodewords = addEccAndInterleave(dataCodewords, version, ecc)

        val builder = MatrixBuilder(version)
        builder.drawFunctionPatterns()
        builder.drawCodewords(allCodewords)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        for (mask in 0 until 8) {
            builder.applyMask(mask)
            builder.drawFormatBits(ecc, mask)
            val penalty = builder.penaltyScore()
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
            }
            builder.applyMask(mask) // XOR again to restore
        }
        builder.applyMask(bestMask)
        builder.drawFormatBits(ecc, bestMask)
        return builder.build()
    }

    private fun chooseVersion(byteLen: Int, ecc: QrEcc, extraHeaderBits: Int = 0): Int {
        for (ver in MIN_VERSION..MAX_VERSION) {
            val countBits = if (ver <= 9) 8 else 16
            val neededBits = extraHeaderBits + 4 + countBits + byteLen * 8
            val capBits = getNumDataCodewords(ver, ecc) * 8
            if (neededBits <= capBits) return ver
        }
        throw IllegalArgumentException("QR verisi çok uzun (${byteLen} bayt).")
    }

    private fun getNumRawDataModules(ver: Int): Int {
        var result = (16 * ver + 128) * ver + 64
        if (ver >= 2) {
            val numAlign = ver / 7 + 2
            result -= (25 * numAlign - 10) * numAlign - 55
            if (ver >= 7) result -= 36
        }
        return result
    }

    private fun ecCodewordsPerBlock(ver: Int, ecc: QrEcc): Int =
        if (ecc == QrEcc.LOW) EC_CODEWORDS_L[ver] else EC_CODEWORDS_M[ver]

    private fun numBlocks(ver: Int, ecc: QrEcc): Int =
        if (ecc == QrEcc.LOW) NUM_BLOCKS_L[ver] else NUM_BLOCKS_M[ver]

    private fun getNumDataCodewords(ver: Int, ecc: QrEcc): Int =
        getNumRawDataModules(ver) / 8 - ecCodewordsPerBlock(ver, ecc) * numBlocks(ver, ecc)

    private fun addEccAndInterleave(data: ByteArray, ver: Int, ecc: QrEcc): ByteArray {
        val nb = numBlocks(ver, ecc)
        val ecLen = ecCodewordsPerBlock(ver, ecc)
        val rawCodewords = getNumRawDataModules(ver) / 8
        val numShortBlocks = nb - (rawCodewords % nb)
        val shortBlockLen = rawCodewords / nb
        val shortDataLen = shortBlockLen - ecLen

        val divisor = rsComputeDivisor(ecLen)
        val blocks = Array(nb) { ByteArray(0) }
        var k = 0
        for (i in 0 until nb) {
            val dataLen = shortDataLen + if (i < numShortBlocks) 0 else 1
            val dat = data.copyOfRange(k, k + dataLen)
            k += dataLen
            val eccBytes = rsComputeRemainder(dat, divisor)
            // Store ECC right after shortDataLen (with possible 1-byte gap handled during interleaving)
            val combined = if (i < numShortBlocks) {
                ByteArray(shortBlockLen).also {
                    dat.copyInto(it, 0)
                    eccBytes.copyInto(it, shortDataLen)
                }
            } else {
                ByteArray(shortBlockLen + 1).also {
                    dat.copyInto(it, 0)
                    eccBytes.copyInto(it, shortDataLen + 1)
                }
            }
            blocks[i] = combined
        }

        val result = ByteArray(rawCodewords)
        var outIdx = 0
        for (i in 0 until shortDataLen) {
            for (b in 0 until nb) result[outIdx++] = blocks[b][i]
        }
        for (b in numShortBlocks until nb) {
            result[outIdx++] = blocks[b][shortDataLen]
        }
        for (i in 0 until ecLen) {
            for (b in 0 until nb) {
                val offset = if (b < numShortBlocks) shortDataLen + i else shortDataLen + 1 + i
                result[outIdx++] = blocks[b][offset]
            }
        }
        return result
    }

    private fun rsComputeDivisor(degree: Int): ByteArray {
        val result = ByteArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = rsMultiply(result[j].toInt() and 0xFF, root).toByte()
                if (j + 1 < degree) {
                    result[j] = (result[j].toInt() xor (result[j + 1].toInt() and 0xFF)).toByte()
                }
            }
            root = rsMultiply(root, 0x02)
        }
        return result
    }

    private fun rsComputeRemainder(data: ByteArray, divisor: ByteArray): ByteArray {
        val result = ByteArray(divisor.size)
        for (b in data) {
            val factor = (b.toInt() xor result[0].toInt()) and 0xFF
            for (i in 0 until result.size - 1) result[i] = result[i + 1]
            result[result.size - 1] = 0
            for (i in divisor.indices) {
                result[i] = (result[i].toInt() xor rsMultiply(divisor[i].toInt() and 0xFF, factor)).toByte()
            }
        }
        return result
    }

    private fun rsMultiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z
    }

    private fun alignmentPatternPositions(ver: Int): IntArray {
        if (ver == 1) return IntArray(0)
        val size = ver * 4 + 17
        val numAlign = ver / 7 + 2
        val step = if (ver == 32) {
            26
        } else {
            (ver * 4 + numAlign * 2 + 1) / (numAlign * 2 - 2) * 2
        }
        val result = IntArray(numAlign)
        result[0] = 6
        var pos = size - 7
        for (i in numAlign - 1 downTo 1) {
            result[i] = pos
            pos -= step
        }
        return result
    }

    private class BitBuffer {
        private var bits = BooleanArray(256)
        var bitLength = 0
            private set

        fun appendBits(value: Int, len: Int) {
            ensureCapacity(bitLength + len)
            for (i in len - 1 downTo 0) {
                bits[bitLength++] = ((value ushr i) and 1) != 0
            }
        }

        fun toByteArray(): ByteArray {
            val out = ByteArray((bitLength + 7) / 8)
            for (i in 0 until bitLength) {
                if (bits[i]) {
                    out[i ushr 3] = (out[i ushr 3].toInt() or (1 shl (7 - (i and 7)))).toByte()
                }
            }
            return out
        }

        private fun ensureCapacity(needed: Int) {
            if (needed <= bits.size) return
            var next = bits.size * 2
            while (next < needed) next *= 2
            bits = bits.copyOf(next)
        }
    }

    private class MatrixBuilder(private val version: Int) {
        val size = version * 4 + 17
        private val modules = BooleanArray(size * size)
        private val isFunction = BooleanArray(size * size)

        private fun idx(x: Int, y: Int): Int = y * size + x

        private fun setFunction(x: Int, y: Int, dark: Boolean) {
            val i = idx(x, y)
            modules[i] = dark
            isFunction[i] = true
        }

        fun drawFunctionPatterns() {
            // Timing patterns
            for (i in 0 until size) {
                setFunction(6, i, i % 2 == 0)
                setFunction(i, 6, i % 2 == 0)
            }
            // Finder patterns + separators
            drawFinder(3, 3)
            drawFinder(size - 4, 3)
            drawFinder(3, size - 4)
            // Alignment patterns
            val alignPos = alignmentPatternPositions(version)
            val n = alignPos.size
            for (i in 0 until n) {
                for (j in 0 until n) {
                    if ((i == 0 && j == 0) || (i == 0 && j == n - 1) || (i == n - 1 && j == 0)) continue
                    drawAlignment(alignPos[i], alignPos[j])
                }
            }
            // Reserve format info bits (drawn later)
            drawFormatBits(QrEcc.LOW, 0)
            // Version info (versions 7..40)
            drawVersionBits()
            // Dark module
            setFunction(8, size - 8, true)
        }

        private fun drawFinder(cx: Int, cy: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val xx = cx + dx
                    val yy = cy + dy
                    if (xx in 0 until size && yy in 0 until size) {
                        val dist = maxOf(abs(dx), abs(dy))
                        setFunction(xx, yy, dist != 2 && dist != 4)
                    }
                }
            }
        }

        private fun drawAlignment(cx: Int, cy: Int) {
            for (dy in -2..2) {
                for (dx in -2..2) {
                    val dist = maxOf(abs(dx), abs(dy))
                    setFunction(cx + dx, cy + dy, dist != 1)
                }
            }
        }

        fun drawFormatBits(ecc: QrEcc, mask: Int) {
            val data = (ecc.formatBits shl 3) or mask
            var rem = data
            for (i in 0 until 10) rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
            val bits = ((data shl 10) or rem) xor 0x5412

            for (i in 0..5) setFunction(8, i, bitAt(bits, i))
            setFunction(8, 7, bitAt(bits, 6))
            setFunction(8, 8, bitAt(bits, 7))
            setFunction(7, 8, bitAt(bits, 8))
            for (i in 9 until 15) setFunction(14 - i, 8, bitAt(bits, i))

            for (i in 0 until 8) setFunction(size - 1 - i, 8, bitAt(bits, i))
            for (i in 8 until 15) setFunction(8, size - 15 + i, bitAt(bits, i))
            setFunction(8, size - 8, true)
        }

        private fun drawVersionBits() {
            if (version < 7) return
            var rem = version
            for (i in 0 until 12) rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
            val bits = (version shl 12) or rem
            for (i in 0 until 18) {
                val color = bitAt(bits, i)
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunction(a, b, color)
                setFunction(b, a, color)
            }
        }

        fun drawCodewords(data: ByteArray) {
            var bitIdx = 0
            val totalBits = data.size * 8
            var right = size - 1
            while (right >= 1) {
                if (right == 6) right = 5
                for (vert in 0 until size) {
                    val y = if (((right + 1) and 2) == 0) size - 1 - vert else vert
                    for (j in 0..1) {
                        val x = right - j
                        val i = idx(x, y)
                        if (!isFunction[i] && bitIdx < totalBits) {
                            modules[i] = ((data[bitIdx ushr 3].toInt() ushr (7 - (bitIdx and 7))) and 1) != 0
                            bitIdx++
                        }
                    }
                }
                right -= 2
            }
        }

        fun applyMask(mask: Int) {
            for (y in 0 until size) {
                for (x in 0 until size) {
                    val i = idx(x, y)
                    if (isFunction[i]) continue
                    val invert = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (x / 3 + y / 2) % 2 == 0
                        5 -> (x * y) % 2 + (x * y) % 3 == 0
                        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                        7 -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                        else -> false
                    }
                    if (invert) modules[i] = !modules[i]
                }
            }
        }

        fun penaltyScore(): Int {
            var result = 0
            // Rows: N1 + N3
            for (y in 0 until size) {
                var runColor = false
                var runX = 0
                val runHistory = IntArray(7)
                for (x in 0 until size) {
                    val c = modules[idx(x, y)]
                    if (c == runColor) {
                        runX++
                        if (runX == 5) result += PENALTY_N1
                        else if (runX > 5) result++
                    } else {
                        finderPenaltyAddHistory(runX, runHistory)
                        if (!runColor) result += finderPenaltyCountPatterns(runHistory) * PENALTY_N3
                        runColor = c
                        runX = 1
                    }
                }
                result += finderPenaltyTerminateAndCount(runColor, runX, runHistory) * PENALTY_N3
            }
            // Columns: N1 + N3
            for (x in 0 until size) {
                var runColor = false
                var runY = 0
                val runHistory = IntArray(7)
                for (y in 0 until size) {
                    val c = modules[idx(x, y)]
                    if (c == runColor) {
                        runY++
                        if (runY == 5) result += PENALTY_N1
                        else if (runY > 5) result++
                    } else {
                        finderPenaltyAddHistory(runY, runHistory)
                        if (!runColor) result += finderPenaltyCountPatterns(runHistory) * PENALTY_N3
                        runColor = c
                        runY = 1
                    }
                }
                result += finderPenaltyTerminateAndCount(runColor, runY, runHistory) * PENALTY_N3
            }
            // 2x2 blocks: N2
            for (y in 0 until size - 1) {
                for (x in 0 until size - 1) {
                    val c = modules[idx(x, y)]
                    if (c == modules[idx(x + 1, y)] && c == modules[idx(x, y + 1)] && c == modules[idx(x + 1, y + 1)]) {
                        result += PENALTY_N2
                    }
                }
            }
            // Dark balance: N4
            var dark = 0
            for (m in modules) if (m) dark++
            val total = size * size
            val k = (abs(dark * 20 - total * 10) + total - 1) / total - 1
            if (k > 0) result += k * PENALTY_N4
            return result
        }

        private fun finderPenaltyAddHistory(currentRunLength: Int, hist: IntArray) {
            var len = currentRunLength
            if (hist[0] == 0) len += size
            for (i in hist.size - 1 downTo 1) hist[i] = hist[i - 1]
            hist[0] = len
        }

        private fun finderPenaltyTerminateAndCount(currentRunColor: Boolean, currentRunLength: Int, hist: IntArray): Int {
            var len = currentRunLength
            if (currentRunColor) {
                finderPenaltyAddHistory(len, hist)
                len = 0
            }
            len += size
            finderPenaltyAddHistory(len, hist)
            return finderPenaltyCountPatterns(hist)
        }

        private fun finderPenaltyCountPatterns(hist: IntArray): Int {
            val n = hist[1]
            if (n <= 0 || hist[2] != n || hist[3] != n * 3 || hist[4] != n || hist[5] != n) return 0
            val a = if (hist[0] >= n * 4 && hist[6] >= n) 1 else 0
            val b = if (hist[6] >= n * 4 && hist[0] >= n) 1 else 0
            return a + b
        }

        private fun bitAt(x: Int, i: Int): Boolean = ((x ushr i) and 1) != 0

        fun build(): QrMatrix = QrMatrix(size, modules.copyOf())
    }
}
