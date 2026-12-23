package vn.botnhacviec.account.repository;

import vn.botnhacviec.account.constants.PersonalTables;

import java.util.List;
import java.util.Map;

/** Xóa, chuyển và xuất các bảng khai trong PersonalTables. */
public interface PersonalTableRepository {

    int delete(PersonalTables.Owned table, long uid);

    /** Chuyển sang người khác; dòng trùng khóa thì giữ của người nhận. */
    void move(PersonalTables.Owned table, long from, long to);

    void moveShared(long from, long to);

    Map<String, List<Map<String, Object>>> export(long uid);

    /** Số dòng dùng chung còn trỏ tới người này. */
    long sharedReferences(long uid);

    // ---- dữ liệu dùng chung khi một người xóa tài khoản

    List<Long> householdsOwnedBy(long uid);

    List<Long> householdMembers(long householdId);

    void handOverHousehold(long householdId, long next);

    void deleteHousehold(long householdId);

    void leaveHouseholds(long uid);

    /** Giao quỹ của người này cho người khác trong nhóm, nếu còn ai. */
    void handOverFunds(long uid);

    /** Danh sách đi chợ của cả nhóm cũng vậy. */
    void handOverShoppingLists(long uid);

    /** Các ô có thể chứa tên người này: bảng, mã dòng, cột, chữ đã mã hóa. */
    List<NameCell> nameCells(long uid);

    void rename(NameCell cell, String encrypted);

    void detachFundMember(long uid);

    record NameCell(String table, long id, String column, String encrypted) {
    }
}
