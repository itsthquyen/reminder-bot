package vn.botnhacviec.channel;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.constants.ItemActionsMessages;

import java.util.List;

/** Mỗi nút mang ID cố định của mục, không phụ thuộc thứ tự trong danh sách. */
public final class ItemActions {
    private ItemActions() {}
    public static final int PAGE = 5;

    public static OutgoingMessage note(String text, long id) {
        return item(text, "note", id);
    }

    public static OutgoingMessage reminder(String text, long id) {
        return item(text, "reminder", id);
    }

    private static OutgoingMessage item(String text, String kind, long id) {
        String key = "item:" + kind + ":";
        return new OutgoingMessage(text, List.of(List.of(
                new Button(ItemActionsMessages.SUA, key + "edit:" + id),
                new Button(ItemActionsMessages.XOA, key + "delete:" + id))));
    }

    public static OutgoingMessage more(OutgoingMessage item, String kind, int offset) {
        return new OutgoingMessage(item.text(), List.of(item.buttons().getFirst(),
                List.of(new Button(ItemActionsMessages.XEM_THEM, "more:" + kind + ":" + offset))));
    }
}
