package vn.botnhacviec.conversation.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.user.domain.AppUser;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Chỉ nhớ ID theo tài khoản chat riêng. Không lưu nội dung hay giá trị đang sửa. */
public interface ItemEditService {

    void notes(Long account, List<Long> ids);

    void reminder(Long account, long id);

    /** Đang chờ người dùng trả lời một bước sửa hoặc xóa. */
    boolean waiting(long account);

    /** Đang chờ đồng ý xóa một mục. */
    boolean confirming(long account);

    java.util.Optional<String> noteText(long uid,long id);

    /** Ghi chú duy nhất có dạng "tên là giá trị" với đúng tên này. */
    java.util.Optional<Map.Entry<Long,String>> noteNamed(long uid,String name);

    void clear(Long account);

    Optional<Long> photo(long account,int index);

    /** Use only the list shown in this chat, never the current order in the database. */
    Optional<String> noteReference(AppUser user, long account, String raw);

    Optional<OutgoingMessage> handle(AppUser user, Long account, String raw);

    OutgoingMessage selectItem(AppUser user, Long account, boolean isReminder, long id, boolean delete);

    OutgoingMessage askNote(AppUser user, Long account, String arg);

    OutgoingMessage askReminders(AppUser user, Long account, List<Integer> numbers);

    String pressDelete(AppUser user, Long account, String data);
}
