package vn.botnhacviec.expense.service;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.expense.dto.EntryInputDto;
import java.time.LocalDate;

/** Ghi một khoản thu chi từ trang web. */
public interface EntryWriteService {

    /** Hôm nay theo múi giờ của người dùng. */
    LocalDate today(long uid);

    /** Thêm khi id null, không thì sửa đúng phiên bản đang xem. */
    void save(long uid, Long id, EntryInputDto body);

    /** Khoản đã tách, đã hoàn tiền hoặc đã đổi thì báo lỗi. */
    void checkMutable(long uid,long id,Long revision);
}
