package com.example.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

object ReportExporter {

    private const val PAGE_WIDTH = 595 // A4 points at 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f

    // Neutralize Excel formula injection (CWE-1236) on untrusted cell values
    private fun csvCell(value: String): String {
        val trimmed = value.replace("\r", " ").replace("\n", " ")
        val neutralized = if (trimmed.isNotEmpty() && trimmed[0] in listOf('=', '+', '-', '@', '\t')) {
            "'$trimmed"
        } else {
            trimmed
        }
        return "\"${neutralized.replace("\"", "\"\"")}\""
    }

    suspend fun exportEmployeesCsvToUri(
        context: Context,
        uri: Uri,
        employees: List<Employee>,
        attendanceByEmployee: Map<String, Pair<Int, Int>>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sb = StringBuilder()
            // UTF-8 BOM so Microsoft Excel detects Unicode properly
            sb.append('\uFEFF')
            sb.appendLine(
                listOf(
                    "Employee ID", "Full Name", "Gender", "Age", "Date of Birth",
                    "Mobile", "Email", "Address", "Joining Date", "Job Position / Duty Type",
                    "Status", "Total Duty Days (ON)", "Total Absent Days (OFF)", "Attendance %", "Notes"
                ).joinToString(",") { csvCell(it) }
            )
            employees.forEach { emp ->
                val (present, absent) = attendanceByEmployee[emp.id] ?: (0 to 0)
                val pct = DateUtils.formatPercent(DateUtils.percent(present, present + absent))
                sb.appendLine(
                    listOf(
                        emp.employeeCode,
                        emp.fullName,
                        emp.genderEnum.displayLabel,
                        emp.age.toString(),
                        emp.dateOfBirth,
                        emp.mobile,
                        emp.email,
                        emp.address,
                        emp.joiningDate,
                        emp.dutyType,
                        if (emp.archived) "Archived" else "Active",
                        present.toString(),
                        absent.toString(),
                        pct,
                        emp.notes
                    ).joinToString(",") { csvCell(it) }
                )
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(sb.toString().toByteArray(StandardCharsets.UTF_8))
                out.flush()
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open destination file."))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportAttendancePdfToUri(
        context: Context,
        uri: Uri,
        title: String,
        subtitle: String,
        summaryLines: List<Pair<String, String>>,
        rows: List<List<String>>,
        headers: List<String>,
        columnWeights: List<Float>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val pdf = buildPdfDocument(title, subtitle, summaryLines, rows, headers, columnWeights)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                pdf.writeTo(out)
                out.flush()
            } ?: run {
                pdf.close()
                return@withContext Result.failure(IllegalStateException("Unable to write PDF file."))
            }
            pdf.close()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun printAttendanceReport(
        context: Context,
        jobName: String,
        title: String,
        subtitle: String,
        summaryLines: List<Pair<String, String>>,
        rows: List<List<String>>,
        headers: List<String>,
        columnWeights: List<Float>,
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            private var pdf: PdfDocument? = null

            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                pdf?.close()
                pdf = buildPdfDocument(title, subtitle, summaryLines, rows, headers, columnWeights)
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(pdf?.pages?.size ?: 1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                val doc = pdf
                if (doc == null || destination == null) {
                    callback?.onWriteFailed("Report document could not be created.")
                    return
                }
                try {
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.localizedMessage ?: "Print write error.")
                }
            }

            override fun onFinish() {
                pdf?.close()
                pdf = null
            }
        }
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    private fun buildPdfDocument(
        title: String,
        subtitle: String,
        summaryLines: List<Pair<String, String>>,
        rows: List<List<String>>,
        headers: List<String>,
        columnWeights: List<Float>,
    ): PdfDocument {
        val pdf = PdfDocument()
        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#091021") }
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D4AF37") }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.7f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 10f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 8.5f
        }
        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#059669")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#DC2626")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val contentWidth = PAGE_WIDTH - MARGIN * 2
        val totalWeight = columnWeights.sum().coerceAtLeast(1f)
        val colWidths = columnWeights.map { (it / totalWeight) * contentWidth }

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas

        fun drawHeaderAndFooter(firstPage: Boolean): Float {
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), if (firstPage) 86f else 54f, navyPaint)
            canvas.drawRect(0f, if (firstPage) 83f else 51f, PAGE_WIDTH.toFloat(), if (firstPage) 86f else 54f, goldPaint)
            canvas.drawText(title, MARGIN, if (firstPage) 38f else 30f, titlePaint)
            canvas.drawText(subtitle, MARGIN, if (firstPage) 58f else 44f, subPaint)
            val generated = "Generated ${DateUtils.currentTimestampLabel()}  •  Page $pageNumber"
            canvas.drawText(generated, MARGIN, PAGE_HEIGHT - 16f, subPaint.apply { color = Color.parseColor("#64748B") })
            subPaint.color = Color.parseColor("#CBD5E1")
            return if (firstPage) 104f else 72f
        }

        var y = drawHeaderAndFooter(firstPage = true)

        if (summaryLines.isNotEmpty()) {
            val boxW = (contentWidth - (summaryLines.size - 1) * 8f) / summaryLines.size.coerceAtLeast(1)
            summaryLines.forEachIndexed { idx, (k, v) ->
                val left = MARGIN + idx * (boxW + 8f)
                val rect = RectF(left, y, left + boxW, y + 48f)
                canvas.drawRoundRect(rect, 6f, 6f, cardPaint)
                canvas.drawText(k.uppercase(), left + 10f, y + 18f, labelPaint)
                canvas.drawText(v, left + 10f, y + 36f, valPaint)
            }
            y += 66f
        }

        fun drawTableHeader(startY: Float): Float {
            canvas.drawRect(MARGIN, startY, PAGE_WIDTH - MARGIN, startY + 24f, navyPaint)
            var x = MARGIN + 6f
            headers.forEachIndexed { idx, h ->
                canvas.drawText(h, x, startY + 15f, headerPaint)
                x += colWidths.getOrElse(idx) { 60f }
            }
            return startY + 24f
        }

        y = drawTableHeader(y)

        if (rows.isEmpty()) {
            canvas.drawText("No attendance records matched the selected filter.", MARGIN + 8f, y + 24f, cellPaint)
        } else {
            rows.forEachIndexed { rowIdx, row ->
                if (y + 22f > PAGE_HEIGHT - 40f) {
                    pdf.finishPage(page)
                    pageNumber++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                    canvas = page.canvas
                    y = drawHeaderAndFooter(firstPage = false)
                    y = drawTableHeader(y)
                }
                if (rowIdx % 2 == 1) {
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, stripePaint)
                }
                var x = MARGIN + 6f
                row.forEachIndexed { colIdx, text ->
                    val maxChars = ((colWidths.getOrElse(colIdx) { 60f } - 8f) / 4.8f).toInt().coerceAtLeast(4)
                    val safeText = if (text.length > maxChars) text.take(maxChars - 1) + "…" else text
                    val p = when {
                        safeText.equals("ON", ignoreCase = true) || safeText.equals("Present", ignoreCase = true) -> onPaint
                        safeText.equals("OFF", ignoreCase = true) || safeText.equals("Absent", ignoreCase = true) -> offPaint
                        else -> cellPaint
                    }
                    canvas.drawText(safeText, x, y + 13.5f, p)
                    x += colWidths.getOrElse(colIdx) { 60f }
                }
                canvas.drawLine(MARGIN, y + 20f, PAGE_WIDTH - MARGIN, y + 20f, linePaint)
                y += 20f
            }
        }

        pdf.finishPage(page)
        return pdf
    }

    suspend fun exportBackupJsonToUri(
        context: Context,
        uri: Uri,
        settings: OwnerSettings?,
        employees: List<Employee>,
        attendanceRecords: List<AttendanceRecord>,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("app", "Duty Attendance 2027")
                put("schemaVersion", 1)
                put("exportedAt", DateUtils.currentTimestampLabel())
                settings?.let { s ->
                    put("settings", JSONObject().apply {
                        put("organizationName", s.organizationName)
                        put("darkThemeEnabled", s.darkThemeEnabled)
                        put("employeeSeq", s.employeeSeq)
                        put("customHolidays", JSONArray(s.customHolidays))
                    })
                }
                val empArr = JSONArray()
                employees.forEach { e ->
                    empArr.put(JSONObject().apply {
                        put("docId", e.id)
                        put("employeeCode", e.employeeCode)
                        put("fullName", e.fullName)
                        put("age", e.age)
                        put("dateOfBirth", e.dateOfBirth)
                        put("gender", e.gender)
                        put("mobile", e.mobile)
                        put("email", e.email)
                        put("address", e.address)
                        put("joiningDate", e.joiningDate)
                        put("dutyType", e.dutyType)
                        put("notes", e.notes)
                        put("photoData", e.photoData)
                        put("archived", e.archived)
                    })
                }
                put("employees", empArr)

                val attArr = JSONArray()
                attendanceRecords.forEach { a ->
                    attArr.put(JSONObject().apply {
                        put("employeeId", a.employeeId)
                        put("employeeCode", a.employeeCode)
                        put("employeeName", a.employeeName)
                        put("dateKey", a.dateKey)
                        put("status", a.status)
                        put("markedTimeLabel", a.markedTimeLabel)
                        put("note", a.note)
                        put("revisionCount", a.revisionCount)
                    })
                }
                put("attendance", attArr)
            }

            context.contentResolver.openOutputStream(uri)?.use { out: OutputStream ->
                out.write(root.toString(2).toByteArray(StandardCharsets.UTF_8))
                out.flush()
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open backup destination."))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun parseBackupPreview(context: Context, uri: Uri): Result<BackupPreview> =
        withContext(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader(StandardCharsets.UTF_8)?.use {
                    it.readText()
                } ?: return@withContext Result.failure(IllegalStateException("Unable to read backup file."))
                val root = JSONObject(text)
                val empArr = root.optJSONArray("employees") ?: JSONArray()
                val attArr = root.optJSONArray("attendance") ?: JSONArray()
                val exportedAt = root.optString("exportedAt", "Unknown date")
                Result.success(
                    BackupPreview(
                        jsonContent = text,
                        employeeCount = empArr.length(),
                        attendanceCount = attArr.length(),
                        exportedAtLabel = exportedAt
                    )
                )
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Invalid backup JSON file: ${e.localizedMessage}"))
            }
        }
}
