package com.simflow.sms.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.simflow.sms.model.ContactItem
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ExcelScanResult(
    val fileName: String,
    val totalRowsRead: Int,
    val validContacts: List<ContactItem>,
    val skippedRows: Int
)

object ExcelParser {

    fun getFileName(context: Context, uri: Uri): String {
        var result = "imported_list"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) {
                result = cursor.getString(idx) ?: result
            }
        }
        return result
    }

    fun parseUri(context: Context, uri: Uri): ExcelScanResult {
        val fileName = getFileName(context, uri)
        if (fileName.endsWith(".xls", ignoreCase = true)) {
            return ExcelScanResult(fileName, 0, emptyList(), 0)
        }
        val rawRows: List<List<String>> = context.contentResolver.openInputStream(uri)?.use { stream ->
            if (fileName.endsWith(".xlsx", ignoreCase = true)) {
                parseXlsx(stream)
            } else {
                parseCsvOrTsv(stream)
            }
        } ?: emptyList()

        if (rawRows.isEmpty()) {
            return ExcelScanResult(fileName, 0, emptyList(), 0)
        }

        // Detect header row & column indices (supports aaa=CCCD, bbb=Tên, ccc=SĐT)
        val firstRow = rawRows.first()
        var cccdCol = -1
        var nameCol = -1
        var phoneCol = -1
        var noteCol = -1
        var startRow = 0

        firstRow.forEachIndexed { idx, cell ->
            val lower = cell.trim().lowercase()
            when {
                lower in listOf("aaa", "cccd", "cmnd", "mã hs", "ma hs", "id") -> cccdCol = idx
                lower in listOf("bbb", "tên", "ten", "họ tên", "ho ten", "khách hàng", "khach hang", "name", "fullname") -> nameCol = idx
                lower in listOf("ccc", "sđt", "sdt", "điện thoại", "dien thoai", "số điện thoại", "so dien thoai", "phone", "mobile", "tel") -> phoneCol = idx
                lower in listOf("ghi chú", "ghi chu", "note", "mã", "ma", "số tiền", "so tien") -> noteCol = idx
            }
        }

        val hasHeader = cccdCol >= 0 || nameCol >= 0 || phoneCol >= 0
        if (hasHeader) startRow = 1

        // Fallback column detection via phone pattern scan
        if (phoneCol == -1) {
            val sampleRows = rawRows.drop(startRow).take(15)
            val colScores = mutableMapOf<Int, Int>()
            for (r in sampleRows) {
                r.forEachIndexed { idx, value ->
                    if (extractPhonesFromCell(value).isNotEmpty()) {
                        colScores[idx] = (colScores[idx] ?: 0) + 1
                    }
                }
            }
            phoneCol = colScores.maxByOrNull { it.value }?.key ?: if (firstRow.size > 2) 2 else if (firstRow.size > 1) 1 else 0
        }
        if (nameCol == -1) {
            nameCol = when {
                phoneCol == 2 -> 1
                phoneCol == 0 && firstRow.size > 1 -> 1
                else -> 0
            }
        }
        if (cccdCol == -1 && firstRow.size >= 3 && phoneCol == 2 && nameCol == 1) {
            cccdCol = 0
        }

        val contacts = mutableListOf<ContactItem>()
        var skipped = 0
        val dataRows = rawRows.drop(startRow)

        for (row in dataRows) {
            if (row.all { it.isBlank() }) continue
            val rawPhone = row.getOrNull(phoneCol).orEmpty().trim()
            val extractedPhones = extractPhonesFromCell(rawPhone)
            if (extractedPhones.isEmpty()) {
                skipped++
                continue
            }
            // If cell has "0966...\nsố mới: 0977...", take the newest/last number (or primary)
            val normalized = extractedPhones.last()
            val rawCccd = if (cccdCol >= 0 && cccdCol != phoneCol && cccdCol != nameCol) row.getOrNull(cccdCol).orEmpty().trim() else ""
            val rawName = if (nameCol != phoneCol) row.getOrNull(nameCol).orEmpty().trim() else ""
            val note = if (noteCol >= 0 && noteCol != phoneCol && noteCol != nameCol) row.getOrNull(noteCol).orEmpty().trim() else ""
            val carrier = VietnamCarrierDetector.detectCarrier(normalized)

            contacts.add(
                ContactItem(
                    cccd = rawCccd,
                    name = rawName.ifBlank { "Khách hàng" },
                    phone = normalized,
                    normalizedPhone = normalized,
                    carrier = carrier,
                    assignedSimSlot = 1,
                    selected = true,
                    note = note
                )
            )
        }

        return ExcelScanResult(
            fileName = fileName,
            totalRowsRead = dataRows.size,
            validContacts = contacts,
            skippedRows = skipped
        )
    }

    private fun extractPhonesFromCell(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        val matches = Regex("(?:\\+?84|0)[0-9.\\-\\s]{8,13}[0-9]").findAll(raw)
        val valid = mutableListOf<String>()
        for (m in matches) {
            val norm = VietnamCarrierDetector.normalizePhone(m.value)
            if (VietnamCarrierDetector.isValidVnPhone(norm)) {
                valid.add(norm)
            }
        }
        if (valid.isEmpty()) {
            val fallback = VietnamCarrierDetector.normalizePhone(raw)
            if (VietnamCarrierDetector.isValidVnPhone(fallback)) valid.add(fallback)
        }
        return valid
    }

    private fun parseCsvOrTsv(stream: InputStream): List<List<String>> {
        val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
        val rows = mutableListOf<List<String>>()
        reader.forEachLine { rawLine ->
            val line = rawLine.removePrefix("\uFEFF")
            if (line.isBlank()) return@forEachLine
            val delimiter = if (line.count { it == '\t' } > line.count { it == ',' }) '\t'
            else if (line.count { it == ';' } > line.count { it == ',' }) ';'
            else ','
            rows.add(splitCsvLine(line, delimiter))
        }
        return rows
    }

    private fun splitCsvLine(line: String, delimiter: Char): List<String> {
        val result = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    result.add(sb.toString().trim())
                    sb.clear()
                }
                else -> sb.append(ch)
            }
            i++
        }
        result.add(sb.toString().trim())
        return result
    }

    private fun parseXlsx(stream: InputStream): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null
        var sheet1Bytes: ByteArray? = null

        ZipInputStream(stream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                when {
                    name == "xl/sharedStrings.xml" -> sharedStringsBytes = zis.readBytes()
                    name == "xl/worksheets/sheet1.xml" -> sheet1Bytes = zis.readBytes()
                    name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") && firstSheetBytes == null -> {
                        firstSheetBytes = zis.readBytes()
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val targetSheet = sheet1Bytes ?: firstSheetBytes ?: return emptyList()
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) } ?: emptyList()
        return parseSheetXml(targetSheet, sharedStrings)
    }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var event = parser.eventType
        var insideSi = false
        var current = StringBuilder()

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == "si") {
                        insideSi = true
                        current = StringBuilder()
                    } else if (insideSi && parser.name == "t") {
                        current.append(parser.nextText())
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        list.add(current.toString())
                        insideSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseSheetXml(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow = mutableListOf<String>()
        var cellType = ""
        var cellRef = ""
        var colIndex = 0
        var insideCell = false
        var cellValue = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = mutableListOf()
                            colIndex = 0
                        }
                        "c" -> {
                            insideCell = true
                            cellType = parser.getAttributeValue(null, "t") ?: ""
                            cellRef = parser.getAttributeValue(null, "r") ?: ""
                            val targetCol = colRefToIndex(cellRef)
                            if (targetCol >= 0) {
                                while (currentRow.size < targetCol) currentRow.add("")
                                colIndex = targetCol
                            }
                            cellValue = ""
                        }
                        "v" -> if (insideCell) {
                            val raw = parser.nextText()
                            cellValue = if (cellType == "s") {
                                sharedStrings.getOrElse(raw.toIntOrNull() ?: -1) { "" }
                            } else {
                                // Clean Excel numeric scientific notation on integer phone cells if needed
                                formatNumericCell(raw)
                            }
                        }
                        "t" -> if (insideCell && cellType == "inlineStr") {
                            cellValue = parser.nextText()
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "c" -> {
                            if (colIndex == currentRow.size) currentRow.add(cellValue)
                            else if (colIndex < currentRow.size) currentRow[colIndex] = cellValue
                            colIndex++
                            insideCell = false
                        }
                        "row" -> {
                            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow)
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun colRefToIndex(ref: String): Int {
        val letters = ref.takeWhile { it.isLetter() }.uppercase()
        if (letters.isEmpty()) return -1
        var index = 0
        for (ch in letters) {
            index = index * 26 + (ch - 'A' + 1)
        }
        return index - 1
    }

    private fun formatNumericCell(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.contains('E', ignoreCase = true)) {
            return runCatching { java.math.BigDecimal(trimmed).toPlainString() }.getOrDefault(trimmed)
        }
        if (trimmed.endsWith(".0")) return trimmed.dropLast(2)
        return trimmed
    }

    /**
     * Writes a valid, Excel-compatible .xlsx file using pure Android ZIP + XML.
     */
    fun exportXlsx(output: OutputStream, headers: List<String>, rows: List<List<String>>) {
        val allRows = listOf(headers) + rows
        val sheetXml = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
            allRows.forEachIndexed { rIdx, row ->
                append("""<row r="${rIdx + 1}">""")
                row.forEachIndexed { cIdx, cell ->
                    val ref = "${indexToColRef(cIdx)}${rIdx + 1}"
                    val escaped = escapeXml(cell)
                    append("""<c r="$ref" t="inlineStr"><is><t>$escaped</t></is></c>""")
                }
                append("</row>")
            }
            append("</sheetData></worksheet>")
        }

        ZipOutputStream(output).use { zos ->
            fun writeEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            writeEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
                  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
                </Types>""".trimIndent()
            )
            writeEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
                </Relationships>""".trimIndent()
            )
            writeEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
                  <sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets>
                </workbook>""".trimIndent()
            )
            writeEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
                </Relationships>""".trimIndent()
            )
            writeEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    private fun indexToColRef(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.toString()
    }

    private fun escapeXml(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }
}
