package vn.botnhacviec.feature.constants;

import java.util.regex.Pattern;

/** Giờ và ngày nằm trong câu, viết trên câu đã bỏ dấu. */
public final class WhenPatterns {

    private static final String PART = "(?: ?(?:sang|trua|chieu|toi|dem|khuya))?";

    /** 9h30, 10 giờ kém 15, 6 rưỡi sáng, 8h tối, 14:30. */
    public static final Pattern CLOCK = Pattern.compile("(?:\\b(?:luc|vao|hoi|tam) )?(?<![\\d/.,])\\d{1,2} ?(?:gio|h|g|:)(?: ?kem ?\\d{1,2}(?: phut)?| ?ruoi| ?\\d{2}(?![\\d/]))?(?![\\p{L}\\d])" + PART
            + "|(?<![\\d/.,])\\d{1,2} ruoi" + PART + "(?! (?:trieu|nghin|k|tr)\\b)");
    /** hôm nay, ngày kia, thứ 5 tuần sau, 5/1, ngày 20. */
    public static final Pattern DATE = Pattern.compile("\\b(?:hom nay|ngay mai|mai|ngay kia|ngay mot|mot|(?:thu (?:hai|ba|tu|nam|sau|bay|[2-7])|chu nhat|cn)(?: (?:tuan (?:nay|sau|toi)|nay))?|(?:ngay |mung |mong )?\\d{1,2}/\\d{1,2}(?:/\\d{4})?|(?:ngay|mung|mong) \\d{1,2}(?: (?:thang \\d{1,2}|thang (?:sau|nay)))?)\\b");

    private WhenPatterns() {
    }
}
