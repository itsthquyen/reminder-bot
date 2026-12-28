package vn.botnhacviec.account.repository.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.botnhacviec.account.constants.PersonalTables;
import vn.botnhacviec.account.repository.PersonalTableRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Tên bảng và cột trong các câu ghép chuỗi đều lấy từ hằng số, không có gì do người dùng nhập. */
@Repository
public class PersonalTableRepositoryImpl implements PersonalTableRepository {

    private static final String IN_MY_LISTS =
            " l.household_id in (select household_id from household_member where user_id=?) or l.workspace_id in (select workspace_id "
            + "from workspace_member where user_id=?)";
    private static final String SHARED_ITEMS =
            "select i.id,i.added_by_enc,i.assignee_enc,i.checked_enc,i.removed_enc from shared_item i join shared_list l on l.id=i.list_id where" + IN_MY_LISTS;
    private static final String HOUSEHOLD_ENTRIES =
            "select id,author_enc,payer_enc from household_entry where household_id in (select household_id from household_member where "
            + "user_id=?) or created_by=?";
    private static final String FUND_LOGS =
            "select g.id,g.text_enc from team_fund_log g join team_fund f on f.id=g.fund_id where f.workspace_id in (select workspace_id "
            + "from workspace_member where user_id=?)";
    private static final String FUND_MEMBERS = "select id,name_enc from team_fund_member where user_id=?";
    private static final String HOUSEHOLDS_OWNED = "select id from household where owner_id=?";
    private static final String HOUSEHOLD_MEMBERS = "select user_id from household_member where household_id=? order by id";
    private static final String HOUSEHOLD_OWNER = "update household set owner_id=? where id=?";
    private static final String HOUSEHOLD_OWNER_ROLE = "update household_member set role='OWNER' where household_id=? and user_id=?";
    private static final String DELETE_HOUSEHOLD = "delete from household where id=?";
    private static final String LEAVE_HOUSEHOLDS = "delete from household_member where user_id=?";
    private static final String CLOSE_INVITES =
            "update household_invite set closed=true where household_id in (select household_id from household_member where user_id=?)";
    private static final String HAND_OVER_FUNDS =
            "update team_fund set treasurer_id=(select min(m.user_id) from workspace_member m where "
            + "m.workspace_id=team_fund.workspace_id and m.user_id<>?) where treasurer_id=? "
            + "and exists (select 1 from workspace_member m where m.workspace_id=team_fund.workspace_id and m.user_id<>?)";
    private static final String HAND_OVER_LISTS =
            "update shopping_list set user_id=(select min(m.user_id) from workspace_member m where "
            + "m.workspace_id=shopping_list.workspace_id and m.user_id<>?) where user_id=? "
            + "and exists (select 1 from workspace_member m where m.workspace_id=shopping_list.workspace_id and m.user_id<>?)";
    private static final String DETACH_FUND_MEMBER = "update team_fund_member set user_id=null where user_id=?";
    private static final String KEEP_OWNER_ROLE =
            "update household_member set role='OWNER' where user_id=? and household_id in (select household_id from household_member "
            + "where user_id=? and role='OWNER')";
    private static final String DROP_DOUBLE_MEMBER =
            "delete from household_member where user_id=? and household_id in (select household_id from household_member where user_id=?)";
    private static final String DROP_DOUBLE_VOTE =
            "delete from team_poll_vote where user_id=? and poll_id in (select poll_id from team_poll_vote where user_id=?)";
    private static final String DROP_DOUBLE_FUND_MEMBER =
            "update team_fund_member set user_id=null where user_id=? and fund_id in (select fund_id from team_fund_member where user_id=?)";

    private final JdbcTemplate db;

    public PersonalTableRepositoryImpl(JdbcTemplate db) {
        this.db = db;
    }

    @Override
    public int delete(PersonalTables.Owned table, long uid) {
        return db.update("delete from " + table.table() + " where user_id=?", uid);
    }

    @Override
    public void move(PersonalTables.Owned table, long from, long to) {
        if (!table.many() || !table.keys().isEmpty()) {
            String same = table.keys().stream().map(k -> " and o." + k + "=" + table.table() + "." + k).collect(Collectors.joining());
            db.update("delete from " + table.table() + " where user_id=? and exists (select 1 from " + table.table()
                    + " o where o.user_id=?" + same + ")", from, to);
        }
        db.update("update " + table.table() + " set user_id=? where user_id=?", to, from);
    }

    @Override
    public void moveShared(long from, long to) {
        db.update(KEEP_OWNER_ROLE, to, from);
        db.update(DROP_DOUBLE_MEMBER, from, to);
        db.update(DROP_DOUBLE_VOTE, from, to);
        db.update(DROP_DOUBLE_FUND_MEMBER, from, to);
        PersonalTables.SHARED.forEach((table, columns) -> columns.forEach(c -> db.update("update " + table + " set " + c + "=? where " + c + "=?", to, from)));
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(long uid) {
        var out = new LinkedHashMap<String, List<Map<String, Object>>>();
        PersonalTables.EXPORT.forEach((section, sql) -> out.put(section, db.queryForList(sql, uid)));
        return out;
    }

    @Override
    public long sharedReferences(long uid) {
        long total = 0;
        for (var e : PersonalTables.SHARED.entrySet()) for (String column : e.getValue()) {
            Long n = db.queryForObject("select count(*) from " + e.getKey() + " where " + column + "=?", Long.class, uid);
            total += n == null ? 0 : n;
        }
        return total;
    }

    @Override
    public List<Long> householdsOwnedBy(long uid) {
        return db.queryForList(HOUSEHOLDS_OWNED, Long.class, uid);
    }

    @Override
    public List<Long> householdMembers(long householdId) {
        return db.queryForList(HOUSEHOLD_MEMBERS, Long.class, householdId);
    }

    @Override
    public void handOverHousehold(long householdId, long next) {
        db.update(HOUSEHOLD_OWNER, next, householdId);
        db.update(HOUSEHOLD_OWNER_ROLE, householdId, next);
    }

    @Override
    public void deleteHousehold(long householdId) {
        db.update(DELETE_HOUSEHOLD, householdId);
    }

    @Override
    public void leaveHouseholds(long uid) {
        db.update(CLOSE_INVITES, uid);
        db.update(LEAVE_HOUSEHOLDS, uid);
    }

    @Override
    public void handOverFunds(long uid) {
        db.update(HAND_OVER_FUNDS, uid, uid, uid);
    }

    @Override
    public void handOverShoppingLists(long uid) {
        db.update(HAND_OVER_LISTS, uid, uid, uid);
    }

    @Override
    public List<NameCell> nameCells(long uid) {
        var cells = new ArrayList<NameCell>();
        cells(cells, "shared_item", db.queryForList(SHARED_ITEMS, uid, uid));
        cells(cells, "household_entry", db.queryForList(HOUSEHOLD_ENTRIES, uid, uid));
        cells(cells, "team_fund_log", db.queryForList(FUND_LOGS, uid));
        cells(cells, "team_fund_member", db.queryForList(FUND_MEMBERS, uid));
        return cells;
    }

    private static void cells(List<NameCell> out, String table, List<Map<String, Object>> rows) {
        for (var row : rows) row.forEach((column, value) -> {
            if (value instanceof String text) out.add(new NameCell(table, ((Number) row.get("id")).longValue(), column, text));
        });
    }

    @Override
    public void rename(NameCell cell, String encrypted) {
        db.update("update " + cell.table() + " set " + cell.column() + "=? where id=?", encrypted, cell.id());
    }

    @Override
    public void detachFundMember(long uid) {
        db.update(DETACH_FUND_MEMBER, uid);
    }
}
