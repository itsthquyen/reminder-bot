package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ReceiptPreviewService;
import vn.botnhacviec.expense.utils.MediaMoney;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.wallet.service.WalletService;
import java.util.Optional;

@Service
public class ReceiptPreviewServiceImpl implements ReceiptPreviewService {

    private final ExpenseBatchService batch;
    private final TimeProvider time;
    private final FinancePolicyService policy;
    private final WalletService wallets;

    public ReceiptPreviewServiceImpl(ExpenseBatchService batch, TimeProvider time, FinancePolicyService policy,
            WalletService wallets) {
        this.batch = batch;
        this.time = time;
        this.policy = policy;
        this.wallets = wallets;
    }

    @Override
    @Transactional
    public Optional<OutgoingMessage> mediaPreview(AppUser user, long account, String text, boolean voice, String direction) {
        if (!policy.writable(user.getId())) return ExpenseConversationServiceImpl.reply(FinancePolicyConstants.PAUSED);
        var local = time.nowIn(user.zone());
        var rows = voice ? MediaMoney.voice(text,local) : MediaMoney.receipt(text,local.toLocalDate(),direction);
        if (rows.isEmpty()) return Optional.empty();
        return Optional.of(batch.media(user.getId(),account,rows,wallets.primary(user.getId())));
    }
}
