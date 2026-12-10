package com.jabulile.zaka.core

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer

/** What a camera frame turned out to contain. */
data class Scanned(
    val number: String,
    /** Null when the code is a kind Zaka does not store. */
    val symbology: BarcodeSymbology?,
    /** What the scanner saw, such as "Code 39", even when Zaka redraws it as another kind. */
    val formatName: String? = null,
)

/** What the scanner is told to look for: the switch above the viewfinder. */
enum class ScanKind {
    /** Striped codes only: EAN, UPC, Code 128 and the rest. */
    BARCODE,

    /** Square codes only. */
    QR,

    /** Anything Zaka can read. */
    ANY,
}

/**
 * Reads a barcode out of one camera frame.
 *
 * The frame arrives as a plane of luminance bytes — one per pixel, which is
 * exactly what the Y plane of a camera's YUV output already is, so nothing has
 * to be converted or copied into a bitmap to scan it.
 *
 * Pure: no Android, no camera, no lifecycle. The scanner screen's only job is
 * to hand frames to this and show what comes back, which is what lets the
 * decoding be tested by encoding a code and reading it straight back.
 */
object BarcodeReader {
    private val SQUARE = listOf(BarcodeFormat.QR_CODE)

    private val FORMATS = listOf(
        BarcodeFormat.EAN_13,
        BarcodeFormat.CODE_128,
        BarcodeFormat.QR_CODE,
        // Read, but not stored as such: these still give a number worth
        // putting in the field, and Code 128 can then draw it at the till.
        // Store cards in the wild use all of them; Code 39 and ITF especially.
        BarcodeFormat.EAN_8,
        BarcodeFormat.UPC_A,
        BarcodeFormat.UPC_E,
        BarcodeFormat.CODE_39,
        BarcodeFormat.CODE_93,
        BarcodeFormat.ITF,
        BarcodeFormat.CODABAR,
    )

    private val STRIPED = FORMATS - SQUARE.toSet()

    private fun formatsFor(kind: ScanKind) = when (kind) {
        ScanKind.BARCODE -> STRIPED
        ScanKind.QR -> SQUARE
        ScanKind.ANY -> FORMATS
    }

    /**
     * Null when the frame holds no readable code, which is most frames — this
     * is called on every one the camera produces.
     *
     * [rowStride] is the number of bytes per row the camera actually used,
     * which is often wider than [width] because of alignment padding. Passing
     * the padding in as image data turns a perfectly good barcode into noise.
     */
    fun read(
        luminance: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int = width,
        kind: ScanKind = ScanKind.ANY,
    ): Scanned? {
        if (width <= 0 || height <= 0) return null
        if (luminance.size < rowStride * height) return null

        val source = PlanarYUVLuminanceSource(
            luminance,
            rowStride,
            height,
            0,
            0,
            width,
            height,
            false,
        )

        // The hints go in the decode call itself: MultiFormatReader's
        // one-argument decode() clears any hints set beforehand, which
        // silently dropped both the format list and TRY_HARDER.
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to formatsFor(kind),
            DecodeHintType.TRY_HARDER to true,
        )

        return try {
            val result = MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source)), hints)
            val text = result.text?.takeIf { it.isNotBlank() } ?: return null
            Scanned(
                number = text,
                symbology = symbologyOf(result.barcodeFormat),
                formatName = formatName(result.barcodeFormat),
            )
        } catch (notFound: Exception) {
            // ZXing signals "no code in this frame" by throwing, and that is
            // the ordinary case here rather than an error worth reporting.
            null
        }
    }

    /**
     * The same read, tried both ways round.
     *
     * A camera's rows run along the sensor's long axis, so a barcode held
     * horizontally in front of a portrait phone arrives sideways. ZXing cannot
     * rotate this kind of source itself, so a frame that fails is rotated a
     * quarter turn and tried again. Without this the scanner simply never
     * reads anything, which is the single most common way a barcode scanner
     * is broken.
     */
    fun readAnyOrientation(
        luminance: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int = width,
        kind: ScanKind = ScanKind.ANY,
    ): Scanned? {
        read(luminance, width, height, rowStride, kind)?.let { return it }

        val turned = rotateQuarterTurn(luminance, width, height, rowStride) ?: return null
        return read(turned, height, width, height, kind)
    }

    /**
     * Reads a code out of a photo, given as packed ARGB pixels (what
     * Android's Bitmap.getPixels gives). Each pixel becomes one luminance
     * byte, the same plane a camera frame provides, so the photo gets the
     * same reader and the same quarter-turn retry.
     */
    fun readPixels(
        argb: IntArray,
        width: Int,
        height: Int,
        kind: ScanKind = ScanKind.ANY,
    ): Scanned? {
        if (width <= 0 || height <= 0 || argb.size < width * height) return null
        val luminance = ByteArray(width * height) { i ->
            val p = argb[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            // Rec. 601 weights, in integers: (77r + 150g + 29b) / 256.
            ((77 * r + 150 * g + 29 * b) shr 8).toByte()
        }
        return readAnyOrientation(luminance, width, height, width, kind)
    }

    /** Clockwise, into a tightly packed plane of [height] x [width]. */
    private fun rotateQuarterTurn(
        luminance: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
    ): ByteArray? {
        if (luminance.size < rowStride * height) return null
        val turned = ByteArray(width * height)
        for (y in 0 until height) {
            val row = y * rowStride
            val column = height - 1 - y
            for (x in 0 until width) {
                turned[x * height + column] = luminance[row + x]
            }
        }
        return turned
    }

    /** A friendly name for what was read, for the confirm step. */
    fun formatName(format: BarcodeFormat?): String? = when (format) {
        BarcodeFormat.EAN_13 -> "EAN-13"
        BarcodeFormat.EAN_8 -> "EAN-8"
        BarcodeFormat.UPC_A -> "UPC-A"
        BarcodeFormat.UPC_E -> "UPC-E"
        BarcodeFormat.CODE_128 -> "Code 128"
        BarcodeFormat.CODE_39 -> "Code 39"
        BarcodeFormat.CODE_93 -> "Code 93"
        BarcodeFormat.ITF -> "ITF"
        BarcodeFormat.CODABAR -> "Codabar"
        BarcodeFormat.QR_CODE -> "QR"
        else -> null
    }

    private fun symbologyOf(format: BarcodeFormat?): BarcodeSymbology? = when (format) {
        BarcodeFormat.EAN_13 -> BarcodeSymbology.EAN13
        BarcodeFormat.CODE_128 -> BarcodeSymbology.CODE128
        BarcodeFormat.QR_CODE -> BarcodeSymbology.QR
        else -> null
    }
}
