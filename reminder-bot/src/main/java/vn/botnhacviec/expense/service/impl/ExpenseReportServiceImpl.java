package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.utils.DebtLanguage;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseCommandParserPatterns;
import vn.botnhacviec.expense.constants.ExpenseReportMessages;
import vn.botnhacviec.expense.constants.ExpenseReportPatterns;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.constants.ReportScope;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.ExpenseRow;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.dto.WebReportKey;
import vn.botnhacviec.expense.dto.WebReportState;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseReportServiceImpl implements ExpenseReportService {

    private final FinanceContextService memory;
    private final java.util.concurrent.ConcurrentHashMap<WebReportKey,WebReportState> webReports=new java.util.concurrent.ConcurrentHashMap<>();
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final WalletService wallets;
    private final MoneyPlanService plans;
    private final TimeProvider time;
    private final DebtConversationService debts;
    private final BudgetService budgets;
    private final NoteService notes;
    private final ExpenseEntryEditService actions;
    private final DebtLedgerService ledger;

    public ExpenseReportServiceImpl(
            FinanceContextService memory,
            JdbcTemplate db,
            CryptoService crypto,
            WalletService wallets,
            MoneyPlanService plans,
            TimeProvider time,
            DebtConversationService debts,
            BudgetService budgets,
            NoteService notes,
            ExpenseEntryEditService actions,
            DebtLedgerService ledger) {
        this.memory = memory;
        this.db = db;
        this.crypto = crypto;
        this.wallets = wallets;
        this.plans = plans;
        this.time = time;
        this.debts = debts;
        this.budgets = budgets;
        this.notes = notes;
        this.actions = actions;
        this.ledger = ledger;
    }

    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 300000)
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
        return db.queryForList("select id from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 1",
                Long.class,uid,java.sql.Date.valueOf(span[0]),java.sql.Date.valueOf(span[1])).stream().findFirst();
    }

    @Override
    @Transactional(readOnly=true)
    public String largest(long uid,String period,LocalDate today) {
        LocalDate[] span=span(period,today);
        var rows=db.query("select id,label_enc,amount,is_income,spent_on from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 3",
                (rs,i)->new EntryView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),false,rs.getDate(5).toLocalDate()),uid,java.sql.Date.valueOf(span[0]),java.sql.Date.valueOf(span[1]));
        if(rows.isEmpty()) return ExpenseReportMessages.CHUA_CO_KHOAN_CHI_NAO.formatted(period);
        var out=new StringBuilder(ExpenseReportMessages.KHOAN_CHI_LON_NHAT.formatted(period));
        for(var r:rows) out.append("\n• ").append(r.label()).append(" · ").append(money(r.amount())).append(" · ").append(DAY.format(r.day())).append(" (#").append(r.id()).append(")");
        return out.append(ExpenseReportMessages.XEM_THEO_NHOM_TONG_CHI).append(period).append("”.").toString();
    }

    @Override
    @Transactional(readOnly=true)
    public String average(long uid,LocalDate today) {
        LocalDate first=today.withDayOfMonth(1);
        long total=db.queryForObject("select coalesce(sum(case when refund_of is null then amount else -amount end),0) from spending_entry where user_id=? and is_income=false and spent_on between ? and ?",
                Long.class,uid,java.sql.Date.valueOf(first),java.sql.Date.valueOf(today));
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
            webReports.put(key,new WebReportState(scope,ExpenseCommandParser.reportFilter(scope,query),ExpenseCommandParser.period(query),memory.now()+900));
        }
        return result;
    }

    @Override
    @Transactional(readOnly=true)
    public Optional<String> ask(AppUser user,String text) {
        String f=ExpenseCommandParser.reportLanguage(ExpenseReportPatterns.WEB_ASK_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip());
        if(ChatLanguage.password(text)) return Optional.empty();
        long uid=user.getId();
        if(ExpenseReportPatterns.DANH_SACH_VI_SO.matcher(f).matches()) return Optional.of(wallets.show(uid));
        if(ExpenseReportPatterns.LICH_SU_UNG_HO.matcher(f).matches()) return Optional.of(plans.history(uid,f.contains("chuyen vi")));
        LocalDate today=time.nowIn(user.zone()).toLocalDate();
        String paymentReport=debts.paymentReport(uid,f,today);
        if(paymentReport!=null) return Optional.of(paymentReport);
        String alias=DebtLanguage.queryAlias(f);
        if(alias!=null) return Optional.ofNullable(debts.handle(uid,alias+"?",today,new FinanceContextService.State(),null,memory.now()));
        var debtQuery=DebtLanguage.parse(ExpenseReportPatterns.WEB_ASK_PATTERN.matcher(TextNormalizer.nfc(text.strip())).replaceFirst("").strip());
        if(debtQuery!=null && (debtQuery.kind()==DebtLanguage.Kind.ASK_DUE || debtQuery.kind()==DebtLanguage.Kind.ASK_OWE))
            return Optional.ofNullable(debts.handle(uid,debtQuery.canonical()+"?",today,new FinanceContextService.State(),null,memory.now()));
        if(ExpenseReportPatterns.CONG_NO_HAI_CHIEU.matcher(f).matches())
            return Optional.ofNullable(debts.handle(uid,text,today,new FinanceContextService.State(),null,memory.now()));
        if(ExpenseReportPatterns.NGAN_SACH_HAN_MUC.matcher(f).matches() && !MoneyIntent.money(f))
            return Optional.ofNullable(budgets.handle(uid,text+"?",today,new FinanceContextService.State(),null,memory.now()));
        if(ExpenseReportPatterns.TOI_MINH_DANG_CON.matcher(f).matches()
                && !MoneyIntent.money(f)) {
            var state=new FinanceContextService.State();
            return Optional.ofNullable(debts.handle(uid,f.startsWith("lich su")?text:text+"?",today,state,null,memory.now()));
        }
        if((ExpenseCommandParser.reportScope(f)==ReportScope.INCOME || ExpenseCategory.query(f) || ExpenseReportPatterns.THU_CHI_TONG_TIEN.matcher(f).matches())
                && !MoneyIntent.money(f) && !f.contains("chuyen")) {
            var scope=ExpenseCommandParser.reportScope(f);
            try { return Optional.ofNullable(summary(uid,null,f,today,scope,new FinanceContextService.State())); }
            catch(DateTimeException | IllegalArgumentException ex) { return Optional.of(ExpenseReportMessages.KIEM_TRA_LAI_KHOANG_NGAY); }
        }
        if(MoneyIntent.money(f) || ExpenseReportPatterns.TRA_NO_SO_KHOAN.matcher(f).matches())
            return Optional.of(ExpenseReportMessages.HOI_DAP_CHI_TRA_CUU);
        return Optional.empty();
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
        var phrase=Pattern.compile("\\b"+Pattern.quote(bill.group(1))+"\\b");
        return notes.all(uid).stream().anyMatch(n->phrase.matcher(ChatLanguage.fold(n.fullText())).find());
    }

    @Override
    public String summary(long uid, SpendingTrip trip, String f, LocalDate today, ReportScope scope,FinanceContextService.State state) {
        var pair = ExpenseCommandParserPatterns.MONTH_PAIR.matcher(f);
        YearMonth firstMonth = null, lastMonth = null;
        if (pair.find()) {
            int year = pair.group(3)==null ? today.getYear() : Integer.parseInt(pair.group(3));
            firstMonth = YearMonth.of(year, Integer.parseInt(pair.group(1)));
            lastMonth = YearMonth.of(year, Integer.parseInt(pair.group(2)));
            if (firstMonth.isAfter(lastMonth)) return ExpenseReportMessages.HAY_GHI_THANG_TRUOC_ROI;
            f = pair.replaceFirst("").strip();
        }
        DateRange range = reportRange(f, today);
        LocalDate day = range == null ? day(f, today) : null;
        YearMonth month = month(f, today);
        if (firstMonth != null) {
            if (range!=null || day!=null || month!=null) return ExpenseReportMessages.BAN_CHON_MOT_KHOANG_THANG;
            range = new DateRange(firstMonth.atDay(1), lastMonth.atEndOfMonth());
        }
        if (range == null && day == null && month == null && ExpenseReportPatterns.TUAN_NAM_NAY_TRUOC.matcher(f).matches())
            return ExpenseReportMessages.BAN_CHON_NGAY_HOAC_THANG;
        if ((range != null || day != null) && month != null) return ExpenseReportMessages.BAN_CHON_KHOANG_NGAY_HOAC;
        LocalDate from = range != null ? range.start() : day != null ? day : month == null ? null : month.atDay(1);
        LocalDate to = range != null ? range.end().plusDays(1) : day != null ? day.plusDays(1) : month == null ? null : month.plusMonths(1).atDay(1);
        String sql = "select id,spent_on,case when refund_of is null then amount else -amount end,label_enc,is_income,revision,category_override from spending_entry where user_id=?";
        List<Object> args = new ArrayList<>();
        args.add(uid);
        if (scope != ReportScope.BOTH) {
            sql += " and is_income=?";
            args.add(scope == ReportScope.INCOME);
        }
        if (trip != null) { sql += " and trip_id=?"; args.add(trip.id()); }
        if (from != null) {
            sql += " and spent_on>=? and spent_on<?";
            args.add(java.sql.Date.valueOf(from));
            args.add(java.sql.Date.valueOf(to));
        }
        var rows = db.query(sql + " order by spent_on desc,id desc", (rs, i) -> new ExpenseRow(rs.getLong(1),
                rs.getDate(2).toLocalDate(), rs.getLong(3), rs.getString(4), rs.getBoolean(5),rs.getLong(6),rs.getString(7)), args.toArray());
        var result = new StringBuilder(ExpenseReportMessages.SUMMARY_TEXT).append(trip == null ? ExpenseReportMessages.TAT_CA_GIAO_DICH : name(trip));
        var source = scope == ReportScope.INCOME ? IncomeSource.find(f) : null;
        if (source != null) {
            rows = rows.stream().filter(r -> source.title.equals(IncomeSource.category(crypto.decryptText(r.label())))).toList();
            result.append(" · ").append(source.title);
        }
        var filter = scope == ReportScope.EXPENSE ? ExpenseCommandParser.expenseFilter(f) : null;
        var expenseGroups = new TreeMap<String,Long>();
        var expenseItems = new TreeMap<String,TreeMap<String,Long>>();
        if (scope != ReportScope.INCOME) {
            var parts = actions.parts(uid);
            var selected = new ArrayList<ExpenseRow>();
            for (var row : rows) {
                if (row.income()) continue;
                var items = parts.get(row.id());
                if (items == null) {
                    var tag = ExpenseCategory.classify(crypto.decryptText(row.label()),row.category());
                    if (filter != null && !filter.includes(tag)) continue;
                    addExpense(expenseGroups,expenseItems,tag,row.amount());
                    if (filter != null) selected.add(row);
                } else for (var part : items) {
                    var tag = ExpenseCategory.classify(part.label(),part.category());
                    if (filter != null && !filter.includes(tag)) continue;
                    addExpense(expenseGroups,expenseItems,tag,part.amount());
                    if (filter != null) selected.add(new ExpenseRow(row.id(),row.day(),part.amount(),
                            crypto.encryptText(part.label()),false,row.revision(),part.category()));
                }
            }
            // Keep the original invoice count and totals unless filtering individual parts.
            if (filter != null) {
                rows = selected;
                result.append(" · ").append(filter.display());
            }
        }
        if (scope==ReportScope.EXPENSE && rows.isEmpty() && savedBill(uid,f)) return null;
        if (range != null) result.append(" · ").append(DAY.format(range.start())).append(" – ").append(DAY.format(range.end()));
        else result.append(day != null ? " · " + DAY.format(day) : month != null ? " · " + MONTH.format(month) : ExpenseReportMessages.TOAN_KY);
        boolean byMonth = firstMonth != null || f.contains("theo thang") || from == null && !f.contains("theo ngay") && trip == null;
        boolean detail = day != null || f.contains("chi tiet") || (source != null || filter != null) && !f.contains("theo ");
        var sources = new TreeMap<String, Long>();
        var groups = new TreeMap<LocalDate, Long>();
        var receipts = new TreeMap<LocalDate, Long>();
        var costs = new TreeMap<LocalDate, Long>();
        long income = 0, expense = 0;
        for (ExpenseRow row : rows) {
            if (row.income() && source == null)
                sources.merge(IncomeSource.category(crypto.decryptText(row.label())), row.amount(), Math::addExact);
            long signed = scope == ReportScope.BOTH && !row.income() ? -row.amount() : row.amount();
            LocalDate key = byMonth ? row.day().withDayOfMonth(1) : row.day();
            groups.merge(key, signed, Math::addExact);
            if (scope == ReportScope.BOTH) (row.income() ? receipts : costs).merge(key, row.amount(), Math::addExact);
            if (row.income()) income = Math.addExact(income, row.amount());
            else expense = Math.addExact(expense, row.amount());
        }
        if (scope != ReportScope.EXPENSE) result.append(ExpenseReportMessages.TONG_THU).append(money(income));
        if (scope != ReportScope.INCOME) {
            result.append(ExpenseReportMessages.TONG_CHI).append(money(expense));
            long returned=-rows.stream().filter(r->r.amount()<0).mapToLong(ExpenseRow::amount).sum();
            if(returned>0) result.append(ExpenseReportMessages.GOC).append(money(expense+returned)).append(ExpenseReportMessages.HOAN).append(money(returned)).append(")");
        }
        if (scope == ReportScope.BOTH) result.append(ExpenseReportMessages.CHENH_LECH_THU_CHI).append(money(income - expense));
        result.append(" · ").append(rows.size()).append(ExpenseReportMessages.KHOAN);
        if (!sources.isEmpty()) {
            result.append(ExpenseReportMessages.THU_THEO_NGUON);
            sources.forEach((name,total) -> result.append("\n• ").append(name).append(" · ").append(money(total)));
        }
        if (!expenseGroups.isEmpty() && (filter == null || filter.detail().isEmpty())) {
            result.append(ExpenseReportMessages.CHI_THEO_DANH_MUC);
            for (var entry : expenseGroups.entrySet()) {
                result.append("\n• ").append(entry.getKey()).append(" · ").append(money(entry.getValue()));
                if (filter != null || f.contains("theo danh muc") || f.contains("theo nhom")) {
                    for (var item : expenseItems.get(entry.getKey()).entrySet()) {
                        result.append("\n  – ").append(item.getKey()).append(" · ").append(money(item.getValue()));
                    }
                }
            }
        }
        if (detail && firstMonth != null) {
            for (YearMonth m = firstMonth; !m.isAfter(lastMonth); m=m.plusMonths(1))
                result.append("\n").append(MONTH.format(m)).append(" · ").append(money(groups.getOrDefault(m.atDay(1),0L)));
        }
        if (scope == ReportScope.BOTH) result.append(ExpenseReportMessages.CHI_TINH_KHOAN_DA_GHI);
        state.shown=detail?rows.stream().limit(30).map(r->new FinanceContextService.Ref(r.id(),r.revision())).toList():List.of();
        long advanced=wallets.advanced(uid,trip==null?null:trip.id(),from,to);
        if(advanced>0 && scope!=ReportScope.INCOME && filter==null) result.append(ExpenseReportMessages.UNG_HO).append(money(advanced));
        if(trip==null && (scope==ReportScope.BOTH || f.contains("tien ra"))) { 
            long paid=ledger.repayments(uid,from,to);
            long collected=ledger.principal(uid,from,to,true);
            if(collected!=0) result.append(ExpenseReportMessages.THU_HOI_NO).append(money(collected)).append(ExpenseReportMessages.TACH_KHOI_THU_NHAP);
            result.append(ExpenseReportMessages.TRA_NO_GOC).append(money(paid)).append(ExpenseReportMessages.TONG_TIEN_RA).append(money(expense+paid+advanced));
        }
        if (detail) {
            for (ExpenseRow row : rows) {
                if (result.length() > 3400) { result.append(ExpenseReportMessages.CON_KHOAN_KHAC_TONG_DA); break; }
                result.append("\n#").append(row.id()).append(" · ").append(DAY.format(row.day())).append(" · ")
                        .append(crypto.decryptText(row.label())).append(row.income() ? " · +" : row.amount()<0?ExpenseReportMessages.HOAN_2:" · −").append(money(Math.abs(row.amount())));
            }
        } else {
            for (var group : groups.descendingMap().entrySet()) {
                if (result.length() > 3500) { result.append(ExpenseReportMessages.CON_KY_KHAC_TONG_DA); break; }
                result.append("\n").append((byMonth ? MONTH : DAY).format(group.getKey()));
                if (scope == ReportScope.BOTH) {
                    result.append(" · Thu ").append(money(receipts.getOrDefault(group.getKey(), 0L)))
                            .append(" · Chi ").append(money(costs.getOrDefault(group.getKey(), 0L)));
                } else result.append(" · ").append(money(group.getValue()));
            }
        }
        return result.toString();
    }
}
