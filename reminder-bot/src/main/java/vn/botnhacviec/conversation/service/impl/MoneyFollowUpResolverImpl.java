package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.conversation.constants.ClauseSplitterPatterns;
import vn.botnhacviec.conversation.constants.ContextTalkConstants;
import vn.botnhacviec.conversation.constants.ConversationCodes;
import vn.botnhacviec.conversation.constants.ConversationLimits;
import vn.botnhacviec.conversation.constants.ConversationWords;
import vn.botnhacviec.conversation.constants.FollowUpTextPatterns;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverCommands;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverMessages;
import vn.botnhacviec.conversation.constants.MoneyFollowUpResolverPatterns;
import vn.botnhacviec.conversation.constants.RecentKind;
import vn.botnhacviec.conversation.dto.ChoiceOption;
import vn.botnhacviec.conversation.dto.PhraseStep;
import vn.botnhacviec.conversation.dto.RecentItem;
import vn.botnhacviec.conversation.service.ChoicePromptService;
import vn.botnhacviec.conversation.service.ConversationMemoryService;
import vn.botnhacviec.conversation.service.MoneyFollowUpResolver;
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

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

@Service
public class MoneyFollowUpResolverImpl implements MoneyFollowUpResolver {

    private static final FollowUpText.Words DAY_FILL = FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, MoneyFollowUpResolverMessages.KHOAN_CUA_VAO_NGAY_MUA);
    // ------------------------------------------------------------------ bản nháp nhiều khoản

    private static final FollowUpText.Words YES = FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.LUU_GHI_DUNG_CHUAN_CHOT);

    private final ExpenseConversationService spending;
    private static final FollowUpText.Words ONLY = FollowUpText.Words.of(MoneyFollowUpResolverMessages.ONLY);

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
        var amount = MoneyFollowUpResolverPatterns.DRAFT_PATTERN.matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1));
            int row = row(lines, rest, plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, spending.value(value)));
            String label = String.join(" ", FollowUpText.left(rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.THEM_QUEN_CA_CONG_MON), plain));
            if (MoneyFollowUpResolverPatterns.THEM_QUEN_CON_NUA.matcher(m).matches() && !label.isEmpty() && label.split(" ").length <= ConversationLimits.MAX_LABEL_WORDS)
                return new PhraseStep(null, spending.addToDraft(uid, account, label, spending.value(value)));
            return null;
        }
        var bare = MoneyFollowUpResolverPatterns.DRAFT_PATTERN_2.matcher(g);
        if (bare.matches() && row(lines, bare.group(1), plain) >= 0 && FollowUpText.left(s.substring(bare.end(2)), FollowUpText.Words.of(FollowUpTextPatterns.BASE), plain).isEmpty())
            return new PhraseStep(null, spending.editDraft(uid, account, row(lines, bare.group(1), plain), Long.parseLong(bare.group(2)) * 1000));
        if (MoneyFollowUpResolverPatterns.BO_XOA_KHONG_CO.matcher(g).matches()) {
            int row = row(lines, MoneyFollowUpResolverPatterns.BO_XOA_KHONG_CO_2.matcher(s).replaceAll(" "), plain);
            if (row >= 0) return new PhraseStep(null, spending.editDraft(uid, account, row, 0));
        }
        if (MoneyFollowUpResolverPatterns.YES_WORD.matcher(g).matches() && !MoneyFollowUpResolverPatterns.NO_WORD.matcher(f).matches() && FollowUpText.left(s, YES, plain).isEmpty()) return approve(uid, account);
        if (MoneyFollowUpResolverPatterns.NO_WORD.matcher(f).matches() && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.LUU_GHI_HUY_KHONG_KO), plain).isEmpty()) return PhraseStep.as(MoneyFollowUpResolverCommands.HUY);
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
        var at = MoneyFollowUpResolverPatterns.DONG_CAI_KHOAN_MON.matcher(f);
        if (at.find()) {
            int i = switch (at.group(1)) { case ConversationWords.DAU_TIEN, ConversationWords.DAU, ConversationWords.NHAT -> 1; case ConversationWords.HAI -> 2; case ConversationWords.BA -> 3; case ConversationWords.BON -> 4; case ConversationWords.CUOI -> lines.size(); default -> Integer.parseInt(at.group(1)); };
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
            if (MoneyFollowUpResolverPatterns.NHAM_THOI_KHONG_KO.matcher(f).matches()) return PhraseStep.as(MoneyFollowUpResolverCommands.HUY);
            if (MoneyFollowUpResolverPatterns.UH_OK_OKE_OKIE.matcher(f).matches()) return PhraseStep.as(MoneyFollowUpResolverCommands.XAC_NHAN_XOA_KHOAN);
            return null;
        }
        if (action.equals(ConversationCodes.DIRECTION)) {
            if (MoneyFollowUpResolverPatterns.MINH_TOI_LA_KHOAN.matcher(f).matches()) return PhraseStep.as("chi");
            if (MoneyFollowUpResolverPatterns.MINH_TOI_LA_KHOAN_2.matcher(f).matches()) return PhraseStep.as("thu");
        }
        if (action.equals(ConversationCodes.UNIT)) {
            if (MoneyFollowUpResolverPatterns.LA_NGHIN_NGAN_KA.matcher(f).matches()) return PhraseStep.as("k");
            var exact = MoneyFollowUpResolverPatterns.LA_NGHIN_NGAN_TR.matcher(f);
            if (exact.matches()) return PhraseStep.as(financeFocusService.pendingText(uid, account) + " " + exact.group(1).replaceAll("\\s+", ""));
        }
        return null;
    }

    /** Câu gọi đúng một khoản: "khoản ăn trưa là 55k", "tiền ăn trưa 55k chứ". */
    private static boolean rfNamed(String raw) {
        return MoneyFollowUpResolverPatterns.KHOAN_TIEN_BUA.matcher(ChatLanguage.fold(raw)).matches();
    }

    @Override
    public PhraseStep money(long uid, long account, RecentItem recent, String s, String g, String raw, LocalDate today, boolean talking) {
        if (financeFocusService.awaiting(uid, account) || MoneyFollowUpResolverPatterns.NHAC_NEU_GIA_SU.matcher(g).matches() || MoneyFollowUpResolverPatterns.VAY_MUON.matcher(TextNormalizer.lower(s)).matches() && !MoneyFollowUpResolverPatterns.VAY_LA_BAO_NHIEU.matcher(g).matches()) return null;
        // Giá người khác mua không phải lời sửa khoản của mình
        if (ContextTalkConstants.SOMEONE_ELSE.matcher(ChatLanguage.fold(raw)).matches()) return null;
        boolean live = RecentKind.EXPENSE.equals(recent.last()), plain = FollowUpText.plain(s);
        var latest = expenseEntryService.latest(uid, ConversationLimits.RECENT_ENTRIES);
        if (latest.isEmpty() || !live && !RecentKind.REMINDER.equals(recent.last()) && !RecentKind.FIRED_REMINDER.equals(recent.last()) && !rfNamed(raw)) return null;
        var current = recent.entry() == null ? null : latest.stream().filter(e -> e.id() == recent.entry()).findFirst().orElse(null);
        var batch = conversationMemoryService.batch(account, latest);
        String spoken = FollowUpText.spokenMoney(s), m = ChatLanguage.fold(spoken), rf = ChatLanguage.fold(raw);
        boolean fixing = FollowUpText.marked(raw) || MoneyFollowUpResolverPatterns.QUEN_SUA_CAP_NHAT.matcher(rf).matches();

        var amount = MoneyFollowUpResolverPatterns.DRAFT_PATTERN.matcher(m);
        if (amount.find()) {
            String value = EverydayText.compact(spoken.substring(amount.start(1), amount.end(1)));
            String rest = spoken.substring(0, amount.start(1)) + " " + spoken.substring(amount.end(1)), restF = ChatLanguage.fold(rest);
            if (amount.find()) {
                // "khoản 50k sửa thành 55k"
                var from = MoneyFollowUpResolverPatterns.KHOAN_CAI_MON_SUA.matcher(m);
                if (!from.matches()) return null;
                long old = spending.value(from.group(1)), now = spending.value(from.group(2));
                var hits = latest.stream().filter(e -> e.amount() == old).toList();
                return hits.size() == 1 && now > 0 ? fix(uid, account, hits.getFirst(), from.group(2)) : null;
            }
            var words = FollowUpText.left(rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, MoneyFollowUpResolverMessages.KHOAN_TIEN_SO_HET_GO), plain);
            // "50k" trơn có thể là khoản mới, nên không tự sửa khoản cũ
            if (words.isEmpty() && EverydayText.bareAmount(raw)) return null;
            if (live && current != null && MoneyFollowUpResolverPatterns.GIAM_BOT_TRU.matcher(restF).matches() && !MoneyFollowUpResolverPatterns.CON_XUONG_THANH_LA.matcher(restF).matches()
                    && FollowUpText.left(rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.GIAM_BOT_TRU_DUOC_DI), plain).isEmpty()) {
                long less = current.amount() - spending.value(value);
                return less > 0 ? fix(uid, account, current, less + "đ") : null;
            }
            // "50k là ăn sáng": gọi lại tên của khoản vừa ghi
            var called = MoneyFollowUpResolverPatterns.DO_NAY_KIA_LA.matcher(m);
            if (live && current != null && called.matches() && spending.value(value) == current.amount() && ClauseSplitterPatterns.SPENT.matcher(called.group(2)).matches()) return PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH.formatted(current.id(), spoken.substring(called.start(2))));
            // "khoản trước là 45k", "khoản đầu là 45k": hỏi đúng khoản nào
            if (!MoneyFollowUpResolverPatterns.SUA_DOI_CHINH_CAP.matcher(rf).matches() && MoneyFollowUpResolverPatterns.KHOAN_CAI_MON_TRUOC.matcher(restF).matches() && latest.size() > 1 && FollowUpText.left(rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, MoneyFollowUpResolverMessages.KHOAN_MON_TIEN_TRUOC_DAU), plain).isEmpty())
                return choose(account, latest, MoneyFollowUpResolverMessages.BAN_MUON_SUA_KHOAN_NAO.formatted(EverydayText.money(spending.value(value))), e -> MoneyFollowUpResolverMessages.SUA_KHOAN.formatted(e.id(), value));
            if (words.isEmpty() && current != null && (live || fixing || MoneyFollowUpResolverPatterns.KHOAN_MON.matcher(restF).matches())) {
                if (MoneyFollowUpResolverPatterns.THEM_CONG.matcher(restF).matches()) return fix(uid, account, current, current.amount() + spending.value(value) + "đ");
                return fix(uid, account, current, value);
            }
            // "thêm 20k tiền nước vào khoản đó": cộng vào chính khoản này
            if (live && current != null && MoneyFollowUpResolverPatterns.THEM_CONG_VAO_CHO.matcher(restF).matches()) return fix(uid, account, current, current.amount() + spending.value(value) + "đ");
            // “cà phê có 25k cơ”: có, chỉ là lời đính chính chứ không thuộc tên khoản
            int before = words.size();
            if (words.size() > 1) words = FollowUpText.left(String.join(" ", words), ONLY, false);
            boolean restated = words.size() < before;
            var mentioned = mentioned(latest, rf);
            if (live && !added(restF) && mentioned != null) return MoneyFollowUpResolverPatterns.THAT_ENTRY.matcher(g).matches() ? fix(uid, account, mentioned, value) : sameOrNew(account, mentioned, value);
            if (words.isEmpty() || words.size() > ConversationLimits.MAX_ENTRY_WORDS) return null;
            var hit = EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit == null) {
                // "bữa trưa" cũng là "ăn trưa"
                String meal = MoneyFollowUpResolverPatterns.BUA.matcher(TextNormalizer.fold(String.join(" ", words))).replaceFirst("");
                hit = EverydayText.byLabel(latest, meal);
            }
            if (hit != null && MoneyFollowUpResolverPatterns.SUA.matcher(rf).matches() && !MoneyFollowUpResolverPatterns.THANH_LAI_KHOAN_CAI.matcher(rf).matches()) return null;
            boolean added = added(restF);
            if (hit != null && !added) {
                if (fixing || live && restated || MoneyFollowUpResolverPatterns.LA_KHOAN_CAI_MON.matcher(restF).matches()) return fix(uid, account, hit, value);
                // "ăn trưa 45k thôi" sau khi đã có khoản ăn trưa: sửa hay là khoản khác, để người dùng chọn
                boolean same = ChatLanguage.fold(hit.label()).equals(TextNormalizer.fold(String.join(" ", words))) && MoneyFollowUpResolverPatterns.THOI.matcher(rf).matches();
                if (batch.contains(hit) || same) return sameOrNew(account, hit, value);
                return null;
            }
            var near = current != null ? current : batch.isEmpty() ? null : batch.getFirst();
            if (hit == null && live && near != null && !near.income() && near.day().equals(today) && (added || MoneyFollowUpResolverPatterns.QUEN_CON_CA_VA.matcher(rf).matches()) && !MoneyFollowUpResolverPatterns.HO_NGUOI_TA_BAN.matcher(restF).matches())
                return PhraseStep.as("chi " + String.join(" ", words) + " " + value);
            return null;
        }
        // Số trơn: "60 mới đúng", "rau 20 chứ"
        var bare = MoneyFollowUpResolverPatterns.MONEY_PATTERN.matcher(g);
        if (bare.matches() && fixing && live && FollowUpText.timed(TimeWords.normalize(s, today)) == null) {
            var words = FollowUpText.left(bare.group(1) + " " + bare.group(3), FollowUpText.MONEY_FILL, true);
            var hit = words.isEmpty() ? current : EverydayText.byLabel(latest, String.join(" ", words));
            if (hit != null && hit.amount() % 1000 == 0 && hit.amount() < 1_000_000) return fix(uid, account, hit, bare.group(2) + "k");
        }
        if (!live && !fixing) return null;
        // Ngày khác
        var past = MoneyFollowUpResolverPatterns.HOM_QUA_HQUA_WA.matcher(g);
        if (live && !(talking && MoneyFollowUpResolverPatterns.CON_THE_VAY_VA.matcher(rf).matches()) && !MoneyFollowUpResolverPatterns.CON_THE_VAY_THI.matcher(rf).matches() && past.find() && !past.find(past.end())) {
            past.find(0);
            String rest = s.substring(0, past.start()) + " " + s.substring(past.end());
            boolean all = MoneyFollowUpResolverPatterns.CA_HAI_2_BA.matcher(ChatLanguage.fold(rest)).matches();
            if (FollowUpText.left(MoneyFollowUpResolverPatterns.CA_HAI_BA_BON.matcher(rest).replaceAll(" "), DAY_FILL, plain).isEmpty()) {
                String word = MoneyFollowUpResolverPatterns.NGAY.matcher(MoneyFollowUpResolverPatterns.HQUA_HOM_WA_QUA.matcher(past.group()).replaceFirst("hom qua")).replaceFirst("");
                var date = EverydayText.pastDay(MoneyFollowUpResolverPatterns.MONEY_PATTERN_2.matcher(word).matches() ? word + "/" + today.getMonthValue() : word, today);
                if (date == null) return PhraseStep.say(MoneyFollowUpResolverMessages.NGAY_CHI_KHONG_HOP_LE);
                String shown = date.equals(today.minusDays(1)) ? MoneyFollowUpResolverMessages.HOM_QUA : date.getDayOfMonth() + "/" + date.getMonthValue();
                var together = batch.size() > 1 ? batch : all ? latest.stream().limit(2).toList() : List.<EntryView>of();
                if (all && together.size() > 1) {
                    together.forEach(e -> expenseEntryService.moveEntry(uid, e.id(), date));
                    return PhraseStep.say(MoneyFollowUpResolverMessages.DA_CHUYEN_KHOAN_SANG_NGAY.formatted(together.size(), EverydayText.DAY.format(date), EverydayText.labels(together.stream().sorted(Comparator.comparingLong(EntryView::id)).toList())));
                }
                if (current == null || batch.size() > 1 && batch.contains(current)) return null;
                return financeFocusService.entryFocus(uid, account) == current.id() ? PhraseStep.as(MoneyFollowUpResolverCommands.KHOAN_NAY_LA.formatted(shown)) : PhraseStep.say(expenseEntryService.moveEntry(uid, current.id(), date));
            }
        }
        // Xóa
        if (MoneyFollowUpResolverPatterns.XOA_BO_HUY_GO.matcher(g).matches() && !MoneyFollowUpResolverPatterns.MONEY_PATTERN_3.matcher(g).matches()) {
            var words = FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.XOA_BO_HUY_GO_KHONG), plain);
            var firstHalf = words.isEmpty() && raw.contains(",") ? EverydayText.byLabel(latest, MoneyFollowUpResolverPatterns.NOT_BOUGHT.matcher(ChatLanguage.fold(raw.substring(0, raw.lastIndexOf(',')))).replaceFirst("")) : null;
            if (firstHalf != null && live) return PhraseStep.as(MoneyFollowUpResolverCommands.XOA_KHOAN.formatted(firstHalf.id()));
            if (words.isEmpty() && current != null && live) return PhraseStep.as(MoneyFollowUpResolverCommands.XOA_KHOAN.formatted(current.id()));
            if (MoneyFollowUpResolverPatterns.KHOAN_CAI_MON_TRUOC_2.matcher(g).matches() && latest.size() > 1 && live && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.XOA_BO_HUY_KHOAN_MON), plain).isEmpty())
                return choose(account, latest, MoneyFollowUpResolverMessages.BAN_MUON_XOA_KHOAN_NAO, e -> MoneyFollowUpResolverMessages.XOA_KHOAN.formatted(e.id()));
            String source = raw.contains(",") && words.isEmpty() ? raw.substring(0, raw.lastIndexOf(',')) : null;
            var hit = words.isEmpty() ? source == null ? null : EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", FollowUpText.left(source, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.KHONG_MUA_LAY_KHOAN_MON), plain)))) : EverydayText.byLabel(latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit != null && (live || MoneyFollowUpResolverPatterns.KHOAN_MON_TIEN.matcher(g).matches())) return PhraseStep.as(MoneyFollowUpResolverCommands.XOA_KHOAN.formatted(hit.id()));
        }
        if (!live) return null;
        if (current != null) {
            if (MoneyFollowUpResolverPatterns.CAI_KHOAN_NAY_DO.matcher(g).matches() || MoneyFollowUpResolverPatterns.MINH_NHAN_DUOC_THU.matcher(rf).matches())
                return PhraseStep.say(expenseEntryService.flipEntry(uid, current.id(), true));
            var rename = MoneyFollowUpResolverPatterns.DOI_SUA_GHI_DAT.matcher(rf);
            if (rename.matches() && !MoneyMention.has(rename.group(1))) return PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH.formatted(current.id(), raw.strip().substring(rename.start(1), rename.end(1))));
            var remark = MoneyFollowUpResolverPatterns.THEM_GHI_CHU_LA.matcher(rf);
            if (remark.matches() && !MoneyMention.has(remark.group(1))) return PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH_2.formatted(current.id(), current.label(), raw.strip().substring(remark.start(1), remark.end(1))));
            var tag = MoneyFollowUpResolverPatterns.XEP_CHUYEN_CHO_PHAN.matcher(g);
            if (tag.matches()) {
                String category = spending.exactCategory(tag.group(1));
                if (category != null) return financeFocusService.entryFocus(uid, account) == current.id() ? PhraseStep.as(MoneyFollowUpResolverCommands.KHOAN_NAY_LA.formatted(category)) : PhraseStep.say(expenseEntryService.tagEntry(uid, current.id(), category));
            }
            // "thêm ly nữa": mua thêm đúng món đó
            if (MoneyFollowUpResolverPatterns.THEM_LAN_NUA_HET.matcher(g).matches() && spending.categoryIn(g) == null && !MoneyFollowUpResolverPatterns.MONEY_PATTERN_4.matcher(g).matches() && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.THEM_MOT_1_CAI_LY), plain).isEmpty()
                    && !MoneyFollowUpResolverPatterns.THOI_THEM_LAI_DI.matcher(g).matches())
                return PhraseStep.as((current.income() ? "thu " : "chi ") + current.label() + " " + current.amount() + "đ");
        }
        if (current != null && MoneyFollowUpResolverPatterns.GHI_SAI_NHAM_LON.matcher(g).matches())
            return conversationMemoryService.awaitAmount(account, MoneyFollowUpResolverMessages.KHOAN_DANG_LA_DUNG_BAO.formatted(current.label(), EverydayText.money(current.amount())), current.id());
        if (MoneyFollowUpResolverPatterns.THU_TRU_CHI_CON.matcher(g).matches()) return PhraseStep.as(MoneyFollowUpResolverCommands.CON_BAO_NHIEU_TIEN);
        // Hỏi tổng ngay sau khi ghi
        if (spending.categoryIn(g) == null && !MoneyFollowUpResolverPatterns.TONG_CHI_TAT_CA.matcher(g).matches() && MoneyFollowUpResolverPatterns.BAO_NHIEU_NHIU_BN.matcher(g).matches() && FollowUpText.left(s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.TONG_CONG_BAO_NHIEU_NHIU), plain).isEmpty())
            return PhraseStep.as(MoneyFollowUpResolverCommands.TONG_CHI_HOM_NAY);
        return null;
    }

    private static boolean added(String rest) {
        return MoneyFollowUpResolverPatterns.THEM_CONG_NUA.matcher(rest).matches();
    }

    /** Sửa khoản cũ hay ghi khoản mới: để người dùng chọn. */
    private PhraseStep sameOrNew(long account, EntryView hit, String value) {
        String shown = EverydayText.money(spending.value(value));
        return new PhraseStep(null, choicePromptService.ask(account, MoneyFollowUpResolverMessages.DANG_LA_BAN_MUON_SUA.formatted(hit.label(), EverydayText.money(hit.amount()), shown), null,
                new ChoiceOption(MoneyFollowUpResolverMessages.SUA_THANH.formatted(shown), MoneyFollowUpResolverMessages.SUA_KHOAN.formatted(hit.id(), value)), new ChoiceOption(MoneyFollowUpResolverMessages.GHI_THEM_MOT_KHOAN.formatted(shown), "chi " + hit.label() + " " + value)));
    }

    /** Khoản duy nhất được gọi đủ tên giữa một lời đính chính dài hơn cái tên: “điều chỉnh cà phê thành”, “chỗ mua sách là”. */
    private static EntryView mentioned(List<EntryView> latest, String raw) {
        if (!MoneyFollowUpResolverPatterns.RESTATED.matcher(raw).matches()) return null;
        String said = " " + raw.replaceAll("[^a-z\\d]+", " ").strip() + " ";
        var hits = latest.stream().filter(e -> ChatLanguage.fold(e.label()).length() > 1 && said.contains(" " + MoneyFollowUpResolverPatterns.BUYING.matcher(ChatLanguage.fold(e.label())).replaceFirst("") + " ")).toList();
        return hits.size() == 1 && !said.strip().equals(ChatLanguage.fold(hits.getFirst().label())) ? hits.getFirst() : null;
    }

    private PhraseStep choose(long account, List<EntryView> latest, String question, Function<EntryView, String> text) {
        return new PhraseStep(null, choicePromptService.ask(account, question, null, latest.stream().limit(ConversationLimits.ENTRY_CHOICES)
                .map(e -> new ChoiceOption(e.label() + " · " + EverydayText.money(e.amount()) + " · " + e.day().getDayOfMonth() + "/" + e.day().getMonthValue(), text.apply(e))).toArray(ChoiceOption[]::new)));
    }

    private PhraseStep fix(long uid, long account, EntryView entry, String amount) {
        long n = spending.value(amount);
        if (n <= 0) return null;
        String value = n % 1000 == 0 ? n / 1000 + "k" : n + "đ";
        return PhraseStep.as(financeFocusService.entryFocus(uid, account) == entry.id() ? MoneyFollowUpResolverCommands.SUA_THANH.formatted(value) : MoneyFollowUpResolverCommands.SUA_KHOAN.formatted(entry.id(), value));
    }
}
