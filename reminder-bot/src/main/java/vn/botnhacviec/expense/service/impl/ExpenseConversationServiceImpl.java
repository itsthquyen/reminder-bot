package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.service.ConversationFeedbackService;
import vn.botnhacviec.conversation.service.ConversationFeedbackService.Reason;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseCommandParserPatterns;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.FinancePolicyConstants;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.constants.ReportScope;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.PendingEntryChange;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.NaturalVietnamese;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseConversationServiceImpl implements ExpenseConversationService {





    private final JdbcTemplate db;
    private final ExpenseBatchService batch;
    private final DebtConversationService debts;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final ExpenseEntryEditService actions;
    private final DebtLedgerService ledger;
    private final FinancePolicyService policy;
    private final BudgetService budgets;
    private final WalletService wallets;
    private final MoneyPlanService plans;
    private final ConversationFeedbackService feedback;
    private final ConversationFocusService pending;

    @Override
    public void forget(Long account) {
        clear(account);
        pending.clear(account, FocusSlot.DEBT_CONTEXT);
        pending.clear(account, FocusSlot.FINANCE_CONTEXT);
        pending.clear(account, FocusSlot.RECEIVABLE_CONTEXT);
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

    public ExpenseConversationServiceImpl(DataSource ds, CryptoService crypto, TimeProvider time, ExpenseBatchService batch, FinanceContextService memory, DebtLedgerService ledger, DebtConversationService debts, ExpenseEntryEditService actions,
                           ConversationFocusService pending, FinancePolicyService policy,BudgetService budgets,ConversationFeedbackService feedback,WalletService wallets,MoneyPlanService plans, ExpenseEntryService expenseEntryService, ExpenseReportService expenseReportService) {
        this.expenseEntryService = expenseEntryService;
        this.expenseReportService = expenseReportService;
        this.wallets=wallets;
        this.plans=plans;
        this.feedback=feedback;
        this.budgets=budgets;
        this.policy=policy;
        this.pending=pending;
        this.batch = batch;
        db = new JdbcTemplate(ds);
        this.memory=memory;
        this.ledger=ledger;
        this.actions=actions;
        this.debts = debts;
        this.crypto = crypto;
        this.time = time;
    }


    @Override
    @Transactional
    public Optional<String> approveBatch(long uid,long account) {
        return batch.approval(uid,account).map(data->data.startsWith("batch:")?confirm(uid,account,data):data);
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
    public List<String> walletNames(long uid) { return wallets.list(uid).stream().filter(w->!w.archived()).map(WalletService.Wallet::name).toList(); }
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
    public Optional<OutgoingMessage> handle(AppUser user, Long account, String raw, IncomingMessage msg, TransactionInterpreterService.Result ai) {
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
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        var replay=memory.replay(uid,account,sourceId);
        if(replay!=null) {
            policy.measure("replay",started);
            return Optional.of(replay);
        }
        var state=memory.load(uid,account);
        String topic=ExpenseConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(raw)).replaceFirst("").strip();
        if(state.pending!=null && state.pending.action().equals("NO_SOURCE") && ExpenseConversationPatterns.XAC_NHAN_6.matcher(topic).matches()) {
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
            long code=java.util.concurrent.ThreadLocalRandom.current().nextLong(100000,1000000);
            state.ask("NO_SOURCE",0,0,code,raw,memory.now());
            memory.save(uid,account,state);
            return reply(ExpenseConversationMessages.TIN_ZALO_THIEU_MA_GIAO.formatted(code));
        }
        if(ExpenseConversationPatterns.QUAY_LAI_TIEP_TUC.matcher(topic).matches()) {
            boolean finance=ExpenseConversationPatterns.THU_CHI_BAO_CAO.matcher(topic).matches();
            var previous=pending.get(account,finance?FocusSlot.FINANCE_CONTEXT:topic.endsWith("phai thu")?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,FinanceContextService.State.class);
            clear(account);
            if(previous==null) return reply(ExpenseConversationMessages.CHU_DE_DA_HET_HAN);
            previous.pending=null;
            if(!finance) {
                var debt=ledger.all(uid).stream().filter(d->d.id()==previous.debt).findFirst();
                if(debt.isEmpty() || (topic.endsWith("phai thu") && !debt.get().receivable()))
                    return reply(ExpenseConversationMessages.CHUA_XAC_DINH_DUOC_NGUOI);
                memory.save(uid,account,previous);
                var d=debt.get();
                return reply((d.receivable()?ExpenseConversationMessages.CON_NO_BAN.formatted(d.name()):ExpenseConversationMessages.BAN_CON_NO.formatted(d.name()))+" "+money(d.amount())+".");
            }
            if(previous.entry!=0) {
                var labels=db.queryForList("select label_enc from spending_entry where user_id=? and id=? and revision=?",String.class,uid,previous.entry,previous.revision);
                if(labels.isEmpty()) return reply(ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI);
                memory.save(uid,account,previous);
                return reply(ExpenseConversationMessages.DANG_XEM_KHOAN_BAN_CO.formatted(previous.entry, crypto.decryptText(labels.getFirst())));
            }
            if(previous.report==null) return reply(ExpenseConversationMessages.KHONG_CON_BAO_CAO_DE);
            var report=previous.report;
            String filter=(report.trip()==null?"tat ca":"chuyen #"+report.trip())+" "+report.category()+" "+report.period();
            String query=switch(report.scope()) {case "BOTH"->"thu chi ";case "INCOME"->"tong thu ";default->"tong chi ";};
            var answer=respond(user,account,(query+filter).strip(),previous);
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
        if(!ChatLanguage.fold(raw).startsWith("sua dong ") && result.isPresent() &&
                result.get().buttons().stream().flatMap(List::stream).noneMatch(b->b.data().startsWith("batch:"))) batch.clear(account);
        if(result.isEmpty()) memory.clear(account);
        else {
            policy.measure(state.pending!=null?"pending":"handled",started);
            if(state.pending!=null) {
                Reason problem=switch(state.pending.action()) {
                    case "UNIT"->Reason.UNIT;
                    case "DIRECTION"->Reason.DIRECTION;
                    case "WHO"->Reason.WHO;
                    case "REPEAT"->Reason.DUPLICATE;
                    default->null;
                };
                if(problem!=null) feedback.record(uid,time.nowIn(user.zone()).toLocalDate(),problem);
            }
            memory.save(uid,account,state);
            if(state.pending==null && (state.debt!=0 || state.report!=null || state.entry!=0))
                pending.put(account,state.debt==0?FocusSlot.FINANCE_CONTEXT:
                        ledger.side(uid,true).stream().anyMatch(d->d.id()==state.debt)?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,state,memory.now()+900);
            memory.record(uid,account,sourceId,result.get(),msg.nativeId(),state);
        }
        return result;
    }

    @Override
    public void delivered(long account,String source) { memory.delivered(account,source); }


    private Optional<OutgoingMessage> withWallet(AppUser user,long account,String raw,FinanceContextService.State s,
                                                 TransactionInterpreterService.Result ai) {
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
        if(draft!=null && draft.action().equals("PLAN") && approval) { 
            s.pending=null;
            if(now>=draft.expires()) return reply(ExpenseConversationMessages.BAN_XEM_TRUOC_DA_HET);
            var plan=plans.decode(draft.text());
            try {
                String result=plans.commit(uid,plan,today);
                s.debt(0);
                return reply(result);
            } catch(IllegalArgumentException ex) {
                org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return reply(ExpenseConversationMessages.CHUA_GHI.formatted(ex.getMessage()));
            }
        }
        if(draft!=null && draft.action().equals("PEOPLE") && now<draft.expires() && !raw.contains("?")
                && !ExpenseConversationPatterns.HUY_THOI_KHONG_BO.matcher(f).matches() && ExpenseConversationPatterns.WITH_WALLET_PATTERN_1.matcher(text).matches()) {
            String[] names=ExpenseConversationPatterns.VA_VOI.split(text);
            s.pending=null;
            if(names.length!=draft.target()-1) return reply(ExpenseConversationMessages.SO_TEN_CHUA_KHOP_GUI);
            text=ExpenseConversationMessages.TOI_TRA_CHIA_DEU.formatted(draft.amount(), text);
            f=ChatLanguage.fold(text);
        }
        if(ExpenseConversationPatterns.HUY_THOI_KHONG_BO_2.matcher(f).matches() && draft!=null) return route(user,account,raw,s);
        if(ai==null && (ExpenseConversationPatterns.GHI_CHU_LUU_TIM.matcher(f).matches() ||
                ExpenseConversationPatterns.NHAC_DAT_LICH_HEN_2.matcher(f).matches() || ChatLanguage.password(text)))
            return route(user,account,raw,s);
        if(ExpenseConversationPatterns.LICH_SU_CHUYEN_VI.matcher(f).matches()) { 
            s.pending=null;
            return reply(plans.history(uid,f.contains("chuyen vi")));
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
                s.ask("PLAN",0,0,0,plans.encode(decision.plan()),now);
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
        return route(user,account,text,s);
    }

    private Optional<OutgoingMessage> route(AppUser user,Long account,String raw,FinanceContextService.State state) {
        long uid=user.getId();
        long now=memory.now();
        var p=state.pending;
        state.pending=null;
        var old=pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        String intent = ExpenseConversationPatterns.WITH_WALLET_PATTERN_2.matcher(ChatLanguage.fold(raw).strip()).replaceFirst("");
        if (p != null && ExpenseConversationPatterns.THOI_DUNG_SUA_KHOAN.matcher(intent).matches())
            return reply(ExpenseConversationMessages.DA_HUY_CHUA_GHI_THAY);
        if (intent.equals("xac nhan xoa khoan")) {
            if (old == null) return reply(ExpenseConversationMessages.KHONG_CO_YEU_CAU_XOA);
            return reply(confirm(uid, account, "spend:y:" + old.token()));
        }
        if(old!=null) pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
        var correction = ExpenseConversationPatterns.RECENT_CORRECTION.matcher(intent);
        if (correction.matches()) {
            if (state.entry == 0 || p != null || !state.shown.isEmpty())
                return reply(ExpenseConversationMessages.CHUA_RO_GIAO_DICH_HAY);
            return route(user,account,ExpenseConversationMessages.SUA_THANH.formatted(correction.group(1)),state);
        }
        if (old != null && ExpenseConversationPatterns.THOI_DUNG_XOA_KHOAN.matcher(intent).matches())
            return reply(ExpenseConversationMessages.DA_GIU_GIAO_DICH);
        var ordinalDelete = ExpenseConversationPatterns.XOA_KHOAN_GIAO_DICH.matcher(intent);
        if (ordinalDelete.matches()) {
            int index = switch (ordinalDelete.group(1)) {
                case "dau tien", "thu nhat" -> 1;
                case "thu hai" -> 2;
                case "thu ba" -> 3;
                case "cuoi", "cuoi cung" -> state.shown.size();
                default -> Integer.parseInt(ordinalDelete.group(1).substring(4));
            };
            if (index < 1 || index > state.shown.size() || p != null)
                return reply(ExpenseConversationMessages.KHONG_THAY_VI_TRI_NAY);
            var ref = state.shown.get(index - 1);
            state.entry(ref.id(),ref.revision());
            return normal(user,account,ExpenseConversationMessages.XOA_KHOAN.formatted(ref.id()),null,state);
        }
        if (ExpenseConversationPatterns.XOA_BO_HUY_KHOAN.matcher(intent).matches()) {
            if (state.entry == 0 || p != null || !state.shown.isEmpty())
                return reply(ExpenseConversationMessages.CHUA_RO_KHOAN_CAN_XOA);
            return normal(user,account,ExpenseConversationMessages.XOA_KHOAN.formatted(state.entry),null,state);
        }
        String text=normalizeMoney(ExpenseConversationPatterns.WITH_WALLET_PATTERN.matcher(TextNormalizer.nfc(raw.strip())).replaceAll(" "));
        if(ExpenseConversationPatterns.NAY_AN_CHI_THU.matcher(ChatLanguage.fold(text)).matches()) text=ExpenseConversationMessages.HOM.formatted(text);
        String f=ExpenseConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        if(p!=null && p.action().equals("REPEAT") && p.expires()>now && ExpenseConversationPatterns.DONG_XAC_NHAN.matcher(f).matches() && !raw.contains("?")) {
            var trips=db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
            if(p.target()!=(trips.isEmpty()?0:trips.getFirst()) || p.revision()!=time.nowIn(user.zone()).toLocalDate().toEpochDay())
                return reply(ExpenseConversationMessages.NGAY_HOAC_CHUYEN_DA_DOI);
            state.recentUntil=0;
            return normal(user,account,p.text(),old,state);
        }
        if(ExpenseConversationPatterns.CAI_KHOAN_GIAO_DICH.matcher(f).matches()) {
            if(state.entry==0) return reply(ExpenseConversationMessages.BAN_MUON_XEM_KHOAN_NAO);
            var labels=db.queryForList("select label_enc,amount,is_income from spending_entry where user_id=? and id=?",uid,state.entry);
            if(labels.isEmpty()) return reply(ExpenseConversationMessages.KHOAN_VUA_XEM_DA_BI);
            var row=labels.getFirst();
            return reply(ExpenseConversationMessages.CO_THE_NHAN_SUA_THANH.formatted(state.entry, crypto.decryptText((String)row.get("label_enc")), ((boolean)row.get("is_income")?"+":"−"), money(((Number)row.get("amount")).longValue())));
        }
        if(f.contains("thu chi") && ExpenseConversationPatterns.NO.matcher(f).matches())
            return reply(ExpenseConversationMessages.BAN_MUON_XEM_SO_NO);
        if(text.contains("?") && ExpenseConversationPatterns.DONG_XAC_NHAN_OK_2.matcher(f).matches())
            return reply(ExpenseConversationMessages.MINH_CHUA_THAY_DOI_GI);
        if(p!=null && ExpenseConversationPatterns.HUY_THOI_BO_QUA.matcher(f).matches()) return reply(ExpenseConversationMessages.DA_HUY_CHUA_GHI_THAY);
        if(p!=null && now>=p.expires()) {
            p=null;
            if(ExpenseConversationPatterns.DONG_XAC_NHAN_OK.matcher(f).matches()) return reply(ExpenseConversationMessages.YEU_CAU_DA_HET_HAN);
        }
        if(!ExpenseConversationPatterns.GHI_CHU_NOTE_LUU.matcher(f).matches() && !ChatLanguage.password(text)) {
            LocalDate day=time.nowIn(user.zone()).toLocalDate();
            if(ChatLanguage.negative(IncomeSource.intentText(text)) && !f.contains("nhac") &&
                    (MoneyIntent.money(f) || ExpenseConversationPatterns.TRA_VAY_NO.matcher(f).matches()))
                return reply(ExpenseConversationMessages.DAY_LA_CAU_PHU_DINH);
            if(p!=null && p.action().equals("UNIT") && !text.contains("?")) {
                String answer=ExpenseConversationPatterns.NGHIN_NGAN_TR_TRIEU.matcher(f).matches() && p.amount()>0?p.amount()+f:f;
                var money=MONEY.matcher(answer);
                if(money.matches() && money.group(2)!=null) {
                    String completed=(p.text()+" "+answer).strip();
                    return route(user,account,completed,state);
                }
            }
            if(!f.contains("nhac") && ExpenseConversationPatterns.LIT_XI_CHAI_THOI.matcher(f).matches()) {
                if(!text.contains("?")) state.ask("UNIT",0,0,0,ExpenseConversationPatterns.LIT_XI_CHAI.matcher(text).replaceFirst("").strip(),now);
                return reply(ExpenseConversationMessages.LA_BAO_NHIEU_DONG_GUI.formatted(ExpenseConversationPatterns.LIT_XI_CHAI_2.matcher(f).replaceFirst("$1").replace("xi",ExpenseConversationMessages.XI).replace("lit",ExpenseConversationMessages.LIT)));
            }
            if(ExpenseConversationPatterns.MUA_CHI_TIEU_DO.matcher(f).matches()
                    && !f.contains("nhac") && !f.contains("thang ") && !f.contains("ngay ") && !MoneyIntent.money(f)) {
                if(!text.contains("?")) state.ask("UNIT",0,0,Long.parseLong(f.substring(f.lastIndexOf(' ')+1)),
                        text.substring(0,text.lastIndexOf(' ')),now);
                return reply(ExpenseConversationMessages.SO_TIEN_CHUA_CO_DON);
            }
            String budget=budgets.handle(uid,text,day,state,p,now);
            if(budget!=null) return reply(budget);
            if(ExpenseConversationPatterns.NEU_GIA_SU_TOI.matcher(f).matches()) {
                var price=MONEY.matcher(f);
                if(!price.find() || price.group(2)==null) return reply(ExpenseConversationMessages.BAN_MUON_THU_KHOAN_CHI);
                try {
                    long cost=parseAmount(price.group(1),price.group(2));
                    if(cost<=0 || cost>999999999999L || price.find() || f.contains("thang truoc") || f.contains("thang sau"))
                        return reply(ExpenseConversationMessages.GUI_MOT_KHOAN_CAN_THU);
                    long net=db.queryForObject("select coalesce(sum(case when is_income or refund_of is not null then amount else -amount end),0) from spending_entry where user_id=? and spent_on between ? and ?",
                            Long.class,uid,day.withDayOfMonth(1),day);
                    return reply(ExpenseConversationMessages.MO_PHONG_THANG_NAY_CA.formatted(money(net), money(cost), money(Math.subtractExact(net,cost))));
                } catch(ArithmeticException|IllegalArgumentException ex) { return reply(ExpenseConversationMessages.SO_TIEN_KHONG_HOP_LE); }
            }
            if(ExpenseConversationPatterns.TOI_MINH_DA_VUA.matcher(f).matches() && !text.contains("?")
                    && !ExpenseConversationPatterns.CHUA_NHAC_MAI_KHONG.matcher(f).matches()) {
                String fee=f.substring(f.lastIndexOf("phi ")+4);
                if(!MONEY.matcher(fee).matches() || !MoneyIntent.money(fee)) return reply(ExpenseConversationMessages.HAY_GUI_RIENG_PHI_RUT);
                state.ask("NET",0,0,0,ExpenseConversationMessages.CHI_PHI_ATM.formatted(fee),now);
                return reply(ExpenseConversationMessages.RUT_TIEN_LA_CHUYEN_NOI.formatted(fee));
            }
            if(ExpenseConversationPatterns.CHI_TIEU.matcher(f).matches() && f.startsWith("thang nay chi tieu ") && MoneyIntent.money(f))
                return reply(ExpenseConversationMessages.BAN_DAT_HAN_MUC_HAY);
            if(ExpenseConversationPatterns.LUONG_THU_NHAP_CHAY.matcher(f).matches() && MoneyIntent.money(f)) {
                var net=MONEY.matcher(f.substring(f.lastIndexOf("nhan ")+5));
                if(!text.contains("?") && net.matches() && MoneyIntent.money(net.group())
                        && !ExpenseConversationPatterns.MAI_CHUA_SE_NEU.matcher(f).matches()) {
                    var source = IncomeSource.find(f);
                    String title = source == null ? ExpenseConversationMessages.THU_KHAC : source.title;
                    state.ask("NET",0,0,0,ExpenseConversationMessages.THU_THUC_NHAN.formatted(title, net.group()),now);
                    return reply(ExpenseConversationMessages.CHI_GHI_THUC_NHAN_HOM.formatted(title, net.group()));
                }
                return reply(ExpenseConversationMessages.GUI_RIENG_SO_TIEN_THUC);
            }
            if(p!=null && p.action().equals("NET") && ExpenseConversationPatterns.DONG_XAC_NHAN.matcher(f).matches())
                return normal(user,account,p.text(),old,state);
            var changedBatch=batch.editDraft(uid,account,text);
            if(changedBatch.isPresent()) return changedBatch;
            if(f.contains("chia deu") && MoneyIntent.money(f) && !f.contains("nhac")) {
                var share=ExpenseConversationPatterns.TR_CHIA_DEU_NGUOI.matcher(f);
                if(!share.matches() || share.group(1).length()>6) return reply(ExpenseConversationMessages.CHUA_GHI_HAY_NEU_TONG);
                long total=parseAmount(share.group(1),share.group(2));
                int count=Integer.parseInt(share.group(3));
                long mine=total/count+total%count;
                if(count>=2 && count<=15 && !text.contains("?") && !ChatLanguage.negative(text) && ExpenseConversationPatterns.TOI_MINH_TUI_DA.matcher(f).matches())
                    state.ask("PEOPLE",count,0,total,"",now);
                return reply(ExpenseConversationMessages.DU_TINH_TIEN_RA_PHAN.formatted(money(total), money(mine), money(total-mine), (state.pending!=null?ExpenseConversationMessages.GUI_TEN_KHAC_CACH_NHAU.formatted((count-1)):"")));
            }
            String debt=debts.handle(uid,text,day,state,p,now);
            if(debt!=null) {
                batch.clear(account);
                return reply(debt);
            }
            if(ExpenseConversationPatterns.DU_DINH_SAP_TRA.matcher(ChatLanguage.fold(IncomeSource.intentText(text))).matches()
                    && MoneyIntent.money(f) && !f.contains("nhac")) return reply(ExpenseConversationMessages.MINH_CHUA_GHI_GIAO_DICH);
            if(ExpenseConversationPatterns.CHUYEN_KHOAN_NOI_BO.matcher(f).matches()
                    && MoneyIntent.money(f) && !f.contains("nhac"))
                return reply(ExpenseConversationMessages.CHUA_GHI_THU_CHI_NEU);
            try {
                String action=actions.handle(uid,text,day,state,p,now);
                if(action!=null) {
                    batch.clear(account);
                    return reply(action);
                }
            } catch(IllegalArgumentException | ArithmeticException | DateTimeException ex) {
                return reply(ExpenseConversationMessages.KIEM_TRA_LAI_NGAY_NOI);
            }
            if(p!=null && p.action().equals("DIRECTION") && ExpenseConversationPatterns.CHI_THU_TIEN_VAO.matcher(f).matches() && !MoneyIntent.money(f)
                    && !text.contains("?") && !ExpenseConversationPatterns.THU_CHI_THANG_TUAN.matcher(f).matches()) {
                boolean income=ExpenseConversationPatterns.THU_TIEN_VAO.matcher(f).matches();
                text=(income?"+":"-")+p.amount()+"đ "+ExpenseConversationPatterns.THU_CHI_TIEN_VAO.matcher(text).replaceFirst("");
            }
            if(p!=null && p.action().equals("BONUS") && ExpenseConversationPatterns.CUNG_HOM_QUA_NAY.matcher(f).matches())
                text=p.text()+(f.endsWith("qua")?ExpenseConversationMessages.HOM_QUA:ExpenseConversationMessages.HOM_NAY);
            if(ExpenseConversationPatterns.CON_THUONG_THEM.matcher(f).matches() && MoneyIntent.money(f) && !text.contains("?")) {
                state.ask("BONUS",0,0,0,text.substring(4),now);
                return reply(ExpenseConversationMessages.KHOAN_THUONG_NHAN_HOM_QUA);
            }
        }
        return normal(user,account,text,old,state);
    }

    private Optional<OutgoingMessage> reply(String message) {
        return Optional.of(OutgoingMessage.of(message));
    }

    private Optional<OutgoingMessage> normal(AppUser user,Long account,String raw,PendingEntryChange old,FinanceContextService.State state) {
        var preview = batch.preview(user, account, raw,state.wallet);
        if (preview.isPresent()) {
            state.debt(0);
            return preview;
        }
        String f = ChatLanguage.fold(raw);
        if (old != null && ExpenseConversationPatterns.HUY_THOI_GIU_NGUYEN.matcher(f).matches()) return Optional.of(OutgoingMessage.of(ExpenseConversationMessages.DA_GIU_GIAO_DICH));
        var delete = ExpenseConversationPatterns.XOA_KHOAN_CHI.matcher(f);
        if (delete.matches()) {
            long id = Long.parseLong(delete.group(1));
            var rows = db.queryForList("select amount,revision from spending_entry where user_id=? and id=?",user.getId(),id);
            if (rows.isEmpty()) return reply(ExpenseConversationMessages.KHONG_TIM_THAY_KHOAN_NAY);
            long amount = ((Number) rows.getFirst().get("amount")).longValue();
            long revision = ((Number) rows.getFirst().get("revision")).longValue();
            if (state.entry == id && state.revision != revision) return reply(ExpenseConversationMessages.KHOAN_DA_THAY_DOI_HAY);
            var token = UUID.randomUUID().toString();
            pending.put(account, FocusSlot.EXPENSE_CONFIRMATION,new PendingEntryChange(user.getId(), id, amount,revision, token, time.now().plusSeconds(300)),memory.now()+300);
            return Optional.of(new OutgoingMessage(ExpenseConversationMessages.XOA_KHOAN_NHAN_XAC_TRONG.formatted(id, money(amount)),
                    List.of(List.of(new Button(ExpenseConversationMessages.XAC_NHAN_XOA, "spend:y:" + token), new Button(ExpenseConversationMessages.HUY, "spend:n:" + token)))));
        }
        return respond(user, account, raw,state).map(OutgoingMessage::of);
    }

    @Override
    @Transactional
    public String confirm(Long uid, Long account, String data) {
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        if(!policy.writable(uid)) return FinancePolicyConstants.PAUSED;
        if (data.startsWith("batch:")) return batch.confirm(uid, account, data);
        var p = pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        if (p == null || p.user() != uid.longValue() || !time.now().isBefore(p.until())
                || !(data.equals("spend:y:" + p.token()) || data.equals("spend:n:" + p.token()))
                || !pending.consume(account, FocusSlot.EXPENSE_CONFIRMATION,p)) return ExpenseConversationMessages.YEU_CAU_KHONG_CON_HIEU;
        if (data.startsWith("spend:n:")) return ExpenseConversationMessages.DA_GIU_GIAO_DICH;
        if(actions.linked(uid,p.id())) return ExpenseConversationMessages.KHONG_THE_XOA_TRUC_TIEP;
        int removed = db.update("delete from spending_entry where id=? and user_id=? and amount=? and revision=?", p.id(), uid, p.amount(),p.revision());
        return removed == 1 ? ExpenseConversationMessages.DA_XOA_KHOAN.formatted(p.id()) : ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI_2;
    }

    private Optional<String> respond(AppUser user, Long account, String raw,FinanceContextService.State state) {
        String text = ExpenseConversationPatterns.HANDLE_PATTERN.matcher(TextNormalizer.nfc(raw.strip()).replace('−', '-').replaceAll("\\s+", " ")).replaceFirst("").strip();
        String f = ChatLanguage.fold(text);
        var change = ExpenseCommandParser.fixCommand(text);
        if (change.isPresent()) f = "sua khoan #" + change.get().id() + " " + change.get().value();
        var prior=state.report;
        f=ExpenseCommandParser.reportLanguage(f);
        if(prior!=null && prior.scope().equals("INCOME") && IncomeSource.followUp(f))
            f="tong thu "+f+" "+prior.period()+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip());
        if(f.equals("con bao nhieu") && prior!=null)  f="thu chi "+prior.period()+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip());
        boolean byCategory=prior!=null && ExpenseCategory.followUp(f);
        boolean compare=prior!=null && ExpenseConversationPatterns.THE_SO_VOI_THANG.matcher(f).matches();
        boolean follow=prior!=null && (compare || byCategory || ExpenseConversationPatterns.THE_VAY_CON_HOM.matcher(f).matches());
        if(follow) {
            String prefix=byCategory?"tong chi ":switch(prior.scope()) {
                case "INCOME" -> "tong thu ";
                case "BOTH" -> "thu chi ";
                default -> "tong chi ";
            };
            f=prefix+(compare?"thang nay":f.replace("ca thang","thang nay"))+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip())
                    +" "+(byCategory?prior.period():prior.category());
            f=f.strip();
        }
        state.debt(0);
        if(ExpenseConversationPatterns.DU_BAO_NHIEU_CON.matcher(f).matches()) f="thu chi "+f;
        if(ExpenseConversationPatterns.HOM_NAY_QUA_THANG.matcher(f).matches())
            f="tong thu "+f;
        if (f.equals("/chitieu") || f.equals("/chuyen")) return Optional.of(ExpenseConversationPatterns.HELP);
        if (f.startsWith("/") && !f.startsWith("/chuyen ")) return Optional.empty();
        if (ExpenseConversationPatterns.GHI_CHU_LUU_NOTE.matcher(f).matches()) return Optional.empty();
        var start = ExpenseConversationPatterns.START.matcher(f);
        boolean open = start.find();
        boolean close = ExpenseConversationPatterns.KET_THUC_DONG_CHUYEN.matcher(f).matches();
        boolean list = ExpenseConversationPatterns.XEM_DANH_SACH_CHUYEN.matcher(f).matches();
        boolean fix = f.startsWith("sua khoan ");
        if (!open && !fix && (ChatLanguage.password(text) || ExpenseConversationPatterns.NHAC_GHI_NHO_DAT.matcher(f).matches())) return Optional.empty();
        boolean question = raw.endsWith("?") || ExpenseConversationPatterns.BAO_NHIEU_NHIU_BN.matcher(f).matches();
        ReportScope scope = ExpenseCommandParser.reportScope(f);
        boolean report = !fix && (follow || f.startsWith("xem chi ") || f.contains("tong tien ra") || f.contains("du bao nhieu") || REPORT.matcher(f).find() && (ExpenseConversationPatterns.TONG_BAO_CAO_THONG.matcher(f).matches()
                || !MONEY.matcher(f).find() || raw.endsWith("?"))
                || ExpenseConversationPatterns.TONG_HOP_THONG_KE.matcher(f).matches()
                || ExpenseConversationPatterns.CHI_TIEU_TON_HET.matcher(f).matches()
                || ExpenseConversationPatterns.TONG_KET_HOP_THONG.matcher(f).matches());
        if (scope != ReportScope.EXPENSE && !fix && (question || !MoneyIntent.money(f))) report = true;
        if (!fix && ExpenseConversationPatterns.THU_CHI_TONG_TIEU.matcher(f).matches()
                && ExpenseConversationPatterns.RESPOND_PATTERN.matcher(f).matches() && !MoneyIntent.money(f)) report = true;
        if (!fix && scope == ReportScope.EXPENSE && (ExpenseCategory.query(f)
                || !ExpenseCommandParser.foodFilter(f).isEmpty() && (question || ExpenseCommandParserPatterns.COST_QUERY.matcher(f).find()))) {
            report = true;
        }
        if (report && ExpenseConversationPatterns.MAI_NGAY_KIA_TUAN.matcher(f).matches() && !question)
            return Optional.empty();
        if (!open && !close && !list && !fix && !report && !MoneyIntent.money(f)
                && !ExpenseConversationPatterns.RESPOND_PATTERN_2.matcher(f).matches() && !PREFIX.matcher(f).find()) return Optional.empty();
        long uid = user.getId();
        LocalDate today = time.nowIn(user.zone()).toLocalDate();
        try {
            db.queryForObject("select id from app_user where id=? for update", Long.class, uid);
            List<SpendingTrip> trips = expenseEntryService.trips(uid);
            SpendingTrip current = trips.stream().filter(SpendingTrip::active).findFirst().orElse(null);
            if (open) {
                String title = text.substring(start.end()).strip();
                if (title.isEmpty() || title.length() > 100 || ExpenseConversationPatterns.RESPOND_PATTERN_3.matcher(title).matches())
                    return Optional.of(ExpenseConversationMessages.DAT_TEN_CHUYEN_TU_1);
                SpendingTrip selected = trips.stream().filter(t -> ("#" + t.id()).equals(title)
                        || ChatLanguage.fold(t.title()).equals(ChatLanguage.fold(title))).findFirst().orElse(null);
                if (title.startsWith("#") && selected == null) return Optional.of(ExpenseConversationMessages.BAN_KHONG_CO_CHUYEN_NAY);
                db.update("update spending_trip set active=false where user_id=? and active=true", uid);
                if (selected == null) {
                    db.update("insert into spending_trip(user_id,title_enc) values (?,?)", uid, crypto.encryptText(title));
                    selected = expenseEntryService.trips(uid).getFirst();
                } else db.update("update spending_trip set active=true where user_id=? and id=?", uid, selected.id());
                return Optional.of(ExpenseConversationMessages.DANG_GHI_CHO_GUI_TUNG.formatted(expenseReportService.name(selected)));
            }
            if (list) {
                if (trips.isEmpty()) return Optional.of(ExpenseConversationMessages.BAN_CHUA_TAO_CHUYEN_NAO);
                StringBuilder sb = new StringBuilder(ExpenseConversationMessages.CAC_CHUYEN_GAN_DAY);
                trips.stream().limit(25).forEach(t -> sb.append("\n").append(t.active() ? ExpenseConversationMessages.RESPOND_TEXT : "").append(expenseReportService.name(t)));
                return Optional.of(sb.append(ExpenseConversationMessages.XEM_LAI_BANG_TONG_CHI).toString());
            }
            if (close) {
                if (current == null) return Optional.of(ExpenseConversationMessages.KHONG_CO_CHUYEN_DANG_MO);
                db.update("update spending_trip set active=false where user_id=? and id=?", uid, current.id());
                state.report=new FinanceContextService.Report(current.id(),"EXPENSE","","");
                return Optional.of(ExpenseConversationMessages.DA_KET_THUC_CHUYEN_CAC.formatted(expenseReportService.summary(uid, current, "theo ngay", today, ReportScope.EXPENSE,state)));
            }
            if (fix) return Optional.of(expenseEntryService.correct(uid, f, today));
            if(f.startsWith("rieng khoan nay de ca nhan")) {
                text=ExpenseConversationPatterns.RESPOND_PATTERN_4.matcher(text.substring("rieng khoan nay de ca nhan".length())).replaceFirst("");
            }
            if (f.startsWith("rieng khoan nay de ca nhan") || f.contains("tong tien ra") || f.contains("chi sinh hoat")) current=null;
            if (report) {
                var ref = ExpenseConversationPatterns.TRIP_ID.matcher(f);
                if (ref.find()) {
                    long id = Long.parseLong(ref.group(1));
                    current = trips.stream().filter(t -> t.id() == id).findFirst().orElse(null);
                    if (current == null) return Optional.of(ExpenseConversationMessages.BAN_KHONG_CO_CHUYEN_NAY);
                } else if (f.contains("tat ca")) current = null;
                else if(ExpenseConversationPatterns.CHUYEN_NAY_DI_DANG.matcher(f).matches() || f.startsWith("xem chi ") && !f.startsWith("xem chi tiet ") && ExpenseCommandParser.expenseFilter(f)==null) {
                    String questionText=" "+f+" ";
                    var matching=trips.stream().filter(t->questionText.contains(" "+ChatLanguage.fold(t.title())+" ")).toList();
                    if(matching.size()==1) current=matching.getFirst();
                    else return Optional.of(ExpenseConversationMessages.CHUA_RO_CHUYEN_GUI_DANH);
                } else if (f.contains("chuyen") && current == null) {
                    if (trips.isEmpty()) return Optional.of(ExpenseConversationMessages.BAN_CHUA_CO_CHUYEN_NAO);
                    if (trips.size() > 1) return Optional.of(ExpenseConversationMessages.BAN_MUON_XEM_CHUYEN_NAO);
                    current = trips.getFirst();
                }
                String reportText;
                if(compare) {
                    LocalDate first=today.withDayOfMonth(1), previous=first.minusMonths(1);
                    LocalDate end=previous.withDayOfMonth(Math.min(previous.lengthOfMonth(),today.getDayOfMonth()));
                    String filters=f.replace("thang nay","").strip();
                    reportText=ExpenseConversationMessages.CUNG_KY_THANG_TRUOC.formatted(expenseReportService.summary(uid,current,filters+" tu "+DAY.format(first)+" den "+DAY.format(today),today,scope,state), expenseReportService.summary(uid,current,filters+" tu "+DAY.format(previous)+" den "+DAY.format(end),today,scope,state));
                    if(reportText.contains(ExpenseConversationMessages.RESPOND_TEXT_0_KHOAN)) reportText+=ExpenseConversationMessages.CO_KY_CHUA_GHI_GIAO;
                } else reportText = expenseReportService.summary(uid, current, f, today, scope,state);
                if(reportText==null) return Optional.empty();
                state.report=new FinanceContextService.Report(current==null?null:current.id(),scope.name(),ExpenseCommandParser.reportFilter(scope,f),ExpenseCommandParser.period(f));
                return Optional.of(reportText);
            }
            var intent = MoneyIntent.detect(text, today, time.nowIn(user.zone()).toLocalTime(), current != null);
            if(intent==MoneyIntent.AMBIGUOUS && budgets.category(uid,text)!=null &&
                    !ExpenseConversationPatterns.VAY_MUON_CHUYEN_KHOAN.matcher(f).matches()) intent=MoneyIntent.EXPENSE;
            if (intent == MoneyIntent.OTHER) return Optional.empty();
            if (intent == MoneyIntent.SKIP || question) return Optional.of(ExpenseConversationMessages.MINH_CHUA_GHI_GIAO_DICH_2);
            if (intent == MoneyIntent.AMBIGUOUS && MONEY.matcher(f).matches()) {
                var value=parse(text,today);
                if(value!=null) state.ask("DIRECTION",0,0,value.amount(),"",memory.now());
            }
            if (intent == MoneyIntent.AMBIGUOUS) return Optional.of(ExpenseConversationMessages.DAY_LA_TIEN_VAO_HAY);
            boolean income = intent == MoneyIntent.INCOME;
            Entry entry = parse(MoneyIntent.prepare(text), today);
            if (entry == null) return Optional.empty();
            String label = entry.label().isBlank() ? (income ? ExpenseConversationMessages.THU_KHAC : ExpenseConversationMessages.CHI_KHAC) : entry.label();
            if(state.recentUntil>memory.now() && text.equalsIgnoreCase(state.recentInput)) {
                var active=db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
                state.ask("REPEAT",active.isEmpty()?0:active.getFirst(),today.toEpochDay(),entry.amount(),raw,memory.now());
                return Optional.of(ExpenseConversationMessages.BAN_VUA_GHI_DAY_CO.formatted(label, money(entry.amount())));
            }
            String custom=income?null:budgets.category(uid,label);
            String group=custom==null?MoneyIntent.category(label,income):custom;
            String display=income ? group : ExpenseCategory.classify(label,custom).display();
            db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values (?,?,?,?,?,?,?,?)",
                    uid, current == null ? null : current.id(), java.sql.Date.valueOf(entry.day()), entry.amount(), crypto.encryptText(label), income,custom,state.wallet);
            Long id = db.queryForObject("select max(id) from spending_entry where user_id=?", Long.class, uid);
            state.entry(id,0);
            state.recentInput=text;
            state.recentUntil=memory.now()+120;
            state.report=new FinanceContextService.Report(current==null?null:current.id(),income?"INCOME":"EXPENSE","","");
            return Optional.of((income ? ExpenseConversationMessages.DA_GHI_KHOAN_THU : ExpenseConversationMessages.DA_GHI_KHOAN_CHI) + id + " · " + DAY.format(entry.day())
                    + "\n" + label + " · " + (income ? "+" : "−") + money(entry.amount())
                    + "\n" + display + " · " + (current == null ? ExpenseConversationMessages.CA_NHAN : expenseReportService.name(current))+(state.wallet==null?"":ExpenseConversationMessages.VI.formatted(wallets.require(uid,state.wallet).name()))+(income?"":budgets.warning(uid,entry.day(),group))
                    +(!income && current==null && ExpenseConversationPatterns.DI.matcher(ChatLanguage.fold(label)).matches() && group.equals(ExpenseConversationMessages.CHI_KHAC)
                    ?ExpenseConversationMessages.MUON_THEO_DOI_RIENG_NHAN.formatted(label.substring(3)):""));
        } catch (DateTimeException e) {
            return Optional.of(ExpenseConversationMessages.NGAY_HOAC_THANG_KHONG_HOP);
        } catch (ArithmeticException e) {
            return Optional.of(ExpenseConversationMessages.SO_TIEN_KHONG_HOP_LE_2);
        } catch (IllegalArgumentException e) {
            return Optional.of(e.getMessage());
        }
    }

}
