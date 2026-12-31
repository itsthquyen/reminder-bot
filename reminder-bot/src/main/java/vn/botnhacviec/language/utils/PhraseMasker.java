package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.PhraseMaskerMessages;
import vn.botnhacviec.language.constants.PhraseMaskerPatterns;

public final class PhraseMasker {

    /** Che số điện thoại, tài khoản, email, đường dẫn và tên riêng. Giữ số tiền, ngày, giờ vì cần để dạy bot. */
    public static String mask(String raw) {
        String s = Rewrite.apply(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "),
                Rewrite.every(PhraseMaskerPatterns.HTTPS_WWW, PhraseMaskerMessages.HIDDEN_LINK),
                Rewrite.every(PhraseMaskerPatterns.EMAIL, "[email]"),
                Rewrite.every(PhraseMaskerPatterns.ACCOUNT_TAG, PhraseMaskerMessages.HIDDEN_NAME),
                Rewrite.every(PhraseMaskerPatterns.LONG_NUMBER, PhraseMaskerMessages.HIDDEN_NUMBER));
        // Từ viết hoa không đứng đầu câu gần như luôn là tên riêng
        s = PhraseMaskerPatterns.NAME_INSIDE.matcher(s).replaceAll(m -> PhraseMaskerPatterns.NOT_A_PERSON.matcher(m.group()).matches() ? m.group()
                : PhraseMaskerMessages.HIDDEN_NAME);
        // Đầu câu: "Nam nợ tôi", "Chị Hoa trả" là tên, còn "Mai họp" là ngày mai
        return PhraseMaskerPatterns.NO_TRA_MUON_VAY.matcher(s).replaceFirst(PhraseMaskerMessages.HIDDEN_NAME);
    }

    private PhraseMasker() {
    }
}
