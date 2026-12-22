package vn.botnhacviec.conversation;

import vn.botnhacviec.parser.ChatLanguage;
import java.util.regex.Pattern;

/** Phân loại chat riêng. Chỉ lưu tự động nếu có dấu hiệu khai báo cụ thể. */
enum ChatIntent {
    SAVE, ASK, NOTES, SCHEDULE, TRY_TIME, REMIND, IGNORE;

    // “Nhạc” khác “nhắc”. Chỉ nhận từ có dấu đúng hoặc cách gõ không dấu.
    private static final Pattern REQUEST = Pattern.compile(
            "(?iuU)(?:^|\\s)(?:nhắc|nhac|đặt lịch|dat lich|hẹn giờ|hen gio|remind|tạo nhắc|tao nhac)(?=\\s|[:,.!?]|$)");

    private static final String FIELD = "(?:pass|wifi|sdt|stk|taikhoan|diachi|sinhnhat|ngay sinh|bienso|email|cccd"
            + "|cmnd|ma (?:pin|cua|phong|dat cho|don hang|so thue|khach hang|sinh vien)|mssv|mst|so phong|phong hoc"
            + "|ten dang nhap|username|so the|so ho chieu|link|mat ma|gia tien|tien (?:dien|nuoc|tro|nha)"
            + "|ma (?:wifi|bao mat|so|the|ve|khoa|giam gia|van don|don|hop dong|pin|tu do)|pin|so (?:nha|hop dong|bao hiem))";
    private static final Pattern FIELD_START = Pattern.compile("^(?:(?:cai|so|thong tin) )?" + FIELD + "\\b");
    private static final Pattern ASSIGN = Pattern.compile("(?:\\bla\\s+|[:=]\\s*)\\S");
    private static final Pattern PLACE = Pattern.compile("^(?:(?:minh|toi|tui|t|em) )?"
            + "(?:(?:xe|xe may|oto|o to|chia khoa|vi|bop|giay to|ho chieu|the xe|kinh|sdt|laptop|tai nghe)\\b.{0,55}?"
            + "\\b(?:de|cat|gui|dau|do|nam|o)|(?:de|cat|gui|dau|do) (?:xe|chia khoa|vi|bop|giay to|ho chieu|the xe|sdt|laptop))"
            + " (?:o |tai |trong |tren |duoi )?\\S");
    private static final Pattern QUESTION = Pattern.compile(
            "\\b(?:may gio|may h|may g|khi nao|bao gio|o dau|de dau|gui dau|cho nao|bao nhieu|la (?:gi|j|ai|may)"
            + "|the nao|gui lai|xem lai|tim lai|cho (?:minh|toi|tui|em|anh|chi|t) xem|co (?:lich|viec|gi) (?:gi|nao|khong|ko|k)"
            + "|ngay nao|hom nao|thu may|luc nao|con nho|nho khong)\\b"
            + "|^(?:tim(?! viec)|tra cuu|xem (?:lich|lai|anh|ghi chu)|hoi(?! [\\d])|lay lai|kiem giup|doc lai|nhac lai cho)\\b"
            + "| (?:dau|gi|j|nao|may|ko|khong|k|hong|hok|chua nhi|nhi)[.!]*$");

    /** "X là Y" chỉ là điều cần lưu khi đúng chữ "là", không phải "lá", "la", và không phải câu hỏi hay câu chỉ trỏ. */
    private static boolean states(String text, String f) {
        String low = vn.botnhacviec.parser.TextNormalizer.lower(vn.botnhacviec.parser.TextNormalizer.nfc(text));
        boolean accented = !low.equals(vn.botnhacviec.parser.TextNormalizer.fold(low));
        if (accented && !low.matches("(?sU).*(?:\\blà\\b|=).*")) return false;
        if (vn.botnhacviec.conversation.utils.PlainTalkDetector.isStory(text)) return false;
        // Có từ để hỏi thì là câu hỏi, dù không có dấu "?"
        if (accented && low.matches("(?sU).*(?:\\b(?:nào|gì|bao lâu|bao nhiêu|bao giờ|mấy|đâu)\\b|\\blà ai\\b|\\bai là\\b).*")) return false;
        return !f.matches("^(?:ai|dau|cai gi|day|do|kia|(?:cai|khoan|viec|chuyen|dieu|nguoi|con|mon) (?:do|nay|kia|ay|vua roi)|bay gio|gio|hom nay|hinh nhu|co phai|co ve|chac|co le|cho (?:toi|minh)|thong bao|hay|lam on|toi (?:can|muon)|minh (?:can|muon)|nhung|mo|tra loi|phat|bat|tat|gui|viet|goi|doc|nghe|choi)\\b.*|.*\\b(?:nen la|co phai la|duoc coi la|neu|dung la|phan lon la)\\b.*|.* la .+ hay .+|.* la (?:ngay )?(?:hom qua|hom kia|bua qua|hom nay)(?: co| ma)?[.!]*");
    }

    static ChatIntent detect(String text) {
        String f = ChatLanguage.terms(text);
        if (f.matches("^(?:dung|khoi|khong|ko|k) (?:nhac|luu|ghi|tao lich|dat lich)\\b.*")) return IGNORE;
        if (f.matches("(?:xem |liet ke |ds |danh sach )?(?:tat ca )?ghi chu(?: cua (?:toi|minh))?[?!.]*")) return NOTES;
        if (vn.botnhacviec.parser.NoteLanguage.recall(text)) return ASK;
        if (f.matches("(?:xem |ds |danh sach )?(?:lich|lich nhac|viec sap toi|nhac viec)(?: cua (?:toi|minh))?[?!.]*")) return SCHEDULE;
        if (f.startsWith("nhac lai ") && (FIELD_START.matcher(f.substring("nhac lai ".length())).find() || f.startsWith("nhac lai cho "))
                && !f.matches(".*\\b(?:mai|hom nay|ngay kia|moi ngay|hang ngay|\\d+ *(?:phut|tieng|gio|[hg]\\d*|p)|\\d+:\\d+)\\b.*")) return ASK;
        if (f.matches(".*\\b(?:dung|khoi|khong|ko|k)(?: can| muon)? (?:nhac|dat lich|hen gio|tao nhac)\\b.*")) return IGNORE;
        if (REQUEST.matcher(text).find()
                && !f.matches(".*\\b(?:loi nhac|lich nhac|duoc nhac|da nhac|co nhac|may gio nhac)\\b.*")
                && !f.matches(".*\\b(?:nhac|nhac toi|nhac minh) (?:luc )?(?:may gio|khi nao|bao gio).*")) return REMIND;
        if (f.matches("^nho (?:mai|hom nay|ngay mai|\\d+[hg]\\d*)\\b.*")) return TRY_TIME;
        if (f.matches("^(?:lich |xem lich )?(?:mai|ngay mai|ngmai|hom nay|hnay|ngay kia)(?: (?:co )?(?:lich|viec|gi|j|lam gi|lam j))?[?!.]*")) return ASK;
        boolean field = FIELD_START.matcher(f).find();
        boolean assignment = ASSIGN.matcher(f).find();
        if (f.matches("^(?:pass|wifi)\\b.*(?: la |[:=] *)\\S+\\?$")
                && !QUESTION.matcher(f.substring(0, f.length() - 1)).find()) return SAVE;
        if (text.endsWith("?") || QUESTION.matcher(f).find()) return ASK;
        if(f.matches(".*\\b(?:de cho nao|cat dau|cat o dau|nam dau|dau roi|de o cho nao|da luu chua|tang may|o tang may|so may|ten gi|la bao nhieu)\\b.*")) return ASK;
        if(f.matches("^(?:(?:minh|toi|tui|t|em) )?(?:(?:vua|moi|da) )?(?:de|cat|bo|dat|gui|dau|do) (?:chum |cai |chiec |bo )?(?:chia khoa|chia khoa xe|ho chieu|vi|xe|the xe|kinh|sdt|tai nghe|ho so|giay to|lap top|laptop|sac du phong|giay dang ky|bang lai|so ho khau)\\b.* (?:o|tai|trong|tren|duoi|ngan|tu|tang|ham|cot|ke|ban) .+")
                && !f.matches(".*\\b(?:se|sap|mai|ngay kia|khong|chua|dung|dinh|nen|muon|luc)\\b.*")) return SAVE;
        if (field && !assignment && f.matches(".*\\b(?:nhac|luc|\\d+[hg]\\d*)\\b.*")) return TRY_TIME;
        if (field && (assignment || f.matches(".* (?:\\S*\\d\\S*|\\S+@\\S+|https?://\\S+)(?: .*)?")
                || f.matches("^(?:diachi|sinhnhat|ngay sinh) .+ (?:o|tai|ngay) .+"))) return SAVE;
        boolean story = vn.botnhacviec.conversation.utils.PlainTalkDetector.isStory(text) && !f.matches("^(?:minh|toi|tui|em|t) (?:ten la|sinh ngay)\\b.*");
        if (!story && f.matches("^(?:minh|toi|tui|em|t) (?:ten la|sinh ngay|song o|o tai|lam viec tai|thich) .+")
                || f.matches("^(?:ten|nha|cong ty|truong|lop|que) (?:minh|toi|tui|em) (?:la|o|tai) .+")
                || f.matches("^(?:[\\p{L} ]{1,40}) (?:co (?:sdt|stk|email)(?! (?:nao|gi|moi))|sinh ngay|la (?:sdt|stk|email|pass)) .+")) return SAVE;
        if (!story && PLACE.matcher(f).find() && !f.matches(".*\\b(?:mai|hom nay|ngay kia|luc|\\d+[hg]\\d*)\\b.*")) return SAVE;
        if (f.matches("^(?:[\\p{L} ]{1,32}) (?:cua (?:minh|toi|tui|em|t)|yeu thich) la .+")
                || f.matches("^(?:minh|toi|tui|em|t) (?:da )?(?:de|cat|gui|dau) .+ (?:o|tai|trong|tren|duoi) .+")) return SAVE;
        if (field) return ASK;
        if (f.matches("^[\\p{L}\\d][\\p{L}\\d ._-]{1,48} (?:la|=) .+") && states(text, f)
                && !f.matches(".*\\b(?:mai|hom nay|ngay kia|luc|\\d+[hg]\\d*|nhac|khong)\\b.*")) return SAVE;
        return TRY_TIME;
    }
}
