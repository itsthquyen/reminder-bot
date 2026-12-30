package vn.botnhacviec.autoledger.service;

import vn.botnhacviec.autoledger.dto.AutoDraft;
import vn.botnhacviec.autoledger.dto.AutoRow;

import java.time.LocalDate;
import java.util.List;

/** Sổ của các khoản bot tự ghi: ghi, nhận ra khoản trùng, rút lại. */
public interface AutoLedgerService {

    /** Người này cho ghi giao dịch ngân hàng mà không hỏi từng khoản. */
    boolean bankOn(long userId);

    void turnBank(long userId, boolean on);

    /** Ghi một khoản từ tin ngân hàng. Đã có khoản đó trong sổ thì dùng luôn, không ghi thêm. Trả về mã khoản. */
    long write(long userId, AutoDraft draft);

    /** Khoản này đã có trong sổ, do người dùng gõ hoặc là khoản cố định. */
    boolean knows(long userId, AutoDraft draft);

    /** Người dùng vừa gõ khoản mà bot đã tự ghi: giữ khoản họ gõ, bỏ khoản tự ghi. Trả về các khoản đã bỏ. */
    List<AutoRow> joinTyped(long userId, LocalDate today);

    /** Rút lại một khoản. Khoản do người dùng tự gõ thì giữ, chỉ gỡ phần bot đã gắn. */
    void withdraw(long userId, long entryId);

    /** Khoản tự ghi chính là khoản người dùng đã gõ: giữ khoản họ gõ. */
    void merge(long userId, AutoRow auto, long typedId);
}
