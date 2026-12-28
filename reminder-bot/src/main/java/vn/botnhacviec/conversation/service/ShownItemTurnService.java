package vn.botnhacviec.conversation.service;

import vn.botnhacviec.conversation.dto.ReadingTurn;
/** Câu nói về mục vừa hiện: hỏi lại điều đã ghi, sửa hoặc xóa mục vừa xem. */
public interface ShownItemTurnService {

    /** Hỏi lại điều đã ghi, hoặc nhắc tới một ghi chú vừa hiện. */
    boolean recallNote(ReadingTurn t, String text);

    boolean editsShownItem(ReadingTurn t, String text);
}
