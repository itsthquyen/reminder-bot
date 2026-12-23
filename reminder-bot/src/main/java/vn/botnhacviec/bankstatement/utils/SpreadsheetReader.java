package vn.botnhacviec.bankstatement.utils;

import vn.botnhacviec.bankstatement.constants.StatementConstants;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipInputStream;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

/** Đọc .xlsx và .csv thành bảng chữ. Có giới hạn dung lượng giải nén và không mở thực thể ngoài của XML. */
public final class SpreadsheetReader {

    private static final String SHARED = "xl/sharedStrings.xml";
    private static final String FIRST_SHEET = "xl/worksheets/sheet1.xml";
    private static final String SHEETS = "xl/worksheets/sheet";
    private static final int EXTRA_ROWS = 200;

    /** Tệp hỏng hoặc vượt giới hạn. */
    public static class UnreadableException extends RuntimeException {
        public UnreadableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private SpreadsheetReader() {
    }

    public static List<List<String>> read(String name, byte[] data) {
        try {
            return name.toLowerCase(Locale.ROOT).endsWith(".csv") ? csv(data) : xlsx(data);
        } catch (IOException | XMLStreamException | IndexOutOfBoundsException | NumberFormatException e) {
            throw new UnreadableException(name, e);
        }
    }

    // ------------------------------------------------------------------ xlsx

    private static List<List<String>> xlsx(byte[] data) throws IOException, XMLStreamException {
        byte[] shared = null;
        byte[] sheet = null;
        long total = 0;
        int parts = 0;
        try (var zip = new ZipInputStream(new ByteArrayInputStream(data))) {
            for (var entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (++parts > StatementConstants.MAX_PARTS) throw new IOException("too many parts");
                byte[] part = zip.readNBytes((int) (StatementConstants.MAX_UNZIPPED - total + 1));
                total += part.length;
                if (total > StatementConstants.MAX_UNZIPPED) throw new IOException("too large");
                if (entry.getName().equals(SHARED)) shared = part;
                if (entry.getName().equals(FIRST_SHEET) || sheet == null && entry.getName().startsWith(SHEETS)) sheet = part;
            }
        }
        if (sheet == null) throw new IOException("no sheet");
        return rows(sheet, shared == null ? List.of() : strings(shared));
    }

    private static XMLStreamReader xml(byte[] part) throws XMLStreamException {
        var factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return factory.createXMLStreamReader(new ByteArrayInputStream(part));
    }

    private static List<String> strings(byte[] part) throws XMLStreamException {
        var strings = new ArrayList<String>();
        var reader = xml(part);
        var text = new StringBuilder();
        while (reader.hasNext()) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("si")) text.setLength(0);
            else if (event == XMLStreamConstants.START_ELEMENT && reader.getLocalName().equals("t")) text.append(reader.getElementText());
            else if (event == XMLStreamConstants.END_ELEMENT && reader.getLocalName().equals("si")) strings.add(text.toString());
        }
        return strings;
    }

    private static List<List<String>> rows(byte[] part, List<String> strings) throws XMLStreamException {
        var rows = new ArrayList<List<String>>();
        var reader = xml(part);
        List<String> row = new ArrayList<>();
        int column = 0;
        String type = "";
        while (reader.hasNext() && rows.size() < StatementConstants.MAX_ROWS + EXTRA_ROWS) {
            int event = reader.next();
            if (event == XMLStreamConstants.START_ELEMENT) {
                switch (reader.getLocalName()) {
                    case "row" -> {
                        row = new ArrayList<>();
                        column = 0;
                    }
                    case "c" -> {
                        String at = reader.getAttributeValue(null, "r");
                        if (at != null) column = columnOf(at);
                        type = reader.getAttributeValue(null, "t");
                    }
                    case "v", "t" -> {
                        String value = reader.getElementText();
                        put(row, column, "s".equals(type) ? strings.get(Integer.parseInt(value)) : value);
                    }
                    default -> { }
                }
            } else if (event == XMLStreamConstants.END_ELEMENT) {
                if (reader.getLocalName().equals("c")) column++;
                if (reader.getLocalName().equals("row")) rows.add(row);
            }
        }
        return rows;
    }

    /** “AB12” là cột 27, tính từ 0. */
    public static int columnOf(String reference) {
        int column = 0;
        for (char c : reference.toUpperCase(Locale.ROOT).toCharArray()) {
            if (c < 'A' || c > 'Z') break;
            column = column * 26 + c - 'A' + 1;
        }
        return column - 1;
    }

    private static void put(List<String> row, int column, String value) {
        if (column < 0 || column >= StatementConstants.MAX_COLUMNS) return;
        while (row.size() <= column) row.add("");
        row.set(column, row.get(column) + value);
    }

    // ------------------------------------------------------------------ csv

    private static List<List<String>> csv(byte[] data) throws CharacterCodingException {
        boolean utf16 = data.length > 1 && (data[0] == (byte) 0xFF && data[1] == (byte) 0xFE || data[0] == (byte) 0xFE && data[1] == (byte) 0xFF);
        String text = (utf16 ? StandardCharsets.UTF_16 : StandardCharsets.UTF_8).newDecoder().decode(ByteBuffer.wrap(data)).toString().replace("\uFEFF", "");
        char separator = separator(text);
        var rows = new ArrayList<List<String>>();
        List<String> row = new ArrayList<>();
        var cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length() && rows.size() < StatementConstants.MAX_ROWS + EXTRA_ROWS; i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c != '"') cell.append(c);
                else if (i + 1 < text.length() && text.charAt(i + 1) == '"') cell.append(text.charAt(++i));
                else quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == separator || c == '\n') {
                put(row, row.size(), cell.toString().strip());
                cell.setLength(0);
                if (c == '\n') {
                    rows.add(row);
                    row = new ArrayList<>();
                }
            } else cell.append(c);
        }
        if (!cell.isEmpty() || !row.isEmpty()) {
            put(row, row.size(), cell.toString().strip());
            rows.add(row);
        }
        return rows;
    }

    /** Dấu ngăn xuất hiện nhiều nhất trong mấy dòng đầu. */
    private static char separator(String text) {
        String head = text.lines().limit(StatementConstants.HEADER_WITHIN).reduce("", String::concat);
        char best = ',';
        for (char c : Arrays.asList(';', '\t')) if (count(head, c) > count(head, best)) best = c;
        return best;
    }

    private static long count(String text, char c) {
        return text.chars().filter(x -> x == c).count();
    }
}
