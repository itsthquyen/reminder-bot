package vn.botnhacviec.debt.constants;

/** Câu trả lời của DebtLedgerService. Chỗ %s được điền bằng formatted(). */
public final class DebtLedgerMessages {

    // create
    public static final String KIEM_TRA_TEN_VA_SO = "Kiểm tra tên và số tiền nợ.";
    public static final String TEN_DA_CO_TRONG_SO = "Tên đã có trong sổ. Hãy cập nhật số dư qua chat.";

    // reverse
    public static final String MA_YEU_CAU_DA_DUNG = "Mã yêu cầu đã dùng cho thao tác khác.";
    public static final String KHONG_CO_GIAO_DICH_NAY = "Không có giao dịch này.";
    public static final String CHI_HOAN_TAC_KHOAN_TRA = "Chỉ hoàn tác khoản trả gần nhất khi số dư chưa đổi.";

    // change
    public static final String MA_YEU_CAU_DA_DUNG_2 = "Mã yêu cầu đã dùng cho giao dịch khác.";
    public static final String KHONG_CO_KHOAN_NO_NAY = "Không có khoản nợ này.";
    public static final String SO_DU_DA_THAY_DOI = "Số dư đã thay đổi. Vui lòng xem lại.";
    public static final String SO_TIEN_KHONG_HOP_LE = "Số tiền không hợp lệ.";
    public static final String KIEM_TRA_SO_TIEN = "Kiểm tra số tiền trả.";
    public static final String KHONG_CO_VI_NAY = "Không có ví này.";
    public static final String CHI_SUA_HOAC_HOAN_TAC = "Chỉ sửa hoặc hoàn tác lần trả gần nhất khi số dư chưa thay đổi.";
    public static final String KHONG_RO_LOAI_THAY_DOI = "Không rõ loại thay đổi.";
    public static final String SO_DU_VUOT_GIOI_HAN = "Số dư vượt giới hạn.";

    private DebtLedgerMessages() {
    }
}
