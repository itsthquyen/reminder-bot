package vn.botnhacviec.language.utils;

import vn.botnhacviec.language.constants.NoteLanguageMessages;
import vn.botnhacviec.language.constants.NoteLanguagePatterns;

import java.util.Optional;

/** Only strip conversational framing. Never rewrite the value of a saved note. */
public final class NoteLanguage {
    private NoteLanguage() {}

    private static String question(String input) {
        String text=NoteLanguagePatterns.NHE_NHI_NHA_VOI.matcher(NoteLanguagePatterns.QUESTION_PATTERN.matcher(input.strip())
                .replaceFirst("").strip()).replaceFirst("");
        return NoteLanguagePatterns.POLITE.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
    }

    public static int resultLimit(String input,int maximum) {
        if (!recall(input)) return maximum;
        var count=NoteLanguagePatterns.COUNT.matcher(question(input));
        if(count.find()) return Math.min(maximum,Integer.parseInt(count.group(1)));
        return newest(input)?1:maximum;
    }

    public static boolean fieldQuestion(String text) {
        String f=ChatLanguage.terms(text);
        return NoteLanguagePatterns.FIELD_QUERY.matcher(f).matches() && !NoteLanguagePatterns.DAT_LICH_HEN_GIO.matcher(f).matches()
                && (f.endsWith("?") || NoteLanguagePatterns.LA_GI_SO_MAY.matcher(f).matches());
    }

    public static boolean recall(String input) {
        String f=question(input);
        return NoteLanguagePatterns.RELATIVE.matcher(f).matches() || NoteLanguagePatterns.READ.matcher(f).find()
                || NoteLanguagePatterns.SAVED.matcher(f).matches()
                || NoteLanguagePatterns.RECENT.matcher(f).matches() || NoteLanguagePatterns.FIND_TOPIC.matcher(f).matches() &&
                        (f.contains(" nao ") || f.contains(" gi ") || input.contains("?") || f.startsWith("trong "))
                || NoteLanguagePatterns.GHI_CHU_NOTE_NAO.matcher(f).matches()
                || NoteLanguagePatterns.GHI_CHU_NOTE_NGAY.matcher(f).matches()
                || NoteLanguagePatterns.TIM_LOC_XEM_LIET.matcher(f).matches()
                || NoteLanguagePatterns.HOM_NAY_QUA_KIA.matcher(f).matches()
                || NoteLanguagePatterns.GHI_CHU_NOTE_DA.matcher(f).matches()
                || NoteLanguagePatterns.XEM_GUI_DOC_MO.matcher(f).matches();
    }

    public static Optional<String> save(String raw) {
        String text=TextNormalizer.nfc(raw.strip());
        String f=ChatLanguage.fold(text);
        var literal=NoteLanguagePatterns.LITERAL.matcher(f);
        if(literal.find()) return Optional.of(text.substring(literal.end()).strip());
        var m=NoteLanguagePatterns.SAVE.matcher(f);
        if(!m.find() || recall(text) || NoteLanguagePatterns.QUESTION.matcher(f).matches() ||
                NoteLanguagePatterns.DUNG_LUU_KHOI_CHUA.matcher(f).matches()) return Optional.empty();
        // “Nhổ răng” and “nhớ rằng” have the same accent-free spelling.
        String prefix=TextNormalizer.lower(text.substring(0,m.end()));
        if(NoteLanguagePatterns.NHO_RANG.matcher(prefix).matches()
                || prefix.endsWith("nho rang ") && NoteLanguagePatterns.KHON_HAM_SUA_SAU.matcher(f.substring(m.end())).matches())
            return Optional.empty();
        String value=text.substring(m.end()).strip();
        // “Lưu đúng chưa, đọc lại coi” là câu hỏi. Phải so chữ có dấu vì “lưu chùa Bái Đính” là ghi chú thật
        if(NoteLanguagePatterns.SAVED_YET.matcher(TextNormalizer.lower(value)).matches()) return Optional.empty();
        if(value.isEmpty() || NoteLanguagePatterns.SAU_LAI_GIUP_HO.matcher(ChatLanguage.fold(value)).matches()) return Optional.empty();
        if(NoteLanguagePatterns.GHI_GIUP_HO_DUM.matcher(f).matches() &&
                NoteLanguagePatterns.KHOAN_THU_CHI_NO.matcher(ChatLanguage.fold(value)).matches()) return Optional.empty();
        if(!ChatLanguage.sensitive(value) && !value.contains("://"))
            value=NoteLanguagePatterns.NHE_NHA_BOT_GIUM.matcher(value).replaceFirst("");
        return Optional.of(value);
    }

    public static String period(String input) {
        var m=NoteLanguagePatterns.PERIOD.matcher(ChatLanguage.fold(input));
        return recall(input) && m.find()?m.group():"";
    }

    public static String topic(String input) {
        if(!recall(input)) return input;
        String f=question(protectNames(input));
        if(NoteLanguagePatterns.XEM_GUI_DOC_MO_2.matcher(f).matches()) return "";
        f=NoteLanguagePatterns.PERIOD.matcher(f).replaceFirst("").strip();
        if(NoteLanguagePatterns.RECENT.matcher(f).matches()) return "";
        var about=NoteLanguagePatterns.FIND_TOPIC.matcher(f);
        if(about.matches()) return NoteLanguagePatterns.MOI_NHAT_GAN_VAY.matcher(about.group(1)).replaceFirst("").strip();
        f=NoteLanguagePatterns.READ.matcher(f).replaceFirst("").strip();
        f=NoteLanguagePatterns.GAN_DAY_MOI_GHI.matcher(f).replaceFirst("");
        if (NoteLanguagePatterns.TOPIC_PATTERN.matcher(f).matches())
            f=NoteLanguagePatterns.TIM_LOC_XEM_LIET_2.matcher(f).replaceFirst("");
        return Rewrite.apply(NoteLanguagePatterns.MOI_NHAT_GAN_CUOI_2.matcher(
                NoteLanguagePatterns.TOI_MINH_TUI_EM.matcher(NoteLanguagePatterns.GHI_CHU_NOTE.matcher(f).replaceFirst("").strip())
                .replaceFirst("")
                .strip()).replaceFirst("")
                .strip(),
                Rewrite.first(NoteLanguagePatterns.LA_GI_CO, ""),
                Rewrite.first(NoteLanguagePatterns.VE_LIEN_QUAN_DEN, ""),
                Rewrite.first(NoteLanguagePatterns.MOI_NHAT_GAN_CUOI, "")).strip();
    }

    public static boolean newest(String input) {
        return NoteLanguagePatterns.MOI_NHAT_GAN_CUOI_3.matcher(ChatLanguage.fold(input)).matches();
    }

    public static String protectNames(String input) {
        return Rewrite.apply(input,
                Rewrite.every(NoteLanguagePatterns.MINH, "tenminh"),
                Rewrite.every(NoteLanguagePatterns.HONG, "tenhong"),
                Rewrite.every(NoteLanguagePatterns.NHI, "tennhi"),
                Rewrite.every(NoteLanguagePatterns.NHU, "tennhu"));
    }

    /** Match the label and name only, never reuse a stored value as a query. */
    public record Contact(String field,String person) {}

    public static Optional<Contact> contact(String value) {
        if(value==null || value.contains("\n")) return Optional.empty();
        String text=TextNormalizer.nfc(value.strip());
        var match=NoteLanguagePatterns.CONTACT.matcher(ChatLanguage.fold(text));
        if(!match.find()) return Optional.empty();
        String field=NoteLanguagePatterns.SO_LIEN_HE_LAC.matcher(ChatLanguage.terms(match.group(1))).replaceAll("sdt");
        return Optional.of(new Contact(field,text.substring(match.start(2),match.end(2))));
    }

    public static boolean followUp(String input) {
        String f=ChatLanguage.fold(input);
        return NoteLanguagePatterns.OTHER.matcher(f).matches() || NoteLanguagePatterns.NEXT_FIELD.matcher(f).matches();
    }

    public static Optional<String> continueFrom(String input,String previous) {
        var contact=contact(previous);
        if(contact.isEmpty()) return Optional.empty();
        String f=ChatLanguage.fold(input);
        var field=NoteLanguagePatterns.NEXT_FIELD.matcher(f);
        if(field.matches() && !field.group(1).equals(f))
            return Optional.of(NoteLanguageMessages.TIM_GHI_CHU.formatted(field.group(1), contact.get().person()));
        var other=NoteLanguagePatterns.OTHER.matcher(f);
        if(!other.matches() || NoteLanguagePatterns.BAO_NHIEU_HOM_QUA.matcher(other.group(1)).matches())
            return Optional.empty();
        String who=input.substring(other.start(1),other.end(1));
        if(other.group(2)==null && !Character.isUpperCase(who.codePointAt(0))) return Optional.empty();
        return Optional.of(NoteLanguageMessages.TIM_GHI_CHU.formatted(contact.get().field(), who));
    }
}
