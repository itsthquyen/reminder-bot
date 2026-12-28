package vn.botnhacviec.weatheralert.constants;

import java.util.regex.Pattern;

/** Mẫu câu nhắc theo thời tiết và báo mưa, viết trên câu đã bỏ dấu. */
public final class WeatherAlertPatterns {

    private static final String TELL = "(?:nho )?(?:nhac|bao(?! nhieu| lau| gio| quan)|goi|keu)(?: cho)?(?: (?:minh|toi|em))?(?: nho)?";
    private static final String SKY = "(?:khong mua|co mua|troi mua|mua|troi dep|nang|nong|troi tro lanh|tro lanh|lanh|ret|gio to|gio lon|(?:tren|duoi|qua) \\d{1,2} do|\\d{1,2} do)";

    // ---- nhắc theo thời tiết: khai báo
    public static final Pattern RULE = Pattern.compile("^(?=.*\\bthi\\b|(?:neu|khi|he|hom nao|ngay nao|sang nao|chieu nao|toi nao|bua nao|moi khi|cu)\\b)(?:neu |khi |he )?(.*?\\b" + SKY + "\\b.*?)(?:,? thi,? |,? |,? la )(?:(?:den |luc )?(\\d{1,2}(?:h| gio)\\S*(?: \\S+){0,2}?) )?" + TELL + " (.+)$");
    public static final Pattern NOT_A_RULE = Pattern.compile("^(?:mua|ban) .*\\d.*|.*\\b(?:goi thi bao|bao minh ban|gia ma)\\b.*|^nhac\\b.*");
    public static final Pattern BRING = Pattern.compile("^(?:mang|dem|mac|cam|deo|xach)(?: theo)? (.+)$");
    public static final Pattern EVERY_DAY = Pattern.compile(".*\\b(?:hom nao|sang nao|ngay nao|bua nao|khi nao|chieu nao|toi nao|moi khi|cu)\\b.*");
    public static final Pattern ABOVE = Pattern.compile(".*?\\b(?:tren|qua|hon|tu)? ?(\\d{2}) do\\b.*");
    public static final Pattern IS_DRY = Pattern.compile(".*\\b(?:khong mua|nang|troi dep|tanh)\\b.*");
    public static final Pattern IS_HOT = Pattern.compile(".*\\b(?:nong|tren \\d{2} do|qua \\d{2} do)\\b.*");
    public static final Pattern IS_COLD = Pattern.compile(".*\\b(?:lanh|ret|duoi \\d{1,2} do)\\b.*");
    public static final Pattern IS_WINDY = Pattern.compile(".*\\bgio (?:to|lon|manh)\\b.*");
    public static final Pattern MORNING = Pattern.compile(".*\\bsang (?:nay|mai|nao)\\b.*");
    public static final Pattern AFTERNOON = Pattern.compile(".*\\bchieu\\b.*");
    public static final Pattern EVENING = Pattern.compile(".*\\btoi (?:nay|mai|nao)\\b.*");

    // ---- nhắc theo thời tiết: chỉnh
    public static final Pattern RAIN_ONLY = Pattern.compile("^khong mua thi (?:khoi|dung|khong)(?: can)? nhac$");
    public static final Pattern HEAVY_ONLY = Pattern.compile("^mua to (?:thi )?moi (?:nhac|bao)\\b.*");
    public static final Pattern DAILY = Pattern.compile("^ngay nao cung (?:xem|nhac|coi)\\b.*");
    public static final Pattern WEEKDAYS = Pattern.compile("^chi (?:ngay di lam|ngay thuong|(?:tu )?thu 2 (?:toi|den) thu 6)(?: thoi)?$");
    public static final Pattern LIVE_IN = Pattern.compile("^(?:a )?(?:minh|toi|em)(?: dang)? (?:o|song o)(?: tai)? (.+?)(?: chu(?: khong phai .+)?| co)?$");
    public static final Pattern ADD_ITEM = Pattern.compile("^them (.+?)(?: nua)?$");
    public static final Pattern CHANCE = Pattern.compile("^(?:kha nang )?mua (?:tren|tu|hon) (\\d{1,3}) ?(?:%|phan tram)(?: tro len)?(?: (?:la|thi|moi))? (?:nhac|bao)$");
    public static final Pattern TELL_ANYWAY = Pattern.compile("^khong mua cung (?:bao|nhan|noi)\\b.*");
    public static final Pattern DROP = Pattern.compile("^(?:the thi )?(?:thoi )?(?:khoi|bo di|tat di|khong can)(?: nhac)?(?: nua)?$|^thoi$");
    public static final Pattern ALSO_DAY = Pattern.compile("^(.+?) cung (?:vay|the|nhu vay)$");
    public static final Pattern REMIND_ANYWAY = Pattern.compile("^nhac luon(?: di)?\\b.*(?:mua hay khong|bat ke).*|^mua hay khong cung nhac$");
    public static final Pattern RAISE = Pattern.compile("^(?:tang|giam|ha|doi|sua)(?: len| xuong| thanh| sang)? (\\d{1,2}) do$");
    public static final Pattern ALSO_BELOW = Pattern.compile("^duoi (\\d{1,2}) do cung (?:nhac|bao)$");
    public static final Pattern ALSO_ABOVE = Pattern.compile("^tren (\\d{1,2}) do cung (?:nhac|bao)$");
    public static final Pattern ALSO_WIND = Pattern.compile("^gio (?:to|lon|manh) cung (?:nhac|bao)$");
    public static final Pattern FROM_EVENING = Pattern.compile("^(?:bao|nhac)(?: minh)?(?: tu)? toi hom truoc$");
    public static final Pattern AT_TIME = Pattern.compile("^(?:nhac |bao |xem |hay xem lai |doi sang )?(?:luc )?(.+?)(?: (moi ngay|hang ngay))?(?: hay xem lai roi bao| xem lai roi bao)?$");
    public static final Pattern UNTIL_MONTH = Pattern.compile("^.*\\bhet thang (\\d{1,2}) (?:thi )?(?:ngung|thoi|dung|tat)\\b.*");
    public static final Pattern AIR = Pattern.compile(".*\\b(?:khong khi|o nhiem|bui min|aqi)\\b.*");
    public static final Pattern REMOVE_KIND = Pattern.compile("^(?:bo|tat) (?:cai |phan |nhac )?(nong|lanh|mua|gio|ret|nang)\\b.*");
    public static final Pattern REMOVE_ALL = Pattern.compile("^(?:tat|bo|xoa) (?:het|tat ca|moi)(?: cac)?(?: loi)?(?: nhac)?(?: theo)? thoi tiet$");
    public static final Pattern LIST = Pattern.compile("^dang bat (?:nhung )?(?:cai|loi nhac) (?:nao|gi)$|^(?:xem )?(?:cac )?(?:loi )?nhac (?:theo )?thoi tiet$");
    public static final Pattern ELSE_NEXT = Pattern.compile("^(?:mua|khong duoc|troi xau) thi (?:doi|chuyen|de)(?: sang| qua)? (?:hom sau|ngay sau|mai)$");
    public static final Pattern ELSE_SKIP = Pattern.compile("^(?:mua|khong duoc|troi xau) thi (?:thoi|bo|khoi)$");
    public static final Pattern CHANGE_ACTION = Pattern.compile("^(?:doi|sua) (?:thanh|sang|lai la) (.+)$");
    public static final Pattern SAME_DAY_FORECAST = Pattern.compile("^(?:hom|ngay) (?:do|ay) (?:du bao|troi|thoi tiet)(?: the nao| sao| ra sao)?(?: roi)?$");
    public static final Pattern INVITE = Pattern.compile("^ru (.+?) (?:di )?cung(?: nua)?$");
    public static final Pattern WRONG_DAY = Pattern.compile("^(?:a )?nham[, ]+(.+?) moi dung$");

    // ---- báo sắp mưa: khai báo
    public static final Pattern COMMUTE = Pattern.compile("^(?=.*\\bmua\\b)(?=.*\\b(?:bao|canh bao)\\b)(?=.*\\b(?:di|ra khoi nha|gio di)\\b)(?=.*\\bve\\b).*$");
    public static final Pattern TURN_ON = Pattern.compile("^bat (?:lai )?(?:bao|canh bao) (?:sap )?mua$");
    public static final Pattern TRIP = Pattern.compile("^(.+?) (?:minh |toi )?(?:chay xe )?(?:di|ve|ra|len|xuong|vao) (.+?)[, ]+(?:co |neu |troi )?(?:mua|theo doi mua)(?: (?:thi|la))?(?: bao| giup| ho)*(?: (?:minh|toi))?$");
    public static final Pattern WEEKEND = Pattern.compile(".*\\bcuoi tuan\\b.*");
    public static final Pattern HOME_TOWN = Pattern.compile("(?:ve )?que|nha|choi");

    // ---- báo sắp mưa: chỉnh
    public static final Pattern BEFORE = Pattern.compile("^(?:thoi )?(?:bao )?(?:truoc )?(\\d{1,3}) phut(?: di)?$");
    public static final Pattern ONE_DAY_RETURN = Pattern.compile("^(.+?) (?:minh )?ve (?:tre|muon|som)?[, ]*(?:luc )?(\\S.*)$");
    public static final Pattern PLACES = Pattern.compile("^nha (?:minh )?o (.+?)[, ]+(?:cho lam|cong ty|co quan|truong)(?: minh)? o (.+)$");
    public static final Pattern VEHICLE = Pattern.compile("^(?:minh |toi )?di (?:di |bang )?(xe may|xe dap|bo|o to|xe hoi|xe buyt|taxi|grab|tau)$|^(?:minh |toi )?(di bo)$");
    public static final Pattern LIGHT_IS_FINE = Pattern.compile("^mua (?:nho|phun|lat phat|be) (?:thi )?(?:thoi|khoi|ke|bo qua)(?: bao)?$|^mua to moi bao$");
    public static final Pattern DAY_OFF = Pattern.compile("^(.+?) (?:minh )?nghi[, ]+(?:khoi|dung|khong)(?: can)? bao$|^(hom nay|mai) (?:dung|khoi|thoi) bao(?: nua)?$");
    public static final Pattern NEW_LEAVE = Pattern.compile("^(?:a )?(.+?) moi di$");
    public static final Pattern OFF = Pattern.compile("^(?:tat|bo|dung)(?: cai nay| bao mua| canh bao mua)?(?: di)?$");
    public static final Pattern EXTRA_TIME = Pattern.compile("^(don con|di cho|ra ngoai|di hoc|di tap|dua con di hoc) (?:luc )?(.+?)(?: nua)?$");
    public static final Pattern STATUS = Pattern.compile("^(?:dang )?(?:cai|dat|bat) (?:the nao|sao|nhung gi)(?: roi)?$");
    public static final Pattern ALSO_HEAT = Pattern.compile("^bao (?:ca|them) (?:nang nong|nang|nong)\\b.*");
    public static final Pattern OTHER_CHANNEL = Pattern.compile("^bao (?:qua|bang) (?:zalo|tele|telegram|sms|messenger|email)$");
    public static final Pattern EARLIER = Pattern.compile("^bao som hon(?: chut| ti| xiu| mot chut)*$");
    public static final Pattern WHEN_STOPS = Pattern.compile("^(?:khi nao |het mua |luc )?(?:tanh|het mua)(?: mua)? (?:thi )?bao$");

    // ---- vừa được báo
    public static final Pattern RAIN_END = Pattern.compile("^(?:mua )?(?:toi|den) may gio(?: (?:thi )?(?:tanh|het))?$|^mua (?:toi|den) (?:may gio|bao gio)$|^(?:bao gio|may gio|khi nao) (?:thi )?(?:tanh|het mua)$");
    public static final Pattern INTENSITY = Pattern.compile("^mua (?:co )?(?:to|lon|nhieu|nang hat) khong$");
    public static final Pattern DRY_WINDOW = Pattern.compile("^di (?:som|tre|muon) hon (?:duoc|co duoc|co do) khong$");
    public static final Pattern THANKS = Pattern.compile("^(?:cam on|thanks|tks|ok|biet roi)(?: bot| ban| nhieu)*$");
    public static final Pattern NOT_RAINING = Pattern.compile("^(?:co )?thay mua (?:dau|gi dau)$|^(?:lam gi )?(?:co|dau co) mua(?: dau| gi)?$");
    public static final Pattern TOO_LATE = Pattern.compile("^mua (?:mat )?roi[, ]*(?:bao )?(?:tre|muon|cham)(?: qua| the)*$");
    public static final Pattern FORWARD = Pattern.compile("^(?:nhan|bao|gui)(?: cho)? (.+?) (?:gium|giup|ho|voi)$|^nhan cho (.+)$");
    public static final Pattern THEN_DAY = Pattern.compile("^(?:the |con |vay )*(mai|ngay mai|ngay kia|toi nay)(?: thi sao)?$");

    // ---- chuyến đi
    public static final Pattern TRIP_DELAY = Pattern.compile("^(?:hoan|doi|lui) (?:sang|qua|toi|den|lai) (.+?)(?: roi)?$");
    public static final Pattern TRIP_CANCEL = Pattern.compile("^(?:huy|bo) chuyen(?: di)?(?: roi)?$|^khong di nua$");
    public static final Pattern ROUTE = Pattern.compile("^doc duong(?: thi sao| co mua khong)?$");
    public static final Pattern ADVICE = Pattern.compile("^(?:can |nen )?(?:mang|dem|chuan bi) (?:theo )?(?:nhung )?gi$");
    public static final Pattern TEMPERATURE = Pattern.compile("^(?:o do |ben do |duoi do |tren do )?(?:may|bao nhieu) do$");
    public static final Pattern NEXT_DAY_RETURN = Pattern.compile("^ve (?:ngay |vao )?(?:hom sau|ngay hom sau|ngay sau)$");
    public static final Pattern WITH = Pattern.compile("^di (?:cung|voi) (.+)$");

    private WeatherAlertPatterns() {
    }

    public static final Pattern MONDAY_TO_FRIDAY = Pattern.compile("^chi tu thu 2 (?:toi|den) thu 6$");
    public static final Pattern DAY_OF_WEEK = Pattern.compile("thu [2-7]|thu (?:hai|ba|tu|nam|sau|bay)|chu nhat");
    public static final Pattern LATE_OR_EARLY = Pattern.compile(".*\\b(?:tre|muon|som)\\b.*");
    public static final Pattern DEGREES = Pattern.compile(".*\\d{2} do.*");
}
