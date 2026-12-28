package vn.botnhacviec.conversation;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.briefing.service.BriefingService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class PersonalDialogueTest extends FlowTestBase {
    @Autowired ConversationService service;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    @Autowired BriefingService digest;
    @Autowired NoteService notes;
    String chat;

    @BeforeEach void init() {
        chat = UUID.randomUUID().toString();
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
    }
    String say(String text) {
        service.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",text));
        return tg.last(chat).text();
    }
    long uid() {
        return db.queryForObject("select user_id from channel_account where external_user_id=?",Long.class,chat);
    }
    List<Long> ids() {
        return db.queryForList("select id from note where user_id=? order by id desc",Long.class,uid());
    }
    @Test void giftAcrossSessions() {
        say("Người yêu tôi tên Linh.");
        assertThat(say("Linh thích hoa tulip.")).contains("hoa tulip");
        assertThat(say("Sinh nhật cô ấy ngày 25/12.")).contains("Linh");
        clock.advance(Duration.ofDays(2));
        assertThat(say("Sắp tới nên mua gì tặng người yêu?")).contains("Linh","hoa tulip","25/12");
        clock.advance(Duration.ofHours(2));
        assertThat(say("sinh nhật cô ấy 26/12")).contains("của ai");
        chat = UUID.randomUUID().toString();
        assertThat(say("mua gì tặng người yêu?")).doesNotContain("tulip","Linh");
    }
    @Test void morningAndEvening() {
        say("sinh nhật Lan 20/12");
        say("thêm hóa đơn điện 450k ngày 16");
        say("thêm thói quen tập gym");
        assertThat(say("/bantin 10:00 21:00")).contains("Đã bật");
        digest.run();
        assertThat(tg.last(chat).text()).contains("Chào buổi sáng","450.000","tập gym","Lan");
        var morning = tg.last(chat);
        digest.run();
        assertThat(tg.last(chat)).isSameAs(morning);
        clock.advance(Duration.ofHours(11));
        digest.run();
        assertThat(tg.last(chat).text()).contains("Tổng kết","chưa đánh dấu");
        say("/bantin tat");
        var off = tg.last(chat);
        clock.advance(Duration.ofDays(1));
        digest.run();
        assertThat(tg.last(chat)).isSameAs(off);
    }
    @Test void shorthand() {
        assertThat(say("mai 8h nhak t di lam")).contains("08:00","Di lam");
        assertThat(say("thoi doi sang chieu t6 di")).contains("Đã sửa lịch","14:00","Di lam","18/12");
        assertThat(say("cai vua roi huy di")).contains("xác nhận xóa");
        assertThat(say("thôi đừng xóa nữa")).contains("giữ nguyên");
        assertThat(say("hom qua quen ghi 200k tien xang")).contains("200.000");
        assertThat(say("tổng chi hôm qua")).contains("200.000");
        assertThat(say("thang nay t tieu nhieu hon thang truoc bn")).contains("200.000","cùng kỳ");
    }
    @Test void pairNeedsReview() {
        String answer = say("vua an sang het 35k vs cf 25");
        assertThat(answer).contains("25.000","60.000","Chưa ghi");
        assertThat(expenses()).isZero();
    }
    long expenses() {
        return db.queryForObject("select count(*) from spending_entry where user_id=?",Long.class,uid());
    }
    @Test void financeDelete() {
        say("ăn sáng 35k");
        assertThat(say("xóa khoản vừa ghi")).contains("xác nhận xóa khoản");
        say("thôi đừng xóa nữa");
        say("xác nhận xóa khoản");
        assertThat(expenses()).isOne();
        assertThat(say("xóa khoản vừa ghi")).contains("xác nhận xóa khoản");
        assertThat(say("xác nhận xóa khoản")).contains("Đã xóa khoản");
        assertThat(expenses()).isZero();
    }
    @Test void ordinalSelection() {
        say("ghi: nhà đỏ");
        say("ghi: nhà xanh");
        say("ghi: nhà vàng");
        var before = ids();
        say("/ghichu");
        assertThat(say("sửa cái thứ hai thành nhà tím")).contains("Đã sửa");
        assertThat(notes.find(uid(),before.get(1)).orElseThrow().content()).isEqualTo("nhà tím");
        say("/ghichu");
        assertThat(say("xóa đi")).contains("Chọn","mã");
        assertThat(say("cái cuối")).contains("#"+before.getLast(),"xác nhận xóa");
        say("xác nhận xóa");
        assertThat(ids()).containsExactly(before.getFirst(),before.get(1));
    }
    @Test void editAndDeletePositions() {
        for (String verb : List.of("sửa", "doi", "chỉnh sửa", "xóa")) {
            for (String noun : List.of("cái", "mục", "ghi chú", "dòng")) {
                chat = UUID.randomUUID().toString();
                for (String value : List.of("đỏ", "xanh", "vàng")) say("ghi: nhà " + value);
                var before = ids();
                for (String word : List.of("đầu tiên", "thứ hai", "cuối", "số 2", "thứ 3")) {
                    clock.advance(Duration.ofSeconds(63));
                    say("/ghichu");
                    int index = word.equals("đầu tiên") ? 0 : word.matches("thứ hai|số 2") ? 1 : 2;
                    long id = before.get(index);
                    String request = verb + " " + noun + " " + word;
                    if (verb.equals("xóa")) {
                        assertThat(say(request)).as(request).contains("#"+id, "xác nhận xóa");
                        say("giữ lại");
                    } else {
                        String value = "Hồ sơ " + word;
                        assertThat(say(request + " thành " + value)).as(request).contains("Đã sửa", "#"+id);
                        assertThat(notes.find(uid(), id).orElseThrow().content()).isEqualTo(value);
                    }
                    assertThat(ids()).containsExactlyElementsOf(before);
                }
            }
        }
    }

    @Test void noAccidentalEdits() {
        for (String input : List.of("sửa lại thành xanh?", "đổi sang 15h được không", "xóa hết", "xóa cả hai",
                "chưa sửa đâu", "thôi giữ nguyên", "đồng ý", "xác nhận", "sửa cái thứ 9 thành khác",
                "xóa cái số 5", "xóa lịch này", "thu chi hôm nay", "ăn sáng 35k", "sửa lịch thành 7h")) {
            chat = UUID.randomUUID().toString();
            say("ghi: nhà cũ");
            long id = ids().getFirst();
            say("sửa lại");
            say(input);
            say("xác nhận xóa");
            assertThat(notes.find(uid(),id).orElseThrow().content()).as(input).isEqualTo("nhà cũ");
        }
    }
    @Test void staleAndExpired() {
        say("ghi: bản đầu");
        long id = ids().getFirst();
        var version = notes.deletionTarget(uid(),id).orElseThrow().updatedAt();
        clock.advance(Duration.ofSeconds(2));
        assertThat(notes.updateUnchanged(uid(),id,"bản web",version)).isTrue();
        assertThat(say("xóa đi")).contains("đã thay đổi");
        say("xác nhận xóa");
        say("/ghichu");
        say("xóa đi");
        clock.advance(Duration.ofMinutes(6));
        say("xác nhận xóa");
        assertThat(notes.find(uid(),id).orElseThrow().content()).isEqualTo("bản web");
    }
    @Test void moneyCorrections() {
        for (String request : List.of("sửa thành 45k","đổi thành 45k","à nhầm 45k",
                "sửa cái vừa rồi thành 45k","đổi giao dịch hồi nãy sang 45k","sua khoan vua ghi thanh 45k")) {
            for (String response : List.of("đồng ý", "thôi đừng sửa nữa", "khoan sửa", "cai vua roi huy di", "giữ lại", "hủy")) {
                chat = UUID.randomUUID().toString();
                say("ăn sáng 35k");
                assertThat(say(request)).as(request).contains("45.000", "đồng ý");
                assertThat(total()).isEqualTo(35000);
                say(response);
                if (!response.equals("đồng ý")) say("đồng ý");
                assertThat(total()).as(request + " / " + response).isEqualTo(response.equals("đồng ý") ? 45000 : 35000);
            }
        }
    }
    long total() {
        return db.queryForObject("select sum(amount) from spending_entry where user_id=?",Long.class,uid());
    }
    @Test void personalEdits() {
        say("người yêu tôi tên Linh");
        assertThat(say("sửa mục này thành Mai")).contains("Mai");
        assertThat(say("người yêu tôi là ai?")).contains("Mai");
        say("xóa mục này");
        say("hủy");
        assertThat(say("người yêu tôi là ai?")).contains("Mai");
        say("xóa mục này");
        assertThat(say("xác nhận xóa")).contains("Đã xóa mục");
        assertThat(say("người yêu tôi là ai?")).doesNotContain("Mai");
        say("tạo dự án Nhà");
        assertThat(say("đổi tên mục này thành Nhà mới")).contains("Nhà mới");
    }
    @Test void financeOrdinal() {
        say("ăn sáng 35k");
        say("cà phê 20k");
        say("chi tiết thu chi hôm nay");
        assertThat(say("xóa khoản thứ hai")).contains("xác nhận xóa khoản");
        assertThat(expenses()).isEqualTo(2);
        say("xác nhận xóa khoản");
        assertThat(expenses()).isOne();
    }
    @Test void cancellationMatrix() {
        for (String action : List.of("sửa lại","xóa đi")) {
            String verb = action.split(" ")[0];
            for (String prefix : List.of("","thôi ","à ","thoi thoi ")) {
                for (String stop : List.of("đừng ","khoan ","khỏi ","không ","ko ","k ","chưa ")) {
                    chat = UUID.randomUUID().toString();
                    say("ghi: địa chỉ cũ");
                    long id = ids().getFirst();
                    for (String tail : List.of(""," nữa"," nha")) {
                        String cancel = prefix + stop + verb + tail;
                        say("/ghichu");
                        assertThat(say(action)).as(action).contains("#"+id);
                        assertThat(say(cancel)).as(cancel).contains("giữ nguyên");
                        say("xác nhận xóa");
                        assertThat(notes.find(uid(),id).orElseThrow().content()).as(cancel).isEqualTo("địa chỉ cũ");
                    }
                }
            }
        }
    }
}
