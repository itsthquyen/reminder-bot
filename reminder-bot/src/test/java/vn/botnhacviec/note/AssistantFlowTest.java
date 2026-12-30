package vn.botnhacviec.note;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.note.domain.Note;
import vn.botnhacviec.note.dto.NoteView;
import vn.botnhacviec.note.repository.NoteRepository;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FakeClaude;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.user.repository.ChannelAccountRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/** Trợ lý cá nhân: ghi chú chữ/ảnh, mã hóa, tìm từ khóa, hỏi đáp bằng AI (giả lập). */
class AssistantFlowTest extends FlowTestBase {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x10, 1, 2, 3, 4, 5, 6, 7, 8};

    @Autowired ConversationService conversation;
    @Autowired NoteRepository noteRepo;
    @Autowired NoteService notes;
    @Autowired ReminderRepository reminders;
    @Autowired ChannelAccountRepository accounts;
    @Autowired FakeChannelAdapter tg;
    @Autowired FakeClaude ai;
    @Autowired MutableClock clock;

    private String chat;

    @BeforeEach
    void setUp() {
        clock.set(Instant.parse("2026-12-15T03:00:00Z"));
        ai.reset();
        chat = String.valueOf(ThreadLocalRandom.current().nextLong(1_000_000, 1_000_000_000));
    }

    @AfterEach
    void tearDown() {
        ai.reset();
    }

    private void say(String text) {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Minh", text));
    }

    private void sendPhoto(String ref, byte[] bytes, String caption) {
        tg.photoStore.put(ref, bytes);
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Minh", caption).withPhoto(ref));
    }

    private String last() {
        return tg.last(chat).text();
    }

    private long idFrom(String text, String prefix) {
        Matcher m = Pattern.compile(Pattern.quote(prefix) + "(\\d+)").matcher(text);
        assertThat(m.find()).as("không thấy '" + prefix + "' trong: " + text).isTrue();
        return Long.parseLong(m.group(1));
    }

    /** Chờ tin (gửi ở luồng khác) có chứa đoạn chữ. */
    private String awaitText(String contains) throws InterruptedException {
        for (int i = 0; i < 50; i++) {
            for (OutgoingMessage m : tg.to(chat)) {
                if (m.text().contains(contains)) {
                    return m.text();
                }
            }
            Thread.sleep(100);
        }
        throw new AssertionError("Không thấy tin chứa: " + contains + " — các tin: " + tg.to(chat));
    }

    private Long userId() {
        return accounts.findByChannelAndExternalUserId(Channel.TELEGRAM, chat).orElseThrow().getUserId();
    }

    // ------------------------------------------------------------------ không có AI

    @Test
    void canSwitchBetweenPersonAndFieldWithoutMixingSimilarNames() {
        say("ghi vào sổ tay Email Lan là lan@example.org");
        say("thêm vào mục ghi chú SĐT Lan 0900000001");
        say("tạo một bản note Email Lan Anh là lananh@example.org");
        say("note nhanh SĐT Lan Anh 0900000002");
        say("ghi: Email Nam là nam@example.org");
        say("ghi: SĐT Nam 0900000003");
        say("Email Lan là gì?");
        assertThat(last()).contains("lan@example.org").doesNotContain("lananh@example.org");
        say("Còn số điện thoại?");
        assertThat(last()).contains("0900000001").doesNotContain("0900000002");
        say("Còn Nam?");
        assertThat(last()).contains("0900000003");
        say("Email của bạn ấy là gì?");
        assertThat(last()).contains("nam@example.org");
        say("Còn Lan Anh thì sao?");
        assertThat(last()).contains("lananh@example.org").doesNotContain("lan@example.org");
        assertThat(notes.count(userId())).isEqualTo(6);
    }

    @Test
    void newSearchPhrasingsAndNewestNotesDoNotCreateExtraRows() {
        say("chép lại vào ghi chú Deadline dự án Vừng là 17h thứ Sáu");
        say("lưu giúp mình vào sổ tay Mã chuyến bay đi Huế là DEMO-713");
        say("thêm vào ghi chú Ý tưởng cuối tuần đi cắm trại");
        say("ghi chú nào có nhắc đến hạn chót project Vừng?");
        assertThat(last()).contains("17h thứ Sáu");
        say("trước đây mình đã lưu gì về số hiệu chuyến bay Huế?");
        assertThat(last()).contains("DEMO-713");
        say("bot ơi, cho mình coi lại note về idea cuối tuần nhé");
        assertThat(last()).contains("cắm trại");
        say("xem 2 ghi chú gần nhất");
        assertThat(last()).contains("DEMO-713");
        say("đọc lại ghi chú thứ nhất");
        assertThat(last()).contains("cắm trại");
        assertThat(notes.count(userId())).isEqualTo(3);
        assertThat(reminders.findAll()).noneMatch(r->r.getUserId().equals(userId()));
    }

    @Test
    void namesAndPhotosInsideTextArePreserved() {
        say("Ghi: email Nhi là nhi@example.org");
        say("Ghi: email Như là nhu@example.org");
        say("tìm trong ghi chú mail Nhi");
        assertThat(last()).contains("nhi@example.org").doesNotContain("nhu@example.org");
        say("ghi: Link album ảnh cưới https://example.org/Album?event=ABC");
        say("tìm ghi chú về link album ảnh cưới");
        assertThat(last()).contains("https://example.org/Album?event=ABC");
        say("ghi: Tiền nhà tháng 12 đã thanh toán");
        say("tìm ghi chú về tiền nhà");
        assertThat(last()).contains("đã thanh toán");
        say("tổng chi hôm nay");
        assertThat(last()).contains("Tổng chi 0 đ");
    }

    @Test
    void tagsAreExactAndPrivateFieldsAreNotSentToAi() {
        say("ghi: #Travel Vé tàu đi Huế");
        say("ghi: #TravelTips Cẩm nang du lịch");
        say("ghi: Travel không gắn thẻ");
        say("lọc ghi chú #travel");
        assertThat(last()).contains("Tìm thấy 1 ghi chú","Vé tàu đi Huế");
        say("ghi: SĐT Nam 0900000001");
        say("ghi: SĐT Nam 0900000002");
        ai.enabled=true;
        say("ghi chú mới nhất");
        assertThat(last()).contains("ẩn nội dung").doesNotContain("0900000002");
        say("Số liên hệ Nam là gì?");
        assertThat(last()).contains("0900000002").doesNotContain("0900000001");
        assertThat(ai.knowledgeSeen).isEmpty();
    }

    @Test
    void naturalNoteCommandsRespectThePayload() {
        String body="Danh sách đi chợ\n- Cà phê 75k\n- Sữa 40k\n- Gọi Lan lúc 8h";
        say("bot ơi, ghi chú lại "+body);
        long id=idFrom(last(),"Đã lưu ghi chú #");
        assertThat(notes.find(userId(),id).orElseThrow().content()).isEqualTo(body);
        say("cho mình xem ghi chú về checklist đi chợ");
        assertThat(last()).contains(body);
        say("tổng chi hôm nay");
        assertThat(last()).contains("Tổng chi 0 đ");
        say("note lại giúp mình link lớp tiếng Anh https://example.org/EN?group=A&lang=vi");
        say("đọc lại ghi chú đường dẫn lớp tiếng Anh");
        assertThat(last()).contains("https://example.org/EN?group=A&lang=vi");
        say("ghi: Nhắc tôi mai 9h mang tài liệu");
        say("ghi chú mới nhất");
        assertThat(last()).contains("Nhắc tôi mai 9h mang tài liệu");
        assertThat(notes.count(userId())).isEqualTo(3);
        assertThat(reminders.findAll()).noneMatch(r->r.getUserId().equals(userId()));
    }

    @Test
    void looksUpBySubjectAndFollowsTheLastField() {
        say("lưu hộ tôi email Lan là lan@example.org");
        say("lưu giùm tui email Nam là nam@example.org");
        say("ghi nhanh SĐT Lan 0900000001");
        say("ghi chú lại SĐT Nam 0900000002");
        say("tìm ghi chú về mail Lan");
        assertThat(last()).contains("lan@example.org").doesNotContain("0900000001","nam@example.org");
        say("còn Nam thì sao?");
        assertThat(last()).contains("nam@example.org").doesNotContain("0900000002","lan@example.org");
        say("cho mình xem ghi chú số liên hệ Lan");
        assertThat(last()).contains("0900000001");
        say("còn Nam thì sao?");
        assertThat(last()).contains("0900000002");
        say("tìm ghi chú email Minh");
        assertThat(last()).contains("không thấy").doesNotContain("@example.org");
        assertThat(notes.count(userId())).isEqualTo(4);
    }

    @Test
    void dateAndDisplayedPositionAreScopedToTheOwner() {
        say("ghi nhanh Hộ chiếu trong két xanh");
        long id=idFrom(last(),"Đã lưu ghi chú #");
        clock.advance(java.time.Duration.ofDays(1));
        say("ghi chú lại ý tưởng dự án Sen bản đỏ");
        say("ghi chú lại ý tưởng dự án Sen bản xanh");
        say("hôm qua tôi đã lưu gì?");
        assertThat(last()).contains("Hộ chiếu trong két xanh").doesNotContain("dự án Sen");
        say("xem ghi chú ngày 15/12/2026");
        assertThat(last()).contains("Hộ chiếu trong két xanh").doesNotContain("dự án Sen");
        say("ghi chú tháng 11");
        assertThat(last()).contains("không thấy");
        say("tìm ghi chú về idea dự án Sen hôm nay");
        assertThat(last()).contains("bản đỏ");
        say("đọc lại ghi chú thứ hai");
        assertThat(last()).contains("bản đỏ");
        say("tìm ghi chú về dự án Sen mới nhất");
        assertThat(last()).contains("bản xanh");
        say("xem ghi chú #"+id);
        assertThat(last()).contains("két xanh");
        String other=chat+"7";
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM,other,other,true,"An","xem ghi chú #"+id));
        assertThat(tg.last(other).text()).doesNotContain("két xanh");
        assertThat(notes.count(userId())).isEqualTo(3);
    }

    @Test
    void locationQueriesAreNotTransactionsOrNewNotes() {
        say("Mình vừa cất hộ chiếu trong ngăn kéo màu xanh");
        assertThat(last()).contains("Đã lưu ghi chú");
        say("Passport mình cất ở đâu?");
        assertThat(last()).contains("ngăn kéo màu xanh");
        say("lưu lại giùm mình mã vận đơn Shopee VN-123");
        say("tìm ghi chú mã vận chuyển Shopee");
        assertThat(last()).contains("VN-123");
        say("Mã vận đơn Shopee bao nhiêu?");
        assertThat(last()).contains("VN-123").doesNotContain("Tổng chi");
        say("đừng lưu lại mã mới VN-234");
        say("ghi chú mới nhất là gì?");
        assertThat(last()).contains("VN-123");
        assertThat(notes.count(userId())).isEqualTo(2);
    }

    @Test
    void photoLookupAndExplicitSearchStayLocal() {
        sendPhoto("bill-"+chat,JPEG,"vé tàu Đà Nẵng");
        say("ghi: vé tàu Đà Nẵng bản chữ");
        ai.enabled=true;
        say("tìm ghi chú ảnh vé tàu Đà Nẵng");
        assertThat(tg.photosTo(chat)).hasSize(1);
        assertThat(last()).doesNotContain("bản chữ");
        assertThat(ai.knowledgeSeen).isEmpty();
    }

    @Test
    void textNoteIsEncryptedAndFoundByKeywordsWithoutAi() {
        say("ghi: mật khẩu wifi nhà Nam là 12345678");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        Note raw = noteRepo.findById(id).orElseThrow();
        assertThat(raw.getContentEnc()).doesNotContain("12345678").doesNotContain("wifi");

        say("/tim wifi nha nam");
        assertThat(last()).contains("Tìm thấy 1 ghi chú").contains("12345678");

        say("wifi nhà Nam");            // không có thời gian → trợ lý tìm giúp
        assertThat(last()).contains("12345678");
        say("pass mạng nhà Nam là gì?"); // câu hỏi, không có AI → tìm từ khóa
        assertThat(last()).contains("12345678");

        say("số điện thoại bác sĩ Lan?");
        assertThat(last()).contains("không thấy bạn lưu");
        say("lung tung beng");
        assertThat(last()).contains("chưa thấy thời gian");
        say("xin chào");
        assertThat(last()).contains("Chào bạn");
    }

    @Test
    void latestPhotoWithoutAi() {
        say("ảnh đó");
        assertThat(last()).contains("chưa lưu ảnh");
        sendPhoto("old-" + chat, JPEG, "");
        sendPhoto("document:" + chat, new byte[]{(byte) 137,'P','N','G',13,10,26,10}, "");
        assertThat(last()).contains("Đã lưu ảnh");
        say("ghi: việc khác");
        say("ảnh đó");
        assertThat(tg.photosTo(chat).getLast().ref()).isEqualTo("document:" + chat);
        sendPhoto("document:fake", "invalid".getBytes(), "");
        assertThat(last()).contains("không nhận ra định dạng");
    }

    @Test
    void photoWithoutAiKeepsCaptionAndIsResent() {
        sendPhoto("cccd-" + chat, JPEG, "cccd của mình");
        long id = idFrom(last(), "Đã lưu ảnh #");
        assertThat(last()).contains("(cccd của mình)");

        say("/tim cccd");
        assertThat(tg.photosTo(chat)).hasSize(1);
        assertThat(tg.photosTo(chat).getFirst().ref()).isEqualTo("cccd-" + chat);
        assertThat(tg.photosTo(chat).getFirst().caption()).contains("#" + id);
    }

    @Test
    void listAndDeletePermanently() throws Exception {
        say("ghi: biển số xe 29A-12345");
        sendPhoto("p-" + chat, JPEG, "giấy đăng ký xe");
        long photoId = idFrom(last(), "Đã lưu ảnh #");
        String path = noteRepo.findById(photoId).orElseThrow().getMediaPath();
        assertThat(Files.exists(Path.of(path))).isTrue();

        say("/ghichu");
        assertThat(last()).contains("Ghi chú của bạn (2)", "📸 #" + photoId);
        assertThat(last()).contains("biển số xe");

        say("/xoaghichu " + photoId);
        assertThat(last()).contains("ảnh #" + photoId);
        assertThat(Files.exists(Path.of(path))).isTrue();
        pressDelete(chat, tg.last(chat).buttons().getFirst().getFirst().data());
        assertThat(tg.acksTo(chat).getLast().append()).contains("Đã xóa vĩnh viễn ghi chú #" + photoId);
        assertThat(noteRepo.findById(photoId)).isEmpty();
        assertThat(Files.exists(Path.of(path))).isFalse();
        say("/xoaghichu " + photoId);
        assertThat(last()).contains("Không có ghi chú #" + photoId);
    }

    @Test
    void photoBackupIsEncryptedOnDisk() throws Exception {
        byte[] original = new byte[200];
        ThreadLocalRandom.current().nextBytes(original);
        original[0] = (byte) 0xFF;
        original[1] = (byte) 0xD8;
        sendPhoto("enc-" + chat, original, "ảnh bí mật");
        long id = idFrom(last(), "Đã lưu ảnh #");
        byte[] onDisk = Files.readAllBytes(Path.of(noteRepo.findById(id).orElseThrow().getMediaPath()));
        assertThat(onDisk).isNotEqualTo(original);
        NoteView v = notes.find(userId(), id).orElseThrow();
        assertThat(notes.readBackup(v)).hasValue(original);
    }

    // ------------------------------------------------------------------ có AI (giả lập)

    @Test
    void aiReadsPhotoAndAnswersWithThePhoto() throws Exception {
        ai.enabled = true;
        sendPhoto("bill-" + chat, JPEG, "hóa đơn điện");
        // Ảnh được đọc ở luồng khác, nên lúc này tin cuối cùng có thể đã là nội dung ảnh
        String saved = awaitText("Đã lưu ảnh #");
        long id = idFrom(saved, "Đã lưu ảnh #");
        assertThat(saved).contains("đang đọc nội dung ảnh");
        assertThat(awaitText("🔍 Ảnh #" + id)).contains("486.000đ");

        ai.answerer = k -> "Tiền điện tháng 11 là 486.000đ (ghi chú #" + id + ").\n[ANH:#" + id + "]\n[ANH:#999999999]";
        say("tiền điện tháng 11 bao nhiêu?");
        assertThat(last()).contains("486.000đ").doesNotContain("[ANH");
        assertThat(tg.photosTo(chat)).hasSize(1); // ảnh của người khác / không tồn tại bị bỏ qua
        assertThat(tg.photosTo(chat).getFirst().ref()).isEqualTo("bill-" + chat);
        assertThat(ai.knowledgeSeen.getLast()).contains("#" + id).contains("nội dung ảnh: Hóa đơn tiền điện");
    }

    @Test
    void aiSeesRemindersAndNotesButNotOtherUsersData() {
        ai.enabled = true;
        say("nhắc tôi mai 9h họp nhóm");
        say("ghi: sinh nhật mẹ ngày 20/3");
        say("ghi: mã cửa nhà 4321");
        say("bạn biết gì về việc của mình?");
        String k = ai.knowledgeSeen.getLast();
        assertThat(k).contains("Họp nhóm").contains("sinh nhật mẹ ngày 20/3").contains("mã cửa nhà 4321");

        String other = chat + "9";
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, other, other, true, "X", "có gì không?"));
        assertThat(ai.knowledgeSeen.getLast()).doesNotContain("mã cửa nhà 4321").doesNotContain("Họp nhóm");
    }

    @Test
    void aiFailureFallsBackToKeywordSearch() {
        say("ghi: mật khẩu wifi là abcdef");
        ai.enabled = true;
        ai.answerer = k -> {
            throw new RuntimeException("API lỗi");
        };
        say("mật khẩu wifi là gì?");
        assertThat(last()).contains("abcdef");
    }

    // ------------------------------------------------------------------ phân biệt câu hỏi và nhắc việc

    private void pressDelete(String who, String data) {
        conversation.handle(IncomingMessage.callback(Channel.TELEGRAM, who, who, "Minh", "cb", data, "1", "Xóa?"));
    }

    @Test
    void noteButtonsCheckOwnerCancelAndExpiration() {
        say("ghi: việc riêng");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        say("xóa đi");
        var buttons = tg.last(chat).buttons().getFirst();
        assertThat(buttons).extracting(OutgoingMessage.Button::label).containsExactly("🗑️ Xác nhận xóa", "❌ Hủy");
        String yes = buttons.getFirst().data();
        pressDelete(chat + "8", yes);
        assertThat(notes.find(userId(), id)).isPresent();
        pressDelete(chat, buttons.getLast().data());
        assertThat(tg.acksTo(chat).getLast().append()).contains("giữ nguyên");
        pressDelete(chat, yes);
        assertThat(notes.find(userId(), id)).isPresent();
        say("/xoaghichu " + id);
        String expired = tg.last(chat).buttons().getFirst().getFirst().data();
        clock.advance(java.time.Duration.ofMinutes(5));
        pressDelete(chat, expired);
        assertThat(notes.find(userId(), id)).isPresent();
        say("tìm việc riêng");
        say("xóa đi");
        pressDelete(chat, tg.last(chat).buttons().getFirst().getFirst().data());
        assertThat(notes.find(userId(), id)).isEmpty();
    }

    @Test
    void deleteNeedsConfirmationAndConsumesItOnce() {
        say("mk PW là DemoOnly");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        say("xóa cái vừa lưu");
        assertThat(last()).contains("#" + id, "xác nhận xóa").doesNotContain("DemoOnly");
        say("ok");
        assertThat(notes.find(userId(), id)).isPresent();
        String other = chat + "2";
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, other, other, true, "Lan", "xác nhận xóa"));
        assertThat(notes.find(userId(), id)).isPresent();
        say("xac nhan xoa");
        assertThat(notes.find(userId(), id)).isEmpty();
        say("xác nhận xóa");
        assertThat(last()).contains("chưa xóa gì");
    }

    @Test
    void cancelledExpiredOrChangedNoteIsNotDeleted() {
        say("ghi: mã cửa là 1234");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        say("xóa đi");
        say("hủy");
        say("xác nhận xóa");
        assertThat(notes.find(userId(), id)).isPresent();
        say("tìm mã cửa");
        say("xoa di");
        clock.advance(java.time.Duration.ofMinutes(6));
        say("xác nhận xóa");
        assertThat(notes.find(userId(), id)).isPresent();
        say("tìm mã cửa");
        say("xóa đi");
        notes.updateContent(userId(), id, "mã cửa là 5678");
        say("xác nhận xóa");
        assertThat(last()).contains("đã thay đổi");
        assertThat(notes.find(userId(), id)).isPresent();
    }

    @Test
    void deleteSelectionOnlyAsksBeforeRemovingPhoto() throws Exception {
        say("ghi: vé tàu");
        sendPhoto("img-" + chat, JPEG, "vé xe");
        long id = idFrom(last(), "Đã lưu ảnh #");
        var path = Path.of(noteRepo.findById(id).orElseThrow().getMediaPath());
        say("tìm vé");
        assertThat(tg.to(chat).reversed().get(1).text()).contains("Tìm thấy 2");
        say("xóa đi");
        assertThat(last()).contains("Chọn một mã");
        say("#" + id);
        assertThat(last()).contains("ảnh #" + id, "bản sao lưu", "xác nhận xóa");
        assertThat(Files.exists(path)).isTrue();
        say("xác nhận xóa");
        assertThat(Files.exists(path)).isFalse();
        assertThat(notes.count(userId())).isOne();
    }

    @Test
    void changingTopicInvalidatesConfirmationAndNewReminderNeedsItsOwn() {
        say("ghi: việc A");
        say("xóa đi");
        say("nhắc tôi mai 8h họp");
        say("xác nhận xóa");
        assertThat(notes.count(userId())).isOne();
        say("nhắc tôi mai 10h đi học");
        say("xóa đi");
        assertThat(last()).contains("10:00", "xác nhận xóa");
        say("xác nhận xóa");
        assertThat(last()).contains("Đã hủy lịch nhắc");
        say("/list");
        assertThat(last()).contains("08:00").doesNotContain("10:00");
    }

    private void learn(String pair) {
        say("học: " + pair);
        assertThat(last()).contains("Chỉ lưu mẫu");
        pressDelete(chat, tg.last(chat).buttons().getFirst().getFirst().data());
        assertThat(tg.acksTo(chat).getLast().append()).contains("Đã học mẫu");
    }

    @Test
    void teachUnrecognizedMessageWithButton() {
        say("chạy deadline");
        var teach = tg.last(chat).buttons().stream().flatMap(java.util.List::stream).filter(b -> b.label().contains("Dạy câu này")).findFirst().orElseThrow();
        pressDelete(chat, teach.data());
        say("nhắc tôi mai 9h làm báo cáo");
        assertThat(last()).contains("Chỉ lưu mẫu", "chạy deadline");
        assertThat(reminders.findAll()).noneMatch(r -> r.getUserId().equals(userId()));
        pressDelete(chat, tg.last(chat).buttons().getFirst().getFirst().data());
        say("chay deadline");
        assertThat(last()).contains("Đã đặt nhắc", "09:00", "báo cáo");
    }

    @Test
    void trainAndDryRunDoNotCreateActualReminder() {
        learn("đi gym = nhắc tôi mỗi tối 7h tập gym");
        say("/thu DI GYM");
        assertThat(last()).contains("19:00", "tập gym");
        assertThat(reminders.findAll()).noneMatch(r -> r.getUserId().equals(userId()));
        say("Đi gym");
        assertThat(last()).contains("Đã đặt nhắc", "19:00", "Lặp lại");
        assertThat(tg.last(chat).buttons().getFirst()).hasSize(2);
    }

    @Test
    void variableLessonPreservesValueAndWorksWithSearchAndForget() {
        learn("đỗ xe {x} = ghi: xe mình để ở {x}");
        say("do xe B2-Đông");
        assertThat(notes.all(userId()).getFirst().content()).isEqualTo("xe mình để ở B2-Đông");
        learn("xe đâu = tìm xe");
        say("xe đâu");
        assertThat(last()).contains("B2-Đông");
        say("/dahoc");
        long id = idFrom(last(), "#");
        say("/quen " + id);
        assertThat(last()).contains("Quên mẫu");
        pressDelete(chat, tg.last(chat).buttons().getFirst().getFirst().data());
        say("/dahoc");
        assertThat(last()).contains("đỗ xe").doesNotContain("xe đâu");
        assertThat(notes.count(userId())).isOne();
    }

    @Test
    void lessonMustBeConfirmedByOwnerAndCanBeReplaced() {
        say("/hoc cafe = nhắc tôi mai 8h gặp An");
        var choices = tg.last(chat).buttons().getFirst();
        String other = chat + "9";
        pressDelete(other, choices.getFirst().data());
        assertThat(tg.acksTo(other).getLast().append()).contains("không còn hiệu lực");
        pressDelete(chat, choices.getLast().data());
        say("/dahoc");
        assertThat(last()).contains("Chưa có mẫu");
        learn("cafe = nhắc tôi mai 8h gặp An");
        learn("CAFE = nhắc tôi mai 10h gặp An");
        say("/thu cafe");
        assertThat(last()).contains("10:00").doesNotContain("08:00");
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, other, other, true, "Lan", "/thu cafe"));
        assertThat(tg.last(other).text()).contains("Chưa có mẫu khớp");
        say("/dahoc");
        assertThat(last()).contains("(1)");
    }

    @Test
    void lessonCannotRunCommandsOrLearnWithoutConsent() {
        say("học: dọn nhà = /xoa 1");
        assertThat(tg.last(chat).buttons()).isEmpty();
        say("học: dọn nhà = xác nhận xóa");
        assertThat(tg.last(chat).buttons()).isEmpty();
        say("học: bí mật = ghi: mật khẩu là DemoOnly");
        assertThat(last()).doesNotContain("DemoOnly");
        say("học: gọi bố = nhắc tôi mai 9h gọi bố");
        var yes = tg.last(chat).buttons().getFirst().getFirst().data();
        clock.advance(java.time.Duration.ofMinutes(6));
        pressDelete(chat, yes);
        say("/dahoc");
        assertThat(last()).contains("Chưa có mẫu");
    }

    @Test
    void itemActionsUseOriginalNoteEvenAfterOtherMessages() {
        say("ghi: màu là xanh");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        var buttons = tg.last(chat).buttons().getFirst();
        assertThat(buttons).extracting(OutgoingMessage.Button::label).containsExactly("✏️ Sửa", "🗑️ Xóa");
        say("ghi: màu là vàng");
        pressDelete(chat, buttons.getFirst().data());
        assertThat(last()).contains("#" + id);
        say("đỏ");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("màu là đỏ");
        say("/tim màu");
        var hit = tg.to(chat).stream().filter(m -> m.text().contains("màu là đỏ")).findFirst().orElseThrow();
        pressDelete(chat, hit.buttons().getFirst().getLast().data());
        assertThat(last()).contains("xác nhận xóa", "#" + id);
        assertThat(notes.count(userId())).isEqualTo(2);
        pressDelete(chat, tg.last(chat).buttons().getFirst().getFirst().data());
        assertThat(notes.find(userId(), id)).isEmpty();
        pressDelete(chat, buttons.getFirst().data());
        assertThat(last()).contains("không còn");
        assertThat(notes.count(userId())).isOne();
    }

    @Test
    void moreNotesHaveActions() {
        for (int i = 0; i < 11; i++) say("ghi: mục " + i);
        say("/ghichu");
        assertThat(last()).contains("(11)", "mục 10", "mục 1").doesNotContain("mục 0");
        pressDelete(chat, tg.last(chat).buttons().getLast().getFirst().data());
        assertThat(last()).contains("mục 0");
        assertThat(tg.last(chat).buttons().getFirst()).hasSize(2);
    }

    @Test
    void contextualCorrectionKeepsLabelIdAndEncryption() {
        say("mk PW là DemoOld");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        say("sửa lại");
        assertThat(last()).contains("#" + id, "thành gì");
        say("DemoNew!123");
        assertThat(last()).contains("Đã sửa ghi chú #" + id).doesNotContain("DemoNew");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("mk PW là DemoNew!123");
        assertThat(noteRepo.findById(id).orElseThrow().getContentEnc()).doesNotContain("DemoNew");
        say("mk PW là gì?");
        assertThat(last()).contains("DemoNew").doesNotContain("DemoOld");
        say("sua lai thanh NewValue");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("mk PW là NewValue");
        assertThat(notes.count(userId())).isOne();
    }

    @Test
    void selectAndCancelWithoutEditingAnotherNote() {
        say("xe mình để tầng B2");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        say("đổi thành B3");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("xe mình để tầng B3");
        say("ghi: xe của Nam ở A1");
        say("tìm xe");
        say("sửa lại");
        assertThat(last()).contains("ghi chú nào");
        say("#" + id);
        assertThat(last()).contains("thành gì");
        say("hủy");
        assertThat(last()).contains("giữ nguyên");
        say("xem ghi chú");
        say("sửa #" + id + " thành tầng B4");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("xe mình để tầng B4");
        assertThat(notes.count(userId())).isEqualTo(2);
    }

    @Test
    void noteUpdatedOnWebIsNotOverwrittenByAnOldChatEdit() {
        say("ghi: địa chỉ là nhà A");
        long id=idFrom(last(),"Đã lưu ghi chú #");
        assertThat(notes.updateContent(userId(),id,"địa chỉ là nhà B")).isTrue();
        say("sửa lại thành nhà C");
        assertThat(last()).contains("thay đổi");
        assertThat(notes.find(userId(),id).orElseThrow().content()).contains("nhà B");
    }

    @Test
    void renameCaptionByIdWithNoRecentContext() {
        sendPhoto("img-"+chat,JPEG,"ảnh cũ");
        long id=notes.latestPhoto(userId()).orElseThrow().id();
        say("quên ngữ cảnh");
        say("sửa #"+id+" thành ăn đêm bún dọc mùng");
        assertThat(notes.find(userId(),id).orElseThrow().content()).isEqualTo("ăn đêm bún dọc mùng");
    }

    @Test
    void privateContextExpiresAndDoesNotCrossUsers() {
        say("ghi: mã cửa là 1234");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        String other = chat + "1";
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, other, other, true, "Lan", "sửa lại thành 5678"));
        assertThat(tg.last(other).text()).contains("chưa biết");
        clock.advance(java.time.Duration.ofMinutes(31));
        say("sửa lại thành 9999");
        assertThat(last()).contains("chưa biết");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("mã cửa là 1234");
    }

    @Test
    void pendingEditCanBeInterruptedByNewReminder() {
        say("ghi: địa chỉ là 12 đường A");
        long id = idFrom(last(), "Đã lưu ghi chú #");
        say("sửa lại");
        say("nhắc tôi mai 8h đi học");
        assertThat(last()).contains("Đã đặt nhắc");
        assertThat(notes.find(userId(), id).orElseThrow().content()).isEqualTo("địa chỉ là 12 đường A");
    }

    @Test
    void editCaptionDoesNotReplaceImage() {
        sendPhoto("img-" + chat, JPEG, "vé cũ");
        long id = idFrom(last(), "Đã lưu ảnh #");
        say("sửa lại thành vé tháng này");
        var photo = notes.find(userId(), id).orElseThrow();
        assertThat(photo.content()).isEqualTo("vé tháng này");
        assertThat(notes.readBackup(photo)).hasValue(JPEG);
    }

    @Test
    void changeOnlyTimeKeepsTomorrowAndContent() {
        say("nhắc tôi mai 8h họp nhóm");
        say("đổi sang 14h");
        assertThat(last()).contains("Đã sửa lịch", "14:00", "Họp nhóm");
        say("mai có việc gì?");
        assertThat(last()).contains("14:00").doesNotContain("08:00");
        assertThat(reminders.findAll().stream().filter(r -> r.getUserId().equals(userId()))).hasSize(1);
    }

    @Test
    void naturalNotesAndSearchKeepOriginalValues() {
        say("mk PW là DemoOnly!8h?X");
        assertThat(last()).contains("Đã lưu ghi chú").doesNotContain("DemoOnly");
        say("mật khẩu PW là gì");
        assertThat(last()).contains("DemoOnly!8h?X");
        say("pass nơi khác là gì?");
        assertThat(last()).doesNotContain("DemoOnly");
        say("sđt Lan là 0900000000");
        say("sđt Mai là 0900000001");
        say("so dien thoai lan la j");
        assertThat(last()).contains("0900000000").doesNotContain("0900000001");
        say("sdt Mai");
        assertThat(last()).contains("0900000001").doesNotContain("0900000000");
        say("xe mình để tầng B2");
        say("xe mình để đâu");
        assertThat(last()).contains("tầng B2");
        say("lưu giúp mình sinh nhật An 20/3");
        say("sn An ngày nào?");
        assertThat(last()).contains("20/3");
        assertThat(notes.all(userId())).hasSize(5);
        assertThat(reminders.findAll()).noneMatch(r -> r.getUserId().equals(userId()));
    }

    @Test
    void naturalScheduleAndAbbreviations() {
        say("nhắc t ngmai 9h họp nhóm");
        assertThat(last()).contains("Đã đặt nhắc");
        say("mai mấy giờ họp");
        assertThat(last()).contains("09:00", "Họp nhóm");
        say("mai có việc gì?");
        assertThat(last()).contains("09:00");
        say("nhắc tôi 30p nx nộp bt");
        assertThat(last()).contains("Đã đặt nhắc", "bài tập");
        say("đừng nhắc mai 8h họp");
        assertThat(reminders.findAll().stream().filter(r -> r.getUserId().equals(userId()))).hasSize(2);
    }

    @Test
    void passwordsStayOutOfAiContext() {
        ai.enabled = true;
        say("mật khẩu PW là SampleOnly123");
        say("mk pw la j");
        assertThat(last()).contains("SampleOnly123");
        say("mình đã lưu gì?");
        assertThat(ai.knowledgeSeen.getLast()).doesNotContain("SampleOnly123");
    }

    @Test
    void questionsDoNotCreateReminders() {
        say("mai mấy giờ họp?");
        say("mai mấy giờ họp");
        assertThat(reminders.findAll().stream().filter(r -> r.getUserId().equals(userId()))).isEmpty();

        say("nhắc tôi mai 8h hỏi giá bao nhiêu");
        assertThat(last()).contains("Đã đặt nhắc");
    }
}
