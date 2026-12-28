package vn.botnhacviec.planner;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.support.*;
import vn.botnhacviec.channel.*;
import vn.botnhacviec.calendarfeed.service.CalendarFeedService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.language.dto.Recurrence;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.planner.service.PlannerService;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.teamfund.service.TeamFundService;
import vn.botnhacviec.teampoll.service.TeamPollService;
import vn.botnhacviec.user.domain.Workspace;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.teamfund.constants.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import static org.assertj.core.api.Assertions.*;

class PlannerFlowTest extends FlowTestBase {
    @Autowired UserService users;
    @Autowired TeamService team;
    @Autowired TeamPollService polls;
    @Autowired TeamFundService funds;
    @Autowired PlannerService planner;
    @Autowired MutableClock clock;
    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter telegram;
    @Autowired CalendarFeedService feeds;
    @Autowired ReminderRepository reminders;
    @Autowired CryptoService crypto;
    @Autowired JdbcTemplate db;
    static final Instant NOW=Instant.parse("2026-12-16T03:00:00Z");
    UserContext a,b;
    Workspace ws;
    String prefix;
    String chat;
    long uid,other;

    UserContext user(String id) { return users.resolve(Channel.TELEGRAM,id,id,"An"); }

    @BeforeEach void setup() {
        clock.set(NOW);
        chat=UUID.randomUUID().toString();
        a=user(chat);
        b=user(UUID.randomUUID().toString());
        uid=a.user().getId();
        other=b.user().getId();
        ws=team.ensureGroup(Channel.TELEGRAM,"-"+chat,"Nhà",a.user());
        team.ensureGroup(Channel.TELEGRAM,"-"+chat,"Nhà",b.user());
        prefix="@"+ws.getId()+" ";
    }

    String say(UserContext u,String cmd) { return planner.answer(u,null,"chat"+u.user().getId(),"/plan "+cmd); }
    String say(String cmd) { return say(a,cmd); }
    String confirm(String preview) {
        assertThat(preview).startsWith("Xem trước");
        return preview.split("\n/plan ")[1];
    }
    String save(UserContext actor,String cmd) {
        String res=say(actor,confirm(say(actor,cmd)));
        assertThat(res).as(cmd).startsWith("Đã lưu");
        return res;
    }
    String save(String cmd) { return save(a,cmd); }
    long id(String msg) { return Long.parseLong(msg.substring(msg.lastIndexOf('#')+1)); }
    String telegram(String s) {
        bot.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",s).withSourceId(UUID.randomUUID().toString()));
        var last=telegram.last(chat);
        // Mã xác nhận nằm trong nút Lưu, viết lại thành dòng lệnh để thử cả đường gõ tay
        return last.text()+last.buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::data).filter(d->d.startsWith("plan:s:"))
                .map(d->"\n/plan lưu "+d.substring(d.lastIndexOf(':')+1)).collect(Collectors.joining());
    }

    private String plain(String text,boolean group) {
        if(!group) return telegram(text).split("\n/plan ")[0];
        String room="-"+chat;
        bot.handle(IncomingMessage.text(Channel.TELEGRAM,chat,room,false,"An","bot ơi "+text)
                .withGroup("Nhà",List.of()).withSourceId(UUID.randomUUID().toString()));
        return telegram.last(room).text();
    }

    @TestFactory Stream<DynamicTest> naturalVietnamese() throws Exception {
        var lines=java.nio.file.Files.readAllLines(java.nio.file.Path.of("src/test/resources/corpus/planner-chat.psv"));
        assertThat(lines).hasSize(50);
        return IntStream.rangeClosed(68,117).mapToObj(n->DynamicTest.dynamicTest("Vietnamese "+n,()->{
            setup();
            db.update("update app_user set display_name='Bình' where id=?",other);
            probe(n);
            boolean group=n>=108 && n<=113;
            String[] sample=lines.get(n-68).split("\\|");
            String result="";
            for(String turn:sample[0].split(" >> ")) result=plain(turn,group);
            assertThat(result).as("feature %d · %s",n,sample[0]).containsIgnoringCase(sample[1]);
            if(!Set.of(69,70,79,86,87,91,94,95,96,101,102,115,116).contains(n))
                assertThat(result).as("feature %d",n).startsWith("Xem trước");
            if(result.startsWith("Xem trước")) assertThat(plain("lưu",group)).as("feature %d",n).startsWith("Đã lưu");
        }));
    }

    @Test void sameFollowUpUsesTheRightActiveAction() {
        assertThat(telegram("Tìm giờ trống hôm nay trong 45 phút")).contains("10:01");
        assertThat(telegram("còn mai thì sao?")).contains("08:00","08:45");
        assertThat(telegram("Dòng tiền đến hôm nay")).contains("Ví mặc định");
        assertThat(telegram("còn mai thì sao?")).contains("Ví mặc định","17/12/2026");
        assertThat(telegram("dat coc 1tr cho nha tro")).contains("1000000");
        assertThat(telegram("đổi thành 800k")).contains("800000");
        assertThat(telegram("hủy")).containsIgnoringCase("hủy");
        assertThat(say("88")).doesNotContain("800000");
    }

    @Test void ambiguousNamesRequireAPickBeforeMoving() {
        long one=seedReminder(false,false);
        long two=seedReminder(false,false);
        assertThat(telegram("Dời lịch học sang mai 17h")).contains("Dời lịch nào");
        assertThat(telegram("cái thứ hai")).contains("17:00","Xem trước");
        assertThat(telegram("đồng ý!")).startsWith("Đã lưu");
        assertThat(reminders.findById(one).orElseThrow().getEventAt()).isEqualTo(NOW.plusSeconds(86400));
        assertThat(reminders.findById(two).orElseThrow().getEventAt()).isEqualTo(NOW.plusSeconds(111600));
    }

    @Test void returnedDepositUsesTheTrackedClaimWithoutCountingIncome() {
        assertThat(telegram("Đặt cọc 2 triệu cho nhà")).startsWith("Xem trước");
        assertThat(telegram("lưu")).startsWith("Đã lưu");
        assertThat(telegram("nhận lại tiền cọc nhà 500k")).contains("1500000");
        assertThat(telegram("lưu")).startsWith("Đã lưu");
        assertThat(say("88")).contains("1500000");
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=?",Long.class,uid)).isZero();
    }

    @Test void multiSlotReplyAndInterruptedConfirmation() {
        assertThat(telegram("Đặt lịch hẹn họp lớp")).contains("Ngày nào");
        assertThat(telegram("14h mai trong 1 tiếng")).contains("14:00","15:00","họp lớp");
        assertThat(telegram("đổi sang 16h")).contains("16:00","17:00");
        assertThat(telegram("lưu")).startsWith("Đã lưu");
        assertThat(reminders.findPersonal(uid,Reminder.Status.PENDING)).hasSize(1);
        assertThat(telegram("Đặt cọc 900k cho khách sạn")).startsWith("Xem trước");
        assertThat(telegram("Xem việc đang chờ")).doesNotContain("900000");
        telegram("lưu");
        assertThat(say("88")).doesNotContain("900000");
    }

    @Test void changingTopicsAndChoosingGroup() {
        String extra="-"+UUID.randomUUID();
        team.ensureGroup(Channel.TELEGRAM,extra,"Nhà mới",a.user());
        assertThat(telegram("Xem trước tiến độ nhóm")).contains("nhóm nào");
        assertThat(telegram("Nhà mới")).contains("đang làm 0");
        assertThat(telegram("Nhóm Nhà: xem bảng ca")).contains("Chưa có dữ liệu");
        assertThat(telegram("Đặt cọc cho khách sạn 1tr")).startsWith("Xem trước");
        assertThat(telegram("thôi khỏi")).containsIgnoringCase("hủy");
        assertThat(say("88")).doesNotContain("1000000");
    }

    @Test void actualChatWithCorrectionExpiryAndStalePreview() {
        assertThat(telegram("/plan ?")).contains("68 ","117 ");
        String first=telegram("Mai 9h gặp khách khoảng một tiếng");
        assertThat(first).contains("09:00","10:00");
        String second=telegram("/plan sửa|2|45");
        assertThat(second).contains("09:45");
        assertThat(telegram("/plan "+confirm(first))).contains("Chưa lưu");
        String saved=telegram("/plan "+confirm(second));
        assertThat(saved).startsWith("Đã lưu");
        assertThat(telegram("/plan "+confirm(second))).contains("Chưa lưu");
        assertThat(telegram("Mai rảnh lúc nào để làm báo cáo 90 phút?")).contains("09:45");
        String draft=confirm(say("hẹn|mai 13:00|30|x"));
        assertThat(say(b,draft)).contains("Chưa lưu");
        clock.set(NOW.plusSeconds(601));
        assertThat(say(draft)).contains("Chưa lưu");
        assertThat(reminders.findPersonal(uid,Reminder.Status.PENDING)).hasSize(1);
    }


    record Probe(String command,String expected) {}

    private long seedReminder(boolean repeating,boolean sent) {
        var time=NOW.plusSeconds(sent?-3600:86400);
        var r=new Reminder(a.personal().getId(),uid,a.account().getId(),"học",null,time,time,
                repeating?Recurrence.daily(LocalTime.of(10,0)):null,null,NOW);
        if(sent) r.markSent(NOW);
        return reminders.save(r).getId();
    }

    private long seedEntry(Long trip) {
        db.update("insert into spending_entry(user_id,trip_id,spent_on,label_enc,amount) values(?,?,?,?,?)",
                uid,trip,LocalDate.of(2026,12,16),crypto.encryptText("vé"),500000);
        return db.queryForObject("select max(id) from spending_entry where user_id=?",Long.class,uid);
    }

    private Probe probe(int n) {
        if(n==69 || n==73) seedReminder(false,false);
        if(n==79 || n==81 || n==82 || n==84 || n==85 || n==86 || n==87) save("78|gọi|10|1|mai|team");
        if(n==81) save("78|gửi");
        if(n==86) {
            save("85|gọi|30");
            clock.set(NOW.plusSeconds(1500));
            save("85|xong");
        }
        if(n==91) {
            long first=seedEntry(null),second=seedEntry(null),third=seedEntry(null);
            return new Probe("|hôm nay|"+first+","+second+","+third,"Giữ #"+first);
        }
        if(n==94) {
            db.update("insert into spending_trip(user_id,title_enc) values(?,?)",uid,crypto.encryptText("Đà Nẵng"));
            Long trip=db.queryForObject("select max(id) from spending_trip where user_id=?",Long.class,uid);
            seedEntry(trip);
        }
        if(n==99) save("98|gạo|1|1kg");
        if(n==101) save("100|xôi|2|nếp:200g");
        if(n==106 || n==107) {
            save(prefix+n+"|Mít|mời|"+uid);
            save(prefix+n+"|Mít|đồng ý");
        }
        if(n==109 || n==110) {
            save(prefix+"108|trực|mai 08:00|60|1");
            save(b,prefix+"108|trực|nhận");
            if(n==109) {
                save(prefix+"108|sau|mai 10:00|60|1");
                save(prefix+"108|sau|nhận");
            }
        }
        if(n==111 || n==112) polls.create(ws.getId(),uid,"Nơi họp",List.of("Đà Nẵng","Huế"));
        if(n==112) save(prefix+"111|B|đông nhất");
        if(n==113) funds.create(ws.getId(),uid,"Quỹ",0,null,LocalDate.of(2026,12,16));
        if(n==116) save(prefix+"108|trực|mai 08:00|60|1");
        return switch(n) {
            case 68 -> new Probe("|mai 09:00|45|họp","09:45");
            case 69 -> new Probe("|mai 09:15|60","Trùng lịch");
            case 70 -> new Probe("|mai|90","08:00–09:30");
            case 71 -> new Probe("|"+seedReminder(false,false)+"|15","đệm 15");
            case 72 -> new Probe("|"+seedReminder(false,false)+"|mai 14:00","14:00");
            case 73 -> new Probe("|mai|+2","2026-12-18");
            case 74 -> new Probe("|"+seedReminder(true,false)+"|11:00","11:00");
            case 75 -> new Probe("|mai|20:00-06:00,-|2","2026-12-20T06:00");
            case 76 -> new Probe("|mai|+5|tưới cây","2026-12-21");
            case 77 -> new Probe("|"+seedReminder(false,true)+"|xong","học");
            case 78 -> new Probe("|đọc|15","15 phút");
            case 79 -> new Probe("|15","10 phút");
            case 80 -> new Probe("|đồ án|180|6|+3","Chưa xếp 0");
            case 81 -> new Probe("|gửi|gọi","gửi sau");
            case 82 -> new Probe("|lưu|team","1 bước");
            case 83 -> new Probe("|giao|+7|gói:2","2026-12-21");
            case 84 -> new Probe("|gọi|An|+3","An");
            case 85 -> new Probe("|gọi|25","25 phút");
            case 86 -> new Probe("|2","25 phút");
            case 87 -> new Probe("|+7","cần 10");
            case 88 -> new Probe("|shop|500k","500000");
            case 89 -> new Probe("|"+seedEntry(null)+"|80k","420000");
            case 90 -> new Probe("|đồ|500k|ăn:350k,nhà:150k","350000");
            case 92 -> new Probe("|820k|đếm lại","820000");
            case 93 -> new Probe("|bút|600k","600000");
            case 94 -> new Probe("|Đà Nẵng","thiếu ảnh");
            case 95 -> new Probe("|+10","2026-12-26");
            case 96 -> new Probe("|2tr|mai","-2000000");
            case 97 -> new Probe("|2026-09","2026-09");
            case 98 -> new Probe("|gạo|3|5kg","15000g");
            case 99 -> new Probe("|gạo|2kg","2000");
            case 100 -> new Probe("|cơm|4|gạo:400g","400g");
            case 101 -> new Probe("|xôi:6","600g");
            case 102 -> new Probe("|gạo|750g:90k,1kg:115k|chợ","115.0");
            case 103 -> new Probe("|điện|1520|1410","110");
            case 104 -> new Probe("|B3|phòng|sách","phòng");
            case 105 -> new Probe("|biển|4|áo*,kính","×4");
            case 106 -> new Probe("|Mít|sáng","cho ăn");
            case 107 -> new Probe("|Mít|mai|nhận","2026-12-17");
            case 108 -> new Probe("|trực|mai 08:00|120|3","10:00");
            case 109 -> new Probe("|sau|trực|"+other,"Đề nghị");
            case 110 -> new Probe("|trực","vị trí 1");
            case 111 -> new Probe("|B|đa số","Huế");
            case 112 -> new Probe("|B|đặt vé:"+other+":mai","17h");
            case 113 -> new Probe("|thiết bị|1500k","1500000");
            case 114 -> new Probe("|chợ|"+other+"|+3|gạo","2026-12-19");
            case 115 -> new Probe("","đang làm 0");
            case 116 -> new Probe("|trực","08:00");
            case 117 -> new Probe("|thêm|mobile","mobile");
            default -> throw new AssertionError(n);
        };
    }

    @TestFactory Stream<DynamicTest> twelveContextsPerFeature() {
        return IntStream.rangeClosed(68,117).boxed().flatMap(n->IntStream.range(0,12).mapToObj(v->
                DynamicTest.dynamicTest("feature "+n+" context "+v,()->{
                    setup();
                    probeContext(n,v);
                })));
    }

    void probeContext(int n,int variant) {
        Probe p=probe(n);
        String name=vn.botnhacviec.planner.constants.Commands.EXAMPLES.get(n-68).split("\\|")[0];
        String scope=n>=106 && n<=116?prefix:"";
        String command=switch(variant) {
            case 0 -> name+p.command();
            case 1 -> name.toUpperCase(Locale.ROOT)+p.command();
            case 2 -> (name+p.command()).replace("|"," | ");
            case 3 -> "  "+name+p.command()+"  ";
            case 4 -> ChatLanguage.fold(name)+p.command();
            default -> n+p.command();
        };
        if(variant==8) {
            var wrong=n>=98 && n<=101?"@-1 ":scope.isEmpty()?prefix:"";
            if(n!=116) assertThat(say(wrong+command)).contains("Chưa lưu");
            else assertThat(say("116|trực")).doesNotContain("08:00");
        }
        if(variant==9) assertThat(say(scope+"lưu 00000000")).contains("Chưa lưu");
        if(variant==6 || variant==7) {
            String prior=confirm(say(scope+(scope.isEmpty()?"78|bản nháp":"108|bản nháp|+3 08:00|30|1")));
            if(variant==6) assertThat(say(scope+"sửa|1|tên mới")).contains("tên mới");
            else assertThat(say(scope+"hủy")).contains("Đã hủy");
            assertThat(say(prior)).contains("Chưa lưu");
        }
        var response=say(scope+command);
        assertThat(response).as(command).contains(p.expected());
        if(Set.of(69,70,79,86,87,94,95,96,115,116).contains(n)) {
            assertThat(response).doesNotContain("Xem trước");
            assertThat(say(scope+command)).isEqualTo(response);
            return;
        }
        String ok=confirm(response);
        if(variant==10) {
            say(scope+"hủy");
            assertThat(say(ok)).contains("Chưa lưu");
        } else if(variant==9) {
            clock.set(NOW.plus(Duration.ofHours(2)));
            assertThat(say(ok)).contains("Chưa lưu");
        } else {
            if(variant==11) assertThat(say(b,ok)).contains("Chưa lưu");
            assertThat(say(ok)).startsWith("Đã lưu").contains(p.expected());
            assertThat(say(ok)).contains("Chưa lưu");
        }
    }

    @Autowired vn.botnhacviec.planner.service.ShiftOfferService offers;
    @Autowired vn.botnhacviec.reminder.service.ReminderDeliveryService delivery;

    @Test void ordinaryVietnameseAndFollowUp() {
        assertThat(telegram("Mai 9h gặp khách, khoảng một tiếng.")).contains("09:00","10:00");
        var moved=telegram("Chiều đi, nhớ chừa 15 phút trước đó để chuẩn bị.");
        assertThat(moved).contains("14:00","15:00","đệm 15");
        assertThat(telegram("Thôi")).contains("Đã hủy");
        assertThat(telegram("/plan "+confirm(moved))).contains("Chưa lưu");
        assertThat(telegram("Nếu mua ghế 2 triệu thì sao?")).contains("-2000000");
        assertThat(telegram("Điện tháng này 1520, tháng trước 1410")).contains("110");
        assertThat(telegram("Nhà còn 3 túi gạo, mỗi túi 5kg")).contains("15000g");
        assertThat(telegram("Gói 750g giá 90k hay 1kg giá 115k rẻ hơn?")).contains("115.0");
        assertThat(telegram("Chia 3 giờ viết bài thành 6 buổi trong 7 ngày")).contains("Chưa xếp 0");
    }

    @Test void vacationAndOneOccurrenceSurviveReload() {
        long recurring=seedReminder(true,false);
        save("74|"+recurring+"|11:00");
        save("76|mai|mai|tưới cây");
        var r=reminders.findById(recurring).orElseThrow();
        assertThat(r.getEventAt()).isEqualTo(NOW.plusSeconds(90000));
        clock.set(r.getFireAt());
        r.claim(r.getFireAt());
        reminders.save(r);
        delivery.deliver(recurring);
        var next=reminders.findById(recurring).orElseThrow();
        assertThat(next.getEventAt()).isEqualTo(NOW.plus(Duration.ofDays(2)));
        assertThat(next.getStatus()).isEqualTo(Reminder.Status.PENDING);
        assertThat(telegram.sent.stream().filter(s->s.chatId().equals(chat))).isEmpty();
    }

    @Test void reminderIsCancelledAfterResponse() {
        save("78|hỏi giá");
        save("84|hỏi giá|Lan|mai");
        assertThat(reminders.findPersonal(uid,Reminder.Status.PENDING)).hasSize(1);
        save("84|hỏi giá|xong");
        assertThat(reminders.findPersonal(uid,Reminder.Status.PENDING)).isEmpty();
    }

    @Test void waitingListExpiresAndNextMemberCanAccept() {
        UserContext third=user(UUID.randomUUID().toString());
        team.ensureGroup(Channel.TELEGRAM,"-"+chat,"Nhà",third.user());
        save(prefix+"108|ca|mai 10:00|60|1");
        save(prefix+"108|ca|nhận");
        save(b,prefix+"110|ca");
        save(third,prefix+"110|ca");
        save(prefix+"108|ca|bỏ");
        assertThat(say(third,prefix+"108|ca|nhận")).contains("Chưa lưu");
        clock.set(NOW.plusSeconds(1801));
        offers.advanceDue();
        assertThat(say(b,prefix+"108|ca|nhận")).contains("Chưa lưu");
        save(third,prefix+"108|ca|nhận");
    }

    @Test void realGroupRoutingAndRevokedRole() {
        String room="-"+chat;
        bot.handle(IncomingMessage.text(Channel.TELEGRAM,chat,room,false,"An","/plan ?").withGroup("Nhà",List.of()));
        assertThat(telegram.last(room).text()).contains("@"+ws.getId());
        save(prefix+"108|ca|mai 10:00|60|1");
        String pending=confirm(say(b,prefix+"108|ca|nhận"));
        db.update("delete from workspace_member where workspace_id=? and user_id=?",ws.getId(),other);
        assertThat(say(b,pending)).contains("Chưa lưu");
        assertThat(say(prefix+"108")).contains("[]/1");
    }

    @Test void linkedSourcesAndLateRefund() {
        long id=seedEntry(null),second=seedEntry(null),third=seedEntry(null);
        save("91|hôm nay|"+id+","+second+","+third);
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=?",Long.class,uid)).isOne();
        save("97|2026-12");
        clock.set(Instant.parse("2027-01-02T03:00:00Z"));
        save("89|"+id+"|80k");
        assertThat(say("95|mai")).contains("-420000");
    }

    @Autowired vn.botnhacviec.teamfund.service.FundMoneyDialogue fundTalk;

    @Test void oldExpensePathRespectsExplicitLimit() {
        var board=funds.create(ws.getId(),uid,"Quỹ",0,null,LocalDate.of(2026,12,16));
        save(prefix+"113|ngưỡng|1tr");
        var message=vn.botnhacviec.feature.dto.FeatureMessage.of(a,"chi quỹ 1500k mua bàn",LocalDateTime.of(2026,12,16,10,0));
        var incoming=IncomingMessage.text(Channel.TELEGRAM,chat,"-"+chat,false,"An",message.raw());
        var group=new vn.botnhacviec.feature.dto.GroupMessage(message,incoming,true,()->a,()->ws);
        var context=new vn.botnhacviec.feature.dto.FeatureContext(vn.botnhacviec.feature.constants.FeatureKind.TEAM_FUND,"","");
        var reply=fundTalk.answer(group,funds.open(ws.getId()).orElseThrow(),context).orElseThrow();
        assertThat(reply.reply().text()).contains("hai người duyệt");
        assertThat(funds.board(board.fund()).balance()).isZero();
    }

    @Test void twoConcurrentConfirmationsOnlyCreateOneEntry() throws Exception {
        String code=confirm(say("90|hàng|50k|rau:30k,cá:20k"));
        try(var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            var gate=new java.util.concurrent.CyclicBarrier(2);
            java.util.concurrent.Callable<String> work=()->{gate.await();return say(code);};
            var x=pool.submit(work);
            var y=pool.submit(work);
            assertThat(List.of(x.get(),y.get()).stream().filter(s->s.startsWith("Đã lưu"))).hasSize(1);
        }
        assertThat(db.queryForObject("select count(*) from spending_entry where user_id=?",Long.class,uid)).isOne();
    }

    @Test void taskHistoryKeepsOldAndNewDeadlines() {
        var task=team.assign(ws,a.user(),b.user(),"Mua vé",NOW.plus(Duration.ofDays(2))).task();
        assertThat(team.reschedule(ws,a.user(),task.getId(),task.getDeadline(),NOW.plus(Duration.ofDays(4)))).isPresent();
        assertThat(say(prefix+"116|#"+task.getId())).contains("2026-12-18","2026-12-20","#"+uid);
        assertThat(say(b,prefix+"116|#"+task.getId())).doesNotContain("2026-12-18");
    }

    @Test void recipeTextAndPackingTemplate() {
        save("100|canh|2|rau:300g,muối:*vừa đủ");
        assertThat(say("100|canh|4")).contains("600g","vừa đủ");
        save("105|biển|4|áo*,kính");
        assertThat(save("105|núi|3|@biển,giày")).contains("×3","kính","giày").doesNotContain("×4");
    }

    @Test void receiptOnlyAcceptsOwnPhotos() {
        db.update("insert into spending_trip(user_id,title_enc) values(?,?)",uid,crypto.encryptText("Huế"));
        long trip=db.queryForObject("select max(id) from spending_trip where user_id=?",Long.class,uid);
        long entry=seedEntry(trip);
        for(long owner:List.of(other,uid)) {
            db.update("insert into note(user_id,kind,created_at,updated_at) values(?,'PHOTO',current_timestamp,current_timestamp)",owner);
            long note=db.queryForObject("select max(id) from note where user_id=?",Long.class,owner);
            String cmd="94|Huế|"+entry+"|"+note;
            if(owner==other) assertThat(say(cmd)).contains("Chưa lưu");
            else {
                save(cmd);
                assertThat(say("94|Huế")).contains("#"+note);
                db.update("delete from note where id=?",note);
                assertThat(say("94|Huế")).contains("thiếu ảnh");
            }
        }
    }

    @Test void householdSharesStockAndOnlyOneShoppingLine() {
        save(prefix+"98|rau|1|1kg");
        save(prefix+"99|rau|800g");
        String one=confirm(say(prefix+"98|rau|dùng|400g"));
        String two=confirm(say(b,prefix+"98|rau|dùng|500g"));
        assertThat(say(one)).startsWith("Đã lưu");
        assertThat(say(b,two)).contains("Chưa lưu");
        save(b,prefix+"98|rau|dùng|500g");
        assertThat(say(prefix+"98")).contains("100g");
        assertThat(say("98")).doesNotContain("rau");
        assertThat(db.queryForObject("select count(*) from shopping_item i join shopping_list l on i.list_id=l.id where l.workspace_id=?",Long.class,ws.getId())).isOne();
    }

    @Test void calendarAndBuffer() {
        long rid=id(save("68|mai 23:30|60|đêm"));
        assertThat(say("69|+2 00:15|10")).contains("Trùng lịch");
        assertThat(say("69|+2 00:30|10")).contains("Không trùng");
        save("71|"+rid+"|15");
        assertThat(say("69|mai 23:20|5")).contains("Trùng lịch");
        save("72|"+rid+"|mai 14:00");
        assertThat(reminders.findById(rid).orElseThrow().getFireAt()).isEqualTo(NOW.plusSeconds(99900));
        save("68|mai 15:00|30|đón con");
        save("73|mai|+2|đón con");
        assertThat(say("67")).contains("2026-12-18T14:00","2026-12-17T15:00");
        assertThat(say(b,"72|"+rid+"|mai 11:00")).contains("Chưa lưu");
        save("75|+3|08:00-16:00,20:00-06:00,-|2");
        assertThat(reminders.findPersonal(uid,Reminder.Status.PENDING)).hasSize(6);
    }

    @Test void dependenciesAndActualTime() {
        save("78|duyệt|5");
        save("78|gửi|10");
        save("81|gửi|duyệt");
        assertThat(say("81|duyệt|gửi")).contains("vòng");
        assertThat(say("79|15")).doesNotContain("gửi");
        save("85|duyệt|25");
        clock.set(NOW.plusSeconds(300));
        save("85|dừng");
        clock.set(NOW.plusSeconds(1200));
        save("85|tiếp");
        clock.set(NOW.plusSeconds(1500));
        save("85|xong");
        assertThat(say("86|2")).contains("10 phút");
        save("78|xong|duyệt");
        assertThat(say("79|15")).contains("gửi");
        save("83|giao|+7|đóng:2,in:3");
        save("82|lưu|giao");
        save("82|tạo|giao|mới|+10");
        assertThat(say("78")).contains("mới giao","2026-12-29");
        save("80|đồ án|180|6|+3");
        assertThat(reminders.findPersonal(uid,Reminder.Status.PENDING)).hasSize(6);
    }

    @Test void ledgerEnforcesClosedMonthAndRefundCap() {
        long entry=id(save("90|siêu thị|500k|rau:350k,thịt:150k"));
        assertThat(say("90|siêu thị|500k|rau:350k,thịt:15k")).contains("không khớp");
        save("89|"+entry+"|80k");
        assertThat(say("89|"+entry+"|421k")).contains("quá");
        assertThat(say("95|mai")).contains("-420000");
        save("97|2026-12");
        assertThatThrownBy(()->db.update("update spending_entry set amount=100 where id=?",entry)).hasMessageContaining("PLANNER_CLOSED_MONTH");
        assertThatThrownBy(()->db.update("delete from spending_entry where id=?",entry)).hasMessageContaining("PLANNER_CLOSED_MONTH");
        assertThat(say("89|"+entry+"|1k")).contains("khóa");
        save("97|2026-12|mở|sửa hóa đơn");
        save("88|shop|100k");
        save("88|shop|nhận|30k");
        save("93|vật tư|100k");
        save("93|vật tư|nhận|20k");
        assertThat(say("95|mai")).contains("-570000");
        save("92|500k|kiểm kê");
        save("95|chi|điện|mai|200k");
        assertThat(say("96|400k|mai")).contains("-100000");
        assertThat(say("95|mai")).contains("300000");
    }

    @Test void shoppingAndPacking() {
        save("98|gạo|3|5kg");
        save("99|gạo|2kg");
        save("98|gạo|dùng|14kg");
        save("98|gạo|dùng|500g");
        assertThat(db.queryForObject("select count(*) from shopping_item i join shopping_list l on i.list_id=l.id where l.user_id=?",Integer.class,uid)).isOne();
        save("100|cơm|4|gạo:400g,thịt:300g");
        assertThat(say("100|cơm|6")).contains("600g","450g");
        assertThat(save("101|cơm:6,cơm:2")).contains("600g");
        assertThat(say("102|gạo|750g:90k,1kg:115k")).contains("rẻ nhất 115.0");
        save("103|điện|1520|1410");
        assertThat(say("103|điện|1500")).contains("giảm");
        save("104|B3|cũ|sách,bút");
        save("104|B3|mới");
        assertThat(say("104|sách")).contains("mới");
        save("105|biển|4|áo*,kính");
        save("105|biển|đi|áo");
        assertThat(say("105|biển|về")).contains("○ áo ×4");
    }

    @Test void membersConsentAndPrivateAccess() {
        assertThat(say(prefix+"106|Mít|sáng")).contains("lời mời");
        for(int i:List.of(106,107)) for(var u:List.of(a,b)) {
            save(prefix+i+"|Mít|mời|"+u.user().getId());
            save(u,prefix+i+"|Mít|đồng ý");
        }
        save(prefix+"106|Mít|sáng");
        assertThat(say(b,prefix+"106|Mít|sáng")).contains("Đã cho ăn");
        save(b,prefix+"107|Mít|mai|dự phòng");
        assertThat(say(prefix+"107|Mít|mai")).contains("Đề nghị #"+other);
        save(prefix+"107|Mít|mai|nhận");
        assertThat(say(b,prefix+"107|Mít|mai")).contains("Đã nhận");
        save(prefix+"114|chợ|"+other+"|mai|gạo");
        assertThat(say(b,prefix+"114|chợ")).isEqualTo("gạo");
        assertThat(planner.answer(a,ws,"group","114|chợ")).doesNotContain("gạo");
        clock.set(NOW.plus(Duration.ofDays(2)));
        assertThat(say(b,prefix+"114|chợ")).contains("hết hạn");
    }

    @Test void shiftsAndApproval() {
        save(prefix+"108|sáng|mai 08:00|60|1");
        String first=confirm(say(prefix+"108|sáng|nhận"));
        String second=confirm(say(b,prefix+"108|sáng|nhận"));
        assertThat(say(first)).startsWith("Đã lưu");
        assertThat(say(b,second)).contains("Chưa lưu");
        save(b,prefix+"110|sáng");
        save(prefix+"108|sáng|bỏ");
        save(b,prefix+"108|sáng|nhận");
        save(prefix+"108|tối|mai 18:00|60|1");
        save(prefix+"108|tối|nhận");
        save(prefix+"109|tối|sáng|"+other);
        save(b,prefix+"109|nhận|tối");
        assertThat(say(prefix+"108")).contains("["+uid+"]","["+other+"]");
        assertThat(say(prefix+"116|sáng")).contains("Nhận ca");
        var fund=funds.create(ws.getId(),other,"Quỹ",0,null,LocalDate.of(2026,12,16)).fund();
        funds.add(fund,FundEntryKind.OPENING,FundEntryStatus.DONE,null,3000000,"đầu kỳ",LocalDate.of(2026,12,16),other);
        save(prefix+"113|bàn|2tr");
        save(prefix+"113|bàn|duyệt");
        assertThat(say(prefix+"113|bàn|duyệt")).contains("đã duyệt");
        assertThat(funds.open(ws.getId()).orElseThrow().balance()).isEqualTo(3000000);
        save(b,prefix+"113|bàn|duyệt");
        assertThat(funds.open(ws.getId()).orElseThrow().balance()).isEqualTo(1000000);
    }

    @Test void decisionsAndSharing() {
        polls.create(ws.getId(),uid,"Chọn",List.of("Hà Nội","Huế"));
        save(prefix+"111|B|đa số");
        assertThat(say(prefix+"111|B")).contains("Huế");
        save(prefix+"112|B|gọi:"+other+":mai,đặt vé:"+uid+":+2");
        assertThat(say(prefix+"115")).contains("đang làm 2").doesNotContain("vé");
        String one=save("117|thêm|máy 1").split("/lich/")[1].split("\\.ics")[0];
        String two=save("117|thêm|máy 2").split("/lich/")[1].split("\\.ics")[0];
        assertThat(feeds.read(one)).isPresent();
        save("117|ngắt|máy 1");
        assertThat(feeds.read(one)).isEmpty();
        assertThat(feeds.read(two)).isPresent();
    }
}
