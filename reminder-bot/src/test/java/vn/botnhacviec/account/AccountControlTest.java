package vn.botnhacviec.account;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.botnhacviec.account.service.PersonalDataService;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.note.service.NoteService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;
import vn.botnhacviec.team.service.TeamService;
import vn.botnhacviec.user.service.UserService;

import java.io.ByteArrayInputStream;
import java.time.*;
import java.util.*;
import java.util.zip.ZipInputStream;
import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@TestPropertySource(properties={"APP_ADMIN_TELEGRAM_IDS=998877665544","APP_MESSAGES_PER_MINUTE=6","APP_PHOTO_QUOTA_BYTES=16",
    "app.notes.data-dir=target/test-account"})
class AccountControlTest extends FlowTestBase {
    @Autowired MockMvc mvc;
    @Autowired MutableClock clock;
    @Autowired UserService users;
    @Autowired WebAuthService auth;
    @Autowired ConversationService bot;
    @Autowired NoteService notes;
    @Autowired FakeChannelAdapter tg;
    @Autowired TeamService team;
    @Autowired PersonalDataService personal;
    @Autowired DataSource source;
    JdbcTemplate db;
    String chat, token;
    long uid;
    static final String BASE="/api/app/account";
    static final String PIN="{\"pin\":\"861247\"}";

    @BeforeEach void setup(){
        clock.set(Instant.parse("2026-12-15T03:00:00Z"));
        db=new JdbcTemplate(source);
        chat=UUID.randomUUID().toString();
        uid=user(chat);
        token=login(uid);
    }
    long user(String chat){return users.resolve(Channel.TELEGRAM,chat,chat,"Lan").user().getId();}
    String login(long uid){
        String url=auth.createLoginLink(uid);
        return auth.exchange(url.substring(url.lastIndexOf('=')+1)).orElseThrow();
    }
    ResultActions write(String token,String path,String payload)throws Exception {
        return mvc.perform(post(BASE+path).header("Authorization","Bearer "+token).contentType(MediaType.APPLICATION_JSON).content(payload));
    }
    ResultActions read(String token,String path)throws Exception{
        return mvc.perform(get("/api/app"+path).header("Authorization","Bearer "+token));
    }
    void enable(String token)throws Exception{write(token,"/pin","{\"next\":\"861247\"}").andExpect(status().isNoContent());}
    void say(String chat,String input){ bot.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"Lan",input)); }

    @Test void adminMustBeConfiguredAndUserCannotGrantItselfAccess() throws Exception {
        mvc.perform(get(BASE+"/admin")).andExpect(status().isUnauthorized());
        read(token,"/account/admin").andExpect(status().isForbidden());
        write(token,"/admin/"+uid,"{\"suspended\":true}").andExpect(status().isForbidden());
        long root=user("998877665544");
        String admin=login(root);
        read(admin,"/account/admin").andExpect(status().isForbidden());
        enable(admin);
        notes.saveText(uid,"very-private");
        read(admin,"/account/admin?q="+uid).andExpect(status().isOk()).andExpect(jsonPath("$.matched").value(1))
                .andExpect(jsonPath("$.users[0].id").value(uid)).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("very-private"))));
        write(admin,"/admin/"+root,"{\"suspended\":true}").andExpect(status().isForbidden());
        write(admin,"/admin/"+uid,"{\"suspended\":true}").andExpect(status().isNoContent());
        read(token,"/me").andExpect(status().isUnauthorized());
        say(chat,"ghi: spam");
        assertThat(notes.count(uid)).isOne();
        var blockedLink=auth.createLoginLink(uid);
        assertThat(auth.exchange(blockedLink.substring(blockedLink.lastIndexOf('=')+1))).isEmpty();
        write(admin,"/admin/"+uid,"{\"suspended\":false}").andExpect(status().isNoContent());
        say(chat,"ghi: hello");
        assertThat(notes.count(uid)).isEqualTo(2);
    }

    @Test void unclearPhraseIsSharedOnlyWhenPressedAndIsMasked() throws Exception {
        say(chat,"xin chào");
        say(chat,"phập phù với Hùng Dũng 0912345678 nhé");
        assertThat(db.queryForObject("select count(*) from shared_phrase where user_id=?",Long.class,uid)).isZero();
        String share=tg.last(chat).buttons().stream().flatMap(List::stream).map(OutgoingMessage.Button::data)
                .filter(d->d.startsWith("share:")).findFirst().orElseThrow();
        // Người khác không dùng được nút này
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM,chat+"9",chat+"9","An","x",share,"1",""));
        assertThat(db.queryForObject("select count(*) from shared_phrase",Long.class)).isZero();
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM,chat,chat,"Lan","x",share,"1",""));
        bot.handle(IncomingMessage.callback(Channel.TELEGRAM,chat,chat,"Lan","x",share,"1",""));
        assertThat(db.queryForObject("select count(*) from shared_phrase where user_id=?",Long.class,uid)).isOne();
        assertThat(db.queryForObject("select phrase_enc from shared_phrase where user_id=?",String.class,uid)).doesNotContain("phập phù");

        read(token,"/account/admin/phrases").andExpect(status().isForbidden());
        long root=user("998877665544");
        db.update("update app_user set pin_hash=null where id=?",root);
        String admin=login(root);
        read(admin,"/account/admin/phrases").andExpect(status().isForbidden());
        enable(admin);
        read(admin,"/account/admin/phrases").andExpect(status().isOk()).andExpect(jsonPath("$[0].text").value("phập phù với [tên] [số] nhé"))
                .andExpect(jsonPath("$[0].user").doesNotExist());
        say(chat,"xóa câu đã gửi");
        assertThat(tg.last(chat).text()).contains("Đã xóa 1 câu");
        read(admin,"/account/admin/phrases").andExpect(jsonPath("$.length()").value(0));
        db.update("update app_user set pin_hash=null where id=?",root); // tài khoản quản trị dùng chung giữa các test
    }

    @Test void eraseGroupOwnerKeepsOtherMembersAndSharedTasks() {
        var owner=users.resolve(Channel.TELEGRAM,chat,chat,"Lan").user();
        var peer=users.resolve(Channel.TELEGRAM,chat+"other",chat+"other","An").user();
        var ws=team.ensureGroup(Channel.TELEGRAM,"group-"+chat,"Nhóm",owner);
        team.assign(ws,owner,peer,"Gửi báo cáo",null);
        personal.erase(uid);
        assertThat(db.queryForObject("select owner_id from workspace where id=?",Long.class,ws.getId())).isEqualTo(peer.getId());
        assertThat(db.queryForObject("select count(*) from task where workspace_id=? and assignee_id=?",Long.class,ws.getId(),peer.getId())).isOne();
        assertThat(db.queryForObject("select display_name from app_user where id=?",String.class,uid)).isEqualTo("Thành viên đã xóa");
        assertThat(auth.authenticate(token)).isEmpty();
    }

    @Test void telegramOnlyLocksManuallyWhileWebStillRequiresPin() throws Exception {
        String stale=login(uid);
        enable(token);
        read(stale,"/me").andExpect(status().isUnauthorized());
        assertThat(db.queryForObject("select pin_hash from app_user where id=?",String.class,uid)).doesNotContain("861247");
        long account=users.resolve(Channel.TELEGRAM,chat,chat,"Lan").account().getId();
        db.update("update channel_account set unlocked_until=? where id=?",clock.instant().getEpochSecond()-60,account);
        say(chat,"thu chi tháng này");
        assertThat(tg.last(chat).text()).contains("Tổng chi");
        say(chat,"/khoa");
        say(chat,"ghi: private");
        assertThat(notes.count(uid)).isZero();
        write(token,"/unlock","{\"pin\":\"861247\"}").andExpect(status().isNoContent());
        write(token,"/chat/TELEGRAM","{}").andExpect(status().isNoContent());
        clock.advance(Duration.ofMinutes(16));
        say(chat,"ghi: private");
        assertThat(notes.count(uid)).isOne();
        read(token,"/overview").andExpect(status().isLocked());
        String other=login(uid);
        read(other,"/account").andExpect(status().isOk()).andExpect(jsonPath("$.locked").value(true));
        read(other,"/overview").andExpect(status().isLocked());
        read(other,"/notes").andExpect(status().isLocked());
        for(int i=1;i<=5;i++) write(other,"/unlock","{\"pin\":\"111111\"}").andExpect(status().is(i==5?429:403));
        write(other,"/unlock",PIN).andExpect(status().isTooManyRequests());
        clock.advance(Duration.ofMinutes(16));
        read(token,"/me").andExpect(status().isLocked());
        write(other,"/unlock",PIN).andExpect(status().isNoContent());
        read(other,"/notes").andExpect(status().isOk());
        write(other,"/lock","{}").andExpect(status().isNoContent());
        read(other,"/notes").andExpect(status().isLocked());
    }

    @Test void photoAndRateLimitsPerUser() throws Exception {
        long first=notes.savePhoto(uid,"photo","TELEGRAM","id",new byte[16],"image/jpeg").id();
        read(token,"/account").andExpect(jsonPath("$.used").value(16));
        assertThatThrownBy(()->notes.savePhoto(uid,"x","TELEGRAM","id",new byte[1],"image/jpeg")).isInstanceOf(ApiException.class);
        notes.delete(uid,first);
        read(token,"/account").andExpect(jsonPath("$.used").value(0));
        for(int i=0;i<9;i++) say(chat,"ghi: dòng "+i);
        assertThat(notes.count(uid)).isEqualTo(6);
        String another=UUID.randomUUID().toString();
        say(another,"ghi: ok");
        assertThat(notes.count(user(another))).isOne();
        clock.advance(Duration.ofSeconds(61));
        say(chat,"ghi: ok");
        assertThat(notes.count(uid)).isEqualTo(7);
    }

    @Test void exportIsScopedAndErasureRequiresConsent() throws Exception {
        long other=user(chat+"b");
        notes.saveText(other,"other-data");
        say(chat,"ghi: own-data");
        say(chat,"chi taxi 70k");
        say(chat,"tôi nợ Minh 2tr");
        say(chat,"nhắc tôi mai 8h đi làm");
        say(chat,"nhớ giúp tôi màu yêu thích là xanh ngọc");
        var pic=notes.savePhoto(uid,"test","TELEGRAM","not-for-export",new byte[]{1,2,3},"image/jpeg");
        String path=db.queryForObject("select media_path from note where id=?",String.class,pic.id());
        write(token,"/export","{}").andExpect(status().isForbidden());
        enable(token);
        byte[] data=write(token,"/export",PIN).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        Map<String,byte[]> files=new HashMap<>();
        try(var zip=new ZipInputStream(new ByteArrayInputStream(data))){
            for(var entry=zip.getNextEntry();entry!=null;entry=zip.getNextEntry()) files.put(entry.getName(),zip.readAllBytes());
        }
        assertThat(files.get("photos/"+pic.id()+".jpg")).containsExactly(1,2,3);
        assertThat(new String(files.get("account.json"),java.nio.charset.StandardCharsets.UTF_8))
            .contains("own-data","taxi","70000","Minh","2000000","xanh ngọc").doesNotContain("other-data","not-for-export","pin_hash",token);
        write(token,"/erase",PIN).andExpect(status().isBadRequest());
        String erase="{\"pin\":\"861247\",\"confirmation\":\"XÓA TÀI KHOẢN\"}";
        write(token,"/erase",erase.replace("861247","111111")).andExpect(status().isForbidden());
        assertThat(notes.count(uid)).isEqualTo(2);
        write(token,"/erase",erase).andExpect(status().isNoContent());
        read(token,"/me").andExpect(status().isUnauthorized());
        assertThat(java.nio.file.Files.exists(java.nio.file.Path.of(path))).isFalse();
        for(String table:List.of("note","spending_entry","personal_debt","personal_item","personal_context","channel_account","reminder","web_session","workspace_member"))
            assertThat(db.queryForObject("select count(*) from "+table+" where user_id=?",Long.class,uid)).isZero();
        assertThat(notes.count(other)).isOne();
    }
}
