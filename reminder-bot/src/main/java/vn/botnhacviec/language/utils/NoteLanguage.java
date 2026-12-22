package vn.botnhacviec.language.utils;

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
            +"(?:(?:hay|lam on|nho ban|ban|giup "+ME+"|"+ME+" muon|ban giup "+ME+"|phien ban) )?"
            +"(?:(?:luu|ghi|note)(?: lai)? "+HELP+" "+ME+" (?:vao (?:so tay|ghi chu)|noi dung sau:|thong tin nay:)|"
            +"(?:ghi|them|viet|chep)(?: lai)? vao (?:so tay|so ghi chu|ghi chu|muc ghi chu)|"
            +"(?:tao|them|luu) (?:mot |1 )?(?:ban note|note moi)|note nhanh|chep lai|"
            +"luu(?: lai)?(?: vao (?:so tay|ghi chu|so ghi chu|muc ghi chu)| thanh ghi chu)?|ghi (?:nho|chu|lai|nhanh)(?: lai)?|"
            +"(?:tao|them|viet) (?:cho "+ME+" )?(?:mot |1 )?ghi chu(?: moi)?|"
            +"(?:note|save)(?: lai)?|nho (?:giup|ho|dum|gium|la|rang)|hay nho|"
            +"ghi (?="+HELP+" ))"
            +"(?: "+HELP+" "+ME+"\\b| (?:giup|gium|dum)\\b|(?<= giup| gium| dum| ho) "+ME+"\\b)?(?: rang\\b)?(?:\\s*[:,-]\\s*|\\s+)");
    private static final Pattern QUESTION=Pattern.compile("(?s).*(?:\\?|\\b(?:da luu gi|luu chua|ghi gi|o dau|la gi|la j|la ai|bao nhieu|may gio|khi nao|con khong|duoc khong|duoc ko|nao nhi|gi vay|hom nao|ngay nao|dang luu gi))\\s*[.!]*$");
    private static final Pattern RELATIVE=Pattern.compile("^(?:ghi chu|note) (?:cua (?:minh|toi)|(?:gan|moi) nhat|(?:vua|moi|da) (?:luu|ghi)|hom (?:nay|qua|kia)|tuan (?:nay|truoc)|thang (?:nay|truoc)|thu (?:nhat|hai|ba|tu|nam|sau|bay|tam|chin|muoi|\\d+)|so \\d+|#\\d+|cuoi cung)(?: ve .+| la gi| co gi)?[.!?]*$");
    private static final Pattern READ=Pattern.compile("^(?:(?:tim|kiem|tim kiem|mo|xem|doc|gui|lay|tra cuu|liet ke|loc|hien thi|dua|luc)(?: lai)?(?: "+HELP+" "+ME+")?(?: trong)?|"
            +"cho "+ME+" (?:xem|doc|xin|coi)(?: lai)?|nhac lai cho "+ME+"|"+ME+" (?:muon|can) (?:tim|xem|doc|coi)(?: lai)?)"
            +" (?:cac |nhung |tat ca |tat ca cac |cai |ban |mau |[1-5] )?(?:ghi chu|note|thong tin da luu|noi dung da luu|danh sach da luu)\\b");
    private static final Pattern FIND_TOPIC=Pattern.compile("^(?:(?:trong )?(?:cac |nhung )?(?:ghi chu|note) (?:nao |gi )?(?:co nhac (?:den|toi)|co noi (?:ve|den)|lien quan (?:den|toi)|chua cum tu|chua tu khoa|chua tu|co chu|co tu|ve)|"
            +"(?:truoc day |hom bua |lan truoc |hoi nay )?(?:"+ME+" )?(?:co |da |tung )?(?:ghi chu|ghi lai|note|luu lai|luu|ghi) (?:nhung )?gi (?:ve|lien quan den)|"
            +"(?:tim|kiem|luc|xem|doc)(?: lai)? (?:trong )?(?:cac |nhung )?(?:ghi chu|note) (?:ve|lien quan den|co nhac den)) +(.+)$");
    private static final Pattern RECENT=Pattern.compile("^(?:[1-5] )?(?:ghi chu|note) (?:moi nhat|gan nhat|vua luu|vua ghi|gan day|moi day|moi luu|moi ghi|gan day nhat)(?: cua "+ME+")?$");
    private static final Pattern COUNT=Pattern.compile("\\b([1-5]) (?:ghi chu|note)\\b");
    private static final Pattern POLITE=Pattern.compile("^(?:(?:e |nay )?bot(?: oi)?[,! ]+)?(?:(?:lam on|phien ban|ban oi,?|ban) )?");

    private static String question(String input) {
        String text=input.strip().replaceFirst("[?!.]+$","").strip()
                .replaceFirst(",? (?:nhé|nhe|nhỉ|nha|với|dùm mình|giúp mình|hộ mình|giúp tôi|đi bạn|được không)$","");
        return POLITE.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
    }

    public static int resultLimit(String input,int maximum) {
        if (!recall(input)) return maximum;
        var count=COUNT.matcher(question(input));
        if(count.find()) return Math.min(maximum,Integer.parseInt(count.group(1)));
        return newest(input)?1:maximum;
    }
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
        String f=question(input);
        return RELATIVE.matcher(f).matches() || READ.matcher(f).find() || SAVED.matcher(f).matches()
                || RECENT.matcher(f).matches() || FIND_TOPIC.matcher(f).matches() &&
                        (f.contains(" nao ") || f.contains(" gi ") || input.contains("?") || f.startsWith("trong "))
                || f.matches("(?:ghi chu|note) nao\\b.*")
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
        if(!m.find() || recall(text) || QUESTION.matcher(f).matches() ||
                f.matches(".*\\b(?:dung luu|khoi luu|chua can luu|luu chua|da ghi chua|hay khong|chua nhi|co khong)\\b[.!?]*$")) return Optional.empty();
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
        if(!recall(input)) return input;
        String f=question(protectNames(input));
        if(f.matches("(?:xem|gui|doc|mo|tim) lai (?:cai|muc|thong tin|noi dung) (?:vua|moi) (?:luu|ghi)")) return "";
        f=PERIOD.matcher(f).replaceFirst("").strip();
        if(RECENT.matcher(f).matches()) return "";
        var about=FIND_TOPIC.matcher(f);
        if(about.matches()) return about.group(1).replaceFirst(" (?:moi nhat|gan nhat|vay|khong)$","").strip();
        f=READ.matcher(f).replaceFirst("").strip();
        f=f.replaceFirst("^(?:gan day|moi day|moi ghi|moi nhat|gan nhat)(?: cua "+ME+")?$","");
        if (f.matches(".*#[a-z][a-z0-9_-]*"))
            f=f.replaceFirst("^(?:(?:tim|loc|xem|liet ke) (?:lai )?)?(?:gan nhan |co the |the )?(?=#)","");
        return f.replaceFirst("^(?:ghi chu|note)\\b","").strip()
                .replaceFirst("^(?:(?:toi|minh|tui|em) )?(?:(?:da|vua|moi) )?(?:luu|ghi chu|ghi|note) (?:nhung )?gi\\b","")
                .strip().replaceFirst("^(?:moi nhat|gan nhat|cuoi cung|(?:vua|moi|da) (?:luu|ghi))\\b","")
                .strip().replaceFirst("^(?:la gi|co gi)$","").replaceFirst("^(?:ve|lien quan (?:den|toi)|co tu khoa|chua cum tu|chua tu khoa|chua tu|co chu|co tu|co nhac den|tu khoa|co noi ve|voi tu khoa) ","")
                .replaceFirst(" (?:moi nhat|gan nhat|cuoi cung|(?:minh |toi )?da luu|da ghi|vay|khong|nhe)$","").strip();
    }

    public static boolean newest(String input) {
        return ChatLanguage.fold(input).matches(".*\\b(?:moi nhat|gan nhat|cuoi cung|vua luu|vua ghi|moi luu|moi ghi)\\b.*");
    }

    public static String protectNames(String input) {
        return input.replaceAll("(?U)\\bMinh\\b","tenminh").replaceAll("(?iuU)\\bHồng\\b","tenhong")
                .replaceAll("(?U)\\bNhi\\b","tennhi").replaceAll("(?U)\\bNhư\\b","tennhu");
    }

    private static final String CONTACT_FIELD="email|e-mail|mail|sdt|so dien thoai|so dt|so lien he|so lien lac|dia chi|dchi|sinh nhat|sn|bien so xe|bsx|ma sinh vien|mssv|mst";
    private static final Pattern CONTACT=Pattern.compile("^("+CONTACT_FIELD+") (?:cua )?([a-z]+(?:[ '-][a-z]+){0,6}?)(?:\\s*[:=]| la | ngay (?=\\d)| (?=\\+?\\d|\\S+@))");
    private static final Pattern NEXT_FIELD=Pattern.compile("^(?:the |vay )?(?:con )?("+CONTACT_FIELD+")(?: (?:cua )?(?:ban ay|nguoi do|anh ay|chi ay|co ay|ban do))?(?: thi sao| nua| la gi| bao nhieu)?$");
    private static final Pattern OTHER=Pattern.compile("^(?:the |vay )?con (?:cua )?([a-z]+(?:[ '-][a-z]+){0,5}?)(?: (thi sao|thi the nao|nua))?$");

    /** Match the label and name only, never reuse a stored value as a query. */
    public record Contact(String field,String person) {}

    public static Optional<Contact> contact(String value) {
        if(value==null || value.contains("\n")) return Optional.empty();
        String text=TextNormalizer.nfc(value.strip());
        var match=CONTACT.matcher(ChatLanguage.fold(text));
        if(!match.find()) return Optional.empty();
        String field=ChatLanguage.terms(match.group(1)).replaceAll("so lien (he|lac)","sdt");
        return Optional.of(new Contact(field,text.substring(match.start(2),match.end(2))));
    }

    public static boolean followUp(String input) {
        String f=ChatLanguage.fold(input);
        return OTHER.matcher(f).matches() || NEXT_FIELD.matcher(f).matches();
    }

    public static Optional<String> continueFrom(String input,String previous) {
        var contact=contact(previous);
        if(contact.isEmpty()) return Optional.empty();
        String f=ChatLanguage.fold(input);
        var field=NEXT_FIELD.matcher(f);
        if(field.matches() && !field.group(1).equals(f))
            return Optional.of("tìm ghi chú "+field.group(1)+" "+contact.get().person());
        var other=OTHER.matcher(f);
        if(!other.matches() || other.group(1).matches("(?:bao nhieu|hom qua|hom nay|lai|tuan .*|thang .*|no .*|ai|gi|may|bao gio|lich .*)"))
            return Optional.empty();
        String who=input.substring(other.start(1),other.end(1));
        if(other.group(2)==null && !Character.isUpperCase(who.codePointAt(0))) return Optional.empty();
        return Optional.of("tìm ghi chú "+contact.get().field()+" "+who);
    }
}
