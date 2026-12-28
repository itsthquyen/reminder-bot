package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.conversation.constants.PhraseMaskerMessages;
import vn.botnhacviec.conversation.constants.PhraseMaskerPatterns;
import vn.botnhacviec.language.utils.TextNormalizer;

public final class PhraseMasker {

    /** Che số điện thoại, tài khoản, email, đường dẫn và tên riêng. Giữ số tiền, ngày, giờ vì cần để dạy bot. */
    public static String mask(String raw) {
        String s = Rewrite.apply(TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " "),
                Rewrite.every(PhraseMaskerPatterns.HTTPS_WWW, PhraseMaskerMessages.MASK_TEXT),
                Rewrite.every(PhraseMaskerPatterns.MASK_PATTERN_2, "[email]"),
                Rewrite.every(PhraseMaskerPatterns.MASK_PATTERN, PhraseMaskerMessages.MASK_TEXT_2),
                Rewrite.every(PhraseMaskerPatterns.MASK_PATTERN_7, PhraseMaskerMessages.MASK_TEXT_3));
        // Từ viết hoa không đứng đầu câu gần như luôn là tên riêng
        s = PhraseMaskerPatterns.MASK_PATTERN_3.matcher(s).replaceAll(PhraseMaskerMessages.MASK_TEXT_2);
        // Đầu câu: "Nam nợ tôi", "Chị Hoa trả" là tên, còn "Mai họp" là ngày mai
        return PhraseMaskerPatterns.NO_TRA_MUON_VAY.matcher(s).replaceFirst(PhraseMaskerMessages.MASK_TEXT_2);
    }

    private PhraseMasker() {
    }
}
