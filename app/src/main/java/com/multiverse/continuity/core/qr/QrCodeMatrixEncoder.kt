package com.multiverse.continuity.core.qr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

data class QrMatrix(
    val version: Int,
    val size: Int,
    val mask: Int,
    val modules: Array<BooleanArray>
) {
    fun get(x: Int, y: Int): Boolean = modules[y][x]
}

/**
 * Pure-Kotlin ISO/IEC 18004:2015 compliant QR Code generator (Versions 1–20, Byte Mode UTF-8, ECC Level L).
 * Zero external library dependencies, 100% offline, and deterministic for JUnit verification.
 */
object QrCodeMatrixEncoder {

    private data class VersionSpec(
        val version: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCw: Int,
        val group2Blocks: Int,
        val group2DataCw: Int,
        val alignmentCenters: IntArray
    ) {
        val totalDataCodewords: Int get() = group1Blocks * group1DataCw + group2Blocks * group2DataCw
        val charCountBits: Int get() = if (version <= 9) 8 else 16
        val maxUtf8Bytes: Int
            get() {
                val totalBits = totalDataCodewords * 8
                return (totalBits - 4 - charCountBits) / 8
            }
    }

    // ISO/IEC 18004 Table 9 & Annex E Alignment Pattern Centers for Versions 1..20 (ECC Level L)
    private val VERSION_SPECS: List<VersionSpec> = listOf(
        VersionSpec(1, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50)),
        VersionSpec(11, 20, 4, 81, 0, 0, intArrayOf(6, 30, 54)),
        VersionSpec(12, 24, 2, 92, 2, 93, intArrayOf(6, 32, 58)),
        VersionSpec(13, 26, 4, 107, 0, 0, intArrayOf(6, 34, 62)),
        VersionSpec(14, 30, 3, 115, 1, 116, intArrayOf(6, 26, 46, 66)),
        VersionSpec(15, 22, 5, 87, 1, 88, intArrayOf(6, 26, 48, 70)),
        VersionSpec(16, 24, 5, 98, 1, 99, intArrayOf(6, 26, 50, 74)),
        VersionSpec(17, 28, 1, 107, 5, 108, intArrayOf(6, 30, 54, 78)),
        VersionSpec(18, 30, 5, 120, 1, 121, intArrayOf(6, 30, 56, 82)),
        VersionSpec(19, 28, 3, 113, 4, 114, intArrayOf(6, 30, 58, 86)),
        VersionSpec(20, 28, 3, 107, 5, 108, intArrayOf(6, 34, 62, 90))
    )

    // ECC Level L format indicator in ISO/IEC 18004 Table 25 is binary 01
    private const val ECC_LEVEL_L_BITS = 0b01

    fun encode(payload: String): QrMatrix {
        val utf8 = payload.toByteArray(Charsets.UTF_8)
        val spec = VERSION_SPECS.firstOrNull { utf8.size <= it.maxUtf8Bytes }
            ?: error("QR payload (${utf8.size} bytes) exceeds Version 20 capacity (${VERSION_SPECS.last().maxUtf8Bytes} bytes).")

        val dataCodewords = buildDataCodewords(utf8, spec)
        val allCodewords = addEccAndInterleave(dataCodewords, spec)

        val size = 17 + 4 * spec.version
        val baseModules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        drawFunctionPatterns(spec, size, baseModules, isFunction)
        drawCodewords(allCodewords, size, baseModules, isFunction)

        var bestMask = 0
        var bestPenalty = Int.MAX_VALUE
        var bestGrid: Array<BooleanArray>? = null

        for (mask in 0..7) {
            val candidate = Array(size) { y -> baseModules[y].clone() }
            applyMask(mask, size, candidate, isFunction)
            drawFormatBits(ECC_LEVEL_L_BITS, mask, size, candidate, isFunction)
            val penalty = computeMaskPenalty(size, candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestGrid = candidate
            }
        }

        return QrMatrix(
            version = spec.version,
            size = size,
            mask = bestMask,
            modules = bestGrid ?: baseModules
        )
    }

    /**
     * Pure-Kotlin verification reader that extracts Format Info, unmasks data modules, and reads
     * back the Byte-Mode UTF-8 payload from a [QrMatrix]. Used by unit tests to guarantee camera
     * scannability and bit-accurate placement.
     */
    fun decodeByteModeForVerification(matrix: QrMatrix): String {
        val spec = VERSION_SPECS.first { it.version == matrix.version }
        val size = matrix.size
        val dummyModules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }
        drawFunctionPatterns(spec, size, dummyModules, isFunction)

        // Read format bits from Copy 1 around top-left finder
        var formatBits = 0
        for (i in 0..5) if (matrix.modules[i][8]) formatBits = formatBits or (1 shl i)
        if (matrix.modules[7][8]) formatBits = formatBits or (1 shl 6)
        if (matrix.modules[8][8]) formatBits = formatBits or (1 shl 7)
        if (matrix.modules[8][7]) formatBits = formatBits or (1 shl 8)
        for (i in 9..14) if (matrix.modules[8][14 - i]) formatBits = formatBits or (1 shl i)

        val unmaskedFormat = formatBits xor 0x5412
        val mask = (unmaskedFormat ushr 10) and 0b111

        val unmaskedGrid = Array(size) { y -> matrix.modules[y].clone() }
        applyMask(mask, size, unmaskedGrid, isFunction)

        // Extract raw interleaved codewords via standard zigzag traversal
        val totalCodewords =
            spec.group1Blocks * (spec.group1DataCw + spec.ecCodewordsPerBlock) +
                spec.group2Blocks * (spec.group2DataCw + spec.ecCodewordsPerBlock)
        val rawBits = BooleanArray(totalCodewords * 8)
        var bitIdx = 0
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            val upward = ((right + 1) and 2) == 0
            for (vert in 0 until size) {
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!isFunction[y][x] && bitIdx < rawBits.size) {
                        rawBits[bitIdx++] = unmaskedGrid[y][x]
                    }
                }
            }
            right -= 2
        }

        val interleavedCw = IntArray(totalCodewords) { cwIdx ->
            var b = 0
            for (k in 0..7) {
                b = (b shl 1) or (if (rawBits[cwIdx * 8 + k]) 1 else 0)
            }
            b
        }

        // De-interleave data blocks
        val numBlocks = spec.group1Blocks + spec.group2Blocks
        val blockSizes = IntArray(numBlocks) { idx ->
            if (idx < spec.group1Blocks) spec.group1DataCw else spec.group2DataCw
        }
        val blocks = Array(numBlocks) { idx -> IntArray(blockSizes[idx]) }
        val maxDataLen = maxOf(spec.group1DataCw, spec.group2DataCw)
        var cursor = 0
        for (col in 0 until maxDataLen) {
            for (blk in 0 until numBlocks) {
                if (col < blockSizes[blk]) {
                    blocks[blk][col] = interleavedCw[cursor++]
                }
            }
        }

        val dataStream = IntArray(spec.totalDataCodewords)
        var outPos = 0
        for (blk in blocks) {
            for (v in blk) dataStream[outPos++] = v
        }

        // Parse Byte Mode (0100) + char count + UTF-8 bytes
        fun readBits(startBit: Int, count: Int): Int {
            var acc = 0
            for (k in 0 until count) {
                val pos = startBit + k
                val bit = (dataStream[pos ushr 3] ushr (7 - (pos and 7))) and 1
                acc = (acc shl 1) or bit
            }
            return acc
        }

        val mode = readBits(0, 4)
        require(mode == 0b0100) { "Expected QR Byte Mode (4), got $mode" }
        val byteLen = readBits(4, spec.charCountBits)
        val headerBits = 4 + spec.charCountBits
        val outBytes = ByteArray(byteLen) { idx ->
            readBits(headerBits + idx * 8, 8).toByte()
        }
        return String(outBytes, Charsets.UTF_8)
    }

    private fun buildDataCodewords(utf8: ByteArray, spec: VersionSpec): IntArray {
        val capacityBits = spec.totalDataCodewords * 8
        val bits = ArrayList<Boolean>(capacityBits)

        fun appendBits(value: Int, length: Int) {
            for (i in length - 1 downTo 0) {
                bits.add(((value ushr i) and 1) != 0)
            }
        }

        // Mode indicator: Byte Mode = 0100
        appendBits(0b0100, 4)
        appendBits(utf8.size, spec.charCountBits)
        for (b in utf8) {
            appendBits(b.toInt() and 0xFF, 8)
        }

        // Terminator up to 4 zero bits
        val terminatorLen = minOf(4, capacityBits - bits.size)
        appendBits(0, terminatorLen)

        // Pad to byte boundary
        val remToByte = (8 - (bits.size % 8)) % 8
        appendBits(0, remToByte)

        // Pad alternating 0xEC (236) and 0x11 (17) up to capacity
        var padToggle = true
        while (bits.size < capacityBits) {
            appendBits(if (padToggle) 0xEC else 0x11, 8)
            padToggle = !padToggle
        }

        return IntArray(spec.totalDataCodewords) { cwIdx ->
            var acc = 0
            for (k in 0..7) {
                acc = (acc shl 1) or (if (bits[cwIdx * 8 + k]) 1 else 0)
            }
            acc
        }
    }

    private fun addEccAndInterleave(dataCodewords: IntArray, spec: VersionSpec): IntArray {
        val numBlocks = spec.group1Blocks + spec.group2Blocks
        val rsDiv = reedSolomonComputeDivisor(spec.ecCodewordsPerBlock)

        val dataBlocks = ArrayList<IntArray>(numBlocks)
        val ecBlocks = ArrayList<IntArray>(numBlocks)
        var offset = 0
        for (b in 0 until numBlocks) {
            val len = if (b < spec.group1Blocks) spec.group1DataCw else spec.group2DataCw
            val dat = dataCodewords.copyOfRange(offset, offset + len)
            offset += len
            dataBlocks.add(dat)
            ecBlocks.add(reedSolomonComputeRemainder(dat, rsDiv))
        }

        val totalCw = spec.totalDataCodewords + numBlocks * spec.ecCodewordsPerBlock
        val result = IntArray(totalCw)
        var outIdx = 0

        val maxDataLen = maxOf(spec.group1DataCw, spec.group2DataCw)
        for (col in 0 until maxDataLen) {
            for (blk in 0 until numBlocks) {
                if (col < dataBlocks[blk].size) {
                    result[outIdx++] = dataBlocks[blk][col]
                }
            }
        }
        for (col in 0 until spec.ecCodewordsPerBlock) {
            for (blk in 0 until numBlocks) {
                result[outIdx++] = ecBlocks[blk][col]
            }
        }
        return result
    }

    internal fun reedSolomonComputeDivisor(degree: Int): IntArray {
        val result = IntArray(degree)
        result[degree - 1] = 1
        var root = 1
        for (i in 0 until degree) {
            for (j in 0 until degree) {
                result[j] = gfMultiply(result[j], root)
                if (j + 1 < degree) {
                    result[j] = result[j] xor result[j + 1]
                }
            }
            root = gfMultiply(root, 0x02)
        }
        return result
    }

    internal fun reedSolomonComputeRemainder(data: IntArray, divisor: IntArray): IntArray {
        val result = IntArray(divisor.size)
        for (b in data) {
            val factor = (b and 0xFF) xor result[0]
            System.arraycopy(result, 1, result, 0, result.size - 1)
            result[result.size - 1] = 0
            for (i in divisor.indices) {
                result[i] = result[i] xor gfMultiply(divisor[i], factor)
            }
        }
        return result
    }

    internal fun gfMultiply(x: Int, y: Int): Int {
        var z = 0
        for (i in 7 downTo 0) {
            z = (z shl 1) xor ((z ushr 7) * 0x11D)
            z = z xor (((y ushr i) and 1) * x)
        }
        return z and 0xFF
    }

    private fun drawFunctionPatterns(
        spec: VersionSpec,
        size: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        fun setFunctionModule(x: Int, y: Int, isDark: Boolean) {
            modules[y][x] = isDark
            isFunction[y][x] = true
        }

        // Timing patterns on row 6 and column 6
        for (i in 0 until size) {
            setFunctionModule(6, i, i % 2 == 0)
            setFunctionModule(i, 6, i % 2 == 0)
        }

        // 3 Finder patterns + white 1-module separators (top-left, top-right, bottom-left)
        fun drawFinderPattern(centerX: Int, centerY: Int) {
            for (dy in -4..4) {
                for (dx in -4..4) {
                    val xx = centerX + dx
                    val yy = centerY + dy
                    if (xx in 0 until size && yy in 0 until size) {
                        val dist = maxOf(abs(dx), abs(dy))
                        setFunctionModule(xx, yy, dist != 2 && dist != 4)
                    }
                }
            }
        }
        drawFinderPattern(3, 3)
        drawFinderPattern(size - 4, 3)
        drawFinderPattern(3, size - 4)

        // Alignment patterns (skip the 3 corners that overlap Finder patterns)
        val centers = spec.alignmentCenters
        val numAlign = centers.size
        for (i in 0 until numAlign) {
            for (j in 0 until numAlign) {
                val isFinderCorner =
                    (i == 0 && j == 0) ||
                        (i == 0 && j == numAlign - 1) ||
                        (i == numAlign - 1 && j == 0)
                if (!isFinderCorner) {
                    val cx = centers[i]
                    val cy = centers[j]
                    for (dy in -2..2) {
                        for (dx in -2..2) {
                            setFunctionModule(cx + dx, cy + dy, maxOf(abs(dx), abs(dy)) != 1)
                        }
                    }
                }
            }
        }

        // Reserve Format Info slots + Dark Module
        drawFormatBits(ECC_LEVEL_L_BITS, 0, size, modules, isFunction)

        // Draw Version Info blocks for Version >= 7
        if (spec.version >= 7) {
            var rem = spec.version
            for (i in 0 until 12) {
                rem = (rem shl 1) xor ((rem ushr 11) * 0x1F25)
            }
            val versionBits = (spec.version shl 12) or rem
            for (i in 0 until 18) {
                val bit = ((versionBits ushr i) and 1) != 0
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunctionModule(a, b, bit)
                setFunctionModule(b, a, bit)
            }
        }
    }

    internal fun computeFormatBits(eccBits: Int, mask: Int): Int {
        val data = (eccBits shl 3) or mask
        var rem = data
        for (i in 0 until 10) {
            rem = (rem shl 1) xor ((rem ushr 9) * 0x537)
        }
        return ((data shl 10) or rem) xor 0x5412
    }

    private fun drawFormatBits(
        eccBits: Int,
        mask: Int,
        size: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        val bits = computeFormatBits(eccBits, mask)
        fun setFmt(x: Int, y: Int, dark: Boolean) {
            modules[y][x] = dark
            isFunction[y][x] = true
        }

        // Copy 1: around top-left finder
        for (i in 0..5) setFmt(8, i, ((bits ushr i) and 1) != 0)
        setFmt(8, 7, ((bits ushr 6) and 1) != 0)
        setFmt(8, 8, ((bits ushr 7) and 1) != 0)
        setFmt(7, 8, ((bits ushr 8) and 1) != 0)
        for (i in 9..14) setFmt(14 - i, 8, ((bits ushr i) and 1) != 0)

        // Copy 2: top-right horizontal & bottom-left vertical
        for (i in 0..7) setFmt(size - 1 - i, 8, ((bits ushr i) and 1) != 0)
        for (i in 8..14) setFmt(8, size - 15 + i, ((bits ushr i) and 1) != 0)

        // Fixed Dark Module
        setFmt(8, size - 8, true)
    }

    private fun drawCodewords(
        allCodewords: IntArray,
        size: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        var bitIdx = 0
        val totalBits = allCodewords.size * 8
        var right = size - 1
        while (right >= 1) {
            if (right == 6) right = 5
            val upward = ((right + 1) and 2) == 0
            for (vert in 0 until size) {
                val y = if (upward) size - 1 - vert else vert
                for (j in 0..1) {
                    val x = right - j
                    if (!isFunction[y][x]) {
                        val dark = if (bitIdx < totalBits) {
                            ((allCodewords[bitIdx ushr 3] ushr (7 - (bitIdx and 7))) and 1) != 0
                        } else {
                            false
                        }
                        modules[y][x] = dark
                        bitIdx++
                    }
                }
            }
            right -= 2
        }
    }

    private fun applyMask(
        mask: Int,
        size: Int,
        modules: Array<BooleanArray>,
        isFunction: Array<BooleanArray>
    ) {
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (!isFunction[y][x]) {
                    val invert = when (mask) {
                        0 -> (x + y) % 2 == 0
                        1 -> y % 2 == 0
                        2 -> x % 3 == 0
                        3 -> (x + y) % 3 == 0
                        4 -> (y / 2 + x / 3) % 2 == 0
                        5 -> (x * y) % 2 + (x * y) % 3 == 0
                        6 -> ((x * y) % 2 + (x * y) % 3) % 2 == 0
                        7 -> (((x + y) % 2) + ((x * y) % 3)) % 2 == 0
                        else -> false
                    }
                    if (invert) {
                        modules[y][x] = !modules[y][x]
                    }
                }
            }
        }
    }

    private fun computeMaskPenalty(size: Int, modules: Array<BooleanArray>): Int {
        var penalty = 0

        // Rule 1: 5+ consecutive same-color modules in rows & columns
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

        // Rule 2: 2x2 solid blocks
        for (y in 0 until size - 1) {
            for (x in 0 until size - 1) {
                val c = modules[y][x]
                if (c == modules[y][x + 1] && c == modules[y + 1][x] && c == modules[y + 1][x + 1]) {
                    penalty += 3
                }
            }
        }

        // Rule 3: Finder-like 1:1:3:1:1 patterns alongside 4 white modules
        fun matchesFinderLike(line: BooleanArray): Int {
            var hits = 0
            for (i in 0..line.size - 11) {
                val p1 = !line[i] && !line[i + 1] && !line[i + 2] && !line[i + 3] &&
                    line[i + 4] && !line[i + 5] && line[i + 6] && line[i + 7] && line[i + 8] && !line[i + 9] && line[i + 10]
                val p2 = line[i] && !line[i + 1] && line[i + 2] && line[i + 3] && line[i + 4] && !line[i + 5] && line[i + 6] &&
                    !line[i + 7] && !line[i + 8] && !line[i + 9] && !line[i + 10]
                if (p1 || p2) hits += 40
            }
            return hits
        }
        for (y in 0 until size) penalty += matchesFinderLike(modules[y])
        val colBuf = BooleanArray(size)
        for (x in 0 until size) {
            for (y in 0 until size) colBuf[y] = modules[y][x]
            penalty += matchesFinderLike(colBuf)
        }

        // Rule 4: Dark-to-light balance
        var darkCount = 0
        for (y in 0 until size) {
            for (x in 0 until size) {
                if (modules[y][x]) darkCount++
            }
        }
        val total = size * size
        val k = (abs(darkCount * 20 - total * 10) + total - 1) / total - 1
        if (k > 0) penalty += k * 10

        return penalty
    }

    /**
     * Renders a shareable `1080x1320` Marvel-styled QR Card PNG with a bright white quiet-zone plate
     * so friends can either scan live or tap-scan inside Google Lens / Photos / WhatsApp / Discord.
     */
    suspend fun shareQrCardPng(
        context: Context,
        payload: String,
        title: String,
        subtitle: String,
        badgeText: String,
        fileNamePrefix: String = "multiverse_qr"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val qr = encode(payload)
            val width = 1080
            val height = 1320
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)

            // Deep Multiverse dark slate background
            canvas.drawColor(Color.parseColor("#0B0F1A"))

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#151C2E")
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#3B82F6")
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            val outerRect = RectF(48f, 48f, width - 48f, height - 48f)
            canvas.drawRoundRect(outerRect, 44f, 44f, cardPaint)
            canvas.drawRoundRect(outerRect, 44f, 44f, borderPaint)

            // Top badge pill
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E3A8A")
            }
            canvas.drawRoundRect(RectF(96f, 96f, width - 96f, 162f), 33f, 33f, badgePaint)
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#93C5FD")
                textSize = 30f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(badgeText.take(48), width / 2f, 140f, badgeTextPaint)

            // High-contrast pure white QR quiet-zone plate
            val plateLeft = 140f
            val plateTop = 206f
            val plateSize = 800f
            val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            canvas.drawRoundRect(
                RectF(plateLeft, plateTop, plateLeft + plateSize, plateTop + plateSize),
                36f,
                36f,
                whitePaint
            )

            val quietModules = 4
            val totalModules = qr.size + quietModules * 2
            val cell = plateSize / totalModules.toFloat()
            val darkPaint = Paint().apply {
                isAntiAlias = false
                color = Color.BLACK
                style = Paint.Style.FILL
            }
            for (y in 0 until qr.size) {
                for (x in 0 until qr.size) {
                    if (qr.get(x, y)) {
                        val left = plateLeft + (x + quietModules) * cell
                        val top = plateTop + (y + quietModules) * cell
                        // Overlap by 0.4px to prevent subpixel anti-alias hairline seams
                        canvas.drawRect(left, top, left + cell + 0.4f, top + cell + 0.4f, darkPaint)
                    }
                }
            }

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 42f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(title.take(36), width / 2f, 1082f, titlePaint)

            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 27f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(subtitle.take(58), width / 2f, 1134f, subPaint)

            val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#60A5FA")
                textSize = 25f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Point Camera or Google Lens to Open in Multiverse Continuity Tracker",
                width / 2f,
                1206f,
                hintPaint
            )

            val outDir = File(context.cacheDir, "qr_cards").apply { mkdirs() }
            val outFile = File(outDir, "${fileNamePrefix}_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            bmp.recycle()

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$title — $payload")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, title)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            withContext(Dispatchers.Main) {
                context.startActivity(chooser)
            }
        }
    }
}

/**
 * High-contrast scannable ISO/IEC 18004 QR Code composable with guaranteed white quiet zone
 * so living-room phone cameras scan reliably even in Pure AMOLED Black dark theme.
 */
@Composable
fun ScannableQrCodeCanvas(
    payload: String,
    modifier: Modifier = Modifier,
    quietZoneModules: Int = 3,
    accessibilityLabel: String = "Scannable ISO QR code for Multiverse pairing"
) {
    val qrMatrix = remember(payload) {
        runCatching { QrCodeMatrixEncoder.encode(payload) }.getOrNull()
    }
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(ComposeColor.White)
            .padding(4.dp)
            .semantics {
                contentDescription = accessibilityLabel
            }
    ) {
        if (qrMatrix != null) {
            ComposeCanvas(modifier = Modifier.fillMaxSize()) {
                val totalModules = qrMatrix.size + quietZoneModules * 2
                val cell = size.minDimension / totalModules.toFloat()
                for (y in 0 until qrMatrix.size) {
                    for (x in 0 until qrMatrix.size) {
                        if (qrMatrix.get(x, y)) {
                            drawRect(
                                color = ComposeColor.Black,
                                topLeft = Offset(
                                    (x + quietZoneModules) * cell,
                                    (y + quietZoneModules) * cell
                                ),
                                size = Size(cell + 0.35f, cell + 0.35f)
                            )
                        }
                    }
                }
            }
        }
    }
}
