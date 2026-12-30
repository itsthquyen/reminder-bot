package vn.botnhacviec.expense;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SpendingFlowTest extends FlowTestBase {
    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    String chat;

    @BeforeEach
    void setup() {
        chat = UUID.randomUUID().toString();
        clock.set(Instant.parse("2026-12-31T16:59:00Z"));
    }

    String say(String input) {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Lan", input));
        return tg.last(chat).text();
    }

    @Test
    void shoppingListWithProductNamesThatLookLikeCommandsOrNegations() {
        assertThat(say("""
                -867k đồ ăn Trang
                -90k xe lên hnoi center
                -27k đồ ăn
                -225k sữa tắm chip
                -80k bún riêu trứng
                -40k nc dừa
                -28k bvs
                -83k túi hút chân không"""))
                .contains("Xem trước", "sữa tắm chip", "túi hút chân không", "Tổng chi 1.440.000 đ");
    }

    @Test
    void listWithDateBeforeSpendingPrefix() {
        assertThat(say("""
                11/12 chi: 867k đồ ăn Trang
                10/12 chi: 90k xe grav
                10/12 chi: 27k đồ ăn
                10/12 chi: 225k sữa tắm
                9/12 chi: 80k bún riêu
                8/12 chi: 40k nc dừa
                10/12 chi: 28k bvs
                3/12 chi: 83k túi"""))
                .contains("Xem trước", "10/12/2026 · xe grav −90.000", "03/12/2026 · túi −83.000", "Tổng chi 1.440.000 đ");
        assertThat(say("10/12 chi: 90k đặt xe")).contains("Đã ghi", "90.000");
    }

    @Test
    void productNamesAreNotReadAsCommandsOrNegations() {
        assertThat(say("-83k túi hút chân không")).contains("Đã ghi", "83.000");
        assertThat(say("mua tai nghe không dây 200k")).contains("Đã ghi", "200.000");
        assertThat(say("mua lựu 30k; mua khăn tím 40k")).contains("Xem trước", "Tổng chi 70.000 đ");
        assertThat(say("không mua túi hút chân không 90k")).doesNotContain("Đã ghi");
    }

    @Test
    void debtWithMillionsAndThousands() {
        assertThat(say("Tôi đang nợ Séc 2tr060k")).contains("Séc 2.060.000 đ");
        assertThat(say("Tôi nợ Séc 2tr060k")).contains("Séc 2.060.000 đ");
        assertThat(say("Tôi đang nợ ai")).contains("Séc", "Tổng nợ 2.060.000 đ");
        assertThat(say("Tôi nợ Séc 2tr60k")).contains("Séc 2.060.000 đ");
        assertThat(say("Tôi nợ Séc 2 triệu 60 nghìn")).contains("Séc 2.060.000 đ");
        assertThat(say("Tôi nợ Séc 2tr060")).contains("Séc 2.060.000 đ");
        assertThat(say("Tôi nợ Séc 2tr6")).contains("2.600.000 đ","Chưa ghi");
        assertThat(say("đồng ý")).contains("2.600.000 đ");
        assertThat(say("Tôi nợ Séc 2tr1000k")).contains("Chưa thay đổi");
    }

    @Test
    void personalDebtBalancesAreSeparateFromSpending() {
        say("bắt đầu chuyến Đà Nẵng");
        assertThat(say("tôi đang nợ anh Nam 2tr")).contains("anh Nam 2.000.000 đ");
        assertThat(say("nợ chị Hà 500k")).contains("chị Hà 500.000 đ");
        assertThat(say("tôi đang nợ ai bao nhiêu tiền?")).contains("anh Nam", "chị Hà", "Tổng nợ 2.500.000 đ");
        assertThat(say("tôi còn nợ anh Nam 1tr5")).contains("1.500.000 đ");
        assertThat(say("đồng ý")).contains("1.500.000 đ");
        assertThat(say("tôi nợ anh Nam bao nhiêu?")).contains("1.500.000 đ").doesNotContain("chị Hà");
        assertThat(say("tôi nợ anh Nam 3tr?")).contains("Chưa thay đổi");
        assertThat(say("nợ anh Nam 1tr và Hà 2tr")).contains("Chưa thay đổi");
        assertThat(say("tôi nợ ai?")).contains("Tổng nợ 2.000.000 đ");
        assertThat(say("tổng chi hôm nay")).doesNotContain("500.000", "2.000.000");
        assertThat(say("đã trả hết nợ anh Nam")).contains("trả hết nợ anh Nam");
        assertThat(say("đồng ý")).contains("Đã trả hết");
        assertThat(say("sổ nợ")).contains("Tổng nợ 500.000 đ").doesNotContain("Nam");
        chat = UUID.randomUUID().toString();
        assertThat(say("tôi nợ ai")).contains("chưa ghi khoản nợ");
    }

    @Test
    void inclusiveRangeFromChatIsReadOnly() {
        say("trưa 16/12 hết 20k nhé");
        say("ăn trưa 15/12 65k");
        say("ăn tối 15/12 50k");
        say("mua tương ớt 15/12 18k");
        say("taxi 14/12 10k");
        say("mẹ cho 17/12 100k");
        assertThat(say("từ 15/12/2026 đến 16/12/2026 tôi đã thu chi"))
                .contains("15/12/2026 – 16/12/2026", "Tổng thu 0 đ", "Tổng chi 153.000 đ", "4 khoản",
                        "15/12/2026 · Thu 0 đ · Chi 133.000 đ", "16/12/2026 · Thu 0 đ · Chi 20.000 đ");
        assertThat(say("tong chi tu ngay 15/12 den het ngay 16/12")).contains("Tổng chi 153.000 đ");
        assertThat(say("chi tiết thu chi 15/12 - 16/12")).contains("mua tương ớt").doesNotContain("taxi");
        assertThat(say("thu chi từ 16/12 tới 17/12")).contains("Tổng thu 100.000 đ", "Tổng chi 20.000 đ");
        assertThat(say("tổng chi 15/12-15/12")).contains("Tổng chi 133.000 đ");
        assertThat(say("thu chi từ 16/12 đến 15/12")).contains("Ngày bắt đầu");
        assertThat(say("thu chi từ 31/11 đến 16/12")).contains("không hợp lệ");
        assertThat(say("thu chi tháng này")).contains("6 khoản");
    }

    @Test
    void rangeAcrossYearsAndRelativeDays() {
        say("cafe 15k");
        clock.set(Instant.parse("2027-01-01T04:00:00Z"));
        say("mẹ cho 50k");
        assertThat(say("thu chi từ 31/12/2026 đến 01/01/2027")).contains("Tổng thu 50.000 đ", "Tổng chi 15.000 đ");
        assertThat(say("thu chi từ hôm qua đến hôm nay")).contains("31/12/2026 – 01/01/2027", "2 khoản");
    }

    @Test
    void multilineMealsPreviewAndAvoidPriorDuplicate() {
        clock.set(Instant.parse("2026-12-16T08:36:00Z"));
        say("trưa 16/12 hết 20k nhé");
        String preview = say("trưa 15/12 tôi ăn hết 65k\ntối 15/12 ăn hết  50k và mua tương ớt hết 18k\ntrưa 16/12 ăn hết 20k");
        assertThat(preview).contains("15/12/2026 · ăn trưa", "15/12/2026 · ăn tối",
                "15/12/2026 · mua tương ớt", "16/12/2026 · ăn trưa", "153.000 đ", "Có thể trùng");
        var choice = tg.last(chat).buttons().getFirst().getFirst();
        assertThat(choice.label()).contains("3 khoản mới");
        var press = IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", "cb", choice.data(), "1", preview);
        conversation.handle(press);
        assertThat(tg.acksTo(chat).getLast().append()).contains("3 khoản", "133.000 đ");
        conversation.handle(press);
        assertThat(tg.acksTo(chat).getLast().append()).contains("hết hạn");
        assertThat(say("tổng chi ngày 15/12")).contains("133.000 đ", "3 khoản");
        assertThat(say("hôm nay ăn bao nhiêu rồi")).contains("20.000 đ", "1 khoản");
        assertThat(say("tổng chi tháng này")).contains("153.000 đ", "4 khoản");
    }

    @Test
    void repeatedLoanRequiresConfirmationAndBalanceIsNotAnAdditionalLoan() {
        assertThat(say("vay của Tuấn 1tr")).contains("còn nợ Tuấn 1.000.000 đ");
        assertThat(say("vay của Tuấn 1tr")).contains("Xác nhận","2.000.000 đ","Chưa ghi");
        say("hủy");
        assertThat(say("tôi còn nợ Tuấn 650k")).contains("đổi số dư","650.000 đ");
        say("đồng ý");
        assertThat(say("công nợ")).contains("Tuấn · 650.000 đ","Phải thu 0 đ");
        assertThat(say("tháng này đã trả nợ bao nhiêu?")).contains("Đã trả nợ gốc 0 đ");
    }

    @Test
    void collectionQuestionsAndInterestKeepThePrincipalSafe() {
        assertThat(say("Minh mượn mình hai triệu")).contains("Minh còn nợ bạn 2.000.000 đ");
        assertThat(say("Minh vừa trả mình")).contains("vừa trả bạn bao nhiêu");
        assertThat(say("300k")).contains("nhận lại", "1.700.000 đ","Chưa ghi");
        say("đồng ý");
        assertThat(say("Minh trả thêm 200k")).contains("nhận lại","1.500.000 đ","Chưa ghi");
        say("đồng ý");
        assertThat(say("Minh mới trả mình 100k")).contains("1.400.000 đ");
        assertThat(say("Minh trả lãi mình 50k")).contains("Chưa ghi");
        assertThat(say("Minh còn nợ tôi?")).contains("1.400.000 đ");
        assertThat(say("tôi còn nợ ai?")).contains("chưa ghi khoản nợ");
    }

    @Test
    void borrowingAndLendingAreOppositeEvenForSamePerson() {
        assertThat(say("anh Nam cho tôi mượn 2tr")).contains("Bạn còn nợ anh Nam 2.000.000 đ");
        assertThat(say("mình vay 500k của anh Nam")).contains("2.500.000 đ");
        assertThat(say("anh Nam mượn của tôi 900k")).contains("anh Nam còn nợ bạn 900.000 đ");
        assertThat(say("mình cho anh Nam vay 200k")).contains("cho anh Nam vay thêm","1.100.000 đ","Chưa ghi");
        say("đồng ý");
        assertThat(say("anh Nam vừa trả trước cho mình 300k")).contains("còn nợ bạn 800.000 đ");
        assertThat(say("đã trả 750k cho anh Nam")).contains("còn nợ anh Nam 1.750.000 đ");
        assertThat(say("tôi còn thiếu anh Nam bn?")).contains("1.750.000 đ");
        assertThat(say("anh Nam còn thiếu mình bao nhiêu?")).contains("800.000 đ");
        assertThat(say("ai đang mượn tiền của tôi?")).contains("Tổng phải thu 800.000 đ");
        assertThat(say("tôi vay của ai?")).contains("Tổng nợ 1.750.000 đ");
        assertThat(say("báo cáo công nợ")).contains("Phải trả 1.750.000 đ","Phải thu 800.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 0 đ","Tổng chi 0 đ");
    }

    @Test
    void datedDebtReportsAccountForReversalsAndConfirmations() {
        say("15/11 tôi mượn Lan 1tr");
        assertThat(say("18/11 đã trả Lan 300k")).contains("700.000 đ","18/11/2026");
        assertThat(say("tháng 11 tôi đã trả nợ bao nhiêu?")).contains("Lan · 300.000 đ");
        say("tôi nợ Lan bao nhiêu?");
        say("hoàn tác");
        say("đồng ý");
        assertThat(say("tháng 11 đã trả nợ bao nhiêu?")).contains("Đã trả nợ gốc 0 đ");
        assertThat(say("hôm qua đã tất toán cho Lan")).contains("Xác nhận","30/12/2026");
        say("đồng ý");
        assertThat(say("đã trả nợ hôm qua bao nhiêu?")).contains("Lan · 1.000.000 đ");
        assertThat(say("tổng trả nợ hôm nay")).contains("Đã trả nợ gốc 0 đ");
        say("mình cho Huy mượn 1tr");
        assertThat(say("nhận lại 100k")).contains("nhận lại","900.000 đ","Chưa ghi");
        say("đồng ý");
        assertThat(say("đã thu hồi nợ tháng này bao nhiêu?")).contains("Huy · 100.000 đ");
        assertThat(say("Huy trả hết nợ cho mình")).contains("Xác nhận","900.000 đ");
        say("đồng ý");
        assertThat(say("ai còn nợ tôi?")).contains("chưa ghi khoản phải thu");
    }

    @Test
    void debtPromisesAndQuestionsDoNotMoveMoney() {
        say("tôi vay Nam 2tr");
        say("Nam vay tôi 1tr");
        for(String phrase:List.of("Nam hứa trả tôi 400k","Nam hẹn mai trả tôi 500k","Nam xin khất nợ 100k",
                "Nam muốn vay tôi 600k","Nam hỏi mượn tôi 200k","tôi sẽ trả Nam 300k","tôi chưa trả Nam 100k",
                "tôi đã trả Nam 300k chưa?","Nam đã trả tôi 100k?","cho tôi mượn 1tr được không?",
                "đã trả Nam 700k cả gốc và lãi","tôi vay hộ Nam 2tr","tôi cho Nam vay 3tr?")) {
            assertThat(say(phrase)).as(phrase).doesNotStartWith("Đã trả Nam").doesNotContain("Đã ghi khoản","Đã cập nhật");
            assertThat(say("công nợ")).as(phrase).contains("Phải trả 2.000.000 đ","Phải thu 1.000.000 đ");
        }
        assertThat(say("công nợ")).contains("Phải trả 2.000.000 đ","Phải thu 1.000.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 0 đ","Tổng chi 0 đ","Tổng tiền ra 0 đ");
    }

    @Test
    void dataPlansAndRepairBatch() {
        assertThat(say("nạp gói 4G 90k")).contains("Đã ghi khoản chi", "Điện thoại");
        assertThat(say("xem chi điện thoại tháng này")).contains("Tổng chi 90.000 đ");
        assertThat(say("sửa xe 250k và đổ xăng 70k")).contains("Bảo dưỡng xe","Xăng dầu","320.000 đ");
        say("hủy");
        assertThat(say("tổng chi hôm nay")).contains("Tổng chi 90.000 đ","1 khoản");
    }

    @Test
    void expenseGroupsKeepTheirMonthAndExcludeDriverIncome() {
        assertThat(say("15/11 đổ xăng 80k")).contains("Đi lại › Xăng dầu");
        assertThat(say("hôm qua đổ xăng chạy Grab 90k")).contains("Đã ghi khoản chi", "Xăng dầu");
        assertThat(say("gửi xe ở công ty 10k")).contains("Đi lại › Gửi xe");
        assertThat(say("sửa xe 250k")).contains("Đã ghi khoản chi", "Bảo dưỡng xe");
        assertThat(say("chạy Grab 450k")).contains("Đã ghi khoản thu");
        assertThat(say("tiền xăng tháng này")).contains("Tổng chi 90.000 đ","1 khoản").doesNotContain("450.000");
        assertThat(say("còn tiền gửi xe thì sao?")).contains("Tổng chi 10.000 đ","12/2026");
        assertThat(say("còn tháng trước?")).contains("Tổng chi 0 đ","11/2026");
        assertThat(say("còn xăng?")).contains("Tổng chi 80.000 đ","11/2026");
        assertThat(say("chi xăng tháng 11 12")).contains("Tổng chi 170.000 đ", "80.000 đ", "90.000 đ");
        assertThat(say("đi lại tháng này")).contains("Tổng chi 350.000 đ","Bảo dưỡng xe · 250.000 đ","Gửi xe · 10.000 đ","Xăng dầu · 90.000 đ");
    }

    @Test
    void householdAndPersonalCosts() {
        assertThat(say("đóng tiền điện 620k")).contains("Sinh hoạt › Tiền điện");
        assertThat(say("nạp thẻ điện thoại 50k")).contains("Sinh hoạt › Điện thoại");
        assertThat(say("mua bỉm cho con 240k")).contains("Gia đình › Bỉm sữa");
        assertThat(say("hôm qua đi chợ hết 160k")).contains("Thực phẩm › Đi chợ");
        assertThat(say("gia hạn Netflix 70k")).contains("Giải trí › Thuê bao số");
        assertThat(say("mừng cưới bạn 500k")).contains("Đám cưới");
        assertThat(say("mua cát mèo 90k")).contains("Thú cưng");
        assertThat(say("tiền điện tháng này bao nhiêu")).contains("Tổng chi 620.000 đ","1 khoản");
        assertThat(say("tổng chi theo danh mục tháng này")).contains("Tổng chi 1.730.000 đ","7 khoản",
                "Sinh hoạt · 670.000 đ","Điện thoại · 50.000 đ","Thú cưng · 90.000 đ","Bỉm sữa · 240.000 đ");
    }

    @Test
    void expenseBudgetAndNoPlansPosted() {
        assertThat(say("đặt ngân sách sức khỏe 1tr")).contains("Sức khỏe");
        say("đồng ý");
        assertThat(say("nhổ răng khôn 850k")).contains("Sức khỏe › Nha khoa", "Còn 150.000 đ");
        say("chưa mua thuốc 200k");
        say("mai đóng học phí 2tr");
        say("tập gym 500k/tháng");
        assertThat(say("tổng chi hôm nay")).contains("Tổng chi 850.000 đ","1 khoản");
    }

    @Test
    void projectBonusIsNotFood() {
        assertThat(say("Bonus dự án 1tr2")).contains("Đã ghi khoản thu", "Thưởng");
        assertThat(say("bonus dự án tháng này bao nhiêu?")).contains("Tổng thu 1.200.000 đ", "1 khoản");
        assertThat(say("hôm nay ăn bao nhiêu?")).contains("Tổng chi 0 đ");
    }

    @Test
    void confirmDriverNetOnceUnderOriginalSource() {
        assertThat(say("chạy Grab 600k trừ phí 90k thực nhận 510k")).contains("Grab thực nhận 510k");
        assertThat(say("đồng ý")).contains("Đã ghi khoản thu", "Grab", "510.000 đ");
        assertThat(say("thu Grab hôm nay")).contains("Tổng thu 510.000 đ", "1 khoản");
        assertThat(say("thu lương hôm nay")).contains("Tổng thu 0 đ");
    }

    @Test
    void driversAndSellersUseActualReceipts() {
        assertThat(say("qua chạy Grab 12 cuốc được 450k")).contains("Đã ghi khoản thu", "450.000 đ", "30/12/2026");
        assertThat(say("nay chạy Shopee Food 8 đơn bỏ túi 330k")).contains("Đã ghi khoản thu", "330.000 đ");
        assertThat(say("15/11 SPX đối soát 190k")).contains("Đã ghi khoản thu");
        assertThat(say("tăng ca 2 tiếng 120k")).contains("Đã ghi khoản thu", "Lương");
        assertThat(say("nhuận bút 3 bài 600k")).contains("Đã ghi khoản thu", "Freelance");
        assertThat(say("thu shoppe t11")).contains("Tổng thu 190.000 đ", "11/2026");
        assertThat(say("còn thg 12?")).contains("Tổng thu 330.000 đ", "12/2026");
        assertThat(say("từ đầu tháng tới giờ chạy Grab được nhiêu")).contains("Tổng thu 450.000 đ", "12/2026");
        assertThat(say("qua chạy Grab dc bao nhiu?")).contains("30/12/2026", "Tổng thu 450.000 đ");
        assertThat(say("thu shoppe tháng rồi")).contains("Tổng thu 190.000 đ");
        assertThat(say("tổng thu tháng này")).contains("Tổng thu 1.500.000 đ", "4 khoản");
    }

    @Test
    void unconfirmedAmountsStayOutOfBothLedgers() {
        for (String text : List.of("Grab thu hộ COD 900k", "ứng tiền hàng ShopeeFood 75k",
                "hoa hồng TikTok ước tính 250k", "thưởng Shopee đang chờ duyệt 80k",
                "lương gross 19tr", "gia sư 200k/buổi", "job ngoài khách hẹn trả 900k",
                "trung bình chạy Grab được 450k", "chạy Grab 500k được không?")) {
            assertThat(say(text)).as(text).doesNotContain("Đã ghi khoản", "Lưu cả");
        }
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 0 đ", "Tổng chi 0 đ", "0 khoản");
    }

    @Test
    void sideJobsAndHypotheticalIncome() {
        assertThat(say("gia sư 350k")).contains("Đã ghi khoản thu", "Freelance");
        assertThat(say("hoa hong 200k")).contains("Đã ghi khoản thu", "Hoa hồng");
        assertThat(say("giả sử nhận lương 5tr")).doesNotContain("Đã ghi khoản thu");
        assertThat(say("cho tôi xem tổng thu tháng này")).contains("Tổng thu 550.000 đ", "2 khoản");
        assertThat(say("thu Shopee tháng 11 và 12")).contains("Tổng thu 0 đ", "11/2026", "12/2026");
    }

    @Test
    void incomeBySourceAndMonth() {
        assertThat(say("15/11 chạy Shoppe 320k")).contains("Đã ghi khoản thu", "Shopee");
        assertThat(say("chạy ShopeeFood 450k")).contains("Đã ghi khoản thu", "Shopee");
        assertThat(say("hôm qua chạy Grab 280k")).contains("Đã ghi khoản thu", "Grab");
        assertThat(say("đi Grab 40k")).contains("Đã ghi khoản chi");
        assertThat(say("mua đồ Shopee 99k")).contains("Đã ghi khoản chi");
        assertThat(say("nhận lương 12tr")).contains("Đã ghi khoản thu", "Lương");
        assertThat(say("thưởng 1tr")).contains("Đã ghi khoản thu", "Thưởng");
        assertThat(say("thu shoppe tháng này")).contains("ShopeeFood", "Tổng thu 450.000 đ", "1 khoản").doesNotContain("Grab");
        assertThat(say("còn tháng 11?")).contains("Tổng thu 320.000 đ", "Shoppe");
        assertThat(say("tiền vào khi chạy shoppe tháng 11 12")).contains("Tổng thu 770.000 đ", "320.000 đ", "450.000 đ", "2 khoản");
        assertThat(say("còn Grab thì sao?")).contains("Tổng thu 280.000 đ", "1 khoản");
        assertThat(say("lương tháng này bao nhiêu")).contains("Tổng thu 12.000.000 đ", "1 khoản");
        assertThat(say("tổng thu tháng này")).contains("Tổng thu 13.730.000 đ", "Grab · 280.000 đ",
                "Shopee · 450.000 đ", "Lương · 12.000.000 đ", "Thưởng · 1.000.000 đ");
    }

    @Test
    void sharedMealPrice() {
        assertThat(say("Cơm và trà đá 50k")).contains("Cơm và trà đá", "50.000 đ");
        assertThat(say("tổng chi hôm nay")).contains("50.000 đ", "1 khoản");
    }

    @Test
    void separateMealPrices() {
        var preview = say("Cơm 40k và trà đá 10k");
        assertThat(preview).contains("Cơm −40.000 đ", "trà đá −10.000 đ");
        var confirm = tg.last(chat).buttons().getLast().getFirst();
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", "cb", confirm.data(), "1", preview));
        assertThat(say("tổng chi hôm nay")).contains("50.000 đ", "2 khoản");
    }

    @Test
    void multiLineAllOrNothing() {
        assertThat(say("ăn sáng 35k\năn trưa 31/02 40k")).contains("Chưa ghi khoản nào");
        var preview = say("ăn sáng 35k và taxi 60k");
        var buttons = tg.last(chat).buttons().getLast();
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", "cb", buttons.getLast().data(), "1", preview));
        assertThat(say("tổng chi hôm nay")).contains("0 khoản");
        preview = say("ăn sáng 35k và taxi 60k");
        var confirm = tg.last(chat).buttons().getLast().getFirst();
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "Lan", "cb", confirm.data(), "1", preview));
        assertThat(say("tổng chi hôm nay")).contains("95.000 đ", "2 khoản");
    }

    @Test
    void foodQueryIncludesOldShortLunchLabelWithoutCountingOtherExpenses() {
        clock.set(Instant.parse("2026-12-16T08:33:00Z"));
        assertThat(say("trưa 16/12 hết 20k nhé")).contains("Ăn uống", "20.000 đ", "16/12/2026");
        assertThat(say("hôm nay ăn bao nhiêu rồi")).contains("Ăn uống", "Tổng chi 20.000 đ", "1 khoản");
        say("taxi 65k");
        say("ăn sáng 30k");
        say("hôm qua ăn trưa 40k");
        say("mẹ cho 500k");
        assertThat(say("hôm nay ăn trưa hết bao nhiêu?")).contains("Tổng chi 20.000 đ", "1 khoản");
        assertThat(say("hom nay an bn roi")).contains("Tổng chi 50.000 đ", "2 khoản").doesNotContain("taxi");
        assertThat(say("còn hôm qua?")).contains("Ăn uống", "Tổng chi 40.000 đ");
        assertThat(say("hôm nay tiêu bao nhiêu?")).contains("Tổng chi 115.000 đ", "3 khoản");
    }

    @Test
    void datedLunchIsAnExpenseAndCanBeQueriedByMeal() {
        clock.set(Instant.parse("2026-12-16T08:15:00Z"));
        assertThat(say("ăn trưa ngày 16/12 50k")).contains("khoản chi", "16/12/2026", "50.000 đ", "ăn trưa");
        say("taxi ngày 16/12 80k");
        say("ăn tối ngày 15/12 30k");
        assertThat(say("ăn trưa ngày 16/12 hết bao nhiêu?")).contains("Tổng chi 50.000 đ", "1 khoản")
                .doesNotContain("taxi", "80.000 đ");
        assertThat(say("ngay 16/12 an trua bao nhieu")).contains("Tổng chi 50.000 đ");
        assertThat(say("tổng chi ngày 16/12")).contains("Tổng chi 130.000 đ", "2 khoản");
        assertThat(say("/list")).contains("chưa có việc nào");
        assertThat(say("nhắc tôi 18h ăn tối 60k")).contains("Đã đặt nhắc", "18:00");
        assertThat(say("tổng chi ngày 16/12")).contains("Tổng chi 130.000 đ", "2 khoản");
    }

    @Test
    void onlyExplicitRequestsCreatePersonalReminders() {
        say("mai 9h họp nhóm");
        say("30 phút nữa gọi mẹ");
        say("ngày 16/12 đi học");
        say("nghe nhạc 8h");
        say("sáng nay 8h đi học");
        say("đừng nhắc tôi 8h đi học");
        say("mai 8h mua sách 80k");
        assertThat(say("/list")).contains("chưa có việc nào");
        assertThat(say("nhac toi mai 8h nop bai")).contains("Đã đặt nhắc", "08:00");
        assertThat(say("đặt lịch mai 10h gặp An")).contains("Đã đặt nhắc", "10:00");
        assertThat(say("/list")).contains("10:00");
    }

    @Test
    void pastMealsAndQuantitiesAreNotSchedulesOrExtraAmounts() {
        assertThat(say("sáng nay 7h ăn 2 tô phở hết 80k")).contains("khoản chi", "80.000 đ", "2 tô phở");
        assertThat(say("ăn sáng 25k, cafe 15k")).contains("từng số tiền");
        assertThat(say("trưa nay mình ăn mì indo 20k nhé")).contains("khoản chi");
        assertThat(say("tổng chi hôm nay")).contains("100.000 đ", "2 khoản");
        assertThat(say("tháng này nhận được bao nhiêu?")).contains("Tổng thu 0 đ");
    }

    @Test
    void personalExpenseEvenAfterLunchAndIncomeAreSeparated() {
        assertThat(say("trưa nay mình ăn mì indo 20k nhé"))
                .contains("Đã ghi khoản chi", "ăn mì indo", "Ăn uống", "20.000 đ", "31/12/2026")
                .doesNotContain("đã qua");
        assertThat(say("Sáng uống cafe hết 35k")).contains("Đã ghi khoản chi", "35.000 đ");
        assertThat(say("Hôm qua đổ xăng 50k")).contains("30/12/2026", "Đi lại");
        assertThat(say("Vừa được mẹ cho 500k")).contains("Đã ghi khoản thu", "Quà tặng");
        assertThat(say("Lương về 12tr")).contains("Đã ghi khoản thu", "12.000.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 12.500.000 đ", "Tổng chi 55.000 đ",
                "Chênh lệch thu − chi 12.445.000 đ", "4 khoản");
        assertThat(say("còn hôm qua?")).contains("Tổng thu 0 đ", "Tổng chi 50.000 đ");
        assertThat(say("tháng này thu nhập bao nhiêu?")).contains("Tổng thu 12.500.000 đ").doesNotContain("Tổng chi");
        assertThat(say("hôm nay tiêu bao nhiêu?")).contains("55.000 đ").doesNotContain("12.000.000 đ");
        assertThat(say("còn bao nhiêu tiền?")).contains("12.395.000 đ", "số dư ban đầu");
    }

    @Test
    void plannedAndUncertainPurchasesAreNotPosted() {
        assertThat(say("Mai 8h nhắc mua đồ 100k")).contains("Đã đặt nhắc", "100k");
        assertThat(say("Nhắc mình mai 10h nhận lương 5tr")).contains("Đã đặt nhắc");
        assertThat(say("ghi: mua áo 90k")).contains("Đã lưu ghi chú");
        say("chưa mua áo 50k");
        say("mua bánh 30k chưa?");
        say("không nhận 80k");
        assertThat(say("50k")).contains("tiền vào hay tiền ra");
        assertThat(say("thu chi tháng này")).contains("0 khoản");
        assertThat(say("+50k")).contains("khoản thu");
        assertThat(say("-25k")).contains("khoản chi");
        assertThat(say("thu chi tháng này")).contains("2 khoản", "Chênh lệch thu − chi 25.000 đ");
    }

    @Test
    void tripReportDoesNotSumIncomeIntoExpenses() {
        say("bắt đầu chuyến Huế");
        say("vé xe 100k");
        say("bán được 200k");
        assertThat(say("tổng chi chuyến này")).contains("Tổng chi 100.000 đ", "1 khoản");
        assertThat(say("thu chi chuyến này")).contains("Tổng thu 200.000 đ", "Tổng chi 100.000 đ");
        assertThat(say("kết thúc chuyến")).contains("Tổng chi 100.000 đ");
    }

    @Test
    void tripAcrossMidnightAndMonth() {
        assertThat(say("Bắt đầu chuyến Đà Lạt")).contains("Đà Lạt");
        assertThat(say("ăn trưa 35k")).contains("35.000 đ", "Đà Lạt", "ăn trưa");
        assertThat(say("120.000đ taxi")).contains("120.000 đ");
        clock.set(Instant.parse("2026-12-31T17:02:00Z"));
        assertThat(say("1,2tr khách sạn")).contains("01/01/2027", "1.200.000 đ");
        say("50k");
        say("hôm qua cà phê 25 nghìn");
        assertThat(say("hôm nay tôi tiêu bao nhiêu tiền?")).contains("1.250.000 đ", "2 khoản");
        assertThat(say("tổng chi tháng trước")).contains("180.000 đ", "12/2026");
        assertThat(say("tổng chi tháng này")).contains("1.250.000 đ", "01/2027");
        assertThat(say("tổng hợp theo tháng")).contains("1.430.000 đ", "12/2026 · 180.000 đ", "01/2027 · 1.250.000 đ");
        assertThat(say("Tổng hợp theo ngày")).contains("31/12/2026 · 180.000 đ", "01/01/2027 · 1.250.000 đ");
        assertThat(say("kết thúc chuyến")).contains("1.430.000 đ", "5 khoản");
    }

    @Test
    void separatesTripsAndPeople() {
        say("chi 15k gửi xe");
        String id = say("bắt đầu chuyến Hội An").split("#")[1].split("\\)")[0];
        say("20000");
        say("bắt đầu chuyến Huế");
        say("chi 60k ăn cơm");
        assertThat(say("tổng chi chuyến này")).contains("60.000 đ", "Huế");
        assertThat(say("tổng chi chuyến #" + id)).contains("20.000 đ", "Hội An");
        assertThat(say("tổng chi tất cả tháng này")).contains("95.000 đ");
        say("mở chuyến #" + id);
        assertThat(say("chi 5k")).contains("Hội An");
        chat = UUID.randomUUID().toString();
        assertThat(say("tổng chi chuyến #" + id)).contains("không có chuyến");
        assertThat(say("tổng chi tháng này")).contains("0 khoản");
    }

    @Test
    void avoidsAmbiguityAndPreservesOtherFeatures() {
        say("bắt đầu chuyến Sapa");
        assertThat(say("mai 8h nộp bài")).contains("chưa đặt lịch");
        assertThat(say("ghi: vé 90k")).contains("Đã lưu ghi chú");
        assertThat(say("sđt Lan là 0900000000")).contains("Đã lưu ghi chú");
        assertThat(say("30k ăn và 50k xe")).contains("Tổng chi 80.000 đ", "Chưa ghi sổ");
        say("hết 35k chưa?");
        say("không chi 50k");
        assertThat(say("tổng chi hôm nay")).contains("0 khoản");
    }

    @Test
    void followUpKeepsTripWithoutChangingActiveTrip() {
        String id = say("bắt đầu chuyến đi chơi Hà Nội").split("#")[1].split("\\)")[0];
        say("hôm qua vé tàu 1tr250");
        say("khách sạn 1tr2");
        say("bắt đầu chuyến Hạ Long");
        say("100k");
        assertThat(say("tổng chi chuyến #" + id)).contains("2.450.000 đ", "Hà Nội");
        assertThat(say("còn hôm qua?")).contains("1.250.000 đ", "Hà Nội");
        assertThat(say("tháng này thì sao?")).contains("2.450.000 đ");
        assertThat(say("20k")).contains("Hạ Long");
        assertThat(say("tổng chi tháng này")).contains("120.000 đ");
    }

    @Test
    void expenseDeletionNeedsValidButtonAndOwner() {
        String id = say("chi 45k bún bò").split("#")[1].split(" ")[0];
        say("xóa khoản #" + id);
        var buttons = tg.last(chat).buttons().getFirst();
        String yes = buttons.getFirst().data();
        String other = chat + "2";
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, other, other, "A", "cb", yes, "1", "xóa"));
        assertThat(tg.acksTo(other).getLast().append()).contains("không còn");
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "A", "cb", buttons.getLast().data(), "1", "xóa"));
        assertThat(say("tổng chi hôm nay")).contains("45.000 đ");
        say("xóa khoản #" + id);
        String confirm = tg.last(chat).buttons().getFirst().getFirst().data();
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, chat, chat, "A", "cb", confirm, "1", "xóa"));
        assertThat(say("tổng chi hôm nay")).contains("0 khoản");
    }

    @Test
    void renameByIdAfterContextExpires() {
        String id=say("chi ăn khuya 45k").split("#")[1].split(" ")[0];
        clock.advance(java.time.Duration.ofMinutes(31));
        assertThat(say("sửa #"+id+" ăn đêm bún dọc mùng")).contains("ăn đêm bún dọc mùng","45.000 đ");
        say("quên ngữ cảnh");
        assertThat(say("sửa #"+id+" thành ăn đêm bún dọc mùng")).contains("Đã sửa tiêu đề");
        assertThat(say("chi tiết thu chi tháng trước")).contains("ăn đêm bún dọc mùng","45.000 đ","1 khoản");
        chat=UUID.randomUUID().toString();
        assertThat(say("sửa #"+id+" đổi tên thử")).contains("Không tìm thấy");
    }

    @Test
    void editAmount() {
        String id = say("chi ăn sáng 25k").split("#")[1].split(" ")[0];
        assertThat(say("sửa khoản #" + id + " 40k")).contains("40.000 đ");
        assertThat(say("tổng chi hôm nay")).contains("40.000 đ", "1 khoản", "ăn sáng");
    }

    @Test
    void editAmountByIdWithoutTheWordKhoan() {
        String id = say("chi ăn sáng 25k").split("#")[1].split(" ")[0];
        assertThat(say("đổi #" + id + " thành 21k")).contains("Đã sửa khoản", "21.000 đ");
        assertThat(say("/sua #" + id + " thành 22k")).contains("Đã sửa khoản", "22.000 đ");
        assertThat(say("sửa lại #" + id + " 23k")).contains("Đã sửa khoản", "23.000 đ");
        assertThat(say("tổng chi hôm nay")).contains("23.000 đ", "1 khoản", "ăn sáng");
    }

    @Test
    void replayPaymentAndUndo() {
        say("Tôi đang nợ Séc 2tr060k");
        var msg=IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"Lan","Đã trả Séc 500k").withSourceId("payment-1");
        conversation.handle(msg);
        String receipt=tg.last(chat).text();
        assertThat(receipt).contains("1.560.000 đ");
        conversation.handle(msg);
        assertThat(tg.last(chat).text()).isEqualTo(receipt);
        assertThat(say("còn bao nhiêu?")).contains("1.560.000 đ");
        assertThat(say("tổng tiền ra hôm nay")).contains("500.000 đ","Tổng chi 0 đ");
        assertThat(say("đã trả Séc 500k")).contains("Chưa ghi");
        say("hủy");
        assertThat(say("đã trả Séc 3tr")).contains("vượt");
        assertThat(say("tôi nợ Séc bao nhiêu?")).contains("1.560.000 đ");
        assertThat(say("hoàn tác")).contains("Xác nhận");
        assertThat(say("đồng ý")).contains("2.060.000 đ");
        assertThat(say("tổng tiền ra hôm nay")).contains("Tổng tiền ra 0 đ");
    }

    @Test
    void repaymentCorrectionsAndDirection() {
        say("nợ Séc 2tr060k");
        say("đã trả Séc 500k");
        assertThat(say("À nhầm, lúc nãy trả 450k")).contains("450.000 đ");
        assertThat(say("đồng ý")).contains("1.610.000 đ");
        assertThat(say("vừa trả thêm 200k")).contains("1.410.000 đ");
        assertThat(say("vay thêm Séc 200k")).contains("1.610.000 đ");
        say("Séc trả tôi 500k");
        say("tôi chưa trả Séc 500k");
        say("đã trả Séc 200k chưa?");
        assertThat(say("tôi nợ ai?")).contains("1.610.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 0 đ","Tổng chi 0 đ","650.000 đ");
    }

    @Test
    void linkedReminderAndSingleOccurrence() {
        say("nợ Séc 2tr");
        assertThat(say("nhắc tôi mai 8h trả nốt")).contains("Đã đặt nhắc");
        say("đã trả hết nợ Séc");
        say("đồng ý");
        assertThat(say("/list")).doesNotContain("trả nốt");
        assertThat(say("nhắc tôi mỗi ngày 8h uống thuốc")).contains("Đã đặt nhắc");
        assertThat(say("riêng mai 9h")).contains("Đã đổi riêng");
    }

    @Test
    void splitAndFollowCategory() {
        assertThat(say("Đi Đà Nẵng hết 2tr")).contains("2.000.000 đ");
        assertThat(say("trong đó 800k khách sạn, 600k vé xe")).contains("Chưa phân loại");
        assertThat(say("đồng ý")).contains("Đã ghi");
        assertThat(say("còn lại là ăn uống")).contains("600.000 đ");
        say("đồng ý");
        say("thêm 100k taxi");
        assertThat(say("À taxi có 80k thôi")).contains("80.000 đ","Chưa ghi");
        assertThat(say("đồng ý")).contains("Đã ghi");
        assertThat(say("tổng chi hôm nay")).contains("2.080.000 đ");
        assertThat(say("Tiền đi lại hôm nay hết bao nhiêu?")).contains("680.000 đ");
        assertThat(say("Thế ăn uống?")).contains("600.000 đ","31/12/2026");
    }

    @Test
    void refundAndMixedUnits() {
        say("Mua áo 500k");
        assertThat(say("được hoàn 100k tiền áo")).contains("400.000 đ");
        assertThat(say("đồng ý")).contains("Đã ghi");
        assertThat(say("hoàn 450k tiền áo")).contains("vượt");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 0 đ","Tổng chi 400.000 đ");
        assertThat(say("chi quần áo tháng này")).contains("Tổng chi 400.000 đ", "hoàn 100.000 đ");
        say("lương về 2tr060k");
        assertThat(say("thu chi hôm nay")).contains("2.060.000 đ");
    }

    @Test
    void incomeContextAndExpenseDraft() {
        say("hôm qua lương về 12tr");
        assertThat(say("còn thưởng thêm 1tr5")).contains("hôm qua");
        assertThat(say("cũng hôm qua")).contains("1.500.000 đ");
        assertThat(say("À lương thực nhận 11tr8")).contains("11.800.000 đ");
        say("đồng ý");
        assertThat(say("tổng thu hôm qua")).contains("13.300.000 đ");
        say("50k");
        assertThat(say("chi ăn sáng")).contains("50.000 đ");
        assertThat(say("tổng chi tuần này")).contains("50.000 đ");
    }

    @Test
    void noMutationOnExpiredDraftOrScopeSwitch() {
        say("tôi nợ Nam 2tr");
        say("đã trả hết nợ Nam");
        clock.advance(java.time.Duration.ofMinutes(6));
        assertThat(say("đồng ý")).contains("hết hạn");
        assertThat(say("tôi nợ ai")).contains("2.000.000 đ");
        say("đã trả hết nợ Nam");
        say("ghi: họp nhóm");
        say("đồng ý");
        assertThat(say("tôi nợ ai")).contains("2.000.000 đ");
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate database;
    @Autowired DebtLedgerService ledger;

    @Test
    void simultaneousRepaymentsUseOneRevision() throws Exception {
        say("nợ Séc 2tr");
        long uid=database.queryForObject("select user_id from channel_account where external_user_id=?",Long.class,chat);
        long id=ledger.all(uid).getFirst().id();
        var ready=new java.util.concurrent.CyclicBarrier(2);
        java.util.concurrent.Callable<Integer> pay=()->{
            ready.await(10,java.util.concurrent.TimeUnit.SECONDS);
            try {
                ledger.change(uid,id,0,"PAY",1500000,java.time.LocalDate.of(2026,12,31),UUID.randomUUID());
                return 200;
            } catch(ApiException ex) {return ex.status();}
        };
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var a=pool.submit(pay);
            var b=pool.submit(pay);
            assertThat(java.util.List.of(a.get(),b.get())).containsExactlyInAnyOrder(200,409);
        }
        assertThat(ledger.all(uid).getFirst().amount()).isEqualTo(500000);
        assertThat(ledger.history(uid,id)).hasSize(2);
    }

    @Test
    void replyRefersToOriginalChatEntry() {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"Lan","taxi 100k")
                .withSourceId("tx1").referring(200L,null));
        say("ăn sáng 45k");
        say("thu chi hôm nay");
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"Lan","80k thôi")
                .withSourceId("tx2").referring(201L,200L));
        assertThat(tg.last(chat).text()).contains("taxi","80.000 đ");
        say("đồng ý");
        assertThat(say("tổng chi hôm nay")).contains("125.000 đ");
    }

    @Test
    void editBatchReplacesToken() {
        say("mua bánh 50k và taxi 80k");
        var old=tg.last(chat).buttons().getFirst().getFirst();
        assertThat(say("sửa dòng 2 thành 60k")).contains("110.000 đ");
        var current=tg.last(chat).buttons().getFirst().getFirst();
        for(var b:java.util.List.of(old,current,current))
            conversation.handle(IncomingMessage.callback(Channel.TELEGRAM,chat,chat,"Lan","test",b.data(),"1",""));
        assertThat(say("tổng chi hôm nay")).contains("110.000 đ","2 khoản");
    }

    @Test
    void coffeeNotDebtAndAdjustmentAfterFollowUp() {
        assertThat(say("trà sữa 30k")).contains("Đã ghi khoản chi");
        say("nợ Séc 2tr060k");
        say("đã trả Séc 500k");
        say("vừa trả thêm 200k");
        assertThat(say("à nhầm, 250k cơ")).contains("1.310.000 đ");
        assertThat(say("đồng ý")).contains("1.310.000 đ");
    }

    @Test
    void splitReceiptKeepsTotalUntilConfirmed() {
        assertThat(say("tổng 200k gồm bánh 80k và sữa 120k")).contains("Một hóa đơn","Chưa ghi");
        assertThat(say("đồng ý")).contains("Đã ghi một hóa đơn");
        assertThat(say("sửa sữa thành 100k")).contains("giữ tổng","đổi tổng");
        assertThat(say("đổi tổng")).contains("180.000 đ");
        assertThat(say("đồng ý")).contains("Đã sửa hóa đơn");
        assertThat(say("thu chi hôm nay")).contains("180.000 đ","1 khoản");
    }

    @Test
    void splitBillPreviewDoesNotPost() {
        assertThat(say("tôi trả 900k cả bàn, chia đều 3 người tính cả tôi")).contains("300.000 đ","600.000 đ");
        assertThat(say("thu chi tháng này")).contains("0 khoản");
    }

    @Test
    void bothSidesAreIndependentAndResumeWithoutPendingConfirmation() {
        say("tôi nợ Séc 2tr");
        assertThat(say("Séc nợ tôi 700k")).contains("700.000 đ");
        assertThat(say("Séc trả tôi 300k")).contains("400.000 đ");
        assertThat(say("ai nợ tôi?")).contains("Tổng phải thu 400.000 đ");
        assertThat(say("tôi nợ ai?")).contains("Tổng nợ 2.000.000 đ");
        assertThat(say("đã trả Séc 500k")).contains("1.500.000 đ");
        say("đã trả hết nợ Séc");
        say("ghi: vé tàu");
        assertThat(say("quay lại khoản nợ")).contains("1.500.000 đ");
        say("đồng ý");
        assertThat(say("tôi nợ ai?")).contains("1.500.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng chi 0 đ","Tổng thu 0 đ","Thu hồi nợ 300.000 đ","Tổng tiền ra 500.000 đ");
        say("ghi: vé máy bay");
        assertThat(say("quay lại báo cáo")).contains("Tổng chi 0 đ","Tổng tiền ra 500.000 đ");
        say("quên ngữ cảnh");
        assertThat(say("quay lại báo cáo")).contains("hết hạn");
    }

    @Test
    void loanAndUndoCollection() {
        assertThat(say("tôi cho Nam vay 1tr")).contains("1.000.000 đ");
        assertThat(say("Nam trả tôi 300k")).contains("700.000 đ");
        assertThat(say("hoàn tác")).contains("thu hồi");
        assertThat(say("đồng ý")).contains("1.000.000 đ");
        assertThat(say("Nam nợ tôi bao nhiêu?")).contains("1.000.000 đ");
        assertThat(say("tôi nợ ai?")).contains("chưa ghi khoản nợ");
    }

    @Test
    void budgetUsesRealExpensesAndSimulationNeverPosts() {
        assertThat(say("đặt ngân sách ăn uống 1tr tháng này")).contains("1.000.000 đ");
        assertThat(say("đồng ý")).contains("Đã lưu hạn mức");
        say("bắt đầu chuyến Đà Lạt");
        assertThat(say("ăn tối 850k")).contains("Hạn mức","Còn 150.000 đ");
        assertThat(say("ngân sách ăn uống còn bao nhiêu?")).contains("850.000 đ","150.000 đ");
        assertThat(say("nếu chi thêm 200k?")).contains("Vượt 50.000 đ","Chỉ mô phỏng");
        assertThat(say("tổng chi tháng này")).contains("850.000 đ","1 khoản");
        assertThat(say("ngân sách tháng trước")).contains("Chưa đặt");
    }

    @Test
    void categoryRulesAreWordBoundedAndNotRetroactive() {
        say("mua hoa Sen 30k");
        assertThat(say("lần nào hoa Sen cũng xếp Đi lại")).contains("Đi lại");
        assertThat(say("đồng ý")).contains("Đã lưu quy tắc");
        assertThat(say("hoa Sen 50k")).contains("Đi lại");
        assertThat(say("mua hoa SenFood 20k")).contains("Mua sắm");
        assertThat(say("đi lại hôm nay bao nhiêu?")).contains("50.000 đ","1 khoản");
        assertThat(say("mua sắm hôm nay bao nhiêu?")).contains("50.000 đ","2 khoản");
    }

    @Test
    void changeDayCategoryAndTripWithoutChangingOpenTrip() {
        assertThat(say("đi Đà Nẵng hết 2tr")).contains("gắn khoản này");
        assertThat(say("gắn khoản này vào chuyến Đà Nẵng")).contains("chuyến mới");
        assertThat(say("đồng ý")).contains("Đã sửa");
        say("khoản này là hôm qua");
        assertThat(say("đồng ý")).contains("30/12/2026");
        say("khoản này là đi lại");
        assertThat(say("đồng ý")).contains("Đi lại");
        assertThat(say("tiền đi lại chuyến Đà Nẵng hôm qua bao nhiêu?")).contains("2.000.000 đ");
        assertThat(say("cà phê 20k")).contains("Cá nhân");
    }

    @Test
    void bareFareDuringSplitNeedsConsentAndDoesNotIncreaseTotal() {
        say("đi Đà Nẵng hết 2tr");
        say("trong đó khách sạn 800k");
        say("đồng ý");
        assertThat(say("vé xe 600k")).contains("Tách #","Chưa ghi");
        say("đồng ý");
        assertThat(say("còn lại ăn uống")).contains("600.000 đ");
        say("đồng ý");
        assertThat(say("tổng chi hôm nay")).contains("2.000.000 đ","1 khoản");
        assertThat(say("tổng chi theo danh mục hôm nay")).contains("Lưu trú · 800.000 đ","Đi lại · 600.000 đ","Ăn uống · 600.000 đ","1 khoản");
        assertThat(say("thế ăn uống?")).contains("600.000 đ");
    }

    @Test
    void hypotheticalExpenseAndOnlyAtmFee() {
        say("lương về 2tr");
        assertThat(say("nếu mua áo 300k thì còn bao nhiêu?")).contains("1.700.000 đ","Chưa ghi");
        assertThat(say("rút ATM 500k, phí 3k")).contains("Chỉ ghi phí");
        assertThat(say("đồng ý")).contains("3.000 đ");
        assertThat(say("thu chi tháng này")).contains("1.997.000 đ","2 khoản");
    }

    @Test
    void slangDoesNotOverrideQuantityOrNames() {
        assertThat(say("tôi nợ chị Hồng 2 chai")).contains("2.000.000 đ");
        assertThat(say("đã trả chị Hồng 1 củ")).contains("1.000.000 đ");
        assertThat(say("mua 2 chai nước 30k")).contains("30.000 đ");
        assertThat(say("bún chả 40k")).contains("40.000 đ");
        assertThat(say("nay đổ xăng 50")).contains("đơn vị");
        assertThat(say("chi 3 xị")).contains("bao nhiêu đồng");
        assertThat(say("tổng chi hôm nay")).contains("70.000 đ","2 khoản");
    }

    @Test
    void rememberedUnitAndAmbiguousSlang() {
        assertThat(say("đổ xăng 50")).contains("chưa có đơn vị");
        assertThat(say("k")).contains("50.000 đ","Đi lại");
        assertThat(say("mua sách 3 xị")).contains("Chưa ghi");
        assertThat(say("300k")).contains("300.000 đ","mua sách");
        assertThat(say("thu chi hôm nay")).contains("350.000 đ","2 khoản");
    }

    @Test
    void separateMessageWithSameWordsRequiresConsent() {
        say("taxi 70k");
        assertThat(say("taxi 70k")).contains("khoản thứ hai");
        assertThat(say("đồng ý")).contains("Đã ghi khoản chi");
        assertThat(say("tổng chi hôm nay")).contains("140.000 đ","2 khoản");
    }

    @Test
    void clarifyMoreAndOtherPeople() {
        say("tôi nợ Lan 500k");
        say("tôi nợ Nam 1tr");
        assertThat(say("thêm 200k")).contains("trả thêm","vay thêm");
        assertThat(say("trả thêm")).contains("800.000 đ","Chưa ghi");
        assertThat(say("đồng ý")).contains("800.000 đ");
        assertThat(say("còn ai nữa?")).contains("Lan","500.000 đ").doesNotContain("Nam");
        say("Sơn nợ tôi 300k");
        assertThat(say("công nợ")).contains("Phải trả 1.300.000 đ","Phải thu 300.000 đ");
    }

    @Test
    void reasonCountsContainNoMessageData() {
        say("đổ xăng 50");
        say("hủy");
        say("40k");
        assertThat(say("/hieusai")).contains("đơn vị","thu hay chi").doesNotContain("xăng","40k");
        say("ăn sáng 35k");
        assertThat(say("cái hồi nãy á")).contains("35.000 đ","ăn sáng");
    }

    @Test
    void namedTripAndMonthlyComparison() {
        say("bắt đầu chuyến Đà Nẵng");
        say("ăn sáng 25k");
        say("bắt đầu chuyến Huế");
        say("taxi 60k");
        assertThat(say("xem chi Đà Nẵng tuần này")).contains("25.000 đ").doesNotContain("60.000 đ");
        assertThat(say("thêm 100k taxi")).contains("Huế");
        assertThat(say("tổng chi tháng này")).contains("160.000 đ");
        assertThat(say("so với tháng trước?")).contains("01/11/2026","30/11/2026","160.000 đ","0 khoản");
    }

    @Test
    void incomeAndOrdinalEdit() {
        assertThat(say("lương 12tr trừ bảo hiểm 1tr nhận 11tr")).contains("thực nhận");
        say("đồng ý");
        assertThat(say("tổng thu hôm nay")).contains("11.000.000 đ");
        say("ăn sáng 30k");
        say("taxi 100k");
        say("tổng chi hôm nay");
        assertThat(say("sửa khoản thứ hai thành 70k")).contains("30.000 đ","70.000 đ");
        say("đồng ý");
        assertThat(say("tổng chi hôm nay")).contains("170.000 đ");
    }
}
