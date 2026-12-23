package vn.botnhacviec.support;

import vn.botnhacviec.expense.utils.XlsxWriter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/** Sao kê tự dựng theo cách trình bày thường gặp: vài dòng thông tin tài khoản, rồi bảng Ghi nợ và Ghi có. Không phải tệp thật của ngân hàng nào. */
public final class SampleStatement {

    private static final Object[][] ROWS = {
            {"01/12/2026", "THANH TOAN GRAB 8812331", 45_000L, null}, {"01/12/2026", "SHOPEE VN DON HANG 2201", 250_000L, null},
            {"02/12/2026", "HIGHLANDS COFFEE POS 118", 59_000L, null}, {"03/12/2026", "CIRCLE K TRAN DUY HUNG", 32_000L, null},
            {"03/12/2026", "TIKI CORP 0092", 189_000L, null}, {"04/12/2026", "WINMART THANH XUAN", 312_000L, null},
            {"05/12/2026", "PHO THIN LO DUC", 70_000L, null}, {"05/12/2026", "EVN HANOI TIEN DIEN T11", 640_000L, null},
            {"06/12/2026", "NETFLIX.COM", 260_000L, null}, {"07/12/2026", "XANH SM 7710", 38_000L, null},
            {"08/12/2026", "CHUYEN NOI BO TK 19012345678", 2_000_000L, null}, {"09/12/2026", "RUT TIEN ATM 0021", 1_000_000L, null},
            {"10/12/2026", "CONG TY ABC TRA LUONG T11", null, 15_000_000L}, {"11/12/2026", "SHOPEE HOAN TIEN DON HANG 2201", null, 100_000L},
            {"12/12/2026", "TAP HOA CO BA 55", 5_000L, null}, {"13/12/2026", "MINH CK ANH", 500_000L, null},
            {"13/12/2026", "LAN NAM HUY TRANG HOA YEN MAI SON QUAN THAO BINH VY LINH HUNG DUNG KHOA PHONG TUAN HANH NGOC CK", 300_000L, null},
    };

    private SampleStatement() {
    }

    public static byte[] workbook() {
        var rows = new ArrayList<List<Object>>();
        rows.add(List.of("SAO KÊ TÀI KHOẢN"));
        rows.add(List.of("Chủ tài khoản: NGUYEN VAN A"));
        rows.add(List.of("STT", "Ngày giao dịch", "Số tiền ghi nợ", "Số tiền ghi có", "Nội dung chi tiết", "Số dư"));
        for (int i = 0; i < ROWS.length; i++) {
            var row = new ArrayList<Object>();
            row.add((long) i + 1);
            row.add(ROWS[i][0]);
            row.add(ROWS[i][2]);
            row.add(ROWS[i][3]);
            row.add(ROWS[i][1]);
            row.add(9_000_000L);
            rows.add(row);
        }
        try (var out = new ByteArrayOutputStream()) {
            XlsxWriter.write(List.of(new XlsxWriter.Sheet("Sao kê", rows, new int[]{6, 14, 16, 16, 60, 16})), out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
