package vn.botnhacviec.wallet;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FakeClaude;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class WalletFlowTest extends FlowTestBase {
    @Autowired ConversationService service;
    @Autowired FakeChannelAdapter tg;
    @Autowired FakeClaude ai;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    String chat;

    @BeforeEach void init() {
        ai.reset();
        clock.set(Instant.parse("2026-12-17T04:00:00Z"));
        chat=UUID.randomUUID().toString();
    }
    @AfterEach void reset() {ai.reset();}
    String say(String s) {
        service.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",s));
        return tg.last(chat).text();
    }
    void confirm(String text) {
        assertThat(say(text)).as(text).contains("Chưa ghi");
        assertThat(say("đồng ý")).as(text).contains("Đã");
    }
    @Test void transferAndSelection() {
        say("cà phê 30k");
        confirm("tạo ví Tiền mặt 2tr");
        confirm("tạo ví Bank 1tr");
        confirm("chuyển 500k từ ví Tiền mặt sang ví Bank phí 3k");
        assertThat(say("số dư ví Tiền mặt")).contains("1.497.000 đ");
        assertThat(say("số dư ví Bank")).contains("1.500.000 đ");
        assertThat(say("thu chi tháng này")).contains("Tổng chi 33.000 đ","Tổng thu 0 đ");
        say("mua áo 250k từ ví Bank");
        say("lương về 5tr");
        assertThat(say("số dư ví Bank")).contains("1.250.000 đ");
        assertThat(say("số dư ví Tiền mặt")).contains("6.497.000 đ");
        assertThat(say("chuyển 2tr từ ví Bank sang ví Tiền mặt")).contains("không đủ");
        assertThat(say("mua xe 400k từ ví Lạ")).contains("Chưa ghi");
        confirm("dùng ví Bank");
        say("taxi 50k");
        assertThat(say("số dư ví Bank")).contains("1.200.000 đ");
    }
    @Test void equalSharesAndPartialCollection() {
        confirm("tạo ví Tiền mặt 2tr");
        say("Nam nợ tôi 200k");
        assertThat(say("tôi trả 900k cả bàn, chia đều 3 người tính cả tôi")).contains("Gửi 2 tên");
        confirm("Nam và Lan");
        assertThat(say("số dư ví Tiền mặt")).contains("1.100.000 đ");
        assertThat(say("ai nợ tôi?")).contains("500.000 đ","300.000 đ","800.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng chi 300.000 đ","Ứng hộ 600.000 đ","Tổng tiền ra 900.000 đ");
        say("Lan trả tôi 100k");
        assertThat(say("Lan nợ tôi bao nhiêu?")).contains("200.000 đ");
        assertThat(say("số dư ví Tiền mặt")).contains("1.200.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 0 đ","Thu hồi nợ 100.000 đ");
    }
    @Test void explicitAdvancesWithSeveralPeopleAndNoSelf() {
        confirm("ứng hộ Nam 200k, Lan 150k");
        assertThat(say("ai nợ tôi?")).contains("350.000 đ");
        assertThat(say("thu chi hôm nay")).contains("Tổng chi 0 đ","Tổng tiền ra 350.000 đ");
        assertThat(say("ứng hộ Nam 100k, Nam 150k")).contains("trùng");
        say("đồng ý");
        assertThat(say("ai nợ tôi?")).contains("350.000 đ");
    }
    @Test void staleAndCancelledBills() {
        say("tôi trả 901k tiền ăn chia đều tôi, Nam, Lan");
        say("hủy");
        assertThat(say("thu chi hôm nay")).contains("0 khoản");
        assertThat(say("tôi trả 901k tiền ăn chia đều tôi, Nam, Lan")).contains("300.334 đ","300.333 đ");
        clock.advance(Duration.ofMinutes(6));
        assertThat(say("đồng ý")).contains("hết hạn");
        assertThat(say("ai nợ tôi?")).contains("chưa ghi");
    }
    @Test void aiRequiresConsentAndKeepsTheNumbersLocal() {
        ai.enabled=true;
        ai.answerer=k->"{\"items\":[{\"index\":1,\"kind\":\"CHI\",\"label\":\"ăn sáng\"},{\"index\":2,\"kind\":\"THU\",\"label\":\"nhận thưởng\"}]}";
        assertThat(say("/ai ăn sáng 40k, nhận thưởng 2tr")).contains("Claude","Chưa ghi","40.000 đ","2.000.000 đ");
        assertThat(ai.questions.getLast()).doesNotContain("40k","2tr").contains("<M1>","<M2>");
        say("hủy");
        assertThat(say("thu chi hôm nay")).contains("0 khoản");
        confirm("/ai ăn sáng 40k, nhận thưởng 2tr");
        assertThat(say("thu chi hôm nay")).contains("Tổng thu 2.000.000 đ","Tổng chi 40.000 đ","2 khoản");
        say("/ai OTP 123456 và mua áo 20k");
        assertThat(ai.questions).hasSize(2);
        ai.answerer=k->"{\"items\":[{\"index\":1,\"kind\":\"CHI\",\"label\":\"bịa\"}]}";
        assertThat(say("/ai taxi 30k")).contains("Chưa ghi");
        ai.answerer=k->{throw new RuntimeException();};
        assertThat(say("/ai mua sách 20k")).contains("Chưa ghi");
    }
    @Test void linkedFeesAndPersonalShareCannotBeEditedSeparately() {
        confirm("tạo ví A 2tr");
        confirm("tạo ví B");
        confirm("chuyển 300k từ ví A sang ví B phí 2k");
        confirm("tôi trả 300k tiền ăn chia đều tôi, Lan từ ví B");
        assertThat(say("số dư ví A")).contains("1.698.000 đ");
        assertThat(say("số dư ví B")).contains("0 đ");
        var ids=db.queryForList("select id from spending_entry where user_id=(select user_id from channel_account where external_user_id=?)",Long.class,chat);
        assertThat(ids).hasSize(2);
        for(long id:ids) assertThat(say("sửa khoản #"+id+" 10k")).contains("Không thể sửa");
        assertThat(say("tổng tiền ra hôm nay")).contains("302.000 đ");
        assertThat(say("nếu chuyển 300k từ ví A sang ví B?")).doesNotContain("Đã ghi");
    }
    @Test void borrowingAndNaturalReminders() {
        assertThat(say("bot ơi, mình vừa mượn của Lan 2tr nhé")).contains("2.000.000 đ");
        assertThat(say("vừa vay Lan 500k")).contains("2.500.000 đ");
        assertThat(say("tính mua máy 500k")).contains("Chưa ghi");
        assertThat(say("nhắc tôi mai 12h ăn sáng")).contains("12:00","Ăn sáng");
    }

    @Test void personFollowUpAndMissingPaymentAmount() {
        say("tôi nợ Mai 1tr");
        say("tôi nợ An 500k");
        assertThat(say("còn Mai thì sao?")).contains("1.000.000 đ");
        assertThat(say("vừa trả Mai")).contains("bao nhiêu");
        assertThat(say("200k")).contains("Chưa ghi","800.000 đ");
        assertThat(say("chốt đi")).contains("800.000 đ");
        assertThat(say("còn An?")).contains("500.000 đ");
    }

    @Test void reverseSharedBillAsOneOperation() {
        confirm("tạo ví Bank 2tr");
        say("Lan nợ tôi 50k");
        confirm("tôi trả 900k tiền ăn chia đều tôi, Nam, Lan");
        assertThat(say("hoàn tác hóa đơn chung vừa rồi")).contains("Lan","Nam","900.000 đ");
        assertThat(say("đồng ý")).contains("Đã hoàn tác");
        assertThat(say("số dư ví Bank")).contains("2.000.000 đ");
        assertThat(say("ai nợ tôi?")).contains("50.000 đ").doesNotContain("Nam");
        assertThat(say("thu chi hôm nay")).contains("Tổng tiền ra 0 đ","Tổng chi 0 đ");
        assertThat(say("lịch sử ứng hộ")).contains("Đã hoàn tác");
        assertThat(say("hoàn tác ứng hộ")).contains("Không tìm thấy");
    }

    @Test void refuseReversalAfterSettlement() {
        confirm("ứng hộ Nam 200k, Lan 100k");
        say("Lan trả tôi 50k");
        assertThat(say("hoàn tác ứng hộ")).contains("Không thể hoàn tác");
        assertThat(say("ai nợ tôi?")).contains("250.000 đ");
    }

    @Test void aiOffFallbackAndReceiptReplay() {
        assertThat(say("/ai ăn sáng 30k; nhận thưởng 100k")).contains("AI đang tắt");
        var ok=IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An","đồng ý").withSourceId("confirm-1");
        service.handle(ok);
        service.handle(ok);
        assertThat(say("thu chi hôm nay")).contains("2 khoản","Tổng thu 100.000 đ","Tổng chi 30.000 đ");
    }
}
