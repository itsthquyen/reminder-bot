package vn.botnhacviec.usualentry.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.usualentry.constants.UsualEntryConstants;
import vn.botnhacviec.usualentry.dto.DayEntries;
import vn.botnhacviec.usualentry.dto.PastEntry;
import vn.botnhacviec.usualentry.dto.QuickEntry;
import vn.botnhacviec.usualentry.dto.ShownButtons;
import vn.botnhacviec.usualentry.repository.UsualEntryRepository;
import vn.botnhacviec.usualentry.service.UsualEntryService;
import vn.botnhacviec.usualentry.utils.EntryText;
import vn.botnhacviec.usualentry.utils.UsualEntryFinder;
import vn.botnhacviec.usualentry.utils.UsualEntryView;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class UsualEntryServiceImpl implements UsualEntryService {

    private final UsualEntryRepository entries;

    public UsualEntryServiceImpl(UsualEntryRepository entries) {
        this.entries = entries;
    }

    private List<PastEntry> usual(long userId, LocalDate today) {
        return UsualEntryFinder.usual(entries.findTyped(userId, today.minusDays(UsualEntryConstants.LOOK_BACK_DAYS), today));
    }

    private List<PastEntry> on(long userId, LocalDate day) {
        return entries.findTyped(userId, day, day);
    }

    private static Stream<QuickEntry> spoken(List<PastEntry> found, LocalDateTime now) {
        return found.stream().flatMap(e -> EntryText.of(e, now).map(text -> new QuickEntry(e.id(), text)).stream());
    }

    @Override
    public boolean any(long userId, LocalDateTime now) {
        return spoken(usual(userId, now.toLocalDate()), now).findAny().isPresent();
    }

    @Override
    public List<QuickEntry> left(long userId, LocalDateTime now) {
        var today = now.toLocalDate();
        return spoken(UsualEntryFinder.missing(usual(userId, today), on(userId, today)), now).limit(UsualEntryConstants.LISTED).toList();
    }

    @Override
    public List<List<Button>> buttons(long userId, LocalDateTime now) {
        return UsualEntryView.rows(left(userId, now), UsualEntryConstants.USUAL);
    }

    @Override
    public DayEntries ofDay(long userId, LocalDate day, LocalDateTime now) {
        var then = on(userId, day).reversed();
        var left = UsualEntryFinder.distinct(UsualEntryFinder.missing(then, on(userId, now.toLocalDate())));
        var unspoken = left.stream().filter(e -> EntryText.of(e, now).isEmpty()).map(PastEntry::label).toList();
        return new DayEntries(day, then.size(), spoken(left, now).limit(UsualEntryConstants.YESTERDAY_LISTED).toList(), unspoken);
    }

    @Override
    public Optional<QuickEntry> find(long userId, long entryId, LocalDateTime now) {
        return entries.findTyped(userId, entryId).flatMap(e -> EntryText.of(e, now).map(text -> new QuickEntry(e.id(), text)));
    }

    @Override
    public List<String> pinned(long userId, LocalDateTime now) {
        if (entries.buttons(userId).hidden()) return List.of();
        return spoken(usual(userId, now.toLocalDate()), now).map(QuickEntry::text)
                .filter(text -> text.length() <= UsualEntryConstants.MAX_BUTTON).limit(UsualEntryConstants.ON_KEYBOARD).toList();
    }

    @Override
    @Transactional
    public void hideButtons(long userId, boolean hidden) {
        var known = entries.buttons(userId);
        entries.saveButtons(userId, new ShownButtons(known.texts(), known.toldOn(), hidden));
    }

    @Override
    @Transactional
    public List<String> claimNewButtons(long userId, LocalDateTime now) {
        var known = entries.buttons(userId);
        if (known.hidden() || now.toLocalDate().equals(known.toldOn())) return List.of();
        var pinned = pinned(userId, now);
        var fresh = pinned.stream().filter(text -> !known.texts().contains(text)).toList();
        if (fresh.isEmpty()) return fresh;
        // Nhớ cả các nút đã báo trước đây: khoản nào ra vào bàn phím mấy lần cũng chỉ báo một lần
        var told = Stream.concat(fresh.stream(), known.texts().stream()).limit(UsualEntryConstants.TOLD_KEPT).toList();
        entries.saveButtons(userId, new ShownButtons(told, now.toLocalDate(), false));
        return fresh;
    }
}
