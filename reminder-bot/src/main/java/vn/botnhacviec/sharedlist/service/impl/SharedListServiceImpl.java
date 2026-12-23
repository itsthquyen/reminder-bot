package vn.botnhacviec.sharedlist.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.sharedlist.constants.SharedListConstants;
import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.domain.SharedList;
import vn.botnhacviec.sharedlist.domain.SharedListWatch;
import vn.botnhacviec.sharedlist.dto.SharedBoard;
import vn.botnhacviec.sharedlist.repository.SharedItemRepository;
import vn.botnhacviec.sharedlist.repository.SharedListRepository;
import vn.botnhacviec.sharedlist.repository.SharedListWatchRepository;
import vn.botnhacviec.sharedlist.service.SharedListService;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class SharedListServiceImpl implements SharedListService {

    private final SharedListRepository lists;
    private final SharedItemRepository items;
    private final SharedListWatchRepository watches;
    private final TimeProvider time;

    public SharedListServiceImpl(SharedListRepository lists, SharedItemRepository items, SharedListWatchRepository watches, TimeProvider time) {
        this.lists = lists;
        this.items = items;
        this.watches = watches;
        this.time = time;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SharedBoard> ofGroup(long workspaceId) {
        return lists.findFirstByWorkspaceIdAndClosedFalseOrderByIdDesc(workspaceId).map(this::board);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SharedBoard> ofHousehold(long householdId) {
        return lists.findFirstByHouseholdIdAndClosedFalseOrderByIdDesc(householdId).map(this::board);
    }

    @Override
    public SharedBoard createForGroup(long workspaceId, String name, List<String> titles, String by) {
        return create(new SharedList(workspaceId, null, cut(name, SharedListConstants.MAX_NAME), time.now().getEpochSecond()), titles, by);
    }

    @Override
    public SharedBoard createForHousehold(long householdId, String name, List<String> titles, String by) {
        return create(new SharedList(null, householdId, cut(name, SharedListConstants.MAX_NAME), time.now().getEpochSecond()), titles, by);
    }

    private SharedBoard create(SharedList list, List<String> titles, String by) {
        var saved = lists.save(list);
        titles.forEach(t -> add(board(saved), t, by));
        return board(saved);
    }

    private static String cut(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    @Override
    @Transactional(readOnly = true)
    public SharedBoard board(SharedList list) {
        return new SharedBoard(list, items.findByListIdOrderById(list.getId()));
    }

    @Override
    public Optional<SharedItem> add(SharedBoard board, String title, String by) {
        String wanted = ChatLanguage.fold(title);
        boolean known = board.open().stream().anyMatch(i -> ChatLanguage.fold(i.getTitle()).equals(wanted));
        if (known || board.items().size() >= SharedListConstants.MAX_ITEMS) return Optional.empty();
        return Optional.of(items.save(new SharedItem(board.list().getId(), cut(title, SharedListConstants.MAX_TITLE), by, time.now().toEpochMilli())));
    }

    @Override
    public void change(SharedItem item, Consumer<SharedItem> change) {
        change.accept(item);
        item.setChangedAt(time.now().toEpochMilli());
        items.save(item);
    }

    @Override
    public void changeList(SharedList list, Consumer<SharedList> change) {
        change.accept(list);
        lists.save(list);
    }

    @Override
    public void watch(long householdId, long userId, boolean on) {
        var known = watches.findByHouseholdIdAndUserId(householdId, userId);
        if (on && known.isEmpty()) watches.save(new SharedListWatch(householdId, userId));
        if (!on) known.ifPresent(watches::delete);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> watchers(long householdId) {
        return watches.findByHouseholdId(householdId).stream().map(SharedListWatch::getUserId).toList();
    }
}
