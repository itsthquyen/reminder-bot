package vn.botnhacviec.spending;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.personalfile.service.PersonalFileService;
import vn.botnhacviec.personalfile.utils.DocumentTextExtractor;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.zip.*;

import static org.assertj.core.api.Assertions.*;
import static vn.botnhacviec.personalitem.service.PersonalItemService.*;

class OrganizerFlowTest extends FlowTestBase {
    @Autowired ConversationService service;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate db;
    @Autowired PersonalItemService book;
    @Autowired PersonalFileService files;
    String chat;

    @BeforeEach void init(){
        chat=UUID.randomUUID().toString();
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
    }
    String say(String text) {
        service.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",text));
        return tg.last(chat).text();
    }
    long uid(){return db.queryForObject("select user_id from channel_account where external_user_id=?",Long.class,chat);}
    PersonalItemView only(String kind){return book.view(uid()).items().stream().filter(i->i.kind().equals(kind)).findFirst().orElseThrow();}
    @Test void memoryAndBirthday() {
        assertThat(say("nhớ giúp tôi màu yêu thích là xanh")).contains("Đã lưu");
        assertThat(say("màu yêu thích của tôi là gì?")).contains("xanh");
        assertThat(say("thêm liên hệ Lan là bạn thân")).contains("bạn thân");
        say("sinh nhật Lan 20/12");
        assertThat(say("còn bao lâu đến sinh nhật Lan?")).contains("4 ngày","bạn thân");
        assertThat(only("CONTACT").reminder()).isNotNull();
        assertThat(db.queryForObject("select detail_enc from personal_item where user_id=? and kind='MEMORY'",String.class,uid())).doesNotContain("xanh");
        long id=only("MEMORY").id();
        chat=UUID.randomUUID().toString();
        assertThat(say("xem mục #"+id)).doesNotContain("xanh");
        assertThatThrownBy(()->book.remove(uid(),id,0)).isInstanceOf(ApiException.class);
    }
    @Test void projectProgressAndBlocking() {
        say("tạo dự án Website");
        assertThat(say("thêm việc làm API hạn mai")).contains("17/12/2026");
        var a=only("TASK");
        long uid=uid();
        var b=book.save(uid,null,new PersonalItemInput("TASK","Giao diện","",null,a.parent(),a.id(),1,null,null,null));
        assertThatThrownBy(()->book.change(uid,b.id(),0,"DOING",0)).hasMessageContaining("phụ thuộc");
        assertThat(say("việc đầu tiên xong rồi")).contains("đồng ý");
        assertThat(say("đồng ý")).contains("Đã xong");
        assertThat(say("tiến độ dự án Website")).contains("50%","1/2");
        book.change(uid,b.id(),0,"DOING",0);
        assertThatThrownBy(()->book.change(uid,b.id(),0,"DONE",0)).hasMessageContaining("đã thay đổi");
        assertThatThrownBy(()->book.remove(uid,a.id(),1)).hasMessageContaining("phụ thuộc");
    }
    @Test void billsRequireConfirmationOncePerMonth() {
        assertThat(say("thêm hóa đơn tiền mạng 250k ngày 15")).contains("250.000 đ");
        assertThat(say("đã đóng tiền mạng")).contains("Chưa ghi");
        say("hủy");
        assertThat(book.view(uid()).stats().expense()).isZero();
        say("đã đóng tiền mạng");
        say("đồng ý");
        assertThat(say("đã đóng tiền mạng")).contains("đã đóng");
        assertThat(book.view(uid()).stats().expense()).isEqualTo(250000);
        assertThat(say("thu chi hôm nay")).contains("250.000 đ","1 khoản");
        clock.advance(Duration.ofDays(31));
        assertThat(only("BILL").logged()).isFalse();
        assertThat(book.view(uid()).stats().unpaid()).isEqualTo(250000);
    }
    @Test void goalNeverPostsExpenses() {
        assertThat(say("mục tiêu MacBook 30tr trong 6 tháng")).contains("5.000.000 đ/tháng");
        assertThat(say("vừa bỏ thêm 2tr vào quỹ MacBook")).contains("đồng ý");
        assertThat(say("đồng ý")).contains("2.000.000 đ");
        say("rút 500k khỏi quỹ MacBook");
        say("đồng ý");
        assertThat(only("GOAL").progress()).isEqualTo(1500000);
        assertThat(book.view(uid()).stats().expense()).isZero();
    }
    @Test void habitsPerLocalDay() {
        assertThat(say("theo dõi thói quen đọc sách lúc 20h")).contains("đọc sách");
        assertThat(only("HABIT").reminder()).isNotNull();
        say("hôm nay đã đọc sách");
        say("hôm nay đã đọc sách");
        assertThat(only("HABIT").days()).isOne();
        clock.advance(Duration.ofDays(1));
        say("hôm nay đã đọc sách");
        assertThat(only("HABIT").streak()).isEqualTo(2);
        clock.advance(Duration.ofDays(2));
        assertThat(only("HABIT").streak()).isZero();
    }
    @Test void encryptedTextIsNeverACommand() {
        say("/sotay");
        byte[] text="Đã chi 500k mua vé".getBytes(StandardCharsets.UTF_8);
        long uid=uid();
        var file=files.store(uid,"bien-lai.txt",text);
        assertThat(say("tìm tài liệu mua vé")).contains("bien-lai.txt");
        assertThat(files.download(uid,file.id()).data()).isEqualTo(text);
        assertThat(book.view(uid).stats().expense()).isZero();
        assertThatThrownBy(()->files.store(uid,"bad.exe",text)).isInstanceOf(ApiException.class);
        assertThat(DocumentTextExtractor.receipt("Cửa hàng\nTổng cộng: 258.000 đ")).isEqualTo("chi hóa đơn 258000đ");
        assertThat(DocumentTextExtractor.receipt("Total 12000\nTotal 24000")).isEmpty();
        chat=UUID.randomUUID().toString();
        say("/sotay");
        assertThatThrownBy(()->files.download(uid(),file.id())).isInstanceOf(ApiException.class);
    }
    @Test void undoAndChecklist() {
        say("thêm hóa đơn điện 450k ngày 18");
        var bill=only("BILL");
        var paid=book.change(uid(),bill.id(),bill.revision(),"PAY",0);
        assertThat(book.repeat(uid(),bill.reminder(),book.today(uid())).skip()).isTrue();
        book.undoPayment(uid(),bill.id(),paid.revision());
        assertThat(book.view(uid()).stats().expense()).isZero();
        say("tạo dự án Học tập");
        var t=book.save(uid(),null,new PersonalItemInput("TASK","Bài tập","[ ] Nộp bài",null,only("PROJECT").id(),null,1,null,null,null));
        assertThatThrownBy(()->book.change(uid(),t.id(),0,"DONE",0)).hasMessageContaining("chưa xong");
        assertThat(book.toggle(uid(),t.id(),0,0).detail()).isEqualTo("[x] Nộp bài");
        assertThat(book.change(uid(),t.id(),1,"DONE",0).stage()).isEqualTo("DONE");
    }
    @Test void memoryUpdateAndForget() {
        say("nhớ giúp tôi món yêu thích là phở");
        assertThat(say("cập nhật bộ nhớ món yêu thích thành cơm tấm")).contains("cơm tấm");
        say("quên thông tin món yêu thích");
        say("đồng ý");
        assertThat(book.view(uid()).items()).isEmpty();
    }
    @Test void dataEntryAcrossChannels() {
        say("mục tiêu Du lịch 6tr trong 3 tháng");
        say("góp 500k vào quỹ Du lịch");
        clock.advance(Duration.ofMinutes(6));
        assertThat(say("đồng ý")).contains("hết hạn");
        assertThat(only("GOAL").progress()).isZero();
        say("góp 500k vào quỹ Du lịch");
        var confirm=IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An","đồng ý").withSourceId("test-payment-01");
        service.handle(confirm);service.handle(confirm);
        assertThat(only("GOAL").progress()).isEqualTo(500000);
        assertThat(book.events(uid(),only("GOAL").id())).hasSize(1);
    }
    @Test void pdfAndSpreadsheet() throws Exception {
        var stream=new ByteArrayOutputStream();
        try(var zip=new ZipOutputStream(stream)){
            zip.putNextEntry(new ZipEntry("xl/sharedStrings.xml"));
            zip.write("<sst><si><t>Tiền điện</t></si></sst>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("xl/worksheets/sheet1.xml"));
            zip.write("<sheet><row><c t=\"s\"><v>0</v></c><c><v>250000</v></c></row></sheet>".getBytes(StandardCharsets.UTF_8));
        }
        assertThat(DocumentTextExtractor.extract("invoice.xlsx",stream.toByteArray())).contains("Tiền điện","250000");
        stream.reset();
        try(var pdf=new org.apache.pdfbox.pdmodel.PDDocument()) {
            var page=new org.apache.pdfbox.pdmodel.PDPage();
            pdf.addPage(page);
            try(var pen=new org.apache.pdfbox.pdmodel.PDPageContentStream(pdf,page)) {
                pen.beginText();
                pen.setFont(new org.apache.pdfbox.pdmodel.font.PDType1Font(org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.HELVETICA),12);
                pen.newLineAtOffset(30,720);
                pen.showText("Sample report");
                pen.endText();
            }
            pdf.save(stream);
        }
        assertThat(DocumentTextExtractor.extract("report.pdf",stream.toByteArray())).contains("Sample report");
        assertThatThrownBy(()->DocumentTextExtractor.extract("x.csv",new byte[1800001])).isInstanceOf(ApiException.class);
    }
    @Test void roadmapExamples() {
        assertThat(say("người yêu tôi tên Linh")).contains("Linh");
        assertThat(say("người yêu tôi là ai?")).contains("Linh");
        assertThat(say("tôi thích uống bạc xỉu")).contains("Sở thích");
        assertThat(say("tôi hay thích uống gì?")).contains("bạc xỉu");
        assertThat(say("tôi muốn mua MacBook 30tr trong 6 tháng")).contains("5.000.000 đ/tháng");
        assertThat(say("mỗi tháng ngày 15 tôi đóng tiền mạng 250k")).contains("250.000 đ");
        assertThat(book.view(uid()).stats().expense()).isZero();
    }
    @Test void connectedQuestions() {
        say("người yêu tôi tên Linh");
        say("sinh nhật Linh 20/12");
        assertThat(say("sinh nhật người yêu tôi còn bao nhiêu ngày?")).contains("4 ngày");
        say("tôi thường nhận lương ngày 10");
        assertThat(say("bao giờ tôi nhận lương?")).contains("10/01/2027");
        say("thêm thói quen tập gym");
        say("hôm nay tôi đã tập gym");
        assertThat(say("tuần này tôi nghỉ tập gym mấy hôm?")).contains("chưa đánh dấu 0 ngày");
        say("mục tiêu xe 30tr trong 6 tháng");
        say("góp thêm 1tr");
        say("đồng ý");
        assertThat(say("tiến độ quỹ xe")).contains("1.000.000 đ");
    }
    @Test void officeText() throws Exception {
        var stream=new ByteArrayOutputStream();
        try(var zip=new ZipOutputStream(stream)){
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<doc><p><t>Hợp đồng</t></p></doc>".getBytes(StandardCharsets.UTF_8));
        }
        assertThat(DocumentTextExtractor.extract("contract.docx",stream.toByteArray())).contains("Hợp đồng");
    }
}
