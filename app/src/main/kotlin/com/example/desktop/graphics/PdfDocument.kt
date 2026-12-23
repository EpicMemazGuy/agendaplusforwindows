package com.example.desktop.graphics.pdf

import com.example.desktop.graphics.Bitmap
import com.example.desktop.graphics.Canvas
import com.example.desktop.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import javax.imageio.ImageIO
import java.awt.image.BufferedImage

/**
 * Desktop replacement for android.graphics.pdf.PdfDocument.
 * Each page is rendered to a bitmap and embedded as a full-page JPEG inside a standard PDF 1.4 file.
 */
class PdfDocument {

    class PageInfo internal constructor(
        val pageWidth: Int,
        val pageHeight: Int,
        val pageNumber: Int
    ) {
        class Builder(private val width: Int, private val height: Int, private val pageNumber: Int) {
            fun create(): PageInfo = PageInfo(width, height, pageNumber)
        }
    }

    class Page internal constructor(val pageInfo: PageInfo) {
        val bitmap: Bitmap = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        val canvas: Canvas = Canvas(bitmap).also { it.drawColor(Color.WHITE) }
        internal var finished = false
    }

    private val pages = mutableListOf<Page>()

    fun startPage(pageInfo: PageInfo): Page = Page(pageInfo).also { pages.add(it) }

    fun finishPage(page: Page) {
        if (!page.finished) {
            page.finished = true
            page.canvas.dispose()
        }
    }

    fun writeTo(out: OutputStream) {
        val objects = mutableListOf<ByteArray>()
        fun addObject(body: ByteArray): Int {
            objects.add(body)
            return objects.size
        }

        // Reserve object numbers: 1 = Catalog, 2 = Pages.
        val catalogObj = 1
        val pagesObj = 2
        objects.add(ByteArray(0))
        objects.add(ByteArray(0))

        val pageObjectIds = mutableListOf<Int>()
        for (page in pages) {
            val info = page.pageInfo
            val jpeg = encodeJpeg(page.bitmap.image)
            val imgHeader = "<< /Type /XObject /Subtype /Image /Width ${info.pageWidth} /Height ${info.pageHeight} " +
                "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.size} >>\nstream\n"
            val imgObj = ByteArrayOutputStream().apply {
                write(imgHeader.toByteArray(Charsets.ISO_8859_1))
                write(jpeg)
                write("\nendstream".toByteArray(Charsets.ISO_8859_1))
            }.toByteArray()
            val imgId = addObject(imgObj)

            val content = "q ${info.pageWidth} 0 0 ${info.pageHeight} 0 0 cm /Im0 Do Q".toByteArray(Charsets.ISO_8859_1)
            val contentObj = ByteArrayOutputStream().apply {
                write("<< /Length ${content.size} >>\nstream\n".toByteArray(Charsets.ISO_8859_1))
                write(content)
                write("\nendstream".toByteArray(Charsets.ISO_8859_1))
            }.toByteArray()
            val contentId = addObject(contentObj)

            val pageDict = "<< /Type /Page /Parent $pagesObj 0 R /MediaBox [0 0 ${info.pageWidth} ${info.pageHeight}] " +
                "/Resources << /XObject << /Im0 $imgId 0 R >> >> /Contents $contentId 0 R >>"
            pageObjectIds.add(addObject(pageDict.toByteArray(Charsets.ISO_8859_1)))
        }

        objects[catalogObj - 1] = "<< /Type /Catalog /Pages $pagesObj 0 R >>".toByteArray(Charsets.ISO_8859_1)
        val kids = pageObjectIds.joinToString(" ") { "$it 0 R" }
        objects[pagesObj - 1] = "<< /Type /Pages /Count ${pageObjectIds.size} /Kids [$kids] >>".toByteArray(Charsets.ISO_8859_1)

        val pdf = ByteArrayOutputStream()
        pdf.write("%PDF-1.4\n%\u00E2\u00E3\u00CF\u00D3\n".toByteArray(Charsets.ISO_8859_1))
        val offsets = IntArray(objects.size)
        for (i in objects.indices) {
            offsets[i] = pdf.size()
            pdf.write("${i + 1} 0 obj\n".toByteArray(Charsets.ISO_8859_1))
            pdf.write(objects[i])
            pdf.write("\nendobj\n".toByteArray(Charsets.ISO_8859_1))
        }
        val xrefStart = pdf.size()
        pdf.write("xref\n0 ${objects.size + 1}\n".toByteArray(Charsets.ISO_8859_1))
        pdf.write("0000000000 65535 f \n".toByteArray(Charsets.ISO_8859_1))
        for (offset in offsets) {
            pdf.write(String.format("%010d 00000 n \n", offset).toByteArray(Charsets.ISO_8859_1))
        }
        pdf.write("trailer\n<< /Size ${objects.size + 1} /Root $catalogObj 0 R >>\nstartxref\n$xrefStart\n%%EOF\n".toByteArray(Charsets.ISO_8859_1))
        out.use { it.write(pdf.toByteArray()) }
    }

    fun close() {
        pages.forEach { runCatching { it.canvas.dispose() } }
        pages.clear()
    }

    private fun encodeJpeg(source: BufferedImage): ByteArray {
        val rgb = BufferedImage(source.width, source.height, BufferedImage.TYPE_INT_RGB)
        val g = rgb.createGraphics()
        g.color = java.awt.Color.WHITE
        g.fillRect(0, 0, source.width, source.height)
        g.drawImage(source, 0, 0, null)
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(rgb, "jpg", it) }.toByteArray()
    }
}
