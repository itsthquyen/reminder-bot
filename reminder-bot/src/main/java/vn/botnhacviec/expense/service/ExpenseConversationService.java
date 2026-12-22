package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface ExpenseConversationService {

    record TitleEdit(long id,String title,String type) {}

    record Fix(long id, String value) {}

    // ------------------------------------------------------------------ cho lớp hiểu câu đời thường (chỉ đọc, trừ ba hàm sửa cuối)

    record EntryView(long id,String label,long amount,boolean income,LocalDate day) {}

    record Balance(String name,long amount,boolean receivable) {}

    void forgetWeb(long uid);

    void forget(Long account);

    Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction);

    void clear(Long account);

    List<EntryView> latest(long uid,int limit);

    /** Người dùng gõ chữ đồng ý thay vì bấm nút lưu bản nháp nhiều khoản. */
    Optional<String> approveBatch(long uid,long account);

    /** Các dòng của bản nháp nhiều khoản đang chờ lưu. */
    List<EntryView> draft(long uid,long account);

    OutgoingMessage editDraft(long uid,long account,int row,long amount);

    OutgoingMessage addToDraft(long uid,long account,String label,long amount);

    /** Bot đang hỏi thêm điều gì về tiền: UNIT, DIRECTION…, null nếu không hỏi gì. */
    String pendingAction(long uid,long account);

    String pendingText(long uid,long account);

    boolean deletePending(long account);

    List<Balance> balances(long uid);

    /** Khoản nợ đang nói tới trong chat này. */
    Optional<Balance> lastBalance(long uid,long account);

    List<String> walletNames(long uid);

    /** Đang chờ người dùng đồng ý, hủy hoặc bổ sung cho một thao tác tiền. */
    boolean awaiting(long uid,long account);

    /** Khoản đang nói tới ngay trước tin này, 0 nếu đã đổi chủ đề. */
    long entryFocus(long uid,long account);

    /** Việc vừa làm với khoản nợ đang nói tới là một lần trả. */
    boolean lastDebtWasPayment(long uid,long account);

    String budgetFocus(long uid,long account);

    /** Tên nhóm chi có trong câu, ví dụ “Ăn uống”. */
    String categoryIn(String folded);

    String exactCategory(String folded);

    /** Số đồng của một cụm tiền như 45k, 1tr2, 50.000đ. 0 nếu không đọc được. */
    long value(String amount);

    /** Khoản chi lớn nhất của kỳ, để câu "xóa khoản đó" ngay sau trỏ đúng khoản. */
    Optional<Long> largestId(long uid,String period,LocalDate today);

    String largest(long uid,String period,LocalDate today);

    String average(long uid,LocalDate today);

    String moveEntry(long uid,long id,LocalDate day);

    String flipEntry(long uid,long id,boolean income);

    String tagEntry(long uid,long id,String category);

    void moveUser(long from, long to);

    Optional<OutgoingMessage> handle(AppUser user, Long account, String raw, IncomingMessage msg, TransactionInterpreterService.Result ai);

    void delivered(long account,String source);

    Optional<Long> debtForReminder(long uid,long account,String text);

    Optional<String> webAsk(AppUser user,String session,String text);

    Optional<String> ask(AppUser user,String text);

    String confirm(Long uid, Long account, String data);
}
