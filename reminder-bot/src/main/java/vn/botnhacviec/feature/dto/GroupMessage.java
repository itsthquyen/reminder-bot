package vn.botnhacviec.feature.dto;

import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Supplier;
import java.util.regex.Matcher;

/**
 * Một câu nhắn trong nhóm. Người nói và nhóm chỉ được tạo trong dữ liệu khi có tính năng thật sự cần,
 * để bot không ghi lại những người chỉ đang trò chuyện với nhau.
 *
 * @param said      câu đã chuẩn hóa, không kèm người dùng
 * @param addressed có gọi đích danh bot không
 */
public record GroupMessage(FeatureMessage said, IncomingMessage source, boolean addressed, Supplier<UserContext> speaker, Supplier<Workspace> group) {

    public String text() {
        return said.text();
    }

    public String folded() {
        return said.folded();
    }

    public String original(Matcher match, int part) {
        return said.original(match, part);
    }

    public LocalDateTime now() {
        return said.now();
    }

    public LocalDate today() {
        return said.today();
    }

    /** Tên hiển thị của người đang nói. */
    public String name() {
        return source.displayName();
    }

    public long userId() {
        return speaker.get().user().getId();
    }

    public long groupId() {
        return group.get().getId();
    }
}
