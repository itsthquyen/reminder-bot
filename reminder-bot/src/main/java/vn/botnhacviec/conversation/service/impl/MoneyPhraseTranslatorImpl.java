package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.HeardPrice;
import vn.botnhacviec.conversation.dto.HeardPrices;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.dto.RecordedBatch;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.DebtPhraseTranslator;
import vn.botnhacviec.conversation.service.MoneyPhraseTranslator;
import vn.botnhacviec.conversation.service.ReminderPhraseTranslator;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.MoneyWords;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class MoneyPhraseTranslatorImpl implements MoneyPhraseTranslator {

    private static final Pattern FILLER = Pattern.compile(EverydayText.F + "(?:^|(?<=[ ,.]))(?:ờ+m?|ừm+|à ừ|ậm ừ|kiểu như|nói chung là)[, .]+");
    private static final Pattern CORRECTED = Pattern.compile(EverydayText.F + "\\b\\d[\\d.,]* ?(?:nghìn|ngàn|k|triệu|tr|đồng|đ)?,? (?:à không|à nhầm|à quên|không phải|nhầm|ý (?:mình |tôi )?là)[, ]+(?=\\d[\\d.,]* ?(?:nghìn|ngàn|k|triệu|tr|đồng|đ))");
    private static final String PAST_DAY = "(hom qua|hom kia|bua qua|\\d{1,2}/\\d{1,2})";
    private static final Pattern MOVED = Pattern.compile("^(?:(?:cai|khoan|may cai|may khoan)(?: (?:nay|do|kia|vua roi))?(?: (?:la|cua))?|(?:chuyen|doi)(?: no| (?:khoan|cai)(?: (?:do|nay))?)?(?: (?:sang|qua|ve|thanh|vao))|la) (?:ngay )?"
            + PAST_DAY + "(?: co| chu| moi dung| ma)?$");
    private static final Pattern PAST_WEEKDAY = Pattern.compile(EverydayText.F + "\\b(?:thứ ([2-7]|hai|ba|tư|năm|sáu|bảy)|t([2-7])|(chủ nhật|cn)) (?:vừa rồi|vừa qua|tuần trước|tuần rồi|hôm rồi)\\b");
    private static final Pattern PIECE = Pattern.compile("(.+?)[ :]" + EverydayText.AMT + "(?:[ ,;+]+|$)");

    private final ExpenseConversationService spending;
    private final TimeProvider time;
    private final ConversationFocusService focus;
    private final ChoicePromptService choicePromptService;
    private final ConversationMemoryService conversationMemoryService;
    private final DebtPhraseTranslator debtPhraseTranslator;
    private final ReminderPhraseTranslator reminderPhraseTranslator;

    public MoneyPhraseTranslatorImpl(
            ExpenseConversationService spending,
            TimeProvider time,
            ConversationFocusService focus,
            ChoicePromptService choicePromptService,
            ConversationMemoryService conversationMemoryService,
            DebtPhraseTranslator debtPhraseTranslator,
            ReminderPhraseTranslator reminderPhraseTranslator) {
        this.spending = spending;
        this.time = time;
        this.focus = focus;
        this.choicePromptService = choicePromptService;
        this.conversationMemoryService = conversationMemoryService;
        this.debtPhraseTranslator = debtPhraseTranslator;
        this.reminderPhraseTranslator = reminderPhraseTranslator;
    }

    @Override
    public String heardAs(String raw, LocalDate today) {
        String s = TextNormalizer.nfc(raw).strip().replaceAll("[ \\t]+", " ").replaceFirst("[.!]+$", "");
        if (s.contains("\n") || s.contains("?") || s.startsWith("/")) return s;
        s = CORRECTED.matcher(FILLER.matcher(s).replaceAll("")).replaceAll("").strip();
        s = EverydayText.TAIL.matcher(EverydayText.HEAD.matcher(s).replaceFirst("")).replaceFirst("").strip();
        var step = reminderPhraseTranslator.reminderCreation(s, ChatLanguage.fold(s), TextNormalizer.lower(s), today);
        if (step != null && step.text() != null) return step.text();
        String money = MoneyWords.expand(s);
        if (!MoneyMention.has(ChatLanguage.fold(money))) return s;
        var parts = items(money, ChatLanguage.fold(money));
        return parts == null || parts.text() == null ? money : parts.text();
    }

    @Override
    public PhraseStep questions(AppUser user, long account, String s, String f, String low, LocalDate today) {
        long uid = user.getId();
        if (MoneyMention.has(f) || f.matches(".*\\b(?:nhac|ghi chu|luu)\\b.*")) return null;
        String when = EverydayText.period(f, today);
        // Ngân sách
        String category = spending.categoryIn(f);
        if (f.matches(".*\\b(?:con duoc|duoc) (?:tieu|xai|chi)\\b.*") || f.matches(".*\\bcon(?: lai)? (?:bao nhieu|nhieu|bn)\\b.*\\bngan sach\\b.*|.*\\bngan sach\\b.*\\bcon\\b.*") && category != null)
            return PhraseStep.as(category == null ? "ngân sách" : "ngân sách " + category + " còn bao nhiêu?");
        if (f.matches(".*\\b(?:qua tay|vung tay|tieu nhieu qua|chi tieu (?:co )?on|tieu hoang)\\b.*") && f.matches(".*\\b(?:khong|chua|k|ko)$")) return PhraseStep.as("/taichinh");
        // Chuyến đi
        if (f.matches("tong(?: chi)?(?: ca)? chuyen(?: nay| di| di nay)?|(?:ca )?chuyen(?: di)? nay (?:het|ton|tieu)? ?" + EverydayText.HOW_MUCH)) return PhraseStep.as("tổng chi chuyến này");
        if (f.matches("(?:cac |may |nhung )?chuyen (?:di )?(?:truoc|cu|da di|truoc day)(?: cua (?:minh|toi))?|(?:xem )?(?:cac|may) chuyen(?: di)?(?: cua (?:minh|toi))?")) return PhraseStep.as("danh sách chuyến");
        // Ví
        if (f.matches("(?:vi nao|cai vi nao) (?:con )?(?:nhieu|it).*|(?:minh|toi) co (?:bao nhieu|may|nhung) vi(?: nao)?|(?:tong )?tien trong (?:cac |tat ca )?vi(?: .*)?")) return PhraseStep.as("danh sách ví");
        for (String wallet : spending.walletNames(uid))
            if (f.matches("(?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + " con(?: lai)? " + EverydayText.HOW_MUCH + "|(?:con|the|vay) (?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + "(?: thi sao| sao| the nao)?")) return PhraseStep.as("ví " + wallet + " còn bao nhiêu");
        // Nợ
        if (f.matches("(?:nhung )?ai (?:van |con )?chua tra(?: tien| no)?(?: cho)? (?:minh|toi|tui)|(?:nhung )?ai (?:dang |con )?(?:thieu|no) (?:tien )?(?:minh|toi|tui)")) return PhraseStep.as("ai nợ tôi?");
        if (f.matches("(?:no nan|cong no|tinh hinh no)(?: .*)?|(?:minh|toi) no hay (?:duoc|bi) no.*|(?:tong )?no hai chieu")) return PhraseStep.as("công nợ");
        if (f.matches("(?:khoan|cai|mon) no (?:kia|do|ay|nay|hoi nay|luc nay|vua roi)(?: con)?(?: lai)? " + EverydayText.HOW_MUCH)) {
            var all = spending.balances(uid);
            if (all.size() == 1) return PhraseStep.as(all.getFirst().receivable() ? all.getFirst().name() + " còn nợ tôi bao nhiêu?" : "tôi còn nợ " + all.getFirst().name() + " bao nhiêu?");
            return PhraseStep.as("công nợ");
        }
        // Vừa nói chuyện chi tiêu thì "hôm nay bao nhiêu" là hỏi tổng chi
        if (!when.isEmpty() && "S".equals(conversationMemoryService.recent(account).last()) && f.matches("(?:the |vay |con )?(?:hom nay|hom qua|hom kia|nay|tuan nay|tuan truoc|thang nay|thang truoc) (?:la |het |tong )?bao nhieu(?: tien| roi)*")) return PhraseStep.as("tổng chi " + when);
        // Khoản lớn nhất, trung bình
        if (f.matches(".*\\b(?:khoan|muc|cai|thu) (?:nao|gi|chi)?.*\\b(?:lon nhat|nhieu nhat|ngon nhat|ton nhat|dat nhat|cao nhat|nhieu tien nhat)\\b.*|.*\\b(?:tieu|chi|ton|xai) (?:nhieu nhat|nhieu tien nhat) (?:vao|cho|o)?.*"))
            return biggest(uid, account, when.isEmpty() ? "tháng này" : when, today);
        if (f.matches(".*\\b(?:trung binh|binh quan)\\b.*\\b(?:tieu|chi|xai|ngay)\\b.*")) return PhraseStep.say(spending.average(uid, today));
        if (f.matches("(?:chi tieu |tieu |chi )?thang nay (?:chi |tieu |so |co )*(?:so )?voi thang truoc.*|so (?:sanh )?(?:chi tieu )?thang nay (?:voi|va) thang truoc.*"))
            return PhraseStep.as("tháng này tôi tiêu nhiều hơn tháng trước bao nhiêu");
        if (f.matches("(?:cho (?:minh |toi )?)?(?:xem )?(?:bao cao|tong ket|thong ke|tong hop)(?: chi tieu| thu chi)? (?:hom nay|hom qua|tuan nay|tuan truoc|thang nay|thang truoc|thang \\d{1,2})(?: di)?")) return PhraseStep.as("thu chi " + when);
        if (f.matches("(?:cho (?:minh |toi )?)?(?:xem|liet ke|ke|cho xem) (?:lai )?(?:cac |nhung |tat ca |het )?(?:khoan|chi tieu|giao dich|mon)(?: chi| thu| tieu| chi tieu)? .*") && !when.isEmpty()
                || f.matches("(?:hom nay|hom qua|hom kia|tuan nay|tuan truoc|nay) " + EverydayText.ME + "?(?:da )?(?:tieu|chi|mua|xai) (?:nhung )?gi(?: roi)?")) return PhraseStep.as("chi tiết thu chi " + when);
        if (f.matches("^.*\\b(?:dot|xai|tieu|nuong|bay|chi)(?: het| mat| ton)* " + EverydayText.HOW_MUCH + "$") && category == null
                && !f.matches(".*\\b(?:thu|kiem|luong|no|vi|an uong|xang|dien|nha|so voi|neu|gia su|moi ngay)\\b.*")) return PhraseStep.as("tổng chi " + (when.isEmpty() ? "hôm nay" : when));
        return null;
    }

    @Override
    public PhraseStep biggest(long uid, long account, String when, LocalDate today) {
        var id = spending.largestId(uid, when, today);
        var old = conversationMemoryService.recent(account);
        id.ifPresent(x -> conversationMemoryService.remember(account, new RecentItem(old.reminder(), x, old.note(), "S", time.now().getEpochSecond()), 1800));
        conversationMemoryService.topic(account, "Q", when);
        return PhraseStep.say(spending.largest(uid, when, today));
    }

    /** Số tiền không có dấu phẩy: "thu 2,5tr" từng bị hiểu nhầm thành thứ Hai. */
    private String plain(String amount) {
        long v = spending.value(EverydayText.compact(amount));
        return v <= 0 ? EverydayText.compact(amount) : v % 1000 == 0 ? v / 1000 + "k" : v + "đ";
    }

    @Override
    public PhraseStep moneyEdits(AppUser user, long account, String s, String f, LocalDate today, boolean question) {
        long uid = user.getId();
        if (spending.awaiting(uid, account) && f.matches("(?:bi )?trung(?: roi)?(?:[, ].*)?|(?:ghi )?nham(?: roi)?")) return PhraseStep.as("hủy");
        // Đang chờ xác nhận thì mọi câu hủy, đồng ý, bổ sung thuộc về thao tác đó.
        if (question || f.matches(".*\\b(?:nhac|bao nhieu|ngan sach|han muc)\\b.*") || spending.awaiting(uid, account)) return null;
        var recent = conversationMemoryService.recent(account);
        String spoken = MoneyWords.expand(s), g = ChatLanguage.fold(spoken);
        if ("D".equals(recent.last())) {
            var fix = Pattern.compile("^(?:a |ua )?(?:nham|ghi nham|quen|khong phai)(?: roi)?[, ]+(?:la |phai la )?" + EverydayText.AMT + "(?: co| moi dung| thoi| chu)?$").matcher(g);
            var last = spending.lastBalance(uid, account);
            if (fix.matches() && last.isPresent() && !spending.lastDebtWasPayment(uid, account)) return PhraseStep.as((last.get().receivable() ? last.get().name() + " nợ tôi " : "tôi nợ " + last.get().name() + " ") + EverydayText.compact(spoken.substring(fix.start(1), fix.end(1))));
        }
        var latest = spending.latest(uid, 20);
        if (latest.isEmpty()) return null;
        var current = "S".equals(recent.last()) ? latest.stream().filter(e -> e.id() == Objects.requireNonNullElse(recent.entry(), 0L)).findFirst().orElse(null) : null;
        // Nêu tên khoản: "sửa khoản ăn trưa thành 70k", "xăng là 90k", "xóa khoản ăn trưa"
        var named = Pattern.compile("^(?:sua|doi)(?: lai)? (?:khoan |tien |cai )?(.+?) (?:thanh|la|con|xuong|len) " + EverydayText.AMT + "$|^(?:khoan )?(.+?) (?:la|co|chi|het co) " + EverydayText.AMT + "(?: thoi| co| chu| moi dung)?$").matcher(g);
        if (named.matches()) {
            int a = named.group(1) != null ? 1 : 3;
            var hit = EverydayText.byLabel(latest, named.group(a));
            if (hit != null) return PhraseStep.as("sửa khoản #" + hit.id() + " " + EverydayText.compact(spoken.substring(named.start(a + 1), named.end(a + 1))));
        }
        named = Pattern.compile("^(?:xoa|bo|huy)(?: giup| di)? khoan (.+?)(?: di| giup minh)*$").matcher(f);
        if (named.matches() && !named.group(1).matches("(?:nay|do|kia|vua roi|vua ghi|hoi nay|luc nay|(?:chi|thu)?\\s?#?\\d+.*|dau tien|cuoi.*|thu .*)(?: .*)?")) {
            var hit = EverydayText.byLabel(latest, named.group(1));
            if (hit != null) {
                focus.put(account, FocusSlot.RECENT_ITEM, new RecentItem(recent.reminder(), hit.id(), recent.note(), "S", time.now().getEpochSecond()), time.now().getEpochSecond() + 1800);
                return PhraseStep.as("xóa khoản #" + hit.id());
            }
        }
        // "thịt 85 mới đúng": nêu tên khoản và số tiền đúng
        named = Pattern.compile("^(?:(?:a|ua|oi|uh|y|thoi) )*(?:(?:quen|nham|ghi nham|go nham|sai|sai roi|nham roi)[, ]+)?(?:khoan |tien |cai )?(\\p{L}.*?) (\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?) (?:moi dung|moi phai|co|chu|chu khong phai .+)$").matcher(g);
        if (named.matches()) {
            var hit = EverydayText.byLabel(latest, named.group(1));
            String value = EverydayText.compact(spoken.substring(named.start(2), named.end(2)));
            if (value.matches("\\d{1,3}") && hit != null) value = hit.amount() % 1000 == 0 && hit.amount() < 1_000_000 ? value + "k" : null;
            if (hit != null && value != null && (value.matches(".*\\D.*") || value.length() > 3)) return PhraseStep.as("sửa khoản #" + hit.id() + " " + value);
        }
        var batch = focus.get(account, FocusSlot.RECORDED_BATCH, RecordedBatch.class);
        var together = batch == null ? List.<ExpenseConversationService.EntryView>of() : latest.stream().filter(e -> batch.ids().contains(e.id())).sorted(Comparator.comparingLong(ExpenseConversationService.EntryView::id)).toList();
        var all = Pattern.compile("^(?:(?:chuyen|doi) )?(?:ca|tat ca|het|toan bo)(?: (?:\\d{1,2}|hai|ba|bon|nam|may))?(?: (?:khoan|cai|mon))?(?: (?:do|nay|kia|vua roi))?(?: deu)? (?:la|sang|qua|ve|cua) (?:ngay )?" + PAST_DAY + "(?: co| chu| moi dung| ma)?$").matcher(f);
        if (all.matches() && together.size() > 1) {
            var day = EverydayText.pastDay(all.group(1), today);
            if (day == null) return PhraseStep.say("Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.");
            together.forEach(e -> spending.moveEntry(uid, e.id(), day));
            return PhraseStep.say("Đã chuyển " + together.size() + " khoản sang ngày " + EverydayText.DAY.format(day) + ": " + EverydayText.labels(together) + ".");
        }
        var one = Pattern.compile("^(?:khoan |tien |cai )?(\\p{L}.*?) (?:la|cua) (?:ngay )?" + PAST_DAY + "(?: co| chu| moi dung| ma)?$").matcher(f);
        if (one.matches() && EverydayText.byLabel(latest, one.group(1)) != null) {
            var day = EverydayText.pastDay(one.group(2), today);
            return PhraseStep.say(day == null ? "Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa." : spending.moveEntry(uid, EverydayText.byLabel(latest, one.group(1)).id(), day));
        }
        if (together.size() > 1 && "S".equals(recent.last()) && (current == null || batch.ids().contains(current.id())) && MOVED.matcher(f).matches()) {
            String day = s.substring(MOVED.matcher(f).replaceFirst("").length()).replaceFirst(EverydayText.F + ".*?((?:hôm|hom|bữa|bua) (?:qua|kia)|\\d{1,2}/\\d{1,2}).*", "$1");
            return PhraseStep.say("Bạn vừa lưu " + together.size() + " khoản cùng lúc: " + EverydayText.labels(together) + ".\n• Chuyển hết: nhắn “cả " + together.size() + " khoản là " + day
                    + "”\n• Chuyển một khoản: nhắn “" + together.getFirst().label() + " là " + day + "”\nChưa sửa gì.");
        }
        if (current == null) return null;
        String id = "#" + current.id();
        // Vẫn đang nói về khoản này thì dùng luồng sửa sẵn có, luôn cho xem trước. Đã đổi chủ đề thì gọi đúng mã.
        boolean live = spending.entryFocus(uid, account) == current.id();
        if (live && f.matches("(?:sua|doi)(?: lai)? (?:thanh )?\\d.*|a nham \\d.*")) return null;
        // Số tiền mới
        var fix = Pattern.compile("^(?:(?:a|ua|oi|uh|y|thoi) )*(?:(?:quen|nham|ghi nham|go nham|lon|ghi lon|sai|sai roi|nham roi|khong phai(?: \\S+){1,2}? ma(?: la)?|sua(?: lai)?(?: thanh)?|phai la|dung ra la|thuc ra(?: la)?|chinh lai(?: thanh)?)[, ]+)?"
                + "(?:la |thanh |con |co )?(\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?)(?: (?:moi dung|thoi|chu|co|moi phai|nha|chu khong phai .+))?$").matcher(g);
        if (fix.matches() && !g.matches("\\d[\\d.,]*(?: ?(?:k|tr\\d{0,3}k?|trieu|nghin|ngan|cu|dong|d|₫))?")) {
            String value = EverydayText.compact(spoken.substring(fix.start(1), fix.end(1)));
            if (value.matches("\\d{1,3}")) value = current.amount() % 1000 == 0 && current.amount() < 1_000_000 ? value + "k" : null;
            if (value != null) return PhraseStep.as(live ? "sửa thành " + value : "sửa khoản " + id + " " + value);
        }
        // Cộng thêm vào khoản
        var add = Pattern.compile("^(?:them|cong)(?: them)? " + EverydayText.AMT + "(?: .+?)? (?:vao|cho) (?:khoan|cai|hoa don) (?:do|nay|kia|vua roi)$").matcher(g);
        if (add.matches()) return PhraseStep.as((live ? "sửa thành " : "sửa khoản " + id + " ") + (current.amount() + spending.value(EverydayText.compact(spoken.substring(add.start(1), add.end(1))))) + "đ");
        // Ngày khác
        var move = MOVED.matcher(f);
        if (move.matches()) {
            LocalDate day = EverydayText.pastDay(move.group(1), today);
            if (day == null) return PhraseStep.say("Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.");
            if (live) return PhraseStep.as("khoản này là " + (move.group(1).equals("hom qua") || move.group(1).equals("bua qua") ? "hôm qua" : EverydayText.DAY.format(day)));
            return PhraseStep.say(spending.moveEntry(uid, current.id(), day));
        }
        if (f.matches("(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? )?(?:la )?(?:khoan |tien )?thu (?:chu )?(?:khong phai|khong phai la) (?:khoan |tien )?chi.*")) return PhraseStep.say(spending.flipEntry(uid, current.id(), true));
        if (f.matches("(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? )?(?:la )?(?:khoan |tien )?chi (?:chu )?(?:khong phai|khong phai la) (?:khoan |tien )?thu.*")) return PhraseStep.say(spending.flipEntry(uid, current.id(), false));
        var tag = Pattern.compile("^(?:(?:cai|khoan)(?: (?:nay|do|kia|vua roi))? la|(?:xep|chuyen|doi)(?: no| khoan nay)? (?:vao|sang)(?: nhom| muc)?) (.+?)(?: (?:chu )?khong phai .+)?$").matcher(f);
        if (tag.matches()) {
            String category = spending.exactCategory(tag.group(1));
            if (category != null && live) return PhraseStep.as("khoản này là " + category);
            if (category != null) return PhraseStep.say(spending.tagEntry(uid, current.id(), category));
        }
        var rename = Pattern.compile("^(?:doi|sua) (?:ten|noi dung|tieu de)(?: khoan)?(?: (?:nay|do))? (?:thanh|sang|la) (.+)$").matcher(f);
        if (rename.matches()) return PhraseStep.as("sửa khoản " + id + " thành " + s.substring(rename.start(1)));
        if (f.matches("(?:(?:a |ua )?(?:ghi )?nham(?: roi)?[, ]+|thoi[, ]+|bi trung(?: roi)?[, ]+|trung roi[, ]+)?(?:xoa(?: bot)?(?: giup)?(?: mot| 1)?(?: (?:cai|khoan|giao dich))?|(?:bo|huy)(?: bot)?(?: giup)?(?: mot| 1)? (?:cai|khoan|giao dich))(?: (?:vua roi|vua ghi|nay|do|hoi nay|luc nay|di))*(?: giup minh| di)*|hoan tac|undo"))
            return PhraseStep.as("xóa khoản " + id);
        return null;
    }

    // ------------------------------------------------------------------ giá vừa nghe

    private void heard(long account, String spoken, String g) {
        var m = Pattern.compile(EverydayText.AMT).matcher(g);
        if (!m.find()) return;
        String label = spoken.substring(0, m.start(1)).replaceAll(EverydayText.F + "\\b(?:đang|đó|này|kia|ấy|sale|còn|giá|giảm|xuống|lên|tới|chỉ|có|bán|nghe|nói|bảo|là|mới|vừa|tậu|mua|hết|tận)\\b", " ").replaceAll("[^\\p{L}\\d ]", " ").replaceAll("\\s+", " ").strip();
        if (label.length() < 2 || label.length() > 60) return;
        var old = focus.get(account, FocusSlot.HEARD_PRICES, HeardPrices.class);
        var items = new ArrayList<HeardPrice>(old == null ? List.of() : old.items());
        items.addFirst(new HeardPrice(label, EverydayText.compact(spoken.substring(m.start(1), m.end(1)))));
        focus.put(account, FocusSlot.HEARD_PRICES, new HeardPrices(List.copyOf(items.subList(0, Math.min(3, items.size())))), time.now().getEpochSecond() + 900);
    }

    @Override
    public PhraseStep bought(long account, String s, String f) {
        var buying = focus.get(account, FocusSlot.BUYING_ITEM, HeardPrice.class);
        if (buying != null) {
            focus.clear(account, FocusSlot.BUYING_ITEM);
            if (f.matches("dung|dung roi|dung the|phai|phai roi|u|uh|um|ok|oke|okie|dong y|co|chuan|xac nhan")) return PhraseStep.as("mua " + buying.label() + " " + buying.amount());
            String spoken = MoneyWords.expand(s);
            var other = Pattern.compile("^(?:khong[, ]+)?(?:la |co |chi |het |gia )*" + EverydayText.AMT + "(?: thoi| co)?$").matcher(ChatLanguage.fold(spoken));
            if (other.matches()) return PhraseStep.as("mua " + buying.label() + " " + EverydayText.compact(spoken.substring(other.start(1), other.end(1))));
        }
        var m = Pattern.compile("^" + EverydayText.ME + "?(?:cung |vua |moi |da |lai )*(?:mua|lay|chot|tau|sam)(?: luon)? (?:cai |con |chiec |doi |bo )?(.+?)(?: (?:do|nay|kia|ay))?(?: luon)? roi$").matcher(f);
        if (!m.matches() || MoneyMention.has(f)) return null;
        var prices = focus.get(account, FocusSlot.HEARD_PRICES, HeardPrices.class);
        if (prices == null) return null;
        var words = Set.of(m.group(1).split(" ").length > 6 ? new String[]{} : Arrays.stream(m.group(1).split(" ")).distinct().toArray(String[]::new));
        for (var p : prices.items()) {
            if (Arrays.stream(ChatLanguage.fold(p.label()).split(" ")).noneMatch(w -> w.length() > 1 && !w.matches("cai|con|chiec") && words.contains(w))) continue;
            var item = new HeardPrice(s.substring(m.start(1), m.end(1)), p.amount());
            focus.put(account, FocusSlot.BUYING_ITEM, item, time.now().getEpochSecond() + 300);
            return PhraseStep.say("Bạn mua " + item.label() + " với giá " + EverydayText.money(spending.value(p.amount())) + " phải không? Nhắn “đúng” để ghi, hoặc gửi số tiền khác. Chưa ghi.");
        }
        return null;
    }

    @Override
    public PhraseStep money(long uid, long account, String s, String f, String low, boolean question, LocalDate today) {
        if (f.matches(".*\\b(?:nhac|bao thuc|ghi chu|luu lai|dat lich)\\b.*") || question) return null;
        var weekday = PAST_WEEKDAY.matcher(s);
        if (weekday.find()) {
            int d = weekday.group(3) != null ? 7 : weekday.group(2) != null ? Integer.parseInt(weekday.group(2)) - 1 : weekday.group(1).matches("\\d") ? Integer.parseInt(weekday.group(1)) - 1
                    : List.of("hai", "ba", "tư", "năm", "sáu", "bảy").indexOf(TextNormalizer.lower(weekday.group(1))) + 1;
            var day = today.with(java.time.temporal.TemporalAdjusters.previous(DayOfWeek.of(d)));
            if (TextNormalizer.lower(weekday.group()).matches(".*tuần (?:trước|rồi)")) day = today.with(java.time.temporal.TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1).plusDays(d - 1);
            s = (s.substring(0, weekday.start()) + day.format(DateTimeFormatter.ofPattern("d/M/yyyy")) + s.substring(weekday.end())).strip();
            f = ChatLanguage.fold(s);
            low = TextNormalizer.lower(s);
        }
        String original = s;
        // "ngày 20 đóng tiền": bỏ dấu thì "đóng" trùng "đồng", từng bị ghi thành 20 đồng
        s = s.replaceAll(EverydayText.F + "(?<=\\d) đóng\\b", " nộp");
        String spoken = MoneyWords.expand(s), g = ChatLanguage.fold(spoken);
        var onDay = Pattern.compile(EverydayText.F + "\\b(?:ngày|hôm) (\\d{1,2})\\b(?! ?(?:/|-|tháng|k\\b|nghìn|ngàn|triệu|tr\\b|đồng|đ\\b|củ|lít|người|cái|lần|ly|km))").matcher(spoken);
        if (MoneyMention.has(g) && onDay.find() && !g.matches(".*\\b(?:moi thang|hang thang|moi ngay|hoa don|muc tieu|no|vay|muon)\\b.*")) {
            int d = Integer.parseInt(onDay.group(1));
            if (d >= 1 && d <= today.getDayOfMonth()) {
                spoken = spoken.substring(0, onDay.start()) + d + "/" + today.getMonthValue() + spoken.substring(onDay.end());
                g = ChatLanguage.fold(spoken);
            } else if (d <= 31)
                return PhraseStep.say("Ngày " + d + " tháng này chưa tới nên mình chưa ghi. Nếu đã trả tháng trước, gửi lại kèm tháng, ví dụ “" + d + "/" + today.minusMonths(1).getMonthValue()
                        + " …”. Muốn được nhắc, nhắn “nhắc tôi ngày " + d + " …”.");
        }
        // Ngày chi mơ hồ: ghi vào hôm nay là sai, nên hỏi lại
        if (MoneyMention.has(g) && low.matches("(?U).*\\b(?:cuối tuần trước|cuối tuần rồi|cuối tuần vừa rồi|tuần trước|tuần rồi|hôm nọ|hôm trước|bữa trước|mấy hôm trước|mấy bữa trước|dạo trước|hồi trước|tháng trước|đầu tháng|đầu tuần)\\b.*")
                && !g.matches(".*\\b(?:no|vay|muon|luong|ngan sach|han muc)\\b.*"))
{
            var vague = Pattern.compile("(?iuU)\\b(?:cuối tuần trước|cuối tuần rồi|cuối tuần vừa rồi|tuần trước|tuần rồi|hôm nọ|hôm trước|bữa trước|mấy hôm trước|mấy bữa trước|dạo trước|hồi trước|tháng trước|đầu tháng|đầu tuần)\\b").matcher(s);
            String template = vague.find() ? "{} " + (s.substring(0, vague.start()) + " " + s.substring(vague.end())).replaceAll("\\s+", " ").strip() : "{} " + s;
            var saturday = today.with(java.time.temporal.TemporalAdjusters.previous(DayOfWeek.MONDAY)).minusDays(2);
            if (today.getDayOfWeek() == DayOfWeek.MONDAY) saturday = today.minusDays(2);
            boolean weekend = low.contains("cuối tuần");
            LocalDate a = weekend ? saturday : today.minusDays(1), b = weekend ? saturday.plusDays(1) : today.minusDays(2);
            var short_ = DateTimeFormatter.ofPattern("d/M");
            return new PhraseStep(null, choicePromptService.ask(account, "Khoản này là ngày nào? Bấm chọn hoặc gửi ngày, ví dụ “12/12”. Chưa ghi.", template,
                    new ChoiceOption(VnFormat.dayName(a.getDayOfWeek()) + " " + a.format(short_), template.replace("{}", a.format(short_))),
                    new ChoiceOption(VnFormat.dayName(b.getDayOfWeek()) + " " + b.format(short_), template.replace("{}", b.format(short_)))));
        }
        boolean has = MoneyMention.has(g);
        var slang = Pattern.compile("(?:^|.* )(\\d+ ?cành)(?: thôi| rồi)?$").matcher(low);
        if (!has && slang.matches())
            return PhraseStep.say("“" + slang.group(1) + "” là bao nhiêu tiền? Từ này mỗi nơi hiểu một khác nên mình chưa ghi. Bạn gửi lại cả câu với số tiền, ví dụ “"
                    + s.substring(0, slang.start(1)).strip() + " 100k”.");
        if (!has && f.matches("^(?:ca phe|cafe|cf|com|pho|bun|banh mi|tra sua|tra da|gui xe|rau|thit|do an) (?:.* )?\\d{2,3}$")) return PhraseStep.as("mua " + s);
        if (!has) return spoken.equals(original) ? debtPhraseTranslator.debtWithoutAmount(uid, account, s, f) : PhraseStep.as(spoken);
        spoken = spoken.replaceFirst(EverydayText.F + "(\\d ?(?:k|tr\\d*|đ|triệu|nghìn))/(?:tháng|năm|quý|kỳ)(?=.*\\b(?:đã|rồi|xong|vừa)\\b)", "$1");
        g = ChatLanguage.fold(spoken);
        // "nó mua xe 200k": bỏ dấu thì "nó" trùng "nợ", từng bị ghi thành khoản nợ
        if (low.matches("(?U)^(?:nó|hắn|ổng|bả) .*")) return PhraseStep.say("Mình chưa rõ “" + low.split(" ")[0] + "” là ai nên chưa ghi. Bạn nói tên giúp mình, ví dụ “Nam trả 200k” hoặc “Nam mượn 200k”.");
        // Không ai chi 20 đồng: thường là 20 nghìn nói tắt, hoặc con số không phải tiền
        var coins = Pattern.compile("(?<![\\d.,])([1-9]\\d{0,2}) ?(?:dong|d|₫)(?![\\p{L}\\d])").matcher(g);
        if (coins.find() && Integer.parseInt(coins.group(1)) < 500)
            return PhraseStep.say("Bạn muốn nói " + coins.group(1) + " đồng hay " + coins.group(1) + " nghìn? Gửi lại cả câu với số tiền đầy đủ, ví dụ “" + coins.group(1) + "k”. Chưa ghi.");
        if (EverydayText.MEASURE.matcher(low).matches()) return PhraseStep.say("Con số này có vẻ không phải tiền nên mình chưa ghi gì.");
        if (EverydayText.DIALECT_QUESTION.matcher(low).matches()) return PhraseStep.say("Mình hiểu đây là câu hỏi nên chưa ghi. Muốn ghi khoản này, bạn nhắn ví dụ “ăn trưa 70k”.");
        if (EverydayText.NOT_MINE.matcher(low).matches() || EverydayText.NAMED_OTHER.matcher(s).matches()) {
            heard(account, spoken, g);
            return PhraseStep.say("Câu này có vẻ không phải khoản tiền bạn vừa thu hay chi nên mình chưa ghi. Nếu đúng là của bạn, nhắn “chi …” hoặc “thu …” kèm số tiền nhé.");
        }
        // "tháng 11 nộp thuế 500k": tháng khác tháng này thì chưa rõ ngày
        var month = Pattern.compile("^thang (\\d{1,2})\\b(?!/).*").matcher(g);
        if (month.matches() && Integer.parseInt(month.group(1)) != today.getMonthValue())
            return PhraseStep.say("Khoản này là ngày nào? Bạn gửi lại kèm ngày để ghi đúng, ví dụ “15/" + month.group(1) + " nộp thuế 500k”. Chưa ghi.");
        // "sửa điện thoại 300k" là đi sửa đồ, không phải sửa khoản đã ghi
        var repair = Pattern.compile("^sua (?!.*\\bthanh\\b)(?!khoan\\b|lai\\b|dong\\b|cai\\b|so\\b|tien\\b|[#\\d])(.+?) (?:het )?" + EverydayText.AMT + "$").matcher(g);
        if (repair.matches() && low.startsWith("sửa ") && EverydayText.byLabel(spending.latest(uid, 50), repair.group(1)) == null) return PhraseStep.as("chi " + spoken);
        PhraseStep step = debtPhraseTranslator.debts(uid, spoken, g);
        if (step == null) step = debtPhraseTranslator.splits(spoken, g);
        if (step == null) step = budgetsAndWallets(uid, account, spoken, g);
        if (step == null) step = priced(spoken, g);
        if (step == null) step = income(uid, spoken, g);
        if (step == null) step = items(spoken, g);
        if (step != null) return step;
        // Câu chi tiền mở đầu bằng từ của sổ cá nhân ("sinh nhật bạn hết 800k") phải vào sổ chi
        if (g.matches("^(?:sinh nhat|du an|thoi quen|tai lieu) .*\\b(?:het|ton|mat)\\b.*")) return PhraseStep.as("chi " + spoken);
        return spoken.equals(original) ? null : PhraseStep.as(spoken);
    }

    private PhraseStep budgetsAndWallets(long uid, long account, String s, String g) {
        String category = spending.categoryIn(g);
        var m = Pattern.compile("^(?:(?:thang nay|moi thang|hang thang) )?(?:(?:cho phep|chi|chi duoc|chi cho phep|gioi han|canh bao(?: (?:minh|toi))?(?: khi| neu)?) )?(?:.*?)(?:toi da|khong qua|qua|vuot|vuot qua|gioi han|chi tieu|chi duoc tieu) " + EverydayText.AMT + "(?: .*)?$").matcher(g);
        boolean cap = g.matches(".*\\b(?:toi da|khong qua|gioi han|canh bao|cho phep)\\b.*") || g.matches("(?:thang nay|moi thang|hang thang) chi (?:duoc )?tieu " + EverydayText.AMT + "(?: thoi| cho .*| .*)?");
        if (cap && m.matches()) return PhraseStep.as("đặt ngân sách " + (category == null ? "tất cả" : category) + " " + EverydayText.compact(s.substring(m.start(1), m.end(1))));
        m = Pattern.compile("^dat (?:han muc|ngan sach) (.+?) " + EverydayText.AMT + " (?:mot|1|moi|hang) thang$").matcher(g);
        if (m.matches()) return PhraseStep.as("đặt ngân sách " + s.substring(m.start(1), m.end(1)) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^(?:nang|tang|giam|ha|doi|sua)(?: no)?(?: len| xuong| thanh| con)+ " + EverydayText.AMT + "$").matcher(g);
        String focused = spending.budgetFocus(uid, account);
        if (m.matches() && focused != null) return PhraseStep.as("đặt ngân sách " + focused + " " + EverydayText.compact(s.substring(m.start(1), m.end(1))));
        m = Pattern.compile("^((?:tao|mo|them) vi .+?) (?:co|voi|so du) " + EverydayText.AMT + "$").matcher(g);
        if (m.matches()) return PhraseStep.as(s.substring(0, m.end(1)) + " " + EverydayText.compact(s.substring(m.start(2), m.end(2))));
        m = Pattern.compile("^(?:rut|chuyen|nap) " + EverydayText.AMT + " (?:tu )(?:vi )?(.+?) (?:ve|ra|sang|qua|vao|den|thanh) (?:vi )?(.+)$").matcher(g);
        if (m.matches()) return PhraseStep.as("chuyển " + EverydayText.compact(s.substring(m.start(1), m.end(1))) + " từ ví " + s.substring(m.start(2), m.end(2)) + " sang ví " + s.substring(m.start(3)));
        for (String wallet : spending.walletNames(uid)) {
            var out = Pattern.compile("^(?:vi )?" + Pattern.quote(ChatLanguage.fold(wallet)) + " (?:chuyen|rut) " + EverydayText.AMT + " (?:qua|sang|ra|ve|vao) (?:vi )?(.+)$").matcher(g);
            if (out.matches()) return PhraseStep.as("chuyển " + EverydayText.compact(s.substring(out.start(1), out.end(1))) + " từ ví " + wallet + " sang ví " + s.substring(out.start(2)));
            var by = Pattern.compile("^(.+) (?:bang|qua|tu|vao) " + Pattern.quote(ChatLanguage.fold(wallet)) + "$").matcher(g);
            if (by.matches()) return PhraseStep.as(s.substring(0, by.end(1)) + " từ ví " + wallet);
        }
        return null;
    }

    /** "3 cái áo mỗi cái 150k", "2 vé xem phim 90k một vé": tính ra tổng. */
    private PhraseStep priced(String s, String g) {
        var m = Pattern.compile("^(.*?)\\b(\\d{1,3}) (.+?),? (?:moi (?:cai|chiec|ve|ly|hop|kg|can|phan|suat|goi|nguoi)|gia) " + EverydayText.AMT + "$|^(.*?)\\b(\\d{1,3}) (.+?),? " + EverydayText.AMT + " (?:mot|1|moi) (?:cai|chiec|ve|ly|hop|kg|can|phan|suat|goi|nguoi)$").matcher(g);
        if (!m.matches()) return null;
        int o = m.group(2) != null ? 0 : 4;
        long count = Long.parseLong(m.group(o + 2)), each = spending.value(EverydayText.compact(s.substring(m.start(o + 4), m.end(o + 4))));
        if (count < 2 || each <= 0) return null;
        String verb = s.substring(m.start(o + 1), m.end(o + 1)).strip();
        return PhraseStep.as((verb.isEmpty() ? "mua" : verb) + " " + s.substring(m.start(o + 3), m.end(o + 3)) + " " + count * each + "đ");
    }

    private PhraseStep income(long uid, String s, String g) {
        var m = Pattern.compile("^(?:me|bo|ba|cha|ong|ba|chu|bac|co|anh|chi)(?: [a-z]+)? (?:cho|bieu|tang) " + EverydayText.AMT + " .+$").matcher(g);
        if (m.matches() && !g.matches(".*\\b(?:muon|vay)\\b.*")) return PhraseStep.as("thu " + plain(s.substring(m.start(1), m.end(1))) + " " + s.substring(0, m.start(1)).strip());
        m = Pattern.compile("^(?:vua |moi |da )?thu (?:duoc )?tien (.+?) " + EverydayText.AMT + "$").matcher(g);
        if (m.matches() && !m.group(1).matches(".*\\bno\\b.*") && s.matches(EverydayText.F + "^(?:vừa |mới |đã )?thu .*")) return PhraseStep.as("thu " + plain(s.substring(m.start(2), m.end(2))) + " tiền " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:cong ty|sep|ben .+?) (?:vua |moi |da )?tra (?:tien )?(.+?) " + EverydayText.AMT + "$").matcher(g);
        if (m.matches()) return PhraseStep.as("thu " + plain(s.substring(m.start(2), m.end(2))) + " tiền " + s.substring(m.start(1), m.end(1)));
        m = Pattern.compile("^(?:duoc )?hoan tien (.+?) " + EverydayText.AMT + "$").matcher(g);
        if (m.matches() && EverydayText.byLabel(spending.latest(uid, 50), m.group(1)) == null) return PhraseStep.as("thu " + plain(s.substring(m.start(2), m.end(2))) + " hoàn tiền " + s.substring(m.start(1), m.end(1)));
        return null;
    }

    /** "mua rau 15k thịt 80k trứng 35k": mỗi số tiền một dòng để bot hiện bản xem trước. */
    private PhraseStep items(String s, String g) {
        var whole = Pattern.compile("^(.+?) (?:het )?" + EverydayText.AMT + ",? (?:gom|bao gom|trong do)(?: co)? (.+)$").matcher(g);
        if (whole.matches()) return PhraseStep.as("tổng " + EverydayText.compact(s.substring(whole.start(2), whole.end(2))) + " gồm " + s.substring(whole.start(3)));
        var amounts = Pattern.compile(EverydayText.AMT).matcher(g);
        int n = 0;
        while (amounts.find()) n++;
        if (n < 2 || g.matches(".*\\b(?:gom|trong do|bao gom|tong|con lai|tu .* den|chia|no|vay|muon|tra lai|giam|thieu|khoang|hoac|hay|neu|thue|tru|luong|thuong|thu|nhan|ung|rut|atm)\\b.*")) return null;
        String body = s.contains(":") && !g.substring(0, g.indexOf(':')).matches(".*\\d.*") ? s.substring(s.indexOf(':') + 1).strip() : s;
        var lines = new ArrayList<String>();
        var m = PIECE.matcher(ChatLanguage.fold(body));
        int end = 0;
        while (m.find() && m.start() == end) {
            String label = body.substring(m.start(1), m.end(1)).replaceFirst(EverydayText.F + "^(?:và|với|rồi|cộng|\\+|,)\\s*", "").replaceFirst(":$", "").strip();
            if (!label.matches(".*\\p{L}{2,}.*")) return null;
            lines.add((label.matches(EverydayText.F + "^(?:hôm qua|hôm kia|hôm nay|sáng|trưa|tối|chi|mua|ăn|uống|\\d{1,2}/).*") ? "" : "chi ") + label + " " + EverydayText.compact(body.substring(m.start(2), m.end(2))));
            end = m.end();
        }
        return end < body.length() || lines.size() != n ? null : PhraseStep.as(String.join("\n", lines));
    }
}
