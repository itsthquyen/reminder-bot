package vn.botnhacviec.daily.constants;

import java.util.Map;

/** Chủ đề tin tức người dùng gọi tên → tệp RSS và tên hiện ra. */
public final class NewsFeeds {

    /** Từ khóa không dấu → {tên tệp RSS, tên hiện cho người dùng}. */
    public static final Map<String, String[]> BY_TOPIC = Map.ofEntries(
            feed("the thao", "the-thao", DailyInfoMessages.THE_THAO),
            feed("bong da", "the-thao", DailyInfoMessages.THE_THAO),
            feed("kinh te", "kinh-doanh", "kinh doanh"),
            feed("kinh doanh", "kinh-doanh", "kinh doanh"),
            feed("tai chinh", "kinh-doanh", "kinh doanh"),
            feed("chung khoan", "kinh-doanh", "kinh doanh"),
            feed("the gioi", "the-gioi", DailyInfoMessages.THE_GIOI),
            feed("quoc te", "the-gioi", DailyInfoMessages.THE_GIOI),
            feed("phap luat", "phap-luat", DailyInfoMessages.PHAP_LUAT),
            feed("giai tri", "giai-tri", DailyInfoMessages.GIAI_TRI),
            feed("showbiz", "giai-tri", DailyInfoMessages.GIAI_TRI),
            feed("cong nghe", "cong-nghe", DailyInfoMessages.CONG_NGHE),
            feed("suc khoe", "suc-khoe", DailyInfoMessages.SUC_KHOE),
            feed("giao duc", "giao-duc", DailyInfoMessages.GIAO_DUC),
            feed("thoi su", "thoi-su", DailyInfoMessages.THOI_SU),
            feed("chinh tri", "thoi-su", DailyInfoMessages.THOI_SU),
            feed("trong nuoc", "thoi-su", DailyInfoMessages.THOI_SU));

    private NewsFeeds() {
    }

    private static Map.Entry<String, String[]> feed(String word, String file, String name) {
        return Map.entry(word, new String[]{file, name});
    }
}
