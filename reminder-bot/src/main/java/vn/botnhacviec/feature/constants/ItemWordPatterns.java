package vn.botnhacviec.feature.constants;

import java.util.regex.Pattern;

/** Mẫu dùng chung khi nghe danh sách món và cách trỏ tới món. */
public final class ItemWordPatterns {

    public static final Pattern SEPARATOR = Pattern.compile("(?iuU)\\s*[,;+]\\s*(?:và |va |với |voi )?|\\s+(?:và|va|với|voi|cùng|cung)\\s+");
    public static final Pattern EDGE_WORDS = Pattern.compile(
            "(?iuU)^(?:(?:cả|thêm|them|và|va|với|voi|cái|cai|món|mon)\\s+)+|\\s+(?:nữa|nua|luôn|luon|nhé|nhe|nha|đi|di|rồi|roi)+$");
    public static final Pattern ORDINAL = Pattern.compile("\\b(?:cai|mon|thu|muc|viec|dong)(?: thu)? (dau tien|dau|nhat|hai|nhi|ba|tu|nam|cuoi cung|cuoi|chot|[1-5])\\b");

    /** Trả lời đồng ý hoặc thôi cho câu hỏi vừa đưa ra. */
    public static final Pattern YES = Pattern.compile("(?:u|uh|uhm|ok|oke|okie|co|dung|dung roi|dong y|chac chan|chac|xac nhan|vang|da|duoc|lam di|xoa|xoa di|xoa het|ngat di|chuan|chuan roi)(?:[ ,]+(?:di|roi|xoa|xoa di|xoa het|luon|nhe|ngat di|luu di|luu))*");
    public static final Pattern NO = Pattern.compile("(?:thoi|khong|ko|k|khoi|huy|dung|khoan|bo qua|thoi khoi|khoi can|de do|thoi de do|giu lai)(?:[ ,]+(?:di|nua|can|xoa|luu|dung luu|de do|chua chac|khoi|nhe|khong \\S+ nua))*");


    private ItemWordPatterns() {
    }
}
