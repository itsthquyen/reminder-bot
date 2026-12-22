package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.service.ItemEditService;
import vn.botnhacviec.conversation.service.ReminderFollowUpResolver;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.service.ReminderService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class ReminderFollowUpResolverImpl implements ReminderFollowUpResolver {

    private static final Pattern PAST = Pattern.compile("(?U).*\\b(?:hôm qua|hôm trước|hôm kia|tối qua|sáng qua|chiều qua|bữa trước|bình thường|hồi trước|mọi khi|trước đây|hom qua|hom truoc)\\b.*");
    // ------------------------------------------------------------------ bot vừa nhắc xong

    private static final FollowUpText.Words DONE = FollowUpText.Words.of("ok oke okie ừ uh vâng dạ rồi mình tôi vừa mới đánh dấu đã cho hết xong xuôi làm hoàn thành done lâu đó nhé nha đấy à uống gọi tắt ăn đi tưới nộp mua việc này");

    private final ReminderService reminders;
    private final ConversationMemoryService conversationMemoryService;
    private final VietnameseTimeParser parser;
    private final ChoicePromptService choicePromptService;
    private final ReminderPhraseTranslator reminderPhraseTranslator;
    private final ItemEditService edits;

    public ReminderFollowUpResolverImpl(
            ReminderService reminders,
            ConversationMemoryService conversationMemoryService,
            VietnameseTimeParser parser,
            ChoicePromptService choicePromptService,
            ReminderPhraseTranslator reminderPhraseTranslator,
            ItemEditService edits) {
        this.reminders = reminders;
        this.conversationMemoryService = conversationMemoryService;
        this.parser = parser;
        this.choicePromptService = choicePromptService;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
        this.edits = edits;
    }

    @Override
    public PhraseStep fired(AppUser user, long account, RecentItem recent, String s, String g, String f, LocalDateTime now, boolean chosen) {
        var found = reminders.any(user.getId(), recent.reminder());
        if (found.isEmpty()) return null;
        var item = found.get();
        boolean plain = FollowUpText.plain(s);
        if (f.matches("(?:u |uh |ok |oke )?(?:biet roi|nho roi|cam on.*|ok|oke|okie|u|uh|vang|da)")) return PhraseStep.say("👍");
        // Đúng việc vừa nhắc thì hiểu là đã làm: "uống rồi" sau "uống thuốc"
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (f.matches(".*\\b(?:xong|roi|done|hoan thanh|da lam)\\b.*") && !f.matches(".*\\b(?:chua|khong|nua|lai|mai|sao)\\b.*")
                && (FollowUpText.left(f, DONE, true).isEmpty() || f.matches("(?:da |vua |moi )?" + Pattern.quote(first) + "(?: xong)?(?: roi)?(?: nhe| nha)?"))) {
            var which = which(user, account, item, chosen, f);
            if (which != null) return which;
            reminders.act(user, item.getId(), ReminderService.Action.DONE);
            conversationMemoryService.answered(account, item.getId());
            if (conversationMemoryService.fired(account).isEmpty()) conversationMemoryService.touchedReminder(account, item.getId());
            return PhraseStep.say("✅ Đã đánh dấu xong: " + item.getContent() + (item.isRecurring() ? "\n🔁 Lần tới: " + VnFormat.when(EverydayText.at(item, user), now.toLocalDate()) : ""));
        }
        String n = TimeWords.normalize(s, now.toLocalDate());
        var wait = FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "nhắc tiếp sau hoãn đợi chờ snooze khoan từ lát chưa làm bận đang xong tẹo giờ nay cùng vào lúc báo gọi kêu nhở");
        var span = FollowUpText.span(n);
        LocalDateTime at = null;
        if (span != null && FollowUpText.left(span.rest(), wait, plain).isEmpty()) at = now.plusMinutes(span.minutes());
        var timed = at == null ? FollowUpText.timed(n) : null;
        if (timed != null && FollowUpText.left(timed.rest(), wait, plain).isEmpty() && !f.matches(".*\\b(?:nghi|khoi|khong can)\\b.*")) {
            var parsed = parser.parse("nhắc " + timed.phrase(), now);
            if (parsed.ok() && parsed.recurrence() == null)
                at = timed.clock() || !timed.date() ? parsed.eventAt() : parsed.eventAt().toLocalDate().atTime(PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.eventTime(item, user));
        }
        if (at == null && f.matches(".*\\b(?:lat|ti|chut|teo|sau)\\b.*") && f.matches(".*\\b(?:nua|nhac|sau)\\b.*") && FollowUpText.left(s, wait, plain).isEmpty()) at = now.plusMinutes(10);
        if (at != null) {
            if (!at.isAfter(now)) return PhraseStep.say("Giờ này đã qua rồi. Bạn chọn giờ khác nhé. Chưa đổi lịch.");
            var which = which(user, account, item, chosen, f);
            if (which != null) return which;
            var moved = reminders.postpone(user, item.getId(), at.withSecond(0).withNano(0));
            if (moved.isEmpty()) return null;
            conversationMemoryService.answered(account, item.getId());
            conversationMemoryService.touchedReminder(account, moved.get().getId());
            return PhraseStep.say("⏰ Sẽ nhắc lại: " + moved.get().getContent() + "\n" + VnFormat.when(at.withSecond(0).withNano(0), now.toLocalDate()));
        }
        if (f.matches("(?:van )?(?:chua|chua (?:xong|lam|duoc|lam duoc|kip|lam kip|lam xong))(?: nua| dau| a| nhe)*"))
            return new PhraseStep(null, choicePromptService.ask(account, "“" + item.getContent() + "” chưa xong à? Bao lâu nữa mình nhắc lại?", null,
                    new ChoiceOption("10 phút nữa", "10 phút nữa nhắc lại"), new ChoiceOption("1 tiếng nữa", "1 tiếng nữa nhắc lại"), new ChoiceOption("Mai, cùng giờ", "mai nhắc lại")));
        return null;
    }

    /** Vừa nhắc nhiều việc cùng lúc mà câu trả lời không nói việc nào: hỏi lại thay vì đoán. */
    private PhraseStep which(AppUser user, long account, Reminder item, boolean chosen, String said) {
        if (chosen) return null;
        var several = conversationMemoryService.fired(account).stream().map(id -> reminders.any(user.getId(), id)).flatMap(Optional::stream).toList();
        if (several.size() < 2 || !several.stream().map(Reminder::getId).toList().contains(item.getId())) return null;
        String first = ChatLanguage.fold(item.getContent()).split(" ")[0];
        if (said.contains(first) && several.stream().filter(r -> ChatLanguage.fold(r.getContent()).startsWith(first)).count() == 1) return null;
        return new PhraseStep(null, choicePromptService.ask(account, "Mình vừa nhắc " + several.size() + " việc. Bạn đang nói việc nào?", null,
                several.stream().limit(6).map(r -> new ChoiceOption(r.getContent(), "lịch #" + r.getId() + ": " + said)).toArray(ChoiceOption[]::new)));
    }

    private static final class PartTime {
        static boolean of(String phrase) { return Pattern.compile(FollowUpText.F + "\\b(?:sáng|trưa|chiều|tối|đêm)\\b").matcher(phrase).find(); }
    }

    // ------------------------------------------------------------------ lịch nhắc

    /** Lịch mà câu nói tới, cùng phần câu còn lại sau khi bỏ chỗ gọi tên lịch. */
    private record Ref(Reminder item, String rest, List<Reminder> several) {}

    private Ref refer(AppUser user, RecentItem recent, List<Reminder> items, String s) {
        String f = ChatLanguage.fold(s);
        var m = Pattern.compile("\\b(?:cai|lich|viec|muc|so)(?: so| thu)? (dau tien|dau|nhat|hai|ba|bon|sau cung|cuoi cung|cuoi|sau|[1-9])\\b(?!h|:|/| gio| ruoi| tieng| phut)").matcher(f);
        if (items.size() > 1 && m.find() && !(m.group().matches(".* (?:hai|ba|sau)") && !m.group().contains("thu") && !m.group(1).equals("sau"))) {
            int i = switch (m.group(1)) { case "dau tien", "dau", "nhat" -> 1; case "hai" -> 2; case "ba" -> 3; case "bon" -> 4; case "sau", "cuoi", "sau cung", "cuoi cung" -> items.size(); default -> Integer.parseInt(m.group(1)); };
            if (i <= items.size()) return new Ref(items.get(i - 1), cut(s, m.start(), m.end()), null);
        }
        m = Pattern.compile("\\b(?:cai |lich )(?:kia|con lai)\\b").matcher(f);
        if (m.find() && items.size() == 2 && recent.reminder() != null)
            return new Ref(items.get(items.get(0).getId().equals(recent.reminder()) ? 1 : 0), cut(s, m.start(), m.end()), null);
        m = Pattern.compile("\\b(?:cai |lich )?(?:luc )?(\\d{1,2})(?:h|g|:| gio)(\\d{2})?(?= (?:doi|doi lich|chuyen|sang|thanh|dat)|$)").matcher(f);
        if (items.size() > 1 && m.find() && (m.end() < f.length() || f.matches("^(?:thoi )?(?:huy|xoa|bo|khoi).*"))) {
            var at = LocalTime.of(Math.min(23, Integer.parseInt(m.group(1))), m.group(2) == null ? 0 : Math.min(59, Integer.parseInt(m.group(2))));
            var hits = items.stream().filter(r -> EverydayText.eventTime(r, user).equals(at) || EverydayText.eventTime(r, user).equals(at.plusHours(12))).toList();
            if (hits.size() == 1) return new Ref(hits.getFirst(), cut(s, m.start(), m.end()), null);
        }
        m = Pattern.compile("\\b(?:cai |lich )(?:buoi )?(sang|trua|chieu|toi)\\b(?= (?:doi|chuyen|sang|thanh|huy|bo)|$)").matcher(f);
        if (items.size() > 1 && m.find()) {
            String part = m.group(1);
            var hits = items.stream().filter(r -> { int h = EverydayText.eventTime(r, user).getHour(); return switch (part) { case "sang" -> h < 11; case "trua" -> h >= 11 && h < 14; case "chieu" -> h >= 12 && h < 18; default -> h >= 18; }; }).toList();
            if (hits.size() == 1) return new Ref(hits.getFirst(), cut(s, m.start(), m.end()), null);
        }
        return new Ref(null, s, null);
    }

    private static String cut(String s, int a, int b) { return (s.substring(0, a) + " " + s.substring(b)).replaceAll("\\s+", " ").strip(); }

    /** Phần còn lại là tên của đúng một lịch: trả về lịch đó. Trống khi không khớp lịch nào. */
    private static List<Reminder> named(List<Reminder> items, List<String> words) {
        String key = TextNormalizer.fold(String.join(" ", words));
        return key.length() < 2 ? List.of() : items.stream().filter(r -> (" " + ChatLanguage.fold(r.getContent()) + " ").contains(" " + key + " ")).toList();
    }

    @Override
    public PhraseStep reminder(UserContext ctx, long account, RecentItem recent, String s, String g, String raw, LocalDateTime now, boolean talking) {
        var user = ctx.user();
        String low = TextNormalizer.lower(s);
        if (PAST.matcher(low).matches() || g.matches(".*\\b(?:neu|gia su|khong biet|ngan sach|khoan|ban tin|vi)\\b.*")
                || g.contains("ghi chu") && !g.matches("(?:them ghi chu|ghi chu them)\\b.*")) return null;
        var items = reminders.upcoming(user.getId());
        if (items.isEmpty()) return null;
        boolean live = recent.reminder() != null && ("R".equals(recent.last()) || "F".equals(recent.last()));
        boolean plain = FollowUpText.plain(s);
        var ref = refer(user, recent, items, s);
        Reminder focus = ref.item() != null ? ref.item() : recent.reminder() == null ? null : items.stream().filter(r -> r.getId().equals(recent.reminder())).findFirst().orElse(null);
        boolean pointed = ref.item() != null;
        String t = ref.rest(), tf = ChatLanguage.fold(t), n = TimeWords.normalize(t, now.toLocalDate());

        // Hủy: "bỏ đi", "không cần nữa", "khỏi đá bóng nữa, xóa đi", "cái họp bỏ đi"
        if (tf.matches(".*\\b(?:huy|xoa|bo|khoi|dung nhac|go|dep|tat|dung lai|ngung|khong can|ko can|k can|hong can|khong nhac)\\b.*") && !tf.matches(".*\\d.*|.*\\bthi\\b.*") && FollowUpText.timed(n) == null) {
            var words = FollowUpText.left(t, FollowUpText.DROP, plain);
            if (words.isEmpty() && focus != null && (live && !talking || pointed)) return drop(user, account, focus);
            if (!words.isEmpty() && words.size() <= 5) {
                var hits = named(items, words);
                if (hits.size() == 1) return drop(user, account, hits.getFirst());
                if (hits.size() > 1) return several(user, account, hits, "Bạn muốn hủy lịch nào?", i -> "hủy cái số " + i, now);
            }
        }
        if (raw.contains(",") && ChatLanguage.fold(raw).matches(".*\\b(?:huy|xoa|bo)\\b.*") && live && focus != null) {
            // "khỏi đá bóng nữa, xóa đi": tên lịch nằm ở vế trước
            var hits = named(items, FollowUpText.left(raw.substring(0, raw.lastIndexOf(',')), FollowUpText.DROP, plain));
            if (hits.size() == 1 && FollowUpText.left(s, FollowUpText.DROP, plain).isEmpty()) return drop(user, account, hits.getFirst());
        }
        if (focus != null && focus.isRecurring() && (live && !talking || pointed)) {
            var step = weekdays(ctx, account, focus, t, tf, n, plain, now);
            if (step != null) return step;
        }
        if (live && !talking && focus != null) {
            // Nhắc trước
            var early = FollowUpText.span(n);
            if (early != null && tf.matches(".*\\b(?:nhac|bao)\\b.*") && tf.matches(".*\\b(?:truoc|som)\\b.*")
                    && FollowUpText.left(early.rest(), FollowUpText.Words.of(FollowUpText.BASE, "nhắc báo trước sớm giờ khoảng nhớ thêm đặt"), plain).isEmpty())
                return reminderPhraseTranslator.changed(user, account, focus, null, null, false, (int) early.minutes(), null);
            // Lặp lại
            var every = Pattern.compile("\\b(?:(?:hang|moi|hằng|theo|dinh ky) (ngay|tuan|thang)|(ngay|hom|tuan|thang) nao cung|daily)\\b").matcher(tf);
            if (every.find() && FollowUpText.timed(n) == null && FollowUpText.left(t, FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "nó hàng mỗi hằng theo ngày tuần tháng nào cũng hôm đều nhắc lặp chạy một 1 lần lịch cố định kỳ như cứ daily"), plain).isEmpty()) {
                var at = EverydayText.at(focus, user);
                String unit = every.group(1) != null ? every.group(1) : every.group(2) == null ? "ngay" : every.group(2);
                var rule = switch (unit) {
                    case "tuan" -> Recurrence.weekly(Set.of(at.getDayOfWeek()), at.toLocalTime());
                    case "thang" -> Recurrence.monthly(at.getDayOfMonth(), at.toLocalTime());
                    default -> Recurrence.daily(at.toLocalTime());
                };
                return reminderPhraseTranslator.changed(user, account, focus, at, rule, true, null, null);
            }
            var content = content(user, account, focus, s, tf, raw, now);
            if (content != null) return content;
        }
        // Hỏi lại lịch vừa đặt
        if (live && !talking && focus != null && !g.matches("(?:bay gio )?(?:la )?may gio roi.*|gio la may gio.*") && g.matches(".*\\b(?:may|nao|gi|chua|xem|doc|nhac lai)\\b.*") && FollowUpText.timed(n) == null
                && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "ấy thế mấy giờ hôm nào đặt gì đấy lịch lúc rồi xem lại nhắc đọc chưa đã được lưu khi ngày bữa việc mai"), plain).isEmpty())
            return PhraseStep.say("📅 " + focus.getContent() + " · " + VnFormat.when(EverydayText.at(focus, user), now.toLocalDate())
                    + (focus.isRecurring() ? "\n🔁 " + focus.recurrenceRule().describe() : "") + "\nĐã đặt rồi, tới giờ mình nhắc bạn.");

        if (g.matches(".*\\b(?:may gio|khi nao|luc nao|hom nao|ngay nao)\\b.*") && FollowUpText.timed(n) == null) {
            var hits = named(items, FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "mấy giờ khi nào lúc hôm ngày ấy thế bữa"), plain));
            if (hits.size() == 1) return PhraseStep.say("📅 " + hits.getFirst().getContent() + " · " + VnFormat.when(EverydayText.at(hits.getFirst(), user), now.toLocalDate()));
        }
        // Lùi, sớm theo khoảng thời gian
        var span = FollowUpText.span(n);
        boolean towards = tf.matches(".*\\b(?:toi|den|sang|thanh|luc)\\b.*\\d.*") && !tf.matches(".*\\b(?:lui|tre|muon|som|hoan|cham|them|cong) .*(?:tieng|phut|ngay|tuan|p)\\b.*");
        if (span != null && !towards && (!span.hours() || tf.matches(".*\\b(?:lui|tre|muon|som|them|cong|cham|hoan) (?:lai |hon |len |them )?\\d.*")) && tf.matches(".*\\b(?:lui|tre|muon|som|hoan|cham|them|cong|day|keo|noi|doi|len|xuong)\\b.*") && !tf.matches(".*\\b(?:nhac|bao) .*")) {
            var words = FollowUpText.left(span.rest(), FollowUpText.SHIFT_FILL, plain);
            var hits = words.isEmpty() ? List.<Reminder>of() : named(items, words);
            var item = words.isEmpty() ? focus : hits.size() == 1 ? hits.getFirst() : null;
            if (item != null && (!words.isEmpty() || pointed || live && !talking)) {
                boolean earlier = tf.matches(".*\\bsom\\b.*") || tf.matches(".*\\b(?:day|keo|doi|dua)?.*\\blen\\b.*") && !tf.matches(".*\\b(?:lui|tre|muon)\\b.*");
                return shift(user, account, item, earlier ? -span.minutes() : span.minutes());
            }
        }
        // Giờ hoặc ngày mới
        var timed = FollowUpText.timed(n);
        if (timed == null || g.matches(".*\\b(?:chua|khong|duoc)\\b.*") && !raw.contains("được không") && !raw.contains("không phải") || n.matches(FollowUpText.F + ".* (?:rồi|roi)(?: à| hả| sao| đấy)?$")) return null;
        var words = FollowUpText.left(timed.rest(), FollowUpText.TIME_FILL, plain);
        boolean also = tf.matches(".*\\b(?:cung vay|cung the|cung nhac|cung$|y vay|y nhu|nhu vay|y the)\\b.*|^(?:ca|them|dat them|copy sang) .*\\bnua$|^(?:ca|them|dat them) .*");
        if (also && timed.date() && !timed.clock() && live && !talking && focus != null && !focus.isRecurring()
                && FollowUpText.left(timed.rest(), FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "cũng vậy thế y như cả thêm nhắc giờ đó chang copy lịch lúc"), plain).isEmpty()) {
            var parsed = parser.parse("nhắc " + timed.phrase(), now);
            if (parsed.ok()) return PhraseStep.as("nhắc tôi " + VnFormat.time(EverydayText.eventTime(focus, user)).replace(':', 'h') + " " + parsed.eventAt().format(java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy")) + " " + focus.getContent());
        }
        if (live && !talking && !words.isEmpty() && timed.clock() && (also || ChatLanguage.fold(raw).matches("^(?:a )?(?:con|va|them|tien the|ca)\\b.*|.*\\bnua(?: nhe| nha)?$")) && named(items, words).isEmpty()) {
            String task = timed.rest().replaceFirst(FollowUpText.F + "^(?:[\\s,:]|(?:à|còn|và|cả|thêm|đặt|nhắc|tiện thể|cái|nữa|lịch|mình|cho|giúp)(?=[\\s:]))+", "").replaceFirst(FollowUpText.F + "(?:[\\s,]|(?<=\\s)(?:nữa|nhé|nha))+$", "").replaceAll("\\s+", " ").strip();
            if (task.length() >= 2) return PhraseStep.as("nhắc tôi " + timed.phrase() + " " + task);
        }
        if (also && !words.isEmpty()) return null;
        if (words.isEmpty()) {
            if (focus == null || !pointed && (!live || talking) && !(recent.at() > 0 && FollowUpText.marked(raw))) return null;
            return reminderPhraseTranslator.moveTo(user, account, focus, timed.phrase(), now);
        }
        // "cái họp mai dời 9h": ngày đứng cạnh tên chỉ để gọi đúng lịch
        var hits = named(items, words);
        if (hits.isEmpty()) return null;
        String when = timed.phrase();
        if (timed.clock() && timed.date() && Pattern.compile(FollowUpText.F + "\\b(?:mai|hôm nay|thứ \\S+|ngày \\S+)\\b.*\\b(?:dời|đổi|chuyển|sang)\\b").matcher(n).find()) {
            var clock = Pattern.compile(FollowUpText.F + "\\b(?:dời|đổi|chuyển|sang|qua|thành)\\b(.*)$").matcher(n);
            if (clock.find() && FollowUpText.timed(clock.group(1)) != null) when = FollowUpText.timed(clock.group(1)).phrase();
        }
        final String value = when;
        if (hits.size() == 1) return reminderPhraseTranslator.moveTo(user, account, hits.getFirst(), value, now);
        return several(user, account, hits, "Bạn muốn đổi lịch nào sang " + value + "?", i -> "dời cái số " + i + " sang " + value, now);
    }

    private PhraseStep drop(AppUser user, long account, Reminder item) {
        var prompt = edits.selectItem(user, account, true, item.getId(), true);
        return new PhraseStep(null, new OutgoingMessage("“" + item.getContent() + "” lúc " + VnFormat.time(EverydayText.eventTime(item, user)) + ". " + prompt.text(), prompt.buttons()));
    }

    private PhraseStep several(AppUser user, long account, List<Reminder> hits, String question, java.util.function.IntFunction<String> text, LocalDateTime now) {
        var all = reminders.upcoming(user.getId()).stream().map(Reminder::getId).toList();
        return new PhraseStep(null, choicePromptService.ask(account, question, null, hits.stream().limit(6)
                .map(r -> new ChoiceOption(r.getContent() + " · " + VnFormat.when(EverydayText.at(r, user), now.toLocalDate()), text.apply(all.indexOf(r.getId()) + 1))).toArray(ChoiceOption[]::new)));
    }

    private PhraseStep shift(AppUser user, long account, Reminder item, long minutes) {
        var old = EverydayText.at(item, user);
        var at = old.plusMinutes(minutes);
        var rule = item.isRecurring() ? item.recurrenceRule().changeTime(old.toLocalTime(), at.toLocalTime()) : null;
        return reminderPhraseTranslator.changed(user, account, item, at, rule, item.isRecurring(), null, null);
    }

    /** Đổi việc cần nhắc hoặc ghi thêm vào việc đó. */
    private PhraseStep content(AppUser user, long account, Reminder item, String s, String f, String raw, LocalDateTime now) {
        if (FollowUpText.span(s) != null || FollowUpText.timed(TimeWords.normalize(s, now.toLocalDate())) != null || MoneyMention.has(ChatLanguage.fold(MoneyWords.expand(s)))) return null;
        String whole = raw.strip(), wf = ChatLanguage.fold(whole);
        var add = Pattern.compile("^(?:a |va |thoi )*(?:nho (?=mang|cam|dem|chuan bi|in |xin )|them ghi chu |ghi chu them:? |note them |ghi them |bo sung |nhac ca |nhac luon |nhac them |kem theo(?: la)? |them(?: la)? |va (?=mang|cam|dem))(?:la |nho )?(.+?)(?: nua| nhe| nha)*$").matcher(wf);
        if (wf.startsWith("va ") && !add.matches()) add = Pattern.compile("^va ((?:mang|cam|dem|chuan bi|nho) .+?)(?: nua| nhe| nha)*$").matcher(wf);
        if (add.matches()) {
            String extra = whole.substring(add.start(1), add.end(1));
            return reminderPhraseTranslator.changed(user, account, item, null, null, false, null, item.getContent() + " (" + extra + ")");
        }
        var rename = Pattern.compile("^(?:cho minh |a |nham[, ]+|thoi )*(?:(?:doi|sua|ghi|dat|chinh)(?: lai)? )?(?:(?:noi dung|ten|viec|tieu de)(?: lai)?(?: thanh| la| sang)|(?<=doi |sua |ghi |dat |lai )(?:lai )?(?:thanh|la|bang))(?: lai)? (.+?)(?: nhe| nha| di)*$|^thay bang (.+)$|^(?:doi|sua|ghi|chinh)(?: lai)? (?:thanh|la) (.+?)(?: nhe| nha| di)*$").matcher(wf);
        int at = -1, end = -1;
        if (rename.matches()) for (int i = 1; i <= 3 && at < 0; i++) if (rename.group(i) != null) { at = rename.start(i); end = rename.end(i); }
        var direct = Pattern.compile("^(?:a la |nham[, ]+(?:la )?|khong phai viec (?:do|nay)[, ]+(?:la )?)(.+?)(?: nhe| nha| moi dung)*$").matcher(wf);
        if (at < 0 && direct.matches()) { at = direct.start(1); end = direct.end(1); }
        if (at < 0) return null;
        String title = whole.substring(at, end).strip();
        return title.length() < 2 || title.matches("\\d+") ? null : reminderPhraseTranslator.changed(user, account, item, null, null, false, null, title);
    }

    /** Lịch lặp: nghỉ một hôm, bớt thứ, thêm thứ, riêng một thứ giờ khác. */
    private PhraseStep weekdays(UserContext ctx, long account, Reminder item, String t, String f, String n, boolean plain, LocalDateTime now) {
        var user = ctx.user();
        var rule = item.recurrenceRule();
        var next = EverydayText.at(item, user);
        boolean off = f.matches(".*\\b(?:nghi|khoi|tru|bo|khong nhac|khong can|thoi|dung)\\b.*");
        if (off && f.matches(".*\\b(?:mai|hom nay|bua nay|nay)\\b.*") && !FollowUpText.CLOCK.matcher(n).find()
                && FollowUpText.left(t, FollowUpText.Words.of(FollowUpText.BASE, "mai nay hôm bữa ngày nghỉ khỏi trừ bỏ nhắc không cần ra tạm một 1 đừng"), plain).isEmpty()) {
            var skipped = f.matches(".*\\bmai\\b.*") ? now.toLocalDate().plusDays(1) : now.toLocalDate();
            if (!next.toLocalDate().equals(skipped)) return null;
            return reminderPhraseTranslator.changed(user, account, item, rule.nextAfter(next), null, false, null, null);
        }
        if (rule.freq() != Recurrence.Freq.DAILY && rule.freq() != Recurrence.Freq.WEEKLY) return null;
        var days = FollowUpText.days(f);
        if (days.isEmpty()) return null;
        var old = rule.freq() == Recurrence.Freq.DAILY ? EnumSet.allOf(DayOfWeek.class) : EnumSet.copyOf(rule.days());
        var timed = FollowUpText.timed(n);
        if (timed != null && timed.clock()) {
            if (days.size() != 1 || !old.containsAll(days) || !FollowUpText.left(timed.rest(), FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "riêng chỉ nhắc lúc vào hàng tuần"), plain).isEmpty()) return null;
            var parsed = parser.parse("nhắc " + timed.phrase().replaceAll(FollowUpText.F + "(?:thứ|thu) (?:[2-7]|hai|ba|tư|năm|sáu|bảy)|\\bt[2-7]\\b|chủ nhật|chu nhat|\\bcn\\b", " "), now.toLocalDate().atStartOfDay());
            if (!parsed.ok()) return null;
            var clock = PartTime.of(timed.phrase()) ? parsed.eventAt().toLocalTime() : EverydayText.near(parsed.eventAt().toLocalTime(), FollowUpText.CLOCK.matcher(timed.phrase()).results().findFirst().map(x -> timed.phrase().substring(x.start())).orElse(timed.phrase()), rule.time());
            return reminderPhraseTranslator.split(ctx, item, days.iterator().next(), clock);
        }
        var kept = EnumSet.copyOf(old);
        off = f.matches(".*\\b(?:nghi|khoi|tru|bo|khong nhac|khong can|dung)\\b.*");
        if (off) kept.removeAll(days);
        else if (f.matches("^(?:them|ca)\\b.*|.*\\bnua$")) kept.addAll(days);
        else if (f.matches("^(?:chi|chi nhac)\\b.*|.*\\bthoi$|^thoi chi.*")) { kept.clear(); kept.addAll(days); }
        else return null;
        if (kept.isEmpty() || kept.equals(old) || !FollowUpText.left(f.replaceAll("\\b(?:thu|t) ?(?:[2-7]|hai|ba|tu|nam|sau|bay)\\b|\\bchu nhat\\b|\\bcn\\b|\\bcuoi tuan\\b|\\bngay (?:thuong|lam viec|trong tuan)\\b", " "),
                FollowUpText.Words.of(FollowUpText.BASE, "nghi khoi tru bo nhac khong can ra them ca chi tu den toi ngay cac vao dung thoi va"), true).isEmpty()) return null;
        var changed = Recurrence.weekly(kept, rule.time());
        return reminderPhraseTranslator.changed(user, account, item, changed.nextAfter(now), changed, true, null, null);
    }
}
