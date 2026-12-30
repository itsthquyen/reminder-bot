package vn.botnhacviec.insight.utils;

import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.insight.constants.MoneyHabitConstants;
import vn.botnhacviec.insight.constants.MoneyHabitMessages;

import java.util.List;

/** Nút xem thêm dưới tổng kết tuần. */
public final class WeeklyButtons {

    private WeeklyButtons() {
    }

    public static OutgoingMessage under(String report) {
        return new OutgoingMessage(report, List.of(List.of(button(MoneyHabitMessages.COMPARE_BUTTON, MoneyHabitConstants.COMPARE_MONTH),
                button(MoneyHabitMessages.LARGEST_BUTTON, MoneyHabitConstants.LARGEST))));
    }

    public static Button button(String label, String data) {
        return new Button(label, FeatureRouterService.BUTTON_PREFIX + FeatureKind.MONEY_REPORT.key() + ":" + data);
    }
}
