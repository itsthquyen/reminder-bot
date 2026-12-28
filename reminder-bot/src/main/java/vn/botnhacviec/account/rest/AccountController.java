package vn.botnhacviec.account.rest;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.account.constants.AccountApiMessages;
import vn.botnhacviec.account.constants.AccountLimits;
import vn.botnhacviec.account.dto.AccountChangeDto;
import vn.botnhacviec.account.dto.CredentialsDto;
import vn.botnhacviec.account.dto.PinDto;
import vn.botnhacviec.account.repository.AccountApiRepository;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.service.PasswordService;
import vn.botnhacviec.account.service.PersonalDataService;
import vn.botnhacviec.account.utils.SessionTokens;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.conversation.dto.SharedPhrase;
import vn.botnhacviec.conversation.service.PhraseTeachingService;
import vn.botnhacviec.conversation.service.SharedPhraseService;
import vn.botnhacviec.expense.service.ExpenseConversationService;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.note.service.AssistantService;

import java.io.IOException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/app/account")
public class AccountController {
    private final AccountApiRepository repository;
    private final AccountGuardService guard;
    private final PersonalDataService personal;

    private final PasswordService passwords;
    private final ExpenseConversationService finance;
    private final ExpenseReportService expenseReportService;
    private final AssistantService assistant;
    private final PhraseTeachingService coach;
    private final SharedPhraseService phrases;
    public AccountController(AccountApiRepository repository, AccountGuardService guard, PersonalDataService personal, PasswordService passwords,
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
        this.repository = repository;
        this.guard = guard;
        this.personal = personal;
    }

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
                "channels",repository.findChannelAccountByUserIdAndDmOpen(uid));
    }
    @DeleteMapping("/context")
    @Transactional
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void forgetContext(HttpServletRequest request) {
        long id=uid(request);
        guard.lockRow(id);
        repository.deletePersonalContextByUserId(id);
        repository.deleteFinanceProposalByUserId(id);
        repository.deleteFinanceSessionByUserId(id);
        repository.deleteConversationFocusByUserId(id);
        repository.deletePendingChoiceByUserId(id);
        repository.findChannelAccountByUserId(id).forEach(coach::clear);
        expenseReportService.forgetWeb(id);
        assistant.clearMemory(id);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void configurePassword(HttpServletRequest req,@RequestBody CredentialsDto body) {
        passwords.configure(uid(req),session(req),body);
    }

    @PostMapping("/unlock")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlock(HttpServletRequest req,@RequestBody PinDto body) {
        long id = uid(req);
        guard.verify(id,body.pin(),true);
        guard.unlock(id,session(req));
    }
    @PostMapping("/pin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void pin(HttpServletRequest req,@RequestBody PinDto body) {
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
    public void export(HttpServletRequest req,HttpServletResponse res,@RequestBody PinDto body) throws IOException {
        long id = uid(req);
        guard.verify(id,body.pin(),true);
        if (guard.take("export/"+id,AccountLimits.SESSION_REVOKES_PER_MINUTE)!=0) throw new ApiException(HttpCodes.TOO_MANY_REQUESTS,AccountApiMessages.CHO_MOT_PHUT_TRUOC_KHI);
        res.setContentType("application/zip");
        res.setHeader("Content-Disposition","attachment; filename=bot-nhac-viec.zip");
        personal.export(id,res.getOutputStream());
    }

    @PostMapping("/erase")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void erase(HttpServletRequest req,@RequestBody PinDto body) {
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
        if (page<0 || page>AccountLimits.MAX_PAGE || q.length()>AccountLimits.MAX_SEARCH) throw ApiException.badRequest(AccountApiMessages.BO_LOC_KHONG_HOP_LE);
        String where = " from app_user u where (exists(select 1 from channel_account a where a.user_id=u.id) or exists(select 1 from web_password p where p.user_id=u.id))";
        String filter = " and (lower(u.display_name) like ? or cast(u.id as varchar)=?)";
        String like = "%"+q.toLowerCase(Locale.ROOT).strip()+"%";
        long total = repository.run(where);
        long banned = repository.run2(where);
        long active = repository.countChannelAccountByLastInboundAt(Timestamp.from(Instant.ofEpochSecond(guard.now()-AccountLimits.ACTIVE_WINDOW_SECONDS)));
        long matched = repository.run3(where, filter, like, q);
        var rows = repository.findChannelAccountByUserId2(where, filter, like, q, page*AccountLimits.PAGE_SIZE);
        return Map.of("total",total,"blocked",banned,"active",active,"matched",matched,"users",rows);
    }
    /** Câu người dùng tự gửi để dạy bot, đã che số và tên, không kèm người gửi. */
    @GetMapping("/admin/phrases")
    public List<SharedPhrase> phrases(HttpServletRequest req) {
        requireAdmin(uid(req));
        return phrases.all(AccountLimits.PHRASES_SHOWN);
    }
    @DeleteMapping("/admin/phrases/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removePhrase(HttpServletRequest req,@PathVariable long id) {
        requireAdmin(uid(req));
        phrases.remove(id);
    }
    @PostMapping("/admin/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void change(HttpServletRequest req,@PathVariable long id,@RequestBody AccountChangeDto body) {
        requireAdmin(uid(req));
        if (body.suspended()==null) throw ApiException.badRequest(AccountApiMessages.THIEU_TRANG_THAI);
        guard.suspend(uid(req),id,body.suspended());
    }
}
