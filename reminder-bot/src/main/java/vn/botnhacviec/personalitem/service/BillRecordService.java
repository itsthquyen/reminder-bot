package vn.botnhacviec.personalitem.service;

import vn.botnhacviec.personalitem.dto.PersonalItemView;

import java.time.LocalDate;

/** Ghi việc trả một hóa đơn vào sổ thu chi và vào lịch sử của hóa đơn. Nơi gọi tự kiểm quyền và khóa. */
public interface BillRecordService {

    /** Ghi một khoản chi mới cho kỳ của ngày này. Trả về mã khoản trong sổ. */
    long record(long uid, PersonalItemView bill, LocalDate day, long amount);

    /** Khoản đã có trong sổ chính là hóa đơn này. named: lấy tên và nhóm của hóa đơn cho khoản đó. False khi khoản đã gắn với hóa đơn khác. */
    boolean attach(long uid, PersonalItemView bill, LocalDate day, long amount, long entryId, boolean named);

    /** Bỏ việc trả của kỳ này, cả khoản trong sổ. False khi kỳ này chưa trả. */
    boolean erase(long uid, long id, LocalDate period);
}
