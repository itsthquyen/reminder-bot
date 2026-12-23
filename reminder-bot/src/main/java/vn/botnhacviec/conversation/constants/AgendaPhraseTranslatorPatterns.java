package vn.botnhacviec.conversation.constants;

import java.util.regex.Pattern;

/** Mẫu câu AgendaPhraseTranslator dùng để nhận ý. Biên dịch sẵn một lần. */
public final class AgendaPhraseTranslatorPatterns {

    public static final String ITEM = "(?:bao thuc|chuong bao|loi nhac|nhac nho|cuoc hen|lich hen|cuoc hop|buoi hop|su kien|lich trinh|ke hoach|viec phai lam|viec can lam|lich)";

    // agenda
    public static final Pattern TIEU_CHI_XAI_AN = 
            Pattern.compile(".*\\b(?:tieu|chi|xai|an|uong|mua|no|thu nhap|thu chi|tong thu|luong|hot|co gi moi|thoi tiet|sinh nhat|hoa don|du an|ghi chu|tin|nhac (?:minh|toi|tui))\\b.*");
    public static final Pattern HOM_NAY_MAI_NGAY = Pattern.compile("(?:hom nay|mai|ngay mai|ngay kia)(?: (?:toi|minh|tui))? co (?:(?:viec|lich) )?gi");
    public static final Pattern THU_HAI_BA_TU = Pattern.compile("\\b(?:thu ([2-7])|thu (hai|ba|tu|nam|sau|bay)|t([2-7])|(chu nhat|cn))\\b");
    public static final Pattern TUAN_NAY = Pattern.compile(".*\\btuan nay\\b.*");
    public static final Pattern TUAN_SAU_TOI = Pattern.compile(".*\\btuan (?:sau|toi)\\b.*");
    public static final Pattern NGAY_KIA_MOT = Pattern.compile(".*\\b(?:ngay kia|mot|ngay mot)\\b.*");
    public static final Pattern NGAY_KIA_MOT_2 = Pattern.compile("(?U).*\\b(?:ngày kia|mốt|ngay kia)\\b.*");
    public static final Pattern MAI = Pattern.compile(".*\\bmai\\b.*");
    public static final Pattern HOM_NAY_TOI_CHIEU = Pattern.compile(".*\\b(?:hom nay|toi nay|chieu nay|sang nay|trua nay|nay|bua ni)\\b.*");
    public static final Pattern THANG_NAY = Pattern.compile(".*\\bthang nay\\b.*");
    public static final Pattern THANG_SAU_TOI = Pattern.compile(".*\\bthang (?:sau|toi)\\b.*");
    public static final Pattern SAP_TOI = Pattern.compile(".*\\bsap toi\\b.*");
    public static final Pattern SANG = Pattern.compile(".*\\bsang\\b.*");
    public static final Pattern TRUA = Pattern.compile(".*\\btrua\\b.*");
    public static final Pattern CHIEU = Pattern.compile(".*\\bchieu\\b.*");
    public static final Pattern TOI_DEM = Pattern.compile("(?U).*\\b(?:tối|đêm)\\b.*");
    public static final Pattern RANH_TRONG_SLOT_KHOANG = Pattern.compile(".*\\b(?:ranh|trong|slot|khoang trong)\\b.*");
    public static final Pattern LUC_NAO_KHI_MAY = Pattern.compile(".*\\b(?:luc nao|khi nao|may gio|gio nao|slot|kiem|tim|cho trong|gio trong)\\b.*");
    public static final Pattern HOM_NAY_MAI_NGAY_2 = 
            Pattern.compile("^(hom nay|mai|ngay mai|ngay kia) (?:xep|sap xep)(?: giup| cho)?(?: minh| toi)?(?: buoi| lich| gio)? (.+)$");
    public static final Pattern CO_NHUNG_LICH_HEN = 
            Pattern.compile(".*\\b(?:co (?:nhung )?(?:lich|hen|viec|gi|cuoc hop|cuoc hen|su kien|bao thuc|loi nhac)|(?:cuoc hop|cuoc hen|su kien|bao thuc|loi nhac) (?:nao|gi)|ban gi|ban khong|co ban|ranh khong|nhung lich nao|lich gi|viec gi|nhung gi|lam gi|may lich|co ranh|co gi|gi khong|lich nao|cuoc hen nao)\\b.*");
    public static final Pattern GI_NAO_KHONG = Pattern.compile(".*\\b(?:gi|nao|khong)$");
    public static final Pattern LICH_HEN_BAN_RANH = Pattern.compile(".*\\b(?:lich|hen|ban|ranh|viec)\\b.*");
    public static final Pattern CON_CO_DANG_MAY = 
            Pattern.compile("(?:con |co |dang co )?may (?:cai )?(?:lich|loi nhac|nhac)(?: .*)?|(?:con )?(?:nhung )?lich nao(?: chua nhac| sap toi)?");
    public static final Pattern CHO_MINH_TOI_XEM = 
            Pattern.compile("(?:cho (?:minh |toi )?)?(?:xem |biet |hien thi |mo |kiem tra )?(?:cac |tat ca |nhung |danh sach )?(?:lich trinh|lich|bao thuc|loi nhac|su kien|cuoc hen|cuoc hop)(?: cua (?:minh|toi)| sap toi| da dat| hien tai| hien co| (?:nao|gi))*(?: khong)?");
    public static final Pattern MINH_TOI_CO_DANG = 
            Pattern.compile("(?:minh |toi )?(?:co|dang co|con|da dat) (?:nhung |bao nhieu |cac |may )?(?:bao thuc|loi nhac|cuoc hen|cuoc hop|su kien|lich hen)(?: nao| gi| sap toi| da dat| khong)*");
    public static final Pattern LUU_GHI_NHO_HOP = Pattern.compile(".*\\b(?:luu|ghi|nho|hop voi ai)\\b.*");
    public static final Pattern CAI_LICH_CUOC_BUOI = 
            Pattern.compile("^(?:cai |lich |cuoc |buoi )?(.+?) (?:la |vao )?(?:luc )?(?:may gio|luc nao|khi nao|hom nao|ngay nao)(?: ay| the)?$");
    public static final Pattern AGENDA_PATTERN = Pattern.compile(".*\\b" + ITEM + "\\b.*");
    public static final Pattern XEM_HIEN_THI_LIET = 
            Pattern.compile(".*\\b(?:xem|hien thi|liet ke|cho (?:toi|minh) biet|dua cho|kiem tra|nhung|cac|tat ca|nao|gi|khi nao|may gio|bao nhieu|tiep theo|ke tiep|sap toi|sap den|chua|khong)\\b.*");
    public static final Pattern HAY_LAM_ON_GIUP = 
            Pattern.compile("^(?:(?:hay|lam on|giup|ban|vui long|minh|toi|muon) )*(?:dat|tao|them|cai|huy|xoa|doi|chuyen|sua|bat|tat|len|nhac|ghi|luu)\\b.*");
    public static final Pattern MAY_GIO_NAO_KHI = Pattern.compile(".*\\b(?:may gio|nao|khi nao|luc nao)\\b.*");
    public static final Pattern AM_LICH_DUONG_SU = 
            Pattern.compile(".*\\b(?:am lich|duong lich|lich su|lich chieu|lich thi dau|lich nghi|du lich)\\b.*");
    public static final Pattern AGENDA_PATTERN_2 = Pattern.compile("[^a-z0-9 ]");
    public static final Pattern CHO_MINH_TOI_TUI = 
            Pattern.compile("\\b(?:cho|minh|toi|tui|em|biet|xem|hien thi|hien tai|hien|liet ke|danh sach|dua|kiem tra|mo|nhung|cac|tat ca|bat ky|nao|gi|la|khi|luc|may|gio|bao nhieu|bao|nhieu|tiep theo|ke tiep|sap|toi|den|toi day|da|duoc|dang|dat|cai|len|co|con|cua|chua|khong|vui long|lam on|hay|ban|the|trong|vao|ngay|thang|tuan|nay|sau|mai|hom|kia|mot|sang|trua|chieu|dem|thu|hai|ba|tu|nam|bay|chu nhat|cn|t[2-7]|\\d+|/|thi|o|ve|va|reo|keu|bat dau|dien ra|thoi gian|a|nhi|a nhi|roi|xay ra)\\b");
    public static final Pattern AGENDA_PATTERN_3 = Pattern.compile("\\b" + ITEM + "\\b");

    private AgendaPhraseTranslatorPatterns() {
    }
}
