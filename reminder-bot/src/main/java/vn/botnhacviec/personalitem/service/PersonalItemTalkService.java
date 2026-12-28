package vn.botnhacviec.personalitem.service;

import vn.botnhacviec.personalitem.dto.PersonalItemFocus;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemView;

import java.time.LocalDate;
import java.util.List;

/** Tìm, mô tả và lưu mục cá nhân trong lúc trò chuyện. Nhớ mục đang nói tới để hiểu câu sau. */
public interface PersonalItemTalkService {

    /** Giờ hiện tại, tính bằng giây. */
    long now();

    /** Quên mục đang nói tới. */
    void clear(long account);

    /** Nhớ mục đang nói tới. Bước OPEN là đang xem, bước khác là đang chờ xác nhận. */
    void focus(long uid, long account, PersonalItemView item, String step);

    /** Số tiền trong câu. Ném IllegalArgumentException nếu không hợp lệ. */
    long amount(String text);

    /** Mục đúng tên hoặc “#mã”, null nếu không có. */
    PersonalItemView find(long uid, String kind, String title);

    /** Một dòng tóm tắt cho người dùng. */
    String describe(PersonalItemView i, LocalDate date);

    /** Lưu rồi trả câu báo đã lưu. */
    String saved(long uid, long account, PersonalItemInput input, Long old);

    /** Danh sách tóm tắt. */
    String list(List<PersonalItemView> items, LocalDate date);

    /** Hỏi xác nhận trước khi ghi nhận hoặc xóa. */
    String pending(long uid, long account, PersonalItemView item, String action, long value);

    /** Tên người được nhắc tới, hiểu cả “vợ mình”, “cô ấy”. Null nếu chưa biết là ai. */
    String person(long uid, String key, PersonalItemFocus ctx);

    /** Các việc của một dự án, theo thứ tự tạo. */
    List<PersonalItemView> tasks(long uid, long parent);
}
