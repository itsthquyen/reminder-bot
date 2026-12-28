package vn.botnhacviec.debt.rest;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.debt.constants.DebtApiMessages;
import vn.botnhacviec.debt.constants.DebtCodes;
import vn.botnhacviec.debt.dto.DebtEventView;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.user.service.UserService;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/app")
public class DebtController {
    private final DebtLedgerService ledger;
    private final TimeProvider time;
    private final UserService users;

    public DebtController(DebtLedgerService ledger,TimeProvider time,UserService users) {
        this.ledger=ledger;
        this.time=time;
        this.users=users;
    }

    public record Payment(Long expectedVersion,BigDecimal amountVnd,Long walletId) {}

    public record Opening(String name,BigDecimal amountVnd,Boolean receivable) {}

    @PostMapping("/debts")
    public DebtView create(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody Opening input) {
        if(input.amountVnd()==null || input.amountVnd().stripTrailingZeros().scale()>0
                || input.amountVnd().compareTo(BigDecimal.valueOf(MoneyLimits.MAX_AMOUNT))>0 || input.amountVnd().signum()<=0)
            throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtApiMessages.NHAP_SO_TIEN_NGUYEN_DUONG);
        var user=users.find(uid).orElseThrow(()->ApiException.notFound(DebtApiMessages.KHONG_TIM_THAY_TAI_KHOAN));
        return ledger.create(uid,input.name(),input.amountVnd().longValueExact(),time.nowIn(user.zone()).toLocalDate(),Boolean.TRUE.equals(input.receivable()));
    }

    @GetMapping("/debts")
    public List<DebtView> list(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return ledger.all(uid);
    }

    @GetMapping("/debts/{id}/events")
    public List<DebtEventView> events(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        var rows=ledger.history(uid,id);
        if(rows.isEmpty()) throw ApiException.notFound(DebtApiMessages.KHONG_CO_KHOAN_NO_NAY);
        return rows;
    }

    public record Reversal(Long expectedVersion) {}

    @PostMapping("/debt-events/{id}/reverse")
    public DebtEventView undo(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,
                                 @RequestHeader("Idempotency-Key") UUID key,@RequestBody Reversal input) {
        if(input.expectedVersion()==null) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtApiMessages.THIEU_PHIEN_BAN_SO_DU);
        return ledger.reverse(uid,id,input.expectedVersion(),key);
    }

    @PostMapping("/debts/{id}/repayments")
    public DebtEventView pay(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,
                                @RequestHeader("Idempotency-Key") UUID key,@RequestBody Payment input) {
        if(input.expectedVersion()==null || input.amountVnd()==null || input.amountVnd().signum()<=0
                || input.amountVnd().stripTrailingZeros().scale()>0 || input.amountVnd().compareTo(BigDecimal.valueOf(MoneyLimits.MAX_AMOUNT))>0)
            throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtApiMessages.KIEM_TRA_SO_TIEN);
        var user=users.find(uid).orElseThrow(()->ApiException.notFound(DebtApiMessages.KHONG_TIM_THAY_TAI_KHOAN));
        return ledger.change(uid,id,input.expectedVersion(),DebtCodes.PAY,input.amountVnd().longValueExact(),
                time.nowIn(user.zone()).toLocalDate(),key,input.walletId());
    }
}
