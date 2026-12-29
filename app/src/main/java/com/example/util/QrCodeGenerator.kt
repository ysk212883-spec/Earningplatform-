package com.example.util

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, ECC Level L, Versions 1..10).
 * Produces genuine, scannable QR matrices for UPI deep-link URIs without external dependencies.
 */
object QrCodeGenerator {

    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val eccPerBlock: Int,
        val g1Blocks: Int,
        val g1Data: Int,
        val g2Blocks: Int,
        val g2Data: Int,
        val alignments: IntArray
    ) {
        val totalDataCodewords: Int get() = g1Blocks * g1Data + g2Blocks * g2Data
        val byteCapacity: Int
            get() {
                val lenBits = if (version <= 9) 8 else 16
                return (totalDataCodewords * 8 - 4 - lenBits) / 8
            }
    }

    private val versions = listOf(
        VersionSpec(1, 21, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 25, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 29, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 33, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 37, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 41, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 45, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 49, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 53, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 57, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50)),
    )

    private val gfExp = IntArray(512)
    private val gfLog = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            gfExp[i] = x
            gfLog[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            gfExp[i] = gfExp[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return gfExp[gfLog[a] + gfLog[b]]
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        for (i in 0 until degree) {
            val next = IntArray(poly.size + 1)
            val factor = gfExp[i]
            for (j in poly.indices) {
                next[j] = next[j] xor poly[j]
                next[j + 1] = next[j + 1] xor gfMul(poly[j], factor)
            }
            poly = next
        }
        return poly
    }

    private fun rsComputeEcc(data: ByteArray, eccLen: Int): ByteArray {
        val gen = rsGeneratorPoly(eccLen)
        val remainder = IntArray(eccLen)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor remainder[0]
            System.arraycopy(remainder, 1, remainder, 0, eccLen - 1)
            remainder[eccLen - 1] = 0
            for (j in 0 until eccLen) {
                remainder[j] = remainder[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return ByteArray(eccLen) { remainder[it].toByte() }
    }

    fun encode(text: String): Array<BooleanArray> {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = versions.firstOrNull { bytes.size <= it.byteCapacity }
            ?: versions.last()
        val payload = if (bytes.size > spec.byteCapacity) bytes.copyOf(spec.byteCapacity) else bytes

        val bitBuffer = BitBuffer()
        bitBuffer.appendBits(0b0100, 4) // Byte mode
        bitBuffer.appendBits(payload.size, if (spec.version <= 9) 8 else 16)
        for (b in payload) bitBuffer.appendBits(b.toInt() and 0xFF, 8)

        val capacityBits = spec.totalDataCodewords * 8
        val terminator = minOf(4, capacityBits - bitBuffer.length)
        bitBuffer.appendBits(0, terminator)
        while (bitBuffer.length % 8 != 0) bitBuffer.appendBit(false)

        var padToggle = true
        while (bitBuffer.length < capacityBits) {
            bitBuffer.appendBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        val dataBytes = bitBuffer.toByteArray()
        val interleaved = interleaveBlocks(dataBytes, spec)

        val baseModules = Array(spec.size) { BooleanArray(spec.size) }
        val isFunction = Array(spec.size) { BooleanArray(spec.size) }

        drawFunctionPatterns(spec, baseModules, isFunction)
        drawCodewords(interleaved, baseModules, isFunction, spec.size)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestMatrix = baseModules

        for (mask in 0..7) {
            val candidate = Array(spec.size) { r -> baseModules[r].copyOf() }
            applyMask(candidate, isFunction, spec.size, mask)
            drawFormatBits(candidate, spec.size, mask)
            if (spec.version >= 7) drawVersionBits(candidate, spec.version, spec.size)
            val penalty = computePenalty(candidate, spec.size)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestMatrix = candidate
            }
        }
        return bestMatrix
    }

    private fun interleaveBlocks(data: ByteArray, spec: VersionSpec): ByteArray {
        val dataBlocks = mutableListOf<ByteArray>()
        val eccBlocks = mutableListOf<ByteArray>()
        var offset = 0

        repeat(spec.g1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.g1Data)
            offset += spec.g1Data
            dataBlocks.add(block)
            eccBlocks.add(rsComputeEcc(block, spec.eccPerBlock))
        }
        repeat(spec.g2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.g2Data)
            offset += spec.g2Data
            dataBlocks.add(block)
            eccBlocks.add(rsComputeEcc(block, spec.eccPerBlock))
        }

        val maxDataLen = maxOf(spec.g1Data, spec.g2Data)
        val out = ByteArray(spec.totalDataCodewords + (spec.g1Blocks + spec.g2Blocks) * spec.eccPerBlock)
        var outIdx = 0
        for (i in 0 until maxDataLen) {
            for (b in dataBlocks) {
                if (i < b.size) out[outIdx++] = b[i]
            }
        }
        for (i in 0 until spec.eccPerBlock) {
            for (e in eccBlocks) {
                out[outIdx++] = e[i]
            }
        }
        return out
    }

    private fun setFunc(
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>,
        x: Int,
        y: Int,
        dark: Boolean
    ) {
        if (x in modules.indices && y in modules.indices) {
            modules[y][x] = dark
            isFunc[y][x] = true
        }
    }

    private fun drawFunctionPatterns(
        spec: VersionSpec,
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>
    ) {
        val size = spec.size
        // Timing patterns
        for (i in 0 until size) {
            setFunc(modules, isFunc, 6, i, i % 2 == 0)
            setFunc(modules, isFunc, i, 6, i % 2 == 0)
        }
        // Finder patterns
        drawFinder(modules, isFunc, 3, 3, size)
        drawFinder(modules, isFunc, size - 4, 3, size)
        drawFinder(modules, isFunc, 3, size - 4, size)

        // Alignment patterns
        val align = spec.alignments
        for (i in align.indices) {
            for (j in align.indices) {
                val isCorner = (i == 0 && j == 0) ||
                    (i == 0 && j == align.lastIndex) ||
                    (i == align.lastIndex && j == 0)
                if (!isCorner) {
                    drawAlignment(modules, isFunc, align[i], align[j])
                }
            }
        }

        // Reserve format bits
        for (i in 0..8) {
            if (!isFunc[8][i]) setFunc(modules, isFunc, i, 8, false)
            if (!isFunc[i][8]) setFunc(modules, isFunc, 8, i, false)
        }
        for (i in 0..7) {
            setFunc(modules, isFunc, size - 1 - i, 8, false)
            setFunc(modules, isFunc, 8, size - 1 - i, false)
        }
        // Dark module
        setFunc(modules, isFunc, 8, size - 8, true)

        // Reserve version bits
        if (spec.version >= 7) {
            for (i in 0..5) {
                for (j in 0..2) {
                    setFunc(modules, isFunc, size - 11 + j, i, false)
                    setFunc(modules, isFunc, i, size - 11 + j, false)
                }
            }
        }
    }

    private fun drawFinder(
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>,
        cx: Int,
        cy: Int,
        size: Int
    ) {
        for (dy in -4..4) {
            for (dx in -4..4) {
                val x = cx + dx
                val y = cy + dy
                if (x in 0 until size && y in 0 until size) {
                    val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                    val dark = dist != 2 && dist != 4
                    setFunc(modules, isFunc, x, y, dark)
                }
            }
        }
    }

    private fun drawAlignment(
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>,
        cx: Int,
        cy: Int
    ) {
        for (dy in -2..2) {
            for (dx in -2..2) {
                val dist = maxOf(kotlin.math.abs(dx), kotlin.math.abs(dy))
                setFunc(modules, isFunc, cx + dx, cy + dy, dist != 1)
            }
        }
    }

    private fun drawCodewords(
        data: ByteArray,
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>,
        size: Int
    ) {
        var bitIndex = 0
        val totalBits = data.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            for (vert in 0 until size) {
                for (j in 0..1) {
                    val x = right - j
                    val upward = ((right + 1) and 2) == 0
                    val y = if (upward) size - 1 - vert else vert
                    if (!isFunc[y][x] && bitIndex < totalBits) {
                        val dark = ((data[bitIndex ushr 3].toInt() ushr (7 - (bitIndex and 7))) and 1) != 0
                        modules[y][x] = dark
                        bitIndex++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(
        modules: Array<BooleanArray>,
        isFunc: Array<BooleanArray>,
        size: Int,
        mask: Int
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (isFunc[y][x]) continue
                val invert = when (mask) {
                    0 -> (x + y) % 2 == 0
                    1 -> y % 2 == 0
                    2 -> x % 3 == 0
                    3 -> (x + y) % 3 == 0
                    4 -> (x / 3 + y / 2) % 2 == 0
                    5 -> (x * y) % 2 + (x * y) % 3 == 0
                    6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                    else -> ((x + y) % 2 + (x * y) % 3) % 2 == 0
                }
                if (invert) modules[y][x] = !modules[y][x]
            }
        }
    }

    private fun drawFormatBits(modules: Array<BooleanArray>, size: Int, mask: Int) {
        val data = (0b01 shl 3) or mask // ECC Level L = 01
        var rem = data
        repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
        val bits = ((data shl 10) or rem) xor 0x5412

        for (i in 0..5) modules[i][8] = ((bits ushr i) and 1) != 0
        modules[7][8] = ((bits ushr 6) and 1) != 0
        modules[8][8] = ((bits ushr 7) and 1) != 0
        modules[8][7] = ((bits ushr 8) and 1) != 0
        for (i in 9..14) modules[8][14 - i] = ((bits ushr i) and 1) != 0

        for (i in 0..7) modules[8][size - 1 - i] = ((bits ushr i) and 1) != 0
        for (i in 8..14) modules[size - 15 + i][8] = ((bits ushr i) and 1) != 0
        modules[size - 8][8] = true
    }

    private fun drawVersionBits(modules: Array<BooleanArray>, version: Int, size: Int) {
        var rem = version
        repeat(12) { rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25) }
        val bits = (version shl 12) or rem
        for (i in 0 until 18) {
            val dark = ((bits ushr i) and 1) != 0
            val a = size - 11 + i % 3
            val b = i / 3
            modules[b][a] = dark
            modules[a][b] = dark
        }
    }

    private fun computePenalty(modules: Array<BooleanArray>, size: Int): Int {
        var penalty = 0
        // Rule 1: runs of 5+
        for (y in 0 until size) {
            var runColor = modules[y][0]
            var runLen = 1
            for (x in 1 until size) {
                if (modules[y][x] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (x in 0 until size) {
            var runColor = modules[0][x]
            var runLen = 1
            for (y in 1 until size) {
                if (modules[y][x] == runColor) {
                    runLen++
                } else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runColor = modules[y][x]
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        // Rule 2: 2x2 blocks
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y][x]
                if (c == modules[y][x + 1] && c == modules[y + 1][x] && c == modules[y + 1][x + 1]) {
                    penalty += 3
                }
            }
        }
        // Rule 4: balance of dark modules
        var darkCount = 0
        for (row in modules) for (cell in row) if (cell) darkCount++
        val total = size * size
        val k = kotlin.math.abs(darkCount * 20 - total * 10) / total
        penalty += k * 10
        return penalty
    }

    private class BitBuffer {
        private val bytes = mutableListOf<Byte>()
        var length = 0
            private set

        fun appendBit(bit: Boolean) {
            val byteIndex = length ushr 3
            if (bytes.size <= byteIndex) bytes.add(0)
            if (bit) {
                bytes[byteIndex] = (bytes[byteIndex].toInt() or (1 shl (7 - (length and 7)))).toByte()
            }
            length++
        }

        fun appendBits(value: Int, numBits: Int) {
            for (i in numBits - 1 downTo 0) {
                appendBit(((value ushr i) and 1) != 0)
            }
        }

        fun toByteArray(): ByteArray = bytes.toByteArray()
    }
}
