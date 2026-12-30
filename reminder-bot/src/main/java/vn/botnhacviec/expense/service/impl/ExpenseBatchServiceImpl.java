package vn.botnhacviec.expense.service.impl;

import javax.sql.DataSource;
import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseBatchMessages;
import vn.botnhacviec.expense.constants.ExpenseBatchPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.repository.ExpenseBatchRepository;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.user.domain.AppUser;

import java.sql.Date;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseBatchServiceImpl implements ExpenseBatchService {
    private record Item(LocalDate day, long amount, String encrypted, boolean income, boolean duplicate) {}
    private record Draft(long user, Long trip, String token, List<Item> items, Instant expires,Long wallet) {}
    private final ConversationFocusService drafts;
    private final ExpenseBatchRepository repository;
    private final BudgetService budgets;
    private final TimeProvider time;
    private final CryptoService crypto;

    public ExpenseBatchServiceImpl(DataSource source, ExpenseBatchRepository repository, TimeProvider time, CryptoService crypto,
            ConversationFocusService drafts,BudgetService budgets) {
        this.budgets=budgets;
        this.drafts=drafts;
        this.repository = repository;
        this.time = time;
        this.crypto = crypto;
    }

    @Override
    public void clear(Long account) { drafts.clear(account, FocusSlot.EXPENSE_BATCH); }

    private boolean exists(long uid, Long trip, LocalDate day, long amount, boolean income) {
        return repository.countSameEntry(uid, trip, day, amount, income) > 0;
    }

    @Override
    public Optional<OutgoingMessage> preview(AppUser user, Long account, String raw,Long wallet) {
        return Decision.firstOf(new BatchPreview(user, account, raw, wallet), null,
                this::readable, this::splitParts, this::readItems, this::show);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class BatchPreview {
        private final AppUser user;
        private final Long account;
        private final String raw;
        private final Long wallet;
        private String text;
        private List<String> parts;
        private long uid;
        private Long trip;
        private LocalDate today;
        private LocalDate day;
        private List<Item> items;
        private StringBuilder sb;
        private long income;
        private long expense;

        private BatchPreview(AppUser user, Long account, String raw, Long wallet) {
            this.user = user;
            this.account = account;
            this.raw = raw;
            this.wallet = wallet;
        }
    }

    /** Có bản nháp cũ thì bỏ; câu lệnh, câu nhắc, mật khẩu thì nhường. */
    private Decision<Optional<OutgoingMessage>> readable(BatchPreview batch) {
        Draft old = drafts.get(batch.account, FocusSlot.EXPENSE_BATCH,Draft.class);
        if(old!=null) clear(batch.account);
        String f = ChatLanguage.fold(batch.raw);
        if (old != null && ExpenseBatchPatterns.HUY_THOI_BO_QUA.matcher(f)
                .matches()) return Decision.of(Optional.of(OutgoingMessage.of(ExpenseBatchMessages.DA_HUY_CHUA_GHI_KHOAN)));
        if (batch.raw.startsWith("/")
                || ExpenseBatchPatterns.NHAC_DAT_LICH_HEN.matcher(
                        ExpenseCategory.intentWords(ChatLanguage.fold(ChatLanguage.maskProducts(batch.raw)))).matches()
                || ChatLanguage.password(batch.raw)) return Decision.of(Optional.empty());
        batch.text = normalizeMoney(TextNormalizer.nfc(batch.raw));
        if (!batch.text.contains("\n") && !ExpenseBatchPatterns.SEPARATOR.matcher(batch.text).find()) return Decision.of(Optional.empty());
        return Decision.next();
    }

    /** Mỗi dòng, mỗi vế có số tiền là một khoản. */
    private Decision<Optional<OutgoingMessage>> splitParts(BatchPreview batch) {
        String[] lines = batch.text.strip().split("\\R+");
        batch.parts = new ArrayList<>();
        for (String line : lines) {
            String[] pieces = ExpenseBatchPatterns.SEPARATOR.split(line.strip());
            if (pieces.length > 1 && Arrays.stream(pieces).allMatch(p -> MoneyIntent.money(ChatLanguage.fold(p)))) {
                batch.parts.addAll(Arrays.asList(pieces));
            } else batch.parts.add(line);
        }
        if (batch.parts.size() < 2 || batch.parts.stream().noneMatch(p -> MoneyIntent.money(ChatLanguage.fold(p)))) return Decision.of(Optional.empty());
        if (batch.parts.size() > ExpenseLimits.MAX_BATCH) return Decision.of(Optional.of(OutgoingMessage.of(ExpenseBatchMessages.MOI_LAN_TOI_DA_20)));
        return Decision.next();
    }

    /** Đọc từng khoản, khoản nào chưa rõ thì hỏi lại đúng khoản đó. */
    private Decision<Optional<OutgoingMessage>> readItems(BatchPreview batch) {
        batch.uid = batch.user.getId();
        var trips = repository.findSpendingTripByUserIdAndActive(batch.uid);
        batch.trip = trips.isEmpty() ? null : trips.getFirst();
        batch.today = time.nowIn(batch.user.zone()).toLocalDate();
        batch.day = batch.today;
        batch.items = new ArrayList<>();
        batch.sb = new StringBuilder(ExpenseBatchMessages.XEM_TRUOC_TUNG_SO_TIEN.formatted((batch.trip == null
                ? ExpenseBatchMessages.CA_NHAN : ExpenseBatchMessages.CHUYEN.formatted(batch.trip))));
        batch.income = 0;
        batch.expense = 0;
        for (String part : batch.parts) {
            var readItemDone = readItem(batch, part);
            if (readItemDone.decided()) return readItemDone;
        }
        return Decision.next();
    }

    /** Một khoản trong danh sách. */
    private Decision<Optional<OutgoingMessage>> readItem(BatchPreview batch, String part) {
        String input = ExpenseBatchPatterns.ENDING_STOPS.matcher(part.strip().replaceAll("\\s+", " ")).replaceFirst("");
        try {
            var explicit = day(ChatLanguage.fold(input), batch.today);
            if (explicit != null) batch.day = explicit;
            var intent = MoneyIntent.detect(input, batch.today, time.nowIn(batch.user.zone()).toLocalTime(), batch.trip != null);
            boolean guessed = intent == MoneyIntent.AMBIGUOUS && !ExpenseBatchPatterns.BORROWED.matcher(ChatLanguage.fold(input)).find();
            if (guessed) intent = MoneyIntent.EXPENSE;
            if (intent != MoneyIntent.EXPENSE && intent != MoneyIntent.INCOME) return Decision.of(unclear(batch.items.size()));
            Entry entry = parse(MoneyIntent.prepare(input), batch.today);
            if (entry == null || batch.day.isAfter(batch.today) || guessed && entry.label().isBlank()) return Decision.of(unclear(batch.items.size()));
            boolean incoming = intent == MoneyIntent.INCOME;
            String label = ExpenseBatchPatterns.PERIOD_LABEL.matcher(entry.label()).replaceFirst(ExpenseBatchMessages.AN_1);
            if (label.isBlank()) label = incoming ? ExpenseBatchMessages.THU_KHAC : ExpenseBatchMessages.CHI_KHAC;
            boolean duplicate = exists(batch.uid, batch.trip, batch.day, entry.amount(), incoming);
            batch.items.add(new Item(batch.day, entry.amount(), crypto.encryptText(label), incoming, duplicate));
            batch.sb.append("\n").append(DAY.format(batch.day)).append(" · ").append(label)
                    .append(incoming ? " +" : " −").append(money(entry.amount()))
                    .append(" · ").append(incoming ? IncomeSource.category(label)
                            : ExpenseCategory.classify(label,budgets.category(batch.uid,label)).display());
            if (guessed) batch.sb.append(ExpenseBatchMessages.GUESSED);
            if (duplicate) batch.sb.append(ExpenseBatchMessages.CO_THE_TRUNG);
            if (incoming) batch.income += entry.amount();
            else batch.expense += entry.amount();
            if (batch.sb.length() > ExpenseLimits.MAX_BATCH_REPLY)
                return Decision.of(Optional.of(OutgoingMessage.of(ExpenseBatchMessages.DANH_SACH_QUA_DAI_BAN)));
        } catch (DateTimeException | IllegalArgumentException | ArithmeticException ex) {
            return Decision.of(unclear(batch.items.size()));
        }
        return Decision.next();
    }

    /** Cộng tổng rồi hiện bản xem trước. */
    private Decision<Optional<OutgoingMessage>> show(BatchPreview batch) {
        if (batch.expense > 0) batch.sb.append(ExpenseBatchMessages.TONG_CHI).append(money(batch.expense));
        if (batch.income > 0) batch.sb.append(ExpenseBatchMessages.TONG_THU).append(money(batch.income));
        return Decision.of(Optional.of(showDraft(batch.uid,batch.account,batch.trip,batch.items,batch.sb,batch.wallet)));
    }

    @Override
    public OutgoingMessage media(long uid, long account, List<MediaMoney.Row> rows, Long wallet) {
        var trips = repository.findSpendingTripByUserIdAndActive(uid);
        Long trip = trips.isEmpty() ? null : trips.getFirst();
        var sb = new StringBuilder(ExpenseBatchMessages.KIEM_TRA_TRUOC_KHI_LUU.formatted((trip == null ? ExpenseBatchMessages.CA_NHAN
                : ExpenseBatchMessages.CHUYEN.formatted(trip))));
        var items = new ArrayList<Item>();
        long expense = 0, income = 0;
        for (var row : rows) {
            boolean duplicate = exists(uid,trip,row.day(),row.amount(),row.income());
            items.add(new Item(row.day(),row.amount(),crypto.encryptText(row.label()),row.income(),duplicate));
            sb.append("\n").append(items.size()).append(". ").append(DAY.format(row.day())).append(" · ")
                    .append(row.label()).append(row.income() ? " +" : " −").append(money(row.amount()));
            if (duplicate) sb.append(ExpenseBatchMessages.CO_THE_TRUNG);
            if (row.income()) income += row.amount(); else expense += row.amount();
        }
        sb.append(ExpenseBatchMessages.TONG_THU).append(money(income)).append(ExpenseBatchMessages.TONG_CHI_2).append(money(expense));
        return showDraft(uid,account,trip,items,sb,wallet);
    }

    private Draft live(long uid,long account) {
        Draft d=drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        return d==null || d.user()!=uid || !time.now().isBefore(d.expires())?null:d;
    }

    @Override
    public List<EntryView> lines(long uid,long account) {
        Draft d=live(uid,account);
        if(d==null) return List.of();
        var out=new ArrayList<EntryView>();
        for(Item i:d.items()) out.add(new EntryView(out.size()+1,crypto.decryptText(i.encrypted()),i.amount(),i.income(),i.day()));
        return out;
    }

    @Override
    public OutgoingMessage change(long uid,long account,int row,long amount) {
        Draft old=live(uid,account);
        if(old==null || row<0 || row>=old.items().size()) return OutgoingMessage.of(ExpenseBatchMessages.KHONG_CO_DONG_NAY_TRONG);
        if(amount<0 || amount>MoneyLimits.MAX_AMOUNT) return OutgoingMessage.of(ExpenseBatchMessages.SO_TIEN_KHONG_HOP_LE);
        var items=new ArrayList<>(old.items());
        Item i=items.get(row);
        if(amount==0) items.remove(row);
        else items.set(row,new Item(i.day(),amount,i.encrypted(),i.income(),exists(uid,old.trip(),i.day(),amount,i.income())));
        if(items.isEmpty()) {
            clear(account);
            return OutgoingMessage.of(ExpenseBatchMessages.DA_BO_HET_CAC_DONG);
        }
        return render(uid,account,old,items);
    }

    @Override
    public OutgoingMessage add(long uid,long account,String label,long amount) {
        Draft old=live(uid,account);
        if(old==null || old.items().size()>=ExpenseLimits.MAX_BATCH || amount<=0
                || amount>MoneyLimits.MAX_AMOUNT) return OutgoingMessage.of(ExpenseBatchMessages.CHUA_THEM_DUOC_DONG_NAY);
        var items=new ArrayList<>(old.items());
        var day=items.getFirst().day();
        items.add(new Item(day,amount,crypto.encryptText(label),false,exists(uid,old.trip(),day,amount,false)));
        return render(uid,account,old,items);
    }

    @Override
    public Optional<OutgoingMessage> editDraft(long uid,long account,String text) {
        var m=ExpenseBatchPatterns.SUA_DONG_THU_NHAT.matcher(ChatLanguage.fold(text));
        if(!m.matches()) return Optional.empty();
        var old=drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        int index=switch(m.group(1)) {case ExpenseWords.NHAT ->1; case ExpenseWords.HAI ->2; case ExpenseWords.BA ->3; default->Integer.parseInt(m.group(1));};
        if(old==null || old.user()!=uid || index>old.items().size()) return Optional.of(OutgoingMessage.of(ExpenseBatchMessages.KHONG_CO_DONG_NAY_TRONG));
        var price=MONEY.matcher(m.group(2));
        if(!price.matches()) return Optional.of(OutgoingMessage.of(ExpenseBatchMessages.VI_DU_SUA_DONG_2));
        long amount;
        try { amount=parseAmount(price.group(1),price.group(2)); }
        catch(IllegalArgumentException | ArithmeticException ex) { amount=0; }
        if(amount<=0 || amount>MoneyLimits.MAX_AMOUNT) return Optional.of(OutgoingMessage.of(ExpenseBatchMessages.SO_TIEN_KHONG_HOP_LE));
        var items=new ArrayList<>(old.items());
        Item row=items.get(index-1);
        items.set(index-1,new Item(row.day(),amount,row.encrypted(),row.income(),exists(uid,old.trip(),row.day(),amount,row.income())));
        return Optional.of(render(uid,account,old,items));
    }

    private OutgoingMessage render(long uid,long account,Draft old,List<Item> items) {
        var sb=new StringBuilder(ExpenseBatchMessages.DA_SUA_BAN_NHAP.formatted(
                (old.trip()==null?ExpenseBatchMessages.CA_NHAN:ExpenseBatchMessages.CHUYEN.formatted(old.trip()))));
        long income=0,expense=0;
        int n=0;
        for(var item:items) {
            sb.append("\n").append(++n).append(". ").append(DAY.format(item.day())).append(" · ")
                    .append(crypto.decryptText(item.encrypted())).append(item.income()?" +":" −").append(money(item.amount()));
            if(item.income()) income+=item.amount(); else expense+=item.amount();
        }
        sb.append(ExpenseBatchMessages.TONG_THU).append(money(income)).append(ExpenseBatchMessages.TONG_CHI_2).append(money(expense));
        return showDraft(uid,account,old.trip(),items,sb,old.wallet());
    }

    private OutgoingMessage showDraft(long uid,long account,Long trip,List<Item> items,StringBuilder sb,Long wallet) {
        if(wallet!=null) sb.append(ExpenseBatchMessages.VI).append(wallet);
        String token = UUID.randomUUID().toString();
        List<List<Button>> buttons = new ArrayList<>();
        long fresh = items.stream().filter(i -> !i.duplicate()).count();
        if (fresh < items.size()) {
            sb.append(ExpenseBatchMessages.DA_CO_KHOAN_CUNG_NGAY);
            if (fresh > 0) buttons.add(List.of(new Button(ExpenseBatchMessages.CHI_LUU_KHOAN_MOI.formatted(fresh), "batch:new:" + token)));
        }
        buttons.add(List.of(new Button(ExpenseBatchMessages.LUU_CA_KHOAN.formatted(items.size()), "batch:all:" + token),
                new Button(ExpenseBatchMessages.HUY, "batch:no:" + token)));
        drafts.put(account, FocusSlot.EXPENSE_BATCH,new Draft(uid,trip,token,List.copyOf(items),time.now()
                .plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS),wallet),time.now().getEpochSecond()+TalkTimeouts.CONFIRMATION_SECONDS);
        return new OutgoingMessage(ExpenseBatchMessages.CHUA_GHI_SO_CO_THE.formatted(sb, Math.min(2,items.size())), buttons);
    }

    private Optional<OutgoingMessage> unclear(int index) {
        return Optional.of(OutgoingMessage.of(ExpenseBatchMessages.MINH_CHUA_HIEU_KHOAN_THU.formatted((index + 1))));
    }

    @Override
    public Optional<String> approval(long uid, long account) {
        Draft d = drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        if (d == null || d.user() != uid || !time.now().isBefore(d.expires())) return Optional.empty();
        return Optional.of(d.items().stream().anyMatch(Item::duplicate)
                ? ExpenseBatchMessages.CO_KHOAN_THE_TRUNG_BAN : "batch:all:" + d.token());
    }

    @Override
    public String confirm(Long uid, Long account, String data) {
        Draft d = drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        if (d == null || uid.longValue() != d.user() || !time.now().isBefore(d.expires())
                || !ExpenseBatchPatterns.answers(d.token()).matcher(data).matches() || !drafts.consume(account, FocusSlot.EXPENSE_BATCH,d))
            return ExpenseBatchMessages.YEU_CAU_DA_HET_HAN;
        if (data.startsWith("batch:no:")) return ExpenseBatchMessages.DA_HUY_CHUA_GHI_KHOAN;
        repository.lockAppUserById(uid);
        var trips = repository.findSpendingTripByUserIdAndActive2(uid);
        if (!Objects.equals(d.trip(), trips.isEmpty() ? null : trips.getFirst())) return ExpenseBatchMessages.CHUYEN_DA_THAY_DOI_CHUA;
        if(d.wallet()!=null && repository.countFinanceWalletByIdAndUserIdAndArchived(d.wallet(), uid)!=1)
            return ExpenseBatchMessages.VI_DA_THAY_DOI_CHUA;
        var selected = d.items().stream().filter(i -> !data.startsWith("batch:new:") || !i.duplicate()).toList();
        for (Item i : selected) {
            if (!i.duplicate() && exists(uid, d.trip(), i.day(), i.amount(), i.income()))
                return ExpenseBatchMessages.PHAT_HIEN_THEM_KHOAN_CO;
        }
        long income = 0, expense = 0;
        for (Item i : selected) {
            repository.insertSpendingEntry(uid, d.trip(), Date.valueOf(i.day()), i.amount(), i.encrypted(), i.income(),
                    i.income()?null:budgets.category(uid,crypto.decryptText(i.encrypted())), d.wallet());
            if (i.income()) income += i.amount();
            else expense += i.amount();
        }
        String warnings = "";
        if (expense > 0) {
            var zone = ZoneId.of(repository.findTimezoneOfAppUserById(uid));
            var today = time.nowIn(zone).toLocalDate();
            if (selected.stream().anyMatch(i -> !i.income() && YearMonth.from(i.day()).equals(YearMonth.from(today)))) {
                String alerts = budgets.outlook(uid,today,true);
                if (!alerts.isEmpty()) warnings = "\n" + alerts;
            }
        }
        return ExpenseBatchMessages.DA_GHI_KHOAN.formatted(selected.size(), (expense == 0 ? "" : " · Chi " + money(expense)),
                (income == 0 ? "" : " · Thu " + money(income)), warnings);
    }
}
