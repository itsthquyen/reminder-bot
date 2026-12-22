package vn.botnhacviec.spending;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.assistant.CryptoService;
import vn.botnhacviec.assistant.NoteService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.conversation.ConversationFeedback;
import vn.botnhacviec.conversation.ConversationFeedback.Reason;
import vn.botnhacviec.parser.ChatLanguage;
import vn.botnhacviec.parser.TextNormalizer;
import vn.botnhacviec.user.AppUser;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import java.time.Instant;
import java.util.UUID;

import javax.sql.DataSource;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

import static vn.botnhacviec.spending.SpendingText.*;

@Service
public class SpendingService {
    private record Trip(long id, String title, boolean active) {}
    private record Row(long id, LocalDate day, long amount, String label, boolean income, long revision,String category) {}
    private enum Report { EXPENSE, INCOME, BOTH }
    private static final Pattern MEAL = Pattern.compile("\\b(?:an|bua|com) (sang|trua|toi)\\b");
    private static final Pattern FOOD_QUERY = Pattern.compile("\\b(?:an uong|tien an|do an|tien com|an|uong|bua an|com)\\b");
    private static final Pattern COST_QUERY = Pattern.compile("\\b(?:bao nhieu|bao nhiu|bn|bnh|may tien|het may|tong chi|tong tien|chi tiet|thong ke|het nhiu)\\b");

    private static ExpenseCategory expenseFilter(String f) {
        var meal = MEAL.matcher(f);
        if (meal.find()) return ExpenseCategory.find("an " + meal.group(1));
        var item = ExpenseCategory.find(f);
        if (item != null) return item;
        return foodFilter(f).isEmpty() ? null : new ExpenseCategory("Ăn uống", "");
    }

    private static String period(String text) {
        var pair = MONTH_PAIR.matcher(text);
        if (pair.find()) return pair.group();
        var m=Pattern.compile("\\b(?:hom (?:nay|qua|kia)|(?:tuan|thang) (?:nay|truoc)|thang \\d{1,2}(?:/\\d{4})?)\\b").matcher(text);
        return m.find()?m.group():"";
    }

    private static String foodFilter(String f) {
        f = f.replace("du an", "");
        var meal = MEAL.matcher(f);
        if (meal.find()) return "an " + meal.group(1);
        if (FOOD_QUERY.matcher(f).find() && COST_QUERY.matcher(f).find()
                && !f.matches(".*\\b(?:calo|kcal|gam|kilogram|kg|may bua|bao nhieu bua|bao nhieu lan)\\b.*")) return "an uong";
        return "";
    }
    private static final Pattern FIX = Pattern.compile(
            "^(?:/sua(?:@\\w+)?|/edit(?:@\\w+)?|sua(?: lai)?|chinh(?: sua)?(?: lai)?|doi(?: lai)?|cap nhat(?: lai)?)"
            + "( khoan(?: chi| thu)?)? (#)?(\\d{1,18}) (?:(?:thanh|sang|la) )?(.+)$");

    public record TitleEdit(long id,String title,String type) {}
    private static final Pattern TITLE = Pattern.compile(
            "^(?:sua(?: lai)?|chinh sua|doi(?: ten)?|cap nhat) (?:tieu de )?"
            + "(?:(khoan(?: chi| thu)?|giao dich|ghi chu|anh) )?#(\\d{1,18})(?: *: *| +)(.+)$");

    public static Optional<TitleEdit> titleEdit(String input) {
        String text=TextNormalizer.nfc(input.strip()).replaceAll("[ \\t]+"," ");
        var m=TITLE.matcher(ChatLanguage.fold(text));
        if(!m.matches() || text.endsWith("?") || text.matches("(?iuU)^(?:sữa|đợi|đói) .*")) return Optional.empty();
        String type=m.group(1)==null?"":m.group(1);
        String value=text.substring(m.start(3)).replaceFirst("(?iuU)^(?:thành|thanh|sang|là|la) +","").strip();
        if(value.isEmpty() || ChatLanguage.fold(value).matches("thanh|sang|la") ||
                MONEY.matcher(ChatLanguage.fold(normalizeMoney(value))).matches()) return Optional.empty();
        return Optional.of(new TitleEdit(Long.parseLong(m.group(2)),value,type));
    }

    private String renameEntry(long uid,TitleEdit edit,FinanceMemory.State state) {
        long id=edit.id();
        if(edit.type().equals("ghi chu") || edit.type().equals("anh")) return "Không tìm thấy ghi chú #"+id+".";
        if(edit.title().length()>250) return "Tiêu đề tối đa 250 ký tự. Chưa sửa.";
        var rows=db.queryForList("select amount,revision,is_income from spending_entry where user_id=? and id=?",uid,id);
        if(rows.isEmpty()) return "Không tìm thấy mục #"+id+" trong sổ của bạn. Xem “chi tiết thu chi hôm nay” hoặc /ghichu.";
        if(actions.linked(uid,id)) return "Không thể đổi trực tiếp tiêu đề khoản đã liên kết.";
        var row=rows.getFirst();
        boolean income=(boolean)row.get("is_income");
        if(edit.type().equals("khoan chi") && income || edit.type().equals("khoan thu") && !income)
            return "Loại giao dịch không khớp. Chưa sửa.";
        long version=((Number)row.get("revision")).longValue();
        if(state.entry==id && state.revision!=version) return "Khoản đã thay đổi. Hãy xem lại trước khi sửa.";
        if(db.update("update spending_entry set label_enc=?,revision=revision+1 where user_id=? and id=? and revision=?",
                crypto.encryptText(edit.title()),uid,id,version)!=1) return "Khoản đã thay đổi. Chưa sửa.";
        state.entry(id,version+1);
        return "Đã sửa tiêu đề khoản "+(income?"thu":"chi")+" #"+id+" · "+edit.title()+" · "+money(((Number)row.get("amount")).longValue());
    }

    public record Fix(long id, String value) {}

    /** Lệnh sửa tiền: có chữ “khoản”, hoặc mã # kèm số tiền (để không lấn sang “/sua 2 9h” của lịch nhắc). */
    public static Optional<Fix> fixCommand(String raw) {
        String f = ChatLanguage.fold(TextNormalizer.nfc(raw)).replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "").strip();
        var m = FIX.matcher(f);
        if (!m.matches() || m.group(1) == null && (m.group(2) == null || !MONEY.matcher(m.group(4)).matches()))
            return Optional.empty();
        return Optional.of(new Fix(Long.parseLong(m.group(3)), m.group(4)));
    }

    private static final Pattern MONTH_PAIR = Pattern.compile("\\bthang (\\d{1,2})(?:\\s*[-–,]\\s*| (?:va |den |toi )?)(?:thang )?(\\d{1,2})(?:/(\\d{4}))?\\b(?!/)");
    private static final Pattern NET =Pattern.compile("\\b(?:thu chi|chi thu|so du|con lai|con bao nhieu tien|du bao nhieu|tiet kiem duoc|chenh lech|dong tien)\\b");
    private static final Pattern RECEIPTS = Pattern.compile("\\b(?:thu nhap|tong thu|khoan thu|tien vao|thu ve|thu duoc|kiem duoc|nhan (?:duoc )?(?:bao nhieu|bn|may tien)|thu bao nhieu|luong (?:bao nhieu|bn))\\b");
    private static final Pattern START = Pattern.compile("^(?:/chuyen|(?:bat dau|mo|tao) chuyen(?: di choi| di)?)(?:\\s*:\\s*|\\s+)");
    private static final Pattern TRIP_ID = Pattern.compile("(?<!\\S)#(\\d{1,18})\\b");
    private static final String HELP = """
            💰 Sổ thu chi · VND
            • Tạo ví Tiền mặt 2tr · Dùng ví Tiền mặt · Ăn sáng 35k từ ví Tiền mặt
            • Chuyển 500k từ ví A sang ví B · Danh sách ví · Lịch sử chuyển ví
            • Tôi trả 900k tiền ăn chia đều tôi, Nam, Lan · Ứng hộ Nam 200k, Lan 100k
            • /ai ăn sáng 30k, nhận lương 12tr · Chỉ ghi sau khi xác nhận
            • Tôi đang nợ Nam 2tr · Đã trả Nam 500k · Lịch sử nợ Nam · Đã trả hết nợ Nam
            • Vay của Nam 2tr · Nam mượn tôi 500k · Đã trả 300k cho Nam · Công nợ
            • Tháng này đã trả nợ bao nhiêu? · Đã thu hồi nợ tháng trước bao nhiêu?
            • Nam nợ tôi 500k · Nam trả tôi 100k · Ai nợ tôi? · Lịch sử phải thu Nam
            • Đặt ngân sách ăn uống 3tr · Ngân sách ăn uống còn bao nhiêu? · Nếu chi thêm 200k?
            • Lần nào Grab cũng xếp Đi lại · Quy tắc chi tiêu · Bỏ quy tắc #1
            • Trong đó 800k khách sạn, 600k vé xe · Còn lại là ăn uống
            • Sửa thành 80k · Được hoàn 50k tiền áo · Tổng tiền ra hôm nay
            • Gửi lại cùng tên để cập nhật số còn nợ. Nợ được lưu riêng với thu chi.
            • Trưa nay mình ăn mì Indo 20k nhé
            • Mẹ cho 500k · Lương về 12tr
            • Chạy Shopee 350k · Chạy Grab 250k · Thưởng 1tr · Freelance 800k
            • Thu Shopee tháng này · Tiền vào khi chạy Grab tháng 11 và 12 · Còn lương thì sao?
            • Thu chi hôm nay · Tổng thu tháng này · Còn bao nhiêu tiền?
            • Tổng chi theo danh mục tháng này · Tiền xăng tháng 11 · Còn gửi xe thì sao?
            • Sửa xe 250k · Đi chợ 180k · Tiền điện 450k · Mừng cưới 1tr
            • Mai 8h nhắc mua đồ 100k → chỉ đặt lịch
            • Bắt đầu chuyến Đà Lạt
            • “Cơm và trà đá 50k” ghi chung 1 khoản 50.000 đ.
            • “Cơm 40k và trà đá 10k” tách thành 2 khoản. Có thể xuống dòng thay cho “và”. Xem trước rồi bấm lưu.
            • Hôm qua 50k cà phê
            • Hôm nay tiêu bao nhiêu? · Tổng chi tháng này
            • Thu chi từ 15/12 đến 16/12 · Chi tiết thu chi 15/12 - 16/12
            • Tổng hợp theo ngày · Tổng hợp theo tháng
            • Kết thúc chuyến · Danh sách chuyến
            • Tổng chi chuyến #1 · Mở chuyến #1
            • Ngoài chuyến, gửi “ăn sáng 30k”. Dùng +50k hoặc -50k nếu chỉ có số tiền.
            • Tổng thu, tổng chi và chênh lệch chỉ tính các khoản đã ghi.
            • Tổng chi tất cả tháng này · Chi tiết chi tiêu hôm nay
            • Sửa khoản #12 45k (hoặc “đổi #12 thành 45k”) · Xóa khoản #12""";
    private final JdbcTemplate db;
    private final SpendingBatch batch;
    private final DebtBook debts;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinanceMemory memory;
    private final EntryActions actions;
    private final DebtLedger ledger;
    private final FinancePolicy policy;
    private final BudgetBook budgets;
    private final WalletBook wallets;
    private final MoneyPlans plans;
    private final NoteService notes;
    private final ConversationFeedback feedback;
    private record WebKey(long uid,String session) {}
    private record WebReport(Report scope,String category,String period,long expires) {}
    private final java.util.concurrent.ConcurrentHashMap<WebKey,WebReport> webReports=new java.util.concurrent.ConcurrentHashMap<>();
    private record Pending(long user, long id, long amount, long revision, String token, Instant until) {}
    private final vn.botnhacviec.conversation.ConversationFocus pending;

    @org.springframework.scheduling.annotation.Scheduled(fixedDelay = 300000)
    void expire() {
        memory.expire();
        webReports.values().removeIf(r->r.expires()<=memory.now());
    }

    public void forgetWeb(long uid) {
        webReports.keySet().removeIf(k->k.uid()==uid);
    }

    public void forget(Long account) {
        clear(account);
        pending.clear(account,-3);
        pending.clear(account,-4);
        pending.clear(account,-5);
    }

    @Transactional
    public Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction) {
        if (!policy.writable(user.getId())) return reply(FinancePolicy.PAUSED);
        var local = time.nowIn(user.zone());
        var rows = voice ? MediaMoney.voice(text,local) : MediaMoney.receipt(text,local.toLocalDate(),direction);
        if (rows.isEmpty()) return Optional.empty();
        return Optional.of(batch.media(user.getId(),account,rows,wallets.primary(user.getId())));
    }

    public void clear(Long account) {
        batch.clear(account);
        pending.clear(account,-2);
        memory.clear(account);
    }

    public SpendingService(DataSource ds, CryptoService crypto, TimeProvider time, SpendingBatch batch, FinanceMemory memory, DebtLedger ledger, EntryActions actions,
                           vn.botnhacviec.conversation.ConversationFocus pending, FinancePolicy policy,BudgetBook budgets,ConversationFeedback feedback,WalletBook wallets,MoneyPlans plans,NoteService notes) {
        this.notes=notes;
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
        debts = new DebtBook(ledger);
        this.crypto = crypto;
        this.time = time;
    }

    // ------------------------------------------------------------------ cho lớp hiểu câu đời thường (chỉ đọc, trừ ba hàm sửa cuối)

    public record EntryView(long id,String label,long amount,boolean income,LocalDate day) {}
    public record Balance(String name,long amount,boolean receivable) {}

    @Transactional(readOnly=true)
    public List<EntryView> latest(long uid,int limit) {
        return db.query("select id,label_enc,amount,is_income,spent_on from spending_entry where user_id=? and refund_of is null order by id desc limit "+Math.min(limit,100),
                (rs,i)->new EntryView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getBoolean(4),rs.getDate(5).toLocalDate()),uid);
    }
    /** Có đúng cụm tiền rõ ràng, dùng để mô tả mẫu câu người dùng dạy. */
    public static boolean moneyStatement(String text) { return MoneyIntent.money(ChatLanguage.fold(normalizeMoney(text))); }
    /** Người dùng gõ chữ đồng ý thay vì bấm nút lưu bản nháp nhiều khoản. */
    @Transactional
    public Optional<String> approveBatch(long uid,long account) {
        return batch.approval(uid,account).map(data->data.startsWith("batch:")?confirm(uid,account,data):data);
    }
    /** Các dòng của bản nháp nhiều khoản đang chờ lưu. */
    public List<EntryView> draft(long uid,long account) { return batch.lines(uid,account); }
    public OutgoingMessage editDraft(long uid,long account,int row,long amount) { return batch.change(uid,account,row,amount); }
    public OutgoingMessage addToDraft(long uid,long account,String label,long amount) { return batch.add(uid,account,label,amount); }
    /** Bot đang hỏi thêm điều gì về tiền: UNIT, DIRECTION…, null nếu không hỏi gì. */
    public String pendingAction(long uid,long account) {
        var p=memory.load(uid,account).pending;
        return p==null || memory.now()>=p.expires()?null:p.action();
    }
    public String pendingText(long uid,long account) {
        var p=memory.load(uid,account).pending;
        return p==null || p.text()==null?"":p.text();
    }
    public boolean deletePending(long account) { return pending.get(account,-2,Pending.class)!=null; }
    public List<Balance> balances(long uid) {
        return ledger.all(uid).stream().filter(d->d.amount()>0).map(d->new Balance(d.name(),d.amount(),d.receivable())).toList();
    }
    /** Khoản nợ đang nói tới trong chat này. */
    public Optional<Balance> lastBalance(long uid,long account) {
        long id=memory.load(uid,account).debt;
        return ledger.all(uid).stream().filter(d->d.id()==id && d.amount()>0).findFirst().map(d->new Balance(d.name(),d.amount(),d.receivable()));
    }
    public List<String> walletNames(long uid) { return wallets.list(uid).stream().filter(w->!w.archived()).map(WalletBook.Wallet::name).toList(); }
    /** Đang chờ người dùng đồng ý, hủy hoặc bổ sung cho một thao tác tiền. */
    public boolean awaiting(long uid,long account) { return memory.load(uid,account).pending!=null; }
    /** Khoản đang nói tới ngay trước tin này, 0 nếu đã đổi chủ đề. */
    public long entryFocus(long uid,long account) { return memory.load(uid,account).entry; }
    /** Việc vừa làm với khoản nợ đang nói tới là một lần trả. */
    public boolean lastDebtWasPayment(long uid,long account) {
        long id=memory.load(uid,account).debt;
        if(id==0) return false;
        var history=ledger.history(uid,id);
        return !history.isEmpty() && history.getFirst().kind().matches("PAY|CORRECT|UNDO");
    }
    public String budgetFocus(long uid,long account) { return memory.load(uid,account).budget; }
    /** Tên nhóm chi có trong câu, ví dụ “Ăn uống”. */
    public String categoryIn(String folded) {
        return ExpenseCategory.GROUPS.stream().filter(g->(" "+folded+" ").contains(" "+ChatLanguage.fold(g)+" ")).findFirst().orElse(null);
    }
    public String exactCategory(String folded) {
        return ExpenseCategory.GROUPS.stream().filter(g->ChatLanguage.fold(g).equals(folded)).findFirst().orElse(null);
    }
    /** Số đồng của một cụm tiền như 45k, 1tr2, 50.000đ. 0 nếu không đọc được. */
    public long value(String amount) {
        var m=MONEY.matcher(ChatLanguage.fold(normalizeMoney(amount)));
        try { return m.matches()?parseAmount(m.group(1),m.group(2)):0; }
        catch(IllegalArgumentException|ArithmeticException e) { return 0; }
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

    /** Khoản chi lớn nhất của kỳ, để câu "xóa khoản đó" ngay sau trỏ đúng khoản. */
    @Transactional(readOnly=true)
    public Optional<Long> largestId(long uid,String period,LocalDate today) {
        LocalDate[] span=span(period,today);
        return db.queryForList("select id from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 1",
                Long.class,uid,java.sql.Date.valueOf(span[0]),java.sql.Date.valueOf(span[1])).stream().findFirst();
    }

    @Transactional(readOnly=true)
    public String largest(long uid,String period,LocalDate today) {
        LocalDate[] span=span(period,today);
        var rows=db.query("select id,label_enc,amount,is_income,spent_on from spending_entry where user_id=? and is_income=false and refund_of is null and spent_on between ? and ? order by amount desc,id desc limit 3",
                (rs,i)->new EntryView(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),false,rs.getDate(5).toLocalDate()),uid,java.sql.Date.valueOf(span[0]),java.sql.Date.valueOf(span[1]));
        if(rows.isEmpty()) return "Chưa có khoản chi nào "+period+".";
        var out=new StringBuilder("📊 Khoản chi lớn nhất "+period);
        for(var r:rows) out.append("\n• ").append(r.label()).append(" · ").append(money(r.amount())).append(" · ").append(DAY.format(r.day())).append(" (#").append(r.id()).append(")");
        return out.append("\nXem theo nhóm: “tổng chi theo danh mục ").append(period).append("”.").toString();
    }

    @Transactional(readOnly=true)
    public String average(long uid,LocalDate today) {
        LocalDate first=today.withDayOfMonth(1);
        long total=db.queryForObject("select coalesce(sum(case when refund_of is null then amount else -amount end),0) from spending_entry where user_id=? and is_income=false and spent_on between ? and ?",
                Long.class,uid,java.sql.Date.valueOf(first),java.sql.Date.valueOf(today));
        int days=today.getDayOfMonth();
        return "📊 Tháng này bạn chi trung bình "+money(total/days)+" mỗi ngày · Tổng "+money(total)+" trong "+days+" ngày.";
    }

    private String change(long uid,long id,String sql,Object value,String done) {
        if(!policy.writable(uid)) return FinancePolicy.PAUSED;
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        if(actions.linked(uid,id)) return "Khoản này đã tách, hoàn hoặc liên kết nên chưa sửa trực tiếp được. Hãy sửa trên web.";
        return db.update("update spending_entry set revision=revision+1,"+sql+" where user_id=? and id=?",value,uid,id)==1?done:"Không tìm thấy khoản này.";
    }
    @Transactional
    public String moveEntry(long uid,long id,LocalDate day) {
        return change(uid,id,"spent_on=?",java.sql.Date.valueOf(day),"Đã sửa khoản #"+id+" sang ngày "+DAY.format(day)+".");
    }
    @Transactional
    public String flipEntry(long uid,long id,boolean income) {
        return change(uid,id,"category_override=null,is_income=?",income,"Đã sửa khoản #"+id+" thành khoản "+(income?"thu":"chi")+".");
    }
    @Transactional
    public String tagEntry(long uid,long id,String category) {
        return change(uid,id,"category_override=?",category,"Đã sửa khoản #"+id+" sang nhóm "+category+".");
    }

    private List<Trip> trips(long user) {
        return db.query("select id,title_enc,active from spending_trip where user_id=? order by id desc",
                (rs, i) -> new Trip(rs.getLong(1), crypto.decryptText(rs.getString(2)), rs.getBoolean(3)), user);
    }

    @Transactional
    public void moveUser(long from, long to) {
        db.update("delete from finance_proposal where user_id in (?,?)",from,to);
        db.update("update finance_wallet set user_id=?,is_default=false where user_id=?",to,from);
        db.update("delete from personal_context where user_id in (?,?)",from,to);
        db.update("delete from personal_receipt where account_id in (select id from channel_account where user_id in (?,?))",from,to);
        db.update("update personal_item set user_id=? where user_id=?",to,from);
        db.update("update spending_trip set user_id=?, active=false where user_id=?", to, from);
        db.update("update spending_entry set user_id=? where user_id=?", to, from);
        db.update("delete from conversation_focus where account_id in (select id from channel_account where user_id in (?,?))",from,to);
        db.update("delete from finance_session where user_id in (?,?)",from,to);
        for(String table:List.of("debt_event","finance_receipt","spending_part","finance_budget","finance_rule","conversation_feedback","wallet_transfer","shared_bill","shared_phrase"))
            db.update("update "+table+" set user_id=? where user_id=?",to,from);
        db.update("update personal_debt set user_id=? where user_id=?", to, from);
    }

    @Transactional
    public Optional<OutgoingMessage> handle(AppUser user, Long account, String raw, vn.botnhacviec.channel.IncomingMessage msg, TransactionInterpreter.Result ai) {
        long started=System.nanoTime();
        if(ChatLanguage.fold(raw).matches("/hieusai|bot chua hieu gi|thong ke cau chua hieu")) {
            clear(account);
            return reply(feedback.describe(user.getId(),time.nowIn(user.zone()).toLocalDate()));
        }
        if(!policy.writable(user.getId())) {
            clear(account);
            String input=ChatLanguage.fold(raw);
            if(input.matches("(?s).*(?:\\bnhac\\b|^ghi:|^luu |^tim ).*")) return Optional.empty();
            var read=ask(user,raw);
            if(read.isPresent() && !MoneyIntent.money(input)) return reply(read.get());
            if(read.isPresent() || MoneyIntent.money(input) || input.matches(".*\\b(?:no|tra|chi|thu|chuyen|dong y|xac nhan)\\b.*"))
                return reply(FinancePolicy.PAUSED);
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
        String topic=ChatLanguage.fold(raw).replaceFirst("[.!?]+$","").strip();
        if(state.pending!=null && state.pending.action().equals("NO_SOURCE") && topic.matches("xac nhan [0-9]{6}")) {
            var draft=state.pending;
            state.pending=null;
            if(memory.now()>=draft.expires() || !raw.strip().endsWith(" "+draft.amount())) {
                memory.clear(account);
                return reply("Mã không khớp hoặc đã hết hạn. Chưa ghi.");
            }
            raw=draft.text();
        } else if(msg.channel()==vn.botnhacviec.channel.Channel.ZALO && (sourceId==null || sourceId.isBlank()) &&
                MoneyIntent.money(ChatLanguage.fold(normalizeMoney(raw))) && !raw.contains("?") && !ChatLanguage.password(raw) &&
                !topic.matches("(?s).*(?:\\b(?:nhac|ghi chu|luu|tim|ngay mai|bao nhieu|tong chi|tong thu)\\b|^ghi:|^/).*")) {
            long code=java.util.concurrent.ThreadLocalRandom.current().nextLong(100000,1000000);
            state.ask("NO_SOURCE",0,0,code,raw,memory.now());
            memory.save(uid,account,state);
            return reply("Tin Zalo thiếu mã giao dịch. Chưa ghi. Nếu đây là yêu cầu mới, nhắn “xác nhận "+code+"” trong 5 phút.");
        }
        if(topic.matches("(?:quay lai|tiep tuc)(?: khoan no| so no| phai thu| thu chi| bao cao| giao dich)")) {
            boolean finance=topic.matches(".*(thu chi|bao cao|giao dich)$");
            var previous=pending.get(account,finance?-4:topic.endsWith("phai thu")?-5:-3,FinanceMemory.State.class);
            clear(account);
            if(previous==null) return reply("Chủ đề đã hết hạn. Hãy hỏi lại theo tên hoặc ngày.");
            previous.pending=null;
            if(!finance) {
                var debt=ledger.all(uid).stream().filter(d->d.id()==previous.debt).findFirst();
                if(debt.isEmpty() || (topic.endsWith("phai thu") && !debt.get().receivable()))
                    return reply("Chưa xác định được người cần xem. Hỏi “tôi nợ ai?” hoặc “ai nợ tôi?”.");
                memory.save(uid,account,previous);
                var d=debt.get();
                return reply((d.receivable()?d.name()+" còn nợ bạn":"Bạn còn nợ "+d.name())+" "+money(d.amount())+".");
            }
            if(previous.entry!=0) {
                var labels=db.queryForList("select label_enc from spending_entry where user_id=? and id=? and revision=?",String.class,uid,previous.entry,previous.revision);
                if(labels.isEmpty()) return reply("Khoản này đã thay đổi. Hãy xem lại danh sách.");
                memory.save(uid,account,previous);
                return reply("Đang xem khoản #"+previous.entry+" · "+crypto.decryptText(labels.getFirst())+". Bạn có thể nhắn “sửa thành 50k”.");
            }
            if(previous.report==null) return reply("Không còn báo cáo để mở lại.");
            var report=previous.report;
            String filter=(report.trip()==null?"tat ca":"chuyen #"+report.trip())+" "+report.category()+" "+report.period();
            String query=switch(report.scope()) {case "BOTH"->"thu chi ";case "INCOME"->"tong thu ";default->"tong chi ";};
            var answer=respond(user,account,(query+filter).strip(),previous);
            memory.save(uid,account,previous);
            return answer.map(OutgoingMessage::of);
        }
        if(msg.replyTo()!=null && ChatLanguage.fold(raw).matches("(?:\\d+.* thoi|(?:sua |doi thanh |trong do |bao gom |con lai la ).*)")) {
            var ref=memory.target(uid,account,msg.replyTo());
            if(ref==null) return reply("Không tìm thấy giao dịch trong tin được trả lời. Chưa ghi.");
            state.entry(ref.id(),ref.revision());
            state.pending=null;
            if(Character.isDigit(raw.charAt(0))) raw="sửa thành "+raw;
        }
        var title=titleEdit(raw);
        Optional<OutgoingMessage> result;
        if(title.isPresent()) {
            state.pending=null;
            pending.clear(account,-2);
            result=reply(renameEntry(uid,title.get(),state));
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
                pending.put(account,state.debt==0?-4:
                        ledger.side(uid,true).stream().anyMatch(d->d.id()==state.debt)?-5:-3,state,memory.now()+900);
            memory.record(uid,account,sourceId,result.get(),msg.nativeId(),state);
        }
        return result;
    }

    public void delivered(long account,String source) { memory.delivered(account,source); }

    public Optional<Long> debtForReminder(long uid,long account,String text) {
        String f=ChatLanguage.fold(text).replaceFirst("[.!]+$","");
        if(!f.contains("nhac") || !f.contains("tra ")) return Optional.empty();
        var state=memory.load(uid,account);
        var matches=ledger.side(uid,false).stream().filter(d->d.amount()>0 && (
                f.endsWith("tra not") && d.id()==state.debt ||
                f.endsWith("tra no "+ChatLanguage.fold(d.name())) ||
                f.endsWith("tra "+ChatLanguage.fold(d.name())))).toList();
        return matches.size()==1?Optional.of(matches.getFirst().id()):Optional.empty();
    }

    private static Report reportScope(String f) {
        if (NET.matcher(f).find()) return Report.BOTH;
        return RECEIPTS.matcher(f).find() || IncomeSource.query(f) ? Report.INCOME : Report.EXPENSE;
    }

    private static String reportLanguage(String f) {
        if (MoneyIntent.money(f)) return f;
        return f.replaceAll("\\b(?:thg ?|t)(0?[1-9]|1[0-2])\\b", "thang $1")
                .replaceAll("\\b(?:thang roi|thang vua roi)\\b", "thang truoc")
                .replaceAll("\\b(?:tu )?dau thang(?: nay)?(?: (?:den|toi) (?:gio|nay))?\\b", "thang nay")
                .replaceAll("^(?:nay|bua nay) (?=chay |kiem |thu |luong )", "hom nay ")
                .replaceAll("^(?:qua|bua qua) (?=chay |kiem |thu |luong )", "hom qua ")
                .replaceAll("\\b(?:bnh|bnhiu|bao nhiu|duoc nhieu|dc nhieu|may dong)\\b", "bao nhieu");
    }

    private static String reportFilter(Report scope, String f) {
        if (scope == Report.INCOME) {
            var source = IncomeSource.find(f);
            return source == null ? "" : ChatLanguage.fold(source.title);
        }
        var item = scope == Report.EXPENSE ? expenseFilter(f) : null;
        return item == null ? "" : ChatLanguage.fold(item.name());
    }

    @Transactional(readOnly=true)
    public Optional<String> webAsk(AppUser user,String session,String text) {
        var key=new WebKey(user.getId(),session);
        var prior=webReports.remove(key);
        String f=reportLanguage(ChatLanguage.fold(text).replaceFirst("[.!?]+$","").strip());
        if(prior!=null && prior.expires()>memory.now()) {
            String prefix=switch(prior.scope()) {case BOTH->"thu chi "; case INCOME->"tong thu ";default->"tong chi ";};
            if(prior.scope()==Report.INCOME && IncomeSource.followUp(f))
                text="tong thu "+f+" "+prior.period();
            else if(f.matches("(?:the |con )?(?:hom nay|hom qua|hom kia|thang nay|thang truoc|tuan nay|tuan truoc|thang \\d{1,2}(?:/\\d{4})?)(?: thi sao)?"))
                text=prefix+f+" "+prior.category();
            else if(ExpenseCategory.followUp(f))
                text="tong chi "+f+" "+prior.period();
        }
        var result=ask(user,text);
        if(result.isPresent() && result.get().startsWith("📊")) {
            String query=reportLanguage(ChatLanguage.fold(text));
            var scope=reportScope(query);
            webReports.put(key,new WebReport(scope,reportFilter(scope,query),period(query),memory.now()+900));
        }
        return result;
    }

    @Transactional(readOnly=true)
    public Optional<String> ask(AppUser user,String text) {
        String f=reportLanguage(ChatLanguage.fold(text).replaceFirst("[.!?]+$","").strip());
        if(ChatLanguage.password(text)) return Optional.empty();
        long uid=user.getId();
        if(f.matches("danh sach vi|so du vi|tong tien cac vi|cac vi")) return Optional.of(wallets.show(uid));
        if(f.matches("lich su (?:ung ho|chuyen vi)")) return Optional.of(plans.history(uid,f.contains("chuyen vi")));
        LocalDate today=time.nowIn(user.zone()).toLocalDate();
        String paymentReport=debts.paymentReport(uid,f,today);
        if(paymentReport!=null) return Optional.of(paymentReport);
        String alias=DebtLanguage.queryAlias(f);
        if(alias!=null) return Optional.ofNullable(debts.handle(uid,alias+"?",today,new FinanceMemory.State(),null,memory.now()));
        var debtQuery=DebtLanguage.parse(TextNormalizer.nfc(text.strip()).replaceFirst("[.!?]+$","").strip());
        if(debtQuery!=null && (debtQuery.kind()==DebtLanguage.Kind.ASK_DUE || debtQuery.kind()==DebtLanguage.Kind.ASK_OWE))
            return Optional.ofNullable(debts.handle(uid,debtQuery.canonical()+"?",today,new FinanceMemory.State(),null,memory.now()));
        if(f.matches("cong no|no hai chieu|tong hop cong no"))
            return Optional.ofNullable(debts.handle(uid,text,today,new FinanceMemory.State(),null,memory.now()));
        if(f.matches("(?:ngan sach|han muc)(?: .*)?|quy tac chi tieu") && !MoneyIntent.money(f))
            return Optional.ofNullable(budgets.handle(uid,text+"?",today,new FinanceMemory.State(),null,memory.now()));
        if(f.matches("(?:toi |minh )?(?:dang |con )?no (?:ai|.* bao nhieu(?: tien)?)|so no|tong no|ai no toi|ai con no toi|so phai thu|tong phai thu|.+ no toi bao nhieu|lich su phai thu .*|lich su no .*")
                && !MoneyIntent.money(f)) {
            var state=new FinanceMemory.State();
            return Optional.ofNullable(debts.handle(uid,f.startsWith("lich su")?text:text+"?",today,state,null,memory.now()));
        }
        if((reportScope(f)==Report.INCOME || ExpenseCategory.query(f) || f.matches(".*\\b(thu chi|tong thu|tong chi|tong tien ra|chi tieu|thu nhap|tien an|an uong|di lai|mua sam|luu tru|sinh hoat|con bao nhieu tien)\\b.*"))
                && !MoneyIntent.money(f) && !f.contains("chuyen")) {
            var scope=reportScope(f);
            try { return Optional.ofNullable(summary(uid,null,f,today,scope,new FinanceMemory.State())); }
            catch(DateTimeException | IllegalArgumentException ex) { return Optional.of("Kiểm tra lại khoảng ngày."); }
        }
        if(MoneyIntent.money(f) || f.matches(".*\\b(tra no|so no|khoan chi|khoan thu|ngan sach|han muc|phai thu|da tra|toi no)\\b.*"))
            return Optional.of("Hỏi đáp chỉ tra cứu. Mở Thu chi hoặc nhắn bot riêng để ghi giao dịch.");
        return Optional.empty();
    }

    private static final Pattern RECENT_CORRECTION = Pattern.compile(
            "^(?:sua|doi)(?: lai)? (?:cai|khoan|giao dich) (?:vua roi|vua ghi|hoi nay|luc nay) (?:thanh|sang) (\\d+(?:k|tr|d))$");

    private Optional<OutgoingMessage> withWallet(AppUser user,long account,String raw,FinanceMemory.State s,
                                                 TransactionInterpreter.Result ai) {
        long uid=user.getId(),now=memory.now();
        LocalDate today=time.nowIn(user.zone()).toLocalDate();
        String text=TextNormalizer.nfc(raw.strip()).replaceAll("[ \\t]+"," ");
        String f=ChatLanguage.fold(text).replaceFirst("[.!]+$","").strip();
        // “khoan” trong “sua khoan vua ghi” là danh từ, không phải yêu cầu tạm dừng.
        if(ai==null && !RECENT_CORRECTION.matcher(f).matches() && vn.botnhacviec.parser.NaturalVietnamese.hypothetical(IncomeSource.intentText(text))
                && !f.matches("(?s).*(?:\\b(?:nhac|dat lich|hen gio|ghi chu|luu|tim)\\b|^ghi:|^note:|^/).*")) {
            s.pending=null;
            pending.clear(account,-2);
            return reply("Câu này chưa xác định giao dịch đã xảy ra. Chưa ghi tiền.");
        }
        var draft=s.pending;
        boolean approval=f.matches("dong y|xac nhan|ok|co");
        if(draft!=null && draft.action().equals("PLAN") && approval) { 
            s.pending=null;
            if(now>=draft.expires()) return reply("Bản xem trước đã hết hạn. Chưa ghi.");
            var plan=plans.decode(draft.text());
            try {
                String result=plans.commit(uid,plan,today);
                s.debt(0);
                return reply(result);
            } catch(IllegalArgumentException ex) {
                org.springframework.transaction.interceptor.TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
                return reply(ex.getMessage()+" Chưa ghi.");
            }
        }
        if(draft!=null && draft.action().equals("PEOPLE") && now<draft.expires() && !raw.contains("?")
                && !f.matches("huy|thoi|khong|bo qua|.*\\b(?:thu chi|tong|hom nay|hom qua|thang nay|thang truoc|ghi chu|nhac|so du|ngan sach|danh sach|bao nhieu|lich su|tuan nay|tai khoan|no ai|ai no)\\b.*") && text.matches("[\\p{L} ,;&'-]{1,300}")) {
            String[] names=text.split("(?iuU)\\s*[,;]\\s*|\\s+(?:và|va|với|voi|&)\\s+");
            s.pending=null;
            if(names.length!=draft.target()-1) return reply("Số tên chưa khớp. Gửi lại hóa đơn và danh sách, chưa ghi.");
            text="tôi trả "+draft.amount()+"đ chia đều tôi, "+text;
            f=ChatLanguage.fold(text);
        }
        if(f.matches("huy|thoi|khong|bo qua") && draft!=null) return route(user,account,raw,s);
        if(ai==null && (f.matches("(?s)^(?:ghi:|ghi chu |luu |tim |note:|nhac |dat lich |hen gio ).*") ||
                f.matches("(?s).*\\b(?:nhac|dat lich|hen gio)\\b.*") || ChatLanguage.password(text)))
            return route(user,account,raw,s);
        if(f.matches("lich su (?:chuyen vi|ung ho)\\??")) { 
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
        boolean continued=draft!=null && now<draft.expires() && (approval || f.matches("da tra roi|u da tra roi|tra them|vay them|nhan lai|cho vay them|giu tong|doi tong|k|tr|d")
                || draft.action().matches("PEOPLE|UNIT|WHO|PAY_AMOUNT|DIRECTION|BONUS"));
        Long selected=continued?s.wallet:defaultId;
        try {
            var decision=plans.parse(uid,text,today,ai,selected);
            if(decision!=null) {
                s.pending=null;
                pending.clear(account,-2);
                if(decision.answer()!=null) return reply(decision.answer());
                s.ask("PLAN",0,0,0,plans.encode(decision.plan()),now);
                return reply("Xem trước · "+decision.plan().preview()+"\nChưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.");
            }
            var choice=wallets.select(uid,text,selected);
            if(choice.wallet()!=null) wallets.require(uid,choice.wallet());
            s.wallet=choice.wallet();
            if(!text.equals(choice.text())) {
                if(f.matches(".*\\b(?:tong chi|tong thu|thu chi|thong ke|bao cao|bao nhieu)\\b.*")) return reply("Để kiểm tra số dư từng ví, nhắn “danh sách ví”. Chưa ghi.");
                if(raw.contains("?") || !MoneyIntent.money(ChatLanguage.fold(normalizeMoney(choice.text()))))
                    return reply("Hãy ghi rõ số tiền kèm tên ví. Chưa ghi.");
                text=choice.text();
            }
        } catch(IllegalArgumentException | ArithmeticException ex) {
            s.pending=null;
            return reply("Chưa ghi. "+(ex instanceof IllegalArgumentException?ex.getMessage():"Kiểm tra số tiền."));
        }
        return route(user,account,text,s);
    }

    private Optional<OutgoingMessage> route(AppUser user,Long account,String raw,FinanceMemory.State state) {
        long uid=user.getId();
        long now=memory.now();
        var p=state.pending;
        state.pending=null;
        var old=pending.get(account,-2,Pending.class);
        String intent = ChatLanguage.fold(raw).strip().replaceFirst("[.!]+$", "");
        if (p != null && intent.matches("(?:thoi |a )?(?:dung sua|khoan sua|khoi sua|huy sua|giu lai|giu nguyen|bo qua|khong sua|ko sua|cai vua roi huy)(?: nua| di| dau)?"))
            return reply("Đã hủy, chưa ghi thay đổi.");
        if (intent.equals("xac nhan xoa khoan")) {
            if (old == null) return reply("Không có yêu cầu xóa khoản còn hiệu lực. Chưa xóa gì.");
            return reply(confirm(uid, account, "spend:y:" + old.token()));
        }
        if(old!=null) pending.clear(account,-2);
        var correction = RECENT_CORRECTION.matcher(intent);
        if (correction.matches()) {
            if (state.entry == 0 || p != null || !state.shown.isEmpty())
                return reply("Chưa rõ giao dịch. Hãy xem lại chi tiết thu chi rồi chọn mã khoản.");
            return route(user,account,"sửa thành " + correction.group(1),state);
        }
        if (old != null && intent.matches("(?:thoi )?(?:dung xoa|khoan xoa|giu lai|huy xoa|khong xoa|ko xoa|giu nguyen|huy)(?: nua| di)?"))
            return reply("Đã giữ giao dịch.");
        var ordinalDelete = Pattern.compile("^xoa (?:khoan|giao dich) (dau tien|cuoi|cuoi cung|thu (?:nhat|hai|ba|[1-9][0-9]?))(?: di)?$").matcher(intent);
        if (ordinalDelete.matches()) {
            int index = switch (ordinalDelete.group(1)) {
                case "dau tien", "thu nhat" -> 1;
                case "thu hai" -> 2;
                case "thu ba" -> 3;
                case "cuoi", "cuoi cung" -> state.shown.size();
                default -> Integer.parseInt(ordinalDelete.group(1).substring(4));
            };
            if (index < 1 || index > state.shown.size() || p != null)
                return reply("Không thấy vị trí này. Hãy mở lại chi tiết thu chi. Chưa xóa gì.");
            var ref = state.shown.get(index - 1);
            state.entry(ref.id(),ref.revision());
            return normal(user,account,"xóa khoản #" + ref.id(),null,state);
        }
        if (intent.matches("(?:xoa|bo|huy) (?:khoan(?: chi| thu)?|giao dich|cai) (?:nay|do|vua roi|vua ghi|hoi nay|luc nay)(?: di)?"
                + "|(?:cai|khoan|giao dich) (?:vua roi|luc nay|hoi nay|nay) (?:huy|xoa)(?: di)?")) {
            if (state.entry == 0 || p != null || !state.shown.isEmpty())
                return reply("Chưa rõ khoản cần xóa. Hãy xem chi tiết thu chi rồi nhắn “xóa khoản #…”.");
            return normal(user,account,"xóa khoản #" + state.entry,null,state);
        }
        String text=normalizeMoney(TextNormalizer.nfc(raw.strip()).replaceAll("[ \\t]+"," "));
        if(ChatLanguage.fold(text).matches("^nay (?:an|chi|thu|mua|di|uong|tieu|het|ton) .*")) text="hôm "+text;
        String f=ChatLanguage.fold(text).replaceFirst("[.!?]+$","").strip();
        if(p!=null && p.action().equals("REPEAT") && p.expires()>now && f.matches("dong y|xac nhan") && !raw.contains("?")) {
            var trips=db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
            if(p.target()!=(trips.isEmpty()?0:trips.getFirst()) || p.revision()!=time.nowIn(user.zone()).toLocalDate().toEpochDay())
                return reply("Ngày hoặc chuyến đã đổi. Chưa ghi khoản lặp.");
            state.recentUntil=0;
            return normal(user,account,p.text(),old,state);
        }
        if(f.matches("(?:cai |khoan |giao dich )?(?:hoi nay|vua roi|luc nay)(?: a)?|khoan gan nhat")) {
            if(state.entry==0) return reply("Bạn muốn xem khoản nào? Nhắn “chi tiết thu chi hôm nay” để chọn.");
            var labels=db.queryForList("select label_enc,amount,is_income from spending_entry where user_id=? and id=?",uid,state.entry);
            if(labels.isEmpty()) return reply("Khoản vừa xem đã bị xóa.");
            var row=labels.getFirst();
            return reply("#"+state.entry+" · "+crypto.decryptText((String)row.get("label_enc"))+" · "+
                    ((boolean)row.get("is_income")?"+":"−")+money(((Number)row.get("amount")).longValue())+
                    "\nCó thể nhắn “sửa thành 50k” hoặc “khoản này là hôm qua”.");
        }
        if(f.contains("thu chi") && f.matches(".*\\bno\\b.*"))
            return reply("Bạn muốn xem số nợ hay chênh lệch thu chi? Hỏi “tôi nợ ai?” hoặc “thu chi hôm nay”.");
        if(text.contains("?") && f.matches("^(?:dong y|xac nhan|ok|co|sua .*|doi .*|xoa khoan .*)"))
            return reply("Mình chưa thay đổi gì. Gửi lại yêu cầu rõ ràng để tiếp tục.");
        if(p!=null && f.matches("huy|thoi|bo qua|khong")) return reply("Đã hủy, chưa ghi thay đổi.");
        if(p!=null && now>=p.expires()) {
            p=null;
            if(f.matches("dong y|xac nhan|ok|co")) return reply("Yêu cầu đã hết hạn. Chưa ghi.");
        }
        if(!f.matches("(?s)^(?:ghi:|ghi chu |note:|luu |tim |nhac |dat lich |hen gio ).*") && !ChatLanguage.password(text)) {
            LocalDate day=time.nowIn(user.zone()).toLocalDate();
            if(ChatLanguage.negative(IncomeSource.intentText(text)) && !f.contains("nhac") &&
                    (MoneyIntent.money(f) || f.matches(".*\\b(?:tra|vay|no)\\b.*")))
                return reply("Đây là câu phủ định hoặc chưa thực hiện. Mình chưa ghi tiền.");
            if(p!=null && p.action().equals("UNIT") && !text.contains("?")) {
                String answer=f.matches("k|nghin|ngan|tr|trieu|d|dong") && p.amount()>0?p.amount()+f:f;
                var money=MONEY.matcher(answer);
                if(money.matches() && money.group(2)!=null) {
                    String completed=(p.text()+" "+answer).strip();
                    return route(user,account,completed,state);
                }
            }
            if(!f.contains("nhac") && f.matches(".*\\b\\d+ *(?:lit|xi|chai)(?: thoi| nha| nhe)?[.!?]*$")) {
                if(!text.contains("?")) state.ask("UNIT",0,0,0,text.replaceFirst("(?iuU)\\b\\d+ *(?:lít|lit|xị|xi|chai)\\b.*$","").strip(),now);
                return reply("“"+f.replaceFirst("^.*\\b(\\d+ *(?:lit|xi|chai)).*$","$1").replace("xi","xị").replace("lit","lít")+"” là bao nhiêu đồng? Gửi số tiền đầy đủ như “300k” để tránh nhầm số lượng. Chưa ghi.");
            }
            if(f.matches(".*\\b(?:mua|chi|tieu|do xang|an|uong|tra|vay|no|luong|nhan|taxi|grab)\\b.* \\d{1,3}$")
                    && !f.contains("nhac") && !f.contains("thang ") && !f.contains("ngay ") && !MoneyIntent.money(f)) {
                if(!text.contains("?")) state.ask("UNIT",0,0,Long.parseLong(f.substring(f.lastIndexOf(' ')+1)),
                        text.substring(0,text.lastIndexOf(' ')),now);
                return reply("Số tiền chưa có đơn vị. Nhắn “k”, “tr”, “đ” hoặc gửi số tiền đầy đủ. Chưa ghi.");
            }
            String budget=budgets.handle(uid,text,day,state,p,now);
            if(budget!=null) return reply(budget);
            if(f.matches("^(?:neu |gia su )(?:toi |minh )?(?:mua|chi|dong|tieu) .*")) {
                var price=MONEY.matcher(f);
                if(!price.find() || price.group(2)==null) return reply("Bạn muốn thử khoản chi bao nhiêu? Ví dụ “nếu mua áo 300k thì còn bao nhiêu?”. Chưa ghi.");
                try {
                    long cost=parseAmount(price.group(1),price.group(2));
                    if(cost<=0 || cost>999999999999L || price.find() || f.contains("thang truoc") || f.contains("thang sau"))
                        return reply("Gửi một khoản cần thử cho tháng này. Chưa ghi.");
                    long net=db.queryForObject("select coalesce(sum(case when is_income or refund_of is not null then amount else -amount end),0) from spending_entry where user_id=? and spent_on between ? and ?",
                            Long.class,uid,day.withDayOfMonth(1),day);
                    return reply("Mô phỏng tháng này · cá nhân và mọi chuyến\nThu trừ chi đã ghi "+money(net)+
                            ". Nếu chi "+money(cost)+" thì còn "+money(Math.subtractExact(net,cost))+". Chưa ghi chi. Không gồm số dư đầu kỳ và tiền gốc vay.");
                } catch(ArithmeticException|IllegalArgumentException ex) { return reply("Số tiền không hợp lệ. Chưa ghi."); }
            }
            if(f.matches("^(?:toi |minh )?(?:da |vua )?rut (?:tien |atm ).*\\bphi .*") && !text.contains("?")
                    && !f.matches(".*\\b(?:chua|nhac|mai|khong|se|du tinh)\\b.*")) {
                String fee=f.substring(f.lastIndexOf("phi ")+4);
                if(!MONEY.matcher(fee).matches() || !MoneyIntent.money(fee)) return reply("Hãy gửi riêng phí rút tiền. Chưa ghi.");
                state.ask("NET",0,0,0,"chi phí ATM "+fee,now);
                return reply("Rút tiền là chuyển nội bộ. Chỉ ghi phí ATM "+fee+"? Nhắn “đồng ý” hoặc “hủy”.");
            }
            if(f.matches(".*\\b(?:chi tieu|chi) \\d+.*") && f.startsWith("thang nay chi tieu ") && MoneyIntent.money(f))
                return reply("Bạn đặt hạn mức hay báo số đã chi? Chưa ghi. Gửi “đã chi …” nếu đã thanh toán.");
            if(f.matches(".*\\b(?:luong|thu nhap|chay|doanh thu)\\b.*\\btru\\b.*\\bnhan\\b.*") && MoneyIntent.money(f)) {
                var net=MONEY.matcher(f.substring(f.lastIndexOf("nhan ")+5));
                if(!text.contains("?") && net.matches() && MoneyIntent.money(net.group())
                        && !f.matches(".*\\b(?:mai|chua|se|neu|khong|hom qua|hom kia|thang|tuan|qua|\\d+/\\d+)\\b.*")) {
                    var source = IncomeSource.find(f);
                    String title = source == null ? "Thu khác" : source.title;
                    state.ask("NET",0,0,0,"thu "+title+" thực nhận "+net.group(),now);
                    return reply("Chỉ ghi "+title+" thực nhận "+net.group()+" hôm nay? Nhắn “đồng ý” hoặc “hủy”.");
                }
                return reply("Gửi riêng số tiền thực nhận. Chưa ghi.");
            }
            if(p!=null && p.action().equals("NET") && f.matches("dong y|xac nhan"))
                return normal(user,account,p.text(),old,state);
            var changedBatch=batch.editDraft(uid,account,text);
            if(changedBatch.isPresent()) return changedBatch;
            if(f.contains("chia deu") && MoneyIntent.money(f) && !f.contains("nhac")) {
                var share=Pattern.compile(".*?([0-9]+)(k|tr)\\b.*?chia deu ([1-9][0-9]?) nguoi.*(?:ca toi|ca minh).*").matcher(f);
                if(!share.matches() || share.group(1).length()>6) return reply("Chưa ghi. Hãy nêu tổng, số người và có tính cả bạn không.");
                long total=parseAmount(share.group(1),share.group(2));
                int count=Integer.parseInt(share.group(3));
                long mine=total/count+total%count;
                if(count>=2 && count<=15 && !text.contains("?") && !ChatLanguage.negative(text) && f.matches("^(?:toi |minh |tui )?(?:da |vua )?(?:tra|chi|ung) .*"))
                    state.ask("PEOPLE",count,0,total,"",now);
                return reply("Dự tính tiền ra "+money(total)+", phần bạn "+money(mine)+" (gồm phần lẻ), ứng hộ "+money(total-mine)+". Chưa tạo khoản phải thu hoặc chi."+(state.pending!=null?" Gửi "+(count-1)+" tên khác cách nhau bằng dấu phẩy để xem trước.":""));
            }
            String debt=debts.handle(uid,text,day,state,p,now);
            if(debt!=null) {
                batch.clear(account);
                return reply(debt);
            }
            if(ChatLanguage.fold(IncomeSource.intentText(text)).matches("(?s).*\\b(?:du dinh|sap tra|dinh tra|chua tra|neu toi|gia su|neu minh|neu tra|co nen|gia bao nhieu)\\b.*")
                    && MoneyIntent.money(f) && !f.contains("nhac")) return reply("Mình chưa ghi giao dịch. Đây là dự định hay khoản đã thanh toán?");
            if(f.matches("(?s).*\\b(?:chuyen khoan noi bo|rut (?:tien|atm)|chuyen .*sang vi|chia deu|chi tieu toi da|ngan sach|han muc|du tinh|neu mua|neu tra|neu dong|chua tra|khong tra)\\b.*")
                    && MoneyIntent.money(f) && !f.contains("nhac"))
                return reply("Chưa ghi thu chi. Nếu có phí riêng, gửi “chi phí 3k”.");
            try {
                String action=actions.handle(uid,text,day,state,p,now);
                if(action!=null) {
                    batch.clear(account);
                    return reply(action);
                }
            } catch(IllegalArgumentException | ArithmeticException | DateTimeException ex) {
                return reply("Kiểm tra lại ngày, nội dung và số tiền. Chưa ghi.");
            }
            if(p!=null && p.action().equals("DIRECTION") && f.matches("(?:chi|thu|tien vao|tien ra)(?: .*)?") && !MoneyIntent.money(f)
                    && !text.contains("?") && !f.matches(".*\\b(thu chi|thang|tuan|bao nhieu|tong|khong|chua|nhac|mai|theo ngay|hom qua|hom nay)\\b.*")) {
                boolean income=f.matches("^(thu|tien vao).*");
                text=(income?"+":"-")+p.amount()+"đ "+text.replaceFirst("(?iu)^(thu|chi|tiền vào|tiền ra|tien vao|tien ra) *","");
            }
            if(p!=null && p.action().equals("BONUS") && f.matches("(?:cung )?hom (qua|nay)"))
                text=p.text()+(f.endsWith("qua")?" hôm qua":" hôm nay");
            if(f.matches("con thuong them .*") && MoneyIntent.money(f) && !text.contains("?")) {
                state.ask("BONUS",0,0,0,text.substring(4),now);
                return reply("Khoản thưởng nhận hôm qua hay hôm nay? Chưa ghi.");
            }
        }
        return normal(user,account,text,old,state);
    }

    private Optional<OutgoingMessage> reply(String message) {
        return Optional.of(OutgoingMessage.of(message));
    }

    private Optional<OutgoingMessage> normal(AppUser user,Long account,String raw,Pending old,FinanceMemory.State state) {
        var preview = batch.preview(user, account, raw,state.wallet);
        if (preview.isPresent()) {
            state.debt(0);
            return preview;
        }
        String f = ChatLanguage.fold(raw);
        if (old != null && f.matches("huy|thoi|giu nguyen|khong")) return Optional.of(OutgoingMessage.of("Đã giữ giao dịch."));
        var delete = Pattern.compile("^xoa khoan(?: chi)? #?(\\d{1,18})$").matcher(f);
        if (delete.matches()) {
            long id = Long.parseLong(delete.group(1));
            var rows = db.queryForList("select amount,revision from spending_entry where user_id=? and id=?",user.getId(),id);
            if (rows.isEmpty()) return reply("Không tìm thấy khoản này.");
            long amount = ((Number) rows.getFirst().get("amount")).longValue();
            long revision = ((Number) rows.getFirst().get("revision")).longValue();
            if (state.entry == id && state.revision != revision) return reply("Khoản đã thay đổi. Hãy xem lại trước khi xóa.");
            var token = UUID.randomUUID().toString();
            pending.put(account,-2,new Pending(user.getId(), id, amount,revision, token, time.now().plusSeconds(300)),memory.now()+300);
            return Optional.of(new OutgoingMessage("Xóa khoản #" + id + " · " + money(amount) + "? Nhắn “xác nhận xóa khoản” trong 5 phút hoặc “hủy”.",
                    List.of(List.of(new Button("🗑️ Xác nhận xóa", "spend:y:" + token), new Button("❌ Hủy", "spend:n:" + token)))));
        }
        return respond(user, account, raw,state).map(OutgoingMessage::of);
    }

    @Transactional
    public String confirm(Long uid, Long account, String data) {
        db.queryForObject("select id from app_user where id=? for update",Long.class,uid);
        if(!policy.writable(uid)) return FinancePolicy.PAUSED;
        if (data.startsWith("batch:")) return batch.confirm(uid, account, data);
        var p = pending.get(account,-2,Pending.class);
        if (p == null || p.user() != uid.longValue() || !time.now().isBefore(p.until())
                || !(data.equals("spend:y:" + p.token()) || data.equals("spend:n:" + p.token()))
                || !pending.consume(account,-2,p)) return "Yêu cầu không còn hiệu lực.";
        if (data.startsWith("spend:n:")) return "Đã giữ giao dịch.";
        if(actions.linked(uid,p.id())) return "Không thể xóa trực tiếp khoản đã tách hoặc hoàn.";
        int removed = db.update("delete from spending_entry where id=? and user_id=? and amount=? and revision=?", p.id(), uid, p.amount(),p.revision());
        return removed == 1 ? "Đã xóa khoản #" + p.id() : "Khoản này đã thay đổi hoặc không còn tồn tại.";
    }

    private Optional<String> respond(AppUser user, Long account, String raw,FinanceMemory.State state) {
        String text = TextNormalizer.nfc(raw.strip()).replace('−', '-').replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "").strip();
        String f = ChatLanguage.fold(text);
        var change = fixCommand(text);
        if (change.isPresent()) f = "sua khoan #" + change.get().id() + " " + change.get().value();
        var prior=state.report;
        f=reportLanguage(f);
        if(prior!=null && prior.scope().equals("INCOME") && IncomeSource.followUp(f))
            f="tong thu "+f+" "+prior.period()+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip());
        if(f.equals("con bao nhieu") && prior!=null)  f="thu chi "+prior.period()+(prior.trip()==null?" tat ca":" chuyen #"+prior.trip());
        boolean byCategory=prior!=null && ExpenseCategory.followUp(f);
        boolean compare=prior!=null && f.matches("(?:the )?so (?:voi )?thang truoc(?: thi sao)?");
        boolean follow=prior!=null && (compare || byCategory || f.matches("(?:the |vay )?(?:con )?(?:hom nay|hom qua|hom kia|thang nay|thang truoc|ca thang|tuan nay|tuan truoc|thang \\d{1,2}(?:/\\d{4})?|(?:chia |tong hop )?theo (?:ngay|thang))(?: thi sao)?"));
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
        if(f.matches(".*(?:du bao nhieu|con bao nhieu trong vi).*")) f="thu chi "+f;
        if(f.matches(".*\\b(?:hom nay|hom qua|thang nay|thang truoc|tuan nay|tuan truoc) (?:co )?thu (?:duoc )?(?:bao nhieu|bn).*"))
            f="tong thu "+f;
        if (f.equals("/chitieu") || f.equals("/chuyen")) return Optional.of(HELP);
        if (f.startsWith("/") && !f.startsWith("/chuyen ")) return Optional.empty();
        if (f.matches("^(?:ghi:|ghi chu|luu|note:|nhac|tim|mk |mat khau|pass |dat lich|sua lai|doi sang|huy).*")) return Optional.empty();
        var start = START.matcher(f);
        boolean open = start.find();
        boolean close = f.matches("(?:ket thuc|dong) chuyen(?: di| nay| di choi)?");
        boolean list = f.matches("(?:xem )?(?:danh sach chuyen|cac chuyen|chuyen dang mo)(?: di)?");
        boolean fix = f.startsWith("sua khoan ");
        if (!open && !fix && (ChatLanguage.password(text) || f.matches(".*\\b(?:nhac|ghi nho|dat lich|hen gio)\\b.*"))) return Optional.empty();
        boolean question = raw.endsWith("?") || f.matches(".*\\b(?:bao nhieu|bao nhiu|bn|may tien|thong ke|bao cao|tong thu|tong hop|xem lai|chi tiet)\\b.*");
        Report scope = reportScope(f);
        boolean report = !fix && (follow || f.startsWith("xem chi ") || f.contains("tong tien ra") || f.contains("du bao nhieu") || REPORT.matcher(f).find() && (f.matches(".*\\b(?:tong|bao cao|thong ke|bao nhieu|bn|may tien|chi tiet|theo|xem|het nhiu|het may|het bao nhieu)\\b.*")
                || !MONEY.matcher(f).find() || raw.endsWith("?"))
                || f.matches("(?:tong hop|thong ke|bao cao|chia) theo (?:ngay|thang).*")
                || f.matches(".*\\b(?:chi|tieu|ton|het) (?:het )?(?:bn|bao nhieu|bao nhieu tien|bao nhiu|may tien)\\b.*")
                || f.matches("(?:tong ket|tong hop|thong ke) chuyen(?: di| nay)?"));
        if (scope != Report.EXPENSE && !fix && (question || !MoneyIntent.money(f))) report = true;
        if (!fix && f.matches(".*\\b(?:thu chi|tong chi|tong thu|chi tieu|da chi|da tieu|thu nhap)\\b.*")
                && f.matches(".*\\d{1,2}/\\d{1,2}.*\\d{1,2}/\\d{1,2}.*") && !MoneyIntent.money(f)) report = true;
        if (!fix && scope == Report.EXPENSE && (ExpenseCategory.query(f)
                || !foodFilter(f).isEmpty() && (question || COST_QUERY.matcher(f).find()))) {
            report = true;
        }
        if (report && f.matches(".*\\b(?:mai|ngay kia|tuan sau|moi ngay|hang ngay|hang thang|\\d+[hg]\\d*)\\b.*") && !question)
            return Optional.empty();
        if (!open && !close && !list && !fix && !report && !MoneyIntent.money(f)
                && !f.matches("\\d{1,8}") && !PREFIX.matcher(f).find()) return Optional.empty();
        long uid = user.getId();
        LocalDate today = time.nowIn(user.zone()).toLocalDate();
        try {
            db.queryForObject("select id from app_user where id=? for update", Long.class, uid);
            List<Trip> trips = trips(uid);
            Trip current = trips.stream().filter(Trip::active).findFirst().orElse(null);
            if (open) {
                String title = text.substring(start.end()).strip();
                if (title.isEmpty() || title.length() > 100 || title.matches("#(?!\\d{1,18}$).*"))
                    return Optional.of("Đặt tên chuyến từ 1–100 ký tự, ví dụ “bắt đầu chuyến Đà Lạt”.");
                Trip selected = trips.stream().filter(t -> ("#" + t.id()).equals(title)
                        || ChatLanguage.fold(t.title()).equals(ChatLanguage.fold(title))).findFirst().orElse(null);
                if (title.startsWith("#") && selected == null) return Optional.of("Bạn không có chuyến này.");
                db.update("update spending_trip set active=false where user_id=? and active=true", uid);
                if (selected == null) {
                    db.update("insert into spending_trip(user_id,title_enc) values (?,?)", uid, crypto.encryptText(title));
                    selected = trips(uid).getFirst();
                } else db.update("update spending_trip set active=true where user_id=? and id=?", uid, selected.id());
                return Optional.of("🧳 Đang ghi cho " + name(selected) + ". Gửi từng khoản như “ăn sáng 35k” hoặc “50k”. Nhắn “kết thúc chuyến” khi xong.");
            }
            if (list) {
                if (trips.isEmpty()) return Optional.of("Bạn chưa tạo chuyến nào. Nhắn “bắt đầu chuyến Đà Lạt” nhé.");
                StringBuilder sb = new StringBuilder("🧳 Các chuyến gần đây");
                trips.stream().limit(25).forEach(t -> sb.append("\n").append(t.active() ? "🟢 " : "").append(name(t)));
                return Optional.of(sb.append("\nXem lại bằng “tổng chi chuyến #…”").toString());
            }
            if (close) {
                if (current == null) return Optional.of("Không có chuyến đang mở.");
                db.update("update spending_trip set active=false where user_id=? and id=?", uid, current.id());
                state.report=new FinanceMemory.Report(current.id(),"EXPENSE","","");
                return Optional.of("Đã kết thúc chuyến. Các khoản sau sẽ không vào chuyến này.\n" + summary(uid, current, "theo ngay", today, Report.EXPENSE,state));
            }
            if (fix) return Optional.of(correct(uid, f, today));
            if(f.startsWith("rieng khoan nay de ca nhan")) {
                text=text.substring("rieng khoan nay de ca nhan".length()).replaceFirst("^,? *","");
            }
            if (f.startsWith("rieng khoan nay de ca nhan") || f.contains("tong tien ra") || f.contains("chi sinh hoat")) current=null;
            if (report) {
                var ref = TRIP_ID.matcher(f);
                if (ref.find()) {
                    long id = Long.parseLong(ref.group(1));
                    current = trips.stream().filter(t -> t.id() == id).findFirst().orElse(null);
                    if (current == null) return Optional.of("Bạn không có chuyến này.");
                } else if (f.contains("tat ca")) current = null;
                else if(f.matches(".*\\bchuyen (?!nay|di |dang mo).*") || f.startsWith("xem chi ") && !f.startsWith("xem chi tiet ") && expenseFilter(f)==null) {
                    String questionText=" "+f+" ";
                    var matching=trips.stream().filter(t->questionText.contains(" "+ChatLanguage.fold(t.title())+" ")).toList();
                    if(matching.size()==1) current=matching.getFirst();
                    else return Optional.of("Chưa rõ chuyến. Gửi “danh sách chuyến” rồi chọn theo mã #.");
                } else if (f.contains("chuyen") && current == null) {
                    if (trips.isEmpty()) return Optional.of("Bạn chưa có chuyến nào.");
                    if (trips.size() > 1) return Optional.of("Bạn muốn xem chuyến nào? Nhắn “danh sách chuyến” rồi “tổng chi chuyến #…” nhé.");
                    current = trips.getFirst();
                }
                String reportText;
                if(compare) {
                    LocalDate first=today.withDayOfMonth(1), previous=first.minusMonths(1);
                    LocalDate end=previous.withDayOfMonth(Math.min(previous.lengthOfMonth(),today.getDayOfMonth()));
                    String filters=f.replace("thang nay","").strip();
                    reportText=summary(uid,current,filters+" tu "+DAY.format(first)+" den "+DAY.format(today),today,scope,state)
                            +"\n\nCùng kỳ tháng trước\n"+summary(uid,current,filters+" tu "+DAY.format(previous)+" den "+DAY.format(end),today,scope,state);
                    if(reportText.contains(" · 0 khoản")) reportText+="\nCó kỳ chưa ghi giao dịch. Chưa đủ dữ liệu để so tỷ lệ.";
                } else reportText = summary(uid, current, f, today, scope,state);
                if(reportText==null) return Optional.empty();
                state.report=new FinanceMemory.Report(current==null?null:current.id(),scope.name(),reportFilter(scope,f),period(f));
                return Optional.of(reportText);
            }
            var intent = MoneyIntent.detect(text, today, time.nowIn(user.zone()).toLocalTime(), current != null);
            if(intent==MoneyIntent.AMBIGUOUS && budgets.category(uid,text)!=null &&
                    !f.matches(".*\\b(?:vay|muon|chuyen khoan|tra no|rut tien)\\b.*")) intent=MoneyIntent.EXPENSE;
            if (intent == MoneyIntent.OTHER) return Optional.empty();
            if (intent == MoneyIntent.SKIP || question) return Optional.of("Mình chưa ghi giao dịch. Hỏi “thu chi hôm nay” để xem tổng nhé.");
            if (intent == MoneyIntent.AMBIGUOUS && MONEY.matcher(f).matches()) {
                var value=parse(text,today);
                if(value!=null) state.ask("DIRECTION",0,0,value.amount(),"",memory.now());
            }
            if (intent == MoneyIntent.AMBIGUOUS) return Optional.of("Đây là tiền vào hay tiền ra? Trả lời “chi ăn sáng”, “thu” hoặc gửi +50k, -50k. Mình chưa ghi.");
            boolean income = intent == MoneyIntent.INCOME;
            Entry entry = parse(MoneyIntent.prepare(text), today);
            if (entry == null) return Optional.empty();
            String label = entry.label().isBlank() ? (income ? "Thu khác" : "Chi khác") : entry.label();
            if(state.recentUntil>memory.now() && text.equalsIgnoreCase(state.recentInput)) {
                var active=db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
                state.ask("REPEAT",active.isEmpty()?0:active.getFirst(),today.toEpochDay(),entry.amount(),raw,memory.now());
                return Optional.of("Bạn vừa ghi “"+label+"” "+money(entry.amount())+". Đây có phải khoản thứ hai? Nhắn “đồng ý” hoặc “hủy”. Chưa ghi thêm.");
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
            state.report=new FinanceMemory.Report(current==null?null:current.id(),income?"INCOME":"EXPENSE","","");
            return Optional.of((income ? "💰 Đã ghi khoản thu #" : "💸 Đã ghi khoản chi #") + id + " · " + DAY.format(entry.day())
                    + "\n" + label + " · " + (income ? "+" : "−") + money(entry.amount())
                    + "\n" + display + " · " + (current == null ? "Cá nhân" : name(current))+(state.wallet==null?"":" · Ví "+wallets.require(uid,state.wallet).name())+(income?"":budgets.warning(uid,entry.day(),group))
                    +(!income && current==null && ChatLanguage.fold(label).matches("di [a-z ]+") && group.equals("Chi khác")
                    ?"\nMuốn theo dõi riêng? Nhắn “gắn khoản này vào chuyến "+label.substring(3)+"”.":""));
        } catch (DateTimeException e) {
            return Optional.of("Ngày hoặc tháng không hợp lệ. Thử 15/12/2026 hoặc tháng 12/2026.");
        } catch (ArithmeticException e) {
            return Optional.of("Số tiền không hợp lệ.");
        } catch (IllegalArgumentException e) {
            return Optional.of(e.getMessage());
        }
    }

    private String correct(long uid, String f, LocalDate today) {
        var m = Pattern.compile("^sua khoan(?: chi)? #?(\\d{1,18}) (?:thanh )?(.+)$").matcher(f);
        if (!m.matches() || !MONEY.matcher(m.group(2)).matches()) return "Ví dụ “sửa khoản #12 45k”.";
        long id = Long.parseLong(m.group(1));
        Entry change = parse(m.group(2), today);
        if (change == null) return "Chỉ gửi số tiền mới, ví dụ “sửa khoản #12 45k”.";
        if(actions.linked(uid,id)) return "Không thể sửa trực tiếp khoản đã tách hoặc hoàn.";
        int updated = db.update("update spending_entry set revision=revision+1,amount=? where user_id=? and id=?", change.amount(), uid, id);
        return updated == 1 ? "Đã sửa khoản #" + id + " thành " + money(change.amount()) : "Không tìm thấy khoản này.";
    }

    private String name(Trip trip) { return trip.title() + " (#" + trip.id() + ")"; }

    private static void addExpense(TreeMap<String,Long> groups, TreeMap<String,TreeMap<String,Long>> items,
                                   ExpenseCategory category, long amount) {
        groups.merge(category.group(),amount,Math::addExact);
        items.computeIfAbsent(category.group(), ignored -> new TreeMap<>())
                .merge(category.detail().isEmpty() ? "Khác" : category.detail(), amount,Math::addExact);
    }

    // A question about a bill may refer to a saved document instead of a posted expense.
    private boolean savedBill(long uid, String f) {
        var bill=Pattern.compile("^(tien (?:dien|nuoc|mang|nha|tro) thang \\d{1,2}(?:/\\d{4})?) (?:la )?(?:bao nhieu|bn)(?: tien)?$").matcher(f);
        if(!bill.matches()) return false;
        var phrase=Pattern.compile("\\b"+Pattern.quote(bill.group(1))+"\\b");
        return notes.all(uid).stream().anyMatch(n->phrase.matcher(ChatLanguage.fold(n.fullText())).find());
    }

    private String summary(long uid, Trip trip, String f, LocalDate today, Report scope,FinanceMemory.State state) {
        var pair = MONTH_PAIR.matcher(f);
        YearMonth firstMonth = null, lastMonth = null;
        if (pair.find()) {
            int year = pair.group(3)==null ? today.getYear() : Integer.parseInt(pair.group(3));
            firstMonth = YearMonth.of(year, Integer.parseInt(pair.group(1)));
            lastMonth = YearMonth.of(year, Integer.parseInt(pair.group(2)));
            if (firstMonth.isAfter(lastMonth)) return "Hãy ghi tháng trước rồi đến tháng sau trong cùng năm.";
            f = pair.replaceFirst("").strip();
        }
        DateRange range = reportRange(f, today);
        LocalDate day = range == null ? day(f, today) : null;
        YearMonth month = month(f, today);
        if (firstMonth != null) {
            if (range!=null || day!=null || month!=null) return "Bạn chọn một khoảng tháng nhé.";
            range = new DateRange(firstMonth.atDay(1), lastMonth.atEndOfMonth());
        }
        if (range == null && day == null && month == null && f.matches(".*\\b(?:tuan|nam nay|nam truoc|ngay \\d+|thang \\d+|mai|ngay kia)\\b.*"))
            return "Bạn chọn ngày hoặc tháng cụ thể, ví dụ “tổng chi 15/12/2026” hoặc “tổng chi tháng 12/2026”.";
        if ((range != null || day != null) && month != null) return "Bạn chọn khoảng ngày hoặc một tháng nhé.";
        LocalDate from = range != null ? range.start() : day != null ? day : month == null ? null : month.atDay(1);
        LocalDate to = range != null ? range.end().plusDays(1) : day != null ? day.plusDays(1) : month == null ? null : month.plusMonths(1).atDay(1);
        String sql = "select id,spent_on,case when refund_of is null then amount else -amount end,label_enc,is_income,revision,category_override from spending_entry where user_id=?";
        List<Object> args = new ArrayList<>();
        args.add(uid);
        if (scope != Report.BOTH) {
            sql += " and is_income=?";
            args.add(scope == Report.INCOME);
        }
        if (trip != null) { sql += " and trip_id=?"; args.add(trip.id()); }
        if (from != null) {
            sql += " and spent_on>=? and spent_on<?";
            args.add(java.sql.Date.valueOf(from));
            args.add(java.sql.Date.valueOf(to));
        }
        var rows = db.query(sql + " order by spent_on desc,id desc", (rs, i) -> new Row(rs.getLong(1),
                rs.getDate(2).toLocalDate(), rs.getLong(3), rs.getString(4), rs.getBoolean(5),rs.getLong(6),rs.getString(7)), args.toArray());
        var result = new StringBuilder("📊 ").append(trip == null ? "Tất cả giao dịch" : name(trip));
        var source = scope == Report.INCOME ? IncomeSource.find(f) : null;
        if (source != null) {
            rows = rows.stream().filter(r -> source.title.equals(IncomeSource.category(crypto.decryptText(r.label())))).toList();
            result.append(" · ").append(source.title);
        }
        var filter = scope == Report.EXPENSE ? expenseFilter(f) : null;
        var expenseGroups = new TreeMap<String,Long>();
        var expenseItems = new TreeMap<String,TreeMap<String,Long>>();
        if (scope != Report.INCOME) {
            var parts = actions.parts(uid);
            var selected = new ArrayList<Row>();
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
                    if (filter != null) selected.add(new Row(row.id(),row.day(),part.amount(),
                            crypto.encryptText(part.label()),false,row.revision(),part.category()));
                }
            }
            // Keep the original invoice count and totals unless filtering individual parts.
            if (filter != null) {
                rows = selected;
                result.append(" · ").append(filter.display());
            }
        }
        if (scope==Report.EXPENSE && rows.isEmpty() && savedBill(uid,f)) return null;
        if (range != null) result.append(" · ").append(DAY.format(range.start())).append(" – ").append(DAY.format(range.end()));
        else result.append(day != null ? " · " + DAY.format(day) : month != null ? " · " + MONTH.format(month) : " · toàn kỳ");
        boolean byMonth = firstMonth != null || f.contains("theo thang") || from == null && !f.contains("theo ngay") && trip == null;
        boolean detail = day != null || f.contains("chi tiet") || (source != null || filter != null) && !f.contains("theo ");
        var sources = new TreeMap<String, Long>();
        var groups = new TreeMap<LocalDate, Long>();
        var receipts = new TreeMap<LocalDate, Long>();
        var costs = new TreeMap<LocalDate, Long>();
        long income = 0, expense = 0;
        for (Row row : rows) {
            if (row.income() && source == null)
                sources.merge(IncomeSource.category(crypto.decryptText(row.label())), row.amount(), Math::addExact);
            long signed = scope == Report.BOTH && !row.income() ? -row.amount() : row.amount();
            LocalDate key = byMonth ? row.day().withDayOfMonth(1) : row.day();
            groups.merge(key, signed, Math::addExact);
            if (scope == Report.BOTH) (row.income() ? receipts : costs).merge(key, row.amount(), Math::addExact);
            if (row.income()) income = Math.addExact(income, row.amount());
            else expense = Math.addExact(expense, row.amount());
        }
        if (scope != Report.EXPENSE) result.append("\nTổng thu ").append(money(income));
        if (scope != Report.INCOME) {
            result.append("\nTổng chi ").append(money(expense));
            long returned=-rows.stream().filter(r->r.amount()<0).mapToLong(Row::amount).sum();
            if(returned>0) result.append(" (gốc ").append(money(expense+returned)).append(", hoàn ").append(money(returned)).append(")");
        }
        if (scope == Report.BOTH) result.append("\nChênh lệch thu − chi ").append(money(income - expense));
        result.append(" · ").append(rows.size()).append(" khoản");
        if (!sources.isEmpty()) {
            result.append("\nThu theo nguồn");
            sources.forEach((name,total) -> result.append("\n• ").append(name).append(" · ").append(money(total)));
        }
        if (!expenseGroups.isEmpty() && (filter == null || filter.detail().isEmpty())) {
            result.append("\nChi theo danh mục");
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
        if (scope == Report.BOTH) result.append("\nChỉ tính khoản đã ghi, chưa gồm số dư ban đầu.");
        state.shown=detail?rows.stream().limit(30).map(r->new FinanceMemory.Ref(r.id(),r.revision())).toList():List.of();
        long advanced=wallets.advanced(uid,trip==null?null:trip.id(),from,to);
        if(advanced>0 && scope!=Report.INCOME && filter==null) result.append("\nỨng hộ ").append(money(advanced));
        if(trip==null && (scope==Report.BOTH || f.contains("tien ra"))) { 
            long paid=ledger.repayments(uid,from,to);
            long collected=ledger.principal(uid,from,to,true);
            if(collected!=0) result.append("\nThu hồi nợ ").append(money(collected)).append(" · Tách khỏi thu nhập");
            result.append("\nTrả nợ gốc ").append(money(paid)).append(" · Tổng tiền ra ").append(money(expense+paid+advanced));
        }
        if (detail) {
            for (Row row : rows) {
                if (result.length() > 3400) { result.append("\n… còn khoản khác, tổng đã tính đủ."); break; }
                result.append("\n#").append(row.id()).append(" · ").append(DAY.format(row.day())).append(" · ")
                        .append(crypto.decryptText(row.label())).append(row.income() ? " · +" : row.amount()<0?" · Hoàn +":" · −").append(money(Math.abs(row.amount())));
            }
        } else {
            for (var group : groups.descendingMap().entrySet()) {
                if (result.length() > 3500) { result.append("\n… còn kỳ khác, tổng đã tính đủ."); break; }
                result.append("\n").append((byMonth ? MONTH : DAY).format(group.getKey()));
                if (scope == Report.BOTH) {
                    result.append(" · Thu ").append(money(receipts.getOrDefault(group.getKey(), 0L)))
                            .append(" · Chi ").append(money(costs.getOrDefault(group.getKey(), 0L)));
                } else result.append(" · ").append(money(group.getValue()));
            }
        }
        return result.toString();
    }
}
