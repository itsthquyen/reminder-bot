package vn.botnhacviec.spending;

import org.springframework.web.bind.annotation.*;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.user.UserService;
import vn.botnhacviec.web.ApiException;
import vn.botnhacviec.web.AuthInterceptor;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/app")
public class DebtController {
    private final DebtLedger ledger;
    private final TimeProvider time;
    private final UserService users;

    DebtController(DebtLedger ledger,TimeProvider time,UserService users) {
        this.ledger=ledger;
        this.time=time;
        this.users=users;
    }

    public record Payment(Long expectedVersion,java.math.BigDecimal amountVnd,Long walletId) {}

    public record Opening(String name,java.math.BigDecimal amountVnd,Boolean receivable) {}

    @PostMapping("/debts")
    public DebtLedger.Debt create(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@RequestBody Opening input) {
        if(input.amountVnd()==null || input.amountVnd().stripTrailingZeros().scale()>0
                || input.amountVnd().compareTo(java.math.BigDecimal.valueOf(999999999999L))>0 || input.amountVnd().signum()<=0)
            throw new ApiException(422,"Nhập số tiền nguyên dương bằng đồng.");
        var user=users.find(uid).orElseThrow(()->ApiException.notFound("Không tìm thấy tài khoản."));
        return ledger.create(uid,input.name(),input.amountVnd().longValueExact(),time.nowIn(user.zone()).toLocalDate(),Boolean.TRUE.equals(input.receivable()));
    }

    @GetMapping("/debts")
    public List<DebtLedger.Debt> list(@RequestAttribute(AuthInterceptor.USER_ID) Long uid) {
        return ledger.all(uid);
    }

    @GetMapping("/debts/{id}/events")
    public List<DebtLedger.Event> events(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id) {
        var rows=ledger.history(uid,id);
        if(rows.isEmpty()) throw ApiException.notFound("Không có khoản nợ này.");
        return rows;
    }

    public record Reversal(Long expectedVersion) {}

    @PostMapping("/debt-events/{id}/reverse")
    public DebtLedger.Event undo(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,
                                 @RequestHeader("Idempotency-Key") UUID key,@RequestBody Reversal input) {
        if(input.expectedVersion()==null) throw new ApiException(422,"Thiếu phiên bản số dư.");
        return ledger.reverse(uid,id,input.expectedVersion(),key);
    }

    @PostMapping("/debts/{id}/repayments")
    public DebtLedger.Event pay(@RequestAttribute(AuthInterceptor.USER_ID) Long uid,@PathVariable long id,
                                @RequestHeader("Idempotency-Key") UUID key,@RequestBody Payment input) {
        if(input.expectedVersion()==null || input.amountVnd()==null || input.amountVnd().signum()<=0
                || input.amountVnd().stripTrailingZeros().scale()>0 || input.amountVnd().compareTo(java.math.BigDecimal.valueOf(999999999999L))>0)
            throw new ApiException(422,"Kiểm tra số tiền trả.");
        var user=users.find(uid).orElseThrow(()->ApiException.notFound("Không tìm thấy tài khoản."));
        return ledger.change(uid,id,input.expectedVersion(),"PAY",input.amountVnd().longValueExact(),
                time.nowIn(user.zone()).toLocalDate(),key,input.walletId());
    }
}
