package vn.botnhacviec.conversation.utils;

import vn.botnhacviec.language.utils.TextNormalizer;

public final class PhraseMasker {

    /** Che số điện thoại, tài khoản, email, đường dẫn và tên riêng. Giữ số tiền, ngày, giờ vì cần để dạy bot. */
    public static String mask(String raw) {
        String s = TextNormalizer.nfc(raw).strip().replaceAll("\\s+", " ")
                .replaceAll("(?iu)\\bhttps?://\\S+|\\bwww\\.\\S+", "[đường dẫn]")
                .replaceAll("[\\p{L}\\d._%+-]+@[\\p{L}\\d.-]+\\.\\p{L}{2,}", "[email]")
                .replaceAll("(?U)@\\w+", "[tên]")
                // Số từ 8 chữ số trở lên, trừ số tiền viết kiểu 15.000.000
                .replaceAll("(?<![\\d/.,-])(?![1-9]\\d{0,2}(?:[.,]\\d{3})+(?![\\d.]))\\+?\\d(?:[ .-]?\\d){7,}(?![\\d/])", "[số]");
        // Từ viết hoa không đứng đầu câu gần như luôn là tên riêng
        s = s.replaceAll("(?U)(?<=[\\p{L}\\d,;:)\\]”\"] )\\p{Lu}\\p{L}*(?: \\p{Lu}\\p{L}*)*", "[tên]");
        // Đầu câu: "Nam nợ tôi", "Chị Hoa trả" là tên, còn "Mai họp" là ngày mai
        return s.replaceFirst("(?U)^\\p{Lu}\\p{L}+(?= (?:nợ|trả|mượn|vay|thiếu|ứng|đưa|gửi) )", "[tên]");
    }

    private PhraseMasker() {
    }
}
