package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu NoteFollowUpResolver dùng để nhận ý. Biên dịch sẵn một lần. */
public final class NoteFollowUpResolverPatterns {

    // note
    public static final Pattern XOA_SUA_DOI_CHINH = 
            Pattern.compile("(?:xoa|sua|doi|chinh|cap nhat) (?:lai |thanh |sang )?[^ ]*(?: [^ ]+)?|xoa\\b.*|huy");
    public static final Pattern GI_XEM_DOC_GUI = Pattern.compile(".*\\b(?:gi|xem|doc|gui lai|moi nhat)\\b.*");
    public static final Pattern VUA_MOI_CAI_DO = Pattern.compile(".*\\b(?:vua|moi|cai|do|nay|lai)\\b.*");
    public static final Pattern XOA_BO_HUY_GO = Pattern.compile(".*\\b(?:xoa|bo|huy|go|khong can luu|khoi luu)\\b.*");
    public static final Pattern VA_THEM_LA_VAO = 
            Pattern.compile("^(?:a |va )*(?:them(?: la| vao do| vao)?|ghi them|bo sung(?: them)?|note them|ghi chu them:?)(?: la)? (.+?)(?: nua| nhe| nha)*$");
    public static final Pattern VAO_RA_GHI_CHU = Pattern.compile(".*\\b(?:vao|ra) (?:ghi chu|so tay|muc|note)\\b.*|them (?:ghi chu|note|muc)\\b.*");
    public static final Pattern NOTE_PATTERN = Pattern.compile("[\\p{L}\\d-]*\\d[\\p{L}\\d-]*");
    public static final Pattern NOTE_PATTERN_2 = Pattern.compile(".*\\d.*");
    public static final Pattern SUA_DOI_CAP_NHAT = 
            Pattern.compile("^(?:sua|doi|cap nhat)?(?: lai)? ?(.{2,40}?) (?:(?:doi|sua|chuyen)(?: lai)? (?:thanh|sang)|gio la|bay gio la|gio doi thanh|thanh|sang|moi la)? ?([a-z\\d-]*\\d[a-z\\d-]*)(?: roi)?$");
    public static final Pattern SUA_DOI_CAP_NHAT_2 = Pattern.compile(".*\\b(?:sua|doi|cap nhat|gio la|thanh)\\b.*");

    private NoteFollowUpResolverPatterns() {
    }

    public static Pattern exactly(String text) {
        return Pattern.compile("(?iu)" + Pattern.quote(text));
    }
}
