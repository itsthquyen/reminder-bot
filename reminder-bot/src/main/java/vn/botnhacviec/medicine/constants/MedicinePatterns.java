package vn.botnhacviec.medicine.constants;

import java.util.regex.Pattern;

/** Mẫu câu về thuốc, viết trên câu đã bỏ dấu. */
public final class MedicinePatterns {

    private static final String KIND = "(?:thuoc(?! la\\b| lao\\b| nao\\b| gi\\b)|vitamin|khang sinh|canxi|calci|siro|si ro|men vi sinh|vien sat|sat|omega|dau ca|insulin|paracetamol|panadol|kem boi)";
    private static final String STOP = "(?:ngay|moi|hang|luc|vao|buoi|sang|trua|chieu|toi|dem|khuya|va|voi|con|uong|nua|sau|truoc|cach|roi|het|ngung|dung|thi|la|cu|lieu|xong|khong|nay|do|di(?! ung)|thoi)";
    private static final String UNIT = "(?:vien|ml|goi|giot|muong|ong|nhat|lieu|cai)";
    private static final String NUMBER = "(\\d+(?:[.,]\\d+)?|nua|mot|hai|ba|bon)";
    private static final String PERSON = "(me|bo|ba|ma|con|be|ong|ba ngoai|ba noi|ong ngoai|ong noi|vo|chong|chi|anh|em)";

    /** Tên thuốc: từ chỉ loại và tối đa ba chữ theo sau, dừng ở giờ giấc hoặc từ nối. */
    public static final Pattern NAME = Pattern.compile("\\b" + KIND + "(?: (?!" + STOP + "\\b)\\p{L}[\\p{L}\\d]*){0,3}");
    public static final Pattern DAILY = Pattern.compile("\\b(?:ngay (?:uong )?(\\d|mot|hai|ba|bon) lan|bac si ke|dang uong|don thuoc)\\b");
    /** Chỉ nói “thuốc” thì là một lời nhắc bình thường. */
    public static final String ANY_MEDICINE = "thuốc";
    public static final Pattern NOT_A_SCHEDULE = Pattern.compile(".*\\b(?:ket sat|ho chieu|cua sat|duong sat)\\b.*|^(?:mua|ban|tra|chi|xoa|huy|bo|ghi|luu|tim|xem)\\b.*|.*\\b(?:tai kham|hut thuoc|thuoc la|ngay mai|sang mai|chieu mai|toi mai|mai|hom nay|toi nay|chieu nay|chu nhat|thu [2-7])\\b.*");
    public static final Pattern CLOCK = Pattern.compile("(?:\\b(sang|trua|chieu|toi|dem) )?\\b(\\d{1,2}) ?(?:h|gio|:)(?: ?(\\d{2}|ruoi))?\\b(?: (sang|trua|chieu|toi|dem)\\b(?! \\d))?");
    public static final Pattern PART_OF_DAY = Pattern.compile("\\b(sang|trua|chieu|toi)\\b");
    public static final Pattern ADD = Pattern.compile("^them " + KIND + "\\b.*");

    // chỉnh thuốc đang nói tới
    public static final Pattern DOSE = Pattern.compile("(?:^|\\b)(?:moi lan|lan|mot lan)(?: uong)? " + NUMBER + " ?(" + UNIT + ")\\b");
    public static final Pattern DOSE_ONLY = Pattern.compile("^(?:(?:a|nham|khong phai)[, ]+)*(?:uong )?" + NUMBER + " ?(" + UNIT + ")(?: moi dung)?$");
    public static final Pattern STOCK = Pattern.compile("\\bcon(?: lai)? (\\d+(?:[.,]\\d+)?) ?(" + UNIT + ")\\b");
    public static final Pattern FOR_DAYS = Pattern.compile("^(?:chi )?uong (?:trong )?(\\d{1,3}) ngay(?: thoi)?$");
    public static final Pattern UNTIL_EMPTY = Pattern.compile("^uong (?:toi|den) (?:khi )?het(?: hop| thuoc| vi| lo| chai)?$");
    public static final Pattern WITH_MEAL = Pattern.compile("^(?:nho )?uong ((?:truoc|sau)(?: khi)? an(?: \\d+ phut)?|luc (?:doi|no)|khi (?:doi|no)|trong bua an|truoc khi ngu)$");
    public static final Pattern OF_PERSON = Pattern.compile("^(?:cai|thuoc|loai) nay (?:la )?(?:cua|cho) (.+)$");
    public static final Pattern EVERY_OTHER_DAY = Pattern.compile("^(?:a )?cach ngay(?: (?:uong|moi uong))?(?: (?:mot|1) lan)?$");
    public static final Pattern REMOVE_PART = Pattern.compile("^(?:bo|khoi|thoi) (?:cu|lieu|buoi) (sang|trua|chieu|toi)(?: di)?$");
    public static final Pattern CHANGE_TIME = Pattern.compile("^doi (?:gio )?(?:uong )?(?:sang|thanh|qua|lai) (.+)$");
    public static final Pattern LOW_STOCK = Pattern.compile("^(?:sap |gan )?het(?: thuoc)? thi (?:bao|nhac)(?: truoc)? (\\d{1,2}) ngay$");
    public static final Pattern OUT = Pattern.compile("^(?:het thuoc|thuoc het)(?: roi| mat roi)?$");
    public static final Pattern BOUGHT_MORE = Pattern.compile("^(?:moi |vua |da )?mua them (\\d+) ?" + UNIT + "$");
    public static final Pattern BOUGHT_BOX = Pattern.compile("^(?:moi |vua |da )?mua them (?:mot|hai|ba|\\d+) (?:hop|vi|lo|chai|tuyp)$");
    public static final Pattern COST = Pattern.compile("^(?:mua )?(?:het|mat|ton) \\d.*$");
    public static final Pattern UNTIL_DONE = Pattern.compile("^nhac (?:toi|den|cho toi|cho den) khi (?:minh |toi )?(?:bam |bao )?(?:da )?uong(?: xong| roi)?$");
    public static final Pattern STOP_ALL = Pattern.compile("^(?:khoi (?:benh )?roi[, ]*)?(?:dung|ngung|thoi|nghi)(?: uong)?(?: luon| han)?(?: thuoc)?(?: nay)?$|^khoi benh roi$|^(?:dung|ngung|thoi) uong (.+)$");
    public static final Pattern SAVE = Pattern.compile("^(?:luu|luu di|luu lai|dung roi|ok luu)$");

    // trả lời khi tới giờ
    public static final Pattern TAKEN = Pattern.compile("^(?:(?:ok|da|moi|vua|minh|toi|roi)[, ]+)*uong(?: thuoc)?(?: xong| roi| luc nay| hoi nay)+$|^(?:da|moi|vua) uong(?: thuoc)?$");
    public static final Pattern PERSON_TAKEN = Pattern.compile("^" + PERSON + " (?:da )?uong(?: thuoc)?(?: xong| roi)+$");
    public static final Pattern SNOOZE = Pattern.compile("^(?:chua an[, ]+|lat nua[, ]+)?(\\d{1,3}) phut nua(?: (?:nhac|uong))?(?: lai)?$");
    public static final Pattern SKIP = Pattern.compile("^bo (?:lieu|cu) nay(?: di)?$|^(?:minh )?quen mang(?: thuoc)?(?: theo)?(?: roi)?$|^khong uong (?:lieu|cu) nay$");
    public static final Pattern UNDO = Pattern.compile("^(?:a )?chua(?: uong)?(?:[, ]+(?:bam |ghi )?nham)?$|^(?:a )?(?:bam|ghi) nham(?: roi)?$");
    public static final Pattern MISSED = Pattern.compile("^(?:cu|lieu|buoi) (sang|trua|chieu|toi)(?: nay)? quen(?: uong)?(?: roi| mat)?$|^quen uong (?:cu|lieu|buoi) (sang|trua|chieu|toi)$");
    public static final Pattern DOCTOR = Pattern.compile("^uong (?:bu|gap (?:doi|ba)|them)(?: duoc)?(?: khong)?$|.*\\buong (?:bu|gap doi)\\b.*|.*\\buong (?:xong|vao) (?:thay|bi) .*|^thuoc (?:nao|gi) (?:tri|chua|uong|tot)\\b.*|^(?:bi )?.* uong thuoc (?:gi|nao)(?: cho)?(?: (?:het|khoi|tot))?$");

    // hỏi
    public static final Pattern STOCK_QUERY = Pattern.compile("^con (?:bao nhieu|may) " + UNIT + "$|^con du (?:uong )?may ngay$|^bao gio (?:thi )?het$");
    public static final Pattern STOCK_ALL = Pattern.compile("^(?:con (?:bao nhieu|may)(?: vien)? thuoc|thuoc con (?:bao nhieu|may)(?: vien| ngay)?|con du thuoc khong)$");
    public static final Pattern LIST = Pattern.compile("^(?:minh |toi )?(?:dang )?uong (?:nhung )?thuoc (?:gi|nao)$|^(?:xem )?(?:danh sach|cac loai|lich uong) thuoc(?: dang uong)?$");
    public static final Pattern FOR_DOCTOR = Pattern.compile("^(?:in|xuat|gui|cho)(?: xem)? danh sach thuoc.*");
    public static final Pattern PART_QUERY = Pattern.compile("^(?:(sang|trua|chieu|toi)(?: nay| mai)?|hom nay) uong (?:nhung )?(?:gi|thuoc gi|loai nao)$");
    public static final Pattern NEXT_QUERY = Pattern.compile("^(?:cu|lieu|lan) (?:tiep theo|sau|toi|ke tiep)(?: la)?(?: luc)? may gio$|^bao gio uong tiep$");
    public static final Pattern OTHER_QUERY = Pattern.compile("^(?:the )?con (?:cai|loai|thuoc) (?:kia|con lai)(?: thi sao)?$");
    public static final Pattern REPORT_WEEK = Pattern.compile("^tuan nay (?:minh )?(?:quen|bo|uong) (?:may|bao nhieu) lan$|^tuan nay uong (?:du|deu) (?:khong|chua)$");
    public static final Pattern REPORT_TODAY = Pattern.compile("^(?:hom nay |nay )(?:minh )?(?:uong|da uong) (?:du|het|thuoc)?(?: thuoc)? ?(?:chua|khong)$");
    public static final Pattern REPORT_YESTERDAY = Pattern.compile("^hom qua (?:minh )?(?:co |da )?uong(?: thuoc| du)? ?(?:khong|chua)$");
    public static final Pattern CLEAR_LOG = Pattern.compile("^xoa (?:het )?lich su uong(?: thuoc)?$");

    private MedicinePatterns() {
    }
}
