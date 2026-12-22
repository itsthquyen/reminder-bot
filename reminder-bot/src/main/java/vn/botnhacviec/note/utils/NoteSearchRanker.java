package vn.botnhacviec.note.utils;

import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NoteLanguage;
import vn.botnhacviec.note.service.NoteService;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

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

    public static List<NoteService.NoteView> rank(List<NoteService.NoteView> all, String query, int limit) {
        Set<String> words = keywords(query);
        if (words.isEmpty()) {
            return List.of();
        }
        record Hit(NoteService.NoteView note, int score, boolean complete) {
        }
        List<Hit> hits = new ArrayList<>();
        boolean specific = words.stream().anyMatch(w -> !LABELS.contains(w));
        boolean typed = words.stream().anyMatch(LABELS::contains);
        String person=typed ? contactQuery(query) : "";
        var tags=tags(query);
        for (NoteService.NoteView n : all) {
            if (!tags.isEmpty() && !tags(n.fullText()).containsAll(tags)) continue;
            String hay = " " + fold(n.fullText()) + " ";
            if (words.stream().anyMatch(w->LABELS.contains(w) && !hay.contains(" "+w+" "))) continue;
            if (!person.isBlank() && !n.isPhoto()) {
                var contact=NoteLanguage.contact(n.content());
                if(contact.isPresent() && words.contains(contact.get().field())) {
                    String stored=personKey(fold(contact.get().person()).strip());
                    if (!stored.equals(person) && (stored.startsWith(person+" ") || person.startsWith(stored+" "))) continue;
                }
            }
            if (hay.contains(" pass ")) {
                if (!words.contains("pass") && !words.contains("wifi") && !words.contains("mang")) continue;
                if (words.stream().anyMatch(w -> !w.equals("mang") && !hay.contains(" " + w + " "))) continue;
            }
            int score = 0, matched=0;
            boolean matchedSpecific = false;
            for (String w : words) {
                boolean label = LABELS.contains(w);
                boolean exact=hay.contains(" " + w + " ");
                if (exact || !typed && hay.contains(" " + w) && w.length() >= 4) {
                    score += exact ? (label ? 2 : 4) : 1;
                    matched++;
                    matchedSpecific |= !label;
                }
            }
            if (typed && matched<words.size() && !words.contains("pass")) continue;
            if (matched<words.size() && !words.contains("pass") && ChatLanguage.sensitive(n.fullText())) continue;
            if (score > 0 && (!specific || matchedSpecific)) {
                hits.add(new Hit(n, score,matched==words.size()));
            }
        }
        boolean complete=hits.stream().anyMatch(Hit::complete);
        return hits.stream().filter(h->!complete || h.complete()).sorted(Comparator.comparingInt(Hit::score).reversed()
                        .thenComparing(h -> h.note().createdAt(), Comparator.reverseOrder())
                        .thenComparing(h -> h.note().id(), Comparator.reverseOrder()))
                .limit(limit).map(Hit::note).toList();
    }

    public static final Set<String> LABELS = Set.of("pass", "sdt", "stk", "taikhoan", "diachi", "sinhnhat",
            "email", "bienso", "wifi", "cccd", "mssv", "mst", "hochieu", "chiakhoa", "madon",
            "madatcho", "mavan", "mahopdong", "link", "banglai", "baohanh", "macua", "maphong");

    public static final java.util.regex.Pattern TAG=java.util.regex.Pattern.compile("(?U)(?<!\\S)#([\\p{L}][\\p{L}\\d_-]*)");

    public static Set<String> tags(String text) {
        return TAG.matcher(ChatLanguage.fold(text)).results().map(m->m.group(1)).collect(java.util.stream.Collectors.toSet());
    }

    public static boolean hasField(String question) {
        return keywords(question).stream().anyMatch(LABELS::contains);
    }

    public static String personKey(String s) {
        return s.replaceFirst("^(?:anh|chi|ban|co|chu|bac|em) ","");
    }

    public static String contactQuery(String query) {
        String f=fold(query).strip().replaceFirst("^(?:tim lai|tim|cho minh xin|cho toi xin) ","");
        if(!f.matches("^(?:sdt|email|sinhnhat|mssv) .+")) return "";
        return personKey(f.replaceFirst("^\\w+ (?:cua )?","")
                .replaceFirst(" (?:la gi|la j|la bao nhieu|bao nhieu|ngay nao|so may|la so may|khi nao|hom nao|la ngay nao)(?: nhi| vay)?$",""));
    }

    public static Set<String> keywords(String q) {
        Set<String> out = new LinkedHashSet<>();
        // “vé” và từ nối “về” cùng thành “ve” sau khi bỏ dấu.
        if (q != null && java.util.regex.Pattern.compile("(?iU)\\bvé\\b").matcher(q).find()) out.add("ve");
        String cleaned=fold(q).replaceAll("\\b(?:ghi chu|ghi nho|luu lai|da luu|luu|tim lai|nhac lai|doc lai|xem lai|cho xem|tra cuu|o dau|cho nao|de dau|cat dau|de o dau|cat o dau|so may|ngay nao|hom nao|luc nao|ten gi|moi nhat|gan nhat)\\b"," ");
        cleaned=cleaned.replaceAll("\\b(?:de|cat|nam o|nam cho|vay ta|ta|nha ban|hom bua|thong tin|cho xin|nhac lai)\\b"," ");
        for (String w : cleaned.split("[^\\p{L}\\p{N}]+")) {
            if (!w.isBlank() && !STOPWORDS.contains(w) && (w.length() >= 2 || w.chars().allMatch(Character::isDigit))) {
                out.add(w);
            }
        }
        return out;
    }

    public static String fold(String s) {
        String original=s==null?"":NoteLanguage.protectNames(s);
        return NoteVocabulary.normalize(ChatLanguage.terms(original)
                .replaceAll("\\b(?:so lien lac|so lien he|so di dong|hotline|phone|tel)\\b","sdt")
                .replaceAll("\\b(?:diachi email|hop thu dien tu|thu dien tu|e mail)\\b","email")
                .replaceAll("\\b(?:noi o|nha rieng|dia diem|dia chi nha)\\b","diachi")
                .replaceAll("\\b(?:chia khoa|chum chia|key)\\b","chiakhoa")
                .replaceAll("\\b(?:ho chieu|passport)\\b","hochieu")
                .replaceAll("\\b(?:bang lai(?: xe)?|giay phep lai xe|gplx)\\b","banglai")
                .replaceAll("\\b(?:ma don hang|ma don|ma dh|ma dhang|order id)\\b","madon")
                .replaceAll("\\b(?:ma van don|ma van chuyen|ma tra cuu don|tracking code|tracking)\\b","mavan")
                .replaceAll("\\b(?:ma dat cho|ma dat phong|ma dat ve|booking code|ma booking|booking|pnr)\\b","madatcho")
                .replaceAll("\\b(?:ma hop dong|so hop dong|ma hd)\\b","mahopdong")
                .replaceAll("\\b(?:ma vao cua|ma cua|ma khoa cua)\\b","macua")
                .replaceAll("\\b(?:so phong|ma phong|phong so)\\b","maphong")
                .replaceAll("\\b(?:duong link|duong dan|lien ket|url|link)\\b","link")
                .replaceAll("\\b(?:bao hanh|warranty)\\b","baohanh")
                .replaceAll("\\b(?:hoa don|bill|bien lai)\\b","hoadon")
                .replaceAll("\\b(?:bien ban hop|ghi chep cuoc hop|noi dung cuoc hop|cuoc hop|hop nhom)\\b","hop")
                .replaceAll("\\b(?:y tuong|idea)\\b","ytuong")
                .replaceAll("\\b(?:danh sach|checklist|list)\\b","danhsach")
                .replaceAll("\\b(?:do xe|gui xe|dau xe|bai xe|cho de xe|cho dau xe|vi tri xe)\\b","xe")
                .replaceAll("\\b(?:vi tien|bop tien|cai vi|cai bop)\\b","vi")
                .replaceAll("\\b(?:mat kinh|kinh mat|kinh can)\\b","kinh")
                .replaceAll("\\b(?:sac pin du phong|pin du phong)\\b","sac du phong")
                .replaceAll("[^\\p{L}\\p{N}]+", " "));
    }

    private NoteSearchRanker() {
    }
}
