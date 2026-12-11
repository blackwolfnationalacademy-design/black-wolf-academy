package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.model.AcademyDocument
import com.example.model.PaymentRecord
import java.io.File
import java.io.FileOutputStream

object PdfExportHelper {

  fun exportPaymentReceiptPdf(context: Context, payment: PaymentRecord): Result<File> =
    runCatching {
      val doc = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = doc.startPage(pageInfo)
      val canvas = page.canvas

      val bgHeader = Paint().apply { color = Color.parseColor("#0B1324") }
      canvas.drawRect(0f, 0f, 595f, 130f, bgHeader)

      val goldPaint =
        Paint().apply {
          color = Color.parseColor("#D4AF37")
          textSize = 20f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val whitePaint =
        Paint().apply {
          color = Color.WHITE
          textSize = 14f
        }
      val darkTitle =
        Paint().apply {
          color = Color.parseColor("#0E172A")
          textSize = 18f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val bodyPaint =
        Paint().apply {
          color = Color.parseColor("#1E293B")
          textSize = 13f
        }
      val linePaint =
        Paint().apply {
          color = Color.parseColor("#D4AF37")
          strokeWidth = 2f
        }

      canvas.drawText("BLACK WOLF NATIONAL ACADEMY", 36f, 52f, goldPaint)
      canvas.drawText("OF CHINESE MARTIAL ARTS - OFFICIAL RECEIPT", 36f, 78f, whitePaint)
      canvas.drawText("الأكاديمية الوطنية الذئب الأسود لفنون الحرب الصينية", 36f, 104f, whitePaint)

      canvas.drawText("OFFICIAL PAYMENT RECEIPT / وصل أداء مالي", 36f, 172f, darkTitle)
      canvas.drawLine(36f, 186f, 559f, 186f, linePaint)

      var y = 224f
      val lines =
        listOf(
          "Transaction ID: ${payment.transactionCode}",
          "Athlete / Member: ${payment.memberName}",
          "Member Ref: ${payment.memberId}",
          "Fee Category: ${payment.category}",
          "Amount: ${payment.amount} ${payment.currency}",
          "Payment Method: ${payment.paymentMethod}",
          "Payment Status: ${payment.paymentStatus}",
          "Due Date: ${payment.dueDate}",
          "Paid Date: ${payment.paidDate ?: "-"}",
          "Recorded By UID: ${payment.recordedByUid}",
          "Notes: ${payment.notes ?: "Verified Academy Ledger Entry"}",
        )
      for (line in lines) {
        canvas.drawText(line, 36f, y, bodyPaint)
        y += 28f
      }

      val qrBmp =
        QrMatrixGenerator.generateBitmap(
          "BWA-RCP|${payment.transactionCode}|${payment.amount}|${payment.paymentStatus}",
          160,
        )
      canvas.drawBitmap(qrBmp, 395f, 220f, null)
      canvas.drawText("Scan to verify receipt", 405f, 398f, bodyPaint)

      canvas.drawLine(36f, 760f, 559f, 760f, linePaint)
      canvas.drawText(
        "Black Wolf National Academy • Secure Financial Record • Generated on device",
        36f,
        786f,
        bodyPaint,
      )

      doc.finishPage(page)
      val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
      val file = File(dir, "receipt_${payment.transactionCode}.pdf")
      FileOutputStream(file).use { doc.writeTo(it) }
      doc.close()
      file
    }

  fun exportOfficialDocumentPdf(context: Context, document: AcademyDocument): Result<File> =
    runCatching {
      val doc = PdfDocument()
      val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
      val page = doc.startPage(pageInfo)
      val canvas = page.canvas

      val borderPaint =
        Paint().apply {
          color = Color.parseColor("#D4AF37")
          style = Paint.Style.STROKE
          strokeWidth = 4f
        }
      canvas.drawRect(24f, 24f, 571f, 818f, borderPaint)

      val bgHeader = Paint().apply { color = Color.parseColor("#0B1324") }
      canvas.drawRect(26f, 26f, 569f, 150f, bgHeader)

      val goldPaint =
        Paint().apply {
          color = Color.parseColor("#D4AF37")
          textSize = 20f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val whitePaint =
        Paint().apply {
          color = Color.WHITE
          textSize = 14f
        }
      val darkTitle =
        Paint().apply {
          color = Color.parseColor("#0E172A")
          textSize = 19f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
      val bodyPaint =
        Paint().apply {
          color = Color.parseColor("#1E293B")
          textSize = 14f
        }

      canvas.drawText("BLACK WOLF ACADEMY", 48f, 70f, goldPaint)
      canvas.drawText("الأكاديمية الوطنية الذئب الأسود لفنون الحرب الصينية", 48f, 102f, whitePaint)
      canvas.drawText("Official Verified Digital Document", 48f, 128f, whitePaint)

      canvas.drawText(document.title, 48f, 200f, darkTitle)
      val lines =
        listOf(
          "Document Number: ${document.documentNumber}",
          "Document Type: ${document.documentType}",
          "Recipient: ${document.recipientName}",
          "Issuing Authority: ${document.issuingAuthority}",
          "Issue Date: ${document.issueDate}",
          "Status: ${document.docStatus}",
          "Verification Code: ${document.verificationCode}",
        )
      var y = 248f
      for (line in lines) {
        canvas.drawText(line, 48f, y, bodyPaint)
        y += 32f
      }

      val qrBmp =
        QrMatrixGenerator.generateBitmap(
          "BWA-DOC|${document.documentNumber}|${document.verificationCode}",
          170,
        )
      canvas.drawBitmap(qrBmp, 212f, 500f, null)
      canvas.drawText("QR Verification Code: ${document.verificationCode}", 165f, 695f, bodyPaint)

      doc.finishPage(page)
      val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
      val file = File(dir, "doc_${document.documentNumber}.pdf")
      FileOutputStream(file).use { doc.writeTo(it) }
      doc.close()
      file
    }

  fun sharePdfFile(context: Context, file: File, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
  }
}
