package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.ChatLanguageMessages;
import vn.botnhacviec.language.constants.ChatLanguagePatterns;

/** Các biến thể dùng để nhận diện ý định và tìm kiếm. Không ghi đè nội dung người dùng. */
public final class ChatLanguage {
    private ChatLanguage() {}

    public static String fold(String text) {
        return TextNormalizer.fold(TextNormalizer.lower(TextNormalizer.nfc(text))).strip();
    }

    public static String terms(String text) {
        return Rewrite.apply(fold(text),
                Rewrite.every(ChatLanguagePatterns.PASSWORD, "pass"),
                Rewrite.every(ChatLanguagePatterns.WI_FI_WF, "wifi"),
                Rewrite.every(ChatLanguagePatterns.SO_DIEN_THOAI_SDT, "sdt"),
                Rewrite.every(ChatLanguagePatterns.SO_TAI_KHOAN_TK, "stk"),
                Rewrite.every(ChatLanguagePatterns.TAI_KHOAN_TK, "taikhoan"),
                Rewrite.every(ChatLanguagePatterns.DIA_CHI_DCHI_DC, "diachi"),
                Rewrite.every(ChatLanguagePatterns.SINH_NHAT_SNHAT_SN, "sinhnhat"),
                Rewrite.every(ChatLanguagePatterns.BIEN_SO_XE_BSX, "bienso"),
                Rewrite.every(ChatLanguagePatterns.EMAIL_MAIL, "email"),
                Rewrite.every(ChatLanguagePatterns.CAN_CUOC_CONG_DAN, "cccd"),
                Rewrite.every(ChatLanguagePatterns.BN_BNH_BNHIU_BAO, "bao nhieu"),
                Rewrite.every(ChatLanguagePatterns.KO_KH_KHONG_HOK, "khong"),
                Rewrite.every(ChatLanguagePatterns.NTN_NHU_NAO, "the nao"),
                Rewrite.every(ChatLanguagePatterns.MSSV_MA_SINH_VIEN, "mssv"),
                Rewrite.every(ChatLanguagePatterns.MST_MA_SO_THUE, "mst"))
                .replaceAll("\\s+", " ");
    }

    /** Che tên hàng trước khi dò từ khóa. Chỉ dùng để phân loại, không dùng làm nội dung lưu. */
    public static String maskProducts(String text) {
        return ChatLanguagePatterns.PRODUCT.matcher(TextNormalizer.nfc(text)).replaceAll(ChatLanguageMessages.HANG);
    }

    public static boolean negative(String text) {
        return ChatLanguagePatterns.CASUAL_NO.matcher(maskProducts(text)).find();
    }

    public static boolean sensitive(String text) {
        return text!=null && (password(text) || ChatLanguagePatterns.PRIVATE.matcher(fold(text)).find());
    }

    public static boolean password(String text) {
        return ChatLanguagePatterns.PASSWORD.matcher(fold(text)).find();
    }

    /** Chỉ mở rộng từ viết tắt trong câu đặt lịch, không đụng vào giá trị ghi chú. */
    public static String reminder(String text) {
        return Rewrite.apply(text,
                Rewrite.first(ChatLanguagePatterns.DAT_LICH_HEN_GIO, ""),
                Rewrite.every(ChatLanguagePatterns.HNAY_NAY_HOMNAY, ChatLanguageMessages.HOM_NAY),
                Rewrite.every(ChatLanguagePatterns.NGMAI_NGAYMAI_NG_MAI, "mai"),
                Rewrite.every(ChatLanguagePatterns.SMAI_MAI, ChatLanguageMessages.SANG_MAI),
                Rewrite.every(ChatLanguagePatterns.CMAI_CH_MAI, ChatLanguageMessages.CHIEU_MAI),
                Rewrite.every(ChatLanguagePatterns.TNAY_NAY_TOINAY, ChatLanguageMessages.TOI_NAY),
                Rewrite.every(ChatLanguagePatterns.CNAY_CH_NAY_CHIEUNAY, ChatLanguageMessages.CHIEU_NAY),
                Rewrite.every(ChatLanguagePatterns.HNGAY_HANGNGAY, ChatLanguageMessages.HANG_NGAY),
                Rewrite.every(ChatLanguagePatterns.NUA_NX, ChatLanguageMessages.REMINDER_TEXT_1_PHUT_NUA),
                Rewrite.every(ChatLanguagePatterns.PH_PHUT_MINS_NUA, ChatLanguageMessages.REMINDER_TEXT_1_PHUT_NUA),
                Rewrite.every(ChatLanguagePatterns.TIENG_NX_NUA, ChatLanguageMessages.REMINDER_TEXT_1_TIENG_NUA),
                Rewrite.every(ChatLanguagePatterns.REMINDER_PATTERN_2, ChatLanguageMessages.REMINDER_TEXT_1_GIO_RUOI),
                Rewrite.every(ChatLanguagePatterns.REMINDER_PATTERN, "$1h$2"),
                Rewrite.every(ChatLanguagePatterns.NHAC_REMIND_MK_TO, ChatLanguageMessages.NHAC),
                Rewrite.every(ChatLanguagePatterns.BTVN, ChatLanguageMessages.BAI_TAP_VE_NHA),
                Rewrite.every(ChatLanguagePatterns.LAM_NOP_BT, ChatLanguageMessages.BAI_TAP));
    }
}
