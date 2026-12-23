package vn.botnhacviec.conversation.constants;

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/** Nơi hay được hỏi giờ và múi giờ của nơi đó, tên viết không dấu. */
public final class WorldClockPlaces {

    /** Đọc theo thứ tự: tên thành phố trước, tên nước sau. */
    public static final Map<Pattern, ZoneId> ZONES = new LinkedHashMap<>();

    static {
        place("new york|washington|boston|miami|mien dong|phuong dong|bo dong", "America/New_York");
        place("chicago|houston|texas|dallas|mien trung|trung tam", "America/Chicago");
        place("denver|mien nui|tren nui", "America/Denver");
        place("los angeles|california|cali|san francisco|seattle|las vegas|bo tay", "America/Los_Angeles");
        place("toronto|canada", "America/Toronto");
        place("vancouver", "America/Vancouver");
        place("tokyo|osaka|nhat ban|nhat", "Asia/Tokyo");
        place("seoul|busan|han quoc|han", "Asia/Seoul");
        place("bac kinh|thuong hai|quang chau|trung quoc", "Asia/Shanghai");
        place("hong kong|hongkong", "Asia/Hong_Kong");
        place("dai loan|dai bac", "Asia/Taipei");
        place("singapore|sing", "Asia/Singapore");
        place("malaysia|kuala lumpur", "Asia/Kuala_Lumpur");
        place("bangkok|thai lan|thai", "Asia/Bangkok");
        place("jakarta|indonesia", "Asia/Jakarta");
        place("manila|philippines", "Asia/Manila");
        place("delhi|mumbai|an do", "Asia/Kolkata");
        place("dubai|uae", "Asia/Dubai");
        place("moscow|mat xco va|nuoc nga|o nga|ben nga", "Europe/Moscow");
        place("london|luan don|nuoc anh|o anh|ben anh", "Europe/London");
        place("paris|nuoc phap|o phap|ben phap", "Europe/Paris");
        place("berlin|munich|nuoc duc|o duc|ben duc", "Europe/Berlin");
        place("rome|roma|milan|nuoc y|o y|ben y", "Europe/Rome");
        place("amsterdam|ha lan", "Europe/Amsterdam");
        place("thuy si|zurich", "Europe/Zurich");
        place("madrid|barcelona|tay ban nha", "Europe/Madrid");
        place("praha|cong hoa sec|o sec|ben sec", "Europe/Prague");
        place("sydney|nuoc uc|o uc|ben uc", "Australia/Sydney");
        place("melbourne", "Australia/Melbourne");
        place("auckland|new zealand", "Pacific/Auckland");
        place("hoa ky|nuoc my|o my|ben my", "America/New_York");
        place("ha noi|sai gon|ho chi minh|hai phong|da nang|hue|can tho|hoi an|vung tau|nha trang|da lat|ha giang|thu dau mot|viet nam", "Asia/Ho_Chi_Minh");
    }

    private static void place(String names, String zone) {
        ZONES.put(Pattern.compile("(?<![a-z])(?:" + names + ")(?![a-z])"), ZoneId.of(zone));
    }

    private WorldClockPlaces() {
    }
}
