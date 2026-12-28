package vn.botnhacviec.conversation;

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
            // “Đừng nhắc … nữa” là bỏ lịch, kể cả khi than “hay quên”: từng bật nhắc dai
            "nhắc mình 19h mai học tiếng Anh >> dạo này hay quên lắm, đừng nhắc vụ đó nữa | R 12-17 19:00 ~hoc tieng anh | ?xac nhan|muon (?:xoa|huy|bo)",
            "nhắc mình 8h mai sửa xe >> không cần nhắc việc đó đâu | R 12-17 08:00 ~sua xe | ?xac nhan|muon (?:xoa|huy|bo)",
            "nhắc mình 8h mai sửa xe >> đừng phải nhắc cái này nữa nhé | R 12-17 08:00 ~sua xe | ?xac nhan|muon (?:xoa|huy|bo)",
            "nhắc mình 8h mai sửa xe >> mình hay quên lắm, nhắc dai nhé | R 12-17 08:00 ~sua xe | ?nhac toi khi xong",
            // Số thực nhận của khoản thu vừa ghi, không phải khoản chi mới
            "thưởng 5 triệu >> trừ thuế còn 4tr | S +5000000 // S +4000000 | ?4[.]000[.]000|4tr",
            "lương 5 triệu >> công ty trả 3tr cơ | S +5000000 // S +3000000 | ?3[.]000[.]000|3tr",
            "rửa xe 100k >> cùng số tiền nhưng là cơm tấm | S -100000 ~com tam | ?com tam",
            "nhắc mình 15h mai gặp kế toán >> nhầm ngày hết rồi, xóa lịch đó để đặt lại | R 12-17 15:00 ~gap ke toan | ?xac nhan|muon (?:xoa|huy|bo)",
            "nhắc mình 11h thứ 6 học đàn >> nói thiệt để tui rút lịch mới đặt | R 12-18 11:00 ~hoc dan | ?xac nhan|muon (?:xoa|huy|bo)",
            // “Mãi” không phải “mai”
            "nhắc mình 9h thứ 7 khám răng >> cứ nhắc mãi nhé, mình sợ quên lắm | R 12-19 09:00 ~kham rang | ?nhac toi khi xong",
            "nhắc mình 9h thứ 7 khám răng >> cùng giờ nhưng là gặp cô giáo | R 12-19 09:00 ~gap co giao | ?gap co giao",
            "nhắc mình 14h30 thứ 7 học đàn >> chừ 21h hãy nhắc tui | R 12-19 21:00 ~hoc dan // R 12-19 14:30 ~hoc dan | ?21|nhac viec gi",
            // Đã nói thứ mấy thì “cúng rằm” là tên việc; không nói ngày thì vẫn là ngày rằm
            "nhắc mình 19h thứ 2 cúng rằm | R 12-21 19:00 ~cung ram | ?cung ram",
            "nhắc mình 19h cúng rằm | R 12-23 19:00 ~cung | ?ram",
            // Khoản nói trước, sửa sau khi đã sang chuyện khác
            "ăn tối 550k >> nhắc mình 19h 25/12 họp nhóm >> khoản ăn tối khi nãy đổi thành 85k | R 12-25 19:00 ~hop nhom; S -550000 ~an toi // R 12-25 19:00 ~hop nhom; S -85000 ~an toi | ?85",
            "bánh mì 40k >> tính cả phí là 60k | S -40000 ~banh mi // S -60000 ~banh mi | ?60",
            "trà sữa 80k >> chị mình ăn online có 40 nghìn à | S -80000 ~tra sua | ?",
            "trà sữa 80k >> chị mình mua rau 40k | S -80000 ~tra sua; S -40000 ~rau | ?40[.]000",
            // Đính chính số tiền vừa nói: hỏi rồi sửa, không ghi khoản mới hay ghi chú
            "xem phim 15k >> nhớ là 75k cơ | S -15000 ~xem phim // S -75000 ~xem phim | ?75",
            "đổ xăng 35k >> sửa giá lại 65k | S -35000 ~xang // S -65000 ~xang | ?65",
            "Thúy mượn mình 25k >> coi lại tin nhắn thì 70k | D +25000 thuy // D +70000 thuy | ?70[.]000|70k",
            "cho Nam vay 40k >> bot ơi, nhớ là 1tr2 thì phải | D +40000 nam // D +1200000 nam | ?1[.]200[.]000|1tr2",
            "rửa xe 400k >> đội lên 300k nữa | S -400000 ~rua xe // S -700000 ~rua xe | ?700[.]000|300k",
            "lương 8tr >> đóng bảo hiểm còn 6tr | S +8000000 // S +6000000 | ?6[.]000[.]000|6tr",
            "trà sữa 80k >> vẫn giá nhưng là nước ép | S -80000 ~nuoc ep | ?nuoc ep",
            // Có tên món thì vẫn là khoản mới
            "xem phim 15k >> ăn phở 75k | S -15000 ~xem phim; S -75000 ~pho | ?75[.]000",
            "Lan nợ mình 50k >> đổ xăng 40k | D +50000 lan; S -40000 ~xang | ?40[.]000",
            "đổ xăng 35k >> đóng bảo hiểm 600k | S -35000 ~xang; S -600000 ~bao hiem | ?600[.]000",
            "đặt lịch tưới cây 21h ngày mai >> nhắc mình 2h chiều 19/12 tập gym >> lịch mới đặt lùi sang 9h sáng | R 12-17 21:00 ~tuoi cay; R 12-19 09:00 ~tap gym | ?0?9:00",
            "đặt lịch tưới cây 21h ngày mai >> nhắc mình 2h chiều 19/12 tập gym >> cái 21h dời sang 10h sáng | R 12-17 10:00 ~tuoi cay; R 12-19 14:00 ~tap gym | ?10:00",
            // “Hay quên lắm” chỉ là than thở, ý chính nằm ở vế sau
            "nhắc mình 9h mai dọn kho >> dạo này hay quên lắm, dời sang 14h | R 12-17 14:00 ~don kho // R 12-17 09:00 ~don kho | ?14",
            "nhắc mình 9h mai dọn kho >> thôi nhắc lúc 20h nhé, rồi tính tiếp | R 12-17 20:00 ~don kho | ?20:00",
            "nhắc mình 9h mai dọn kho >> tới 23/12 hãy nhắc | R 12-23 09:00 ~don kho | ?23/12",
            "nhắc mình 9h mai dọn kho >> nhắc trước 45 phút cho chắc | R 12-17 09:00 ~don kho ^45 | ?45 phut",
            "nhắc mình 9h mai dọn kho >> còn 45 phút nữa tới giờ thì nhắc | R 12-17 09:00 ~don kho ^45 | ?45 phut",
            "nhắc mình 9h mai dọn kho >> thêm cái này nữa, vụ này bỏ giúp | R 12-17 09:00 ~don kho | ?xac nhan|muon (?:xoa|huy|bo)",
            "nhắc mình 9h mai dọn kho >> nhắc lúc 20h gọi cho mẹ | R 12-17 09:00 ~don kho; R 12-16 20:00 ~goi cho me | ?20:00",
            "remote tivi để nóc tủ lạnh >> không để nóc tủ lạnh nữa, ở két sắt rồi | N ~ket sat | ?ket sat",
            "ăn trưa 80k >> không trả gì, xóa giúp | S -80000 ~an trua | ?xoa",
            "ăn trưa 80k >> nhầm ngày, là hôm qua | S -80000 12-15 ~an trua // S -80000 ~an trua | ?15/12",
            "lương về 12tr >> thưởng thêm 1tr5 >> à lương thực nhận 11tr8 | S +12000000 ~luong; S +1500000 ~thuong // S +11800000 ~luong; S +1500000 ~thuong | ?11[.]800[.]000",
            "nhắc mình 14h 24/12 gặp kế toán >> ngày mai hãy nhắc, tầm 16h | R 12-17 16:00 ~gap ke toan | ?16:00",
            "ăn vặt 60k >> nhắc mình 7h sáng 25/12 phỏng vấn >> quay lại vụ ăn vặt, 110k mới đúng | R 12-25 07:00 ~phong van; S -60000 ~an vat // R 12-25 07:00 ~phong van; S -110000 ~an vat | ?110",
            // Món khác, việc khác thì ghi mới, không sửa cái cũ
            "cái kéo để nóc tủ lạnh >> bằng lái để ở ngăn kéo bàn | N ~cai keo de o noc tu lanh; N ~bang lai | ?bang lai",
            "cái kéo để nóc tủ lạnh >> sổ đỏ cất trong két sắt | N ~keo; N ~so do | ?so do",
            "nhắc mình 9h mai họp >> 15h mai nhắc mình dời lịch khám răng | R 12-17 09:00 ~hop; R 12-17 15:00 ~kham rang | ?kham rang",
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
