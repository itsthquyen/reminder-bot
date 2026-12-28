package vn.botnhacviec.expense.rest;

import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ResponseStatus;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.common.utils.WebRequests;
import vn.botnhacviec.expense.dto.MoneyPlanDecision;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.guard.service.AccountGuardService;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.wallet.constants.WalletApiMessages;
import vn.botnhacviec.wallet.dto.WalletOverviewDto;
import vn.botnhacviec.wallet.dto.WalletPreviewDto;
import vn.botnhacviec.wallet.dto.WalletReceiptDto;
import vn.botnhacviec.wallet.dto.WalletRequestDto;
import vn.botnhacviec.wallet.repository.WalletApiRepository;
import vn.botnhacviec.wallet.service.WalletService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.UUID;

@RestController
@RequestMapping("/api/app/wallets")
public class WalletController {
    private final MoneyPlanService plans;
    private final WalletService wallets;
    private final WalletApiRepository repository;
    private final FinancePolicyService policy;
    private final TransactionInterpreterService interpreter;
    private final CryptoService crypto;
    private final TimeProvider clock;
    private final UserService users;
    private final TransactionTemplate tx;
    private final AccountGuardService guard;

    public WalletController(MoneyPlanService plans,WalletService wallets,WalletApiRepository repository,FinancePolicyService policy,
                     TransactionInterpreterService interpreter,CryptoService crypto,TimeProvider clock,
                     UserService users,TransactionTemplate tx,AccountGuardService guard) {
        this.plans=plans; this.wallets=wallets; this.repository = repository; this.policy=policy;
        this.interpreter=interpreter; this.crypto=crypto; this.clock=clock;
        this.users=users; this.tx=tx; this.guard=guard;
    }

    private String scope(String auth) {
        try {return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(auth.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException impossible) {throw new IllegalStateException(impossible);}
    }

    private LocalDate today(long uid) {
        return clock.nowIn(users.find(uid).orElseThrow(()->ApiException.notFound(WalletApiMessages.KHONG_TIM_THAY_TAI_KHOAN)).zone()).toLocalDate();
    }

    @GetMapping
    public WalletOverviewDto get(@RequestAttribute(WebRequests.USER_ID) Long uid) {
        return new WalletOverviewDto(wallets.list(uid),plans.history(uid,true),plans.history(uid,false),interpreter.enabled());
    }

    @PostMapping("/preview")
    public WalletPreviewDto preview(@RequestAttribute(WebRequests.USER_ID) Long uid,@RequestHeader("Authorization") String auth,
                           @RequestBody WalletRequestDto body) {
        policy.check(uid);
        if(body.text()==null || body.text().isBlank() || body.text().length()>1500) throw ApiException.badRequest(WalletApiMessages.NHAP_TOI_DA_KY_TU);
        String text=body.text().strip();
        var ai=interpreter.prepare(text);
        return tx.execute(status->{
            guard.lockRow(uid);
            MoneyPlanDecision d;
            try { d=plans.parse(uid,text,today(uid),ai,body.walletId()); }
            catch(IllegalArgumentException | ArithmeticException e) {throw ApiException.badRequest(WalletApiMessages.CHUA_GHI.formatted(e.getMessage()));}
            if(d==null || d.plan()==null) throw ApiException.badRequest(d==null?WalletApiMessages.CAN_TEN_TUNG_NGUOI_VA:d.answer());
            String token=UUID.randomUUID().toString();
            repository.deleteFinanceProposalByUserIdAndScopeKeyAndApplied(uid, scope(auth));
            repository.insertFinanceProposal(token, uid, scope(auth), crypto.encryptText(plans.encode(d.plan())), clock.now()
                    .getEpochSecond()+TalkTimeouts.CONFIRMATION_SECONDS);
            return new WalletPreviewDto(token,d.plan().preview());
        });
    }

    @Transactional
    @PostMapping("/{token}/confirm")
    public WalletReceiptDto confirm(@RequestAttribute(WebRequests.USER_ID) Long uid,@RequestHeader("Authorization") String auth,
                           @PathVariable UUID token) {
        policy.check(uid);
        guard.lockRow(uid);
        var rows=repository.findFinanceProposalByUserIdAndScopeKeyAndToken(uid, scope(auth), token.toString(), clock.now().getEpochSecond());
        if(rows.isEmpty()) throw new ApiException(HttpCodes.CONFLICT,WalletApiMessages.BAN_XEM_TRUOC_KHONG_CON);
        String data=crypto.decryptText((String)rows.getFirst().get("payload_enc"));
        if(Boolean.TRUE.equals(rows.getFirst().get("applied"))) return new WalletReceiptDto(data);
        String result;
        try { result=plans.commit(uid,plans.decode(data),today(uid)); }
        catch(IllegalArgumentException | ArithmeticException ex) {throw new ApiException(HttpCodes.CONFLICT,
                WalletApiMessages.CHUA_GHI.formatted(ex.getMessage()));}
        if(!result.startsWith(WalletApiMessages.DA)) throw new ApiException(HttpCodes.CONFLICT,result);
        repository.updateFinanceProposalAppliedPayloadEncByTokenAndUserId(crypto.encryptText(result), token.toString(), uid);
        return new WalletReceiptDto(result);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{token}")
    public void cancel(@RequestAttribute(WebRequests.USER_ID) Long uid,@RequestHeader("Authorization") String auth,@PathVariable UUID token) {
        repository.deleteFinanceProposalByTokenAndUserIdAndScopeKey(token.toString(), uid, scope(auth));
    }
}
