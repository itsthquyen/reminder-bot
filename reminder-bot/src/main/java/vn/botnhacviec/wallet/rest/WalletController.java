package vn.botnhacviec.wallet.rest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.expense.service.MoneyPlanService;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.user.service.UserService;
import vn.botnhacviec.wallet.constants.WalletApiMessages;
import vn.botnhacviec.wallet.service.WalletService;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/app/wallets")
public class WalletController {
    public record Request(String text,Long walletId) {}
    public record Preview(String token,String text) {}
    public record Receipt(String text) {}
    public record Overview(List<WalletService.Wallet> wallets,String transfers,String bills,boolean ai) {}
    private final MoneyPlanService plans;
    private final WalletService wallets;
    private final JdbcTemplate db;
    private final FinancePolicyService policy;
    private final TransactionInterpreterService interpreter;
    private final CryptoService crypto;
    private final TimeProvider clock;
    private final UserService users;
    private final TransactionTemplate tx;
    private final AccountGuardService guard;

    public WalletController(MoneyPlanService plans,WalletService wallets,JdbcTemplate db,FinancePolicyService policy,
                     TransactionInterpreterService interpreter,CryptoService crypto,TimeProvider clock,
                     UserService users,TransactionTemplate tx,AccountGuardService guard) {
        this.plans=plans; this.wallets=wallets; this.db=db; this.policy=policy;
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
    public Overview get(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return new Overview(wallets.list(uid),plans.history(uid,true),plans.history(uid,false),interpreter.enabled());
    }

    @PostMapping("/preview")
    public Preview preview(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestHeader("Authorization") String auth,
                           @RequestBody Request body) {
        policy.check(uid);
        if(body.text()==null || body.text().isBlank() || body.text().length()>1500) throw ApiException.badRequest(WalletApiMessages.NHAP_TOI_DA_KY_TU);
        String text=body.text().strip();
        var ai=interpreter.prepare(text);
        return tx.execute(status->{
            guard.lockRow(uid);
            MoneyPlanService.Decision d;
            try { d=plans.parse(uid,text,today(uid),ai,body.walletId()); }
            catch(IllegalArgumentException | ArithmeticException e) {throw ApiException.badRequest(WalletApiMessages.CHUA_GHI.formatted(e.getMessage()));}
            if(d==null || d.plan()==null) throw ApiException.badRequest(d==null?WalletApiMessages.CAN_TEN_TUNG_NGUOI_VA:d.answer());
            String token=UUID.randomUUID().toString();
            db.update("delete from finance_proposal where user_id=? and scope_key=? and applied=false",uid,scope(auth));
            db.update("insert into finance_proposal(token,user_id,scope_key,payload_enc,expires_at) values(?,?,?,?,?)",
                    token,uid,scope(auth),crypto.encryptText(plans.encode(d.plan())),clock.now().getEpochSecond()+300);
            return new Preview(token,d.plan().preview());
        });
    }

    @Transactional
    @PostMapping("/{token}/confirm")
    public Receipt confirm(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestHeader("Authorization") String auth,
                           @PathVariable UUID token) {
        policy.check(uid);
        guard.lockRow(uid);
        var rows=db.queryForList("select payload_enc,applied from finance_proposal where user_id=? and scope_key=? and token=? and expires_at>?",
                uid,scope(auth),token.toString(),clock.now().getEpochSecond());
        if(rows.isEmpty()) throw new ApiException(409,WalletApiMessages.BAN_XEM_TRUOC_KHONG_CON);
        String data=crypto.decryptText((String)rows.getFirst().get("payload_enc"));
        if(Boolean.TRUE.equals(rows.getFirst().get("applied"))) return new Receipt(data);
        String result;
        try { result=plans.commit(uid,plans.decode(data),today(uid)); }
        catch(IllegalArgumentException | ArithmeticException ex) {throw new ApiException(409,WalletApiMessages.CHUA_GHI.formatted(ex.getMessage()));}
        if(!result.startsWith(WalletApiMessages.DA)) throw new ApiException(409,result);
        db.update("update finance_proposal set applied=true,payload_enc=? where token=? and user_id=?",crypto.encryptText(result),token.toString(),uid);
        return new Receipt(result);
    }

    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    @DeleteMapping("/{token}")
    public void cancel(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestHeader("Authorization") String auth,@PathVariable UUID token) {
        db.update("delete from finance_proposal where token=? and user_id=? and scope_key=? and applied=false",token.toString(),uid,scope(auth));
    }
}
