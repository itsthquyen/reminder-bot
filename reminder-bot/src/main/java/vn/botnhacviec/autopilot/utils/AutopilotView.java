package vn.botnhacviec.autopilot.utils;

import vn.botnhacviec.autopilot.constants.AutopilotConstants;
import vn.botnhacviec.autopilot.constants.AutopilotMessages;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.feature.service.FeatureRouterService;

import java.util.ArrayList;
import java.util.List;

/** Bảng bật tắt các việc bot tự làm. */
public final class AutopilotView {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.AUTOPILOT.key() + ":";

    private AutopilotView() {
    }

    public static OutgoingMessage panel(String title, List<AutoNotice> notices, long userId) {
        var text = new StringBuilder(title);
        List<Button> toggles = new ArrayList<>();
        boolean anyOff = false;
        for (AutoNotice notice : notices) {
            boolean on = notice.on(userId);
            if (!on && notice.topic().withAll()) anyOff = true;
            String mark = on ? AutopilotMessages.IS_ON : AutopilotMessages.IS_OFF;
            text.append(AutopilotMessages.LINE.formatted(mark, notice.topic().shown(), notice.when(userId)));
            toggles.add(button(mark + " " + notice.topic().shown(), AutopilotConstants.TOGGLE + notice.topic()));
        }
        List<List<Button>> rows = new ArrayList<>();
        for (int from = 0; from < toggles.size(); from += AutopilotConstants.BUTTONS_PER_ROW)
            rows.add(List.copyOf(toggles.subList(from, Math.min(from + AutopilotConstants.BUTTONS_PER_ROW, toggles.size()))));
        rows.add(List.of(anyOff ? button(AutopilotMessages.TURN_ALL_ON, AutopilotConstants.ALL)
                : button(AutopilotMessages.TURN_ALL_OFF, AutopilotConstants.NONE)));
        return new OutgoingMessage(text.append(AutopilotMessages.HINT).toString(), rows);
    }

    /** Lời mời, chỉ kể những việc người này chưa bật. */
    public static OutgoingMessage invite(List<AutoNotice> off, long userId) {
        var text = new StringBuilder(AutopilotMessages.INVITE);
        for (AutoNotice notice : off) text.append(AutopilotMessages.INVITE_LINE.formatted(notice.topic().shown(), notice.when(userId)));
        return new OutgoingMessage(text.append(AutopilotMessages.INVITE_ONCE).toString(), List.of(
                List.of(button(AutopilotMessages.INVITE_ALL, AutopilotConstants.ALL)),
                List.of(button(AutopilotMessages.INVITE_PICK, AutopilotConstants.PICK), button(AutopilotMessages.INVITE_NO, AutopilotConstants.DECLINE))));
    }

    /** Hỏi một lần khi người dùng lâu không bấm gì. */
    public static OutgoingMessage stillWant(NoticeTopic topic) {
        List<Button> row = new ArrayList<>();
        row.add(button(AutopilotMessages.KEEP_BUTTON, AutopilotConstants.KEEP + topic));
        if (topic == NoticeTopic.NEWS) row.add(button(AutopilotMessages.BIG_BUTTON, AutopilotConstants.BIG_ONLY));
        row.add(button(AutopilotMessages.STOP_BUTTON, AutopilotConstants.STOP + topic));
        return new OutgoingMessage(AutopilotMessages.STILL_WANT.formatted(AutopilotMessages.TIMES.get(topic)), List.of(row));
    }

    private static Button button(String label, String data) {
        return new Button(label, BUTTON + data);
    }
}
