package vn.botnhacviec.language;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.language.time.VietnameseTimeParser;

import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * "Bây giờ" cố định: Thứ Ba 15/12/2026 lúc 10:00.
 * Muốn thêm câu mới: thêm một dòng vào bảng tương ứng.
 */
class VietnameseTimeParserTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 10, 0);
    private final VietnameseTimeParser parser = new VietnameseTimeParser();

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource(delimiter = '|', textBlock = """
            # ---- ngày tương đối
            mai 8h nộp bài                         | 2026-12-16T08:00 | nộp bài
            ngày mai 8 giờ nộp bài                 | 2026-12-16T08:00 | nộp bài
            chiều nay 3h họp                       | 2026-12-15T15:00 | họp
            tối nay 8h đi đá bóng                  | 2026-12-15T20:00 | đi đá bóng
            8h tối nay đi đá bóng                  | 2026-12-15T20:00 | đi đá bóng
            hôm nay 15h họp lớp                    | 2026-12-15T15:00 | họp lớp
            bữa nay 16h30 đón em                   | 2026-12-15T16:30 | đón em
            ngày kia 9h khám răng                  | 2026-12-17T09:00 | khám răng
            mốt 9h đi khám                         | 2026-12-17T09:00 | đi khám
            # ---- chỉ có giờ
            8h đi học                              | 2026-12-16T08:00 | đi học
            11h họp                                | 2026-12-15T11:00 | họp
            3h họp                                 | 2026-12-15T15:00 | họp
            6h dậy                                 | 2026-12-16T06:00 | dậy
            23h59 nộp bài                          | 2026-12-15T23:59 | nộp bài
            gọi cho Nam lúc 16h                    | 2026-12-15T16:00 | gọi cho Nam
            16h gọi cho Nam                        | 2026-12-15T16:00 | gọi cho Nam
            8h tối gọi điện                        | 2026-12-15T20:00 | gọi điện
            chiều 2h họp                           | 2026-12-15T14:00 | họp
            tối 7h30 xem phim                      | 2026-12-15T19:30 | xem phim
            trưa 1h ngủ trưa                       | 2026-12-15T13:00 | ngủ trưa
            # ---- thứ trong tuần
            thứ 6 14h thi                          | 2026-12-18T14:00 | thi
            t6 14h thi                             | 2026-12-18T14:00 | thi
            thứ sáu 14h thi                        | 2026-12-18T14:00 | thi
            thứ hai 7h chào cờ                     | 2026-12-21T07:00 | chào cờ
            thứ năm 13h30 học bơi                  | 2026-12-17T13:30 | học bơi
            thứ 6 tuần sau 14h30 thi               | 2026-12-25T14:30 | thi
            thứ 6 tuần tới 14h30 thi               | 2026-12-25T14:30 | thi
            thứ 7 tuần sau nữa 10h đá bóng         | 2027-01-02T10:00 | đá bóng
            chủ nhật 9h đi chùa                    | 2026-12-20T09:00 | đi chùa
            cn 9h đi chùa                          | 2026-12-20T09:00 | đi chùa
            thứ 3 9h họp                           | 2026-12-22T09:00 | họp
            thứ 3 15h họp                          | 2026-12-15T15:00 | họp
            7h tối thứ 6 xem phim                  | 2026-12-18T19:00 | xem phim
            chiều thứ 6 3h họp nhóm                | 2026-12-18T15:00 | họp nhóm
            cuối tuần dọn phòng                    | 2026-12-19T08:00 | dọn phòng
            cuối tuần sau về quê                   | 2026-12-26T08:00 | về quê
            tuần sau 9h họp                        | 2026-12-22T09:00 | họp
            # ---- ngày cụ thể
            20/12 8h thi                           | 2026-12-20T08:00 | thi
            ngày 20/12 lúc 8h thi                  | 2026-12-20T08:00 | thi
            20-12 8h thi                           | 2026-12-20T08:00 | thi
            ngày 20 tháng 12 lúc 8h thi cuối kỳ    | 2026-12-20T08:00 | thi cuối kỳ
            25 tháng 12 đi chơi noel               | 2026-12-25T08:00 | đi chơi noel
            10/12 8h đóng tiền                     | 2027-12-10T08:00 | đóng tiền
            20/12/2027 8h bảo vệ đồ án             | 2027-12-20T08:00 | bảo vệ đồ án
            5/1/27 9h nhập học                     | 2027-01-05T09:00 | nhập học
            ngày 20 8h họp                         | 2026-12-20T08:00 | họp
            ngày 31 trả sách                       | 2026-12-31T08:00 | trả sách
            ngày 10 đóng tiền điện                 | 2027-01-10T08:00 | đóng tiền điện
            # ---- khoảng thời gian
            30 phút nữa gọi mẹ                     | 2026-12-15T10:30 | gọi mẹ
            sau 30 phút gọi mẹ                     | 2026-12-15T10:30 | gọi mẹ
            45 phút nữa                            | 2026-12-15T10:45 | ''
            2 tiếng nữa nấu cơm                    | 2026-12-15T12:00 | nấu cơm
            2h nữa nấu cơm                         | 2026-12-15T12:00 | nấu cơm
            2 giờ nữa nấu cơm                      | 2026-12-15T12:00 | nấu cơm
            1 tiếng rưỡi nữa ra sân bay            | 2026-12-15T11:30 | ra sân bay
            nửa tiếng nữa uống thuốc               | 2026-12-15T10:30 | uống thuốc
            sau 2 tiếng tắt bếp                    | 2026-12-15T12:00 | tắt bếp
            3 ngày nữa 9h nộp báo cáo              | 2026-12-18T09:00 | nộp báo cáo
            sau 2 ngày trả tiền                    | 2026-12-17T08:00 | trả tiền
            sau 1 tuần tái khám                    | 2026-12-22T08:00 | tái khám
            # ---- giờ phút đặc biệt
            8h kém 15 đi học                       | 2026-12-16T07:45 | đi học
            8 giờ kém 10 phút vào lớp              | 2026-12-16T07:50 | vào lớp
            8 giờ rưỡi tối học bài                 | 2026-12-15T20:30 | học bài
            8:30 mai họp                           | 2026-12-16T08:30 | họp
            mai 8 giờ 30 phút họp                  | 2026-12-16T08:30 | họp
            mai 8g30 họp                           | 2026-12-16T08:30 | họp
            mai lúc 14:30 gặp thầy                 | 2026-12-16T14:30 | gặp thầy
            lúc 9h mai họp nhóm                    | 2026-12-16T09:00 | họp nhóm
            mai lúc 9 họp nhóm                     | 2026-12-16T09:00 | họp nhóm
            nộp bài 23:59 hôm nay                  | 2026-12-15T23:59 | nộp bài
            # ---- buổi
            mai nộp bài                            | 2026-12-16T08:00 | nộp bài
            sáng mai đi chợ                        | 2026-12-16T08:00 | đi chợ
            trưa mai ăn cơm với Nam                | 2026-12-16T12:00 | ăn cơm với Nam
            tối mai 9h xem phim                    | 2026-12-16T21:00 | xem phim
            chiều mai 3 giờ đá bóng                | 2026-12-16T15:00 | đá bóng
            5h chiều mai đá bóng                   | 2026-12-16T17:00 | đá bóng
            5h sáng mai chạy bộ                    | 2026-12-16T05:00 | chạy bộ
            mai 8h tối họp                         | 2026-12-16T20:00 | họp
            12h đêm nay tắt máy                    | 2026-12-16T00:00 | tắt máy
            11h đêm nay đi ngủ                     | 2026-12-15T23:00 | đi ngủ
            đêm nay 11h đi ngủ                     | 2026-12-15T23:00 | đi ngủ
            # ---- từ thừa ở đầu câu
            nhắc tôi mai 8h nộp bài                | 2026-12-16T08:00 | nộp bài
            nhắc mình 9h tối gọi mẹ                | 2026-12-15T21:00 | gọi mẹ
            nhớ mai 7h mang áo mưa                 | 2026-12-16T07:00 | mang áo mưa
            Mai 8h nộp bài nhé                     | 2026-12-16T08:00 | nộp bài
            mai 8h, nộp bài!                       | 2026-12-16T08:00 | nộp bài
            # ---- gõ không dấu / chữ hoa
            mai 8h nop bai                         | 2026-12-16T08:00 | nop bai
            toi nay 8h da bong                     | 2026-12-15T20:00 | da bong
            nhac toi mai 8h nop bai                | 2026-12-16T08:00 | nop bai
            thu 6 14h thi                          | 2026-12-18T14:00 | thi
            ngay mai 9h hop                        | 2026-12-16T09:00 | hop
            MAI 8H NỘP BÀI                         | 2026-12-16T08:00 | NỘP BÀI
            """)
    void parsesOneTimeReminders(String input, String expected, String content) {
        ParseResult r = parser.parse(input, NOW);
        assertThat(r.error()).as("lỗi của: " + input).isNull();
        assertThat(r.eventAt()).as("thời gian của: " + input).isEqualTo(LocalDateTime.parse(expected));
        assertThat(r.recurrence()).as("không lặp: " + input).isNull();
        assertThat(r.content()).as("nội dung của: " + input).isEqualTo(content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource(delimiter = '|', textBlock = """
            hôm nay 8h họp                 | PAST
            thứ 2 tuần này 9h họp          | PAST
            15/12 8h họp                   | PAST
            20/12/2025 8h họp              | PAST
            nộp bài                        | NO_TIME
            xin chào                       | NO_TIME
            thử 2 lần nữa                  | NO_TIME
            ''                             | NO_TIME
            """)
    void reportsErrors(String input, ParseResult.Error expected) {
        assertThat(parser.parse(input, NOW).error()).isEqualTo(expected);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource(delimiter = ';', textBlock = """
            mỗi ngày 7h uống thuốc                ; DAILY|07:00           ; 2026-12-16T07:00 ; uống thuốc
            mỗi sáng 7h tập thể dục               ; DAILY|07:00           ; 2026-12-16T07:00 ; tập thể dục
            hằng ngày 22h đọc sách                ; DAILY|22:00           ; 2026-12-15T22:00 ; đọc sách
            hàng ngày 22h đọc sách                ; DAILY|22:00           ; 2026-12-15T22:00 ; đọc sách
            moi ngay 7h uong thuoc                ; DAILY|07:00           ; 2026-12-16T07:00 ; uong thuoc
            mỗi tối uống sữa                      ; DAILY|20:00           ; 2026-12-15T20:00 ; uống sữa
            mỗi tối 21h học bài                   ; DAILY|21:00           ; 2026-12-15T21:00 ; học bài
            thứ 2 hàng tuần 9h họp                ; WEEKLY|MO|09:00       ; 2026-12-21T09:00 ; họp
            mỗi thứ 2, 4, 6 lúc 18h học tiếng Anh ; WEEKLY|MO,WE,FR|18:00 ; 2026-12-16T18:00 ; học tiếng Anh
            t2 t4 t6 hàng tuần 18h học tiếng Anh  ; WEEKLY|MO,WE,FR|18:00 ; 2026-12-16T18:00 ; học tiếng Anh
            thứ 2-4-6 18h học                     ; WEEKLY|MO,WE,FR|18:00 ; 2026-12-16T18:00 ; học
            thứ 2 và thứ 5 hàng tuần 20h đá bóng  ; WEEKLY|MO,TH|20:00    ; 2026-12-17T20:00 ; đá bóng
            mỗi thứ 7 9h dọn nhà                  ; WEEKLY|SA|09:00       ; 2026-12-19T09:00 ; dọn nhà
            hàng tuần 9h họp                      ; WEEKLY|TU|09:00       ; 2026-12-22T09:00 ; họp
            ngày 5 hàng tháng đóng tiền nhà       ; MONTHLY|5|08:00       ; 2027-01-05T08:00 ; đóng tiền nhà
            hàng tháng ngày 20 9h trả nợ          ; MONTHLY|20|09:00      ; 2026-12-20T09:00 ; trả nợ
            ngày 31 hằng tháng chốt sổ            ; MONTHLY|31|08:00      ; 2026-12-31T08:00 ; chốt sổ
            """)
    void parsesRecurring(String input, String rule, String first, String content) {
        ParseResult r = parser.parse(input, NOW);
        assertThat(r.error()).as("lỗi của: " + input).isNull();
        assertThat(r.recurrence()).as("lặp của: " + input).isNotNull();
        assertThat(r.recurrence().encode()).isEqualTo(rule);
        assertThat(r.eventAt()).isEqualTo(LocalDateTime.parse(first));
        assertThat(r.content()).isEqualTo(content);
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @CsvSource(delimiter = '|', textBlock = """
            thi 20/12 8h nhắc trước 1 ngày          | 2026-12-20T08:00 | PT24H | thi
            họp mai 9h, nhắc trước 30 phút          | 2026-12-16T09:00 | PT30M | họp
            mai 14h phỏng vấn nhắc trước 2 tiếng    | 2026-12-16T14:00 | PT2H  | phỏng vấn
            bay 25/12 6h trước 3 tiếng              | 2026-12-25T06:00 | PT3H  | bay
            """)
    void parsesRemindBefore(String input, String event, String before, String content) {
        ParseResult r = parser.parse(input, NOW);
        assertThat(r.error()).isNull();
        assertThat(r.eventAt()).isEqualTo(LocalDateTime.parse(event));
        assertThat(r.remindBefore()).isEqualTo(Duration.parse(before));
        assertThat(r.content()).isEqualTo(content);
    }

    @Test
    void beforeWithHourIsDeadlineNotRemindBefore() {
        ParseResult r = parser.parse("nộp bài trước 8h mai", NOW);
        assertThat(r.remindBefore()).isNull();
        assertThat(r.eventAt()).isEqualTo(LocalDateTime.parse("2026-12-16T08:00"));
    }

    @Test
    void flagsDefaultedTime() {
        assertThat(parser.parse("mai nộp bài", NOW).timeDefaulted()).isTrue();
        assertThat(parser.parse("sáng mai đi chợ", NOW).timeDefaulted()).isTrue();
        assertThat(parser.parse("mai 8h nộp bài", NOW).timeDefaulted()).isFalse();
    }

    @Test
    void handlesDecomposedUnicode() {
        String nfd = Normalizer.normalize("mai 8h nộp bài", Normalizer.Form.NFD);
        ParseResult r = parser.parse(nfd, NOW);
        assertThat(r.eventAt()).isEqualTo(LocalDateTime.parse("2026-12-16T08:00"));
        assertThat(r.content()).isEqualTo("nộp bài");
    }

    @Test
    void ignoresSecondsInNow() {
        ParseResult r = parser.parse("30 phút nữa", NOW.plusSeconds(42));
        assertThat(r.eventAt()).isEqualTo(LocalDateTime.parse("2026-12-15T10:30"));
    }

    @Test
    void sundayWeekendMeansToday() {
        LocalDateTime sunday = LocalDateTime.of(2026, 12, 20, 7, 0);
        assertThat(parser.parse("cuối tuần dọn phòng", sunday).eventAt())
                .isEqualTo(LocalDateTime.parse("2026-12-20T08:00"));
    }
}
