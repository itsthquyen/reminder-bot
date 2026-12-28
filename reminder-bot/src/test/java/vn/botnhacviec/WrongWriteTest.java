package vn.botnhacviec;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import vn.botnhacviec.channel.OutgoingMessage;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Những câu từng làm bot ghi sai dữ liệu, và những câu gần giống mà vẫn phải ghi như thường. */
class WrongWriteTest extends PhraseCheck {

    /** Tên người nằm trên nút bấm. */
    @Override
    String heard(OutgoingMessage message) {
        return message.text() + message.buttons().stream().flatMap(List::stream).map(b -> " " + b.label()).collect(Collectors.joining());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            // Nhớ khoản nợ sau khi xem sổ hoặc nói một câu khác
            "Hùng nợ mình 70k >> công nợ >> chỉnh lại thành 90k nhé | D +70000 hung | ?hung.*90[.]000",
            "Hùng nợ mình 70k >> công nợ >> mình thu đủ rồi | D +70000 hung | ?hung",
            "mình nợ Lan 50k >> ck cho Lan rồi | D -50000 lan | ?lan.*50[.]000",
            "Hùng nợ mình 70k >> mình thu được rồi | D +70000 hung | ?hung",
            // Sổ có nhiều người thì hỏi là ai
            "Hùng nợ mình 70k >> Lan nợ mình 50k >> công nợ >> sửa thành 90k | D +70000 hung; D +50000 lan | ?cua ai thanh 90k.*hung.*lan|cua ai thanh 90k.*lan.*hung",
            // Lời đính chính không phải khoản mới
            "cà phê 50k >> bánh mì 15k >> cà phê có 25k cơ | S -50000 ~ca phe; S -15000 ~banh mi // S -25000 ~ca phe; S -15000 ~banh mi | ?25",
            "trà sữa 300k >> bánh mì 25k >> trà sữa chỉ 120k mà | S -300000 ~tra sua; S -25000 ~banh mi // S -120000 ~tra sua; S -25000 ~banh mi | ?120",
            // “Nhầm” không phải tên món đồ
            "cái kéo để ngăn kéo bàn >> nhầm, để ở trong cốp xe | N ~keo de o cop xe // N ~cop xe | ?cop xe",
            // Lời đưa đẩy không phải ghi chú, không phải việc cần nhắc
            "Yến nợ mình 45k >> nói ngắn gọn là thôi kệ | D +45000 yen | ?",
            "ghi: mã cửa là 2580 >> bạn lưu đúng chưa | N ~2580 | ?",
            "tới 16h chủ nhật hãy nhắc | - | ?nhac viec gi",
            // Đổi chỗ món đang nói tới, không phải món mới
            "cái kéo để nóc tủ lạnh >> cái kéo ở đâu >> mẹ mình cất vào balo đen rồi | N ~keo de o balo den // N ~balo den | ?balo den",
            "cái kéo để nóc tủ lạnh >> hộ chiếu để ở ngăn kéo bàn | N ~keo; N ~ho chieu | ?ho chieu",
            // “Cái đầu” chưa rõ là cái đặt trước hay cái tới trước
            "đặt lịch đón con 20h thứ 6 >> 19h ngày mai nhắc mình học đàn >> cái đầu dời sang 9h | R 12-18 20:00 ~don con; R 12-17 19:00 ~hoc dan | ?lich nao.*don con.*hoc dan",
            "20h thứ 2 nhắc mình họp khách >> này bot đổi lại thành ấy 16h đi | R 12-21 16:00 ~hop khach // R 12-21 20:00 ~hop khach | ?16",
            "cà phê 90k >> bánh mì 50k >> điều chỉnh cà phê thành 70k | S -90000 ~ca phe; S -50000 ~banh mi | ?dang la 90.*70",
            // Lời dời lịch dài dòng không phải việc mới
            "nhắc tôi 19h 22/12 tưới cây >> thế này nhé, lùi giờ nhắc sang 15h | R 12-22 15:00 ~tuoi cay // R 12-22 19:00 ~tuoi cay | ?15",
            "chào >> giờ để ở hộp thiếc | - | ?mon nao",
            "trà sữa 80k >> hôm trước mua có 70k | S -80000 ~tra sua | ?",
            "ghi chú số tủ là B12 >> lưu đúng chưa, đọc lại coi | N ~so tu la b12 | ?",
            "ghi: số tủ là B12 >> note lại được chưa | N ~so tu la b12 | ?",
            // Chi tiết đúng nằm sau vế phủ định
            "cái kéo để két sắt >> không phải két sắt, để ở balo đen | N ~keo de o balo den // N ~balo den | ?balo den",
            // Khoản nợ nói trước, sau khi đã ghi chuyện khác
            "Nam nợ mình 200k >> cà phê 30k >> khoản nợ lúc nãy là 250k | D +200000 nam; S -30000 ~ca phe | ?nam.*250[.]000",
            "cho Nam vay năm trăm nghìn >> trả hai trăm rồi | D +300000 nam | ?300[.]000",
            // Giá người khác mua không phải khoản của mình
            "trà sữa 80k >> bạn mình mua có 40k thôi | S -80000 ~tra sua | ?",
            // “Sang thứ 2” không phải “sáng thứ 2”, “chuyển nhà” không phải “chuyển nha”
            "đặt lịch học đàn 15h 23/12 >> dịch qua sang thứ 2 | R 12-21 15:00 ~hoc dan | ?15:00",
            "nhắc mình 9h mai họp >> đổi tên thành chuyển nhà | R 12-17 09:00 ~chuyen nha | ?chuyen nha",
            // Kể chuyện không phải dời lịch
            "nhắc mình 8h mai họp nhóm >> sếp hay đến trễ 30 phút | R 12-17 08:00 ~hop nhom | ?",
            // Khen xong vẫn nhớ đang nói về lịch nào
            "nhắc mình 9h mai họp >> hay quá >> dời sang 10h | R 12-17 10:00 ~hop | ?10:00",
            // Vẫn phải ghi như thường
            "lưu chùa Bái Đính mở cửa 7h | N ~chua bai dinh | ?",
            "nhắc mình 9h mai họp >> 15h mai nhắc mình đổi lịch khám | R 12-17 09:00 ~hop; R 12-17 15:00 ~doi lich kham | ?",
            "màu vợ thích là xanh | N ~mau vo thich la xanh | ?",
            "chìa khóa để ở tủ giày | N ~chia khoa | ?",
            "14h chủ nhật nhắc mình lại nhà ngoại | R 12-20 14:00 ~nha ngoai | ?",
            "cà phê 50k >> bánh mì 15k | S -50000 ~ca phe; S -15000 ~banh mi | ?",
            "cà phê 50k >> sửa xe 200k | S -50000 ~ca phe; S -200000 ~sua xe | ?",
            "cà phê 50k >> mua bình ga 400k | S -50000 ~ca phe; S -400000 ~binh ga | ?",
            "nhắc tôi thứ 6 14h thi | R 12-18 14:00 ~thi | ?",
            "đồ để ở tủ giày | N ~do | ?",
            "giỏ để ở kệ bếp | N ~gio | ?",
            "cà phê 50k >> sửa thành 45k | S -50000 ~ca phe // S -45000 ~ca phe | ?45",
            "nhắc mình 15h thay nhớt | R 12-16 15:00 ~thay nhot | ?"})
    void writesOnlyWhatWasMeant(String talk, String state, String reply) {
        var actual = new String[2];
        var result = check(new Phrase(false, "", talk.strip(), state.strip(), reply.strip()), actual);
        assertThat(result).as("%s%n→ %s%n→ %s", talk, actual[0], actual[1]).isEqualTo(Result.RIGHT);
    }
}
