package com.rapidmed.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class PdfExportResult(
    val success: Boolean,
    val fileName: String,
    val uri: Uri?,
    val message: String
)

object InvoicePdfGenerator {

    suspend fun generateAndSavePdf(
        context: Context,
        invoice: PostPayInvoice,
        user: VerifiedUser
    ): PdfExportResult = withContext(Dispatchers.IO) {
        val safeId = invoice.invoiceId.replace(Regex("[^A-Za-z0-9_-]"), "")
        val fileName = "RapidMed_${safeId}.pdf"
        val doc = PdfDocument()

        try {
            // Standard A4 canvas in points (595 x 842)
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val c = page.canvas

            val blackFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A0A0A")
                style = Paint.Style.FILL
            }
            val lightBgFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F5F5F5")
                style = Paint.Style.FILL
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#DCDCDC")
                strokeWidth = 1f
            }
            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 24f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CFCFCF")
                textSize = 11f
                typeface = Typeface.SANS_SERIF
            }
            val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A0A0A")
                textSize = 13f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#262626")
                textSize = 11.5f
                typeface = Typeface.SANS_SERIF
            }
            val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6E6E6E")
                textSize = 10.5f
                typeface = Typeface.SANS_SERIF
            }
            val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A0A0A")
                textSize = 12f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            val rightBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#262626")
                textSize = 11.5f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.SANS_SERIF
            }
            val totalBigRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }

            // 1. Minimalist Black Header Band
            c.drawRect(0f, 0f, 595f, 118f, blackFill)
            c.drawText("+ RapidMed", 42f, 56f, whiteTitle)
            c.drawText(
                if (invoice.invoiceType == "MEMBERSHIP") "OFFICIAL MEMBERSHIP RECEIPT" else "OFFICIAL EMERGENCY DISPATCH INVOICE",
                42f,
                82f,
                whiteSub
            )
            val statusPaint = Paint(whiteTitle).apply {
                textSize = 13f
                textAlign = Paint.Align.RIGHT
            }
            c.drawText(
                if (invoice.isPaid) "STATUS: PAID" else "DUE WITHIN ${invoice.dueWindowHours} HOURS",
                553f,
                56f,
                statusPaint
            )
            val idRight = Paint(whiteSub).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("Invoice #${invoice.invoiceId}", 553f, 80f, idRight)
            c.drawText(invoice.createdAt, 553f, 98f, idRight)

            var y = 152f

            // 2. Customer & Dispatch Details Box
            c.drawRoundRect(42f, y - 16f, 553f, y + 114f, 12f, 12f, lightBgFill)
            c.drawText("BILLED TO", 58f, y + 4f, mutedPaint)
            c.drawText(user.fullName, 58f, y + 24f, headingPaint)
            c.drawText("Verified Mobile: ${user.phoneNumber}", 58f, y + 42f, bodyPaint)
            c.drawText("Active Plan: ${invoice.planName}", 58f, y + 60f, bodyPaint)
            c.drawText("Patient: ${invoice.patientLabel}  |  Ref: ${invoice.bookingId}", 58f, y + 78f, bodyPaint)

            c.drawText("SERVICE SUMMARY", 310f, y + 4f, mutedPaint)
            c.drawText(invoice.ambulanceTitle, 310f, y + 24f, headingPaint)
            c.drawText("City: ${invoice.city}", 310f, y + 42f, bodyPaint)
            if (invoice.vehiclePlate.isNotBlank()) {
                c.drawText("Unit / Ref: ${invoice.vehiclePlate}", 310f, y + 60f, bodyPaint)
            }
            val destShort = if (invoice.hospitalName.length > 32) invoice.hospitalName.take(31) + "..." else invoice.hospitalName
            c.drawText(destShort, 310f, y + 78f, bodyPaint)

            if (invoice.pickup.isNotBlank() && invoice.invoiceType == "DISPATCH") {
                val pShort = if (invoice.pickup.length > 58) invoice.pickup.take(57) + "..." else invoice.pickup
                c.drawText("Pickup: $pShort", 58f, y + 100f, mutedPaint)
            }

            y += 150f

            // 3. Itemized Billing Table
            c.drawText("ITEMIZED CHARGES", 42f, y, headingPaint)
            c.drawText("AMOUNT (INR)", 553f, y, rightBold)
            y += 12f
            c.drawLine(42f, y, 553f, y, linePaint)
            y += 24f

            fun drawItemRow(label: String, detail: String, amountText: String) {
                c.drawText(label, 42f, y, headingPaint.apply { textSize = 11.5f })
                c.drawText(amountText, 553f, y, rightBody)
                if (detail.isNotBlank()) {
                    y += 15f
                    c.drawText(detail, 42f, y, mutedPaint)
                }
                y += 14f
                c.drawLine(42f, y, 553f, y, linePaint)
                y += 22f
            }

            if (invoice.invoiceType == "MEMBERSHIP") {
                drawItemRow(
                    label = "${invoice.ambulanceTitle} Membership Pass",
                    detail = invoice.hospitalName,
                    amountText = "Rs. ${invoice.totalAmount}"
                )
            } else {
                drawItemRow(
                    label = "${invoice.ambulanceTitle} — Base Dispatch Fare",
                    detail = "GPS-routed emergency transport (${invoice.city})",
                    amountText = "Rs. ${invoice.originalBaseFare}"
                )

                if (invoice.ambulanceDiscount > 0) {
                    drawItemRow(
                        label = "Membership Discount Applied",
                        detail = invoice.discountLabel.ifBlank { invoice.planName },
                        amountText = "- Rs. ${invoice.ambulanceDiscount}"
                    )
                }

                if (invoice.includeNurse) {
                    drawItemRow(
                        label = "Special On-Board Nurse",
                        detail = if (invoice.nurseCharge == 0) "Covered under ${invoice.planName} Free Quota" else "Member / Standard on-board care rate",
                        amountText = if (invoice.nurseCharge == 0) "FREE (Rs. 0)" else "Rs. ${invoice.nurseCharge}"
                    )
                }

                if (invoice.includePriorityBed) {
                    drawItemRow(
                        label = "Priority Hospital Admission Bed",
                        detail = if (invoice.priorityBedCharge == 0) "Covered under ${invoice.planName} Free Quota" else "Pre-reserved zero-queue admission",
                        amountText = if (invoice.priorityBedCharge == 0) "FREE (Rs. 0)" else "Rs. ${invoice.priorityBedCharge}"
                    )
                }

                if (invoice.includeCriticalDoctor) {
                    drawItemRow(
                        label = "Critical Patient — Emergency Doctor On-Board",
                        detail = "Mandatory emergency physician dispatch fee (${invoice.planName} priority rate)",
                        amountText = "Rs. ${invoice.doctorCharge}"
                    )
                }
            }

            // 4. Black Total Box
            y += 8f
            c.drawRoundRect(42f, y, 553f, y + 66f, 14f, 14f, blackFill)
            c.drawText(
                if (invoice.isPaid) "TOTAL AMOUNT PAID" else "NET AMOUNT PAYABLE",
                60f,
                y + 28f,
                whiteSub
            )
            c.drawText(
                if (invoice.isPaid) "Settled in full — Thank you" else "Zero paid during emergency • Due within ${invoice.dueWindowHours}h",
                60f,
                y + 48f,
                whiteSub
            )
            c.drawText("Rs. ${invoice.totalAmount}", 535f, y + 42f, totalBigRight)

            // 5. Legal, Late Surcharge & Recovery Enforcement Footer
            val footerY = 716f
            val legalSmall = Paint(mutedPaint).apply { textSize = 9.5f }
            c.drawLine(42f, footerY, 553f, footerY, linePaint)
            c.drawText("RapidMed Settlement, Overdue Surcharge & Legal Enforcement Terms", 42f, footerY + 18f, headingPaint.apply { textSize = 10.5f })
            c.drawText(
                "1. Verified Binding: Digitally issued to OTP-verified mobile ${user.phoneNumber}. Must be settled within ${invoice.dueWindowHours} hours.",
                42f,
                footerY + 34f,
                legalSmall
            )
            c.drawText(
                "2. Overdue Surcharge: Unpaid balances past the ${invoice.dueWindowHours}-hour due window incur Rs. 350 for every 15-minute delay until paid in full.",
                42f,
                footerY + 48f,
                legalSmall
            )
            c.drawText(
                "3. Legal Complaint & Litigation: Non-payment or default may lead to a formal legal complaint and civil recovery proceedings",
                42f,
                footerY + 62f,
                legalSmall
            )
            c.drawText(
                "   claiming 10x to 50x of the unpaid sum in damages, at the sole discretion of the Company. Support: ${SupportConfig.SUPPORT_EMAIL}",
                42f,
                footerY + 76f,
                legalSmall
            )

            doc.finishPage(page)

            // Save to public Downloads/RapidMed/ via MediaStore on Android 10+ (Zero permissions needed!)
            val savedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/RapidMed")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        doc.writeTo(out)
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                uri
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                val outFile = File(dir, fileName)
                FileOutputStream(outFile).use { out ->
                    doc.writeTo(out)
                }
                Uri.fromFile(outFile)
            }

            PdfExportResult(
                success = savedUri != null,
                fileName = fileName,
                uri = savedUri,
                message = if (savedUri != null) "Saved to Downloads/RapidMed/$fileName" else "Could not create PDF file"
            )
        } catch (e: Exception) {
            PdfExportResult(
                success = false,
                fileName = fileName,
                uri = null,
                message = "PDF error: ${e.message ?: "Unable to save"}"
            )
        } finally {
            doc.close()
        }
    }

    fun openPdfUri(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Open RapidMed Bill PDF"))
        } catch (_: Exception) {
            // Saved successfully in Downloads even if no PDF viewer installed
        }
    }
}
