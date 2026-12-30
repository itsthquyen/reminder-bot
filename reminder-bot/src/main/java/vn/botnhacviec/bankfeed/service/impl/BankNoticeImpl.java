package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.service.AutoNotice;

/** Tự ghi giao dịch ngân hàng trong bảng bật tắt. */
@Service
public class BankNoticeImpl implements AutoNotice {

    private final BankFeedService feed;
    private final AutoLedgerService ledger;

    public BankNoticeImpl(BankFeedService feed, AutoLedgerService ledger) {
        this.feed = feed;
        this.ledger = ledger;
    }

    @Override
    public NoticeTopic topic() {
        return NoticeTopic.BANK;
    }

    @Override
    public boolean available() {
        return feed.phoneEnabled() || feed.enabled();
    }

    @Override
    public boolean on(long userId) {
        return ledger.bankOn(userId);
    }

    @Override
    public void turn(long userId, boolean on) {
        ledger.turnBank(userId, on);
    }

    @Override
    public String when(long userId) {
        return feed.connections(userId).isEmpty() ? BankFeedMessages.NOTICE_NOT_CONNECTED : BankFeedMessages.NOTICE_WHEN;
    }
}
