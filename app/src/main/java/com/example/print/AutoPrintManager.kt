package com.example.print

import android.app.Activity
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.model.TemplateLayoutType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.InetSocketAddress
import java.net.Socket

class AutoPrintManager {

    /**
     * Launches Android's native PrintManager with exact 4R (4x6") or Strip (2x6") PDF page sizing
     * and zero margins so photo printers (Canon Selphy, Epson, Brother, HP, Mopria) print crisply.
     */
    fun printWithAndroidService(
        activity: Activity,
        imageFile: File,
        jobName: String,
        layoutType: TemplateLayoutType,
        copies: Int
    ): Result<Unit> {
        return runCatching {
            if (!imageFile.exists()) {
                throw IllegalStateException("File hasil cetak tidak ditemukan.")
            }
            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val mediaSize = if (layoutType.isStrip) {
                PrintAttributes.MediaSize("ALPHABOOTH_STRIP_2X6", "Strip 2×6 inci", 2000, 6000)
            } else {
                PrintAttributes.MediaSize.NA_INDEX_4X6
            }
            val attributes = PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val safeCopies = copies.coerceIn(1, 5)
            val adapter = PhotoPdfPrintAdapter(imageFile, jobName, layoutType, safeCopies)
            printManager.print(jobName, adapter, attributes)
        }
    }

    /**
     * Sends raw JPEG bytes directly to a network print bridge / socket printer (e.g., port 9100)
     * for completely hands-free kiosk auto-printing without system dialog prompts.
     */
    suspend fun printViaDirectTcp(
        host: String,
        port: Int,
        imageFile: File,
        copies: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanHost = host.trim()
            if (cleanHost.isEmpty()) {
                throw IllegalStateException("Alamat IP printer jaringan belum diisi.")
            }
            if (!imageFile.exists()) {
                throw IllegalStateException("Berkas foto siap cetak tidak ditemukan.")
            }
            val imageBytes = imageFile.readBytes()
            val safeCopies = copies.coerceIn(1, 5)
            repeat(safeCopies) {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(cleanHost, port.coerceIn(1, 65535)), 5000)
                    socket.soTimeout = 10000
                    socket.getOutputStream().use { out ->
                        out.write(imageBytes)
                        out.flush()
                    }
                }
            }
        }
    }

    private class PhotoPdfPrintAdapter(
        private val imageFile: File,
        private val jobName: String,
        private val layoutType: TemplateLayoutType,
        private val copies: Int
    ) : PrintDocumentAdapter() {

        private var pageWidthPt = 288
        private var pageHeightPt = 432

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }

            if (layoutType.isStrip) {
                pageWidthPt = 144 // 2" * 72pt
                pageHeightPt = 432 // 6" * 72pt
            } else {
                pageWidthPt = 288 // 4" * 72pt
                pageHeightPt = 432 // 6" * 72pt
            }

            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_PHOTO)
                .setPageCount(copies)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            try {
                val bmp = BitmapFactory.decodeFile(imageFile.absolutePath)
                if (bmp == null) {
                    callback.onWriteFailed("Gagal membaca gambar untuk dicetak.")
                    return
                }
                val pdf = PdfDocument()
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidthPt, pageHeightPt, 1).create()

                for (i in 1..copies) {
                    if (cancellationSignal?.isCanceled == true) {
                        bmp.recycle()
                        pdf.close()
                        callback.onWriteCancelled()
                        return
                    }
                    val page = pdf.startPage(pageInfo)
                    val dest = RectF(0f, 0f, pageWidthPt.toFloat(), pageHeightPt.toFloat())
                    page.canvas.drawBitmap(bmp, null, dest, null)
                    pdf.finishPage(page)
                }

                FileOutputStream(destination.fileDescriptor).use { out ->
                    pdf.writeTo(out)
                }
                bmp.recycle()
                pdf.close()
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message ?: "Kesalahan saat menyiapkan dokumen cetak.")
            }
        }
    }
}
