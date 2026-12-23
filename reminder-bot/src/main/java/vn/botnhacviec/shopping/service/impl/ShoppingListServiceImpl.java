package vn.botnhacviec.shopping.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.shopping.constants.ShoppingMessages;
import vn.botnhacviec.shopping.constants.ShoppingStatus;
import vn.botnhacviec.shopping.dto.ShoppingItem;
import vn.botnhacviec.shopping.dto.ShoppingList;
import vn.botnhacviec.shopping.repository.ShoppingRepository;
import vn.botnhacviec.shopping.service.ShoppingListService;
import vn.botnhacviec.user.domain.WorkspaceMember;
import vn.botnhacviec.user.repository.WorkspaceMemberRepository;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ShoppingListServiceImpl implements ShoppingListService {

    private final ShoppingRepository repository;
    private final WorkspaceMemberRepository members;

    public ShoppingListServiceImpl(ShoppingRepository repository, WorkspaceMemberRepository members) {
        this.repository = repository;
        this.members = members;
    }

    @Override
    public Optional<ShoppingList> current(long userId, Long workspaceId) {
        return repository.findLatest(userId, workspaceId, ShoppingStatus.OPEN);
    }

    @Override
    public ShoppingList add(long userId, Long workspaceId, List<String> titles) {
        var list = current(userId, workspaceId).orElseGet(() -> create(userId, workspaceId, ShoppingMessages.DEFAULT_TITLE));
        var known = list.openItems().stream().map(i -> ChatLanguage.fold(i.title())).toList();
        repository.insertItems(list.id(), titles.stream().filter(t -> !known.contains(ChatLanguage.fold(t))).toList(), userId);
        return reload(list);
    }

    @Override
    public ShoppingList create(long userId, Long workspaceId, String title) {
        current(userId, workspaceId).ifPresent(this::close);
        long id = repository.insertList(userId, workspaceId, title, ShoppingStatus.OPEN);
        return repository.findById(id).orElseThrow();
    }

    @Override
    public ShoppingList check(ShoppingList list, List<Long> itemIds, Long checkedBy) {
        repository.updateChecked(itemIds, checkedBy);
        return reload(list);
    }

    @Override
    public ShoppingList assign(ShoppingList list, List<Long> itemIds, Long personId) {
        repository.updateAssigned(itemIds, personId);
        return reload(list);
    }

    @Override
    public ShoppingList remove(ShoppingList list, List<Long> itemIds) {
        repository.deleteItems(itemIds);
        return reload(list);
    }

    @Override
    public ShoppingList replace(ShoppingList list, long itemId, String title) {
        repository.updateTitle(itemId, title);
        return reload(list);
    }

    @Override
    public ShoppingList setQuantity(ShoppingList list, long itemId, String quantity) {
        repository.updateQuantity(itemId, quantity);
        return reload(list);
    }

    @Override
    public ShoppingList setNote(ShoppingList list, long itemId, String note) {
        repository.updateNote(itemId, note);
        return reload(list);
    }

    @Override
    public void close(ShoppingList list) {
        repository.updateStatus(list.id(), ShoppingStatus.CLOSED);
    }

    @Override
    public void saveTemplate(ShoppingList list) {
        repository.findLatest(list.userId(), list.workspaceId(), ShoppingStatus.TEMPLATE)
                .ifPresent(old -> repository.updateStatus(old.id(), ShoppingStatus.CLOSED));
        long id = repository.insertList(list.userId(), list.workspaceId(), list.title(), ShoppingStatus.TEMPLATE);
        repository.insertItems(id, list.items().stream().map(ShoppingItem::title).toList(), list.userId());
    }

    @Override
    public Optional<ShoppingList> reuse(long userId, Long workspaceId) {
        return repository.findLatest(userId, workspaceId, ShoppingStatus.TEMPLATE)
                .or(() -> repository.findLatest(userId, workspaceId, ShoppingStatus.CLOSED))
                .filter(old -> !old.items().isEmpty())
                .map(old -> add(userId, workspaceId, old.items().stream().map(ShoppingItem::title).toList()));
    }

    @Override
    public Optional<ShoppingList> owning(long userId, long itemId) {
        return repository.findByItem(itemId).filter(list -> list.workspaceId() == null ? list.userId() == userId
                : members.existsById(new WorkspaceMember.Key(list.workspaceId(), userId)));
    }

    private ShoppingList reload(ShoppingList list) {
        return repository.findById(list.id()).orElseThrow();
    }
}
