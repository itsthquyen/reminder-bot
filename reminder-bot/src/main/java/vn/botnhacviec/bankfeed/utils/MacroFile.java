package vn.botnhacviec.bankfeed.utils;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.function.LongSupplier;

import static vn.botnhacviec.bankfeed.constants.MacroFields.*;

/**
 * Tệp macro cho MacroDroid, đã điền sẵn địa chỉ riêng của một người, để khỏi cài tay từng bước.
 * Tên trường lấy từ tệp do chính MacroDroid xuất ra; mẫu nằm ở resources/bankfeed/macrodroid.json.
 */
public final class MacroFile {

    private MacroFile() {
    }

    /** ids sinh mã cho macro và từng bước; MacroDroid cần các mã này khác nhau giữa các macro. */
    public static byte[] forAddress(String address, long now, LongSupplier ids, ObjectMapper json) {
        try (InputStream in = MacroFile.class.getResourceAsStream(TEMPLATE)) {
            ObjectNode root = (ObjectNode) json.readTree(in);
            ObjectNode macro = (ObjectNode) root.get(MACRO);
            macro.put(MACRO_ID, ids.getAsLong());
            macro.put(EDITED_AT, now);
            ((ObjectNode) macro.get(TRIGGERS).get(0)).put(STEP_ID, ids.getAsLong());
            ObjectNode action = (ObjectNode) macro.get(ACTIONS).get(0);
            action.put(STEP_ID, ids.getAsLong());
            ((ObjectNode) action.get(REQUEST)).put(ADDRESS, address);
            return json.writeValueAsBytes(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
