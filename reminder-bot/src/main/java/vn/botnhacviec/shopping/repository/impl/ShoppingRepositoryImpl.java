package vn.botnhacviec.shopping.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.shopping.constants.ShoppingStatus;
import vn.botnhacviec.shopping.dto.ShoppingItem;
import vn.botnhacviec.shopping.dto.ShoppingList;
import vn.botnhacviec.shopping.repository.ShoppingRepository;

import java.util.List;
import java.util.Optional;

@Repository
public class ShoppingRepositoryImpl implements ShoppingRepository {

    private static final String FIND_LATEST_PRIVATE =
            "select id from shopping_list where user_id=? and workspace_id is null and status=? order by id desc limit 1";
    private static final String FIND_LATEST_SHARED = "select id from shopping_list where workspace_id=? and status=? order by id desc limit 1";
    private static final String FIND_LIST = "select id,user_id,workspace_id,title_enc from shopping_list where id=?";
    private static final String FIND_ITEMS =
            "select id,list_id,title_enc,quantity_text,note_enc,added_by,assigned_to,checked_by from shopping_item where list_id=? order by id";
    private static final String FIND_LIST_OF_ITEM = "select list_id from shopping_item where id=?";
    private static final String INSERT_LIST = "insert into shopping_list(user_id,workspace_id,title_enc,status,created_at) values(?,?,?,?,?)";
    private static final String FIND_NEWEST_ID = "select max(id) from shopping_list where user_id=?";
    private static final String INSERT_ITEM = "insert into shopping_item(list_id,title_enc,added_by) values(?,?,?)";
    private static final String UPDATE_STATUS = "update shopping_list set status=? where id=?";
    private static final String UPDATE_CHECKED = "update shopping_item set checked_by=?,checked_at=? where id=?";
    private static final String UPDATE_ASSIGNED = "update shopping_item set assigned_to=? where id=?";
    private static final String UPDATE_TITLE = "update shopping_item set title_enc=? where id=?";
    private static final String UPDATE_QUANTITY = "update shopping_item set quantity_text=? where id=?";
    private static final String UPDATE_NOTE = "update shopping_item set note_enc=? where id=?";
    private static final String DELETE_ITEM = "delete from shopping_item where id=?";

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final TimeProvider time;

    public ShoppingRepositoryImpl(JdbcTemplate db, CryptoService crypto, TimeProvider time) {
        this.db = db;
        this.crypto = crypto;
        this.time = time;
    }

    @Override
    public Optional<ShoppingList> findLatest(long userId, Long workspaceId, ShoppingStatus status) {
        var ids = workspaceId == null ? db.queryForList(FIND_LATEST_PRIVATE, Long.class, userId, status.name())
                : db.queryForList(FIND_LATEST_SHARED, Long.class, workspaceId, status.name());
        return ids.isEmpty() ? Optional.empty() : findById(ids.getFirst());
    }

    @Override
    public Optional<ShoppingList> findById(long listId) {
        var items = db.query(FIND_ITEMS, (rs, i) -> new ShoppingItem(rs.getLong(1), rs.getLong(2), crypto.decryptText(rs.getString(3)),
                rs.getString(4), crypto.decryptText(rs.getString(5)), rs.getObject(6, Long.class), rs.getObject(7, Long.class),
                        rs.getObject(8, Long.class)), listId);
        return db.query(FIND_LIST, (rs, i) -> new ShoppingList(rs.getLong(1), rs.getLong(2), rs.getObject(3, Long.class),
                crypto.decryptText(rs.getString(4)), items), listId).stream().findFirst();
    }

    @Override
    public Optional<ShoppingList> findByItem(long itemId) {
        return db.queryForList(FIND_LIST_OF_ITEM, Long.class, itemId).stream().findFirst().flatMap(this::findById);
    }

    @Override
    public long insertList(long userId, Long workspaceId, String title, ShoppingStatus status) {
        db.update(INSERT_LIST, userId, workspaceId, crypto.encryptText(title), status.name(), time.now().getEpochSecond());
        return db.queryForObject(FIND_NEWEST_ID, Long.class, userId);
    }

    @Override
    public void insertItems(long listId, List<String> titles, long addedBy) {
        for (String title : titles) db.update(INSERT_ITEM, listId, crypto.encryptText(title), addedBy);
    }

    @Override
    public void updateStatus(long listId, ShoppingStatus status) {
        db.update(UPDATE_STATUS, status.name(), listId);
    }

    @Override
    public void updateChecked(List<Long> itemIds, Long checkedBy) {
        Long at = checkedBy == null ? null : time.now().getEpochSecond();
        for (long id : itemIds) db.update(UPDATE_CHECKED, checkedBy, at, id);
    }

    @Override
    public void updateAssigned(List<Long> itemIds, Long userId) {
        for (long id : itemIds) db.update(UPDATE_ASSIGNED, userId, id);
    }

    @Override
    public void updateTitle(long itemId, String title) {
        db.update(UPDATE_TITLE, crypto.encryptText(title), itemId);
    }

    @Override
    public void updateQuantity(long itemId, String quantity) {
        db.update(UPDATE_QUANTITY, quantity, itemId);
    }

    @Override
    public void updateNote(long itemId, String note) {
        db.update(UPDATE_NOTE, crypto.encryptText(note), itemId);
    }

    @Override
    public void deleteItems(List<Long> itemIds) {
        for (long id : itemIds) db.update(DELETE_ITEM, id);
    }
}
