package vn.botnhacviec.expense.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.expense.constants.ExpenseCommandParserPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseReportMessages;
import vn.botnhacviec.expense.constants.ExpenseReportPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.dto.WebReportKey;
import vn.botnhacviec.expense.dto.WebReportState;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.constants.ReportScope;
import vn.botnhacviec.ledger.dto.EntryReference;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.repository.EntryPartRepository;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;

import java.sql.Date;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseReportServiceImpl implements ExpenseReportService {

    private final FinanceContextService memory;
    private final ConcurrentHashMap<WebReportKey,WebReportState> webReports=new ConcurrentHashMap<>();
    private final ExpenseReportRepository repository;
    private final CryptoService crypto;
    private final WalletService wallets;
    private final MoneyPlanService plans;
    private final TimeProvider time;
    private final DebtConversationService debts;
    private final BudgetService budgets;
    private final NoteService notes;
    private final EntryPartRepository entryParts;
    private final DebtLedgerService ledger;

    public ExpenseReportServiceImpl(
            FinanceContextService memory,
            ExpenseReportRepository repository,
            CryptoService crypto,
            WalletService wallets,
            MoneyPlanService plans,
            TimeProvider time,
            DebtConversationService debts,
            BudgetService budgets,
            NoteService notes,
            EntryPartRepository entryParts,
            DebtLedgerService ledger) {
        this.memory = memory;
        this.repository = repository;
        this.crypto = crypto;
        this.wallets = wallets;
        this.plans = plans;
        this.time = time;
        this.debts = debts;
        this.budgets = budgets;
        this.notes = notes;
        this.entryParts = entryParts;
        this.ledger = ledger;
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
        for(var r:rows) out.append("\n• ").append(r.label()).append(" · ").append(money(r.amount())).append(" · ").append(DAY.format(r.day())).append(" (#").append(r.id()).append(")");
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
        String f=ExpenseCommandParser.reportLanguage(ExpenseReportPatterns.WEB_ASK_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip());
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
        if(result.isPresent() && result.get().startsWith(ExpenseReportMessages.WEB_ASK_TEXT)) {
            String query=ExpenseCommandParser.reportLanguage(ChatLanguage.fold(text));
            var scope=ExpenseCommandParser.reportScope(query);
            webReports.put(key,new WebReportState(scope,ExpenseCommandParser.reportFilter(scope,query),ExpenseCommandParser.period(query),memory.now()+TalkTimeouts.CONTEXT_SECONDS));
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
        turn.f=ExpenseCommandParser.reportLanguage(ExpenseReportPatterns.WEB_ASK_PATTERN.matcher(ChatLanguage.fold(turn.text)).replaceFirst("").strip());
        if(ChatLanguage.password(turn.text)) return Decision.of(Optional.empty());
        turn.uid=turn.user.getId();
        if(ExpenseReportPatterns.DANH_SACH_VI_SO.matcher(turn.f).matches()) return Decision.of(Optional.of(wallets.show(turn.uid)));
        if(ExpenseReportPatterns.LICH_SU_UNG_HO.matcher(turn.f).matches()) return Decision.of(Optional.of(plans.history(turn.uid,turn.f.contains(ExpenseWords.CHUYEN_VI))));
        turn.today=time.nowIn(turn.user.zone()).toLocalDate();
        String paymentReport=debts.paymentReport(turn.uid,turn.f,turn.today);
        if(paymentReport!=null) return Decision.of(Optional.of(paymentReport));
        String alias=DebtLanguage.queryAlias(turn.f);
        if(alias!=null) return Decision.of(Optional.ofNullable(debts.handle(turn.uid,alias+"?",turn.today,new FinanceContext(),null,memory.now())));
        var debtQuery=DebtLanguage.parse(ExpenseReportPatterns.WEB_ASK_PATTERN.matcher(TextNormalizer.nfc(turn.text.strip())).replaceFirst("").strip());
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
            return Decision.of(Optional.ofNullable(debts.handle(turn.uid,turn.f.startsWith(ExpenseWords.LICH_SU)?turn.text:turn.text+"?",turn.today,state,null,memory.now())));
        }
        if((ExpenseCommandParser.reportScope(turn.f)==ReportScope.INCOME || ExpenseCategory.query(turn.f) || ExpenseReportPatterns.THU_CHI_TONG_TIEN.matcher(turn.f).matches())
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
    public String name(SpendingTrip trip) { return trip.title() + " (#" + trip.id() + ")"; }

    private static void addExpense(TreeMap<String,Long> groups, TreeMap<String,TreeMap<String,Long>> items,
                                   ExpenseCategory category, long amount) {
        groups.merge(category.group(),amount,Math::addExact);
        items.computeIfAbsent(category.group(), ignored -> new TreeMap<>())
                .merge(category.detail().isEmpty() ? ExpenseReportMessages.KHAC : category.detail(), amount,Math::addExact);
    }

    // A question about a bill may refer to a saved document instead of a posted expense.
    private boolean savedBill(long uid, String f) {
        var bill=ExpenseReportPatterns.TIEN_DIEN_NUOC_MANG.matcher(f);
        if(!bill.matches()) return false;
        var phrase=ExpenseReportPatterns.word(bill.group(1));
        return notes.all(uid).stream().anyMatch(n->phrase.matcher(ChatLanguage.fold(n.fullText())).find());
    }

    @Override
    public String summary(long uid, SpendingTrip trip, String f, LocalDate today, ReportScope scope,FinanceContext state) {
        return Decision.firstOf(new Summary(uid, trip, f, today, scope, state), null,
                this::readPeriod, this::readRows, this::groupByCategory, this::writePeriod, this::addUp, this::writeTotals, this::writeGroups,
                this::writeNotes, this::writeLines);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class Summary {
        private final long uid;
        private final SpendingTrip trip;
        private String f;
        private final LocalDate today;
        private final ReportScope scope;
        private final FinanceContext state;
        private YearMonth firstMonth;
        private YearMonth lastMonth;
        private DateRange range;
        private LocalDate day;
        private YearMonth month;
        private LocalDate from;
        private LocalDate to;
        private List<ExpenseRow> rows;
        private StringBuilder result;
        private IncomeSource source;
        private ExpenseCategory filter;
        private TreeMap<String, Long> expenseGroups;
        private TreeMap<String, TreeMap<String, Long>> expenseItems;
        private boolean byMonth;
        private boolean detail;
        private TreeMap<String, Long> sources;
        private TreeMap<LocalDate, Long> groups;
        private TreeMap<LocalDate, Long> receipts;
        private TreeMap<LocalDate, Long> costs;
        private long income;
        private long expense;

        private Summary(long uid, SpendingTrip trip, String f, LocalDate today, ReportScope scope, FinanceContext state) {
            this.uid = uid;
            this.trip = trip;
            this.f = f;
            this.today = today;
            this.scope = scope;
            this.state = state;
        }
    }

    /** Đọc kỳ báo cáo: khoảng tháng, khoảng ngày, một ngày hoặc một tháng. */
    private Decision<String> readPeriod(Summary sum) {
        var pair = ExpenseCommandParserPatterns.MONTH_PAIR.matcher(sum.f);
        sum.firstMonth = null;
        sum.lastMonth = null;
        if (pair.find()) {
            int year = pair.group(3)==null ? sum.today.getYear() : Integer.parseInt(pair.group(3));
            sum.firstMonth = YearMonth.of(year, Integer.parseInt(pair.group(1)));
            sum.lastMonth = YearMonth.of(year, Integer.parseInt(pair.group(2)));
            if (sum.firstMonth.isAfter(sum.lastMonth)) return Decision.of(ExpenseReportMessages.HAY_GHI_THANG_TRUOC_ROI);
            sum.f = pair.replaceFirst("").strip();
        }
        sum.range = reportRange(sum.f, sum.today);
        sum.day = sum.range == null ? day(sum.f, sum.today) : null;
        sum.month = month(sum.f, sum.today);
        if (sum.firstMonth != null) {
            if (sum.range!=null || sum.day!=null || sum.month!=null) return Decision.of(ExpenseReportMessages.BAN_CHON_MOT_KHOANG_THANG);
            sum.range = new DateRange(sum.firstMonth.atDay(1), sum.lastMonth.atEndOfMonth());
        }
        if (sum.range == null && sum.day == null && sum.month == null && ExpenseReportPatterns.TUAN_NAM_NAY_TRUOC.matcher(sum.f).matches())
            return Decision.of(ExpenseReportMessages.BAN_CHON_NGAY_HOAC_THANG);
        if ((sum.range != null || sum.day != null) && sum.month != null) return Decision.of(ExpenseReportMessages.BAN_CHON_KHOANG_NGAY_HOAC);
        return Decision.next();
    }

    /** Lấy các khoản trong kỳ, lọc theo nguồn thu nếu có hỏi. */
    private Decision<String> readRows(Summary sum) {
        sum.from = sum.range != null ? sum.range.start() : sum.day != null ? sum.day : sum.month == null ? null : sum.month.atDay(1);
        sum.to = sum.range != null ? sum.range.end().plusDays(1) : sum.day != null ? sum.day.plusDays(1) : sum.month == null ? null : sum.month.plusMonths(1).atDay(1);
        Boolean onlyIncome = sum.scope == ReportScope.BOTH ? null : sum.scope == ReportScope.INCOME;
        sum.rows = repository.findReportRows(sum.uid, onlyIncome, sum.trip == null ? null : sum.trip.id(), sum.from, sum.to);
        sum.result = new StringBuilder(ExpenseReportMessages.SUMMARY_TEXT).append(sum.trip == null ? ExpenseReportMessages.TAT_CA_GIAO_DICH : name(sum.trip));
        sum.source = sum.scope == ReportScope.INCOME ? IncomeSource.find(sum.f) : null;
        if (sum.source != null) {
            sum.rows = sum.rows.stream().filter(r -> sum.source.title.equals(IncomeSource.category(crypto.decryptText(r.label())))).toList();
            sum.result.append(" · ").append(sum.source.title);
        }
        return Decision.next();
    }

    /** Lọc và cộng theo danh mục chi, kể cả các phần đã tách. */
    private Decision<String> groupByCategory(Summary sum) {
        sum.filter = sum.scope == ReportScope.EXPENSE ? ExpenseCommandParser.expenseFilter(sum.f) : null;
        sum.expenseGroups = new TreeMap<String,Long>();
        sum.expenseItems = new TreeMap<String,TreeMap<String,Long>>();
        if (sum.scope != ReportScope.INCOME) {
            var parts = entryParts.partsOf(sum.uid);
            var selected = new ArrayList<ExpenseRow>();
            for (var row : sum.rows) {
                if (row.income()) continue;
                var items = parts.get(row.id());
                if (items == null) {
                    var tag = ExpenseCategory.classify(crypto.decryptText(row.label()),row.category());
                    if (sum.filter != null && !sum.filter.includes(tag)) continue;
                    addExpense(sum.expenseGroups,sum.expenseItems,tag,row.amount());
                    if (sum.filter != null) selected.add(row);
                } else for (var part : items) {
                    var tag = ExpenseCategory.classify(part.label(),part.category());
                    if (sum.filter != null && !sum.filter.includes(tag)) continue;
                    addExpense(sum.expenseGroups,sum.expenseItems,tag,part.amount());
                    if (sum.filter != null) selected.add(new ExpenseRow(row.id(),row.day(),part.amount(),
                            crypto.encryptText(part.label()),false,row.revision(),part.category()));
                }
            }
            // Keep the original invoice count and totals unless filtering individual parts.
            if (sum.filter != null) {
                sum.rows = selected;
                sum.result.append(" · ").append(sum.filter.display());
            }
        }
        return Decision.next();
    }

    /** Dòng ghi kỳ báo cáo, và chọn cách bày: từng khoản, theo ngày hay theo tháng. */
    private Decision<String> writePeriod(Summary sum) {
        if (sum.scope==ReportScope.EXPENSE && sum.rows.isEmpty() && savedBill(sum.uid,sum.f)) return Decision.of(null);
        if (sum.range != null) sum.result.append(" · ").append(DAY.format(sum.range.start())).append(" – ").append(DAY.format(sum.range.end()));
        else sum.result.append(sum.day != null ? " · " + DAY.format(sum.day) : sum.month != null ? " · " + MONTH.format(sum.month) : ExpenseReportMessages.TOAN_KY);
        sum.byMonth = sum.firstMonth != null || sum.f.contains(ExpenseWords.THEO_THANG) || sum.from == null && !sum.f.contains(ExpenseWords.THEO_NGAY) && sum.trip == null;
        sum.detail = sum.day != null || sum.f.contains(ExpenseWords.CHI_TIET) || (sum.source != null || sum.filter != null) && !sum.f.contains(ExpenseWords.THEO_);
        return Decision.next();
    }

    /** Cộng thu, chi theo ngày, tháng và theo nguồn. */
    private Decision<String> addUp(Summary sum) {
        sum.sources = new TreeMap<String, Long>();
        sum.groups = new TreeMap<LocalDate, Long>();
        sum.receipts = new TreeMap<LocalDate, Long>();
        sum.costs = new TreeMap<LocalDate, Long>();
        sum.income = 0;
        sum.expense = 0;
        for (ExpenseRow row : sum.rows) {
            if (row.income() && sum.source == null)
                sum.sources.merge(IncomeSource.category(crypto.decryptText(row.label())), row.amount(), Math::addExact);
            long signed = sum.scope == ReportScope.BOTH && !row.income() ? -row.amount() : row.amount();
            LocalDate key = sum.byMonth ? row.day().withDayOfMonth(1) : row.day();
            sum.groups.merge(key, signed, Math::addExact);
            if (sum.scope == ReportScope.BOTH) (row.income() ? sum.receipts : sum.costs).merge(key, row.amount(), Math::addExact);
            if (row.income()) sum.income = Math.addExact(sum.income, row.amount());
            else sum.expense = Math.addExact(sum.expense, row.amount());
        }
        return Decision.next();
    }

    /** Tổng thu, tổng chi, chênh lệch. */
    private Decision<String> writeTotals(Summary sum) {
        if (sum.scope != ReportScope.EXPENSE) sum.result.append(ExpenseReportMessages.TONG_THU).append(money(sum.income));
        if (sum.scope != ReportScope.INCOME) {
            sum.result.append(ExpenseReportMessages.TONG_CHI).append(money(sum.expense));
            long returned=-sum.rows.stream().filter(r->r.amount()<0).mapToLong(ExpenseRow::amount).sum();
            if(returned>0) sum.result.append(ExpenseReportMessages.GOC).append(money(sum.expense+returned)).append(ExpenseReportMessages.HOAN).append(money(returned)).append(")");
        }
        if (sum.scope == ReportScope.BOTH) sum.result.append(ExpenseReportMessages.CHENH_LECH_THU_CHI).append(money(sum.income - sum.expense));
        sum.result.append(" · ").append(sum.rows.size()).append(ExpenseReportMessages.KHOAN);
        return Decision.next();
    }

    /** Chia theo nguồn thu và danh mục chi. */
    private Decision<String> writeGroups(Summary sum) {
        if (!sum.sources.isEmpty()) {
            sum.result.append(ExpenseReportMessages.THU_THEO_NGUON);
            sum.sources.forEach((name,total) -> sum.result.append("\n• ").append(name).append(" · ").append(money(total)));
        }
        if (!sum.expenseGroups.isEmpty() && (sum.filter == null || sum.filter.detail().isEmpty())) {
            sum.result.append(ExpenseReportMessages.CHI_THEO_DANH_MUC);
            for (var entry : sum.expenseGroups.entrySet()) {
                sum.result.append("\n• ").append(entry.getKey()).append(" · ").append(money(entry.getValue()));
                if (sum.filter != null || sum.f.contains(ExpenseWords.THEO_DANH_MUC) || sum.f.contains(ExpenseWords.THEO_NHOM)) {
                    for (var item : sum.expenseItems.get(entry.getKey()).entrySet()) {
                        sum.result.append("\n  – ").append(item.getKey()).append(" · ").append(money(item.getValue()));
                    }
                }
            }
        }
        return Decision.next();
    }

    /** Ghi chú thêm: tiền ứng hộ, tiền ra khỏi ví. */
    private Decision<String> writeNotes(Summary sum) {
        if (sum.detail && sum.firstMonth != null) {
            for (YearMonth m = sum.firstMonth; !m.isAfter(sum.lastMonth); m=m.plusMonths(1))
                sum.result.append("\n").append(MONTH.format(m)).append(" · ").append(money(sum.groups.getOrDefault(m.atDay(1),0L)));
        }
        if (sum.scope == ReportScope.BOTH) sum.result.append(ExpenseReportMessages.CHI_TINH_KHOAN_DA_GHI);
        sum.state.shown=sum.detail?sum.rows.stream().limit(30).map(r->new EntryReference(r.id(),r.revision())).toList():List.of();
        long advanced=wallets.advanced(sum.uid,sum.trip==null?null:sum.trip.id(),sum.from,sum.to);
        if(advanced>0 && sum.scope!=ReportScope.INCOME && sum.filter==null) sum.result.append(ExpenseReportMessages.UNG_HO).append(money(advanced));
        if(sum.trip==null && (sum.scope==ReportScope.BOTH || sum.f.contains(ExpenseWords.TIEN_RA))) { 
            long paid=ledger.repayments(sum.uid,sum.from,sum.to);
            long collected=ledger.principal(sum.uid,sum.from,sum.to,true);
            if(collected!=0) sum.result.append(ExpenseReportMessages.THU_HOI_NO).append(money(collected)).append(ExpenseReportMessages.TACH_KHOI_THU_NHAP);
            sum.result.append(ExpenseReportMessages.TRA_NO_GOC).append(money(paid)).append(ExpenseReportMessages.TONG_TIEN_RA).append(money(sum.expense+paid+advanced));
        }
        return Decision.next();
    }

    /** Liệt kê từng khoản hoặc từng kỳ. */
    private Decision<String> writeLines(Summary sum) {
        if (sum.detail) {
            for (ExpenseRow row : sum.rows) {
                if (sum.result.length() > 3400) { sum.result.append(ExpenseReportMessages.CON_KHOAN_KHAC_TONG_DA); break; }
                sum.result.append("\n#").append(row.id()).append(" · ").append(DAY.format(row.day())).append(" · ")
                        .append(crypto.decryptText(row.label())).append(row.income() ? " · +" : row.amount()<0?ExpenseReportMessages.HOAN_2:" · −").append(money(Math.abs(row.amount())));
            }
        } else {
            for (var group : sum.groups.descendingMap().entrySet()) {
                if (sum.result.length() > ExpenseLimits.MAX_REPORT) { sum.result.append(ExpenseReportMessages.CON_KY_KHAC_TONG_DA); break; }
                sum.result.append("\n").append((sum.byMonth ? MONTH : DAY).format(group.getKey()));
                if (sum.scope == ReportScope.BOTH) {
                    sum.result.append(" · Thu ").append(money(sum.receipts.getOrDefault(group.getKey(), 0L)))
                            .append(" · Chi ").append(money(sum.costs.getOrDefault(group.getKey(), 0L)));
                } else sum.result.append(" · ").append(money(group.getValue()));
            }
        }
        return Decision.of(sum.result.toString());
    }
}
