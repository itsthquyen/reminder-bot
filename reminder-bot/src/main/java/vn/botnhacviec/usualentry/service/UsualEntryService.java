package vn.botnhacviec.usualentry.service;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.usualentry.dto.DayEntries;
import vn.botnhacviec.usualentry.dto.QuickEntry;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Khoản quen và khoản của ngày trước, để ghi lại bằng một lần bấm. now là giờ của người dùng. */
public interface UsualEntryService {

    /** Người này có khoản quen nào không, kể cả khoản hôm nay đã ghi. */
    boolean any(long userId, LocalDateTime now);

    /** Khoản quen mà hôm nay chưa ghi, lặp nhiều đứng trước. */
    List<QuickEntry> left(long userId, LocalDateTime now);

    /** Như trên, viết sẵn thành các hàng nút. */
    List<List<Button>> buttons(long userId, LocalDateTime now);

    DayEntries ofDay(long userId, LocalDate day, LocalDateTime now);

    Optional<QuickEntry> find(long userId, long entryId, LocalDateTime now);

    /** Chữ trên các nút ghim ở cuối khung chat. Rỗng khi chưa có khoản quen hoặc người dùng đã tắt. */
    List<String> pinned(long userId, LocalDateTime now);

    void hideButtons(long userId, boolean hidden);

    /** Các nút mới có so với lần báo trước, đồng thời ghi nhận là đã báo. Mỗi ngày nhiều nhất một lần. */
    List<String> claimNewButtons(long userId, LocalDateTime now);
}
