package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.expense.service.WalletTurnService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.DebtInTalk;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.dto.PendingEntryChange;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryDialogueService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.ExpenseTurnService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.feedback.constants.FeedbackReason;
import vn.botnhacviec.feedback.service.ConversationFeedbackService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.dto.WalletView;
import vn.botnhacviec.wallet.service.WalletService;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseConversationServiceImpl implements ExpenseConversationService {
    private final ExpenseTurnService turns;
    private final ExpenseEntryDialogueService entryDialogue;

    private final ExpenseConversationRepository repository;
    private final ExpenseBatchService batch;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final DebtLedgerService ledger;
    private final FinancePolicyService policy;
    private final WalletService wallets;
    private final ConversationFeedbackService feedback;
    private final ConversationFocusService pending;

    @Override
    public void forget(Long account) {
        clear(account);
        for (var slot : List.of(FocusSlot.DEBT_CONTEXT, FocusSlot.FINANCE_CONTEXT, FocusSlot.RECEIVABLE_CONTEXT, FocusSlot.DEBT_TALK)) pending.clear(account, slot);
    }

    @Override
    @Transactional
    public Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction) {
        if (!policy.writable(user.getId())) return reply(FinancePolicyConstants.PAUSED);
        var local = time.nowIn(user.zone());
        var rows = voice ? MediaMoney.voice(text,local) : MediaMoney.receipt(text,local.toLocalDate(),direction);
        if (rows.isEmpty()) return Optional.empty();
        return Optional.of(batch.media(user.getId(),account,rows,wallets.primary(user.getId())));
    }

    @Override
    public void clear(Long account) {
        batch.clear(account);
        pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
        memory.clear(account);
    }

    private final ExpenseEntryService expenseEntryService;
    private final ExpenseReportService expenseReportService;
    private final WalletTurnService walletTurns;

    public ExpenseConversationServiceImpl(ExpenseConversationRepository repository, CryptoService crypto, TimeProvider time, ExpenseBatchService batch,
            FinanceContextService memory, DebtLedgerService ledger, ConversationFocusService pending, FinancePolicyService policy,
            ConversationFeedbackService feedback, WalletService wallets, ExpenseEntryService expenseEntryService,
            ExpenseReportService expenseReportService, ExpenseEntryDialogueService entryDialogue, ExpenseTurnService turns, WalletTurnService walletTurns) {
        this.walletTurns = walletTurns;
        this.turns = turns;
        this.entryDialogue = entryDialogue;
        this.expenseEntryService = expenseEntryService;
        this.expenseReportService = expenseReportService;
        this.wallets=wallets;
        this.feedback=feedback;
        this.policy=policy;
        this.pending=pending;
        this.batch = batch;
        this.repository = repository;
        this.memory=memory;
        this.ledger=ledger;
        this.crypto = crypto;
        this.time = time;
    }

    @Override
    @Transactional
    public Optional<String> approveBatch(long uid,long account) {
        return batch.approval(uid,account).map(data->data.startsWith("batch:")?turns.confirm(uid,account,data):data);
    }
    @Override
    public List<EntryView> draft(long uid,long account) { return batch.lines(uid,account); }
    @Override
    public OutgoingMessage editDraft(long uid,long account,int row,long amount) { return batch.change(uid,account,row,amount); }
    @Override
    public OutgoingMessage addToDraft(long uid,long account,String label,long amount) { return batch.add(uid,account,label,amount); }
    @Override
    public boolean deletePending(long account) { return pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class)!=null; }
    @Override
    public List<String> walletNames(long uid) { return wallets.list(uid).stream().filter(w->!w.archived()).map(WalletView::name).toList(); }
    @Override
    public String categoryIn(String folded) {
        return ExpenseCategory.GROUPS.stream().filter(g->(" "+folded+" ").contains(" "+ChatLanguage.fold(g)+" ")).findFirst().orElse(null);
    }
    @Override
    public String exactCategory(String folded) {
        return ExpenseCategory.GROUPS.stream().filter(g->ChatLanguage.fold(g).equals(folded)).findFirst().orElse(null);
    }
    @Override
    public long value(String amount) {
        var m=MONEY.matcher(ChatLanguage.fold(normalizeMoney(amount)));
        try { return m.matches()?parseAmount(m.group(1),m.group(2)):0; }
        catch(IllegalArgumentException|ArithmeticException e) { return 0; }
    }

    @Override
    @Transactional
    public Optional<OutgoingMessage> handle(AppUser user, Long account, String raw, IncomingMessage msg, InterpretedTransactions ai) {
        return Decision.firstOf(new MoneySentence(user, account, raw, msg, ai), null,
                this::beforeTurn, this::backToTopic, this::replyToEntry, this::handleSentence);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class MoneySentence {
        private final AppUser user;
        private final Long account;
        private String raw;
        private final IncomingMessage msg;
        private final InterpretedTransactions ai;
        private long started;
        private String sourceId;
        private long uid;
        private FinanceContext state;

        private MoneySentence(AppUser user, Long account, String raw, IncomingMessage msg, InterpretedTransactions ai) {
            this.user = user;
            this.account = account;
            this.raw = raw;
            this.msg = msg;
            this.ai = ai;
        }
    }

    /** Góp ý, sổ đang khóa, tin đã xử lý rồi. */
    private Decision<Optional<OutgoingMessage>> beforeTurn(MoneySentence turn) {
        turn.started=System.nanoTime();
        if(ExpenseConversationPatterns.HIEUSAI_BOT_CHUA_HIEU.matcher(ChatLanguage.fold(turn.raw)).matches()) {
            clear(turn.account);
            return Decision.of(reply(feedback.describe(turn.user.getId(),time.nowIn(turn.user.zone()).toLocalDate())));
        }
        if(!policy.writable(turn.user.getId())) {
            clear(turn.account);
            String input=ChatLanguage.fold(turn.raw);
            if(ExpenseConversationPatterns.NHAC_GHI_LUU_TIM.matcher(input).matches()) return Decision.of(Optional.empty());
            var read=expenseReportService.ask(turn.user,turn.raw);
            if(read.isPresent() && !MoneyIntent.money(input)) return Decision.of(reply(read.get()));
            if(read.isPresent() || MoneyIntent.money(input) || ExpenseConversationPatterns.NO_TRA_CHI_THU.matcher(input).matches())
                return Decision.of(reply(FinancePolicyConstants.PAUSED));
            return Decision.of(Optional.empty());
        }
        turn.sourceId=turn.msg.messageId();
        turn.uid=turn.user.getId();
        repository.lockAppUserById(turn.uid);
        var replay=memory.replay(turn.uid,turn.account,turn.sourceId);
        if(replay!=null) {
            policy.measure("replay",turn.started);
            return Decision.of(Optional.of(replay));
        }
        return Decision.next();
    }

    /** Bỏ khoản chưa rõ nguồn; "quay lại chuyện thu chi". */
    private Decision<Optional<OutgoingMessage>> backToTopic(MoneySentence turn) {
        turn.state=memory.load(turn.uid,turn.account);
        String topic=ExpenseConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(turn.raw)).replaceFirst("").strip();
        if(turn.state.pending!=null && turn.state.pending.action().equals(ExpenseCodes.NO_SOURCE) && ExpenseConversationPatterns.XAC_NHAN_6.matcher(topic).matches()) {
            var draft=turn.state.pending;
            turn.state.pending=null;
            if(memory.now()>=draft.expires() || !turn.raw.strip().endsWith(" "+draft.amount())) {
                memory.clear(turn.account);
                return Decision.of(reply(ExpenseConversationMessages.MA_KHONG_KHOP_HOAC_DA));
            }
            turn.raw=draft.text();
        } else if(turn.msg.channel()==Channel.ZALO && (turn.sourceId==null || turn.sourceId.isBlank()) &&
                MoneyIntent.money(ChatLanguage.fold(normalizeMoney(turn.raw))) && !turn.raw.contains("?") && !ChatLanguage.password(turn.raw) &&
                !ExpenseConversationPatterns.NHAC_GHI_CHU_LUU.matcher(topic).matches()) {
            long code=ThreadLocalRandom.current().nextLong(100000,1000000);
            turn.state.ask(ExpenseCodes.NO_SOURCE,0,0,code,turn.raw,memory.now());
            memory.save(turn.uid,turn.account,turn.state);
            return Decision.of(reply(ExpenseConversationMessages.TIN_ZALO_THIEU_MA_GIAO.formatted(code)));
        }
        if(ExpenseConversationPatterns.QUAY_LAI_TIEP_TUC.matcher(topic).matches()) {
            return reopenTopic(turn, topic);
        }
        return Decision.next();
    }

    /** Mở lại đúng chuyện trước đó. */
    private Decision<Optional<OutgoingMessage>> reopenTopic(MoneySentence turn, String topic) {
        boolean finance=ExpenseConversationPatterns.THU_CHI_BAO_CAO.matcher(topic).matches();
        var previous=pending.get(turn.account,finance?FocusSlot.FINANCE_CONTEXT:topic.endsWith(ExpenseWords.PHAI_THU)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,FinanceContext.class);
        clear(turn.account);
        if(previous==null) return Decision.of(reply(ExpenseConversationMessages.CHU_DE_DA_HET_HAN));
        previous.pending=null;
        if(!finance) {
            var debt=ledger.all(turn.uid).stream().filter(d->d.id()==previous.debt).findFirst();
            if(debt.isEmpty() || (topic.endsWith(ExpenseWords.PHAI_THU) && !debt.get().receivable()))
                return Decision.of(reply(ExpenseConversationMessages.CHUA_XAC_DINH_DUOC_NGUOI));
            memory.save(turn.uid,turn.account,previous);
            var d=debt.get();
            return Decision.of(reply((d.receivable()?ExpenseConversationMessages.CON_NO_BAN.formatted(d.name()):ExpenseConversationMessages.BAN_CON_NO.formatted(d.name()))+" "+money(d.amount())+"."));
        }
        if(previous.entry!=0) {
            var labels=repository.findLabelEncOfSpendingEntryByUserIdAndIdAndRevision(turn.uid, previous.entry, previous.revision);
            if(labels.isEmpty()) return Decision.of(reply(ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI));
            memory.save(turn.uid,turn.account,previous);
            return Decision.of(reply(ExpenseConversationMessages.DANG_XEM_KHOAN_BAN_CO.formatted(previous.entry, crypto.decryptText(labels.getFirst()))));
        }
        if(previous.report==null) return Decision.of(reply(ExpenseConversationMessages.KHONG_CON_BAO_CAO_DE));
        var report=previous.report;
        String filter=(report.trip()==null?"tat ca":"chuyen #"+report.trip())+" "+report.category()+" "+report.period();
        String query=switch(report.scope()) {case ExpenseCodes.BOTH->"thu chi ";case ExpenseCodes.INCOME->"tong thu ";default->"tong chi ";};
        var answer=entryDialogue.respond(turn.user,turn.account,(query+filter).strip(),previous);
        memory.save(turn.uid,turn.account,previous);
        return Decision.of(answer.map(OutgoingMessage::of));
    }

    /** Trả lời thẳng vào tin của một khoản. */
    private Decision<Optional<OutgoingMessage>> replyToEntry(MoneySentence turn) {
        if(turn.msg.replyTo()!=null && ExpenseConversationPatterns.THOI_SUA_DOI_THANH.matcher(ChatLanguage.fold(turn.raw)).matches()) {
            var ref=memory.target(turn.uid,turn.account,turn.msg.replyTo());
            if(ref==null) return Decision.of(reply(ExpenseConversationMessages.KHONG_TIM_THAY_GIAO_DICH));
            turn.state.entry(ref.id(),ref.revision());
            turn.state.pending=null;
            if(Character.isDigit(turn.raw.charAt(0))) turn.raw=ExpenseConversationMessages.SUA_THANH.formatted(turn.raw);
        }
        return Decision.next();
    }

    /** Đổi tên khoản, hoặc đọc câu thu chi. */
    private Decision<Optional<OutgoingMessage>> handleSentence(MoneySentence turn) {
        var title=ExpenseCommandParser.titleEdit(turn.raw);
        Optional<OutgoingMessage> result;
        if(title.isPresent()) {
            turn.state.pending=null;
            pending.clear(turn.account, FocusSlot.EXPENSE_CONFIRMATION);
            result=reply(expenseEntryService.renameEntry(turn.uid,title.get(),turn.state));
        } else result=walletTurns.withWallet(turn.user,turn.account,turn.raw,turn.state,turn.ai);
        if(!ChatLanguage.fold(turn.raw).startsWith(ExpenseWords.SUA_DONG_) && result.isPresent() &&
                result.get().buttons().stream().flatMap(List::stream).noneMatch(b->b.data().startsWith("batch:"))) batch.clear(turn.account);
        if(result.isEmpty()) memory.clear(turn.account);
        else {
            policy.measure(turn.state.pending!=null?"pending":"handled",turn.started);
            if(turn.state.pending!=null) {
                FeedbackReason problem=switch(turn.state.pending.action()) {
                    case ExpenseCodes.UNIT->FeedbackReason.UNIT;
                    case ExpenseCodes.DIRECTION->FeedbackReason.DIRECTION;
                    case ExpenseCodes.WHO->FeedbackReason.WHO;
                    case ExpenseCodes.REPEAT->FeedbackReason.DUPLICATE;
                    default->null;
                };
                if(problem!=null) feedback.record(turn.uid,time.nowIn(turn.user.zone()).toLocalDate(),problem);
            }
            memory.save(turn.uid,turn.account,turn.state);
            if(turn.state.debt!=0) pending.put(turn.account,FocusSlot.DEBT_TALK,new DebtInTalk(turn.state.debt,ledger.side(turn.uid,true).stream().anyMatch(d->d.id()==turn.state.debt)),memory.now()+TalkTimeouts.RECENT_ITEM_SECONDS);
            else if(ExpenseConversationPatterns.DEBT_BOOK.matcher(result.get().text()).lookingAt() && ledger.all(turn.uid).stream().filter(d->d.amount()>0).count()>1) pending.clear(turn.account,FocusSlot.DEBT_TALK);
            if(turn.state.pending==null && (turn.state.debt!=0 || turn.state.report!=null || turn.state.entry!=0))
                pending.put(turn.account,turn.state.debt==0?FocusSlot.FINANCE_CONTEXT:
                        ledger.side(turn.uid,true).stream().anyMatch(d->d.id()==turn.state.debt)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,turn.state,memory.now()+TalkTimeouts.CONTEXT_SECONDS);
            memory.record(turn.uid,turn.account,turn.sourceId,result.get(),turn.msg.nativeId(),turn.state);
        }
        return Decision.of(result);
    }

    @Override
    public void delivered(long account,String source) { memory.delivered(account,source); }

    @Override
    @Transactional
    public String confirm(Long uid, Long account, String data) {
        return turns.confirm(uid, account, data);
    }

    static Optional<OutgoingMessage> reply(String message) {
        return Optional.of(OutgoingMessage.of(message));
    }
}
