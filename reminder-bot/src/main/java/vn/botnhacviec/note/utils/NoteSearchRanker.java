package vn.botnhacviec.note.utils;

import vn.botnhacviec.language.utils.Rewrite;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.constants.NoteSearchRankerMessages;
import vn.botnhacviec.note.constants.NoteSearchRankerPatterns;
import vn.botnhacviec.note.constants.NoteWords;
import vn.botnhacviec.note.dto.NoteView;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class NoteSearchRanker {

    public static final int MAX_TEXT = 4000;

    /** Từ phổ biến bỏ qua khi tìm theo từ khóa (dạng không dấu). */
    public static final Set<String> STOPWORDS = Set.of(
            "la", "gi", "cua", "cho", "minh", "toi", "tui", "nhi", "nhe", "co", "khong", "ko", "bao", "nhieu",
            "o", "dau", "nao", "the", "thi", "va", "voi", "may", "cai", "con", "duoc", "da", "dang", "se", "nay",
            "kia", "do", "ay", "a", "oi", "hay", "hoi", "tim", "gui", "lai", "xem", "ban", "em", "anh", "chi",
            "mot", "nhung", "cac", "ve", "tu", "den", "truoc", "sau", "khi", "nhu", "biet",
            "nho", "nhac", "giup", "kiem", "tra", "cuu", "vay", "nua", "hong", "chua",
            "rang","dum","gium","ho","vua","roi","duoi","tren","xin");

    /** Câu tìm đã đọc sẵn. typed: có gọi tên loại thông tin như "sđt", "mã cửa"; specific: có từ riêng ngoài tên loại. */
    private record Search(Set<String> words, Set<String> tags, String person, boolean typed, boolean specific) {

        static Search of(String query) {
            Set<String> words = keywords(query);
            boolean typed = words.stream().anyMatch(LABELS::contains);
            return new Search(words, Set.copyOf(NoteSearchRanker.tags(query)), typed ? contactQuery(query)
                    : "", typed, words.stream().anyMatch(w -> !LABELS.contains(w)));
        }

        boolean asks(String word) {
            return words.contains(word);
        }
    }

    private record Hit(NoteView note, int score, boolean complete) {
    }

    public static List<NoteView> rank(List<NoteView> all, String query, int limit) {
        var search = Search.of(query);
        if (search.words().isEmpty()) return List.of();
        var hits = all.stream().filter(n -> mayMatch(n, search)).map(n -> score(n, search)).filter(Objects::nonNull).toList();
        boolean complete = hits.stream().anyMatch(Hit::complete);
        return hits.stream().filter(h -> !complete || h.complete()).sorted(Comparator.comparingInt(Hit::score).reversed()
                        .thenComparing(h -> h.note().createdAt(), Comparator.reverseOrder())
                        .thenComparing(h -> h.note().id(), Comparator.reverseOrder()))
                .limit(limit).map(Hit::note).toList();
    }

    /** Loại ghi chú thiếu nhãn, thiếu loại thông tin đang hỏi, hoặc là số của người khác. */
    private static boolean mayMatch(NoteView n, Search search) {
        if (!search.tags().isEmpty() && !tags(n.fullText()).containsAll(search.tags())) return false;
        String hay = " " + fold(n.fullText()) + " ";
        if (search.words().stream().anyMatch(w -> LABELS.contains(w) && !hay.contains(" " + w + " "))) return false;
        if (!search.person().isBlank() && !n.isPhoto() && someoneElse(n, search)) return false;
        if (!hay.contains(NoteWords.SAU_PASS_)) return true;
        // Mật khẩu chỉ hiện khi hỏi đúng mật khẩu và đúng mọi từ đi kèm
        return (search.asks(NoteWords.PASS) || search.asks(NoteWords.WIFI) || search.asks(NoteWords.MANG))
                && search.words().stream().allMatch(w -> w.equals(NoteWords.MANG) || hay.contains(" " + w + " "));
    }

    /** Hỏi "Nam" mà ghi chú là của "Nam Hùng": hai người khác nhau. */
    private static boolean someoneElse(NoteView n, Search search) {
        var contact = NoteLanguage.contact(n.content());
        if (contact.isEmpty() || !search.asks(contact.get().field())) return false;
        String stored = personKey(fold(contact.get().person()).strip());
        return !stored.equals(search.person()) && (stored.startsWith(search.person() + " ") || search.person().startsWith(stored + " "));
    }

    /** Chấm điểm theo số từ khớp; null nếu khớp quá ít để coi là câu trả lời. */
    private static Hit score(NoteView n, Search search) {
        String hay = " " + fold(n.fullText()) + " ";
        int score = 0;
        int matched = 0;
        boolean matchedSpecific = false;
        for (String w : search.words()) {
            boolean label = LABELS.contains(w);
            boolean exact = hay.contains(" " + w + " ");
            if (exact || !search.typed() && hay.contains(" " + w) && w.length() >= 4) {
                score += exact ? (label ? 2 : 4) : 1;
                matched++;
                matchedSpecific |= !label;
            }
        }
        boolean complete = matched == search.words().size();
        if (!complete && !search.asks(NoteWords.PASS) && (search.typed() || ChatLanguage.sensitive(n.fullText()))) return null;
        return score > 0 && (!search.specific() || matchedSpecific) ? new Hit(n, score, complete) : null;
    }

    public static final Set<String> LABELS = Set.of("pass", "sdt", "stk", "taikhoan", "diachi", "sinhnhat",
            "email", "bienso", "wifi", "cccd", "mssv", "mst", "hochieu", "chiakhoa", "madon",
            "madatcho", "mavan", "mahopdong", "link", "banglai", "baohanh", "macua", "maphong");

    public static Set<String> tags(String text) {
        return NoteSearchRankerPatterns.TAG.matcher(ChatLanguage.fold(text)).results().map(m->m.group(1)).collect(Collectors.toSet());
    }

    public static boolean hasField(String question) {
        return keywords(question).stream().anyMatch(LABELS::contains);
    }

    public static String personKey(String s) {
        return NoteSearchRankerPatterns.ANH_CHI_BAN_CO.matcher(s).replaceFirst("");
    }

    public static String contactQuery(String query) {
        String f=NoteSearchRankerPatterns.TIM_LAI_CHO_MINH.matcher(fold(query).strip()).replaceFirst("");
        if(!NoteSearchRankerPatterns.SDT_EMAIL_SINHNHAT_MSSV.matcher(f).matches()) return "";
        return personKey(NoteSearchRankerPatterns.LA_GI_BAO_NHIEU.matcher(NoteSearchRankerPatterns.CUA.matcher(f).replaceFirst("")).replaceFirst(""));
    }

    public static Set<String> keywords(String q) {
        Set<String> out = new LinkedHashSet<>();
        // “vé” và từ nối “về” cùng thành “ve” sau khi bỏ dấu.
        if (q != null && Pattern.compile(NoteSearchRankerMessages.BVE).matcher(q).find()) out.add("ve");
        String cleaned=NoteSearchRankerPatterns.GHI_CHU_NHO_LUU.matcher(fold(q)).replaceAll(" ");
        cleaned=NoteSearchRankerPatterns.DE_CAT_NAM_CHO.matcher(cleaned).replaceAll(" ");
        for (String w : NoteSearchRankerPatterns.KEYWORDS_PATTERN.split(cleaned)) {
            if (!w.isBlank() && !STOPWORDS.contains(w) && (w.length() >= 2 || w.chars().allMatch(Character::isDigit))) {
                out.add(w);
            }
        }
        return out;
    }

    public static String fold(String s) {
        String original=s==null?"":NoteLanguage.protectNames(s);
        return NoteVocabulary.normalize(Rewrite.apply(ChatLanguage.terms(original),
                Rewrite.every(NoteSearchRankerPatterns.SO_LIEN_LAC_HE, "sdt"),
                Rewrite.every(NoteSearchRankerPatterns.DIACHI_EMAIL_HOP_THU, "email"),
                Rewrite.every(NoteSearchRankerPatterns.NOI_NHA_RIENG_DIA, "diachi"),
                Rewrite.every(NoteSearchRankerPatterns.CHIA_KHOA_CHUM_KEY, "chiakhoa"),
                Rewrite.every(NoteSearchRankerPatterns.HO_CHIEU_PASSPORT, "hochieu"),
                Rewrite.every(NoteSearchRankerPatterns.BANG_LAI_XE_GIAY, "banglai"),
                Rewrite.every(NoteSearchRankerPatterns.MA_DON_HANG_DH, "madon"),
                Rewrite.every(NoteSearchRankerPatterns.MA_VAN_DON_CHUYEN, "mavan"),
                Rewrite.every(NoteSearchRankerPatterns.MA_DAT_CHO_PHONG, "madatcho"),
                Rewrite.every(NoteSearchRankerPatterns.MA_HOP_DONG_SO, "mahopdong"),
                Rewrite.every(NoteSearchRankerPatterns.MA_VAO_CUA_KHOA, "macua"),
                Rewrite.every(NoteSearchRankerPatterns.SO_PHONG_MA, "maphong"),
                Rewrite.every(NoteSearchRankerPatterns.DUONG_LINK_DAN_LIEN, "link"),
                Rewrite.every(NoteSearchRankerPatterns.BAO_HANH_WARRANTY, "baohanh"),
                Rewrite.every(NoteSearchRankerPatterns.HOA_DON_BILL_BIEN, "hoadon"),
                Rewrite.every(NoteSearchRankerPatterns.BIEN_BAN_HOP_GHI, "hop"),
                Rewrite.every(NoteSearchRankerPatterns.TUONG_IDEA, "ytuong"),
                Rewrite.every(NoteSearchRankerPatterns.DANH_SACH_CHECKLIST_LIST, "danhsach"),
                Rewrite.every(NoteSearchRankerPatterns.DO_XE_GUI_DAU, "xe"),
                Rewrite.every(NoteSearchRankerPatterns.VI_TIEN_BOP_CAI, "vi"),
                Rewrite.every(NoteSearchRankerPatterns.MAT_KINH_CAN, "kinh"),
                Rewrite.every(NoteSearchRankerPatterns.SAC_PIN_DU_PHONG, "sac du phong"),
                Rewrite.every(NoteSearchRankerPatterns.KEYWORDS_PATTERN, " ")));
    }

    private NoteSearchRanker() {
    }
}
