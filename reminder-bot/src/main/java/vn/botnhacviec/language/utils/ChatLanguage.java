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
        return ChatLanguagePatterns.MST_MA_SO_THUE.matcher(ChatLanguagePatterns.MSSV_MA_SINH_VIEN.matcher(ChatLanguagePatterns.NTN_NHU_NAO.matcher(ChatLanguagePatterns.KO_KH_KHONG_HOK.matcher(ChatLanguagePatterns.BN_BNH_BNHIU_BAO.matcher(ChatLanguagePatterns.CAN_CUOC_CONG_DAN.matcher(ChatLanguagePatterns.EMAIL_MAIL.matcher(ChatLanguagePatterns.BIEN_SO_XE_BSX.matcher(ChatLanguagePatterns.SINH_NHAT_SNHAT_SN.matcher(ChatLanguagePatterns.DIA_CHI_DCHI_DC.matcher(ChatLanguagePatterns.TAI_KHOAN_TK.matcher(ChatLanguagePatterns.SO_TAI_KHOAN_TK.matcher(ChatLanguagePatterns.SO_DIEN_THOAI_SDT.matcher(ChatLanguagePatterns.WI_FI_WF.matcher(ChatLanguagePatterns.PASSWORD.matcher(fold(text)).replaceAll("pass")).replaceAll("wifi")).replaceAll("sdt")).replaceAll("stk")).replaceAll("taikhoan")).replaceAll("diachi")).replaceAll("sinhnhat")).replaceAll("bienso")).replaceAll("email")).replaceAll("cccd")).replaceAll("bao nhieu")).replaceAll("khong")).replaceAll("the nao")).replaceAll("mssv")).replaceAll("mst")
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
        return ChatLanguagePatterns.LAM_NOP_BT.matcher(ChatLanguagePatterns.BTVN.matcher(ChatLanguagePatterns.NHAC_REMIND_MK_TO.matcher(ChatLanguagePatterns.REMINDER_PATTERN.matcher(ChatLanguagePatterns.REMINDER_PATTERN_2.matcher(ChatLanguagePatterns.TIENG_NX_NUA.matcher(ChatLanguagePatterns.PH_PHUT_MINS_NUA.matcher(ChatLanguagePatterns.NUA_NX.matcher(ChatLanguagePatterns.HNGAY_HANGNGAY.matcher(ChatLanguagePatterns.CNAY_CH_NAY_CHIEUNAY.matcher(ChatLanguagePatterns.TNAY_NAY_TOINAY.matcher(ChatLanguagePatterns.CMAI_CH_MAI.matcher(ChatLanguagePatterns.SMAI_MAI.matcher(ChatLanguagePatterns.NGMAI_NGAYMAI_NG_MAI.matcher(ChatLanguagePatterns.HNAY_NAY_HOMNAY.matcher(ChatLanguagePatterns.DAT_LICH_HEN_GIO.matcher(text).replaceFirst("")).replaceAll(ChatLanguageMessages.HOM_NAY)).replaceAll("mai")).replaceAll(ChatLanguageMessages.SANG_MAI)).replaceAll(ChatLanguageMessages.CHIEU_MAI)).replaceAll(ChatLanguageMessages.TOI_NAY)).replaceAll(ChatLanguageMessages.CHIEU_NAY)).replaceAll(ChatLanguageMessages.HANG_NGAY)).replaceAll(ChatLanguageMessages.REMINDER_TEXT_1_PHUT_NUA)).replaceAll(ChatLanguageMessages.REMINDER_TEXT_1_PHUT_NUA)).replaceAll(ChatLanguageMessages.REMINDER_TEXT_1_TIENG_NUA)).replaceAll(ChatLanguageMessages.REMINDER_TEXT_1_GIO_RUOI)).replaceAll("$1h$2")).replaceAll(ChatLanguageMessages.NHAC)).replaceAll(ChatLanguageMessages.BAI_TAP_VE_NHA)).replaceAll(ChatLanguageMessages.BAI_TAP);
    }
}
