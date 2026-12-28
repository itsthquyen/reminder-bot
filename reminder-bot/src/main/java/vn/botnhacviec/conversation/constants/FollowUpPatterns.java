package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu FollowUpService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class FollowUpPatterns {

    public static final Pattern QUESTION_TAIL = Pattern.compile(FollowUpTextPatterns.F + "[, ]+(?:được|đc|dc|duoc) (?:không|ko|k|khong|hông|chưa)$|[, ]+(?:là được|cũng được|la duoc)$");
    public static final Pattern NOT_THIS = Pattern.compile(FollowUpTextPatterns.F + "^(?:à |ừ |thôi )?(?:không|khong) phải (?!của|là của)([^,]+?)(?:,| mà là| mà| đâu,?) (.+)$");
    public static final Pattern NOT_THAT = Pattern.compile(FollowUpTextPatterns.F + "^(.+?),? (?:chứ |nha |nhé |cơ )?(?:không|khong) phải (?!của|chi|thu)[^,]+$");
    public static final Pattern THEY_SAID = Pattern.compile(FollowUpTextPatterns.F + "^(?:(?:họ|bên kia|khách|bên đó|đối tác) (?:báo|hẹn|đổi|dời|chuyển)(?: lại)?(?: lịch| giờ)?|nhìn lại (?:hóa đơn|bill)(?: thì)?|xem lại(?: thì)?|tính lại(?: thì| rồi)?) (?=.*\\d|thứ |mai|mốt|tuần|chủ nhật)");
    public static final Pattern REASON = Pattern.compile(".*\\b(?:ban|(?:som|tre|muon)(?: qua| xiu| ti| chut)?|sai|nham|lon|quen|ho|ben kia|khach|bao lai|doi gio|doi y|khong kip|khong phai|keo|tinh lai|nhin lai|it qua|nhieu qua|thua|met|tu tu|khoan|chua|khong mua|tra lai|nguoi khac|tu nho|khong di|khong hop|ve roi|xong|trung|huy)\\b.*");

    // core
    public static final Pattern KHONG_PHAI_NHAM_SAI = 
            Pattern.compile(FollowUpTextPatterns.F + "^(?:à |ờ |ừ )?(?:không phải,|(?:không|nhầm|sai|lộn|quên)[, ]) *(?=\\d)");

    // apply
    public static final Pattern LICH = Pattern.compile("(?s)^lịch #(\\d{1,18}): (.+)$");
    public static final Pattern PLUS_OR_MINUS = Pattern.compile("\\s*[+-].*");

    // book
    public static final Pattern CON_CO_NHUNG_VIEC = 
            Pattern.compile("(?:con |co )?(?:nhung )?(?:viec )?(?:gi|nao)(?: nua| chua xong| khong)*|(?:gom|co)(?: nhung)?(?: viec)? (?:gi|nao)|co nhung viec gi|(?:toi|den|lam toi|lam den) dau(?: roi)?|(?:xem )?danh sach viec|tien do(?: the nao| sao)?(?: roi)?");
    public static final Pattern DA_VUA_MINH_LAM = 
            Pattern.compile("^(?:(?:da |vua |minh )*(?:lam )?(?:xong|hoan thanh) (.+?)|(.+?) (?:da )?(?:lam )?xong)(?: roi)?$");
    public static final Pattern QUEN_THEM_BO_SUNG = 
            Pattern.compile("^(?:quen[, ]+|a )?(?:(?:them|bo sung)(?: ca| viec| cong viec| mot viec| viec la)*|con|them viec) (.+?)(?: nua| nhe| nha)*$");
    public static final Pattern GI_NAO_DAU_BAO = Pattern.compile(".*\\b(?:gi|nao|dau|bao nhieu|nhac|\\d+h\\d*)\\b.*");
    public static final Pattern CHUOI_DUOC_BAO_NHIEU = 
            Pattern.compile("(?:chuoi |duoc )?(?:bao nhieu|may) ngay(?: lien tiep)?(?: roi)?|chuoi (?:bao nhieu|may)(?: ngay)?(?: roi)?|duoc (?:bao lau|may hom)(?: roi)?");

    private FollowUpPatterns() {
    }

    /** Báo đã làm xong một thói quen. {@code title} đã bỏ dấu. */
    public static Pattern didHabit(String title) {
        return Pattern.compile("(?:hom nay |nay )?(?:da )?(?:lam |tap |xong)(?:xong )?(?:roi)?|(?:hom nay|nay) (?:da )?(?:lam|xong|lam xong)(?: roi)?|danh dau(?: cho)?(?: hom nay| nay)?|(?:hom nay |nay |vua |da )*" + Pattern.quote(title) + "(?: xong)?(?: roi)?");
    }
}
