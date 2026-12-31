package vn.botnhacviec.autoledger.service.impl;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import vn.botnhacviec.autoledger.constants.AutoLedgerMessages;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.autoledger.utils.EveningView;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.EntrySavedListener;
import vn.botnhacviec.user.domain.AppUser;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

import static vn.botnhacviec.language.utils.SpendingText.money;

/** Người dùng vừa gõ một khoản: nếu bot đã tự ghi nó từ tin ngân hàng thì ghép lại ngay, để không tính hai lần. */
@Service
@Order(1)
public class TypedEntryListenerImpl implements EntrySavedListener {

    private final AutoLedgerService ledger;
    private final TimeProvider time;

    public TypedEntryListenerImpl(AutoLedgerService ledger, TimeProvider time) {
        this.ledger = ledger;
        this.time = time;
    }

    @Override
    public Optional<OutgoingMessage> afterSaved(UserContext context) {
        AppUser user = context.user();
        return ledger.joinTyped(user.getId(), time.nowIn(user.zone()).toLocalDate()).stream().findFirst()
                .map(auto -> OutgoingMessage.of(AutoLedgerMessages.JOINED.formatted(EveningView.name(auto), money(auto.amount()),
                        auto.bank() == null ? AutoLedgerMessages.SOME_BANK : auto.bank())));
    }
}
