package vn.botnhacviec.conversation.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.PhraseTeachingMessages;
import vn.botnhacviec.conversation.constants.PhraseTeachingPatterns;
import vn.botnhacviec.conversation.domain.ChatLesson;
import vn.botnhacviec.conversation.repository.ChatLessonRepository;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.time.VietnameseTimeParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PhraseTeachingServiceImpl implements PhraseTeachingService {
    private record Lesson(long id, String phrase, String meaning, boolean byAi) {}
    private record Draft(long user, String token, String phraseEnc, String meaningEnc, long previous, Instant until) {}
    private final ConcurrentHashMap<Long, Draft> drafts = new ConcurrentHashMap<>();
    private record Hint(long user, String token, String encrypted, boolean waiting, Instant until) {}
    private final ConcurrentHashMap<Long, Hint> hints = new ConcurrentHashMap<>();
    private final ChatLessonRepository repo;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final VietnameseTimeParser parser;

    public PhraseTeachingServiceImpl(ChatLessonRepository repo, CryptoService crypto, TimeProvider time, VietnameseTimeParser parser) {
        this.repo = repo;
        this.crypto = crypto;
        this.time = time;
        this.parser = parser;
    }

    private List<Lesson> lessons(Long uid) {
        return repo.findByUserIdOrderByIdDesc(uid).stream().map(l ->
                new Lesson(l.id(), crypto.decryptText(l.triggerEnc()), crypto.decryptText(l.meaningEnc()), l.byAi())).toList();
    }

    private static String clean(String s) {
        return TextNormalizer.nfc(s.strip()).replaceAll("\\s+", " ");
    }

    private static boolean reserved(String f) {
        return PhraseTeachingPatterns.CONTROL.matcher(f).find() || PhraseTeachingPatterns.TEACH.matcher(f).find()
                || PhraseTeachingPatterns.DONG_CO_OK_HOAN.matcher(f).matches();
    }

    @Override
    public Optional<String> expand(Long uid, String text) {
        String input = clean(text);
        String f = ChatLanguage.fold(input);
        if (reserved(f) || ChatInputParser.notePrefix(input).isPresent() || ChatLanguage.password(input)) return Optional.empty();
        String result = null;
        int longest = 0;
        for (Lesson lesson : lessons(uid)) {
            // Câu do AI đoán đi đường riêng, qua đủ các bước như câu mới
            if (lesson.byAi()) continue;
            String key = ChatLanguage.fold(lesson.phrase());
            if (!key.endsWith(" {x}")) {
                if (key.equals(f)) return Optional.of(lesson.meaning());
                continue;
            }
            String start = key.substring(0, key.length() - 3);
            if (start.length() > longest && f.startsWith(start) && input.length() > start.length()) {
                result = lesson.meaning().replace("{x}", input.substring(start.length()));
                longest = start.length();
            }
        }
        return Optional.ofNullable(result);
    }

    @Override
    public OutgoingMessage offer(Long uid, Long account, String text, OutgoingMessage fallback) {
        String phrase = clean(text);
        if (phrase.length() < 2 || phrase.length() > ConversationLimits.MAX_PHRASE || reserved(ChatLanguage.fold(phrase))
                || ChatLanguage.password(phrase) || phrase.matches("\\d+")) return fallback;
        String token = UUID.randomUUID().toString();
        hints.put(account, new Hint(uid, token, crypto.encryptText(phrase), false, time.now().plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS)));
        var rows = new ArrayList<>(fallback.buttons());
        rows.addAll(List.of(List.of(new Button(PhraseTeachingMessages.DAY_CAU_NAY, "teach:" + token)),
                List.of(new Button(PhraseTeachingMessages.GUI_CAU_NAY_DE_DAY, "share:" + token))));
        return new OutgoingMessage(fallback.text(), rows);
    }

    @Override
    public Optional<String> unclear(Long uid, Long account, String data) {
        var h = hints.get(account);
        if (h == null || h.waiting() || h.user() != uid.longValue() || !data.equals("share:" + h.token())
                || !time.now().isBefore(h.until()) || !hints.remove(account, h)) return Optional.empty();
        return Optional.of(crypto.decryptText(h.encrypted()));
    }

    @Override
    public String start(Long uid, Long account, String data) {
        var h = hints.get(account);
        if (h == null || h.waiting() || h.user() != uid.longValue() || !data.equals("teach:" + h.token())
                || !time.now().isBefore(h.until()) || !hints.replace(account, h,
                new Hint(uid, h.token(), h.encrypted(), true, time.now().plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS)))) {
            return PhraseTeachingMessages.NUT_DA_HET_HAN_DUNG;
        }
        return PhraseTeachingMessages.BAN_MUON_MINH_HIEU_CAU;
    }

    @Override
    public Optional<OutgoingMessage> control(AppUser user, Long account, String text) {
        drafts.remove(account);
        Hint hint = hints.remove(account);
        String f = ChatLanguage.fold(text);
        var teaching = PhraseTeachingPatterns.TEACH.matcher(f);
        if (teaching.find()) {
            String pair = TextNormalizer.nfc(text).substring(teaching.end());
            int at = pair.indexOf('=');
            if (at < 1) return Optional.of(OutgoingMessage.of(PhraseTeachingPatterns.HELP));
            return Optional.of(teach(user, account, clean(pair.substring(0, at)), clean(pair.substring(at + 1))));
        }
        if (PhraseTeachingPatterns.DAHOC_BOT_DA_HOC.matcher(f).matches()) {
            int page = f.startsWith("/dahoc ") ? Math.max(1, Integer.parseInt(f.substring(7))) : 1;
            return Optional.of(list(user.getId(), page));
        }
        if (PhraseTeachingPatterns.QUEN_MAU.matcher(f).matches()) {
            String arg = PhraseTeachingPatterns.QUEN_MAU_2.matcher(f).replaceFirst("");
            if (!PhraseTeachingPatterns.ID_NUMBER.matcher(arg).matches()) return say(PhraseTeachingMessages.XEM_DAHOC_ROI_NHAN_QUEN);
            return Optional.of(forget(user.getId(), account, Long.parseLong(arg)));
        }
        if (f.equals("/thu") || f.startsWith("/thu ")) {
            String input = text.substring(4).strip();
            if (input.isBlank()) return say(PhraseTeachingMessages.VI_DU_THU_DO_XE);
            var meaning = expand(user.getId(), input);
            String value = meaning.orElse(input);
            if (ChatLanguage.password(value)) return say(PhraseTeachingMessages.MINH_KHONG_HIEN_THI_THU);
            return say(PhraseTeachingMessages.CHI_XEM_THU_CHUA_THAY.formatted((meaning.isEmpty() ? PhraseTeachingMessages.CHUA_CO_MAU_KHOP
                    : PhraseTeachingMessages.HIEU_LA.formatted(value)), describe(user, value)));
        }
        if (hint != null && hint.waiting() && hint.user() == user.getId().longValue() && !text.startsWith("/")) {
            if (PhraseTeachingPatterns.HUY_THOI_BO_QUA.matcher(f).matches()) return say(PhraseTeachingMessages.DA_HUY_CHUA_HOC_MAU);
            if (!time.now().isBefore(hint.until())) return say(PhraseTeachingMessages.DA_HET_THOI_GIAN_DAY);
            return Optional.of(teach(user, account, crypto.decryptText(hint.encrypted()), clean(text)));
        }
        return Optional.empty();
    }

    private String describe(AppUser user, String value) {
        if (ChatInputParser.notePrefix(value).isPresent()) return PhraseTeachingMessages.LUU_GHI_CHU;
        return switch (ChatIntent.detect(value)) {
            case SAVE -> PhraseTeachingMessages.LUU_GHI_CHU;
            case ASK -> PhraseTeachingMessages.TRA_CUU_THONG_TIN;
            case SCHEDULE -> PhraseTeachingMessages.XEM_LICH;
            case NOTES -> PhraseTeachingMessages.XEM_GHI_CHU;
            case IGNORE -> PhraseTeachingMessages.KHONG_THUC_HIEN;
            case TRY_TIME -> ExpenseCommandParser.moneyStatement(value) ? PhraseTeachingMessages.GHI_SO_NHU_KHI_BAN.formatted(value)
                    : PhraseTeachingMessages.CHUA_CO_YEU_CAU_RO;
            case REMIND -> {
                var parsed = parser.parse(ChatLanguage.reminder(value), time.nowIn(user.zone()));
                if (!parsed.ok()) yield PhraseTeachingMessages.CHUA_RO_CACH_XU_LY;
                yield PhraseTeachingMessages.DAT_NHAC.formatted(parsed.eventAt().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")),
                        parsed.content(), (parsed.recurrence() == null ? "" : " · " + parsed.recurrence().describe()));
            }
        };
    }

    private OutgoingMessage teach(AppUser user, Long account, String phrase, String meaning) {
        return Decision.firstOf(new Lecture(user, account, phrase, meaning), null,
                this::checkLength, this::checkTemplate, this::askToSave);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class Lecture {
        private final AppUser user;
        private final Long account;
        private final String phrase;
        private final String meaning;
        private String key;
        private boolean template;

        private Lecture(AppUser user, Long account, String phrase, String meaning) {
            this.user = user;
            this.account = account;
            this.phrase = phrase;
            this.meaning = meaning;
        }
    }

    /** Mẫu và nghĩa có độ dài hợp lệ, không phải lệnh. */
    private Decision<OutgoingMessage> checkLength(Lecture turn) {
        turn.key = ChatLanguage.fold(turn.phrase);
        String value = ChatLanguage.fold(turn.meaning);
        if (turn.phrase.length() < 2 || turn.phrase.length() > ConversationLimits.MAX_PHRASE || turn.meaning.isBlank()
                || turn.meaning.length() > ConversationLimits.MAX_MEANING
                || reserved(turn.key) || reserved(value) || turn.key.equals(value) || ChatInputParser.notePrefix(turn.phrase).isPresent()
                || turn.key.matches("\\d+")) {
            return Decision.of(OutgoingMessage.of(PhraseTeachingMessages.CHON_CAU_RIENG_DAI_2));
        }
        return Decision.next();
    }

    /** Không dạy mật khẩu; {x} phải có ở cả hai vế. */
    private Decision<OutgoingMessage> checkTemplate(Lecture turn) {
        if (ChatLanguage.password(turn.phrase) || ChatLanguage.password(turn.meaning)) {
            return Decision.of(OutgoingMessage.of(PhraseTeachingMessages.MINH_KHONG_HOC_MAU_CHUA));
        }
        turn.template = turn.phrase.endsWith(" {x}");
        if (turn.template != turn.meaning.contains("{x}") || turn.phrase.contains("{") && !PhraseTeachingPatterns.ENDS_WITH_SLOT.matcher(turn.phrase).matches()
                || PhraseTeachingPatterns.HAS_BRACES.matcher(turn.phrase.replace("{x}", "")).matches()
                        || PhraseTeachingPatterns.HAS_BRACES.matcher(turn.meaning.replace("{x}", "")).matches()
                || turn.meaning.indexOf("{x}") != turn.meaning.lastIndexOf("{x}") || turn.meaning.startsWith("{x}")) {
            return Decision.of(OutgoingMessage.of(PhraseTeachingMessages.DAT_CUOI_CAU_MAU_VA));
        }
        return Decision.next();
    }

    /** Hiện nghĩa bot hiểu được rồi hỏi có lưu không. */
    private Decision<OutgoingMessage> askToSave(Lecture turn) {
        var known = lessons(turn.user.getId());
        var old = known.stream().filter(l -> ChatLanguage.fold(l.phrase()).equals(turn.key)).findFirst();
        long taught = known.stream().filter(l -> !l.byAi()).count();
        if (taught >= ConversationLimits.MAX_PHRASES && old.isEmpty()) return Decision.of(OutgoingMessage.of(PhraseTeachingMessages.BAN_DA_CO_MAU_XEM));
        String description = describe(turn.user, turn.meaning);
        if (description.startsWith(PhraseTeachingMessages.CHUA) && !turn.template) return Decision.of(OutgoingMessage.of(description));
        String question = PhraseTeachingMessages.CHI_LUU_MAU_CHUA_THUC.formatted((old.isPresent()
                ? PhraseTeachingMessages.THAY_NGHIA_CU_CUA : PhraseTeachingMessages.HOC_CACH_HIEU), turn.phrase, turn.meaning,
                (turn.template ? PhraseTeachingMessages.PHAN_SE_DUOC_THAY_BANG : description));
        return Decision.of(prompt(turn.user.getId(), turn.account, turn.phrase, turn.meaning, old.map(Lesson::id).orElse(0L), question));
    }

    private OutgoingMessage list(Long uid, int page) {
        var all = lessons(uid);
        int start = (page - 1) * ConversationLimits.PHRASES_PER_PAGE;
        if (start >= all.size()) return OutgoingMessage.of(all.isEmpty() ? PhraseTeachingMessages.CHUA_CO_MAU_NAO_NHAN
                : PhraseTeachingMessages.HET_DANH_SACH_XEM_DAHOC);
        var sb = new StringBuilder(PhraseTeachingMessages.MAU_DA_HOC.formatted(all.size()));
        all.stream().skip(start).limit(ConversationLimits.PHRASES_PER_PAGE).forEach(l -> sb.append("\n#").append(l.id()).append(" · ")
                .append(l.byAi() ? PhraseTeachingMessages.BY_AI : "").append(l.phrase()).append(" → ").append(l.meaning()).append("\n"));
        if (start + ConversationLimits.PHRASES_PER_PAGE < all.size()) sb.append("\nTrang sau /dahoc ").append(page + 1);
        return OutgoingMessage.of(sb.append(PhraseTeachingMessages.QUEN_MOT_MAU_BANG_KEM).toString());
    }

    private OutgoingMessage forget(Long uid, Long account, long id) {
        return lessons(uid).stream().filter(l -> l.id() == id).findFirst()
                .map(l -> prompt(uid, account, l.phrase(), null, id, PhraseTeachingMessages.QUEN_MAU_LICH_VA_GHI.formatted(l.phrase())))
                .orElseGet(() -> OutgoingMessage.of(PhraseTeachingMessages.KHONG_CO_MAU_NAY_TRONG));
    }

    private OutgoingMessage prompt(Long uid, Long account, String phrase, String meaning, long previous, String question) {
        String token = UUID.randomUUID().toString();
        drafts.put(account, new Draft(uid, token, crypto.encryptText(phrase), crypto.encryptText(meaning), previous, time.now()
                .plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS)));
        return new OutgoingMessage(PhraseTeachingMessages.XAC_NHAN_TRONG_5_PHUT.formatted(question), List.of(List.of(
                new Button(meaning == null ? PhraseTeachingMessages.QUEN_MAU : PhraseTeachingMessages.HOC_CACH_NAY, "learn:y:" + token),
                new Button(PhraseTeachingMessages.HUY, "learn:n:" + token))));
    }

    @Override
    @Transactional
    public Optional<String> answer(Long uid, Long account, String text) {
        Draft draft = drafts.get(account);
        if (draft == null || draft.user() != uid.longValue() || !time.now().isBefore(draft.until())) return Optional.empty();
        String f = PhraseTeachingPatterns.ENDING_STOPS.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        if (PhraseTeachingPatterns.DONG_OK_OKE_UH.matcher(f).matches()) return Optional.of(press(uid, account, "learn:y:" + draft.token()));
        return PhraseTeachingPatterns.HUY_THOI_KHONG_BO.matcher(f).matches() ? Optional.of(press(uid, account, "learn:n:" + draft.token())) : Optional.empty();
    }

    @Override
    @Transactional
    public String press(Long uid, Long account, String data) {
        Draft draft = drafts.get(account);
        if (draft == null || draft.user() != uid.longValue() || !time.now().isBefore(draft.until())
                || !(data.equals("learn:y:" + draft.token()) || data.equals("learn:n:" + draft.token()))
                || !drafts.remove(account, draft)) return PhraseTeachingMessages.YEU_CAU_KHONG_CON_HIEU;
        if (data.startsWith("learn:n:")) return PhraseTeachingMessages.DA_HUY_KHONG_THAY_DOI;
        String phrase = crypto.decryptText(draft.phraseEnc());
        var matching = lessons(uid).stream().filter(l -> ChatLanguage.fold(l.phrase()).equals(ChatLanguage.fold(phrase))).toList();
        if ((matching.isEmpty() ? 0L : matching.getFirst().id()) != draft.previous()) return PhraseTeachingMessages.MAU_DA_THAY_DOI_BAN;
        matching.forEach(l -> repo.deleteById(l.id()));
        if (draft.meaningEnc() == null) return PhraseTeachingMessages.DA_QUEN_MAU_NAY;
        var saved = repo.save(new ChatLesson(uid, draft.phraseEnc(), draft.meaningEnc()));
        return PhraseTeachingMessages.DA_HOC_MAU_NHAN_THU.formatted(saved.id());
    }

    @Override
    public void clear(Long account) {
        drafts.remove(account);
        hints.remove(account);
    }

    @Override
    @Scheduled(fixedDelay = 300000)
    public void expire() {
        Instant now = time.now();
        drafts.entrySet().removeIf(e -> !now.isBefore(e.getValue().until()));
        hints.entrySet().removeIf(e -> !now.isBefore(e.getValue().until()));
    }

    private static Optional<OutgoingMessage> say(String text) { return Optional.of(OutgoingMessage.of(text)); }
}
