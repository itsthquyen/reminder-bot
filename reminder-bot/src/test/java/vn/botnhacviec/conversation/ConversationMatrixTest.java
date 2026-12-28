package vn.botnhacviec.conversation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Synthetic regression matrix, 300 conversations. Not an estimate of real-world accuracy. */
class ConversationMatrixTest extends FlowTestBase {
    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired @Qualifier("fakeZalo") FakeChannelAdapter zalo;
    @Autowired MutableClock clock;
    @Autowired ChannelAccountRepository accounts;
    @Autowired DebtLedgerService ledger;
    String chat;

    @BeforeEach void start() {
        chat=UUID.randomUUID().toString();
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
    }

    private IncomingMessage message(String text) {
        return IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",text);
    }

    private String say(String text) {
        conversation.handle(message(text));
        return tg.last(chat).text();
    }

    private long uid() {
        return accounts.findByChannelAndExternalUserId(Channel.TELEGRAM,chat).orElseThrow().getUserId();
    }

    @ParameterizedTest
    @ValueSource(strings={"Séc","anh Nam","chị Hà","Bình","Hòa","Mai","Lan Anh","Minh","Tuấn","Quỳnh"})
    void amountsAndRepayments(String who) {
        for(String amount:new String[]{"2tr060k","2tr60k","2 triệu 60 nghìn","2.060.000đ","2060k","2060000","2tr060","2060 nghìn"}) {
            chat=UUID.randomUUID().toString();
            assertThat(say("tôi đang nợ "+who+" "+amount)).as(amount).contains("2.060.000 đ");
            say("đã trả "+who+" 500k");
            assertThat(say("còn bao nhiêu?")).contains("1.560.000 đ");
            assertThat(ledger.history(uid(),ledger.all(uid()).getFirst().id())).hasSize(2);
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"đi chợ","mua sách","đóng tiền nhà","trả nợ Nam","uống thuốc","họp nhóm","gọi mẹ","ăn sáng","đặt vé","nộp bài"})
    void reminderNeverPostsCost(String task) {
        for(String when:new String[]{"mai 7h","mai 18h","ngày mai 9h","ngày kia 8h","hôm nay 16h"}) {
            chat=UUID.randomUUID().toString();
            assertThat(say("nhắc tôi "+when+" "+task+" 50k")).as(when).contains("Đã đặt nhắc");
            assertThat(say("thu chi tháng này")).contains("0 khoản");
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"sách","vé","bút","hoa","rau","bánh","quà","thuốc","sữa","áo"})
    void privateNotes(String what) {
        for(String price:new String[]{"2tr","15k","30.000đ","1tr5"}) {
            chat=UUID.randomUUID().toString();
            assertThat(say("ghi: mua "+what+" "+price)).contains("Đã lưu ghi chú");
            assertThat(say("/tim mua")).contains(price);
            assertThat(say("tổng chi hôm nay")).contains("0 khoản");
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"slide","hợp đồng","báo cáo","hóa đơn","lịch học","thông báo","đồ án","bản vẽ","giấy tờ","dự toán"})
    void groupOnly(String work) {
        for(String next:new String[]{"mai 15h","ngày kia 10h","mai 19h"}) {
            String group="group-"+UUID.randomUUID();
            conversation.handle(IncomingMessage.text(Channel.TELEGRAM,chat,group,false,"An","/giao chuẩn bị "+work+" mai 11h"));
            conversation.handle(IncomingMessage.text(Channel.TELEGRAM,chat,group,false,"An","/doi_han "+next));
            assertThat(tg.last(group).text()).contains("Đã dời hạn",work);
            int count=tg.to(group).size();
            conversation.handle(IncomingMessage.text(Channel.TELEGRAM,chat,group,false,"An","tôi nợ ai?"));
            assertThat(tg.to(group)).hasSize(count);
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"đọc sách","tập thể dục","chạy bộ","gọi nhà","uống nước","ôn bài","học đàn","nghỉ trưa","ra sân","dọn nhà"})
    void lessonsAndSwitches(String phrase) {
        for(String next:new String[]{"ghi: họp nhóm","nhắc tôi mai 8h họp","lương về 12tr"}) {
            chat=UUID.randomUUID().toString();
            assertThat(say("học: "+phrase+" = nhắc tôi mai 8h "+phrase)).contains("Chỉ lưu mẫu");
            say(next);
            assertThat(say("/dahoc")).contains("Chưa có mẫu");
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"Nam","Séc","Huy","Hoài","Trang","Bình","Hà","Trúc","Lan","Tuấn"})
    void crossChannelIsolation(String name) {
        for(String query:new String[]{"tôi nợ ai","tổng nợ","sổ nợ","/no"}) {
            chat=UUID.randomUUID().toString();
            say("nợ "+name+" 2tr");
            conversation.handle(IncomingMessage.text(Channel.ZALO,chat,chat,true,"An",query));
            assertThat(zalo.last(chat).text()).contains("chưa ghi khoản nợ").doesNotContain(name);
            assertThat(say(query)).contains(name,"2.000.000 đ");
        }
    }

    @ParameterizedTest
    @ValueSource(strings={"50k","100k","150k","200k","300k","400k","500k","600k","700k","800k"})
    void transportRetry(String amount) {
        for(int repeats:new int[]{1,2,3}) {
            chat=UUID.randomUUID().toString();
            say("nợ Séc 2tr");
            var request=message("đã trả Séc "+amount).withSourceId("source");
            tg.failFor(chat,ChannelException.Kind.TEMPORARY);
            try {conversation.handle(request);} finally {tg.clearFailures();}
            for(int i=0;i<repeats;i++) conversation.handle(request);
            var debt=ledger.all(uid()).getFirst();
            assertThat(ledger.history(uid(),debt.id())).hasSize(2);
            assertThat(debt.amount()).isEqualTo(2000000-Long.parseLong(amount.replace("k",""))*1000);
        }
    }
}
