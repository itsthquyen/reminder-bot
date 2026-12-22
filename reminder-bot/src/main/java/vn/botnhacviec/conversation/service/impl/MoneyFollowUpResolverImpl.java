package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.EverydayPhraseService.*;
import vn.botnhacviec.conversation.service.MoneyFollowUpResolver;
import vn.botnhacviec.conversation.utils.ClauseSplitter;
import vn.botnhacviec.conversation.utils.EverydayText;
import vn.botnhacviec.conversation.utils.FollowUpText;
import vn.botnhacviec.conversation.utils.MoneyMention;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.FinanceFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class MoneyFollowUpResolverImpl implements MoneyFollowUpResolver {

    private static final FollowUpText.Words DAY_FILL = FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "khoản của vào ngày mua chi nhận từ hôm tiền rồi được");
    // ------------------------------------------------------------------ bản nháp nhiều khoản

    private static final FollowUpText.Words YES = FollowUpText.Words.of(FollowUpText.BASE, "lưu ghi đúng chuẩn chốt duyệt yes hết cả hai 2 vào sổ đr okla xác nhận đồng ý vâng dạ rồi được chính xác");
    private static final Pattern YES_WORD = Pattern.compile("(?:.*\\b)?(?:luu|ghi|dung|chuan|chot|duyet|yes|dr|okla|ok|oke|okie|oki|xac nhan|dong y|vang|da|u|uh|um)\\b.*");
    private static final Pattern NO_WORD = Pattern.compile(".*\\b(?:khong|ko|k|dung (?:luu|ghi)|khoi|thoi|huy|bo|sai|chua)\\b.*");

    private final ExpenseConversationService spending;
    private final FinanceFocusService financeFocusService;
    private final ExpenseEntryService expenseEntryService;
    private final ConversationMemoryService conversationMemoryService;
    private final ChoicePromptService choicePromptService;

    public MoneyFollowUpResolverImpl(
            ExpenseConversationService spending, FinanceFocusService financeFocusService, ExpenseEntryService expenseEntryService,
            ConversationMemoryService conversationMemoryService,
            ChoicePromptService choicePromptService) {
        this.spending = spending;
        this.financeFocusService = financeFocusService;
        this.expenseEntryService = expenseEntryService;
        this.conversationMemoryService = conversationMemoryService;
        this.choicePromptService = choicePromptService;
    }

    @Override
    public PhraseStep draft(long uid, long account, String s, String g, String f) {
        var lines = spending.draft(uid, account);
        if (lines.isEmpty()) return null;
        boolean plain = FollowUpText.plain(s);
        String spoken = FollowUpText.spokenMoney(s), m = ChatLanguage.fold(spoken);
        var amount = Pattern.compile(EverydayText.AMT).matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            int row = row(lines, rest, plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, spending.value(value)));
            String label = String.join(" ", FollowUpText.left(rest, FollowUpText.Words.of(FollowUpText.BASE, "thêm quên cả cộng món khoản"), plain));
            if (Pattern.compile("(?:^|.* )(?:them|quen|con|nua|ca|cong)(?: .*|$)").matcher(m).matches() && !label.isEmpty() && label.split(" ").length <= 5)
                return new PhraseStep(null, spending.addToDraft(uid, account, label, spending.value(value)));
            return null;
        }
        var bare = Pattern.compile("^(.+?) (\\d{1,3})(?: .*)?$").matcher(g);
        if (bare.matches() && row(lines, bare.group(1), plain) >= 0 && FollowUpText.left(s.substring(bare.end(2)), FollowUpText.Words.of(FollowUpText.BASE), plain).isEmpty())
            return new PhraseStep(null, spending.editDraft(uid, account, row(lines, bare.group(1), plain), Long.parseLong(bare.group(2)) * 1000));
        if (g.matches(".*\\b(?:bo|xoa|khong co|khoi|tru)\\b.+")) {
            int row = row(lines, s.replaceAll(FollowUpText.F + "\\b(?:bỏ|xóa|xoá|không có|khỏi|trừ|bo|xoa|khong co|ra|đi)\\b", " "), plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, 0));
        }
        if (YES_WORD.matcher(g).matches() && !NO_WORD.matcher(f).matches() && FollowUpText.left(s, YES, plain).isEmpty()) return approve(uid, account);
        if (NO_WORD.matcher(f).matches() && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "lưu ghi hủy huỷ không ko k khỏi đừng bỏ xóa xoá sai rồi nữa"), plain).isEmpty()) return PhraseStep.as("hủy");
        return null;
    }

    private PhraseStep approve(long uid, long account) {
        var saved = spending.approveBatch(uid, account);
        if (saved.isEmpty()) return null;
        conversationMemoryService.touchedBatch(uid, account, saved.get());
        return PhraseStep.say(saved.get());
    }

    /** Dòng của bản nháp mà cụm này nói tới, -1 nếu không rõ. */
    private static int row(List<EntryView> lines, String text, boolean plain) {
        String f = ChatLanguage.fold(text);
        var at = Pattern.compile("\\b(?:dong|cai|khoan|mon|so)(?: thu| so)? (\\d|dau tien|dau|nhat|hai|ba|bon|cuoi)\\b").matcher(f);
        if (at.find()) {
            int i = switch (at.group(1)) { case "dau tien", "dau", "nhat" -> 1; case "hai" -> 2; case "ba" -> 3; case "bon" -> 4; case "cuoi" -> lines.size(); default -> Integer.parseInt(at.group(1)); };
            return i >= 1 && i <= lines.size() ? i - 1 : -1;
        }
        String key = TextNormalizer.fold(String.join(" ", FollowUpText.left(text, FollowUpText.MONEY_FILL, plain)));
        if (key.isEmpty()) return -1;
        int hit = -1;
        for (int i = 0; i < lines.size(); i++) if ((" " + ChatLanguage.fold(lines.get(i).label()) + " ").contains(" " + key + " ")) {
            if (hit >= 0) return -1;
            hit = i;
        }
        return hit;
    }

    @Override
    public PhraseStep pendingMoney(long uid, long account, String g, String f) {
        String action = financeFocusService.pendingAction(uid, account);
        if (action == null) {
            if (!spending.deletePending(account)) return null;
            if (f.matches("(?:nham[, ]+)?(?:thoi|khong|ko|k|khoan|khoan da|huy|dung)(?:[, ]+(?:xoa|giu lai|giu nguyen|de do|di|da|dung xoa|de lai|bo|cu de))*|(?:nham[, ]+)?(?:dung|khong|khoi) xoa(?: nua)?|giu lai(?: di)?|de do(?: di)?|thoi de do")) return PhraseStep.as("hủy");
            if (f.matches("(?:(?:u|uh|ok|oke|okie|dung roi|chac chan|dong y|vang|co|yes)[, ]*)*(?:xoa|bo|huy)(?: di| luon| luon di| no di| giup minh)*|chac chan(?: roi)?|(?:u|uh|ok|oke|okie|vang|yes|dung roi|dong y|co|xac nhan)")) return PhraseStep.as("xác nhận xóa khoản");
            return null;
        }
        if (action.equals("DIRECTION")) {
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:chi|tien ra|tra|tra cho ho|chi ra|minh tra|dua ho)(?: do| ra| nhe| nha| di| thoi)*")) return PhraseStep.as("chi");
            if (f.matches("(?:(?:minh|toi|la|khoan) )*(?:thu|tien vao|nhan|nhan duoc|duoc nhan|ho dua(?: minh)?|thu vao)(?: do| vao| nhe| nha| di| thoi)*")) return PhraseStep.as("thu");
        }
        if (action.equals("UNIT")) {
            if (f.matches("(?:la )?(?:k|nghin|ngan|ka|canh)(?: nhe| nha| dong| do| chu)*")) return PhraseStep.as("k");
            var exact = Pattern.compile("^(?:la |a )?(\\d[\\d.,]* ?(?:k|nghin|ngan|tr|trieu|d|dong))(?: nhe| nha| chu)*$").matcher(f);
            if (exact.matches()) return PhraseStep.as(financeFocusService.pendingText(uid, account) + " " + exact.group(1).replaceAll("\\s+", ""));
        }
        return null;
    }

    /** Câu gọi đúng một khoản: "khoản ăn trưa là 55k", "tiền ăn trưa 55k chứ". */
    private static boolean rfNamed(String raw) {
        return ChatLanguage.fold(raw).matches(".*\\b(?:khoan|tien|bua)\\b.*");
    }

    @Override
    public PhraseStep money(long uid, long account, RecentItem recent, String s, String g, String raw, LocalDate today, boolean talking) {
        if (financeFocusService.awaiting(uid, account) || g.matches(".*\\b(?:nhac|neu|gia su|ngan sach|vi|muon)\\b.*") || TextNormalizer.lower(s).matches("(?U).*\\b(?:vay|mượn)\\b.*") && !g.matches("vay (?:la )?.*(?:bao nhieu|nhieu|tong).*")) return null;
        boolean live = "S".equals(recent.last()), plain = FollowUpText.plain(s);
        var latest = expenseEntryService.latest(uid, 20);
        if (latest.isEmpty() || !live && !"R".equals(recent.last()) && !"F".equals(recent.last()) && !rfNamed(raw)) return null;
        var current = recent.entry() == null ? null : latest.stream().filter(e -> e.id() == recent.entry()).findFirst().orElse(null);
        var batch = conversationMemoryService.batch(account, latest);
        String spoken = FollowUpText.spokenMoney(s), m = ChatLanguage.fold(spoken), rf = ChatLanguage.fold(raw);
        boolean fixing = FollowUpText.marked(raw) || rf.matches(".*\\b(?:quen|sua|cap nhat|chinh)\\b.*");

        var amount = Pattern.compile(EverydayText.AMT).matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1)), restF = ChatLanguage.fold(rest);
            if (amount.find()) {
                // "khoản 50k sửa thành 55k"
                var from = Pattern.compile("^(?:khoan|cai|mon) (\\S+) (?:sua|doi|chuyen)?(?: lai)? ?(?:thanh|sang|la) (\\S+)(?: .*)?$").matcher(m);
                if (!from.matches()) return null;
                long old = spending.value(from.group(1)), now = spending.value(from.group(2));
                var hits = latest.stream().filter(e -> e.amount() == old).toList();
                return hits.size() == 1 && now > 0 ? fix(uid, account, hits.getFirst(), from.group(2)) : null;
            }
            var words = FollowUpText.left(rest, FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "khoản tiền số hết gõ chính xác thực ra hóa hoá tăng giảm nâng hạ đơn món thêm cộng vào chi"), plain);
            // "50k" trơn có thể là khoản mới, nên không tự sửa khoản cũ
            if (words.isEmpty() && EverydayText.bareAmount(raw)) return null;
            if (live && current != null && restF.matches(".*\\b(?:giam|bot|tru)\\b.*") && !restF.matches(".*\\b(?:con|xuong|thanh|la)\\b.*")
                    && FollowUpText.left(rest, FollowUpText.Words.of(FollowUpText.BASE, "giảm bớt trừ được đi khuyến mãi mại voucher mã tiền ra rồi"), plain).isEmpty()) {
                long less = current.amount() - spending.value(value);
                return less > 0 ? fix(uid, account, current, less + "đ") : null;
            }
            // "50k là ăn sáng": gọi lại tên của khoản vừa ghi
            var called = Pattern.compile("^" + EverydayText.AMT + " (?:do |nay |kia )?la (\\p{L}.+)$").matcher(m);
            if (live && current != null && called.matches() && spending.value(value) == current.amount() && ClauseSplitter.SPENT.matcher(called.group(2)).matches()) return PhraseStep.as("sửa khoản #" + current.id() + " thành " + spoken.substring(called.start(2)));
            // "khoản trước là 45k", "khoản đầu là 45k": hỏi đúng khoản nào
            if (!rf.matches("(?:sua|doi|chinh|cap nhat) .*") && restF.matches(".*\\b(?:khoan|cai|mon) (?:truoc|dau|dau tien|kia|thu \\S+)\\b.*") && latest.size() > 1 && FollowUpText.left(rest, FollowUpText.Words.of(FollowUpText.BASE, FollowUpText.CHANGE, "khoản món tiền trước đầu tiên thứ nhất hai ba"), plain).isEmpty())
                return choose(account, latest, "Bạn muốn sửa khoản nào thành " + EverydayText.money(spending.value(value)) + "?", e -> "sửa khoản #" + e.id() + " " + value);
            if (words.isEmpty() && current != null && (live || fixing || restF.matches(".*\\b(?:khoan|mon)\\b.*"))) {
                if (restF.matches(".*\\b(?:them|cong)\\b.*")) return fix(uid, account, current, current.amount() + spending.value(value) + "đ");
                return fix(uid, account, current, value);
            }
            // "thêm 20k tiền nước vào khoản đó": cộng vào chính khoản này
            if (live && current != null && restF.matches(".*\\b(?:them|cong)\\b.*\\b(?:vao|cho) (?:khoan|cai|hoa don|do|mon)\\b.*")) return fix(uid, account, current, current.amount() + spending.value(value) + "đ");
            if (words.isEmpty() || words.size() > 4) return null;
            var hit = EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit == null) {
                // "bữa trưa" cũng là "ăn trưa"
                String meal = TextNormalizer.fold(String.join(" ", words)).replaceFirst("^bua ", "");
                hit = EverydayText.byLabel(latest, meal);
            }
            if (hit != null && rf.matches("sua .*") && !rf.matches(".*\\b(?:thanh|lai|khoan|cai|mon|tien|con|la)\\b.*")) return null;
            boolean added = restF.matches(".*\\b(?:them|cong|nua)\\b.*");
            if (hit != null && !added) {
                if (fixing || restF.matches(".*\\b(?:la|khoan|cai|mon)\\b.*")) return fix(uid, account, hit, value);
                // "ăn trưa 45k thôi" sau khi đã có khoản ăn trưa: sửa hay là khoản khác, để người dùng chọn
                boolean same = ChatLanguage.fold(hit.label()).equals(TextNormalizer.fold(String.join(" ", words))) && rf.matches(".*\\b(?:thoi|a)$");
                if (batch.contains(hit) || same) return new PhraseStep(null, choicePromptService.ask(account, "“" + hit.label() + "” đang là " + EverydayText.money(hit.amount()) + ". Bạn muốn sửa thành " + EverydayText.money(spending.value(value)) + " hay ghi thêm một khoản?", null,
                        new ChoiceOption("Sửa thành " + EverydayText.money(spending.value(value)), "sửa khoản #" + hit.id() + " " + value), new ChoiceOption("Ghi thêm một khoản " + EverydayText.money(spending.value(value)), "chi " + hit.label() + " " + value)));
                return null;
            }
            var near = current != null ? current : batch.isEmpty() ? null : batch.getFirst();
            if (hit == null && live && near != null && !near.income() && near.day().equals(today) && (added || rf.matches("^(?:a )?(?:quen|con|ca|va|voi)\\b.*")) && !restF.matches(".*\\b(?:ho|nguoi ta|ban|bao|noi|khac|kia)\\b.*"))
                return PhraseStep.as("chi " + String.join(" ", words) + " " + value);
            return null;
        }
        // Số trơn: "60 mới đúng", "rau 20 chứ"
        var bare = Pattern.compile("^(.*?)\\b(\\d{1,3})\\b(.*)$").matcher(g);
        if (bare.matches() && fixing && live && FollowUpText.timed(TimeWords.normalize(s, today)) == null) {
            var words = FollowUpText.left(bare.group(1) + " " + bare.group(3), FollowUpText.MONEY_FILL, true);
            var hit = words.isEmpty() ? current : EverydayText.byLabel(latest, String.join(" ", words));
            if (hit != null && hit.amount() % 1000 == 0 && hit.amount() < 1_000_000) return fix(uid, account, hit, bare.group(2) + "k");
        }
        if (!live && !fixing) return null;
        // Ngày khác
        var past = Pattern.compile("(hom qua|hqua|hom wa|h\\.qua|toi qua|hom kia|bua qua|(?:ngay )?\\d{1,2}/\\d{1,2}|ngay \\d{1,2})").matcher(g);
        if (live && !(talking && rf.matches("(?:con|the|vay|va)\\b.*")) && !rf.matches("(?:con|the|vay) .*|.*\\b(?:thi sao|sao)$") && past.find() && !past.find(past.end())) {
            past.find(0);
            String rest = s.substring(0, past.start()) + " " + s.substring(past.end());
            boolean all = ChatLanguage.fold(rest).matches(".*\\b(?:ca hai|ca 2|ca ba|ca \\d|tat ca|het)\\b.*");
            if (FollowUpText.left(rest.replaceAll(FollowUpText.F + "\\bcả (?:hai|ba|bốn|\\d)\\b|\\btất cả\\b", " "), DAY_FILL, plain).isEmpty()) {
                String word = past.group().replaceFirst("^(?:hqua|hom wa|h\\.qua|toi qua|bua qua)$", "hom qua").replaceFirst("^ngay ", "");
                var date = EverydayText.pastDay(word.matches("\\d{1,2}") ? word + "/" + today.getMonthValue() : word, today);
                if (date == null) return PhraseStep.say("Ngày chi không hợp lệ hoặc ở tương lai. Chưa sửa.");
                String shown = date.equals(today.minusDays(1)) ? "hôm qua" : date.getDayOfMonth() + "/" + date.getMonthValue();
                var together = batch.size() > 1 ? batch : all ? latest.stream().limit(2).toList() : List.<EntryView>of();
                if (all && together.size() > 1) {
                    together.forEach(e -> expenseEntryService.moveEntry(uid, e.id(), date));
                    return PhraseStep.say("Đã chuyển " + together.size() + " khoản sang ngày " + EverydayText.DAY.format(date) + ": " + EverydayText.labels(together.stream().sorted(Comparator.comparingLong(EntryView::id)).toList()) + ".");
                }
                if (current == null || batch.size() > 1 && batch.contains(current)) return null;
                return financeFocusService.entryFocus(uid, account) == current.id() ? PhraseStep.as("khoản này là " + shown) : PhraseStep.say(expenseEntryService.moveEntry(uid, current.id(), date));
            }
        }
        // Xóa
        if (g.matches(".*\\b(?:xoa|bo|huy|go|khong tinh|thua|undo|hoan tac)\\b.*") && !g.matches(".*\\d.*")) {
            var words = FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "xóa xoá bỏ hủy huỷ gỡ không tính thừa undo hoàn tác khoản món sổ khỏi ra ghi rồi tiền chi giao dịch"), plain);
            if (words.isEmpty() && current != null && live) return PhraseStep.as("xóa khoản #" + current.id());
            if (g.matches(".*\\b(?:khoan|cai|mon) (?:truoc|kia)\\b.*") && latest.size() > 1 && live && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "xóa xoá bỏ hủy huỷ khoản món trước đầu tiên"), plain).isEmpty())
                return choose(account, latest, "Bạn muốn xóa khoản nào?", e -> "xóa khoản #" + e.id());
            String source = raw.contains(",") && words.isEmpty() ? raw.substring(0, raw.lastIndexOf(',')) : null;
            var hit = words.isEmpty() ? source == null ? null : EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", FollowUpText.left(source, FollowUpText.Words.of(FollowUpText.BASE, "không mua lấy khoản món tiền"), plain)))) : EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit != null && (live || g.matches(".*\\b(?:khoan|mon|tien)\\b.*"))) return PhraseStep.as("xóa khoản #" + hit.id());
        }
        if (!live) return null;
        if (current != null) {
            if (g.matches("(?:cai|khoan)(?: nay| do)? (?:la |ghi )?(?:khoan |tien )?thu(?: nhap| vao)?(?: ma| chu| co| day)*|(?:minh )?nhan duoc(?: ma| chu| day)*") || rf.matches("(?:minh )?(?:nhan duoc|thu) (?:chu )?khong phai (?:la )?chi.*"))
                return PhraseStep.say(expenseEntryService.flipEntry(uid, current.id(), true));
            var rename = Pattern.compile("^(?:(?:doi|sua|ghi|dat)(?: lai)? )?(?:(?:noi dung|ten|tieu de)(?: lai)?(?: thanh| la| sang)|(?<=ghi |lai )la) (.+?)(?: nhe| nha| di)*$").matcher(rf);
            if (rename.matches() && !MoneyMention.has(rename.group(1))) return PhraseStep.as("sửa khoản #" + current.id() + " thành " + raw.strip().substring(rename.start(1), rename.end(1)));
            var remark = Pattern.compile("^(?:them )?ghi chu(?: them)?(?: la|:)? (?:la )?(.+?)(?: nhe| nha)*$").matcher(rf);
            if (remark.matches() && !MoneyMention.has(remark.group(1))) return PhraseStep.as("sửa khoản #" + current.id() + " thành " + current.label() + " (" + raw.strip().substring(remark.start(1), remark.end(1)) + ")");
            var tag = Pattern.compile("^(?:(?:xep|chuyen|cho|phan loai|tinh|gan|dua)(?: no| khoan nay| cai nay)? ?(?:vao|sang|la)?(?: nhom| muc| loai)?|nhom|muc) (.+?)(?: nhe| nha| di)*$").matcher(g);
            if (tag.matches()) {
                String category = spending.exactCategory(tag.group(1));
                if (category != null) return financeFocusService.entryFocus(uid, account) == current.id() ? PhraseStep.as("khoản này là " + category) : PhraseStep.say(expenseEntryService.tagEntry(uid, current.id(), category));
            }
            // "thêm ly nữa": mua thêm đúng món đó
            if (g.matches(".*\\b(?:them|lan nua|y het|y chang)\\b.*") && spending.categoryIn(g) == null && !g.matches(".*\\d{2,}.*") && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "thêm một 1 cái ly cốc phần lần tô bát dĩa suất vé chai lon hộp gói chiếc y chang hệt mua ghi lại như"), plain).isEmpty()
                    && !g.matches("(?:thoi )?(?:them|lai)(?: di)?"))
                return PhraseStep.as((current.income() ? "thu " : "chi ") + current.label() + " " + current.amount() + "đ");
        }
        if (current != null && g.matches("(?:ghi )?(?:sai|nham|lon)(?: roi| tien| so tien| mat| het| roi do)*"))
            return conversationMemoryService.awaitAmount(account, "Khoản “" + current.label() + "” đang là " + EverydayText.money(current.amount()) + ". Đúng là bao nhiêu? Bạn gửi số tiền đúng, ví dụ “60k”, hoặc nhắn “xóa đi”. Chưa sửa.", current.id());
        if (g.matches("thu tru chi (?:con |la |con lai )*(?:bao nhieu|nhieu|nhiu|bn).*")) return PhraseStep.as("còn bao nhiêu tiền?");
        // Hỏi tổng ngay sau khi ghi
        if (spending.categoryIn(g) == null && !g.matches("tong chi .*|.*\\b(?:tat ca|ca nhan|chuyen)\\b.*|con .*") && g.matches(".*\\b(?:bao nhieu|nhieu|nhiu|bn|bnh|may|tong|bao nhiu)\\b.*") && FollowUpText.left(s, FollowUpText.Words.of(FollowUpText.BASE, "tổng cộng bao nhiêu nhiu nhiêu bn bnh hnay mấy hết rồi r tính xem giờ đến tới từ sáng cả ngày hôm nay bữa ni chừ tiêu chi xài đốt tốn tiền được tất"), plain).isEmpty())
            return PhraseStep.as("tổng chi hôm nay");
        return null;
    }

    private PhraseStep choose(long account, List<EntryView> latest, String question, java.util.function.Function<EntryView, String> text) {
        return new PhraseStep(null, choicePromptService.ask(account, question, null, latest.stream().limit(4)
                .map(e -> new ChoiceOption(e.label() + " · " + EverydayText.money(e.amount()) + " · " + e.day().getDayOfMonth() + "/" + e.day().getMonthValue(), text.apply(e))).toArray(ChoiceOption[]::new)));
    }

    private PhraseStep fix(long uid, long account, EntryView entry, String amount) {
        long n = spending.value(amount);
        if (n <= 0) return null;
        String value = n % 1000 == 0 ? n / 1000 + "k" : n + "đ";
        return PhraseStep.as(financeFocusService.entryFocus(uid, account) == entry.id() ? "sửa thành " + value : "sửa khoản #" + entry.id() + " " + value);
    }
}
