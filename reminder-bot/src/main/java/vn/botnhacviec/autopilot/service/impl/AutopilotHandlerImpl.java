package vn.botnhacviec.autopilot.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.autopilot.constants.AutopilotConstants;
import vn.botnhacviec.autopilot.constants.AutopilotMessages;
import vn.botnhacviec.autopilot.utils.AutopilotView;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.NoticeTopic;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.AutoNotice;
import vn.botnhacviec.feature.service.FeatureHandler;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import static vn.botnhacviec.autopilot.constants.AutopilotPatterns.*;

/** “Bật tự động”, “tắt tự động”, và bảng bật tắt từng việc bot tự làm. */
@Service
public class AutopilotHandlerImpl implements FeatureHandler {

    private static final String SET = "AUTOPILOT_SET";
    private static final String SHOW = "AUTOPILOT_STATUS";

    private final List<AutoNotice> notices;

    public AutopilotHandlerImpl(List<AutoNotice> notices) {
        this.notices = notices.stream().filter(AutoNotice::available).sorted(Comparator.comparing(AutoNotice::topic)).toList();
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.AUTOPILOT;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        if (ON.matcher(said).matches()) return Optional.of(turnAll(message, true));
        if (OFF.matcher(said).matches()) return Optional.of(turnAll(message, false));
        return PANEL.matcher(said).matches() ? Optional.of(panel(message, SHOW, AutopilotMessages.PANEL)) : Optional.empty();
    }

    private FeatureResult panel(FeatureMessage message, String action, String title) {
        return FeatureResult.of(action).say(AutopilotView.panel(title, notices, message.userId()));
    }

    /** Tự ghi vào sổ không nằm trong nhóm này: đó là việc phải tự bật. */
    private FeatureResult turnAll(FeatureMessage message, boolean on) {
        notices.stream().filter(n -> n.topic().withAll()).forEach(n -> n.turn(message.userId(), on));
        return panel(message, SET, on ? AutopilotMessages.ALL_ON : AutopilotMessages.ALL_OFF);
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        if (data.equals(AutopilotConstants.ALL) || data.equals(AutopilotConstants.NONE))
            return Optional.of(turnAll(message, data.equals(AutopilotConstants.ALL)));
        if (data.equals(AutopilotConstants.PICK)) return Optional.of(panel(message, SHOW, AutopilotMessages.PANEL));
        if (data.equals(AutopilotConstants.DECLINE)) return Optional.of(FeatureResult.of(SHOW).say(AutopilotMessages.DECLINED));
        if (data.equals(AutopilotConstants.BIG_ONLY)) return Optional.of(FeatureResult.command(AutopilotMessages.BIG_COMMAND));
        if (data.startsWith(AutopilotConstants.KEEP)) return Optional.of(FeatureResult.of(SHOW).say(AutopilotMessages.KEPT));
        boolean stop = data.startsWith(AutopilotConstants.STOP);
        String name = data.substring((stop ? AutopilotConstants.STOP : AutopilotConstants.TOGGLE).length());
        var notice = notices.stream().filter(n -> n.topic() == NoticeTopic.valueOf(name)).findFirst();
        if (notice.isEmpty()) return Optional.empty();
        notice.get().turn(message.userId(), !stop && !notice.get().on(message.userId()));
        return Optional.of(stop ? FeatureResult.of(SET).say(AutopilotMessages.STOPPED.formatted(notice.get().topic().shown()))
                : panel(message, SET, AutopilotMessages.PANEL));
    }
}
