package vn.botnhacviec.expense.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.expense.constants.ExpenseReportMessages;
import vn.botnhacviec.expense.constants.ExpenseReportPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.dto.WebReportKey;
import vn.botnhacviec.expense.dto.WebReportState;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.ExpenseSummaryService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.constants.ReportScope;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;

import java.sql.Date;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseReportServiceImpl implements ExpenseReportService {

    private final FinanceContextService memory;
    private final ConcurrentHashMap<WebReportKey,WebReportState> webReports=new ConcurrentHashMap<>();
    private final ExpenseReportRepository repository;
    private final WalletService wallets;
    private final MoneyPlanService plans;
    private final TimeProvider time;
    private final DebtConversationService debts;
    private final BudgetService budgets;
    private final ExpenseSummaryService summaries;

    public ExpenseReportServiceImpl(
            FinanceContextService memory,
            ExpenseReportRepository repository,
            WalletService wallets,
            MoneyPlanService plans,
            TimeProvider time,
            DebtConversationService debts,
            BudgetService budgets,
            ExpenseSummaryService summaries) {
        this.summaries = summaries;
        this.memory = memory;
        this.repository = repository;
        this.wallets = wallets;
        this.plans = plans;
        this.time = time;
        this.debts = debts;
        this.budgets = budgets;
    }

    @Scheduled(fixedDelay = 300000)
    public void expire() {
        memory.expire();
        webReports.values().removeIf(r->r.expires()<=memory.now());
    }

    @Override
    public void forgetWeb(long uid) {
        webReports.keySet().removeIf(k->k.uid()==uid);
    }

    private LocalDate[] span(String period,LocalDate today) {
        String f=ChatLanguage.fold(period);
        var range=reportRange(f,today);
        if(range!=null) return new LocalDate[]{range.start(),range.end()};
        var day=day(f,today);
        if(day!=null) return new LocalDate[]{day,day};
        var month=month(f,today);
        if(month==null) month=YearMonth.from(today);
        return new LocalDate[]{month.atDay(1),month.equals(YearMonth.from(today))?today:month.atEndOfMonth()};
    }

    @Override
    @Transactional(readOnly=true)
    public Optional<Long> largestId(long uid,String period,LocalDate today) {
        LocalDate[] span=span(period,today);
        return repository.findSpendingEntryByUserIdAndIsIncomeAndRefundOf(uid, Date.valueOf(span[0]), Date.valueOf(span[1])).stream().findFirst();
    }

    @Override
    @Transactional(readOnly=true)
    public String largest(long uid,String period,LocalDate today) {
        LocalDate[] span=span(period,today);
        var rows=repository.findSpendingEntryByUserIdAndIsIncomeAndRefundOf2(uid, Date.valueOf(span[0]), Date.valueOf(span[1]));
        if(rows.isEmpty()) return ExpenseReportMessages.CHUA_CO_KHOAN_CHI_NAO.formatted(period);
        var out=new StringBuilder(ExpenseReportMessages.KHOAN_CHI_LON_NHAT.formatted(period));
        for(var r:rows) out.append("\n• ").append(r.label()).append(" · ").append(money(r.amount())).append(" · ")
                .append(DAY.format(r.day())).append(" (#").append(r.id()).append(")");
        return out.append(ExpenseReportMessages.XEM_THEO_NHOM_TONG_CHI).append(period).append("”.").toString();
    }

    @Override
    @Transactional(readOnly=true)
    public String average(long uid,LocalDate today) {
        LocalDate first=today.withDayOfMonth(1);
        long total=repository.sumSpendingEntryByUserIdAndIsIncomeAndSpentOn(uid, Date.valueOf(first), Date.valueOf(today));
        int days=today.getDayOfMonth();
        return ExpenseReportMessages.THANG_NAY_BAN_CHI_TRUNG.formatted(money(total/days), money(total), days);
    }

    @Override
    @Transactional(readOnly=true)
    public Optional<String> webAsk(AppUser user,String session,String text) {
        var key=new WebReportKey(user.getId(),session);
        var prior=webReports.remove(key);
        String f=ExpenseCommandParser.reportLanguage(ExpenseReportPatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(text)).replaceFirst("").strip());
        if(prior!=null && prior.expires()>memory.now()) {
            String prefix=switch(prior.scope()) {case BOTH->"thu chi "; case INCOME->"tong thu ";default->"tong chi ";};
            if(prior.scope()==ReportScope.INCOME && IncomeSource.followUp(f))
                text="tong thu "+f+" "+prior.period();
            else if(ExpenseReportPatterns.THE_CON_HOM_NAY.matcher(f).matches())
                text=prefix+f+" "+prior.category();
            else if(ExpenseCategory.followUp(f))
                text="tong chi "+f+" "+prior.period();
        }
        var result=ask(user,text);
        if(result.isPresent() && result.get().startsWith(ExpenseReportMessages.CHART_MARK)) {
            String query=ExpenseCommandParser.reportLanguage(ChatLanguage.fold(text));
            var scope=ExpenseCommandParser.reportScope(query);
            webReports.put(key,new WebReportState(scope,ExpenseCommandParser.reportFilter(scope,query),ExpenseCommandParser.period(query),
                    memory.now()+TalkTimeouts.CONTEXT_SECONDS));
        }
        return result;
    }

    @Override
    @Transactional(readOnly=true)
    public Optional<String> ask(AppUser user,String text) {
        return Decision.firstOf(new WebQuestion(user, text), null,
                this::walletsAndDebts, this::budgetsAndTotals);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class WebQuestion {
        private final AppUser user;
        private final String text;
        private String f;
        private long uid;
        private LocalDate today;

        private WebQuestion(AppUser user, String text) {
            this.user = user;
            this.text = text;
        }
    }

    /** Ví, lịch sử ứng hộ và công nợ. */
    private Decision<Optional<String>> walletsAndDebts(WebQuestion turn) {
        turn.f=ExpenseCommandParser.reportLanguage(ExpenseReportPatterns.ENDING_PUNCTUATION.matcher(ChatLanguage.fold(turn.text)).replaceFirst("").strip());
        if(ChatLanguage.password(turn.text)) return Decision.of(Optional.empty());
        turn.uid=turn.user.getId();
        if(ExpenseReportPatterns.DANH_SACH_VI_SO.matcher(turn.f).matches()) return Decision.of(Optional.of(wallets.show(turn.uid)));
        if(ExpenseReportPatterns.LICH_SU_UNG_HO.matcher(turn.f)
                .matches()) return Decision.of(Optional.of(plans.history(turn.uid,turn.f.contains(ExpenseWords.CHUYEN_VI))));
        turn.today=time.nowIn(turn.user.zone()).toLocalDate();
        String paymentReport=debts.paymentReport(turn.uid,turn.f,turn.today);
        if(paymentReport!=null) return Decision.of(Optional.of(paymentReport));
        String alias=DebtLanguage.queryAlias(turn.f);
        if(alias!=null) return Decision.of(Optional.ofNullable(debts.handle(turn.uid,alias+"?",turn.today,new FinanceContext(),null,memory.now())));
        var debtQuery=DebtLanguage.parse(ExpenseReportPatterns.ENDING_PUNCTUATION.matcher(TextNormalizer.nfc(turn.text.strip())).replaceFirst("").strip());
        if(debtQuery!=null && (debtQuery.kind()==DebtLanguage.Kind.ASK_DUE || debtQuery.kind()==DebtLanguage.Kind.ASK_OWE))
            return Decision.of(Optional.ofNullable(debts.handle(turn.uid,debtQuery.canonical()+"?",turn.today,new FinanceContext(),null,memory.now())));
        return Decision.next();
    }

    /** Ngân sách, tổng thu chi. */
    private Decision<Optional<String>> budgetsAndTotals(WebQuestion turn) {
        if(ExpenseReportPatterns.CONG_NO_HAI_CHIEU.matcher(turn.f).matches())
            return Decision.of(Optional.ofNullable(debts.handle(turn.uid,turn.text,turn.today,new FinanceContext(),null,memory.now())));
        if(ExpenseReportPatterns.NGAN_SACH_HAN_MUC.matcher(turn.f).matches() && !MoneyIntent.money(turn.f))
            return Decision.of(Optional.ofNullable(budgets.handle(turn.uid,turn.text+"?",turn.today,new FinanceContext(),null,memory.now())));
        if(ExpenseReportPatterns.TOI_MINH_DANG_CON.matcher(turn.f).matches()
                && !MoneyIntent.money(turn.f)) {
            var state=new FinanceContext();
            return Decision.of(Optional.ofNullable(debts.handle(turn.uid,turn.f.startsWith(ExpenseWords.LICH_SU)?turn.text:turn.text+"?",
                    turn.today,state,null,memory.now())));
        }
        if((ExpenseCommandParser.reportScope(turn.f)==ReportScope.INCOME || ExpenseCategory.query(turn.f)
                || ExpenseReportPatterns.THU_CHI_TONG_TIEN.matcher(turn.f).matches())
                && !MoneyIntent.money(turn.f) && !turn.f.contains(ExpenseWords.CHUYEN)) {
            var scope=ExpenseCommandParser.reportScope(turn.f);
            try { return Decision.of(Optional.ofNullable(summary(turn.uid,null,turn.f,turn.today,scope,new FinanceContext()))); }
            catch(DateTimeException | IllegalArgumentException ex) { return Decision.of(Optional.of(ExpenseReportMessages.KIEM_TRA_LAI_KHOANG_NGAY)); }
        }
        if(MoneyIntent.money(turn.f) || ExpenseReportPatterns.TRA_NO_SO_KHOAN.matcher(turn.f).matches())
            return Decision.of(Optional.of(ExpenseReportMessages.HOI_DAP_CHI_TRA_CUU));
        return Decision.of(Optional.empty());
    }

    @Override
    public String summary(long uid, SpendingTrip trip, String f, LocalDate today, ReportScope scope,FinanceContext state) {
        return summaries.summary(uid, trip, f, today, scope, state);
    }

}
