package vn.botnhacviec.spending;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import vn.botnhacviec.expense.utils.XlsxWriter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.assertj.core.api.Assertions.assertThat;

class XlsxWriterTest {
    private static Map<String, String> unzip(byte[] bytes) throws Exception {
        var parts = new HashMap<String, String>();
        try (var zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry())
                parts.put(e.getName(), new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
        }
        return parts;
    }

    private static Document parse(String xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    @Test
    void writesWellFormedWorkbookWithTwoSheets() throws Exception {
        var out = new ByteArrayOutputStream();
        XlsxWriter.write(List.of(
                new XlsxWriter.Sheet("Giao dịch", List.of(
                        List.of(new XlsxWriter.Head("Ngày"), new XlsxWriter.Head("Số tiền")),
                        java.util.Arrays.asList(LocalDate.of(2026, 12, 17), 1234567L),
                        java.util.Arrays.asList("=HYPERLINK(\"http://x\")", null, "Phở & bún <ngon>")), new int[]{12, 16}),
                new XlsxWriter.Sheet("Tổng hợp", List.of(List.of("a", 5)), null)), out);
        var parts = unzip(out.toByteArray());
        assertThat(parts.keySet()).contains("[Content_Types].xml", "_rels/.rels", "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels", "xl/styles.xml", "xl/worksheets/sheet1.xml", "xl/worksheets/sheet2.xml");
        for (var xml : parts.values()) parse(xml);

        String sheet = parts.get("xl/worksheets/sheet1.xml");
        // 17/12/2026 = 46373 ngày kể từ 30/12/1899
        assertThat(sheet).contains("<v>46373</v>").contains("<v>1234567</v>");
        // Công thức chỉ được ghi dạng chữ, ký tự đặc biệt được thoát
        assertThat(sheet).contains("t=\"inlineStr\"").contains("=HYPERLINK(&quot;http://x&quot;)")
                .contains("Phở &amp; bún &lt;ngon&gt;").doesNotContain("<f>");
        assertThat(parts.get("xl/workbook.xml")).contains("name=\"Giao dịch\"").contains("name=\"Tổng hợp\"");
    }

    @Test
    void stripsCharactersThatBreakXml() throws Exception {
        assertThat(XlsxWriter.escape("a\u0000b\u0008c\u000bd")).isEqualTo("abcd");
        assertThat(XlsxWriter.escape("tab\tnew\nline")).isEqualTo("tab\tnew\nline");
        var out = new ByteArrayOutputStream();
        XlsxWriter.write(List.of(new XlsxWriter.Sheet("S", List.of(List.of("x\u0001y\uD83D\uDE00")), null)), out);
        parse(unzip(out.toByteArray()).get("xl/worksheets/sheet1.xml"));
    }
}
