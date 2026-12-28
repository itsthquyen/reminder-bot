package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ButtonPress;
import vn.botnhacviec.conversation.dto.ButtonOutcome;
/** Một nhóm nút bấm. Thêm nút mới thì thêm một lớp cài đặt interface này, thứ tự xét đặt bằng @Order. */
public interface ButtonHandler {

    ButtonOutcome press(ButtonPress press);
}
