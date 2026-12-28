package vn.botnhacviec.planner.service;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.planner.dto.PlannerScreen;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;

import java.util.Optional;

/** Menu, câu hỏi từng bước và nút bấm của /plan. {@code group} là null khi ở chat riêng. */
public interface PlannerTalkService {

    String BUTTON_PREFIX = "plan:";

    /**
     * Trả lời một tin chữ. Rỗng nếu tin không dành cho kế hoạch.
     *
     * @param text    chat riêng: nguyên văn; nhóm: phần sau /plan
     * @param buttons nền tảng có nút bấm không
     */
    Optional<OutgoingMessage> said(UserContext user, Workspace group, String chat, String text, boolean buttons);

    Optional<OutgoingMessage> spokenGroup(UserContext user, Workspace group, String chat, String text);

    PlannerScreen pressed(UserContext user, Workspace group, String chat, String data);

    /** Bỏ câu hỏi đang dở vì người dùng đã chuyển sang việc khác. */
    void leave(UserContext user, Workspace group);
}
