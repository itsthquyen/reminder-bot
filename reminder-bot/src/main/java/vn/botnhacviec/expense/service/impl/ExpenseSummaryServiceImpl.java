package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCommandParserPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseReportMessages;
import vn.botnhacviec.expense.constants.ExpenseReportPatterns;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.repository.ExpenseReportRepository;
import vn.botnhacviec.expense.service.ExpenseSummaryService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.constants.ReportScope;
import vn.botnhacviec.ledger.dto.EntryReference;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.repository.EntryPartRepository;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.wallet.service.WalletService;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseSummaryServiceImpl implements ExpenseSummaryService {

    private final ExpenseReportRepository repository;
    private final CryptoService crypto;
    private final WalletService wallets;
    private final NoteService notes;
    private final EntryPartRepository entryParts;
    private final DebtLedgerService ledger;

    public ExpenseSummaryServiceImpl(ExpenseReportRepository repository, CryptoService crypto, WalletService wallets,
            NoteService notes, EntryPartRepository entryParts, DebtLedgerService ledger) {
        this.repository = repository;
        this.crypto = crypto;
        this.wallets = wallets;
        this.notes = notes;
        this.entryParts = entryParts;
        this.ledger = ledger;
    }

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
        sum.to = sum.range != null ? sum.range.end().plusDays(1) : sum.day != null ? sum.day.plusDays(1) : sum.month == null ? null
                : sum.month.plusMonths(1).atDay(1);
        Boolean onlyIncome = sum.scope == ReportScope.BOTH ? null : sum.scope == ReportScope.INCOME;
        sum.rows = repository.findReportRows(sum.uid, onlyIncome, sum.trip == null ? null : sum.trip.id(), sum.from, sum.to);
        sum.result = new StringBuilder(ExpenseReportMessages.SUMMARY_MARK)
                .append(sum.trip == null ? ExpenseReportMessages.TAT_CA_GIAO_DICH : sum.trip.display());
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
        else sum.result.append(sum.day != null ? " · " + DAY.format(sum.day) : sum.month != null ? " · " + MONTH.format(sum.month)
                : ExpenseReportMessages.TOAN_KY);
        sum.byMonth = sum.firstMonth != null || sum.f.contains(ExpenseWords.THEO_THANG) || sum.from == null
                && !sum.f.contains(ExpenseWords.THEO_NGAY) && sum.trip == null;
        sum.detail = sum.day != null || sum.f.contains(ExpenseWords.CHI_TIET) || (sum.source != null || sum.filter != null)
                && !sum.f.contains(ExpenseWords.THEO_);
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
            if(returned>0) sum.result.append(ExpenseReportMessages.GOC).append(money(sum.expense+returned))
                    .append(ExpenseReportMessages.HOAN).append(money(returned)).append(")");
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
            sum.result.append(ExpenseReportMessages.TRA_NO_GOC).append(money(paid)).append(ExpenseReportMessages.TONG_TIEN_RA)
                    .append(money(sum.expense+paid+advanced));
        }
        return Decision.next();
    }

    /** Liệt kê từng khoản hoặc từng kỳ. */
    private Decision<String> writeLines(Summary sum) {
        if (sum.detail) {
            for (ExpenseRow row : sum.rows) {
                if (sum.result.length() > 3400) { sum.result.append(ExpenseReportMessages.CON_KHOAN_KHAC_TONG_DA); break; }
                sum.result.append("\n#").append(row.id()).append(" · ").append(DAY.format(row.day())).append(" · ")
                        .append(crypto.decryptText(row.label()))
                                .append(row.income() ? " · +" : row.amount()<0?ExpenseReportMessages.HOAN_2:" · −")
                                .append(money(Math.abs(row.amount())));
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
