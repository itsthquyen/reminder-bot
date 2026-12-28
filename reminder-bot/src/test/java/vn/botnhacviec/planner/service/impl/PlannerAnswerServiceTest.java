package vn.botnhacviec.planner.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.planner.constants.PlannerAsk;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.service.PlannerAnswerService;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.user.service.UserService;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Câu trả lời gõ tay trong menu /plan. Hôm nay là thứ Tư 16/12/2026, 10:00. */
class PlannerAnswerServiceTest extends FlowTestBase {

    @Autowired private PlannerAnswerService answers;
    @Autowired private UserService users;
    private Turn turn;

    @BeforeEach
    void today() {
        String id = UUID.randomUUID().toString();
        var user = users.resolve(Channel.TELEGRAM, id, id, "An");
        turn = new Turn(user, user.personal(), new Board(), Instant.parse("2026-12-16T03:00:00Z"), "");
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "MONEY|80k|80000", "MONEY|80 nghìn|80000", "MONEY|80 ngàn đồng|80000", "MONEY|500.000|500000", "MONEY|1,250,000đ|1250000", "MONEY|500000|500000", "MONEY|500.000đ|500000",
            "MONEY|2 triệu|2000000", "MONEY|2,5 triệu|2500000", "MONEY|1tr5|1500000", "MONEY|1tr250|1250000", "MONEY|50|", "MONEY|0|", "MONEY|1tr05|", "MONEY|-5k|", "MONEY|nhiều|",
            "MINUTES|45|45", "MINUTES|45 phút|45", "MINUTES|1 tiếng|60", "MINUTES|1 tiếng rưỡi|90", "MINUTES|một tiếng|60", "MINUTES|nửa tiếng|30", "MINUTES|2h|120", "MINUTES|1h15|75", "MINUTES|0|", "MINUTES|3000|", "MINUTES|lâu lắm|",
            "TIME|9h|09:00", "TIME|9|09:00", "TIME|14:30|14:30", "TIME|14h30|14:30", "TIME|3h chiều|15:00", "TIME|8 giờ rưỡi sáng|08:30", "TIME|25h|", "TIME|lúc nào cũng được|",
            "DAY|hôm nay|2026-12-16", "DAY|mai|2026-12-17", "DAY|ngày kia|2026-12-18", "DAY|thứ 6|2026-12-18", "DAY|+3|2026-12-19", "DAY|20/12|2026-12-20", "DAY|5/1|2027-01-05", "DAY|20/12/2027|2027-12-20",
            "DAY|31/2|", "DAY|9h|", "DAY|hôm nào đó|",
            "PAST_DAY|hôm qua|2026-12-15", "PAST_DAY|20/12|2025-12-20", "PAST_DAY|15/12|2026-12-15",
            "MONTH|tháng 9|2026-09", "MONTH|9/2026|2026-09", "MONTH|2026-09|2026-09", "MONTH|13/2026|",
            "COUNT|3|3", "COUNT|3 người|3", "COUNT|0|", "COUNT|vài|", "AMOUNT|5kg|5kg", "AMOUNT|3 hộp|3 hop", "AMOUNT|nhiều|",
            "PAIRS|gạo 400g, thịt 300g|gạo:400g,thịt:300g", "PAIRS|đóng gói trước 1 ngày, nhập hàng trước 3 ngày|đóng gói:1,nhập hàng:3", "PAIRS|đồ ăn:350k,đồ nhà 150k|đồ ăn:350k,đồ nhà:150k", "PAIRS|trứng 4 quả|trứng:4 quả", "PAIRS|gạo|",
            "NAME|đặt vé|đặt vé"})
    void readsWhatPeopleType(PlannerAsk ask, String said, String expected) {
        assertThat(answers.read(ask, said, turn)).isEqualTo(expected);
    }
}
