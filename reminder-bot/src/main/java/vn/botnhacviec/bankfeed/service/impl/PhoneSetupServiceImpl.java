package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.autoledger.service.AutoLedgerService;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedChannel;
import vn.botnhacviec.bankfeed.constants.MacroFields;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.dto.PhoneSetup;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.service.PhoneSetupService;
import vn.botnhacviec.bankfeed.utils.MacroFile;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.feature.service.UserNotificationService;
import vn.botnhacviec.user.repository.AppUserRepository;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.Objects;

@Service
public class PhoneSetupServiceImpl implements PhoneSetupService {

    private final BankFeedService feed;
    private final AutoLedgerService ledger;
    private final UserNotificationService notifications;
    private final AppUserRepository users;
    private final TimeProvider time;
    private final ObjectMapper json;
    private final SecureRandom random = new SecureRandom();

    public PhoneSetupServiceImpl(BankFeedService feed, AutoLedgerService ledger, UserNotificationService notifications, AppUserRepository users,
            TimeProvider time, ObjectMapper json) {
        this.feed = feed;
        this.ledger = ledger;
        this.notifications = notifications;
        this.users = users;
        this.time = time;
        this.json = json;
    }

    @Override
    public PhoneSetup status(long userId) {
        var phones = feed.connections(userId).stream().filter(c -> c.getChannel() == FeedChannel.PHONE).toList();
        LocalDate today = time.nowIn(users.findById(userId).orElseThrow().zone()).toLocalDate();
        return new PhoneSetup(feed.phoneEnabled(), !phones.isEmpty(),
                phones.stream().map(BankFeedConnection::getLastEventAt).filter(Objects::nonNull).max(Long::compare).orElse(null),
                phones.stream().anyMatch(c -> today.equals(c.getUnreadOn())), ledger.bankOn(userId), time.now().getEpochSecond());
    }

    @Override
    public String newAddress(long userId) {
        return feed.connect(userId, BankFeedMessages.PHONE, FeedChannel.PHONE).url();
    }

    @Override
    public boolean sendMacro(long userId, String address) {
        // Địa chỉ do trang web gửi lên, nên phải đúng là một địa chỉ đang dùng của chính người này
        String token = address.substring(address.lastIndexOf('/') + 1);
        var mine = feed.byToken(token).filter(c -> c.getUserId() == userId && c.getChannel() == FeedChannel.PHONE);
        if (mine.isEmpty()) return false;
        byte[] file = MacroFile.forAddress(feed.phoneAddress(token), time.now().toEpochMilli(), random::nextLong, json);
        return notifications.sendFile(userId, MacroFields.FILE_NAME, file, BankFeedMessages.MACRO_CAPTION);
    }

    @Override
    public void turnAuto(long userId, boolean on) {
        ledger.turnBank(userId, on);
    }
}
