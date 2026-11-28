package com.rojasdev.apprecconproject.data.export

import java.io.OutputStream
import java.math.BigDecimal
import java.util.IdentityHashMap
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Cell font; colors are "RRGGBB" (null = the theme's default). The family is always Calibri: Excel cannot embed fonts. */
data class XFont(val bold: Boolean = false, val italic: Boolean = false, val size: Int = 11, val color: String? = null)

/** Number formats; ids below 164 are built in. */
enum class XNum(val id: Int, val code: String?) {
    General(0, null),
    Kg(164, "#,##0.0"),
    Money(165, "\"$\" #,##0"),
    KgUnit(166, "#,##0.0\" kg\"")
}

enum class XAlign(val xml: String) { Left("left"), Center("center"), Right("right") }

/**
 * Cell look. [fill] is "RRGGBB" or null; [border] is a thin #E3E3E3 box. Equal styles share one `cellXfs` entry
 * (see [XStyleTable]); every non-default style is vertically centred.
 */
data class XStyle(
    val font: XFont = XFont(),
    val fill: String? = null,
    val num: XNum = XNum.General,
    val align: XAlign? = null,
    val border: Boolean = false,
    val wrap: Boolean = false,
    val indent: Int = 0
) {
    companion object {
        val Normal = XStyle()
        val Bold = XStyle(font = XFont(bold = true))
        val Title = XStyle(font = XFont(bold = true, size = 14, color = "0F172A"))
        val Kg = XStyle(num = XNum.Kg)
        val Money = XStyle(num = XNum.Money)
        val Muted = XStyle(font = XFont(size = 10, color = "475569"))
    }
}

/** [value] is a String, a Number or null (empty styled cell). */
data class XCell(val value: Any?, val style: XStyle = XStyle.Normal)

/**
 * A PNG placed with its top-left corner at the cell ([col], [row]) (zero-based), [widthPx] x [heightPx] on screen,
 * turned [rotationDeg] degrees (negative = counter-clockwise).
 */
class XImage(
    val png: ByteArray,
    val col: Int,
    val row: Int,
    val widthPx: Int,
    val heightPx: Int,
    val rotationDeg: Int = 0,
    /** Shift from the cell corner, in pixels. */
    val offsetXPx: Int = 0,
    val offsetYPx: Int = 0
)

class XSheet(
    val name: String,
    val rows: List<List<XCell?>>,
    val widths: List<Double> = emptyList(),
    /** A1-style ranges such as "A1:C1". */
    val merges: List<String> = emptyList(),
    /** Zero-based row to height in points. */
    val rowHeights: Map<Int, Double> = emptyMap(),
    val images: List<XImage> = emptyList()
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

private const val DECL = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
private const val MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"
private const val REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"
private const val PKG_REL_NS = "http://schemas.openxmlformats.org/package/2006/relationships"
private const val EMU_PER_PX = 9525

/** Collects the distinct [XStyle]s of a workbook; index 0 is always [XStyle.Normal], the default `xf`. */
internal class XStyleTable {
    private val styles = mutableListOf(XStyle.Normal)

    fun index(style: XStyle): Int = styles.indexOf(style).takeIf { it >= 0 } ?: styles.size.also { styles += style }

    fun xml(): String {
        val fonts = styles.map { it.font }.distinct()
        val fills = styles.mapNotNull { it.fill }.distinct()
        val nums = styles.map { it.num }.filter { it.code != null }.distinct()
        fun font(f: XFont) = "<font>" + (if (f.bold) "<b/>" else "") + (if (f.italic) "<i/>" else "") +
            "<sz val=\"${f.size}\"/>" + (f.color?.let { "<color rgb=\"FF$it\"/>" } ?: "") + "<name val=\"Calibri\"/></font>"
        fun xf(s: XStyle) =
            "<xf numFmtId=\"${s.num.id}\" fontId=\"${fonts.indexOf(s.font)}\" fillId=\"${s.fill?.let { fills.indexOf(it) + 2 } ?: 0}\" " +
                "borderId=\"${if (s.border) 1 else 0}\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\"" +
                (if (s.num != XNum.General) " applyNumberFormat=\"1\"" else "") +
                (if (s == XStyle.Normal) "/>" else
                    " applyAlignment=\"1\"><alignment vertical=\"center\"" + (s.align?.let { " horizontal=\"${it.xml}\"" } ?: "") +
                        (if (s.wrap) " wrapText=\"1\"" else "") + (if (s.indent > 0) " indent=\"${s.indent}\"" else "") + "/></xf>")
        val edge = { tag: String -> "<$tag style=\"thin\"><color rgb=\"FFE3E3E3\"/></$tag>" }
        return DECL + "<styleSheet xmlns=\"$MAIN_NS\">" +
            (if (nums.isEmpty()) "" else "<numFmts count=\"${nums.size}\">" +
                nums.joinToString("") { "<numFmt numFmtId=\"${it.id}\" formatCode=\"${escapeXml(it.code!!)}\"/>" } + "</numFmts>") +
            "<fonts count=\"${fonts.size}\">${fonts.joinToString("") { font(it) }}</fonts>" +
            "<fills count=\"${fills.size + 2}\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>" +
            fills.joinToString("") { "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF$it\"/><bgColor indexed=\"64\"/></patternFill></fill>" } + "</fills>" +
            "<borders count=\"2\"><border><left/><right/><top/><bottom/><diagonal/></border>" +
            "<border>${edge("left")}${edge("right")}${edge("top")}${edge("bottom")}<diagonal/></border></borders>" +
            "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>" +
            "<cellXfs count=\"${styles.size}\">${styles.joinToString("") { xf(it) }}</cellXfs>" +
            "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>" +
            "</styleSheet>"
    }
}

/** [drawingRid] is the id of the sheet's relationship to its drawing, when it has images. */
internal fun sheetXml(sheet: XSheet, table: XStyleTable = XStyleTable(), drawingRid: String? = null): String = buildString {
    append(DECL)
    append("<worksheet xmlns=\"$MAIN_NS\" xmlns:r=\"$REL_NS\">")
    if (sheet.widths.isNotEmpty()) {
        append("<cols>")
        sheet.widths.forEachIndexed { i, w -> append("<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"$w\" customWidth=\"1\"/>") }
        append("</cols>")
    }
    append("<sheetData>")
    sheet.rows.forEachIndexed { r, row ->
        append("<row r=\"${r + 1}\"")
        sheet.rowHeights[r]?.let { append(" ht=\"$it\" customHeight=\"1\"") }
        append(">")
        row.forEachIndexed { c, cell ->
            if (cell == null) return@forEachIndexed
            val ref = cellRef(c, r)
            val s = table.index(cell.style)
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
    if (drawingRid != null) append("<drawing r:id=\"$drawingRid\"/>")
    append("</worksheet>")
}

/** The drawing part; [rids] gives each image its relationship id (same order as [images]). */
private fun drawingXml(images: List<XImage>, rids: List<String>): String = buildString {
    append(DECL)
    append("<xdr:wsDr xmlns:xdr=\"http://schemas.openxmlformats.org/drawingml/2006/spreadsheetDrawing\" xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" xmlns:r=\"$REL_NS\">")
    images.forEachIndexed { i, img ->
        val cx = img.widthPx * EMU_PER_PX
        val cy = img.heightPx * EMU_PER_PX
        val rot = ((img.rotationDeg % 360) + 360) % 360
        append("<xdr:oneCellAnchor><xdr:from><xdr:col>${img.col}</xdr:col><xdr:colOff>${img.offsetXPx * EMU_PER_PX}</xdr:colOff><xdr:row>${img.row}</xdr:row><xdr:rowOff>${img.offsetYPx * EMU_PER_PX}</xdr:rowOff></xdr:from>")
        append("<xdr:ext cx=\"$cx\" cy=\"$cy\"/>")
        append("<xdr:pic><xdr:nvPicPr><xdr:cNvPr id=\"${i + 2}\" name=\"Picture ${i + 1}\"/><xdr:cNvPicPr><a:picLocks noChangeAspect=\"1\"/></xdr:cNvPicPr></xdr:nvPicPr>")
        append("<xdr:blipFill><a:blip r:embed=\"${rids[i]}\"/><a:stretch><a:fillRect/></a:stretch></xdr:blipFill>")
        append("<xdr:spPr><a:xfrm${if (rot != 0) " rot=\"${rot * 60000}\"" else ""}><a:off x=\"0\" y=\"0\"/><a:ext cx=\"$cx\" cy=\"$cy\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></xdr:spPr>")
        append("</xdr:pic><xdr:clientData/></xdr:oneCellAnchor>")
    }
    append("</xdr:wsDr>")
}

private fun relationships(vararg rels: Triple<String, String, String>) =
    DECL + "<Relationships xmlns=\"$PKG_REL_NS\">" +
        rels.joinToString("") { (id, type, target) -> "<Relationship Id=\"$id\" Type=\"$REL_NS/$type\" Target=\"$target\"/>" } + "</Relationships>"

/** Minimal dependency-free .xlsx writer (sheets of typed cells, inline strings, styles, merged cells and PNG images). */
object XlsxWriter {
    fun write(sheets: List<XSheet>, out: OutputStream) {
        val zip = ZipOutputStream(out)
        fun entry(name: String, content: ByteArray) {
            zip.putNextEntry(ZipEntry(name))
            zip.write(content)
            zip.closeEntry()
        }
        fun entry(name: String, content: String) = entry(name, content.toByteArray(Charsets.UTF_8))

        val names = sheets.map { safeSheetName(it.name) }
        val table = XStyleTable()
        val withImages = sheets.indices.filter { sheets[it].images.isNotEmpty() }
        val media = IdentityHashMap<ByteArray, Int>() // the same PNG bytes are stored once
        sheets.forEach { s -> s.images.forEach { media.getOrPut(it.png) { media.size + 1 } } }

        entry(
            "[Content_Types].xml",
            DECL + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
                (if (media.isEmpty()) "" else "<Default Extension=\"png\" ContentType=\"image/png\"/>") +
                "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
                "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>" +
                sheets.indices.joinToString("") {
                    "<Override PartName=\"/xl/worksheets/sheet${it + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                } +
                withImages.joinToString("") {
                    "<Override PartName=\"/xl/drawings/drawing${it + 1}.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.drawing+xml\"/>"
                } + "</Types>"
        )
        entry("_rels/.rels", relationships(Triple("rId1", "officeDocument", "xl/workbook.xml")))
        entry(
            "xl/workbook.xml",
            DECL + "<workbook xmlns=\"$MAIN_NS\" xmlns:r=\"$REL_NS\"><sheets>" +
                names.mapIndexed { i, n -> "<sheet name=\"${escapeXml(n)}\" sheetId=\"${i + 1}\" r:id=\"rId${i + 1}\"/>" }.joinToString("") +
                "</sheets></workbook>"
        )
        entry(
            "xl/_rels/workbook.xml.rels",
            relationships(
                *sheets.indices.map { Triple("rId${it + 1}", "worksheet", "worksheets/sheet${it + 1}.xml") }.toTypedArray(),
                Triple("rId${sheets.size + 1}", "styles", "styles.xml")
            )
        )
        sheets.forEachIndexed { i, s -> entry("xl/worksheets/sheet${i + 1}.xml", sheetXml(s, table, if (s.images.isEmpty()) null else "rId1")) }
        entry("xl/styles.xml", table.xml()) // after the sheets: it lists the styles they used
        withImages.forEach { i ->
            val images = sheets[i].images
            val rids = images.indices.map { "rId${it + 1}" }
            entry("xl/worksheets/_rels/sheet${i + 1}.xml.rels", relationships(Triple("rId1", "drawing", "../drawings/drawing${i + 1}.xml")))
            entry("xl/drawings/drawing${i + 1}.xml", drawingXml(images, rids))
            entry(
                "xl/drawings/_rels/drawing${i + 1}.xml.rels",
                relationships(*images.mapIndexed { k, img -> Triple(rids[k], "image", "../media/image${media.getValue(img.png)}.png") }.toTypedArray())
            )
        }
        media.entries.sortedBy { it.value }.forEach { entry("xl/media/image${it.value}.png", it.key) }
        zip.finish() // the caller owns and closes [out]
    }
}
