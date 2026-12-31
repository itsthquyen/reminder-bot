package vn.botnhacviec.usualentry.repository;

import vn.botnhacviec.usualentry.dto.PastEntry;
import vn.botnhacviec.usualentry.dto.ShownButtons;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Các khoản chi người dùng tự ghi, và bảng usual_keyboard. */
public interface UsualEntryRepository {

    /** Khoản chi trong khoảng ngày này, mới nhất trước. Bỏ khoản bot tự ghi, tiền hoàn, hóa đơn chung và khoản cố định. */
    List<PastEntry> findTyped(long userId, LocalDate from, LocalDate to);

    Optional<PastEntry> findTyped(long userId, long id);

    ShownButtons buttons(long userId);

    void saveButtons(long userId, ShownButtons buttons);
}
