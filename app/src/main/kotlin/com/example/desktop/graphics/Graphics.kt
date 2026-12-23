package com.example.desktop.graphics

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import java.awt.BasicStroke
import java.awt.Font as AwtFont
import java.awt.Graphics2D
import java.awt.GraphicsEnvironment
import java.awt.Paint as AwtPaint
import java.awt.Color as AwtColor
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.OutputStream
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Minimal Java2D-backed compatibility layer for the android.graphics APIs used by the
 * export/share-card renderers. This keeps the existing Agenda+ export drawing code intact
 * while running natively on the JVM.
 */

object DesktopFonts {
    private var registered = false

    @Synchronized
    fun registerBundledFonts() {
        if (registered) return
        registered = true
        val files = listOf("dotgothic16.ttf", "inter.ttf", "jetbrains_mono.ttf", "open_sans.ttf", "space_grotesk.ttf")
        for (name in files) {
            runCatching {
                val bytes = DesktopFonts::class.java.getResourceAsStream("/fonts/$name")?.use { it.readBytes() }
                    ?: return@runCatching
                val font = AwtFont.createFont(AwtFont.TRUETYPE_FONT, bytes.inputStream())
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font)
            }
        }
    }

    fun resolveFamily(familyName: String): String {
        registerBundledFonts()
        val key = familyName.trim().lowercase().replace("_", " ").replace("-", " ")
        return when {
            key.contains("mono") -> "JetBrains Mono"
            key.contains("dot") || key.contains("dotgothic") -> "DotGothic16"
            key.contains("space") || key.contains("grotesk") -> "Space Grotesk"
            key == "inter" -> "Inter"
            key.contains("open sans") -> "Open Sans"
            key.contains("serif") && !key.contains("sans") -> "Serif"
            key.contains("sans") || key == "default" || key.isBlank() -> "SansSerif"
            else -> familyName
        }
    }

    fun awtFont(familyName: String, style: Int, sizePx: Float): AwtFont {
        val family = resolveFamily(familyName)
        val base = runCatching { AwtFont(family, AwtFont.PLAIN, 1) }.getOrElse { AwtFont("SansSerif", AwtFont.PLAIN, 1) }
        val awtStyle = ((if (style and 1 != 0) AwtFont.BOLD else 0) or (if (style and 2 != 0) AwtFont.ITALIC else 0))
        return base.deriveFont(awtStyle, sizePx.coerceAtLeast(1f))
    }
}

object Color {
    const val BLACK = 0xFF000000.toInt()
    const val DKGRAY = 0xFF444444.toInt()
    const val GRAY = 0xFF888888.toInt()
    const val LTGRAY = 0xFFCCCCCC.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
    const val TRANSPARENT = 0

    fun rgb(red: Int, green: Int, blue: Int): Int =
        (0xFF shl 24) or ((red and 0xFF) shl 16) or ((green and 0xFF) shl 8) or (blue and 0xFF)

    fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int =
        ((alpha and 0xFF) shl 24) or ((red and 0xFF) shl 16) or ((green and 0xFF) shl 8) or (blue and 0xFF)

    fun alpha(color: Int): Int = (color ushr 24) and 0xFF
    fun red(color: Int): Int = (color ushr 16) and 0xFF
    fun green(color: Int): Int = (color ushr 8) and 0xFF
    fun blue(color: Int): Int = color and 0xFF

    fun parseColor(colorString: String): Int {
        val s = colorString.trim()
        if (s.startsWith("#")) {
            val hex = s.substring(1)
            return when (hex.length) {
                6 -> (0xFF000000 or hex.toLong(16)).toInt()
                8 -> hex.toLong(16).toInt()
                3 -> {
                    val r = hex[0].toString().repeat(2)
                    val g = hex[1].toString().repeat(2)
                    val b = hex[2].toString().repeat(2)
                    (0xFF000000 or (r + g + b).toLong(16)).toInt()
                }
                else -> error("Unknown color $colorString")
            }
        }
        return when (s.lowercase()) {
            "black" -> BLACK
            "white" -> WHITE
            "transparent" -> TRANSPARENT
            "gray", "grey" -> GRAY
            "ltgray", "lightgray" -> LTGRAY
            "dkgray", "darkgray" -> DKGRAY
            else -> error("Unknown color $colorString")
        }
    }

    fun toAwt(color: Int): AwtColor = AwtColor(red(color), green(color), blue(color), alpha(color))
}

class RectF(
    @JvmField var left: Float = 0f,
    @JvmField var top: Float = 0f,
    @JvmField var right: Float = 0f,
    @JvmField var bottom: Float = 0f
) {
    fun centerX(): Float = (left + right) * 0.5f
    fun centerY(): Float = (top + bottom) * 0.5f
    fun width(): Float = right - left
    fun height(): Float = bottom - top
}

class Rect(left: Int = 0, top: Int = 0, right: Int = 0, bottom: Int = 0) {
    @JvmField var left: Int = left
    @JvmField var top: Int = top
    @JvmField var right: Int = right
    @JvmField var bottom: Int = bottom
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

class Typeface internal constructor(val familyName: String, val style: Int) {
    companion object {
        const val NORMAL = 0
        const val BOLD = 1
        const val ITALIC = 2
        const val BOLD_ITALIC = 3

        val DEFAULT = Typeface("sans-serif", NORMAL)
        val DEFAULT_BOLD = Typeface("sans-serif", BOLD)
        val SANS_SERIF = Typeface("sans-serif", NORMAL)
        val SERIF = Typeface("serif", NORMAL)
        val MONOSPACE = Typeface("monospace", NORMAL)

        fun create(family: Typeface, style: Int): Typeface = Typeface(family.familyName, style)
        fun create(familyName: String, style: Int): Typeface = Typeface(familyName, style)
    }
}

abstract class Shader {
    enum class TileMode { CLAMP, REPEAT, MIRROR }
    abstract fun toAwtPaint(): AwtPaint?
}

class LinearGradient(
    private val x0: Float,
    private val y0: Float,
    private val x1: Float,
    private val y1: Float,
    private val colors: IntArray,
    private val positions: FloatArray?,
    private val tile: TileMode
) : Shader() {
    override fun toAwtPaint(): AwtPaint? {
        if (colors.isEmpty()) return null
        if (colors.size == 1) return Color.toAwt(colors[0])
        if (x0 == x1 && y0 == y1) return Color.toAwt(colors[0])
        val fractions = (positions ?: FloatArray(colors.size) { it.toFloat() / (colors.size - 1) })
            .map { it.coerceIn(0f, 1f) }
            .toFloatArray()
        // Fractions must be strictly increasing for LinearGradientPaint.
        for (i in 1 until fractions.size) {
            if (fractions[i] <= fractions[i - 1]) fractions[i] = (fractions[i - 1] + 0.0001f).coerceAtMost(1f)
        }
        val awtColors = Array(colors.size) { Color.toAwt(colors[it]) }
        val cycle = when (tile) {
            TileMode.CLAMP -> java.awt.MultipleGradientPaint.CycleMethod.NO_CYCLE
            TileMode.REPEAT -> java.awt.MultipleGradientPaint.CycleMethod.REPEAT
            TileMode.MIRROR -> java.awt.MultipleGradientPaint.CycleMethod.REFLECT
        }
        return runCatching {
            java.awt.LinearGradientPaint(x0, y0, x1, y1, fractions, awtColors, cycle)
        }.getOrElse { Color.toAwt(colors[0]) }
    }
}

class RadialGradient(
    private val cx: Float,
    private val cy: Float,
    private val radius: Float,
    private val colors: IntArray,
    private val positions: FloatArray?,
    private val tile: TileMode
) : Shader() {
    override fun toAwtPaint(): AwtPaint? {
        if (colors.isEmpty()) return null
        if (colors.size == 1 || radius <= 0f) return Color.toAwt(colors[0])
        val fractions = (positions ?: FloatArray(colors.size) { it.toFloat() / (colors.size - 1) })
            .map { it.coerceIn(0f, 1f) }
            .toFloatArray()
        for (i in 1 until fractions.size) {
            if (fractions[i] <= fractions[i - 1]) fractions[i] = (fractions[i - 1] + 0.0001f).coerceAtMost(1f)
        }
        fractions[0] = 0f
        val awtColors = Array(colors.size) { Color.toAwt(colors[it]) }
        val cycle = when (tile) {
            TileMode.CLAMP -> java.awt.MultipleGradientPaint.CycleMethod.NO_CYCLE
            TileMode.REPEAT -> java.awt.MultipleGradientPaint.CycleMethod.REPEAT
            TileMode.MIRROR -> java.awt.MultipleGradientPaint.CycleMethod.REFLECT
        }
        return runCatching {
            java.awt.RadialGradientPaint(
                java.awt.geom.Point2D.Float(cx, cy), radius, fractions, awtColors, cycle
            )
        }.getOrElse {
            runCatching { java.awt.RadialGradientPaint(cx, cy, radius, fractions, awtColors) }.getOrNull()
        } ?: Color.toAwt(colors[0])
    }
}

class Paint(flags: Int = 0) {
    companion object {
        const val ANTI_ALIAS_FLAG = 1
    }

    enum class Style { FILL, STROKE, FILL_AND_STROKE }
    enum class Align { LEFT, CENTER, RIGHT }

    var color: Int = Color.BLACK
    var style: Style = Style.FILL
    var strokeWidth: Float = 0f
    var textSize: Float = 12f
    var typeface: Typeface = Typeface.DEFAULT
    var textAlign: Align = Align.LEFT
    var shader: Shader? = null
    var isAntiAlias: Boolean = (flags and ANTI_ALIAS_FLAG) != 0
    var alpha: Int
        get() = Color.alpha(color)
        set(value) {
            color = Color.argb(value, Color.red(color), Color.green(color), Color.blue(color))
        }

    fun measureText(text: String): Float {
        val font = DesktopFonts.awtFont(typeface.familyName, typeface.style, textSize)
        val g = BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics()
        g.font = font
        val w = g.fontMetrics.getStringBounds(text, g).width.toFloat()
        g.dispose()
        return w
    }
}

class Matrix {
    internal var transform: AffineTransform = AffineTransform()

    fun postRotate(degrees: Float) {
        transform.concatenate(AffineTransform.getRotateInstance(Math.toRadians(degrees.toDouble())))
    }

    fun preRotate(degrees: Float) {
        val rot = AffineTransform.getRotateInstance(Math.toRadians(degrees.toDouble()))
        rot.concatenate(transform)
        transform = rot
    }

    fun postScale(sx: Float, sy: Float) {
        transform.concatenate(AffineTransform.getScaleInstance(sx.toDouble(), sy.toDouble()))
    }

    fun preScale(sx: Float, sy: Float) {
        val scale = AffineTransform.getScaleInstance(sx.toDouble(), sy.toDouble())
        scale.concatenate(transform)
        transform = scale
    }

    fun postTranslate(dx: Float, dy: Float) {
        transform.concatenate(AffineTransform.getTranslateInstance(dx.toDouble(), dy.toDouble()))
    }
}

class Bitmap internal constructor(val image: BufferedImage) {
    enum class Config { ARGB_8888, RGB_565 }
    enum class CompressFormat { PNG, JPEG, WEBP }

    val width: Int get() = image.width
    val height: Int get() = image.height

    fun compress(format: CompressFormat, quality: Int, out: OutputStream): Boolean {
        return runCatching {
            val toWrite = when (format) {
                CompressFormat.PNG, CompressFormat.WEBP -> image
                CompressFormat.JPEG -> flattenToRgb(image)
            }
            val writer = when (format) {
                CompressFormat.PNG, CompressFormat.WEBP -> "png"
                CompressFormat.JPEG -> "jpg"
            }
            out.use { ImageIO.write(toWrite, writer, it) }
        }.getOrDefault(false)
    }

    fun recycle() { /* GC managed */ }

    fun copy(config: Config, mutable: Boolean): Bitmap = Bitmap(deepCopy(image))

    fun scaledWidth(targetWidth: Int, targetHeight: Int): Bitmap = Bitmap(scaleImage(image, targetWidth, targetHeight))

    companion object {
        fun createBitmap(width: Int, height: Int, config: Config): Bitmap {
            val type = if (config == Config.RGB_565) BufferedImage.TYPE_INT_RGB else BufferedImage.TYPE_INT_ARGB
            return Bitmap(BufferedImage(width.coerceAtLeast(1), height.coerceAtLeast(1), type))
        }

        fun createBitmap(source: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap {
            val sx = x.coerceIn(0, max(0, source.width - 1))
            val sy = y.coerceIn(0, max(0, source.height - 1))
            val w = width.coerceIn(1, max(1, source.width - sx))
            val h = height.coerceIn(1, max(1, source.height - sy))
            val dest = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
            val g = dest.createGraphics()
            g.drawImage(source.image, 0, 0, w, h, sx, sy, sx + w, sy + h, null)
            g.dispose()
            return Bitmap(dest)
        }

        fun createBitmap(
            source: Bitmap,
            x: Int,
            y: Int,
            width: Int,
            height: Int,
            matrix: Matrix,
            filter: Boolean
        ): Bitmap {
            val cropped = createBitmap(source, x, y, width, height)
            val tx = matrix.transform
            if (tx.isIdentity) return cropped
            return Bitmap(transformImage(cropped.image, tx))
        }

        fun createBitmap(source: Bitmap, matrix: Matrix, filter: Boolean): Bitmap {
            val tx = matrix.transform
            if (tx.isIdentity) return Bitmap(deepCopy(source.image))
            return Bitmap(transformImage(source.image, tx))
        }

        fun createScaledBitmap(source: Bitmap, dstWidth: Int, dstHeight: Int, filter: Boolean): Bitmap {
            if (dstWidth == source.width && dstHeight == source.height) return Bitmap(deepCopy(source.image))
            return source.scaledWidth(dstWidth.coerceAtLeast(1), dstHeight.coerceAtLeast(1))
        }

        internal fun wrap(image: BufferedImage): Bitmap = Bitmap(image)
    }
}

/** Compose interop: draw a desktop Bitmap inside an Image composable. */
fun Bitmap.asImageBitmap(): ImageBitmap = image.toComposeImageBitmap()

private fun flattenToRgb(source: BufferedImage): BufferedImage {
    if (source.type == BufferedImage.TYPE_INT_RGB) return source
    val rgb = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_RGB)
    val g = rgb.createGraphics()
    g.color = AwtColor.WHITE
    g.fillRect(0, 0, source.width, source.height)
    g.drawImage(source, 0, 0, null)
    g.dispose()
    return rgb
}

internal fun deepCopy(source: BufferedImage): BufferedImage {
    val dest = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_ARGB)
    val g = dest.createGraphics()
    g.drawImage(source, 0, 0, null)
    g.dispose()
    return dest
}

internal fun scaleImage(source: BufferedImage, targetW: Int, targetH: Int): BufferedImage {
    val dest = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_ARGB)
    val g = dest.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
    g.drawImage(source, 0, 0, targetW, targetH, null)
    g.dispose()
    return dest
}

internal fun transformImage(source: BufferedImage, tx: AffineTransform): BufferedImage {
    val bounds = tx.createTransformedShape(Rectangle2D.Float(0f, 0f, source.width.toFloat(), source.height.toFloat())).bounds
    val w = max(1, bounds.width)
    val h = max(1, bounds.height)
    val dest = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
    val g = dest.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
    g.translate(-bounds.x, -bounds.y)
    g.drawImage(source, tx, null)
    g.dispose()
    return dest
}

class Canvas(private val bitmap: Bitmap) {
    private val g: Graphics2D = bitmap.image.createGraphics()
    private val stack = ArrayDeque<AffineTransform>()

    init {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
    }

    private fun applyPaint(paint: Paint) {
        val shaderPaint = paint.shader?.toAwtPaint()
        g.paint = shaderPaint ?: Color.toAwt(paint.color)
        g.stroke = BasicStroke(
            paint.strokeWidth.coerceAtLeast(1f),
            BasicStroke.CAP_ROUND,
            BasicStroke.JOIN_ROUND
        )
    }

    fun drawColor(color: Int) {
        val savedPaint = g.paint
        val savedStroke = g.stroke
        val savedTx = g.transform
        g.transform = AffineTransform()
        g.paint = Color.toAwt(color)
        g.fillRect(0, 0, bitmap.width, bitmap.height)
        g.transform = savedTx
        g.paint = savedPaint
        g.stroke = savedStroke
    }

    fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint) {
        val shape = Rectangle2D.Float(left, top, right - left, bottom - top)
        drawShape(shape, paint)
    }

    fun drawRoundRect(rect: RectF, rx: Float, ry: Float, paint: Paint) {
        val shape = RoundRectangle2D.Float(rect.left, rect.top, rect.width(), rect.height(), rx * 2f, ry * 2f)
        drawShape(shape, paint)
    }

    fun drawCircle(cx: Float, cy: Float, radius: Float, paint: Paint) {
        val shape = Ellipse2D.Float(cx - radius, cy - radius, radius * 2f, radius * 2f)
        drawShape(shape, paint)
    }

    fun drawLine(startX: Float, startY: Float, stopX: Float, stopY: Float, paint: Paint) {
        applyPaint(paint)
        g.draw(Line2D.Float(startX, startY, stopX, stopY))
    }

    private fun drawShape(shape: java.awt.Shape, paint: Paint) {
        applyPaint(paint)
        when (paint.style) {
            Paint.Style.FILL -> g.fill(shape)
            Paint.Style.STROKE -> g.draw(shape)
            Paint.Style.FILL_AND_STROKE -> {
                g.fill(shape)
                g.draw(shape)
            }
        }
    }

    fun drawText(text: String, x: Float, y: Float, paint: Paint) {
        applyPaint(paint)
        g.font = DesktopFonts.awtFont(paint.typeface.familyName, paint.typeface.style, paint.textSize)
        val metrics = g.fontMetrics
        val textWidth = metrics.getStringBounds(text, g).width.toFloat()
        val drawX = when (paint.textAlign) {
            Paint.Align.LEFT -> x
            Paint.Align.CENTER -> x - textWidth / 2f
            Paint.Align.RIGHT -> x - textWidth
        }
        g.drawString(text, drawX, y)
    }

    fun drawBitmap(bitmap: Bitmap, left: Float, top: Float, paint: Paint?) {
        g.drawImage(bitmap.image, left.roundToInt(), top.roundToInt(), null)
    }

    fun save(): Int {
        stack.addLast(AffineTransform(g.transform))
        return stack.size
    }

    fun restore() {
        val tx = stack.removeLastOrNull() ?: return
        g.transform = tx
    }

    fun translate(dx: Float, dy: Float) {
        g.translate(dx.toDouble(), dy.toDouble())
    }

    fun rotate(degrees: Float) {
        g.rotate(Math.toRadians(degrees.toDouble()))
    }

    fun scale(sx: Float, sy: Float) {
        g.scale(sx.toDouble(), sy.toDouble())
    }

    fun clipRect(left: Float, top: Float, right: Float, bottom: Float) {
        g.clip(Rectangle2D.Float(left, top, right - left, bottom - top))
    }

    fun dispose() {
        runCatching { g.dispose() }
    }
}

class BitmapFactory {
    class Options {
        var inJustDecodeBounds: Boolean = false
        var inSampleSize: Int = 1
        var inPreferredConfig: Bitmap.Config = Bitmap.Config.ARGB_8888
        var outWidth: Int = -1
        var outHeight: Int = -1
        var inMutable: Boolean = false
    }

    companion object {
        fun decodeFile(path: String, opts: Options? = null): Bitmap? {
            val file = java.io.File(path)
            if (!file.exists()) return null
            if (opts?.inJustDecodeBounds == true) {
                readBounds(file, opts)
                return null
            }
            val raw = runCatching { ImageIO.read(file) }.getOrNull() ?: return null
            return finishDecode(raw, opts)
        }

        fun decodeByteArray(data: ByteArray, offset: Int, length: Int, opts: Options? = null): Bitmap? {
            val raw = runCatching { ImageIO.read(data.inputStream(offset, length)) }.getOrNull() ?: return null
            return finishDecode(raw, opts)
        }

        fun decodeStream(input: java.io.InputStream, opts: Options? = null): Bitmap? {
            val raw = runCatching { ImageIO.read(input) }.getOrNull() ?: return null
            return finishDecode(raw, opts)
        }

        private fun finishDecode(raw: BufferedImage, opts: Options?): Bitmap {
            var img = if (raw.type == BufferedImage.TYPE_INT_ARGB) raw else {
                val copy = BufferedImage(raw.width, raw.height, BufferedImage.TYPE_INT_ARGB)
                val g = copy.createGraphics()
                g.drawImage(raw, 0, 0, null)
                g.dispose()
                copy
            }
            val sample = (opts?.inSampleSize ?: 1).coerceAtLeast(1)
            if (sample > 1) {
                val w = max(1, img.width / sample)
                val h = max(1, img.height / sample)
                img = scaleImage(img, w, h)
            }
            opts?.outWidth = img.width
            opts?.outHeight = img.height
            return Bitmap.wrap(img)
        }

        private fun readBounds(file: java.io.File, opts: Options) {
            runCatching {
                val stream = ImageIO.createImageInputStream(file) ?: return
                val readers = ImageIO.getImageReaders(stream)
                if (readers.hasNext()) {
                    val reader = readers.next()
                    reader.input = stream
                    opts.outWidth = reader.getWidth(0)
                    opts.outHeight = reader.getHeight(0)
                    reader.dispose()
                }
                stream.close()
            }
        }
    }
}

/** Bundled image helpers: EXIF rotation + capped decode. */
object ImageUtil {
    fun readExifOrientation(file: java.io.File): Int {
        return runCatching {
            val bytes = file.inputStream().use { it.readNBytes(min(file.length(), 256 * 1024L).toInt()) }
            val exifIdx = indexOf(bytes, "Exif\u0000\u0000".toByteArray(Charsets.ISO_8859_1))
            if (exifIdx < 0) return 1
            val tiff = exifIdx + 6
            val little = bytes[tiff] == 'I'.code.toByte() && bytes[tiff + 1] == 'I'.code.toByte()
            fun u16(off: Int): Int = if (little) {
                (bytes[off].toInt() and 0xFF) or ((bytes[off + 1].toInt() and 0xFF) shl 8)
            } else {
                ((bytes[off].toInt() and 0xFF) shl 8) or (bytes[off + 1].toInt() and 0xFF)
            }
            fun u32(off: Int): Long = if (little) {
                (u16(off).toLong()) or (u16(off + 2).toLong() shl 16)
            } else {
                (u16(off).toLong() shl 16) or u16(off + 2).toLong()
            }
            val ifd = tiff + u32(tiff + 4).toInt()
            val entries = u16(ifd)
            for (i in 0 until entries) {
                val entry = ifd + 2 + i * 12
                val tag = u16(entry)
                if (tag == 0x0112) {
                    val value = u16(entry + 8)
                    return if (value in 1..8) value else 1
                }
            }
            1
        }.getOrDefault(1)
    }

    private fun indexOf(haystack: ByteArray, needle: ByteArray): Int {
        outer@ for (i in 0..haystack.size - needle.size) {
            for (j in needle.indices) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    fun applyOrientation(source: BufferedImage, orientation: Int): BufferedImage {
        val w = source.width.toDouble()
        val h = source.height.toDouble()
        val tx = when (orientation) {
            2 -> AffineTransform(-1.0, 0.0, 0.0, 1.0, w, 0.0)
            3 -> AffineTransform(-1.0, 0.0, 0.0, -1.0, w, h)
            4 -> AffineTransform(1.0, 0.0, 0.0, -1.0, 0.0, h)
            5 -> AffineTransform(0.0, 1.0, 1.0, 0.0, 0.0, 0.0)
            6 -> AffineTransform(0.0, 1.0, -1.0, 0.0, h, 0.0)
            7 -> AffineTransform(0.0, -1.0, -1.0, 0.0, w, h)
            8 -> AffineTransform(0.0, -1.0, 1.0, 0.0, 0.0, w)
            else -> return source
        }
        return transformImage(source, tx)
    }

    /** Decodes an image file upright (EXIF-aware) and scales it to fit within maxWidth x maxHeight. */
    fun decodeUpright(file: java.io.File, maxWidth: Int, maxHeight: Int): Bitmap? {
        val raw = runCatching { ImageIO.read(file) }.getOrNull() ?: return null
        var img = if (raw.type == BufferedImage.TYPE_INT_ARGB) raw else {
            val copy = BufferedImage(raw.width, raw.height, BufferedImage.TYPE_INT_ARGB)
            val g = copy.createGraphics()
            g.drawImage(raw, 0, 0, null)
            g.dispose()
            copy
        }
        val orientation = readExifOrientation(file)
        if (orientation != 1) img = applyOrientation(img, orientation)
        if (img.width > maxWidth || img.height > maxHeight) {
            val ratio = min(maxWidth.toFloat() / img.width, maxHeight.toFloat() / img.height)
            img = scaleImage(
                img,
                (img.width * ratio).roundToInt().coerceAtLeast(1),
                (img.height * ratio).roundToInt().coerceAtLeast(1)
            )
        }
        return Bitmap.wrap(img)
    }
}
