package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.core.domain.CurrencyAndDateUtils
import com.example.core.domain.FundCalculationEngine
import com.example.core.model.AppSettings
import com.example.core.model.DetailedFundReport
import com.example.core.model.LetterRequest
import com.example.core.model.Payment
import java.io.File
import java.io.FileOutputStream

object PdfDocumentGenerator {

    fun generateReceiptPdf(
        context: Context,
        payment: Payment,
        settings: AppSettings
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 420, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#10B981")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1.5f
        }

        val payerName = FundCalculationEngine.resolveReceiptPayerName(
            residentName = payment.residentName,
            isAnonymous = payment.isAnonymous,
            paymentType = payment.type
        )

        var y = 40f
        canvas.drawText(settings.letterHeaderSettings.headerTitle, 36f, y, titlePaint)
        y += 18f
        canvas.drawText(settings.clusterName, 36f, y, subtitlePaint)
        y += 14f
        canvas.drawText(settings.letterHeaderSettings.addressLine, 36f, y, bodyPaint)
        y += 14f
        canvas.drawLine(36f, y, 559f, y, linePaint)

        y += 28f
        canvas.drawText("KWITANSI PEMBAYARAN RESMI", 36f, y, titlePaint)
        y += 22f
        canvas.drawText("Nomor Kwitansi : KW-${payment.id.take(10).uppercase()}", 36f, y, bodyPaint)
        y += 18f
        canvas.drawText("Tanggal Bayar  : ${payment.paymentDate}", 36f, y, bodyPaint)
        y += 18f
        canvas.drawText("Sudah Terima Dari : $payerName", 36f, y, titlePaint.apply { textSize = 12f })
        y += 18f
        canvas.drawText("Untuk Pembayaran  : ${payment.title}", 36f, y, bodyPaint)
        y += 18f
        canvas.drawText("Periode / Pos Dana : ${payment.period.ifBlank { "-" }} • ${payment.targetFund}", 36f, y, bodyPaint)
        y += 18f
        canvas.drawText("Metode / Status    : ${payment.method} • ${payment.status.label}", 36f, y, bodyPaint)
        y += 26f
        canvas.drawText(
            "Jumlah Diterima : ${CurrencyAndDateUtils.formatRupiah(payment.amount)}",
            36f,
            y,
            subtitlePaint.apply { textSize = 15f }
        )

        val qr = QrCodeGenerator.generateQrBitmap("KW:${payment.id}|$payerName|${payment.amount}", 96)
        if (qr != null) {
            canvas.drawBitmap(qr, 455f, 250f, null)
        }
        canvas.drawText("Tervalidasi Digital", 455f, 362f, bodyPaint)

        doc.finishPage(page)
        return savePdf(context, doc, "kwitansi_${payment.id}.pdf")
    }

    fun generateOfficialLetterPdf(
        context: Context,
        letter: LetterRequest,
        settings: AppSettings
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val bold = Paint().apply {
            color = Color.BLACK
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normal = Paint().apply {
            color = Color.DKGRAY
            textSize = 12f
        }
        val linePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2f
        }

        var y = 52f
        canvas.drawText(settings.letterHeaderSettings.headerTitle, 48f, y, bold)
        y += 20f
        canvas.drawText(settings.letterHeaderSettings.clusterSubtitle, 48f, y, bold.apply { textSize = 13f })
        y += 16f
        canvas.drawText(settings.letterHeaderSettings.addressLine, 48f, y, normal)
        y += 12f
        canvas.drawLine(48f, y, 547f, y, linePaint)

        y += 36f
        canvas.drawText("SURAT PENGANTAR ${letter.letterType.uppercase()}", 180f, y, bold)
        y += 18f
        canvas.drawText("Nomor: ${letter.letterNumber.ifBlank { "DRAFT/${letter.id.take(6)}" }}", 205f, y, normal)

        y += 40f
        canvas.drawText("Yang bertanda tangan di bawah ini menerangkan bahwa:", 48f, y, normal)
        y += 26f
        canvas.drawText("Nama Lengkap : ${letter.residentName}", 64f, y, bold.apply { textSize = 12f })
        y += 20f
        canvas.drawText("Jenis Surat  : Pengantar ${letter.letterType}", 64f, y, normal)
        y += 20f
        canvas.drawText("Keperluan    : ${letter.purpose}", 64f, y, normal)
        y += 20f
        canvas.drawText("Status       : ${letter.status.label}", 64f, y, normal)

        y += 36f
        canvas.drawText("Persetujuan Berjenjang:", 48f, y, bold)
        y += 20f
        canvas.drawText("• Ketua Gang : ${letter.gangApprovedBy ?: "-"}", 64f, y, normal)
        y += 18f
        canvas.drawText("• Ketua RT   : ${letter.rtApprovedBy ?: "-"}", 64f, y, normal)
        y += 18f
        canvas.drawText("• Ketua RW   : ${letter.rwApprovedBy ?: "-"}", 64f, y, normal)

        val qr = QrCodeGenerator.generateQrBitmap("SURAT:${letter.id}|${letter.letterNumber}|${letter.status.label}", 110)
        if (qr != null) {
            canvas.drawBitmap(qr, 48f, 640f, null)
        }
        canvas.drawText("${settings.city}, ${letter.createdAt.take(10)}", 360f, 650f, normal)
        canvas.drawText(settings.letterHeaderSettings.chairmanSignatureName, 360f, 740f, bold)

        doc.finishPage(page)
        return savePdf(context, doc, "surat_${letter.id}.pdf")
    }

    fun generateFinancialReportPdf(
        context: Context,
        report: DetailedFundReport,
        settings: AppSettings,
        title: String = "Laporan Keuangan"
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val bold = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normal = Paint().apply {
            color = Color.parseColor("#334155")
            textSize = 11f
        }

        var y = 48f
        canvas.drawText("${settings.clusterName} - $title", 40f, y, bold)
        y += 18f
        canvas.drawText("Periode Kepengurusan: ${settings.tenurePeriod}", 40f, y, normal)
        y += 28f
        canvas.drawText(
            "Total Saldo Gabungan: ${CurrencyAndDateUtils.formatRupiah(report.totalBalance)}",
            40f,
            y,
            bold.apply { textSize = 13f }
        )
        y += 26f

        for (summary in report.summaries) {
            canvas.drawText(
                "${summary.fundName}: Awal ${CurrencyAndDateUtils.formatRupiah(summary.openingBalance)} | Masuk ${CurrencyAndDateUtils.formatRupiah(summary.totalIncome)} | Keluar ${CurrencyAndDateUtils.formatRupiah(summary.totalExpense)} | Akhir ${CurrencyAndDateUtils.formatRupiah(summary.closingBalance)}",
                40f,
                y,
                normal
            )
            y += 18f
            if (y > 780f) break
        }

        doc.finishPage(page)
        return savePdf(context, doc, "laporan_keuangan_${System.currentTimeMillis()}.pdf")
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun savePdf(context: Context, document: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val outFile = File(dir, fileName)
        FileOutputStream(outFile).use { stream ->
            document.writeTo(stream)
        }
        document.close()
        return outFile
    }
}
