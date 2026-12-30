package vn.botnhacviec.expense.repository;

import vn.botnhacviec.expense.dto.EntryChange;

/** Truy vấn cơ sở dữ liệu của EntryQuickActionService. Đều trả về 0 khi khoản đã đổi phiên bản. */
public interface EntryQuickActionRepository {

    void lockUser(long uid);

    int setCategory(long uid, long id, long revision, String category);

    int replace(long uid, long id, long revision, EntryChange change);

    int delete(long uid, long id, long revision);
}
