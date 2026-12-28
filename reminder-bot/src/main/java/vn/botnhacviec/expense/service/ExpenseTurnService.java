package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.user.domain.AppUser;

import java.util.Optional;

/** Xử lý một lượt nói về tiền: việc đang chờ trả lời, xóa khoản, ngân sách, nợ, rồi mới tới ghi khoản. */
public interface ExpenseTurnService {

    /** Xử lý câu đã tách phần ví. */
    Optional<OutgoingMessage> route(AppUser user, Long account, String raw, FinanceContext state);

    /** Xử lý nút xác nhận hoặc hủy xóa. */
    String confirm(Long uid, Long account, String data);
}
