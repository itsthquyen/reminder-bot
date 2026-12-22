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
import java.util.regex.Pattern;
import javax.sql.DataSource;

import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseConversationServiceImpl implements ExpenseConversationService {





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
        if(ChatLanguage.fold(raw).matches("/hieusai|bot chua hieu gi|thong ke cau chua hieu")) {
            clear(account);
            return reply(feedback.describe(user.getId(),time.nowIn(user.zone()).toLocalDate()));
        }
        if(!policy.writable(user.getId())) {
            clear(account);
            String input=ChatLanguage.fold(raw);
            if(input.matches("(?s).*(?:\\bnhac\\b|^ghi:|^luu |^tim ).*")) return Optional.empty();
            var read=expenseReportService.ask(user,raw);
            if(read.isPresent() && !MoneyIntent.money(input)) return reply(read.get());
            if(read.isPresent() || MoneyIntent.money(input) || input.matches(".*\\b(?:no|tra|chi|thu|chuyen|dong y|xac nhan)\\b.*"))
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
        String topic=ChatLanguage.fold(raw).replaceFirst("[.!?]+$","").strip();
        if(state.pending!=null && state.pending.action().equals("NO_SOURCE") && topic.matches("xac nhan [0-9]{6}")) {
            var draft=state.pending;
            state.pending=null;
            if(memory.now()>=draft.expires() || !raw.strip().endsWith(" "+draft.amount())) {
                memory.clear(account);
                return reply("Mã không khớp hoặc đã hết hạn. Chưa ghi.");
            }
            raw=draft.text();
        } else if(msg.channel()==Channel.ZALO && (sourceId==null || sourceId.isBlank()) &&
                MoneyIntent.money(ChatLanguage.fold(normalizeMoney(raw))) && !raw.contains("?") && !ChatLanguage.password(raw) &&
                !topic.matches("(?s).*(?:\\b(?:nhac|ghi chu|luu|tim|ngay mai|bao nhieu|tong chi|tong thu)\\b|^ghi:|^/).*")) {
            long code=java.util.concurrent.ThreadLocalRandom.current().nextLong(100000,1000000);
            state.ask("NO_SOURCE",0,0,code,raw,memory.now());
            memory.save(uid,account,state);
            return reply("Tin Zalo thiếu mã giao dịch. Chưa ghi. Nếu đây là yêu cầu mới, nhắn “xác nhận "+code+"” trong 5 phút.");
        }
        if(topic.matches("(?:quay lai|tiep tuc)(?: khoan no| so no| phai thu| thu chi| bao cao| giao dich)")) {
            boolean finance=topic.matches(".*(thu chi|bao cao|giao dich)$");
            var previous=pending.get(account,finance?FocusSlot.FINANCE_CONTEXT:topic.endsWith("phai thu")?FocusSlot.RECEIVABLE_CONTEXT:FocusSlot.DEBT_CONTEXT,FinanceContextService.State.class);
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

    private static final Pattern RECENT_CORRECTION = Pattern.compile(
            "^(?:sua|doi)(?: lai)? (?:cai|khoan|giao dich) (?:vua roi|vua ghi|hoi nay|luc nay) (?:thanh|sang) (\\d+(?:k|tr|d))$");

    private Optional<OutgoingMessage> withWallet(AppUser user,long account,String raw,FinanceContextService.State s,
                                                 TransactionInterpreterService.Result ai) {
        long uid=user.getId(),now=memory.now();
        LocalDate today=time.nowIn(user.zone()).toLocalDate();
        String text=TextNormalizer.nfc(raw.strip()).replaceAll("[ \\t]+"," ");
        String f=ChatLanguage.fold(text).replaceFirst("[.!]+$","").strip();
        // “khoan” trong “sua khoan vua ghi” là danh từ, không phải yêu cầu tạm dừng.
        if(ai==null && !RECENT_CORRECTION.matcher(f).matches() && NaturalVietnamese.hypothetical(IncomeSource.intentText(text))
                && !f.matches("(?s).*(?:\\b(?:nhac|dat lich|hen gio|ghi chu|luu|tim)\\b|^ghi:|^note:|^/).*")) {
            s.pending=null;
            pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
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
                pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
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

    private Optional<OutgoingMessage> route(AppUser user,Long account,String raw,FinanceContextService.State state) {
        long uid=user.getId();
        long now=memory.now();
        var p=state.pending;
        state.pending=null;
        var old=pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        String intent = ChatLanguage.fold(raw).strip().replaceFirst("[.!]+$", "");
        if (p != null && intent.matches("(?:thoi |a )?(?:dung sua|khoan sua|khoi sua|huy sua|giu lai|giu nguyen|bo qua|khong sua|ko sua|cai vua roi huy)(?: nua| di| dau)?"))
            return reply("Đã hủy, chưa ghi thay đổi.");
        if (intent.equals("xac nhan xoa khoan")) {
            if (old == null) return reply("Không có yêu cầu xóa khoản còn hiệu lực. Chưa xóa gì.");
            return reply(confirm(uid, account, "spend:y:" + old.token()));
        }
        if(old!=null) pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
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

    private Optional<OutgoingMessage> normal(AppUser user,Long account,String raw,PendingEntryChange old,FinanceContextService.State state) {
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
            pending.put(account, FocusSlot.EXPENSE_CONFIRMATION,new PendingEntryChange(user.getId(), id, amount,revision, token, time.now().plusSeconds(300)),memory.now()+300);
            return Optional.of(new OutgoingMessage("Xóa khoản #" + id + " · " + money(amount) + "? Nhắn “xác nhận xóa khoản” trong 5 phút hoặc “hủy”.",
                    List.of(List.of(new Button("🗑️ Xác nhận xóa", "spend:y:" + token), new Button("❌ Hủy", "spend:n:" + token)))));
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
                || !pending.consume(account, FocusSlot.EXPENSE_CONFIRMATION,p)) return "Yêu cầu không còn hiệu lực.";
        if (data.startsWith("spend:n:")) return "Đã giữ giao dịch.";
        if(actions.linked(uid,p.id())) return "Không thể xóa trực tiếp khoản đã tách hoặc hoàn.";
        int removed = db.update("delete from spending_entry where id=? and user_id=? and amount=? and revision=?", p.id(), uid, p.amount(),p.revision());
        return removed == 1 ? "Đã xóa khoản #" + p.id() : "Khoản này đã thay đổi hoặc không còn tồn tại.";
    }

    private Optional<String> respond(AppUser user, Long account, String raw,FinanceContextService.State state) {
        String text = TextNormalizer.nfc(raw.strip()).replace('−', '-').replaceAll("\\s+", " ").replaceFirst("[.!?]+$", "").strip();
        String f = ChatLanguage.fold(text);
        var change = ExpenseCommandParser.fixCommand(text);
        if (change.isPresent()) f = "sua khoan #" + change.get().id() + " " + change.get().value();
        var prior=state.report;
        f=ExpenseCommandParser.reportLanguage(f);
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
        ReportScope scope = ExpenseCommandParser.reportScope(f);
        boolean report = !fix && (follow || f.startsWith("xem chi ") || f.contains("tong tien ra") || f.contains("du bao nhieu") || REPORT.matcher(f).find() && (f.matches(".*\\b(?:tong|bao cao|thong ke|bao nhieu|bn|may tien|chi tiet|theo|xem|het nhiu|het may|het bao nhieu)\\b.*")
                || !MONEY.matcher(f).find() || raw.endsWith("?"))
                || f.matches("(?:tong hop|thong ke|bao cao|chia) theo (?:ngay|thang).*")
                || f.matches(".*\\b(?:chi|tieu|ton|het) (?:het )?(?:bn|bao nhieu|bao nhieu tien|bao nhiu|may tien)\\b.*")
                || f.matches("(?:tong ket|tong hop|thong ke) chuyen(?: di| nay)?"));
        if (scope != ReportScope.EXPENSE && !fix && (question || !MoneyIntent.money(f))) report = true;
        if (!fix && f.matches(".*\\b(?:thu chi|tong chi|tong thu|chi tieu|da chi|da tieu|thu nhap)\\b.*")
                && f.matches(".*\\d{1,2}/\\d{1,2}.*\\d{1,2}/\\d{1,2}.*") && !MoneyIntent.money(f)) report = true;
        if (!fix && scope == ReportScope.EXPENSE && (ExpenseCategory.query(f)
                || !ExpenseCommandParser.foodFilter(f).isEmpty() && (question || ExpenseCommandParser.COST_QUERY.matcher(f).find()))) {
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
            List<SpendingTrip> trips = expenseEntryService.trips(uid);
            SpendingTrip current = trips.stream().filter(SpendingTrip::active).findFirst().orElse(null);
            if (open) {
                String title = text.substring(start.end()).strip();
                if (title.isEmpty() || title.length() > 100 || title.matches("#(?!\\d{1,18}$).*"))
                    return Optional.of("Đặt tên chuyến từ 1–100 ký tự, ví dụ “bắt đầu chuyến Đà Lạt”.");
                SpendingTrip selected = trips.stream().filter(t -> ("#" + t.id()).equals(title)
                        || ChatLanguage.fold(t.title()).equals(ChatLanguage.fold(title))).findFirst().orElse(null);
                if (title.startsWith("#") && selected == null) return Optional.of("Bạn không có chuyến này.");
                db.update("update spending_trip set active=false where user_id=? and active=true", uid);
                if (selected == null) {
                    db.update("insert into spending_trip(user_id,title_enc) values (?,?)", uid, crypto.encryptText(title));
                    selected = expenseEntryService.trips(uid).getFirst();
                } else db.update("update spending_trip set active=true where user_id=? and id=?", uid, selected.id());
                return Optional.of("🧳 Đang ghi cho " + expenseReportService.name(selected) + ". Gửi từng khoản như “ăn sáng 35k” hoặc “50k”. Nhắn “kết thúc chuyến” khi xong.");
            }
            if (list) {
                if (trips.isEmpty()) return Optional.of("Bạn chưa tạo chuyến nào. Nhắn “bắt đầu chuyến Đà Lạt” nhé.");
                StringBuilder sb = new StringBuilder("🧳 Các chuyến gần đây");
                trips.stream().limit(25).forEach(t -> sb.append("\n").append(t.active() ? "🟢 " : "").append(expenseReportService.name(t)));
                return Optional.of(sb.append("\nXem lại bằng “tổng chi chuyến #…”").toString());
            }
            if (close) {
                if (current == null) return Optional.of("Không có chuyến đang mở.");
                db.update("update spending_trip set active=false where user_id=? and id=?", uid, current.id());
                state.report=new FinanceContextService.Report(current.id(),"EXPENSE","","");
                return Optional.of("Đã kết thúc chuyến. Các khoản sau sẽ không vào chuyến này.\n" + expenseReportService.summary(uid, current, "theo ngay", today, ReportScope.EXPENSE,state));
            }
            if (fix) return Optional.of(expenseEntryService.correct(uid, f, today));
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
                else if(f.matches(".*\\bchuyen (?!nay|di |dang mo).*") || f.startsWith("xem chi ") && !f.startsWith("xem chi tiet ") && ExpenseCommandParser.expenseFilter(f)==null) {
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
                    reportText=expenseReportService.summary(uid,current,filters+" tu "+DAY.format(first)+" den "+DAY.format(today),today,scope,state)
                            +"\n\nCùng kỳ tháng trước\n"+expenseReportService.summary(uid,current,filters+" tu "+DAY.format(previous)+" den "+DAY.format(end),today,scope,state);
                    if(reportText.contains(" · 0 khoản")) reportText+="\nCó kỳ chưa ghi giao dịch. Chưa đủ dữ liệu để so tỷ lệ.";
                } else reportText = expenseReportService.summary(uid, current, f, today, scope,state);
                if(reportText==null) return Optional.empty();
                state.report=new FinanceContextService.Report(current==null?null:current.id(),scope.name(),ExpenseCommandParser.reportFilter(scope,f),ExpenseCommandParser.period(f));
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
            state.report=new FinanceContextService.Report(current==null?null:current.id(),income?"INCOME":"EXPENSE","","");
            return Optional.of((income ? "💰 Đã ghi khoản thu #" : "💸 Đã ghi khoản chi #") + id + " · " + DAY.format(entry.day())
                    + "\n" + label + " · " + (income ? "+" : "−") + money(entry.amount())
                    + "\n" + display + " · " + (current == null ? "Cá nhân" : expenseReportService.name(current))+(state.wallet==null?"":" · Ví "+wallets.require(uid,state.wallet).name())+(income?"":budgets.warning(uid,entry.day(),group))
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

}
