package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.PhotoEncoder
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.KangenTheme
import java.util.Locale

/**
 * Tactile Polaroid-framed photo card backed by PhotoEncoder's LRU bitmap cache.
 */
@Composable
fun PolaroidPhotoCard(
    photoData: String,
    caption: String? = null,
    aspectRatio: Float = 4f / 3f,
    maxHeight: Dp = 210.dp,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val imageBitmap = remember(photoData) {
        PhotoEncoder.decodeDataUri(photoData)
    }
    if (imageBitmap == null) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (p.isDark) p.card else CrispWhite,
        border = BorderStroke(1.3.dp, p.border),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = if (caption.isNullOrBlank()) 10.dp else 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.softButter)
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = caption ?: "Foto kenangan",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (onRemove != null) {
                    Surface(
                        shape = CircleShape,
                        color = EspressoInk.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                    ) {
                        IconButton(onClick = onRemove) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus foto",
                                tint = CrispWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            if (!caption.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = p.mutedInk,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/**
 * Opens Google Maps (or any installed navigation app) with turn-by-turn directions to [lat], [lon].
 */
fun openGoogleMapsDirections(
    context: Context,
    lat: Double,
    lon: Double,
    label: String? = null
) {
    val coords = String.format(Locale.US, "%.6f,%.6f", lat, lon)
    val encodedLabel = Uri.encode(label?.takeIf { it.isNotBlank() } ?: "Tujuan")
    val navUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$coords&travelmode=driving")
    val geoUri = Uri.parse("geo:$coords?q=$coords($encodedLabel)")
    val mapsIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: Throwable) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, geoUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

/**
 * Crisp, real ISO/IEC 18004 QR Code (Version 2, ECC Level L, 25x25 modules, up to 32 bytes payload)
 * drawn natively on Compose Canvas with Reed-Solomon GF(256) error correction.
 */
@Composable
fun KangenQrCodeCard(
    payload: String,
    subtitle: String = "Pindai kode ini atau salin 6 huruf di atas.",
    qrSize: Dp = 164.dp,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val matrix = remember(payload) { QrVersion2Encoder.encode(payload) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = CrispWhite,
            border = BorderStroke(1.5.dp, p.border),
            shadowElevation = 2.dp
        ) {
            Canvas(
                modifier = Modifier
                    .padding(12.dp)
                    .size(qrSize)
                    .aspectRatio(1f)
            ) {
                val n = matrix.size
                val quiet = 2
                val total = n + quiet * 2
                val cell = size.width / total.toFloat()

                drawRect(color = Color.White, size = size)
                for (r in 0 until n) {
                    for (c in 0 until n) {
                        if (matrix[r][c]) {
                            drawRect(
                                color = EspressoInk,
                                topLeft = Offset((c + quiet) * cell, (r + quiet) * cell),
                                size = Size(cell + 0.45f, cell + 0.45f)
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = p.mutedInk
        )
    }
}

/**
 * Pure Kotlin QR Code Version 2-L (25x25, 34 data codewords + 10 EC codewords) generator.
 * Produces standard scannable QR codes for payloads up to 32 UTF-8 bytes (e.g. "KANGEN:ABC123").
 */
private object QrVersion2Encoder {
    private const val SIZE = 25
    private const val DATA_CODEWORDS = 34
    private const val EC_CODEWORDS = 10

    // GF(256) exp/log tables with primitive polynomial 0x11D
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

    private fun reedSolomon(data: IntArray, ecCount: Int): IntArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(gen.size + 1)
            val root = gfExp[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }
        val rem = IntArray(ecCount)
        for (b in data) {
            val factor = b xor rem[0]
            System.arraycopy(rem, 1, rem, 0, ecCount - 1)
            rem[ecCount - 1] = 0
            for (j in 0 until ecCount) {
                rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
            }
        }
        return rem
    }

    fun encode(text: String): Array<BooleanArray> {
        val rawBytes = text.toByteArray(Charsets.UTF_8).take(32)
        val bits = ArrayList<Int>(DATA_CODEWORDS * 8)

        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) {
                bits.add((value ushr i) and 1)
            }
        }

        // Byte mode indicator (0100) + 8-bit char count
        appendBits(0b0100, 4)
        appendBits(rawBytes.size, 8)
        for (b in rawBytes) {
            appendBits(b.toInt() and 0xFF, 8)
        }
        // Terminator (up to 4 zeros)
        val capacityBits = DATA_CODEWORDS * 8
        val term = minOf(4, capacityBits - bits.size)
        repeat(term) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val dataCodewords = IntArray(DATA_CODEWORDS)
        var cwIdx = 0
        var i = 0
        while (i < bits.size && cwIdx < DATA_CODEWORDS) {
            var v = 0
            for (b in 0 until 8) {
                v = (v shl 1) or bits[i + b]
            }
            dataCodewords[cwIdx++] = v
            i += 8
        }
        val padBytes = intArrayOf(0xEC, 0x11)
        var padIdx = 0
        while (cwIdx < DATA_CODEWORDS) {
            dataCodewords[cwIdx++] = padBytes[padIdx % 2]
            padIdx++
        }

        val ecCodewords = reedSolomon(dataCodewords, EC_CODEWORDS)
        val allBytes = IntArray(DATA_CODEWORDS + EC_CODEWORDS)
        System.arraycopy(dataCodewords, 0, allBytes, 0, DATA_CODEWORDS)
        System.arraycopy(ecCodewords, 0, allBytes, DATA_CODEWORDS, EC_CODEWORDS)

        val stream = BooleanArray(allBytes.size * 8 + 7) // 7 remainder bits for Version 2
        var bitPos = 0
        for (cw in allBytes) {
            for (b in 7 downTo 0) {
                stream[bitPos++] = ((cw ushr b) and 1) == 1
            }
        }

        val modules = Array(SIZE) { BooleanArray(SIZE) }
        val isFunction = Array(SIZE) { BooleanArray(SIZE) }

        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until SIZE && c in 0 until SIZE) {
                modules[r][c] = dark
                isFunction[r][c] = true
            }
        }

        // Finder patterns + separators
        fun drawFinder(top: Int, left: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = top + dr
                    val c = left + dc
                    if (r !in 0 until SIZE || c !in 0 until SIZE) continue
                    val inOuter = dr in 0..6 && dc in 0..6
                    val dark = inOuter && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    setFunc(r, c, dark)
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, SIZE - 7)
        drawFinder(SIZE - 7, 0)

        // Alignment pattern at (18, 18) for Version 2
        for (dr in -2..2) {
            for (dc in -2..2) {
                val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                setFunc(18 + dr, 18 + dc, dist != 1)
            }
        }

        // Timing patterns
        for (k in 8 until SIZE - 8) {
            setFunc(6, k, k % 2 == 0)
            setFunc(k, 6, k % 2 == 0)
        }

        // Dark module
        setFunc(SIZE - 8, 8, true)

        // Reserve format info bits (use Mask 0 + ECC L => format bits 0b111011111000100)
        val formatBits = 0b111011111000100
        fun applyFormatBits() {
            for (k in 0..5) setFunc(8, k, ((formatBits ushr (14 - k)) and 1) == 1)
            setFunc(8, 7, ((formatBits ushr (14 - 6)) and 1) == 1)
            setFunc(8, 8, ((formatBits ushr (14 - 7)) and 1) == 1)
            setFunc(7, 8, ((formatBits ushr (14 - 8)) and 1) == 1)
            for (k in 9..14) setFunc(14 - k, 8, ((formatBits ushr (14 - k)) and 1) == 1)

            for (k in 0..7) setFunc(8, SIZE - 1 - k, ((formatBits ushr k) and 1) == 1)
            for (k in 8..14) setFunc(SIZE - 15 + k, 8, ((formatBits ushr k) and 1) == 1)
        }
        applyFormatBits()

        // Place data bits in zig-zag columns with Mask 0: (r + c) % 2 == 0
        var idx = 0
        var col = SIZE - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until SIZE) {
                val r = if (upward) SIZE - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunction[r][c]) {
                        val bit = if (idx < stream.size) stream[idx++] else false
                        val mask = (r + c) % 2 == 0
                        modules[r][c] = bit xor mask
                    }
                }
            }
            col -= 2
            upward = !upward
        }

        return modules
    }
}
