package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.FeedbackReason;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.FinancePolicyConstants;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.dto.DebtInTalk;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.FinanceContext;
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
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.dto.WalletView;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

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
    private final MoneyPlanService plans;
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

    public ExpenseConversationServiceImpl(ExpenseConversationRepository repository, CryptoService crypto, TimeProvider time, ExpenseBatchService batch,
            FinanceContextService memory, DebtLedgerService ledger, ConversationFocusService pending, FinancePolicyService policy,
            ConversationFeedbackService feedback, WalletService wallets, MoneyPlanService plans, ExpenseEntryService expenseEntryService,
            ExpenseReportService expenseReportService, ExpenseEntryDialogueService entryDialogue, ExpenseTurnService turns) {
        this.turns = turns;
        this.entryDialogue = entryDialogue;
        this.expenseEntryService = expenseEntryService;
        this.expenseReportService = expenseReportService;
        this.wallets=wallets;
        this.plans=plans;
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
        long started=System.nanoTime();
        if(ExpenseConversationPatterns.HIEUSAI_BOT_CHUA_HIEU.matcher(ChatLanguage.fold(raw)).matches()) {
            clear(account);
            return reply(feedback.describe(user.getId(),time.nowIn(user.zone()).toLocalDate()));
        }
        if(!policy.writable(user.getId())) {
            clear(account);
            String input=ChatLanguage.fold(raw);
            if(ExpenseConversationPatterns.NHAC_GHI_LUU_TIM.matcher(input).matches()) return Optional.empty();
            var read=expenseReportService.ask(user,raw);
            if(read.isPresent() && !MoneyIntent.money(input)) return reply(read.get());
            if(read.isPresent() || MoneyIntent.money(input) || ExpenseConversationPatterns.NO_TRA_CHI_THU.matcher(input).matches())
                return reply(FinancePolicyConstants.PAUSED);
            return Optional.empty();
        }
        String sourceId=msg.messageId();
        long uid=user.getId();
        repository.lockAppUserById(uid);
        var replay=memory.replay(uid,account,sourceId);
        if(replay!=null) {
            policy.measure("replay",started);
            return Optional.of(replay);
        }
        var state=memory.load(uid,account);
        String topic=ExpenseConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(raw)).replaceFirst("").strip();
        if(state.pending!=null && state.pending.action().equals(ExpenseCodes.NO_SOURCE) && ExpenseConversationPatterns.XAC_NHAN_6.matcher(topic).matches()) {
            var draft=state.pending;
            state.pending=null;
            if(memory.now()>=draft.expires() || !raw.strip().endsWith(" "+draft.amount())) {
                memory.clear(account);
                return reply(ExpenseConversationMessages.MA_KHONG_KHOP_HOAC_DA);
            }
            raw=draft.text();
        } else if(msg.channel()==Channel.ZALO && (sourceId==null || sourceId.isBlank()) &&
                MoneyIntent.money(ChatLanguage.fold(normalizeMoney(raw))) && !raw.contains("?") && !ChatLanguage.password(raw) &&
                !ExpenseConversationPatterns.NHAC_GHI_CHU_LUU.matcher(topic).matches()) {
            long code=ThreadLocalRandom.current().nextLong(100000,1000000);
            state.ask(ExpenseCodes.NO_SOURCE,0,0,code,raw,memory.now());
            memory.save(uid,account,state);
            return reply(ExpenseConversationMessages.TIN_ZALO_THIEU_MA_GIAO.formatted(code));
        }
        if(ExpenseConversationPatterns.QUAY_LAI_TIEP_TUC.matcher(topic).matches()) {
            boolean finance=ExpenseConversationPatterns.THU_CHI_BAO_CAO.matcher(topic).matches();
            var previous=pending.get(account,finance?FocusSlot.FINANCE_CONTEXT:topic.endsWith(ExpenseWords.PHAI_THU)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,FinanceContext.class);
            clear(account);
            if(previous==null) return reply(ExpenseConversationMessages.CHU_DE_DA_HET_HAN);
            previous.pending=null;
            if(!finance) {
                var debt=ledger.all(uid).stream().filter(d->d.id()==previous.debt).findFirst();
                if(debt.isEmpty() || (topic.endsWith(ExpenseWords.PHAI_THU) && !debt.get().receivable()))
                    return reply(ExpenseConversationMessages.CHUA_XAC_DINH_DUOC_NGUOI);
                memory.save(uid,account,previous);
                var d=debt.get();
                return reply((d.receivable()?ExpenseConversationMessages.CON_NO_BAN.formatted(d.name()):ExpenseConversationMessages.BAN_CON_NO.formatted(d.name()))+" "+money(d.amount())+".");
            }
            if(previous.entry!=0) {
                var labels=repository.findLabelEncOfSpendingEntryByUserIdAndIdAndRevision(uid, previous.entry, previous.revision);
                if(labels.isEmpty()) return reply(ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI);
                memory.save(uid,account,previous);
                return reply(ExpenseConversationMessages.DANG_XEM_KHOAN_BAN_CO.formatted(previous.entry, crypto.decryptText(labels.getFirst())));
            }
            if(previous.report==null) return reply(ExpenseConversationMessages.KHONG_CON_BAO_CAO_DE);
            var report=previous.report;
            String filter=(report.trip()==null?"tat ca":"chuyen #"+report.trip())+" "+report.category()+" "+report.period();
            String query=switch(report.scope()) {case ExpenseCodes.BOTH->"thu chi ";case ExpenseCodes.INCOME->"tong thu ";default->"tong chi ";};
            var answer=entryDialogue.respond(user,account,(query+filter).strip(),previous);
            memory.save(uid,account,previous);
            return answer.map(OutgoingMessage::of);
        }
        if(msg.replyTo()!=null && ExpenseConversationPatterns.THOI_SUA_DOI_THANH.matcher(ChatLanguage.fold(raw)).matches()) {
            var ref=memory.target(uid,account,msg.replyTo());
            if(ref==null) return reply(ExpenseConversationMessages.KHONG_TIM_THAY_GIAO_DICH);
            state.entry(ref.id(),ref.revision());
            state.pending=null;
            if(Character.isDigit(raw.charAt(0))) raw=ExpenseConversationMessages.SUA_THANH.formatted(raw);
        }
        var title=ExpenseCommandParser.titleEdit(raw);
        Optional<OutgoingMessage> result;
        if(title.isPresent()) {
            state.pending=null;
            pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
            result=reply(expenseEntryService.renameEntry(uid,title.get(),state));
        } else result=withWallet(user,account,raw,state,ai);
        if(!ChatLanguage.fold(raw).startsWith(ExpenseWords.SUA_DONG_) && result.isPresent() &&
                result.get().buttons().stream().flatMap(List::stream).noneMatch(b->b.data().startsWith("batch:"))) batch.clear(account);
        if(result.isEmpty()) memory.clear(account);
        else {
            policy.measure(state.pending!=null?"pending":"handled",started);
            if(state.pending!=null) {
                FeedbackReason problem=switch(state.pending.action()) {
                    case ExpenseCodes.UNIT->FeedbackReason.UNIT;
                    case ExpenseCodes.DIRECTION->FeedbackReason.DIRECTION;
                    case ExpenseCodes.WHO->FeedbackReason.WHO;
                    case ExpenseCodes.REPEAT->FeedbackReason.DUPLICATE;
                    default->null;
                };
                if(problem!=null) feedback.record(uid,time.nowIn(user.zone()).toLocalDate(),problem);
            }
            memory.save(uid,account,state);
            if(state.debt!=0) pending.put(account,FocusSlot.DEBT_TALK,new DebtInTalk(state.debt,ledger.side(uid,true).stream().anyMatch(d->d.id()==state.debt)),memory.now()+TalkTimeouts.RECENT_ITEM_SECONDS);
            else if(ExpenseConversationPatterns.DEBT_BOOK.matcher(result.get().text()).lookingAt() && ledger.all(uid).stream().filter(d->d.amount()>0).count()>1) pending.clear(account,FocusSlot.DEBT_TALK);
            if(state.pending==null && (state.debt!=0 || state.report!=null || state.entry!=0))
                pending.put(account,state.debt==0?FocusSlot.FINANCE_CONTEXT:
                        ledger.side(uid,true).stream().anyMatch(d->d.id()==state.debt)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,state,memory.now()+TalkTimeouts.CONTEXT_SECONDS);
            memory.record(uid,account,sourceId,result.get(),msg.nativeId(),state);
        }
        return result;
    }

    @Override
    public void delivered(long account,String source) { memory.delivered(account,source); }

    private Optional<OutgoingMessage> withWallet(AppUser user,long account,String raw,FinanceContext s,
                                                 InterpretedTransactions ai) {
        long uid=user.getId(),now=memory.now();
        LocalDate today=time.nowIn(user.zone()).toLocalDate();
        String text=ExpenseConversationPatterns.WITH_WALLET_PATTERN.matcher(TextNormalizer.nfc(raw.strip())).replaceAll(" ");
        String f=ExpenseConversationPatterns.WITH_WALLET_PATTERN_2.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        // “khoan” trong “sua khoan vua ghi” là danh từ, không phải yêu cầu tạm dừng.
        if(ai==null && !ExpenseConversationPatterns.RECENT_CORRECTION.matcher(f).matches() && NaturalVietnamese.hypothetical(IncomeSource.intentText(text))
                && !ExpenseConversationPatterns.NHAC_DAT_LICH_HEN.matcher(f).matches()) {
            s.pending=null;
            pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
            return reply(ExpenseConversationMessages.CAU_NAY_CHUA_XAC_DINH);
        }
        var draft=s.pending;
        boolean approval=ExpenseConversationPatterns.DONG_XAC_NHAN_OK.matcher(f).matches();
        if(draft!=null && draft.action().equals(ExpenseCodes.PLAN) && approval) { 
            s.pending=null;
            if(now>=draft.expires()) return reply(ExpenseConversationMessages.BAN_XEM_TRUOC_DA_HET);
            var plan=plans.decode(draft.text());
            try {
                String result=plans.commit(uid,plan,today);
                s.debt(0);
                return reply(result);
            } catch(IllegalArgumentException ex) {
                TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return reply(ExpenseConversationMessages.CHUA_GHI.formatted(ex.getMessage()));
            }
        }
        if(draft!=null && draft.action().equals(ExpenseCodes.PEOPLE) && now<draft.expires() && !raw.contains("?")
                && !ExpenseConversationPatterns.HUY_THOI_KHONG_BO.matcher(f).matches() && ExpenseConversationPatterns.WITH_WALLET_PATTERN_1.matcher(text).matches()) {
            String[] names=ExpenseConversationPatterns.VA_VOI.split(text);
            s.pending=null;
            if(names.length!=draft.target()-1) return reply(ExpenseConversationMessages.SO_TEN_CHUA_KHOP_GUI);
            text=ExpenseConversationMessages.TOI_TRA_CHIA_DEU.formatted(draft.amount(), text);
            f=ChatLanguage.fold(text);
        }
        if(ExpenseConversationPatterns.HUY_THOI_KHONG_BO_2.matcher(f).matches() && draft!=null) return turns.route(user,account,raw,s);
        if(ai==null && (ExpenseConversationPatterns.GHI_CHU_LUU_TIM.matcher(f).matches() ||
                ExpenseConversationPatterns.NHAC_DAT_LICH_HEN_2.matcher(f).matches() || ChatLanguage.password(text)))
            return turns.route(user,account,raw,s);
        if(ExpenseConversationPatterns.LICH_SU_CHUYEN_VI.matcher(f).matches()) { 
            s.pending=null;
            return reply(plans.history(uid,f.contains(ExpenseWords.CHUYEN_VI)));
        }
        if (ai == null && MoneyIntent.money(ChatLanguage.fold(normalizeMoney(text)))) {
            String reason = IncomeSource.holdReason(f);
            if (reason != null) {
                s.pending = null;
                batch.clear(account);
                return reply(reason);
            }
        }
        Long defaultId=wallets.primary(uid);
        boolean continued=draft!=null && now<draft.expires() && (approval || ExpenseConversationPatterns.DA_TRA_ROI_THEM.matcher(f).matches()
                || ExpenseConversationPatterns.PEOPLE_UNIT_WHO_PAY.matcher(draft.action()).matches());
        Long selected=continued?s.wallet:defaultId;
        try {
            var decision=plans.parse(uid,text,today,ai,selected);
            if(decision!=null) {
                s.pending=null;
                pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
                if(decision.answer()!=null) return reply(decision.answer());
                s.ask(ExpenseCodes.PLAN,0,0,0,plans.encode(decision.plan()),now);
                return reply(ExpenseConversationMessages.XEM_TRUOC_CHUA_GHI_NHAN.formatted(decision.plan().preview()));
            }
            var choice=wallets.select(uid,text,selected);
            if(choice.wallet()!=null) wallets.require(uid,choice.wallet());
            s.wallet=choice.wallet();
            if(!text.equals(choice.text())) {
                if(ExpenseConversationPatterns.TONG_CHI_THU_THONG.matcher(f).matches()) return reply(ExpenseConversationMessages.DE_KIEM_TRA_SO_DU);
                if(raw.contains("?") || !MoneyIntent.money(ChatLanguage.fold(normalizeMoney(choice.text()))))
                    return reply(ExpenseConversationMessages.HAY_GHI_RO_SO_TIEN);
                text=choice.text();
            }
        } catch(IllegalArgumentException | ArithmeticException ex) {
            s.pending=null;
            return reply(ExpenseConversationMessages.CHUA_GHI_2.formatted((ex instanceof IllegalArgumentException?ex.getMessage():ExpenseConversationMessages.KIEM_TRA_SO_TIEN)));
        }
        return turns.route(user,account,text,s);
    }

    @Override
    @Transactional
    public String confirm(Long uid, Long account, String data) {
        return turns.confirm(uid, account, data);
    }

    private static Optional<OutgoingMessage> reply(String message) {
        return Optional.of(OutgoingMessage.of(message));
    }
}
