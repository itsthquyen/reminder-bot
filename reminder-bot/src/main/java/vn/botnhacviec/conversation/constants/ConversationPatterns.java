package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu ConversationService dùng để nhận ý. Biên dịch sẵn một lần. */
public final class ConversationPatterns {

    // route
    public static final Pattern OCR_THU_CHI_DOC = Pattern.compile("/ocr(?: thu| chi)?|doc hoa don|quet hoa don");
    public static final Pattern ROUTE_PATTERN = Pattern.compile("[1-9]");
    public static final Pattern XAC_NHAN_GHI_CHU = Pattern.compile("xac nhan (?:ghi chu|lich)|huy|thoi|bo qua");
    public static final Pattern NHO_GIUP_TOI_HAY = Pattern.compile("^(?:nho giup toi|hay nho|ghi nho rang) .+ la .+");
    public static final Pattern SINH_NHAT_CUA_LA = Pattern.compile("^(?:.*\\b)?sinh nhat (?:cua )?(.+?)(?: la| khi| ngay| hom| con|$)");
    public static final Pattern ROUTE_PATTERN_2 = Pattern.compile("[?!.]+$");
    public static final Pattern XOA_RUT_LAI_THU = 
            Pattern.compile("(?:xoa|rut lai|thu hoi)(?: het| tat ca| cac| nhung| may)* cau (?:(?:minh|toi) )?da gui(?: di)?");
    public static final Pattern XEM_GUI_LAI_ANH = Pattern.compile("(?:xem |gui lai )?anh thu (?:nhat|hai|ba|[1-9])");
    public static final Pattern GUI_LAI_XEM_ANH = Pattern.compile("(?:(?:gui lai|xem lai|xem) )?anh (?:do|vua gui|gan nhat|moi nhat)[.!?]*");

    // answerSpoken
    public static final Pattern ANSWER_SPOKEN_PATTERN = Pattern.compile("[.!?]+$");

    // recognized
    public static final Pattern NHAC_DAT_LICH_HEN = Pattern.compile("^(?:nhac|dat lich|hen gio) .*");
    public static final Pattern HUY_XOA_DUNG_NHAC = Pattern.compile(".*\\b(?:huy|xoa|dung nhac|khong nhac|chua nhac)\\b.*");

    private ConversationPatterns() {
    }
}
