package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseCommandParserPatterns;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.constants.ReportScope;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.ReportContext;
import vn.botnhacviec.expense.dto.SpendingTrip;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;
import vn.botnhacviec.expense.service.ExpenseEntryDialogueService;
import vn.botnhacviec.expense.service.ExpenseEntryService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.expense.utils.ExpenseCommandParser;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;

import java.sql.Date;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseEntryDialogueServiceImpl implements ExpenseEntryDialogueService {

    private final ExpenseConversationRepository repository;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final BudgetService budgets;
    private final WalletService wallets;
    private final ExpenseEntryService expenseEntryService;
    private final ExpenseReportService expenseReportService;

    public ExpenseEntryDialogueServiceImpl(ExpenseConversationRepository repository, CryptoService crypto, TimeProvider time, FinanceContextService memory,
            BudgetService budgets, WalletService wallets, ExpenseEntryService expenseEntryService, ExpenseReportService expenseReportService) {
        this.repository = repository;
        this.crypto = crypto;
        this.time = time;
        this.memory = memory;
        this.budgets = budgets;
        this.wallets = wallets;
        this.expenseEntryService = expenseEntryService;
        this.expenseReportService = expenseReportService;
    }

    @Override
    public Optional<String> respond(AppUser user, Long account, String raw,FinanceContext state) {
        String text = ExpenseConversationPatterns.HANDLE_PATTERN.matcher(TextNormalizer.nfc(raw.strip()).replace('−', '-').replaceAll("\\s+", " ")).replaceFirst("").strip();
        String f = ChatLanguage.fold(text);
        var change = ExpenseCommandParser.fixCommand(text);
        if (change.isPresent()) f = "sua khoan #" + change.get().id() + " " + change.get().value();
        var prior=state.report;
        f=ExpenseCommandParser.reportLanguage(f);
        if(prior!=null && prior.scope().equals(ExpenseCodes.INCOME) && IncomeSource.followUp(f))
            f="tong thu "+f+" "+prior.period()+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip());
        if(f.equals(ExpenseWords.CON_BAO_NHIEU) && prior!=null)  f="thu chi "+prior.period()+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip());
        boolean byCategory=prior!=null && ExpenseCategory.followUp(f);
        boolean compare=prior!=null && ExpenseConversationPatterns.THE_SO_VOI_THANG.matcher(f).matches();
        boolean follow=prior!=null && (compare || byCategory || ExpenseConversationPatterns.THE_VAY_CON_HOM.matcher(f).matches());
        if(follow) f=continued(f,prior,byCategory,compare);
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
        boolean fix = f.startsWith(ExpenseWords.SUA_KHOAN_);
        if (!open && !fix && (ChatLanguage.password(text) || ExpenseConversationPatterns.NHAC_GHI_NHO_DAT.matcher(f).matches())) return Optional.empty();
        boolean question = raw.endsWith("?") || ExpenseConversationPatterns.BAO_NHIEU_NHIU_BN.matcher(f).matches();
        ReportScope scope = ExpenseCommandParser.reportScope(f);
        boolean report = !fix && (follow || asksReport(raw, f, scope, question));
        if (report && ExpenseConversationPatterns.MAI_NGAY_KIA_TUAN.matcher(f).matches() && !question)
            return Optional.empty();
        if (!open && !close && !list && !fix && !report && !MoneyIntent.money(f)
                && !ExpenseConversationPatterns.RESPOND_PATTERN_2.matcher(f).matches() && !PREFIX.matcher(f).find()) return Optional.empty();
        long uid = user.getId();
        LocalDate today = time.nowIn(user.zone()).toLocalDate();
        try {
            repository.lockAppUserById(uid);
            List<SpendingTrip> trips = expenseEntryService.trips(uid);
            SpendingTrip current = trips.stream().filter(SpendingTrip::active).findFirst().orElse(null);
            if (open) return openTrip(uid, trips, text.substring(start.end()).strip());
            if (list) return listTrips(trips);
            if (close) return closeTrip(uid, current, today, state);
            if (fix) return Optional.of(expenseEntryService.correct(uid, f, today));
            if(f.startsWith(ExpenseWords.RIENG_KHOAN_NAY_DE_CA_NHAN)) {
                text=ExpenseConversationPatterns.RESPOND_PATTERN_4.matcher(text.substring("rieng khoan nay de ca nhan".length())).replaceFirst("");
            }
            if (f.startsWith(ExpenseWords.RIENG_KHOAN_NAY_DE_CA_NHAN) || f.contains(ExpenseWords.TONG_TIEN_RA) || f.contains(ExpenseWords.CHI_SINH_HOAT)) current=null;
            if (report) return report(uid, f, trips, current, scope, compare, today, state);
            return entry(user, raw, text, f, question, current, today, state);
        } catch (DateTimeException e) {
            return Optional.of(ExpenseConversationMessages.NGAY_HOAC_THANG_KHONG_HOP);
        } catch (ArithmeticException e) {
            return Optional.of(ExpenseConversationMessages.SO_TIEN_KHONG_HOP_LE_2);
        } catch (IllegalArgumentException e) {
            return Optional.of(e.getMessage());
        }
    }

    /** Xác định thu hay chi rồi ghi. Chưa rõ thì hỏi lại, không ghi. */
    private Optional<String> entry(AppUser user, String raw, String text, String f, boolean question, SpendingTrip current, LocalDate today, FinanceContext state) {
        long uid = user.getId();
        var intent = MoneyIntent.detect(text, today, time.nowIn(user.zone()).toLocalTime(), current != null);
        if(intent==MoneyIntent.AMBIGUOUS && budgets.category(uid,text)!=null &&
                !ExpenseConversationPatterns.VAY_MUON_CHUYEN_KHOAN.matcher(f).matches()) intent=MoneyIntent.EXPENSE;
        if (intent == MoneyIntent.OTHER) return Optional.empty();
        if (intent == MoneyIntent.SKIP || question) return Optional.of(ExpenseConversationMessages.MINH_CHUA_GHI_GIAO_DICH_2);
        if (intent == MoneyIntent.AMBIGUOUS && MONEY.matcher(f).matches()) {
            var value=parse(text,today);
            if(value!=null) state.ask(ExpenseCodes.DIRECTION,0,0,value.amount(),"",memory.now());
        }
        if (intent == MoneyIntent.AMBIGUOUS) return Optional.of(ExpenseConversationMessages.DAY_LA_TIEN_VAO_HAY);
        return record(user, raw, text, intent == MoneyIntent.INCOME, current, today, state);
    }

    /** Mở chuyến mới hoặc quay lại chuyến đã có. */
    private Optional<String> openTrip(long uid, List<SpendingTrip> trips, String title) {
        if (title.isEmpty() || title.length() > ExpenseLimits.MAX_TRIP_NAME || ExpenseConversationPatterns.RESPOND_PATTERN_3.matcher(title).matches())
            return Optional.of(ExpenseConversationMessages.DAT_TEN_CHUYEN_TU_1);
        SpendingTrip selected = trips.stream().filter(t -> ("#" + t.id()).equals(title)
                || ChatLanguage.fold(t.title()).equals(ChatLanguage.fold(title))).findFirst().orElse(null);
        if (title.startsWith("#") && selected == null) return Optional.of(ExpenseConversationMessages.BAN_KHONG_CO_CHUYEN_NAY);
        repository.updateSpendingTripActiveByUserIdAndActive(uid);
        if (selected == null) {
            repository.insertSpendingTrip(uid, crypto.encryptText(title));
            selected = expenseEntryService.trips(uid).getFirst();
        } else repository.updateSpendingTripActiveByUserIdAndId(uid, selected.id());
        return Optional.of(ExpenseConversationMessages.DANG_GHI_CHO_GUI_TUNG.formatted(expenseReportService.name(selected)));
    }

    /** Danh sách chuyến đi, chuyến đang mở có dấu riêng. */
    private Optional<String> listTrips(List<SpendingTrip> trips) {
        if (trips.isEmpty()) return Optional.of(ExpenseConversationMessages.BAN_CHUA_TAO_CHUYEN_NAO);
        StringBuilder sb = new StringBuilder(ExpenseConversationMessages.CAC_CHUYEN_GAN_DAY);
        trips.stream().limit(ExpenseLimits.TRIPS_SHOWN).forEach(t -> sb.append("\n").append(t.active() ? ExpenseConversationMessages.RESPOND_TEXT : "").append(expenseReportService.name(t)));
        return Optional.of(sb.append(ExpenseConversationMessages.XEM_LAI_BANG_TONG_CHI).toString());
    }

    /** Kết thúc chuyến đang mở và báo tổng. */
    private Optional<String> closeTrip(long uid, SpendingTrip current, LocalDate today, FinanceContext state) {
        if (current == null) return Optional.of(ExpenseConversationMessages.KHONG_CO_CHUYEN_DANG_MO);
        repository.updateSpendingTripActiveByUserIdAndId2(uid, current.id());
        state.report=new ReportContext(current.id(),ExpenseCodes.EXPENSE,"","");
        return Optional.of(ExpenseConversationMessages.DA_KET_THUC_CHUYEN_CAC.formatted(expenseReportService.summary(uid, current, "theo ngay", today, ReportScope.EXPENSE,state)));
    }

    /** Báo cáo theo chuyến, danh mục và kỳ người dùng hỏi. */
    private Optional<String> report(long uid, String f, List<SpendingTrip> trips, SpendingTrip current, ReportScope scope, boolean compare, LocalDate today, FinanceContext state) {
        var ref = ExpenseConversationPatterns.TRIP_ID.matcher(f);
        if (ref.find()) {
            long id = Long.parseLong(ref.group(1));
            current = trips.stream().filter(t -> t.id() == id).findFirst().orElse(null);
            if (current == null) return Optional.of(ExpenseConversationMessages.BAN_KHONG_CO_CHUYEN_NAY);
        } else if (f.contains(ExpenseWords.TAT_CA)) current = null;
        else if(ExpenseConversationPatterns.CHUYEN_NAY_DI_DANG.matcher(f).matches() || f.startsWith(ExpenseWords.XEM_CHI_) && !f.startsWith(ExpenseWords.XEM_CHI_TIET_) && ExpenseCommandParser.expenseFilter(f)==null) {
            String questionText=" "+f+" ";
            var matching=trips.stream().filter(t->questionText.contains(" "+ChatLanguage.fold(t.title())+" ")).toList();
            if(matching.size()==1) current=matching.getFirst();
            else return Optional.of(ExpenseConversationMessages.CHUA_RO_CHUYEN_GUI_DANH);
        } else if (f.contains(ExpenseWords.CHUYEN) && current == null) {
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
        state.report=new ReportContext(current==null?null:current.id(),scope.name(),ExpenseCommandParser.reportFilter(scope,f),ExpenseCommandParser.period(f));
        return Optional.of(reportText);
    }

    /** Ghi một khoản thu hoặc chi vào sổ. Trùng khoản vừa ghi thì hỏi lại trước. */
    private Optional<String> record(AppUser user, String raw, String text, boolean income, SpendingTrip current, LocalDate today, FinanceContext state) {
        long uid = user.getId();
        Entry entry = parse(MoneyIntent.prepare(text), today);
        if (entry == null) return Optional.empty();
        String label = entry.label().isBlank() ? (income ? ExpenseConversationMessages.THU_KHAC : ExpenseConversationMessages.CHI_KHAC) : entry.label();
        if(state.recentUntil>memory.now() && text.equalsIgnoreCase(state.recentInput)) {
            var active=repository.findSpendingTripByUserIdAndActive(uid);
            state.ask(ExpenseCodes.REPEAT,active.isEmpty()?0:active.getFirst(),today.toEpochDay(),entry.amount(),raw,memory.now());
            return Optional.of(ExpenseConversationMessages.BAN_VUA_GHI_DAY_CO.formatted(label, money(entry.amount())));
        }
        String custom=income?null:budgets.category(uid,label);
        String group=custom==null?MoneyIntent.category(label,income):custom;
        String display=income ? group : ExpenseCategory.classify(label,custom).display();
        repository.insertSpendingEntry(uid, current == null ? null : current.id(), Date.valueOf(entry.day()), entry.amount(), crypto.encryptText(label), income, custom, state.wallet);
        Long id = repository.findSpendingEntryByUserId(uid);
        state.entry(id,0);
        state.recentInput=text;
        state.recentUntil=memory.now()+TalkTimeouts.DUPLICATE_CHECK_SECONDS;
        state.report=new ReportContext(current==null?null:current.id(),income?ExpenseCodes.INCOME:ExpenseCodes.EXPENSE,"","");
        return Optional.of((income ? ExpenseConversationMessages.DA_GHI_KHOAN_THU : ExpenseConversationMessages.DA_GHI_KHOAN_CHI) + id + " · " + DAY.format(entry.day())
                + "\n" + label + " · " + (income ? "+" : "−") + money(entry.amount())
                + "\n" + display + " · " + (current == null ? ExpenseConversationMessages.CA_NHAN : expenseReportService.name(current))+(state.wallet==null?"":ExpenseConversationMessages.VI.formatted(wallets.require(uid,state.wallet).name()))+(income?"":budgets.warning(uid,entry.day(),group,ExpenseCategory.classify(label,custom).name()))
                +(!income && current==null && ExpenseConversationPatterns.DI.matcher(ChatLanguage.fold(label)).matches() && group.equals(ExpenseConversationMessages.CHI_KHAC)
                ?ExpenseConversationMessages.MUON_THEO_DOI_RIENG_NHAN.formatted(label.substring(3)):""));
    }

    /** Câu hỏi số liệu, không phải câu ghi khoản mới. */
    private static boolean asksReport(String raw, String f, ReportScope scope, boolean question) {
        boolean report = f.startsWith(ExpenseWords.XEM_CHI_) || f.contains(ExpenseWords.TONG_TIEN_RA) || f.contains(ExpenseWords.DU_BAO_NHIEU) || REPORT.matcher(f).find() && (ExpenseConversationPatterns.TONG_BAO_CAO_THONG.matcher(f).matches()
                || !MONEY.matcher(f).find() || raw.endsWith("?"))
                || ExpenseConversationPatterns.TONG_HOP_THONG_KE.matcher(f).matches()
                || ExpenseConversationPatterns.CHI_TIEU_TON_HET.matcher(f).matches()
                || ExpenseConversationPatterns.TONG_KET_HOP_THONG.matcher(f).matches();
        if (scope != ReportScope.EXPENSE && (question || !MoneyIntent.money(f))) report = true;
        if (ExpenseConversationPatterns.THU_CHI_TONG_TIEU.matcher(f).matches()
                && ExpenseConversationPatterns.RESPOND_PATTERN.matcher(f).matches() && !MoneyIntent.money(f)) report = true;
        if (scope == ReportScope.EXPENSE && (ExpenseCategory.query(f)
                || !ExpenseCommandParser.foodFilter(f).isEmpty() && (question || ExpenseCommandParserPatterns.COST_QUERY.matcher(f).find()))) {
            report = true;
        }
        return report;
    }

    /** Viết đủ câu hỏi tiếp theo dựa vào báo cáo vừa xem, ví dụ “còn tháng trước”. */
    private static String continued(String f, ReportContext prior, boolean byCategory, boolean compare) {
        String prefix=byCategory?"tong chi ":switch(prior.scope()) {
            case ExpenseCodes.INCOME -> "tong thu ";
            case ExpenseCodes.BOTH -> "thu chi ";
            default -> "tong chi ";
        };
        return (prefix+(compare?"thang nay":f.replace("ca thang","thang nay"))+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip())
                +" "+(byCategory?prior.period():prior.category())).strip();
    }
}
