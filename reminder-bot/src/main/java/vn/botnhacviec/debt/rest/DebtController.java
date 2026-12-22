package vn.botnhacviec.debt.rest;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.config.AuthInterceptor;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.user.service.UserService;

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

    public record Payment(Long expectedVersion,java.math.BigDecimal amountVnd,Long walletId) {}

    public record Opening(String name,java.math.BigDecimal amountVnd,Boolean receivable) {}

    @PostMapping("/debts")
    public DebtLedgerService.Debt create(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody Opening input) {
        if(input.amountVnd()==null || input.amountVnd().stripTrailingZeros().scale()>0
                || input.amountVnd().compareTo(java.math.BigDecimal.valueOf(999999999999L))>0 || input.amountVnd().signum()<=0)
            throw new ApiException(422,"Nhập số tiền nguyên dương bằng đồng.");
        var user=users.find(uid).orElseThrow(()->ApiException.notFound("Không tìm thấy tài khoản."));
        return ledger.create(uid,input.name(),input.amountVnd().longValueExact(),time.nowIn(user.zone()).toLocalDate(),Boolean.TRUE.equals(input.receivable()));
    }

    @GetMapping("/debts")
    public List<DebtLedgerService.Debt> list(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return ledger.all(uid);
    }

    @GetMapping("/debts/{id}/events")
    public List<DebtLedgerService.Event> events(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        var rows=ledger.history(uid,id);
        if(rows.isEmpty()) throw ApiException.notFound("Không có khoản nợ này.");
        return rows;
    }

    public record Reversal(Long expectedVersion) {}

    @PostMapping("/debt-events/{id}/reverse")
    public DebtLedgerService.Event undo(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,
                                 @RequestHeader("Idempotency-Key") UUID key,@RequestBody Reversal input) {
        if(input.expectedVersion()==null) throw new ApiException(422,"Thiếu phiên bản số dư.");
        return ledger.reverse(uid,id,input.expectedVersion(),key);
    }

    @PostMapping("/debts/{id}/repayments")
    public DebtLedgerService.Event pay(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,
                                @RequestHeader("Idempotency-Key") UUID key,@RequestBody Payment input) {
        if(input.expectedVersion()==null || input.amountVnd()==null || input.amountVnd().signum()<=0
                || input.amountVnd().stripTrailingZeros().scale()>0 || input.amountVnd().compareTo(java.math.BigDecimal.valueOf(999999999999L))>0)
            throw new ApiException(422,"Kiểm tra số tiền trả.");
        var user=users.find(uid).orElseThrow(()->ApiException.notFound("Không tìm thấy tài khoản."));
        return ledger.change(uid,id,input.expectedVersion(),"PAY",input.amountVnd().longValueExact(),
                time.nowIn(user.zone()).toLocalDate(),key,input.walletId());
    }
}
