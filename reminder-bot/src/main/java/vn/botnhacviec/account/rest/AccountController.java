package vn.botnhacviec.account.rest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.account.constants.AccountApiMessages;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.service.PasswordService;
import vn.botnhacviec.account.service.PersonalDataService;
import vn.botnhacviec.account.utils.SessionTokens;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.note.service.AssistantService;

import java.io.IOException;
import java.util.*;
import javax.sql.DataSource;

@RestController
@RequestMapping("/api/app/account")
public class AccountController {
    private final JdbcTemplate db;
    private final AccountGuardService guard;
    private final PersonalDataService personal;

    private final PasswordService passwords;
    private final ExpenseConversationService finance;
    private final ExpenseReportService expenseReportService;
    private final AssistantService assistant;
    private final PhraseTeachingService coach;
    private final SharedPhraseService phrases;
    public AccountController(DataSource ds, AccountGuardService guard, PersonalDataService personal, PasswordService passwords,
                             ExpenseConversationService finance, ExpenseReportService expenseReportService,
                             AssistantService assistant,
                             PhraseTeachingService coach,
                             SharedPhraseService phrases) {
        this.phrases=phrases;
        this.finance=finance;
        this.expenseReportService = expenseReportService;
        this.assistant=assistant;
        this.coach=coach;
        this.passwords = passwords;
        db = new JdbcTemplate(ds);
        this.guard = guard;
        this.personal = personal;
    }

    public record Pin(String pin, String next, String confirmation) {}
    public record Change(Boolean suspended) {}
    private static String session(HttpServletRequest req) {
        return SessionTokens.sha256(AuthInterceptor.bearer(req).strip());
    }
    private static long uid(HttpServletRequest req) { return (Long)req.getAttribute(AuthInterceptor.USER_ID); }

    @GetMapping
    public Map<String,Object> state(HttpServletRequest req) {
        long uid = uid(req);
        if (!guard.unlocked(uid,session(req))) return Map.of("locked",true,"canSetup",!guard.hasPassword(uid));
        return Map.of("locked",false,"pin",guard.protectedByPin(uid),"admin",guard.admin(uid),
                "username",passwords.username(uid),
                "used",guard.usage(uid),"quota",guard.quota(),"limit",guard.messageLimit(),
                "channels",db.queryForList("select distinct channel from channel_account where user_id=? and dm_open=true",String.class,uid));
    }
    @DeleteMapping("/context")
    @org.springframework.transaction.annotation.Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgetContext(HttpServletRequest request) {
        long id=uid(request);
        guard.lockRow(id);
        db.update("delete from personal_context where user_id=?",id);
        db.update("delete from finance_proposal where user_id=?",id);
        db.update("delete from finance_session where user_id=?",id);
        db.update("delete from conversation_focus where account_id in (select id from channel_account where user_id=?)",id);
        db.update("delete from pending_choice where account_id in (select id from channel_account where user_id=?)",id);
        db.queryForList("select id from channel_account where user_id=?",Long.class,id).forEach(coach::clear);
        expenseReportService.forgetWeb(id);
        assistant.clearMemory(id);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void configurePassword(HttpServletRequest req,@RequestBody PasswordService.Credentials body) {
        passwords.configure(uid(req),session(req),body);
    }

    @PostMapping("/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(HttpServletRequest req,@RequestBody Pin body) {
        long id = uid(req);
        guard.verify(id,body.pin(),true);
        guard.unlock(id,session(req));
    }
    @PostMapping("/pin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pin(HttpServletRequest req,@RequestBody Pin body) {
        guard.setPin(uid(req),body.pin(),body.next(),session(req));
    }
    @PostMapping("/chat/{channel}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void chat(HttpServletRequest req,@PathVariable String channel) {
        guard.unlockChat(uid(req),channel);
    }
    @PostMapping("/lock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lock(HttpServletRequest req) { guard.lock(uid(req)); }

    @PostMapping("/export")
    public void export(HttpServletRequest req,HttpServletResponse res,@RequestBody Pin body) throws IOException {
        long id = uid(req);
        guard.verify(id,body.pin(),true);
        if (guard.take("export/"+id,3)!=0) throw new ApiException(429,AccountApiMessages.CHO_MOT_PHUT_TRUOC_KHI);
        res.setContentType("application/zip");
        res.setHeader("Content-Disposition","attachment; filename=bot-nhac-viec.zip");
        personal.export(id,res.getOutputStream());
    }

    @PostMapping("/erase")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void erase(HttpServletRequest req,@RequestBody Pin body) {
        if (!AccountApiMessages.XOA_TAI_KHOAN.equals(body.confirmation())) throw ApiException.badRequest(AccountApiMessages.CAN_NHAP_DUNG_CUM_XAC);
        guard.verify(uid(req),body.pin(),true);
        personal.erase(uid(req));
    }

    private void requireAdmin(long uid) {
        if (!guard.admin(uid) || !guard.protectedByPin(uid)) throw ApiException.forbidden(AccountApiMessages.CAN_QUYEN_QUAN_TRI_VA);
    }
    @GetMapping("/admin")
    public Map<String,Object> admin(HttpServletRequest req,@RequestParam(defaultValue="") String q,
                                     @RequestParam(defaultValue="0") int page) {
        requireAdmin(uid(req));
        if (page<0 || page>1000000 || q.length()>100) throw ApiException.badRequest(AccountApiMessages.BO_LOC_KHONG_HOP_LE);
        String where = " from app_user u where (exists(select 1 from channel_account a where a.user_id=u.id) or exists(select 1 from web_password p where p.user_id=u.id))";
        String filter = " and (lower(u.display_name) like ? or cast(u.id as varchar)=?)";
        String like = "%"+q.toLowerCase(Locale.ROOT).strip()+"%";
        long total = db.queryForObject("select count(*)"+where,Long.class);
        long banned = db.queryForObject("select count(*)"+where+" and u.suspended=true",Long.class);
        long active = db.queryForObject("select count(distinct user_id) from channel_account where last_inbound_at>=?",
                Long.class,java.sql.Timestamp.from(java.time.Instant.ofEpochSecond(guard.now()-604800)));
        long matched = db.queryForObject("select count(*)"+where+filter,Long.class,like,q);
        var rows = db.query("select u.id,u.display_name,u.suspended,u.created_at,"+
                "(select max(last_inbound_at) from channel_account where user_id=u.id),"+
                "(select coalesce(sum(media_bytes),0) from note where user_id=u.id)"+where+filter+
                " order by u.id desc limit 20 offset ?", (rs,i) -> new AdminRow(rs.getLong(1),rs.getString(2),
                    rs.getBoolean(3),rs.getTimestamp(4).toInstant().toString(),
                    rs.getTimestamp(5)==null ? null : rs.getTimestamp(5).toInstant().toString(),rs.getLong(6)),
                like,q,page*20);
        return Map.of("total",total,"blocked",banned,"active",active,"matched",matched,"users",rows);
    }
    public record AdminRow(long id,String name,boolean suspended,String created,String last,long used) {}
    /** Câu người dùng tự gửi để dạy bot, đã che số và tên, không kèm người gửi. */
    @GetMapping("/admin/phrases")
    public List<SharedPhraseService.Phrase> phrases(HttpServletRequest req) {
        requireAdmin(uid(req));
        return phrases.all(200);
    }
    @DeleteMapping("/admin/phrases/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePhrase(HttpServletRequest req,@PathVariable long id) {
        requireAdmin(uid(req));
        phrases.remove(id);
    }
    @PostMapping("/admin/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(HttpServletRequest req,@PathVariable long id,@RequestBody Change body) {
        requireAdmin(uid(req));
        if (body.suspended()==null) throw ApiException.badRequest(AccountApiMessages.THIEU_TRANG_THAI);
        guard.suspend(uid(req),id,body.suspended());
    }
}
