package vn.botnhacviec.expense.rest;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.FinanceApiMessages;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.expense.utils.XlsxWriter;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.wallet.service.WalletService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import javax.sql.DataSource;

@RestController
@RequestMapping("/api/app/finance")
public class FinanceController {
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final AccountGuardService guard;
    private final TimeProvider time;
    private final UserService users;
    private final ExpenseEntryEditService actions;
    private final FinancePolicyService policy;
    private final BudgetService budgets;
    private final WalletService wallets;
    private final DebtLedgerService ledger;

    public FinanceController(DataSource source, CryptoService crypto, AccountGuardService guard, TimeProvider time, UserService users, ExpenseEntryEditService actions, DebtLedgerService ledger,FinancePolicyService policy,BudgetService budgets,WalletService wallets) {
        this.wallets=wallets;
        this.budgets=budgets;
        this.policy=policy;
        this.actions=actions;
        this.ledger=ledger;
        db = new JdbcTemplate(source);
        this.crypto = crypto;
        this.guard = guard;
        this.time = time;
        this.users = users;
    }

    public record Trip(long id, String title, boolean active) {}
    public record Input(String label, BigDecimal amount, LocalDate day, Boolean income, Long tripId, Long revision,Long walletId) {}
    public record Entry(long id, String label, long amount, LocalDate day, boolean income, Long tripId, String category, long revision,
                        Long refundOf, Long walletId, boolean linked, List<ExpenseEntryEditService.Part> parts) {
        public String getSubcategory() {
            return income || !parts.isEmpty() ? "" : ExpenseCategory.classify(label,category).detail();
        }
    }
    public record Report(LocalDate today, LocalDate from, LocalDate to, long income, long expense,
                         long repayments, long collections,long advanced,List<WalletService.Wallet> wallets,List<BudgetService.Limit> budgets, List<Trip> trips, List<Entry> entries) {
        public List<String> getExpenseCategories() { return ExpenseCategory.GROUPS; }
    }

    private LocalDate today(long uid) {
        return time.nowIn(users.find(uid).orElseThrow(() -> ApiException.notFound(FinanceApiMessages.KHONG_CO_TAI_KHOAN)).zone()).toLocalDate();
    }

    @GetMapping
    @Transactional(readOnly=true)
    public Report report(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,
                         @RequestParam(required=false) LocalDate from, @RequestParam(required=false) LocalDate to,
                         @RequestParam(required=false) Long trip) {
        LocalDate today = today(uid);
        if (from == null) from = today.withDayOfMonth(1);
        if (to == null) to = today;
        if (from.isAfter(to) || from.getYear()<1 || to.getYear()>9999)
            throw ApiException.badRequest(FinanceApiMessages.KIEM_TRA_NGAY_DAU_VA);
        var trips = db.query("select id,title_enc,active from spending_trip where user_id=? order by active desc,id desc",
                (rs,i) -> new Trip(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getBoolean(3)),uid);
        if (trip != null && trip != 0 && trips.stream().noneMatch(t -> t.id()==trip))
            throw ApiException.notFound(FinanceApiMessages.KHONG_CO_CHUYEN_NAY);
        var args = new java.util.ArrayList<Object>(List.of(uid,java.sql.Date.valueOf(from),java.sql.Date.valueOf(to)));
        var parts=actions.parts(uid);
        String sql = "select id,label_enc,amount,spent_on,is_income,trip_id,revision,refund_of,exists(select 1 from spending_entry r where r.refund_of=e.id),category_override,wallet_id,transfer_id,bill_id,recurring_id from spending_entry e where user_id=? and spent_on between ? and ?";
        if (trip != null) {
            if (trip==0) sql += " and trip_id is null";
            else { sql += " and trip_id=?"; args.add(trip); }
        }
        var rows = db.query(sql+" order by spent_on desc,id desc",(rs,i)->{
            String label=crypto.decryptText(rs.getString(2));
            boolean income=rs.getBoolean(5);
            long id=rs.getLong(1);
            Long refund=rs.getObject(8,Long.class);
            return new Entry(id,label,refund==null?rs.getLong(3):-rs.getLong(3),rs.getDate(4).toLocalDate(),income,
                    rs.getObject(6,Long.class),rs.getString(10)==null?MoneyIntent.category(label,income):rs.getString(10),rs.getLong(7),refund,
                    rs.getObject(11,Long.class),rs.getObject(14)!=null || rs.getObject(12)!=null || rs.getObject(13)!=null || refund!=null || rs.getBoolean(9) || parts.containsKey(id),parts.getOrDefault(id,List.of()));
        },args.toArray());
        long income=0,expense=0;
        for(var row:rows) {
            if(row.income()) income=Math.addExact(income,row.amount());
            else expense=Math.addExact(expense,row.amount());
        }
        return new Report(today,from,to,income,expense,trip==null||trip==0?ledger.repayments(uid,from,to.plusDays(1)):0,
                trip==null||trip==0?ledger.principal(uid,from,to.plusDays(1),true):0,wallets.advanced(uid,trip,from,to.plusDays(1)),wallets.list(uid),budgets.limits(uid,today),trips,rows);
    }

    /** Xuất giao dịch và tổng hợp của khoảng đang xem ra tệp Excel. Chỉ đọc dữ liệu của chính người dùng. */
    @GetMapping("/export.xlsx")
    @Transactional(readOnly=true)
    public void exportXlsx(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,
                           @RequestParam(required=false) LocalDate from, @RequestParam(required=false) LocalDate to,
                           @RequestParam(required=false) Long trip, jakarta.servlet.http.HttpServletResponse res) throws java.io.IOException {
        if (guard.take("finance-export/"+uid,10)!=0) throw new ApiException(429,FinanceApiMessages.CHO_MOT_PHUT_TRUOC_KHI);
        var r = report(uid,from,to,trip);
        var tripNames = new java.util.HashMap<Long,String>();
        r.trips().forEach(t -> tripNames.put(t.id(),t.title()));
        var walletNames = new java.util.HashMap<Long,String>();
        r.wallets().forEach(w -> walletNames.put(w.id(),w.name()));

        var rows = new java.util.ArrayList<List<Object>>();
        rows.add(List.of(new XlsxWriter.Head(FinanceApiMessages.NGAY),new XlsxWriter.Head(FinanceApiMessages.LOAI),new XlsxWriter.Head(FinanceApiMessages.DANH_MUC),
                new XlsxWriter.Head(FinanceApiMessages.MO_TA),new XlsxWriter.Head(FinanceApiMessages.SO_TIEN),new XlsxWriter.Head(FinanceApiMessages.CHUYEN),new XlsxWriter.Head(FinanceApiMessages.VI)));
        var byCategory = new java.util.TreeMap<String,Long>();
        for (var e : r.entries()) {
            String kind = e.income() ? "Thu" : e.refundOf()!=null ? FinanceApiMessages.HOAN_CHI : "Chi";
            var row = new java.util.ArrayList<Object>();
            row.add(e.day()); row.add(kind); row.add(e.category()); row.add(e.label()); row.add(e.amount());
            row.add(e.tripId()==null?"":tripNames.getOrDefault(e.tripId(),"")); row.add(e.walletId()==null?"":walletNames.getOrDefault(e.walletId(),""));
            rows.add(row);
            if (!e.income()) byCategory.merge(e.category(),e.amount(),Math::addExact);
        }

        var summary = new java.util.ArrayList<List<Object>>();
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.TU_NGAY),r.from()));
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.DEN_NGAY),r.to()));
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.THU_NHAP),r.income()));
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.CHI_RONG),r.expense()));
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.CHENH_LECH),r.income()-r.expense()));
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.TRA_NO_GOC_TINH_RIENG),r.repayments()));
        summary.add(java.util.Arrays.asList(new XlsxWriter.Head(FinanceApiMessages.THU_HOI_NO_TINH_RIENG),r.collections()));
        summary.add(new java.util.ArrayList<>());
        summary.add(List.of(new XlsxWriter.Head(FinanceApiMessages.CHI_THEO_DANH_MUC),new XlsxWriter.Head(FinanceApiMessages.SO_TIEN)));
        byCategory.entrySet().stream().sorted(java.util.Map.Entry.<String,Long>comparingByValue().reversed())
                .forEach(c -> summary.add(java.util.Arrays.asList(c.getKey(),c.getValue())));
        summary.add(new java.util.ArrayList<>());
        summary.add(List.of(new XlsxWriter.Head(FinanceApiMessages.NGAN_SACH_THANG_NAY),new XlsxWriter.Head(FinanceApiMessages.HAN_MUC),new XlsxWriter.Head(FinanceApiMessages.DA_CHI)));
        r.budgets().forEach(b -> summary.add(java.util.Arrays.asList(b.category(),b.amount(),b.spent())));

        res.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        res.setHeader("Content-Disposition","attachment; filename=\"thu-chi-"+r.from()+"_"+r.to()+".xlsx\"");
        res.setHeader("Cache-Control","no-store");
        XlsxWriter.write(List.of(new XlsxWriter.Sheet(FinanceApiMessages.GIAO_DICH,rows,new int[]{12,10,16,40,16,18,16}),
                new XlsxWriter.Sheet(FinanceApiMessages.TONG_HOP,summary,new int[]{30,18,16})),res.getOutputStream());
    }

    public record Month(String month,long income,long expense) {}

    /** Thu và chi từng tháng gần nhất (tối đa 12), dùng cho biểu đồ xu hướng. Hoàn chi trừ vào chi. */
    @GetMapping("/trend")
    @Transactional(readOnly=true)
    public List<Month> trend(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestParam(defaultValue="6") int months) {
        if (months<1 || months>12) throw ApiException.badRequest(FinanceApiMessages.CHON_TU_1_DEN_12);
        var first = today(uid).withDayOfMonth(1).minusMonths(months-1L);
        var sums = new java.util.TreeMap<String,long[]>();
        for (int i=0;i<months;i++) sums.put(first.plusMonths(i).toString().substring(0,7),new long[2]);
        db.query("select spent_on,is_income,refund_of,amount from spending_entry where user_id=? and spent_on>=?",rs -> {
            var key = rs.getDate(1).toLocalDate().toString().substring(0,7);
            var cell = sums.get(key);
            if (cell==null) return;
            long amount = rs.getLong(4);
            if (rs.getBoolean(2)) cell[0]=Math.addExact(cell[0],amount);
            else cell[1]=Math.addExact(cell[1],rs.getObject(3)==null?amount:-amount);
        },uid,java.sql.Date.valueOf(first));
        return sums.entrySet().stream().map(e -> new Month(e.getKey(),e.getValue()[0],e.getValue()[1])).toList();
    }

    private void save(long uid, Long id, Input body) {
        if (body.amount()==null || body.amount().stripTrailingZeros().scale()>0 || body.amount().signum()<=0
                || body.amount().compareTo(BigDecimal.valueOf(999999999999L))>0)
            throw ApiException.badRequest(FinanceApiMessages.NHAP_SO_DONG_NGUYEN_DUONG);
        if (body.label()==null || body.label().isBlank() || body.label().length()>250 || body.income()==null
                || body.day()==null || body.day().getYear()<1 || body.day().isAfter(today(uid)))
            throw ApiException.badRequest(FinanceApiMessages.KIEM_TRA_MO_TA_LOAI);
        policy.check(uid);
        guard.lockRow(uid);
        if(id!=null) checkMutable(uid,id,body.revision());
        if (body.tripId()!=null && db.queryForObject("select count(*) from spending_trip where id=? and user_id=?",Long.class,body.tripId(),uid)!=1)
            throw ApiException.notFound(FinanceApiMessages.KHONG_CO_CHUYEN_NAY);
        String label=crypto.encryptText(body.label().strip());
        var day=java.sql.Date.valueOf(body.day());
        Long wallet=body.walletId();
        if(wallet==null) wallet=id==null?wallets.primary(uid):db.queryForObject("select wallet_id from spending_entry where user_id=? and id=?",Long.class,uid,id);
        if(wallet!=null && wallet==0) wallet=null;
        if(wallet!=null) {
            try { wallets.require(uid,wallet); } catch(IllegalArgumentException ex) {throw ApiException.notFound(FinanceApiMessages.KHONG_CO_VI_NAY);}
        }
        if(id==null) db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values(?,?,?,?,?,?,?,?)",
                uid,body.tripId(),day,body.amount().longValueExact(),label,body.income(),body.income()?null:budgets.category(uid,body.label()),wallet);
        else if(db.update("update spending_entry set revision=revision+1,trip_id=?,spent_on=?,amount=?,label_enc=?,is_income=?,category_override=case when ? then null else category_override end,wallet_id=? where id=? and user_id=?",
                body.tripId(),day,body.amount().longValueExact(),label,body.income(),body.income(),wallet,id,uid)!=1)
            throw ApiException.notFound(FinanceApiMessages.KHONG_CO_GIAO_DICH_NAY);
    }

    private void checkMutable(long uid,long id,Long revision) {
        if(actions.linked(uid,id)) throw new ApiException(409,FinanceApiMessages.KHONG_THE_SUA_TRUC_TIEP);
        var versions=db.queryForList("select revision from spending_entry where user_id=? and id=?",Long.class,uid,id);
        if(versions.isEmpty()) throw ApiException.notFound(FinanceApiMessages.KHONG_CO_GIAO_DICH_NAY);
        if(revision!=null && !revision.equals(versions.getFirst())) throw new ApiException(409,FinanceApiMessages.DU_LIEU_DA_DOI_HAY);
    }

    public record BudgetInput(String category,LocalDate month,BigDecimal amount,Long expectedId) {}

    @PutMapping("/budget") @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setLimit(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody BudgetInput body) {
        policy.check(uid);
        guard.lockRow(uid);
        var date=today(uid);
        if(!date.withDayOfMonth(1).equals(body.month()) || body.category()==null || body.expectedId()==null ||
                body.amount()==null || body.amount().signum()<0 || body.amount().stripTrailingZeros().scale()>0 ||
                body.amount().compareTo(BigDecimal.valueOf(999999999999L))>0)
            throw new ApiException(422,FinanceApiMessages.KIEM_TRA_LAI_THANG_VA);
        budgets.setLimit(uid,date,body.category(),body.amount().longValueExact(),body.expectedId());
    }

    @PostMapping @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody Input body) { save(uid,null,body); }

    @PutMapping("/{id}") @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void edit(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,@RequestBody Input body) {
        save(uid,id,body);
    }

    @DeleteMapping("/{id}") @Transactional @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id, @RequestParam(required=false) Long revision) {
        policy.check(uid);
        guard.lockRow(uid);
        checkMutable(uid,id,revision);
        if(db.update("delete from spending_entry where id=? and user_id=?",id,uid)!=1)
            throw ApiException.notFound(FinanceApiMessages.KHONG_CO_GIAO_DICH_NAY);
    }
}
