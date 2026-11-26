package com.rojasdev.apprecconproject.data.export

import java.io.OutputStream
import java.math.BigDecimal
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Cell look; the enum ordinal is the index of its `cellXfs` entry in [stylesXml]. */
enum class XStyle { Normal, Bold, Title, Header, Kg, Money, TotalLabel, TotalKg, TotalMoney, Muted }

/** [value] is a String, a Number or null (empty styled cell). */
data class XCell(val value: Any?, val style: XStyle = XStyle.Normal)

class XSheet(
    val name: String,
    val rows: List<List<XCell?>>,
    val widths: List<Double> = emptyList(),
    /** A1-style ranges such as "A1:C1". */
    val merges: List<String> = emptyList()
)

/** "A", "Z", "AA"… for a zero-based column. */
internal fun columnName(index: Int): String {
    var n = index
    val sb = StringBuilder()
    do {
        sb.append('A' + n % 26)
        n = n / 26 - 1
    } while (n >= 0)
    return sb.reverse().toString()
}

/** "A1" for zero-based column and row. */
internal fun cellRef(col: Int, row: Int) = columnName(col) + (row + 1)

internal fun escapeXml(text: String): String = buildString {
    text.forEach { c ->
        when {
            c == '&' -> append("&amp;")
            c == '<' -> append("&lt;")
            c == '>' -> append("&gt;")
            c == '"' -> append("&quot;")
            c == '\'' -> append("&apos;")
            c < ' ' && c != '\t' && c != '\n' && c != '\r' -> Unit // illegal in XML 1.0
            else -> append(c)
        }
    }
}

/** Excel limits sheet names to 31 characters and forbids : \ / ? * [ ]. */
internal fun safeSheetName(name: String) = name.replace(Regex("[:\\\\/?*\\[\\]]"), " ").take(31)

internal fun sheetXml(sheet: XSheet): String = buildString {
    append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
    append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">")
    if (sheet.widths.isNotEmpty()) {
        append("<cols>")
        sheet.widths.forEachIndexed { i, w -> append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$w\" customWidth=\"1\"/>") }
        append("</cols>")
    }
    append("<sheetData>")
    sheet.rows.forEachIndexed { r, row ->
        append("<row r=\"${r + 1}\">")
        row.forEachIndexed { c, cell ->
            if (cell == null) return@forEachIndexed
            val ref = cellRef(c, r)
            val s = cell.style.ordinal
            when (val v = cell.value) {
                null -> append("<c r=\"$ref\" s=\"$s\"/>")
                is Number -> {
                    val d = v.toDouble().takeIf { it.isFinite() } ?: 0.0
                    append("<c r=\"$ref\" s=\"$s\"><v>${BigDecimal.valueOf(d).stripTrailingZeros().toPlainString()}</v></c>")
                }
                else -> append("<c r=\"$ref\" s=\"$s\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escapeXml(v.toString())}</t></is></c>")
            }
        }
        append("</row>")
    }
    append("</sheetData>")
    if (sheet.merges.isNotEmpty()) {
        append("<mergeCells count=\"${sheet.merges.size}\">")
        sheet.merges.forEach { append("<mergeCell ref=\"$it\"/>") }
        append("</mergeCells>")
    }
    append("</worksheet>")
}

private const val DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
private const val MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
private const val REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"

// Fonts: 0 normal, 1 bold, 2 bold 14, 3 bold white, 4 grey. Fills: 0 none, 1 gray125 (required), 2 green, 3 yellow.
// Number formats: 164 "#,##0.0", 165 "$" #,##0.
private fun stylesXml(): String {
    fun xf(font: Int, fill: Int, numFmt: Int = 0, center: Boolean = false) =
        "<xf numFmtId=\"$numFmt\" fontId=\"$font\" fillId=\"$fill\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"" +
            (if (numFmt != 0) " applyNumberFormat=\"1\"" else "") +
            (if (center) " applyAlignment=\"1\"><alignment horizontal=\"center\" vertical=\"center\" wrapText=\"1\"/></xf>" else "/>")
    val xfs = listOf(
        xf(0, 0), // Normal
        xf(1, 0), // Bold
        xf(2, 0), // Title
        xf(3, 2, center = true), // Header
        xf(0, 0, 164), // Kg
        xf(0, 0, 165), // Money
        xf(1, 3), // TotalLabel
        xf(1, 3, 164), // TotalKg
        xf(1, 3, 165), // TotalMoney
        xf(4, 0) // Muted
    )
    check(xfs.size == XStyle.entries.size)
    return DECL + "<styleSheet xmlns=\"$MAIN_NS\">" +
        "<numFmts count=\"2\"><numFmt numFmtId=\"164\" formatCode=\"#,##0.0\"/><numFmt numFmtId=\"165\" formatCode=\"&quot;$&quot;\\ #,##0\"/></numFmts>" +
        "<fonts count=\"5\">" +
        "<font><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
        "<font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font>" +
        "<font><b/><sz val=\"14\"/><color rgb=\"FF065C19\"/><name val=\"Calibri\"/></font>" +
        "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font>" +
        "<font><i/><sz val=\"10\"/><color rgb=\"FF475569\"/><name val=\"Calibri\"/></font>" +
        "</fonts>" +
        "<fills count=\"4\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>" +
        "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF065C19\"/><bgColor indexed=\"64\"/></patternFill></fill>" +
        "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FFFACC15\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>" +
        "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>" +
        "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
        "<cellXfs count=\"${xfs.size}\">${xfs.joinToString("")}</cellXfs>" +
        "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
        "</styleSheet>"
}

/** Minimal dependency-free .xlsx writer (sheets of typed cells, inline strings, a few styles). */
object XlsxWriter {
    fun write(sheets: List<XSheet>, out: OutputStream) {
        val zip = ZipOutputStream(out)
        fun entry(name: String, content: String) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        val names = sheets.map { safeSheetName(it.name) }
        entry(
            "[Content_Types].xml",
            DECL + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
                sheets.indices.joinToString("") {
                    "<Override PartName=\"/xl/worksheets/sheet${it + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                } + "</Types>"
        )
        entry(
            "_rels/.rels",
            DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                "<Relationship Id=\"rId1\" Type=\"$REL_NS/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"
        )
        entry(
            "xl/workbook.xml",
            DECL + "<workbook xmlns=\"$MAIN_NS\" xmlns:r=\"$REL_NS\"><sheets>" +
                names.mapIndexed { i, n -> "<sheet name=\"${escapeXml(n)}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>" }.joinToString("") +
                "</sheets></workbook>"
        )
        entry(
            "xl/_rels/workbook.xml.rels",
            DECL + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
                sheets.indices.joinToString("") {
                    "<Relationship Id=\"rId${it + 1}\" Type=\"$REL_NS/worksheet\" Target=\"worksheets/sheet${it + 1}.xml\"/>"
                } +
                "<Relationship Id=\"rId${sheets.size + 1}\" Type=\"$REL_NS/styles\" Target=\"styles.xml\"/></Relationships>"
        )
        entry("xl/styles.xml", stylesXml())
        sheets.forEachIndexed { i, s -> entry("xl/worksheets/sheet${i + 1}.xml", sheetXml(s)) }
        zip.finish() // the caller owns and closes [out]
    }
}
