package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface ExpenseConversationService {





    void forget(Long account);

    Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction);

    void clear(Long account);

    /** Người dùng gõ chữ đồng ý thay vì bấm nút lưu bản nháp nhiều khoản. */
    Optional<String> approveBatch(long uid,long account);

    /** Các dòng của bản nháp nhiều khoản đang chờ lưu. */
    List<EntryView> draft(long uid,long account);

    OutgoingMessage editDraft(long uid,long account,int row,long amount);

    OutgoingMessage addToDraft(long uid,long account,String label,long amount);

    boolean deletePending(long account);

    List<String> walletNames(long uid);

    /** Tên nhóm chi có trong câu, ví dụ “Ăn uống”. */
    String categoryIn(String folded);

    String exactCategory(String folded);

    /** Số đồng của một cụm tiền như 45k, 1tr2, 50.000đ. 0 nếu không đọc được. */
    long value(String amount);

    Optional<OutgoingMessage> handle(AppUser user, Long account, String raw, IncomingMessage msg, InterpretedTransactions ai);

    void delivered(long account,String source);

    String confirm(Long uid, Long account, String data);
}
