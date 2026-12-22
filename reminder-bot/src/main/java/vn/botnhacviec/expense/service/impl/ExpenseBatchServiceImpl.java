package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.constants.FocusSlot;
import vn.botnhacviec.conversation.service.ConversationFocusService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.IncomeSource;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import javax.sql.DataSource;

import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseBatchServiceImpl implements ExpenseBatchService {
    private record Item(LocalDate day, long amount, String encrypted, boolean income, boolean duplicate) {}
    private record Draft(long user, Long trip, String token, List<Item> items, Instant expires,Long wallet) {}
    private final ConversationFocusService drafts;
    private final JdbcTemplate db;
    private final BudgetService budgets;
    private final TimeProvider time;
    private final CryptoService crypto;

    public ExpenseBatchServiceImpl(DataSource source, TimeProvider time, CryptoService crypto,ConversationFocusService drafts,BudgetService budgets) {
        this.budgets=budgets;
        this.drafts=drafts;
        this.db = new JdbcTemplate(source);
        this.time = time;
        this.crypto = crypto;
    }

    @Override
    public void clear(Long account) { drafts.clear(account, FocusSlot.EXPENSE_BATCH); }

    private static final Pattern SEPARATOR = Pattern.compile("(?iuU)\\s+(?:và|va|với|voi|rồi|roi|&)\\s+|;\\s*|,\\s+");
    private static final Pattern PERIOD_LABEL = Pattern.compile("(?iuU)^(sáng|trưa|tối|sang|trua|toi)\\s+(?:(?:tôi|mình|toi|minh)\\s+)?(?:ăn|an)(?=\\s|$)");

    private boolean exists(long uid, Long trip, LocalDate day, long amount, boolean income) {
        String sql = "select count(*) from spending_entry where user_id=? and spent_on=? and amount=? and is_income=?";
        var date = java.sql.Date.valueOf(day);
        return trip == null ? db.queryForObject(sql + " and trip_id is null", Long.class, uid, date, amount, income) > 0
                : db.queryForObject(sql + " and trip_id=?", Long.class, uid, date, amount, income, trip) > 0;
    }

    @Override
    public Optional<OutgoingMessage> preview(AppUser user, Long account, String raw,Long wallet) {
        Draft old = drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        if(old!=null) clear(account);
        String f = ChatLanguage.fold(raw);
        if (old != null && f.matches("huy|thoi|bo qua")) return Optional.of(OutgoingMessage.of("Đã hủy, chưa ghi khoản nào."));
        if (raw.startsWith("/") || ExpenseCategory.intentWords(ChatLanguage.fold(ChatLanguage.maskProducts(raw))).matches("(?s).*(?:\\b(?:nhac|dat lich|hen gio|luu|ghi|note|tim|sua|xoa|tong chi|bao nhieu)\\b|\\?).*")
                || ChatLanguage.password(raw)) return Optional.empty();
        String text = normalizeMoney(TextNormalizer.nfc(raw));
        if (!text.contains("\n") && !SEPARATOR.matcher(text).find()) return Optional.empty();
        String[] lines = text.strip().split("\\R+");
        List<String> parts = new ArrayList<>();
        for (String line : lines) {
            String[] pieces = SEPARATOR.split(line.strip());
            if (pieces.length > 1 && Arrays.stream(pieces).allMatch(p -> MoneyIntent.money(ChatLanguage.fold(p)))) {
                parts.addAll(Arrays.asList(pieces));
            } else parts.add(line);
        }
        if (parts.size() < 2 || parts.stream().noneMatch(p -> MoneyIntent.money(ChatLanguage.fold(p)))) return Optional.empty();
        if (parts.size() > 20) return Optional.of(OutgoingMessage.of("Mỗi lần tối đa 20 khoản. Mình chưa ghi khoản nào."));
        long uid = user.getId();
        var trips = db.queryForList("select id from spending_trip where user_id=? and active=true", Long.class, uid);
        Long trip = trips.isEmpty() ? null : trips.getFirst();
        LocalDate today = time.nowIn(user.zone()).toLocalDate();
        LocalDate day = today;
        List<Item> items = new ArrayList<>();
        StringBuilder sb = new StringBuilder("📋 Xem trước từng số tiền · " + (trip == null ? "Cá nhân" : "Chuyến #" + trip));
        long income = 0, expense = 0;
        for (String part : parts) {
            String input = part.strip().replaceAll("\\s+", " ").replaceFirst("[.!]+$", "");
            try {
                var explicit = day(ChatLanguage.fold(input), today);
                if (explicit != null) day = explicit;
                var intent = MoneyIntent.detect(input, today, time.nowIn(user.zone()).toLocalTime(), trip != null);
                if (intent != MoneyIntent.EXPENSE && intent != MoneyIntent.INCOME) return unclear(items.size());
                Entry entry = parse(MoneyIntent.prepare(input), today);
                if (entry == null || day.isAfter(today)) return unclear(items.size());
                boolean incoming = intent == MoneyIntent.INCOME;
                String label = PERIOD_LABEL.matcher(entry.label()).replaceFirst("ăn $1");
                if (label.isBlank()) label = incoming ? "Thu khác" : "Chi khác";
                boolean duplicate = exists(uid, trip, day, entry.amount(), incoming);
                items.add(new Item(day, entry.amount(), crypto.encryptText(label), incoming, duplicate));
                sb.append("\n").append(DAY.format(day)).append(" · ").append(label)
                        .append(incoming ? " +" : " −").append(money(entry.amount()))
                        .append(" · ").append(incoming ? IncomeSource.category(label)
                                : ExpenseCategory.classify(label,budgets.category(uid,label)).display());
                if (duplicate) sb.append(" ⚠️ Có thể trùng");
                if (incoming) income += entry.amount();
                else expense += entry.amount();
                if (sb.length() > 3300) return Optional.of(OutgoingMessage.of("Danh sách quá dài. Bạn chia nhỏ nhé, chưa ghi khoản nào."));
            } catch (DateTimeException | IllegalArgumentException | ArithmeticException ex) {
                return unclear(items.size());
            }
        }
        if (expense > 0) sb.append("\nTổng chi ").append(money(expense));
        if (income > 0) sb.append("\nTổng thu ").append(money(income));
        return Optional.of(showDraft(uid,account,trip,items,sb,wallet));
    }

    @Override
    public OutgoingMessage media(long uid, long account, List<MediaMoney.Row> rows, Long wallet) {
        var trips = db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
        Long trip = trips.isEmpty() ? null : trips.getFirst();
        var sb = new StringBuilder("Kiểm tra trước khi lưu · " + (trip == null ? "Cá nhân" : "Chuyến #" + trip));
        var items = new ArrayList<Item>();
        long expense = 0, income = 0;
        for (var row : rows) {
            boolean duplicate = exists(uid,trip,row.day(),row.amount(),row.income());
            items.add(new Item(row.day(),row.amount(),crypto.encryptText(row.label()),row.income(),duplicate));
            sb.append("\n").append(items.size()).append(". ").append(DAY.format(row.day())).append(" · ")
                    .append(row.label()).append(row.income() ? " +" : " −").append(money(row.amount()));
            if (duplicate) sb.append(" ⚠️ Có thể trùng");
            if (row.income()) income += row.amount(); else expense += row.amount();
        }
        sb.append("\nTổng thu ").append(money(income)).append(" · Tổng chi ").append(money(expense));
        return showDraft(uid,account,trip,items,sb,wallet);
    }

    private Draft live(long uid,long account) {
        Draft d=drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        return d==null || d.user()!=uid || !time.now().isBefore(d.expires())?null:d;
    }

    @Override
    public List<ExpenseConversationService.EntryView> lines(long uid,long account) {
        Draft d=live(uid,account);
        if(d==null) return List.of();
        var out=new ArrayList<ExpenseConversationService.EntryView>();
        for(Item i:d.items()) out.add(new ExpenseConversationService.EntryView(out.size()+1,crypto.decryptText(i.encrypted()),i.amount(),i.income(),i.day()));
        return out;
    }

    @Override
    public OutgoingMessage change(long uid,long account,int row,long amount) {
        Draft old=live(uid,account);
        if(old==null || row<0 || row>=old.items().size()) return OutgoingMessage.of("Không có dòng này trong bản nháp.");
        if(amount<0 || amount>999999999999L) return OutgoingMessage.of("Số tiền không hợp lệ.");
        var items=new ArrayList<>(old.items());
        Item i=items.get(row);
        if(amount==0) items.remove(row);
        else items.set(row,new Item(i.day(),amount,i.encrypted(),i.income(),exists(uid,old.trip(),i.day(),amount,i.income())));
        if(items.isEmpty()) {
            clear(account);
            return OutgoingMessage.of("Đã bỏ hết các dòng, chưa ghi khoản nào.");
        }
        return render(uid,account,old,items);
    }

    @Override
    public OutgoingMessage add(long uid,long account,String label,long amount) {
        Draft old=live(uid,account);
        if(old==null || old.items().size()>=20 || amount<=0 || amount>999999999999L) return OutgoingMessage.of("Chưa thêm được dòng này. Bạn gửi lại cả danh sách nhé.");
        var items=new ArrayList<>(old.items());
        var day=items.getFirst().day();
        items.add(new Item(day,amount,crypto.encryptText(label),false,exists(uid,old.trip(),day,amount,false)));
        return render(uid,account,old,items);
    }

    @Override
    public Optional<OutgoingMessage> editDraft(long uid,long account,String text) {
        var m=Pattern.compile("^sua dong (?:thu )?(nhat|hai|ba|[1-9][0-9]?) (?:thanh )?(.+)$").matcher(ChatLanguage.fold(text));
        if(!m.matches()) return Optional.empty();
        var old=drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        int index=switch(m.group(1)) {case "nhat"->1; case "hai"->2; case "ba"->3; default->Integer.parseInt(m.group(1));};
        if(old==null || old.user()!=uid || index>old.items().size()) return Optional.of(OutgoingMessage.of("Không có dòng này trong bản nháp."));
        var price=MONEY.matcher(m.group(2));
        if(!price.matches()) return Optional.of(OutgoingMessage.of("Ví dụ “sửa dòng 2 thành 30k”."));
        long amount;
        try { amount=parseAmount(price.group(1),price.group(2)); }
        catch(IllegalArgumentException | ArithmeticException ex) { amount=0; }
        if(amount<=0 || amount>999999999999L) return Optional.of(OutgoingMessage.of("Số tiền không hợp lệ."));
        var items=new ArrayList<>(old.items());
        Item row=items.get(index-1);
        items.set(index-1,new Item(row.day(),amount,row.encrypted(),row.income(),exists(uid,old.trip(),row.day(),amount,row.income())));
        return Optional.of(render(uid,account,old,items));
    }

    private OutgoingMessage render(long uid,long account,Draft old,List<Item> items) {
        var sb=new StringBuilder("Đã sửa bản nháp · "+(old.trip()==null?"Cá nhân":"Chuyến #"+old.trip()));
        long income=0,expense=0;
        int n=0;
        for(var item:items) {
            sb.append("\n").append(++n).append(". ").append(DAY.format(item.day())).append(" · ")
                    .append(crypto.decryptText(item.encrypted())).append(item.income()?" +":" −").append(money(item.amount()));
            if(item.income()) income+=item.amount(); else expense+=item.amount();
        }
        sb.append("\nTổng thu ").append(money(income)).append(" · Tổng chi ").append(money(expense));
        return showDraft(uid,account,old.trip(),items,sb,old.wallet());
    }

    private OutgoingMessage showDraft(long uid,long account,Long trip,List<Item> items,StringBuilder sb,Long wallet) {
        if(wallet!=null) sb.append("\nVí #").append(wallet);
        String token = UUID.randomUUID().toString();
        List<List<Button>> buttons = new ArrayList<>();
        long fresh = items.stream().filter(i -> !i.duplicate()).count();
        if (fresh < items.size()) {
            sb.append("\n⚠️ Đã có khoản cùng ngày, cùng số tiền và cùng loại.");
            if (fresh > 0) buttons.add(List.of(new Button("Chỉ lưu " + fresh + " khoản mới", "batch:new:" + token)));
        }
        buttons.add(List.of(new Button("Lưu cả " + items.size() + " khoản", "batch:all:" + token),
                new Button("❌ Hủy", "batch:no:" + token)));
        drafts.put(account, FocusSlot.EXPENSE_BATCH,new Draft(uid,trip,token,List.copyOf(items),time.now().plusSeconds(300),wallet),time.now().getEpochSecond()+300);
        return new OutgoingMessage(sb + "\nChưa ghi sổ. Có thể nhắn “sửa dòng " + Math.min(2,items.size()) + " thành 30k”. Chọn trong 5 phút nhé.", buttons);
    }

    private Optional<OutgoingMessage> unclear(int index) {
        return Optional.of(OutgoingMessage.of("Mình chưa hiểu khoản thứ " + (index + 1)
                + ". Chưa ghi khoản nào. Bạn gửi lại mỗi dòng một khoản, ví dụ “ăn trưa 16/12 50k”."));
    }

    @Override
    public Optional<String> approval(long uid, long account) {
        Draft d = drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        if (d == null || d.user() != uid || !time.now().isBefore(d.expires())) return Optional.empty();
        return Optional.of(d.items().stream().anyMatch(Item::duplicate)
                ? "Có khoản có thể trùng. Bạn bấm nút trong bản xem trước để chọn lưu. Chưa ghi." : "batch:all:" + d.token());
    }

    @Override
    public String confirm(Long uid, Long account, String data) {
        Draft d = drafts.get(account, FocusSlot.EXPENSE_BATCH,Draft.class);
        if (d == null || uid.longValue() != d.user() || !time.now().isBefore(d.expires())
                || !data.matches("batch:(?:new|all|no):" + d.token()) || !drafts.consume(account, FocusSlot.EXPENSE_BATCH,d))
            return "Yêu cầu đã hết hạn hoặc đã được xử lý.";
        if (data.startsWith("batch:no:")) return "Đã hủy, chưa ghi khoản nào.";
        db.queryForObject("select id from app_user where id=? for update", Long.class, uid);
        var trips = db.queryForList("select id from spending_trip where user_id=? and active=true", Long.class, uid);
        if (!Objects.equals(d.trip(), trips.isEmpty() ? null : trips.getFirst())) return "Chuyến đã thay đổi. Chưa ghi khoản nào.";
        if(d.wallet()!=null && db.queryForObject("select count(*) from finance_wallet where id=? and user_id=? and archived=false",Long.class,d.wallet(),uid)!=1)
            return "Ví đã thay đổi. Chưa ghi.";
        var selected = d.items().stream().filter(i -> !data.startsWith("batch:new:") || !i.duplicate()).toList();
        for (Item i : selected) {
            if (!i.duplicate() && exists(uid, d.trip(), i.day(), i.amount(), i.income()))
                return "Phát hiện thêm khoản có thể trùng. Chưa ghi, bạn gửi lại để kiểm tra nhé.";
        }
        long income = 0, expense = 0;
        for (Item i : selected) {
            db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,category_override,wallet_id) values (?,?,?,?,?,?,?,?)",
                    uid, d.trip(), java.sql.Date.valueOf(i.day()), i.amount(), i.encrypted(), i.income(),i.income()?null:budgets.category(uid,crypto.decryptText(i.encrypted())),d.wallet());
            if (i.income()) income += i.amount();
            else expense += i.amount();
        }
        String warnings = "";
        if (expense > 0) {
            var zone = ZoneId.of(db.queryForObject("select timezone from app_user where id=?",String.class,uid));
            var today = time.nowIn(zone).toLocalDate();
            if (selected.stream().anyMatch(i -> !i.income() && YearMonth.from(i.day()).equals(YearMonth.from(today)))) {
                String alerts = budgets.outlook(uid,today,true);
                if (!alerts.isEmpty()) warnings = "\n" + alerts;
            }
        }
        return "Đã ghi " + selected.size() + " khoản" + (expense == 0 ? "" : " · Chi " + money(expense))
                + (income == 0 ? "" : " · Thu " + money(income)) + warnings;
    }
}
