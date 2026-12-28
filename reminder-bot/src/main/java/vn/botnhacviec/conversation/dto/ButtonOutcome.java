package vn.botnhacviec.conversation.dto;

import vn.botnhacviec.channel.IncomingMessage;

/**
 * Kết quả của một nhóm nút.
 *
 * @param handled false thì nhóm sau xét tiếp
 * @param retype  câu lệnh cần chạy lại từ đầu như người dùng tự gõ, null nếu đã xong
 */
public record ButtonOutcome(boolean handled, IncomingMessage retype) {

    public static final ButtonOutcome NOT_MINE = new ButtonOutcome(false, null);
    public static final ButtonOutcome DONE = new ButtonOutcome(true, null);

    public static ButtonOutcome retype(IncomingMessage message) {
        return new ButtonOutcome(true, message);
    }
}
