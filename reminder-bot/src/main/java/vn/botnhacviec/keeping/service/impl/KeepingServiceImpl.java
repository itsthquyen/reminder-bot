package vn.botnhacviec.keeping.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.keeping.constants.KeepingMessages;
import vn.botnhacviec.keeping.domain.KeptItem;
import vn.botnhacviec.keeping.repository.KeptItemRepository;
import vn.botnhacviec.keeping.service.KeepingService;
import vn.botnhacviec.keeping.utils.ItemNames;
import vn.botnhacviec.note.service.NoteService;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Service
@Transactional
public class KeepingServiceImpl implements KeepingService {

    private final KeptItemRepository items;
    private final NoteService notes;
    private final TimeProvider time;

    public KeepingServiceImpl(KeptItemRepository items, NoteService notes, TimeProvider time) {
        this.items = items;
        this.notes = notes;
        this.time = time;
    }

    private static String note(KeptItem item) {
        return KeepingMessages.NOTE_TEXT.formatted(item.getItem(), item.getPlace());
    }

    /** Người dùng có thể đã xóa ghi chú đi kèm ở danh sách ghi chú; khi đó món đồ cũng coi như đã xóa. */
    @Override
    public List<KeptItem> all(long userId) {
        var all = items.findByUserIdOrderByUpdatedAtDescIdDesc(userId);
        var gone = all.stream().filter(i -> i.getNoteId() == null || notes.find(userId, i.getNoteId()).isEmpty()).toList();
        items.deleteAll(gone);
        return all.stream().filter(i -> !gone.contains(i)).toList();
    }

    @Override
    public Optional<KeptItem> find(long userId, long id) {
        return all(userId).stream().filter(i -> i.getId() == id).findFirst();
    }

    @Override
    public Optional<KeptItem> named(long userId, String mention) {
        return ItemNames.best(all(userId), KeptItem::getItem, mention);
    }

    @Override
    public KeptItem add(long userId, String item, String place) {
        var known = all(userId).stream().filter(i -> ItemNames.same(i.getItem(), item)).findFirst();
        if (known.isPresent()) return known.get().getPlace().equalsIgnoreCase(place) ? known.get() : move(known.get(), place);
        var added = new KeptItem(userId, item, place, time.now().getEpochSecond());
        added.setNoteId(notes.saveText(userId, note(added)).id());
        return items.save(added);
    }

    @Override
    public KeptItem move(KeptItem item, String place) {
        item.move(place, time.now().getEpochSecond());
        notes.updateContent(item.getUserId(), item.getNoteId(), note(item));
        return items.save(item);
    }

    @Override
    public KeptItem change(KeptItem item, Consumer<KeptItem> change) {
        change.accept(item);
        return items.save(item);
    }

    @Override
    public void remove(KeptItem item) {
        items.delete(item);
        notes.delete(item.getUserId(), item.getNoteId());
    }
}
