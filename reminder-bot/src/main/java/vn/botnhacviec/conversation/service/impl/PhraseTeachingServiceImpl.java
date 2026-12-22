package vn.botnhacviec.conversation.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.domain.ChatLesson;
import vn.botnhacviec.conversation.repository.ChatLessonRepository;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.user.domain.AppUser;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Service
public class PhraseTeachingServiceImpl implements PhraseTeachingService {
    private static final String HELP = """
            🎓 Dạy mình cách bạn thường nói
            • học: đi gym = nhắc tôi mỗi tối 7h tập gym
            • học: đỗ xe {x} = ghi: xe mình để ở {x}
            • học: xe đâu = tìm xe
            Bấm “Học cách này” rồi dùng câu bên trái. {x} là phần bạn tự điền.
            /thu đỗ xe B2 — xem thử, không lưu hay đặt lịch
            /dahoc — xem các mẫu · /quen 12 — quên mẫu #12
            Dạy lại cùng câu để đổi nghĩa. Không dùng mật khẩu làm ví dụ.""";
    private static final Pattern TEACH = Pattern.compile("^(?:/(?:hoc|day|train)(?:\\s+|$)|(?:hoc|day bot|day ban)\\s*:\\s*)");
    private static final Pattern CONTROL = Pattern.compile("^(?:/|xoa\\b|sua\\b|huy\\b|xac nhan\\b|doi (?:lai|thanh|sang)\\b|cap nhat\\b|quen mau\\b|da hoc gi\\b|bot da hoc gi\\b)");
    private record Lesson(long id, String phrase, String meaning) {}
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
                new Lesson(l.id(), crypto.decryptText(l.triggerEnc()), crypto.decryptText(l.meaningEnc()))).toList();
    }

    private static String clean(String s) {
        return TextNormalizer.nfc(s.strip()).replaceAll("\\s+", " ");
    }

    private static boolean reserved(String f) {
        return CONTROL.matcher(f).find() || TEACH.matcher(f).find()
                || f.matches("dong y|co|ok|hoan tac|quen ngu canh|(?:toi |minh )?(?:da tra|vua tra|no|vay them) .*");
    }

    @Override
    public Optional<String> expand(Long uid, String text) {
        String input = clean(text);
        String f = ChatLanguage.fold(input);
        if (reserved(f) || ChatInputParser.notePrefix(input).isPresent() || ChatLanguage.password(input)) return Optional.empty();
        String result = null;
        int longest = 0;
        for (Lesson lesson : lessons(uid)) {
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
        if (phrase.length() < 2 || phrase.length() > 100 || reserved(ChatLanguage.fold(phrase))
                || ChatLanguage.password(phrase) || phrase.matches("\\d+")) return fallback;
        String token = UUID.randomUUID().toString();
        hints.put(account, new Hint(uid, token, crypto.encryptText(phrase), false, time.now().plusSeconds(300)));
        var rows = new java.util.ArrayList<>(fallback.buttons());
        rows.addAll(List.of(List.of(new Button("🎓 Dạy câu này", "teach:" + token)),
                List.of(new Button("📨 Gửi câu này để dạy bot", "share:" + token))));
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
                new Hint(uid, h.token(), h.encrypted(), true, time.now().plusSeconds(300)))) {
            return "Nút đã hết hạn. Dùng /hoc để dạy lại nhé.";
        }
        return "Bạn muốn mình hiểu câu đó thế nào? Gửi một câu như “mai 8h họp nhóm” hoặc “tìm xe”. Nhắn “hủy” để bỏ qua.";
    }

    @Override
    public Optional<OutgoingMessage> control(AppUser user, Long account, String text) {
        drafts.remove(account);
        Hint hint = hints.remove(account);
        String f = ChatLanguage.fold(text);
        var teaching = TEACH.matcher(f);
        if (teaching.find()) {
            String pair = TextNormalizer.nfc(text).substring(teaching.end());
            int at = pair.indexOf('=');
            if (at < 1) return Optional.of(OutgoingMessage.of(HELP));
            return Optional.of(teach(user, account, clean(pair.substring(0, at)), clean(pair.substring(at + 1))));
        }
        if (f.matches("/dahoc(?: \\d{1,5})?|(?:bot )?da hoc gi[?]?")) {
            int page = f.startsWith("/dahoc ") ? Math.max(1, Integer.parseInt(f.substring(7))) : 1;
            return Optional.of(list(user.getId(), page));
        }
        if (f.matches("/quen(?: .*)?|quen mau .+")) {
            String arg = f.replaceFirst("^(?:/quen|quen mau)\\s*#?", "");
            if (!arg.matches("\\d{1,18}")) return say("Xem /dahoc rồi nhắn /quen kèm mã mẫu, ví dụ /quen 12.");
            return Optional.of(forget(user.getId(), account, Long.parseLong(arg)));
        }
        if (f.equals("/thu") || f.startsWith("/thu ")) {
            String input = text.substring(4).strip();
            if (input.isBlank()) return say("Ví dụ /thu đỗ xe B2");
            var meaning = expand(user.getId(), input);
            String value = meaning.orElse(input);
            if (ChatLanguage.password(value)) return say("Mình không hiển thị thử nội dung mật khẩu.");
            return say("🧪 Chỉ xem thử, chưa thay đổi dữ liệu.\n" + (meaning.isEmpty() ? "Chưa có mẫu khớp." : "Hiểu là “" + value + "”")
                    + "\n" + describe(user, value));
        }
        if (hint != null && hint.waiting() && hint.user() == user.getId().longValue() && !text.startsWith("/")) {
            if (f.matches("huy|thoi|bo qua|cancel")) return say("Đã hủy, chưa học mẫu nào.");
            if (!time.now().isBefore(hint.until())) return say("Đã hết thời gian dạy câu này. Nhắn /hoc để bắt đầu lại.");
            return Optional.of(teach(user, account, crypto.decryptText(hint.encrypted()), clean(text)));
        }
        return Optional.empty();
    }

    private String describe(AppUser user, String value) {
        if (ChatInputParser.notePrefix(value).isPresent()) return "📝 Lưu ghi chú";
        return switch (ChatIntent.detect(value)) {
            case SAVE -> "📝 Lưu ghi chú";
            case ASK -> "🔍 Tra cứu thông tin";
            case SCHEDULE -> "📅 Xem lịch";
            case NOTES -> "📖 Xem ghi chú";
            case IGNORE -> "Không thực hiện";
            case TRY_TIME -> ExpenseCommandParser.moneyStatement(value) ? "💸 Ghi sổ như khi bạn tự nhắn “" + value + "”" : "Chưa có yêu cầu rõ. Dùng “nhắc tôi …” để đặt lịch, “ghi: …” để lưu hoặc “tìm …” để tra cứu.";
            case REMIND -> {
                var parsed = parser.parse(ChatLanguage.reminder(value), time.nowIn(user.zone()));
                if (!parsed.ok()) yield "Chưa rõ cách xử lý. Hãy thêm giờ, “ghi:” hoặc “tìm”.";
                yield "⏰ Đặt nhắc " + parsed.eventAt().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"))
                        + " — " + parsed.content() + (parsed.recurrence() == null ? "" : " · " + parsed.recurrence().describe());
            }
        };
    }

    private OutgoingMessage teach(AppUser user, Long account, String phrase, String meaning) {
        String key = ChatLanguage.fold(phrase);
        String value = ChatLanguage.fold(meaning);
        if (phrase.length() < 2 || phrase.length() > 100 || meaning.isBlank() || meaning.length() > 500
                || reserved(key) || reserved(value) || key.equals(value) || ChatInputParser.notePrefix(phrase).isPresent()
                || key.matches("\\d+")) {
            return OutgoingMessage.of("Chọn câu riêng dài 2–100 ký tự, nghĩa tối đa 500 ký tự. Không dùng lệnh, câu sửa, xóa hoặc xác nhận làm mẫu.");
        }
        if (ChatLanguage.password(phrase) || ChatLanguage.password(meaning)) {
            return OutgoingMessage.of("Mình không học mẫu chứa mật khẩu. Bạn dùng ví dụ khác nhé.");
        }
        boolean template = phrase.endsWith(" {x}");
        if (template != meaning.contains("{x}") || phrase.contains("{") && !phrase.matches("[^{}]+ \\{x}")
                || phrase.replace("{x}", "").matches(".*[{}].*") || meaning.replace("{x}", "").matches(".*[{}].*")
                || meaning.indexOf("{x}") != meaning.lastIndexOf("{x}") || meaning.startsWith("{x}")) {
            return OutgoingMessage.of("Đặt {x} ở cuối câu mẫu và dùng đúng một lần trong nghĩa. Ví dụ học: đỗ xe {x} = ghi: xe mình để ở {x}");
        }
        var known = lessons(user.getId());
        var old = known.stream().filter(l -> ChatLanguage.fold(l.phrase()).equals(key)).findFirst();
        if (known.size() >= 100 && old.isEmpty()) return OutgoingMessage.of("Bạn đã có 100 mẫu. Xem /dahoc để bỏ mẫu ít dùng.");
        String description = describe(user, meaning);
        if (description.startsWith("Chưa") && !template) return OutgoingMessage.of(description);
        String question = (old.isPresent() ? "Thay nghĩa cũ của" : "Học cách hiểu") + " “" + phrase + "” → “" + meaning + "”?\n"
                + (template ? "Phần {x} sẽ được thay bằng nội dung bạn nhập." : description)
                + "\nChỉ lưu mẫu, chưa thực hiện.";
        return prompt(user.getId(), account, phrase, meaning, old.map(Lesson::id).orElse(0L), question);
    }

    private OutgoingMessage list(Long uid, int page) {
        var all = lessons(uid);
        int start = (page - 1) * 5;
        if (start >= all.size()) return OutgoingMessage.of(all.isEmpty() ? "Chưa có mẫu nào. Nhắn /hoc để xem ví dụ." : "Hết danh sách. Xem /dahoc.");
        var sb = new StringBuilder("🎓 Mẫu đã học (" + all.size() + ")\n");
        all.stream().skip(start).limit(5).forEach(l -> sb.append("\n#").append(l.id()).append(" · ")
                .append(l.phrase()).append(" → ").append(l.meaning()).append("\n"));
        if (start + 5 < all.size()) sb.append("\nTrang sau /dahoc ").append(page + 1);
        return OutgoingMessage.of(sb.append("\nQuên một mẫu bằng /quen kèm mã.").toString());
    }

    private OutgoingMessage forget(Long uid, Long account, long id) {
        return lessons(uid).stream().filter(l -> l.id() == id).findFirst()
                .map(l -> prompt(uid, account, l.phrase(), null, id, "Quên mẫu “" + l.phrase() + "”? Lịch và ghi chú đã tạo vẫn được giữ."))
                .orElseGet(() -> OutgoingMessage.of("Không có mẫu này trong /dahoc của bạn."));
    }

    private OutgoingMessage prompt(Long uid, Long account, String phrase, String meaning, long previous, String question) {
        String token = UUID.randomUUID().toString();
        drafts.put(account, new Draft(uid, token, crypto.encryptText(phrase), crypto.encryptText(meaning), previous, time.now().plusSeconds(300)));
        return new OutgoingMessage(question + "\nXác nhận trong 5 phút.", List.of(List.of(
                new Button(meaning == null ? "🗑️ Quên mẫu" : "✅ Học cách này", "learn:y:" + token),
                new Button("❌ Hủy", "learn:n:" + token))));
    }

    @Override
    @Transactional
    public Optional<String> answer(Long uid, Long account, String text) {
        Draft draft = drafts.get(account);
        if (draft == null || draft.user() != uid.longValue() || !time.now().isBefore(draft.until())) return Optional.empty();
        String f = ChatLanguage.fold(text).replaceFirst("[.!]+$", "").strip();
        if (f.matches("dong y|ok|oke|u|uh|xac nhan|dung roi|hoc di|luu|luu di")) return Optional.of(press(uid, account, "learn:y:" + draft.token()));
        return f.matches("huy|thoi|khong|bo qua") ? Optional.of(press(uid, account, "learn:n:" + draft.token())) : Optional.empty();
    }

    @Override
    @Transactional
    public String press(Long uid, Long account, String data) {
        Draft draft = drafts.get(account);
        if (draft == null || draft.user() != uid.longValue() || !time.now().isBefore(draft.until())
                || !(data.equals("learn:y:" + draft.token()) || data.equals("learn:n:" + draft.token()))
                || !drafts.remove(account, draft)) return "Yêu cầu không còn hiệu lực.";
        if (data.startsWith("learn:n:")) return "Đã hủy, không thay đổi mẫu.";
        String phrase = crypto.decryptText(draft.phraseEnc());
        var matching = lessons(uid).stream().filter(l -> ChatLanguage.fold(l.phrase()).equals(ChatLanguage.fold(phrase))).toList();
        if ((matching.isEmpty() ? 0L : matching.getFirst().id()) != draft.previous()) return "Mẫu đã thay đổi. Bạn xem lại /dahoc nhé.";
        matching.forEach(l -> repo.deleteById(l.id()));
        if (draft.meaningEnc() == null) return "Đã quên mẫu này.";
        var saved = repo.save(new ChatLesson(uid, draft.phraseEnc(), draft.meaningEnc()));
        return "Đã học mẫu #" + saved.id() + ". Nhắn /thu kèm câu để thử.";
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
