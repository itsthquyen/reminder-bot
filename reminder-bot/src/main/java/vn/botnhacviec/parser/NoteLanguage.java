package vn.botnhacviec.parser;

import java.util.Optional;
import java.util.regex.Pattern;

/** Only strip conversational framing. Never rewrite the value of a saved note. */
public final class NoteLanguage {
    private NoteLanguage() {}

    private static final String ME="(?:minh|toi|tui|to|em|t|mk)";
    private static final String HELP="(?:giup|dum|gium|ho|cho)";
    private static final String ADDRESS="^(?:(?:e |nay )?bot(?: oi)?[,! ]+)?";
    private static final Pattern LITERAL=Pattern.compile(ADDRESS+"(?:ghi(?: *nho| chu| lai)?|luu(?: lai)?|note|save)\\s*:\\s*");
    private static final Pattern SAVE=Pattern.compile(ADDRESS
            +"(?:(?:hay|lam on|nho ban|ban|giup "+ME+"|"+ME+" muon) )?"
            +"(?:luu(?: lai)?(?: vao (?:so tay|ghi chu)| thanh ghi chu)?|ghi (?:nho|chu|lai|nhanh)(?: lai)?|"
            +"(?:tao|them|viet) (?:cho "+ME+" )?(?:mot |1 )?ghi chu(?: moi)?|"
            +"(?:note|save)(?: lai)?|nho (?:giup|ho|dum|gium|la|rang)|hay nho|"
            +"ghi (?="+HELP+" ))"
            +"(?: "+HELP+" "+ME+"\\b| (?:giup|gium|dum)\\b|(?<= giup| gium| dum| ho) "+ME+"\\b)?(?: rang\\b)?(?:\\s*[:,-]\\s*|\\s+)");
    private static final Pattern QUESTION=Pattern.compile("(?s).*(?:\\?|\\b(?:da luu gi|luu chua|ghi gi|o dau|la gi|la j|la ai|bao nhieu|may gio|khi nao|con khong|duoc khong|duoc ko|nao nhi|gi vay|hom nao|ngay nao|dang luu gi))\\s*[.!]*$");
    private static final Pattern RELATIVE=Pattern.compile("^(?:ghi chu|note) (?:cua (?:minh|toi)|(?:gan|moi) nhat|(?:vua|moi|da) (?:luu|ghi)|hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)|thu (?:nhat|hai|ba|tu|nam|sau|bay|tam|chin|muoi|\\d+)|so \\d+|#\\d+|cuoi cung)(?: ve .+| la gi| co gi)?[.!?]*$");
    private static final Pattern READ=Pattern.compile("^(?:(?:tim|kiem|tim kiem|mo|xem|doc|gui|lay|tra cuu|liet ke|loc)(?: lai)?(?: "+HELP+" "+ME+")?|cho "+ME+" (?:xem|doc|xin)(?: lai)?|nhac lai cho "+ME+")"
            +" (?:cac |nhung |tat ca )?(?:ghi chu|note|thong tin da luu|noi dung da luu|danh sach da luu)\\b");
    private static final Pattern SAVED=Pattern.compile("^(?:"+ME+" )?(?:da |vua |moi )?(?:luu|ghi|ghi chu|note) (?:nhung )?(?:gi|cai gi|gi ve .+)(?: .*)?$");
    private static final Pattern PERIOD=Pattern.compile("\\b(?:hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)"
            +"|(?<=ghi chu |da luu |note )(?:ngay \\d{1,2}/\\d{1,2}(?:/\\d{4})?|thang \\d{1,2}(?:/\\d{4})?))\\b");
    private static final Pattern FIELD_QUERY=Pattern.compile("^(?:(?:cho (?:toi|minh) (?:xem|xin)|tim lai|doc lai|nhac lai(?: cho (?:toi|minh))?) )?"
            +"(?:ma (?:dat (?:cho|phong|ve)|don hang|don|booking|van don|van chuyen|hop dong|sinh vien)|"
            +"so (?:hop dong|lien he|lien lac|phong)|tracking|booking|pnr|duong dan|link|email|sdt|bienso|diachi|mssv|mst)\\b.*");

    public static boolean fieldQuestion(String text) {
        String f=ChatLanguage.terms(text);
        return FIELD_QUERY.matcher(f).matches() && !f.matches(".*\\b(?:dat lich|hen gio|phut nua|gio nua|tieng nua)\\b.*")
                && (f.endsWith("?") || f.matches(".*\\b(?:la gi|la j|so may|may nhi|o dau|bao nhieu|ten gi|dau roi)\\b.*"));
    }

    public static boolean recall(String input) {
        String f=ChatLanguage.fold(input).replaceFirst("[?!.]+$","").strip();
        return RELATIVE.matcher(f).matches() || READ.matcher(f).find() || SAVED.matcher(f).matches()
                || f.matches("(?:ghi chu|note) (?:ngay \\d{1,2}/\\d{1,2}|thang \\d{1,2})(?:/\\d{4})?")
                || f.matches("(?:tim|loc|xem|liet ke) (?:lai )?(?:cac )?(?:ghi chu )?(?:gan nhan |co the |the )?#[a-z][a-z0-9_-]*")
                || f.matches("(?:hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)) (?:toi |minh |tui )?(?:da )?(?:luu|ghi|ghi chu|note) (?:nhung )?gi.*")
                || f.matches("(?:ghi chu|note) .+ (?:da luu|minh da luu|toi da luu|con khong|o dau|la gi|gi vay)")
                || f.matches("(?:xem|gui|doc|mo|tim) lai (?:cai|muc|thong tin|noi dung) (?:vua|moi|da) (?:luu|ghi).*");
    }

    public static Optional<String> save(String raw) {
        String text=TextNormalizer.nfc(raw.strip());
        String f=ChatLanguage.fold(text);
        var literal=LITERAL.matcher(f);
        if(literal.find()) return Optional.of(text.substring(literal.end()).strip());
        var m=SAVE.matcher(f);
        if(!m.find() || recall(text) || QUESTION.matcher(f).matches()) return Optional.empty();
        // “Nhổ răng” and “nhớ rằng” have the same accent-free spelling.
        String prefix=TextNormalizer.lower(text.substring(0,m.end()));
        if(prefix.matches("(?s).*\\b(?:nhổ|nhỏ|nhỡ|răng)\\b.*")
                || prefix.endsWith("nho rang ") && f.substring(m.end()).matches("^(?:khon|ham|sua|sau|het|\\d+).*"))
            return Optional.empty();
        String value=text.substring(m.end()).strip();
        if(value.isEmpty() || ChatLanguage.fold(value).matches("sau|lai|giup|ho|dum|gium|chua|gi|gi nhi|gi khong")) return Optional.empty();
        if(f.matches("^ghi (?:giup|ho|dum|gium) .*") &&
                ChatLanguage.fold(value).matches("^(?:khoan )?(?:thu|chi|no|vay|tra|nhac)\\b.*")) return Optional.empty();
        if(!ChatLanguage.sensitive(value) && !value.contains("://"))
            value=value.replaceFirst("(?iuU)(?:,? (?:nhé|nha|nhe|nha bot|giùm mình|giúp mình|hộ mình|giúp tôi|hộ tôi|nhé bot))[.!]*$","");
        return Optional.of(value);
    }

    public static String period(String input) {
        var m=PERIOD.matcher(ChatLanguage.fold(input));
        return recall(input) && m.find()?m.group():"";
    }

    public static String topic(String input) {
        String f=ChatLanguage.fold(input.replaceAll("(?U)\\bMinh\\b","tenminh").replaceAll("(?iuU)\\bHồng\\b","tenhong"))
                .replaceFirst("[?!.]+$","").strip();
        if(!recall(input)) return input;
        if(f.matches("(?:xem|gui|doc|mo|tim) lai (?:cai|muc|thong tin|noi dung) (?:vua|moi) (?:luu|ghi)")) return "";
        f=PERIOD.matcher(f).replaceFirst("").strip();
        f=READ.matcher(f).replaceFirst("").strip();
        if (f.matches(".*#[a-z][a-z0-9_-]*"))
            f=f.replaceFirst("^(?:(?:tim|loc|xem|liet ke) (?:lai )?)?(?:gan nhan |co the |the )?(?=#)","");
        return f.replaceFirst("^(?:ghi chu|note)\\b","").strip()
                .replaceFirst("^(?:(?:toi|minh|tui|em) )?(?:(?:da|vua|moi) )?(?:luu|ghi chu|ghi|note) (?:nhung )?gi\\b","")
                .strip().replaceFirst("^(?:moi nhat|gan nhat|cuoi cung|(?:vua|moi|da) (?:luu|ghi))\\b","")
                .strip().replaceFirst("^(?:la gi|co gi)$","").replaceFirst("^(?:ve|lien quan (?:den|toi)|co tu khoa|chua tu|co chu|co tu|co nhac den|tu khoa) ","")
                .replaceFirst(" (?:moi nhat|gan nhat|cuoi cung|(?:minh |toi )?da luu|da ghi|vay|nhi|khong|nhe)$","").strip();
    }

    public static boolean newest(String input) {
        return ChatLanguage.fold(input).matches(".*\\b(?:moi nhat|gan nhat|cuoi cung|vua luu|vua ghi|moi luu)\\b.*");
    }
}
