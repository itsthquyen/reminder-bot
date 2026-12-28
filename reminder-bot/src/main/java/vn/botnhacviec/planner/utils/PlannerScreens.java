package vn.botnhacviec.planner.utils;

import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerArea;
import vn.botnhacviec.planner.constants.PlannerButton;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.domain.PlannerForm;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.PlannerField;
import vn.botnhacviec.planner.dto.PlannerOption;
import vn.botnhacviec.planner.dto.PlannerOutcome;

import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.planner.constants.PlannerTalkPatterns.*;
import static vn.botnhacviec.planner.constants.PlannerTalkText.*;
import static vn.botnhacviec.planner.service.PlannerTalkService.BUTTON_PREFIX;

/** Dựng tin nhắn kèm nút cho menu /plan. */
public final class PlannerScreens {

    /** Nền tảng không có nút chỉ chọn được bằng số từ 1 đến 9, nên mỗi tin tối đa 9 nút. */
    private static final int PER_PAGE = 7;
    private static final int SHORT_LABEL = 16;

    private PlannerScreens() {
    }

    public static String data(Object... parts) {
        var out = new StringBuilder(BUTTON_PREFIX);
        for (int i = 0; i < parts.length; i++) out.append(i == 0 ? "" : ":").append(parts[i]);
        return out.toString();
    }

    public static OutgoingMessage menu(boolean group) {
        var rows = new ArrayList<List<Button>>();
        if (group) rows.add(List.of(area(PlannerArea.NHOM), area(PlannerArea.NHA)));
        else {
            PlannerActions.find(PlannerActions.NEW_APPOINTMENT)
                    .ifPresent(a -> rows.add(List.of(new Button(a.label(), data(PlannerButton.ACTION, a.key(), 0)))));
            rows.add(List.of(area(PlannerArea.LICH), area(PlannerArea.VIEC)));
            rows.add(List.of(area(PlannerArea.TIEN), area(PlannerArea.NHA)));
            rows.add(List.of(new Button(PlannerArea.NHOM.label, data(PlannerButton.GROUPS))));
        }
        rows.add(List.of(new Button(TYPED, data(PlannerButton.HELP))));
        return new OutgoingMessage(MENU, rows);
    }

    private static Button area(PlannerArea area) {
        return new Button(area.label, data(PlannerButton.AREA, area, 0, 0));
    }

    public static OutgoingMessage groups(List<PlannerOption> groups) {
        var rows = new ArrayList<List<Button>>();
        groups.forEach(g -> rows.add(List.of(new Button(g.label(), data(PlannerButton.AREA, PlannerArea.NHOM, g.value(), 0)))));
        rows.add(List.of(back()));
        return new OutgoingMessage(groups.isEmpty() ? NO_GROUP : PICK_GROUP, rows);
    }

    public static OutgoingMessage area(PlannerArea area, List<PlannerAction> actions, long scope, int page, String group) {
        int from = Math.min(Math.max(page, 0) * PER_PAGE, Math.max(actions.size() - 1, 0));
        int to = Math.min(from + PER_PAGE, actions.size());
        var rows = new ArrayList<List<Button>>();
        for (var action : actions.subList(from, to)) rows.add(List.of(new Button(action.label(), data(PlannerButton.ACTION, action.key(), scope))));
        rows.add(to < actions.size() ? List.of(back(), new Button(MORE, data(PlannerButton.AREA, area, scope, page + 1))) : List.of(back()));
        return new OutgoingMessage(group == null ? AREA.formatted(area.label) : AREA_IN_GROUP.formatted(area.label, group), rows);
    }

    public static OutgoingMessage step(PlannerAction action, PlannerForm form, boolean group) {
        int at = form.values().size();
        PlannerField field = action.fields().get(at);
        var text = new StringBuilder(STEP.formatted(action.label(), at + 1, action.fields().size(), field.question()));
        if (field.optional()) text.append(OPTIONAL);
        if (field.ask().pick) text.append(TYPE_NAME);
        if (group) text.append(TYPE_IN_GROUP);
        var buttons = new ArrayList<Button>();
        for (int i = 0; i < form.options().size(); i++) buttons.add(new Button(form.options().get(i).label(), data(PlannerButton.OPTION, form.code(), at, i)));
        var rows = rows(buttons);
        var last = new ArrayList<Button>();
        if (field.optional()) last.add(new Button(SKIP, data(PlannerButton.SKIP, form.code(), at)));
        if (field.optional() && at + 1 < action.fields().size()
                && action.fields().subList(at, action.fields().size()).stream().allMatch(PlannerField::optional))
            last.add(new Button(ENOUGH, data(PlannerButton.ENOUGH, form.code(), at)));
        last.add(new Button(STOP, data(PlannerButton.STOP, form.code())));
        rows.add(last);
        return new OutgoingMessage(text.toString(), rows);
    }

    /** @param action việc trong menu đã sinh ra kết quả này, null nếu người dùng gõ lệnh */
    public static OutgoingMessage outcome(PlannerOutcome outcome, PlannerAction action, long scope) {
        var rows = new ArrayList<List<Button>>();
        var again = action == null ? null : new Button(AGAIN, data(PlannerButton.ACTION, action.key(), scope));
        switch (outcome.state()) {
            case PREVIEW -> {
                var first = new ArrayList<Button>();
                first.add(new Button(SAVE, data(PlannerButton.SAVE, outcome.scope(), outcome.code())));
                if (PlannerActions.retime(outcome.feature())
                        .isPresent()) first.add(new Button(RETIME, data(PlannerButton.RETIME, outcome.scope(), outcome.code())));
                first.add(new Button(DISCARD, data(PlannerButton.DISCARD, outcome.scope(), outcome.code())));
                rows.add(first);
                // Việc "đổi giờ" chỉ sửa bản xem trước, làm lại từ đầu thì vô nghĩa
                if (again != null && action.area() != null) rows.add(List.of(again));
            }
            case SAVED -> {
                if (outcome.code() != null) rows.add(List.of(new Button(UNDO, data(PlannerButton.UNDO, outcome.scope(), outcome.code())), back()));
                else rows.add(List.of(back()));
            }
            case REJECTED -> rows.add(again == null ? List.of(back()) : List.of(again, back()));
            default -> rows.add(List.of(back()));
        }
        return new OutgoingMessage(readable(outcome.text()), rows);
    }

    /** Bản xem trước không lưu được nữa nhưng bản nháp còn: mời xem lại với dữ liệu mới. */
    public static OutgoingMessage outdated(String text, long scope, String code) {
        return new OutgoingMessage(text, List.of(List.of(new Button(REVIEW, data(PlannerButton.REVIEW, scope, code)), back())));
    }

    public static OutgoingMessage note(String text) {
        return new OutgoingMessage(text, List.of(List.of(back())));
    }

    /** Ngày giờ kiểu máy (2026-12-17T09:00) đổi sang kiểu người Việt đọc. */
    public static String readable(String text) {
        String s = ISO_RANGE.matcher(text).replaceAll(RANGE);
        return ISO_DATE.matcher(ISO_MOMENT.matcher(s).replaceAll(MOMENT)).replaceAll(DATE);
    }

    private static Button back() {
        return new Button(BACK, data(PlannerButton.MENU));
    }

    private static List<List<Button>> rows(List<Button> buttons) {
        int width = buttons.stream().allMatch(b -> b.label().length() <= SHORT_LABEL) ? PlannerLimits.BUTTONS_PER_ROW : 1;
        var rows = new ArrayList<List<Button>>();
        for (int i = 0; i < buttons.size(); i += width) rows.add(buttons.subList(i, Math.min(i + width, buttons.size())));
        return rows;
    }
}
