package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.dto.EntryView;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.user.domain.AppUser;

import java.time.*;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

public interface ExpenseBatchService {

    void clear(Long account);

    Optional<OutgoingMessage> preview(AppUser user, Long account, String raw,Long wallet);

    OutgoingMessage media(long uid, long account, List<MediaMoney.Row> rows, Long wallet);

    /** Các dòng của bản nháp đang chờ, trống nếu không có bản nháp. */
    List<EntryView> lines(long uid,long account);

    /** Sửa số tiền của một dòng, amount = 0 là bỏ dòng đó. */
    OutgoingMessage change(long uid,long account,int row,long amount);

    OutgoingMessage add(long uid,long account,String label,long amount);

    Optional<OutgoingMessage> editDraft(long uid,long account,String text);

    /** Dữ liệu nút lưu của bản nháp đang chờ. Có khoản nghi trùng thì phải bấm nút để chọn. */
    Optional<String> approval(long uid, long account);

    String confirm(Long uid, Long account, String data);
}
