package vn.botnhacviec.expense.utils;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Ghi tệp .xlsx tối thiểu, không cần thư viện ngoài. Chữ luôn ghi dạng chuỗi nên Excel không hiểu nhầm
 * nội dung bắt đầu bằng = + - @ là công thức.
 */
public final class XlsxWriter {
    private XlsxWriter() {}

    /** Ô tiêu đề (chữ đậm). */
    public record Head(String text) {}
    /** Một sheet. Giá trị ô: String, Long/Integer (định dạng 1.234.567), LocalDate, Head, null. */
    public record Sheet(String name, List<List<Object>> rows, int[] widths) {}

    private static final int STYLE_MONEY = 1, STYLE_DATE = 2, STYLE_HEAD = 3;
    private static final LocalDate EPOCH = LocalDate.of(1899, 12, 30);

    public static void write(List<Sheet> sheets, OutputStream out) throws IOException {
        try (var zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            part(zip, "[Content_Types].xml", contentTypes(sheets.size()));
            part(zip, "_rels/.rels", """
                    <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                    <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">\
                    <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>\
                    </Relationships>""");
            part(zip, "xl/workbook.xml", workbook(sheets));
            part(zip, "xl/_rels/workbook.xml.rels", workbookRels(sheets.size()));
            part(zip, "xl/styles.xml", STYLES);
            for (int i = 0; i < sheets.size(); i++) part(zip, "xl/worksheets/sheet" + (i + 1) + ".xml", sheet(sheets.get(i)));
        }
    }

    private static void part(ZipOutputStream zip, String name, String xml) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(xml.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String contentTypes(int n) {
        var sb = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">\
                <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>\
                <Default Extension="xml" ContentType="application/xml"/>\
                <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>\
                <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""");
        for (int i = 1; i <= n; i++)
            sb.append("<Override PartName=\"/xl/worksheets/sheet").append(i)
                    .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
        return sb.append("</Types>").toString();
    }

    private static String workbook(List<Sheet> sheets) {
        var sb = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" \
                xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>""");
        for (int i = 0; i < sheets.size(); i++)
            sb.append("<sheet name=\"").append(escape(sheets.get(i).name())).append("\" sheetId=\"").append(i + 1)
                    .append("\" r:id=\"rId").append(i + 1).append("\"/>");
        return sb.append("</sheets></workbook>").toString();
    }

    private static String workbookRels(int n) {
        var sb = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""");
        for (int i = 1; i <= n; i++)
            sb.append("<Relationship Id=\"rId").append(i)
                    .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet")
                    .append(i).append(".xml\"/>");
        sb.append("<Relationship Id=\"rId").append(n + 1)
                .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
        return sb.append("</Relationships>").toString();
    }

    private static String sheet(Sheet sheet) {
        var sb = new StringBuilder("""
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""");
        if (sheet.widths() != null && sheet.widths().length > 0) {
            sb.append("<cols>");
            for (int i = 0; i < sheet.widths().length; i++)
                sb.append("<col min=\"").append(i + 1).append("\" max=\"").append(i + 1)
                        .append("\" width=\"").append(sheet.widths()[i]).append("\" customWidth=\"1\"/>");
            sb.append("</cols>");
        }
        sb.append("<sheetData>");
        int r = 0;
        for (var row : sheet.rows()) {
            r++;
            sb.append("<row r=\"").append(r).append("\">");
            for (int c = 0; c < row.size() && c < 26; c++) {
                Object v = row.get(c);
                if (v == null) continue;
                String ref = String.valueOf((char) ('A' + c)) + r;
                switch (v) {
                    case Head h -> sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_HEAD)
                            .append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(escape(h.text())).append("</t></is></c>");
                    case LocalDate d -> sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_DATE).append("\"><v>")
                            .append(ChronoUnit.DAYS.between(EPOCH, d)).append("</v></c>");
                    case Long n -> sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_MONEY).append("\"><v>").append(n).append("</v></c>");
                    case Integer n -> sb.append("<c r=\"").append(ref).append("\" s=\"").append(STYLE_MONEY).append("\"><v>").append(n).append("</v></c>");
                    default -> sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                            .append(escape(v.toString())).append("</t></is></c>");
                }
            }
            sb.append("</row>");
        }
        return sb.append("</sheetData></worksheet>").toString();
    }

    /** Bỏ ký tự điều khiển không được phép trong XML 1.0, rồi thoát ký tự đặc biệt. */
    public static String escape(String s) {
        var sb = new StringBuilder(s.length() + 8);
        s.codePoints().forEach(cp -> {
            boolean ok = cp == 0x9 || cp == 0xA || cp == 0xD || cp >= 0x20 && cp <= 0xD7FF
                    || cp >= 0xE000 && cp <= 0xFFFD || cp >= 0x10000 && cp <= 0x10FFFF;
            if (!ok) return;
            switch (cp) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                default -> sb.appendCodePoint(cp);
            }
        });
        return sb.toString();
    }

    private static final String STYLES = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">\
            <numFmts count="2"><numFmt numFmtId="164" formatCode="dd/mm/yyyy"/><numFmt numFmtId="165" formatCode="#,##0"/></numFmts>\
            <fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><name val="Calibri"/></font></fonts>\
            <fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>\
            <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>\
            <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>\
            <cellXfs count="4">\
            <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>\
            <xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>\
            <xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/>\
            <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>\
            </cellXfs></styleSheet>""";
}
