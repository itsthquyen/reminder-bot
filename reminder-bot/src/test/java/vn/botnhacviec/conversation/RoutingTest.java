package vn.botnhacviec.conversation;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import vn.botnhacviec.conversation.utils.ChatInputParser;
import vn.botnhacviec.conversation.utils.ChatIntent;

import static org.assertj.core.api.Assertions.assertThat;

/** Phân loại tin nhắn: lưu ghi chú / câu hỏi / tạo nhắc. */
class RoutingTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            mk PW là DemoOnly!123            | SAVE
            mat khau PW la DemoOnly          | SAVE
            Pass wifi phòng A: DemoOnly!     | SAVE
            sđt của Mai 0900000000           | SAVE
            sđt Mai                          | ASK
            màu yêu thích của Lan là xanh    | SAVE
            stk VCB = 123456789              | SAVE
            sn mẹ 20/3                       | SAVE
            BSX của t là 00A-00000           | SAVE
            địa chỉ nhà An là 12 đường A     | SAVE
            dc nha An 12 duong A             | SAVE
            mình để ví trong ngăn kéo        | SAVE
            xe mình để tầng B2               | SAVE
            chìa khóa ở trên bàn             | SAVE
            email Lan là test@example.org    | SAVE
            mk PW la j                       | ASK
            mật khẩu PW là gì?               | ASK
            mật khẩu wifi nhà Nam là gì nhỉ? | ASK
            số tk của Lan bn                 | ASK
            tìm lại địa chỉ nhà Mai          | ASK
            cho mình xem ảnh tháng 3         | ASK
            hnay có lịch gì k                | ASK
            mai có việc gì                   | ASK
            mai có họp không                 | ASK
            mai họp lúc mấy h                | ASK
            nhắc t 30p nx nộp bt             | REMIND
            đặt lịch mai 9h gọi mẹ           | REMIND
            xem phim mai 20h                 | TRY_TIME
            mai 9h đổi mật khẩu              | TRY_TIME
            mk mai 8h đi học                 | TRY_TIME
            đừng lưu số này                  | IGNORE
            ko nhac mai 8h                   | IGNORE
            xem ghi chú                      | NOTES
            lịch của mình                    | SCHEDULE
            """)
    void naturalIntent(String text, ChatIntent expected) {
        assertThat(ChatIntent.detect(text)).isEqualTo(expected);
    }


    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            ghi: mật khẩu wifi là 123        | mật khẩu wifi là 123
            Ghi nhớ:  biển số 29A            | biển số 29A
            lưu: số tài khoản điện           | số tài khoản điện
            luu:abc                          | abc
            note: hello                      | hello
            lưu giúp mình mã cửa A123        | mã cửa A123
            ghi nhớ số phòng 102             | số phòng 102
            ghi chú lịch thi 20/12           | lịch thi 20/12
            luu lai ten wifi LaN             | ten wifi LaN
            """)
    void notePrefix(String input, String content) {
        assertThat(ChatInputParser.notePrefix(input)).hasValue(content);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            ghi chép bài mai 8h
            mai 8h ghi danh
            ghi lại sau
            """)
    void notNotePrefix(String input) {
        assertThat(ChatInputParser.notePrefix(input)).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            pass wifi nhà Nam là gì?                 | true
            mai mấy giờ họp                          | true
            tiền điện tháng 11 bao nhiêu             | true
            chìa khóa dự phòng để ở đâu              | true
            gửi lại ảnh cccd                         | true
            cho mình xem ảnh hóa đơn                 | true
            bao giờ hết hạn bảo hiểm                 | true
            mai 8h nộp bài                           | false
            mỗi tối 9h hỏi con làm bài chưa          | false
            nhắc tôi mai 8h hỏi giá bao nhiêu        | false
            nhớ mai hỏi bác sĩ ở đâu                 | false
            thứ 6 14h thi                            | false
            """)
    void questionDetection(String input, boolean question) {
        assertThat(ChatIntent.detect(input) == ChatIntent.ASK).as(input).isEqualTo(question);
    }
}
