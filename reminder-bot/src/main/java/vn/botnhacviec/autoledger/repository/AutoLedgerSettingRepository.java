package vn.botnhacviec.autoledger.repository;

import java.time.LocalDate;
import java.util.List;

/** Bảng auto_ledger_setting. */
public interface AutoLedgerSettingRepository {

    boolean bankOn(long userId);

    void saveBank(long userId, boolean on);

    List<Long> findBankOn();

    /** Giành quyền gửi bảng của ngày này. False nếu đã xét rồi. */
    boolean claimTable(long userId, LocalDate day);
}
