package vn.botnhacviec.note.constants;

import java.util.regex.Pattern;

/** Mẫu câu NoteSearchRanker dùng để nhận ý. Biên dịch sẵn một lần. */
public final class NoteSearchRankerPatterns {

    public static final java.util.regex.Pattern TAG=java.util.regex.Pattern.compile("(?U)(?<!\\S)#([\\p{L}][\\p{L}\\d_-]*)");

    // personKey
    public static final Pattern ANH_CHI_BAN_CO = Pattern.compile("^(?:anh|chi|ban|co|chu|bac|em) ");

    // contactQuery
    public static final Pattern TIM_LAI_CHO_MINH = Pattern.compile("^(?:tim lai|tim|cho minh xin|cho toi xin) ");
    public static final Pattern SDT_EMAIL_SINHNHAT_MSSV = Pattern.compile("^(?:sdt|email|sinhnhat|mssv) .+");
    public static final Pattern LA_GI_BAO_NHIEU = 
            Pattern.compile(" (?:la gi|la j|la bao nhieu|bao nhieu|ngay nao|so may|la so may|khi nao|hom nao|la ngay nao)(?: nhi| vay)?$");
    public static final Pattern CUA = Pattern.compile("^\\w+ (?:cua )?");

    // keywords
    public static final Pattern GHI_CHU_NHO_LUU = 
            Pattern.compile("\\b(?:ghi chu|ghi nho|luu lai|da luu|luu|tim lai|nhac lai|doc lai|xem lai|cho xem|tra cuu|o dau|cho nao|de dau|cat dau|de o dau|cat o dau|so may|ngay nao|hom nao|luc nao|ten gi|moi nhat|gan nhat)\\b");
    public static final Pattern DE_CAT_NAM_CHO = 
            Pattern.compile("\\b(?:de|cat|nam o|nam cho|vay ta|ta|nha ban|hom bua|thong tin|cho xin|nhac lai)\\b");
    public static final Pattern KEYWORDS_PATTERN = Pattern.compile("[^\\p{L}\\p{N}]+");

    // fold
    public static final Pattern SAC_PIN_DU_PHONG = Pattern.compile("\\b(?:sac pin du phong|pin du phong)\\b");
    public static final Pattern MAT_KINH_CAN = Pattern.compile("\\b(?:mat kinh|kinh mat|kinh can)\\b");
    public static final Pattern VI_TIEN_BOP_CAI = Pattern.compile("\\b(?:vi tien|bop tien|cai vi|cai bop)\\b");
    public static final Pattern DO_XE_GUI_DAU = Pattern.compile("\\b(?:do xe|gui xe|dau xe|bai xe|cho de xe|cho dau xe|vi tri xe)\\b");
    public static final Pattern DANH_SACH_CHECKLIST_LIST = Pattern.compile("\\b(?:danh sach|checklist|list)\\b");
    public static final Pattern TUONG_IDEA = Pattern.compile("\\b(?:y tuong|idea)\\b");
    public static final Pattern BIEN_BAN_HOP_GHI = Pattern.compile("\\b(?:bien ban hop|ghi chep cuoc hop|noi dung cuoc hop|cuoc hop|hop nhom)\\b");
    public static final Pattern HOA_DON_BILL_BIEN = Pattern.compile("\\b(?:hoa don|bill|bien lai)\\b");
    public static final Pattern BAO_HANH_WARRANTY = Pattern.compile("\\b(?:bao hanh|warranty)\\b");
    public static final Pattern DUONG_LINK_DAN_LIEN = Pattern.compile("\\b(?:duong link|duong dan|lien ket|url|link)\\b");
    public static final Pattern SO_PHONG_MA = Pattern.compile("\\b(?:so phong|ma phong|phong so)\\b");
    public static final Pattern MA_VAO_CUA_KHOA = Pattern.compile("\\b(?:ma vao cua|ma cua|ma khoa cua)\\b");
    public static final Pattern MA_HOP_DONG_SO = Pattern.compile("\\b(?:ma hop dong|so hop dong|ma hd)\\b");
    public static final Pattern MA_DAT_CHO_PHONG = Pattern.compile("\\b(?:ma dat cho|ma dat phong|ma dat ve|booking code|ma booking|booking|pnr)\\b");
    public static final Pattern MA_VAN_DON_CHUYEN = Pattern.compile("\\b(?:ma van don|ma van chuyen|ma tra cuu don|tracking code|tracking)\\b");
    public static final Pattern MA_DON_HANG_DH = Pattern.compile("\\b(?:ma don hang|ma don|ma dh|ma dhang|order id)\\b");
    public static final Pattern BANG_LAI_XE_GIAY = Pattern.compile("\\b(?:bang lai(?: xe)?|giay phep lai xe|gplx)\\b");
    public static final Pattern HO_CHIEU_PASSPORT = Pattern.compile("\\b(?:ho chieu|passport)\\b");
    public static final Pattern CHIA_KHOA_CHUM_KEY = Pattern.compile("\\b(?:chia khoa|chum chia|key)\\b");
    public static final Pattern NOI_NHA_RIENG_DIA = Pattern.compile("\\b(?:noi o|nha rieng|dia diem|dia chi nha)\\b");
    public static final Pattern DIACHI_EMAIL_HOP_THU = Pattern.compile("\\b(?:diachi email|hop thu dien tu|thu dien tu|e mail)\\b");
    public static final Pattern SO_LIEN_LAC_HE = Pattern.compile("\\b(?:so lien lac|so lien he|so di dong|hotline|phone|tel)\\b");

    private NoteSearchRankerPatterns() {
    }
}
