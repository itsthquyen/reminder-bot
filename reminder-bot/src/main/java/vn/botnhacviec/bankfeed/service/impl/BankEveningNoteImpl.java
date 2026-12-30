package vn.botnhacviec.bankfeed.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.autoledger.service.EveningNote;
import vn.botnhacviec.bankfeed.constants.BankFeedMessages;
import vn.botnhacviec.bankfeed.constants.FeedEventState;
import vn.botnhacviec.bankfeed.domain.BankFeedConnection;
import vn.botnhacviec.bankfeed.repository.BankFeedEventRepository;
import vn.botnhacviec.bankfeed.service.BankFeedService;
import vn.botnhacviec.bankfeed.utils.BankFeedView;

import java.util.Optional;

/** Cuối bảng buổi tối: những lần tiền chỉ chuyển chỗ, để người dùng biết vì sao không thấy trong sổ. */
@Service
public class BankEveningNoteImpl implements EveningNote {

    private final BankFeedService feed;
    private final BankFeedEventRepository events;

    public BankEveningNoteImpl(BankFeedService feed, BankFeedEventRepository events) {
        this.feed = feed;
        this.events = events;
    }

    @Override
    public Optional<String> take(long userId) {
        var ids = feed.connections(userId).stream().map(BankFeedConnection::getId).toList();
        if (ids.isEmpty()) return Optional.empty();
        var moved = events.findByConnectionIdInAndStateAndNotifiedFalse(ids, FeedEventState.MOVED);
        moved.forEach(e -> e.setNotified(true));
        events.saveAll(moved);
        String said = BankFeedView.moved(moved);
        return said.isEmpty() ? Optional.empty() : Optional.of(BankFeedMessages.MOVED_NOTE.formatted(said));
    }
}
