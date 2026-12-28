package vn.botnhacviec.expense.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.user.domain.AppUser;
import java.util.Optional;

/** Chọn ví cho khoản đang nói, và trả lời bản nháp đang chờ đồng ý. */
public interface WalletTurnService {

    Optional<OutgoingMessage> withWallet(AppUser user,long account,String raw,FinanceContext s,
                                                 InterpretedTransactions ai);
}
