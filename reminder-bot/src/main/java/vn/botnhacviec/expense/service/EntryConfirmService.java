package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.ledger.dto.FinanceContext;
import java.util.Optional;

/** Xem lại và đồng ý ghi, xóa một khoản. */
public interface EntryConfirmService {

    String confirm(Long uid, Long account, String data);

    /** Khoản đang nói tới. */
    Optional<OutgoingMessage> showEntry(long uid, FinanceContext state);
}
