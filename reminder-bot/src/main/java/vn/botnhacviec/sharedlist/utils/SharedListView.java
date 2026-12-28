package vn.botnhacviec.sharedlist.utils;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.sharedlist.constants.SharedListMessages;
import vn.botnhacviec.sharedlist.domain.SharedItem;
import vn.botnhacviec.sharedlist.dto.SharedBoard;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.SpendingText.money;

public final class SharedListView {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final int MAX_BUTTONS = 12;

    private SharedListView() {
    }

    public static String titles(List<SharedItem> items) {
        return items.stream().map(SharedItem::getTitle).collect(Collectors.joining(", "));
    }

    public static String text(SharedBoard board) {
        String due = board.list().getDueOn() == null ? "" : SharedListMessages.DUE.formatted(DAY.format(board.list().getDueOn()));
        String open = board.open().stream().map(i ->
                SharedListMessages.OPEN_ITEM.formatted(i.getTitle(), i.getAssignee() == null ? ""
                : SharedListMessages.WHO.formatted(i.getAssignee()))).collect(Collectors.joining());
        String done = board.items().stream().filter(i -> !i.open())
                .map(i -> SharedListMessages.DONE_ITEM.formatted(i.getTitle(), i.getCheckedBy(), i.getCost() == null ? ""
                : SharedListMessages.COST.formatted(money(i.getCost())))).collect(Collectors.joining());
        return SharedListMessages.BOARD.formatted(board.list().getName(), due, open + done, board.items().isEmpty() ? SharedListMessages.EMPTY : "");
    }

    /** prefix là tiền tố nút của nhóm hoặc của chat riêng. */
    public static OutgoingMessage board(SharedBoard board, String prefix, String after) {
        var buttons = board.open().stream().limit(MAX_BUTTONS)
                .map(i -> List.of(new Button(SharedListMessages.BUTTON.formatted(i.getTitle()), prefix + i.getId()))).toList();
        return new OutgoingMessage(text(board) + after, buttons);
    }
}
