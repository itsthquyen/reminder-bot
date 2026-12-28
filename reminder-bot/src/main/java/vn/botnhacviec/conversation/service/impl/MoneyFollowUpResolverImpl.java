package vn.botnhacviec.conversation.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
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
import vn.botnhacviec.focus.dto.RecentItem;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.TimeWords;

import java.util.regex.Matcher;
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
        return Decision.firstOf(new MoneyTurn(uid, account, recent, s, g, raw, today, talking), null,
                this::recentEntries, this::withAmount, this::bareNumber, this::anotherDay, this::remove, this::changeCurrent, this::askWhat);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class MoneyTurn {
        private final long uid;
        private final long account;
        private final RecentItem recent;
        private final String s;
        private final String g;
        private final String raw;
        private final LocalDate today;
        private final boolean talking;
        private boolean live;
        private boolean plain;
        private List<EntryView> latest;
        private EntryView current;
        private List<EntryView> batch;
        private String spoken;
        private String m;
        private String rf;
        private boolean fixing;
        private Matcher amount;
        private String value;
        private String rest;
        private String restF;
        private List<String> words;
        private boolean restated;
        private EntryView hit;

        private MoneyTurn(long uid, long account, RecentItem recent, String s, String g, String raw, LocalDate today, boolean talking) {
            this.uid = uid;
            this.account = account;
            this.recent = recent;
            this.s = s;
            this.g = g;
            this.raw = raw;
            this.today = today;
            this.talking = talking;
        }
    }

    /** Có khoản nào vừa ghi để nói tiếp không. */
    private Decision<PhraseStep> recentEntries(MoneyTurn turn) {
        if (financeFocusService.awaiting(turn.uid, turn.account) || MoneyFollowUpResolverPatterns.NHAC_NEU_GIA_SU.matcher(turn.g).matches() || MoneyFollowUpResolverPatterns.VAY_MUON.matcher(TextNormalizer.lower(turn.s)).matches() && !MoneyFollowUpResolverPatterns.VAY_LA_BAO_NHIEU.matcher(turn.g).matches()) return Decision.of(null);
        // Giá người khác mua không phải lời sửa khoản của mình
        if (ContextTalkConstants.SOMEONE_ELSE.matcher(ChatLanguage.fold(turn.raw)).matches()) return Decision.of(null);
        turn.live = RecentKind.EXPENSE.equals(turn.recent.last());
        turn.plain = FollowUpText.plain(turn.s);
        turn.latest = expenseEntryService.latest(turn.uid, ConversationLimits.RECENT_ENTRIES);
        if (turn.latest.isEmpty() || !turn.live && !RecentKind.REMINDER.equals(turn.recent.last()) && !RecentKind.FIRED_REMINDER.equals(turn.recent.last()) && !rfNamed(turn.raw)) return Decision.of(null);
        turn.current = turn.recent.entry() == null ? null : turn.latest.stream().filter(e -> e.id() == turn.recent.entry()).findFirst().orElse(null);
        turn.batch = conversationMemoryService.batch(turn.account, turn.latest);
        turn.spoken = FollowUpText.spokenMoney(turn.s);
        turn.m = ChatLanguage.fold(turn.spoken);
        turn.rf = ChatLanguage.fold(turn.raw);
        turn.fixing = FollowUpText.marked(turn.raw) || MoneyFollowUpResolverPatterns.QUEN_SUA_CAP_NHAT.matcher(turn.rf).matches();
        return Decision.next();
    }

    /** Câu có số tiền rõ ràng: "45k mới đúng". */
    private Decision<PhraseStep> withAmount(MoneyTurn turn) {
        turn.amount = MoneyFollowUpResolverPatterns.DRAFT_PATTERN.matcher(turn.m);
        if (turn.amount.find()) {
            return amountSaid(turn);
        }
        // Số trơn: "60 mới đúng", "rau 20 chứ"
        return Decision.next();
    }

    /** Số tiền trong câu là để sửa khoản cũ hay ghi khoản mới. */
    private Decision<PhraseStep> amountSaid(MoneyTurn turn) {
        return Decision.tryEach(turn, this::fromOldToNew, this::lessOrRenamed, this::sameEntry, this::findNamed, this::namedEntry);
    }

    /** "khoản 50k sửa thành 55k", "50k" trơn. */
    private Decision<PhraseStep> fromOldToNew(MoneyTurn turn) {
        turn.value = EverydayText.compact(turn.spoken.substring(turn.amount.start(1), turn.amount.end(1)));
        turn.rest = turn.spoken.substring(0, turn.amount.start(1)) + " " + turn.spoken.substring(turn.amount.end(1));
        turn.restF = ChatLanguage.fold(turn.rest);
        if (turn.amount.find()) {
            // "khoản 50k sửa thành 55k"
            var from = MoneyFollowUpResolverPatterns.KHOAN_CAI_MON_SUA.matcher(turn.m);
            if (!from.matches()) return Decision.of(null);
            long old = spending.value(from.group(1));
            long now = spending.value(from.group(2));
            var hits = turn.latest.stream().filter(e -> e.amount() == old).toList();
            return Decision.of(hits.size() == 1 && now > 0 ? fix(turn.uid, turn.account, hits.getFirst(), from.group(2)) : null);
        }
        turn.words = FollowUpText.left(turn.rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, MoneyFollowUpResolverMessages.KHOAN_TIEN_SO_HET_GO), turn.plain);
        // "50k" trơn có thể là khoản mới, nên không tự sửa khoản cũ
        if (turn.words.isEmpty() && EverydayText.bareAmount(turn.raw)) return Decision.of(null);
        return Decision.next();
    }

    /** "giảm 10k", "50k là ăn sáng", "khoản trước là 45k". */
    private Decision<PhraseStep> lessOrRenamed(MoneyTurn turn) {
        if (turn.live && turn.current != null && MoneyFollowUpResolverPatterns.GIAM_BOT_TRU.matcher(turn.restF).matches() && !MoneyFollowUpResolverPatterns.CON_XUONG_THANH_LA.matcher(turn.restF).matches()
                && FollowUpText.left(turn.rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.GIAM_BOT_TRU_DUOC_DI), turn.plain).isEmpty()) {
            long less = turn.current.amount() - spending.value(turn.value);
            return Decision.of(less > 0 ? fix(turn.uid, turn.account, turn.current, less + "đ") : null);
        }
        // "50k là ăn sáng": gọi lại tên của khoản vừa ghi
        var called = MoneyFollowUpResolverPatterns.DO_NAY_KIA_LA.matcher(turn.m);
        if (turn.live && turn.current != null && called.matches() && spending.value(turn.value) == turn.current.amount() && ClauseSplitterPatterns.SPENT.matcher(called.group(2)).matches()) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH.formatted(turn.current.id(), turn.spoken.substring(called.start(2)))));
        // "khoản trước là 45k", "khoản đầu là 45k": hỏi đúng khoản nào
        if (!MoneyFollowUpResolverPatterns.SUA_DOI_CHINH_CAP.matcher(turn.rf).matches() && MoneyFollowUpResolverPatterns.KHOAN_CAI_MON_TRUOC.matcher(turn.restF).matches() && turn.latest.size() > 1 && FollowUpText.left(turn.rest, FollowUpText.Words.of(FollowUpTextPatterns.BASE, FollowUpTextPatterns.CHANGE, MoneyFollowUpResolverMessages.KHOAN_MON_TIEN_TRUOC_DAU), turn.plain).isEmpty())
            return Decision.of(choose(turn.account, turn.latest, MoneyFollowUpResolverMessages.BAN_MUON_SUA_KHOAN_NAO.formatted(EverydayText.money(spending.value(turn.value))), e -> MoneyFollowUpResolverMessages.SUA_KHOAN.formatted(e.id(), turn.value)));
        return Decision.next();
    }

    /** Câu chỉ có số tiền: sửa hoặc cộng vào khoản vừa ghi. */
    private Decision<PhraseStep> sameEntry(MoneyTurn turn) {
        if (turn.words.isEmpty() && turn.current != null && (turn.live || turn.fixing || MoneyFollowUpResolverPatterns.KHOAN_MON.matcher(turn.restF).matches())) {
            if (MoneyFollowUpResolverPatterns.THEM_CONG.matcher(turn.restF).matches()) return Decision.of(fix(turn.uid, turn.account, turn.current, turn.current.amount() + spending.value(turn.value) + "đ"));
            return Decision.of(fix(turn.uid, turn.account, turn.current, turn.value));
        }
        // "thêm 20k tiền nước vào khoản đó": cộng vào chính khoản này
        if (turn.live && turn.current != null && MoneyFollowUpResolverPatterns.THEM_CONG_VAO_CHO.matcher(turn.restF).matches()) return Decision.of(fix(turn.uid, turn.account, turn.current, turn.current.amount() + spending.value(turn.value) + "đ"));
        // “cà phê có 25k cơ”: có, chỉ là lời đính chính chứ không thuộc tên khoản
        return Decision.next();
    }

    /** Tìm khoản có tên được nhắc trong câu. */
    private Decision<PhraseStep> findNamed(MoneyTurn turn) {
        int before = turn.words.size();
        if (turn.words.size() > 1) turn.words = FollowUpText.left(String.join(" ", turn.words), ONLY, false);
        turn.restated = turn.words.size() < before;
        var mentioned = mentioned(turn.latest, turn.rf);
        if (turn.live && !added(turn.restF) && mentioned != null) return Decision.of(MoneyFollowUpResolverPatterns.THAT_ENTRY.matcher(turn.g).matches() ? fix(turn.uid, turn.account, mentioned, turn.value) : sameOrNew(turn.account, mentioned, turn.value));
        if (turn.words.isEmpty() || turn.words.size() > ConversationLimits.MAX_ENTRY_WORDS) return Decision.of(null);
        turn.hit = EverydayText.byLabel(turn.latest, TextNormalizer.fold(String.join(" ", turn.words)));
        if (turn.hit == null) {
            // "bữa trưa" cũng là "ăn trưa"
            String meal = MoneyFollowUpResolverPatterns.BUA.matcher(TextNormalizer.fold(String.join(" ", turn.words))).replaceFirst("");
            turn.hit = EverydayText.byLabel(turn.latest, meal);
        }
        return Decision.next();
    }

    /** Đã biết khoản nào: sửa, hỏi lại, hoặc ghi thêm khoản mới. */
    private Decision<PhraseStep> namedEntry(MoneyTurn turn) {
        if (turn.hit != null && MoneyFollowUpResolverPatterns.SUA.matcher(turn.rf).matches() && !MoneyFollowUpResolverPatterns.THANH_LAI_KHOAN_CAI.matcher(turn.rf).matches()) return Decision.of(null);
        boolean added = added(turn.restF);
        if (turn.hit != null && !added) {
            if (turn.fixing || turn.live && turn.restated || MoneyFollowUpResolverPatterns.LA_KHOAN_CAI_MON.matcher(turn.restF).matches()) return Decision.of(fix(turn.uid, turn.account, turn.hit, turn.value));
            // "ăn trưa 45k thôi" sau khi đã có khoản ăn trưa: sửa hay là khoản khác, để người dùng chọn
            boolean same = ChatLanguage.fold(turn.hit.label()).equals(TextNormalizer.fold(String.join(" ", turn.words))) && MoneyFollowUpResolverPatterns.THOI.matcher(turn.rf).matches();
            if (turn.batch.contains(turn.hit) || same) return Decision.of(sameOrNew(turn.account, turn.hit, turn.value));
            return Decision.of(null);
        }
        var near = turn.current != null ? turn.current : turn.batch.isEmpty() ? null : turn.batch.getFirst();
        if (turn.hit == null && turn.live && near != null && !near.income() && near.day().equals(turn.today) && (added || MoneyFollowUpResolverPatterns.QUEN_CON_CA_VA.matcher(turn.rf).matches()) && !MoneyFollowUpResolverPatterns.HO_NGUOI_TA_BAN.matcher(turn.restF).matches())
            return Decision.of(PhraseStep.as("chi " + String.join(" ", turn.words) + " " + turn.value));
        return Decision.of(null);
    }

    /** Số trơn: "60 mới đúng", "rau 20 chứ". */
    private Decision<PhraseStep> bareNumber(MoneyTurn turn) {
        var bare = MoneyFollowUpResolverPatterns.MONEY_PATTERN.matcher(turn.g);
        if (bare.matches() && turn.fixing && turn.live && FollowUpText.timed(TimeWords.normalize(turn.s, turn.today)) == null) {
            var words = FollowUpText.left(bare.group(1) + " " + bare.group(3), FollowUpText.MONEY_FILL, true);
            var hit = words.isEmpty() ? turn.current : EverydayText.byLabel(turn.latest, String.join(" ", words));
            if (hit != null && hit.amount() % 1000 == 0 && hit.amount() < 1_000_000) return Decision.of(fix(turn.uid, turn.account, hit, bare.group(2) + "k"));
        }
        if (!turn.live && !turn.fixing) return Decision.of(null);
        // Ngày khác
        return Decision.next();
    }

    /** Ngày khác: "khoản đó hôm qua". */
    private Decision<PhraseStep> anotherDay(MoneyTurn turn) {
        var past = MoneyFollowUpResolverPatterns.HOM_QUA_HQUA_WA.matcher(turn.g);
        if (turn.live && !(turn.talking && MoneyFollowUpResolverPatterns.CON_THE_VAY_VA.matcher(turn.rf).matches()) && !MoneyFollowUpResolverPatterns.CON_THE_VAY_THI.matcher(turn.rf).matches() && past.find() && !past.find(past.end())) {
            past.find(0);
            String rest = turn.s.substring(0, past.start()) + " " + turn.s.substring(past.end());
            boolean all = MoneyFollowUpResolverPatterns.CA_HAI_2_BA.matcher(ChatLanguage.fold(rest)).matches();
            if (FollowUpText.left(MoneyFollowUpResolverPatterns.CA_HAI_BA_BON.matcher(rest).replaceAll(" "), DAY_FILL, turn.plain).isEmpty()) {
                String word = MoneyFollowUpResolverPatterns.NGAY.matcher(MoneyFollowUpResolverPatterns.HQUA_HOM_WA_QUA.matcher(past.group()).replaceFirst("hom qua")).replaceFirst("");
                var date = EverydayText.pastDay(MoneyFollowUpResolverPatterns.MONEY_PATTERN_2.matcher(word).matches() ? word + "/" + turn.today.getMonthValue() : word, turn.today);
                if (date == null) return Decision.of(PhraseStep.say(MoneyFollowUpResolverMessages.NGAY_CHI_KHONG_HOP_LE));
                String shown = date.equals(turn.today.minusDays(1)) ? MoneyFollowUpResolverMessages.HOM_QUA : date.getDayOfMonth() + "/" + date.getMonthValue();
                var together = turn.batch.size() > 1 ? turn.batch : all ? turn.latest.stream().limit(2).toList() : List.<EntryView>of();
                if (all && together.size() > 1) {
                    together.forEach(e -> expenseEntryService.moveEntry(turn.uid, e.id(), date));
                    return Decision.of(PhraseStep.say(MoneyFollowUpResolverMessages.DA_CHUYEN_KHOAN_SANG_NGAY.formatted(together.size(), EverydayText.DAY.format(date), EverydayText.labels(together.stream().sorted(Comparator.comparingLong(EntryView::id)).toList()))));
                }
                if (turn.current == null || turn.batch.size() > 1 && turn.batch.contains(turn.current)) return Decision.of(null);
                return Decision.of(financeFocusService.entryFocus(turn.uid, turn.account) == turn.current.id() ? PhraseStep.as(MoneyFollowUpResolverCommands.KHOAN_NAY_LA.formatted(shown)) : PhraseStep.say(expenseEntryService.moveEntry(turn.uid, turn.current.id(), date)));
            }
        }
        // Xóa
        return Decision.next();
    }

    /** "xóa khoản đó", "bỏ ly cà phê". */
    private Decision<PhraseStep> remove(MoneyTurn turn) {
        if (MoneyFollowUpResolverPatterns.XOA_BO_HUY_GO.matcher(turn.g).matches() && !MoneyFollowUpResolverPatterns.MONEY_PATTERN_3.matcher(turn.g).matches()) {
            var words = FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.XOA_BO_HUY_GO_KHONG), turn.plain);
            var firstHalf = words.isEmpty() && turn.raw.contains(",") ? EverydayText.byLabel(turn.latest, MoneyFollowUpResolverPatterns.NOT_BOUGHT.matcher(ChatLanguage.fold(turn.raw.substring(0, turn.raw.lastIndexOf(',')))).replaceFirst("")) : null;
            if (firstHalf != null && turn.live) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.XOA_KHOAN.formatted(firstHalf.id())));
            if (words.isEmpty() && turn.current != null && turn.live) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.XOA_KHOAN.formatted(turn.current.id())));
            if (MoneyFollowUpResolverPatterns.KHOAN_CAI_MON_TRUOC_2.matcher(turn.g).matches() && turn.latest.size() > 1 && turn.live && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.XOA_BO_HUY_KHOAN_MON), turn.plain).isEmpty())
                return Decision.of(choose(turn.account, turn.latest, MoneyFollowUpResolverMessages.BAN_MUON_XOA_KHOAN_NAO, e -> MoneyFollowUpResolverMessages.XOA_KHOAN.formatted(e.id())));
            String source = turn.raw.contains(",") && words.isEmpty() ? turn.raw.substring(0, turn.raw.lastIndexOf(',')) : null;
            var hit = words.isEmpty() ? source == null ? null : EverydayText.byLabel(turn.latest, TextNormalizer.fold(String.join(" ", FollowUpText.left(source, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.KHONG_MUA_LAY_KHOAN_MON), turn.plain)))) : EverydayText.byLabel(turn.latest, TextNormalizer.fold(String.join(" ", words)));
            if (hit != null && (turn.live || MoneyFollowUpResolverPatterns.KHOAN_MON_TIEN.matcher(turn.g).matches())) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.XOA_KHOAN.formatted(hit.id())));
        }
        return Decision.next();
    }

    /** Đổi tên, ghi chú, danh mục của khoản vừa ghi. */
    private Decision<PhraseStep> changeCurrent(MoneyTurn turn) {
        if (!turn.live) return Decision.of(null);
        if (turn.current != null) {
            if (MoneyFollowUpResolverPatterns.CAI_KHOAN_NAY_DO.matcher(turn.g).matches() || MoneyFollowUpResolverPatterns.MINH_NHAN_DUOC_THU.matcher(turn.rf).matches())
                return Decision.of(PhraseStep.say(expenseEntryService.flipEntry(turn.uid, turn.current.id(), true)));
            var rename = MoneyFollowUpResolverPatterns.DOI_SUA_GHI_DAT.matcher(turn.rf);
            if (rename.matches() && !MoneyMention.has(rename.group(1))) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH.formatted(turn.current.id(), turn.raw.strip().substring(rename.start(1), rename.end(1)))));
            var remark = MoneyFollowUpResolverPatterns.THEM_GHI_CHU_LA.matcher(turn.rf);
            if (remark.matches() && !MoneyMention.has(remark.group(1))) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.SUA_KHOAN_THANH_2.formatted(turn.current.id(), turn.current.label(), turn.raw.strip().substring(remark.start(1), remark.end(1)))));
            var tag = MoneyFollowUpResolverPatterns.XEP_CHUYEN_CHO_PHAN.matcher(turn.g);
            if (tag.matches()) {
                String category = spending.exactCategory(tag.group(1));
                if (category != null) return Decision.of(financeFocusService.entryFocus(turn.uid, turn.account) == turn.current.id() ? PhraseStep.as(MoneyFollowUpResolverCommands.KHOAN_NAY_LA.formatted(category)) : PhraseStep.say(expenseEntryService.tagEntry(turn.uid, turn.current.id(), category)));
            }
            // "thêm ly nữa": mua thêm đúng món đó
            if (MoneyFollowUpResolverPatterns.THEM_LAN_NUA_HET.matcher(turn.g).matches() && spending.categoryIn(turn.g) == null && !MoneyFollowUpResolverPatterns.MONEY_PATTERN_4.matcher(turn.g).matches() && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.THEM_MOT_1_CAI_LY), turn.plain).isEmpty()
                    && !MoneyFollowUpResolverPatterns.THOI_THEM_LAI_DI.matcher(turn.g).matches())
                return Decision.of(PhraseStep.as((turn.current.income() ? "thu " : "chi ") + turn.current.label() + " " + turn.current.amount() + "đ"));
        }
        return Decision.next();
    }

    /** "ghi sai rồi", hoặc hỏi tổng ngay sau khi ghi. */
    private Decision<PhraseStep> askWhat(MoneyTurn turn) {
        if (turn.current != null && MoneyFollowUpResolverPatterns.GHI_SAI_NHAM_LON.matcher(turn.g).matches())
            return Decision.of(conversationMemoryService.awaitAmount(turn.account, MoneyFollowUpResolverMessages.KHOAN_DANG_LA_DUNG_BAO.formatted(turn.current.label(), EverydayText.money(turn.current.amount())), turn.current.id()));
        if (MoneyFollowUpResolverPatterns.THU_TRU_CHI_CON.matcher(turn.g).matches()) return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.CON_BAO_NHIEU_TIEN));
        // Hỏi tổng ngay sau khi ghi
        if (spending.categoryIn(turn.g) == null && !MoneyFollowUpResolverPatterns.TONG_CHI_TAT_CA.matcher(turn.g).matches() && MoneyFollowUpResolverPatterns.BAO_NHIEU_NHIU_BN.matcher(turn.g).matches() && FollowUpText.left(turn.s, FollowUpText.Words.of(FollowUpTextPatterns.BASE, MoneyFollowUpResolverMessages.TONG_CONG_BAO_NHIEU_NHIU), turn.plain).isEmpty())
            return Decision.of(PhraseStep.as(MoneyFollowUpResolverCommands.TONG_CHI_HOM_NAY));
        return Decision.of(null);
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
