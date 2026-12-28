package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.constants.DebtCodes;
import vn.botnhacviec.debt.constants.DebtLedgerMessages;
import vn.botnhacviec.debt.constants.DebtLedgerPatterns;
import vn.botnhacviec.debt.constants.DebtLimits;
import vn.botnhacviec.debt.dto.DebtEventView;
import vn.botnhacviec.debt.dto.DebtPaymentTotal;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.repository.DebtLedgerRepository;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.wallet.service.WalletService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class DebtLedgerServiceImpl implements DebtLedgerService {
    private final DebtLedgerRepository repository;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinancePolicyService policy;
    private final WalletService wallets;

    public DebtLedgerServiceImpl(DebtLedgerRepository repository,CryptoService crypto,TimeProvider time,FinancePolicyService policy, WalletService wallets) {
        this.wallets=wallets;
        this.policy=policy;
        this.repository = repository;
        this.crypto=crypto;
        this.time=time;
    }

    @Override
    public List<DebtView> all(long uid) {
        return repository.findPersonalDebtByUserId(uid);
    }

    @Override
    public List<DebtView> side(long uid,boolean receivable) {
        return all(uid).stream().filter(d->d.receivable()==receivable).toList();
    }

    private List<DebtEventView> events(long uid,String clause,Object... values) {
        var args=new ArrayList<Object>();
        args.add(uid);
        Collections.addAll(args,values);
        return repository.findDebtEventByUserId(clause, args.toArray());
    }

    @Override
    public List<DebtEventView> history(long uid,long id) {
        return events(uid,"and debt_id=?",id);
    }

    @Override
    @Transactional
    public DebtView create(long uid,String name,long value,LocalDate date,boolean receivable) {
        policy.check(uid);
        repository.lockAppUserById(uid);
        if(value<=0 || value>MoneyLimits.MAX_AMOUNT || name==null || name.length()>DebtLimits.MAX_NAME ||
                !DebtLedgerPatterns.CREATE_PATTERN.matcher(name).matches()) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,
                        DebtLedgerMessages.KIEM_TRA_TEN_VA_SO);
        if(side(uid,receivable).stream().anyMatch(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(name))))
            throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.TEN_DA_CO_TRONG_SO);
        return new DebtView(open(uid,name,value,date,receivable),name,value,0,receivable);
    }

    @Override
    public long open(long uid,String name,long value,LocalDate date,boolean receivable) {
        repository.insertPersonalDebt(uid, crypto.encryptText(name), value, receivable);
        long id=repository.findPersonalDebtByUserId2(uid);
        repository.insertDebtEvent(uid, id, value, time.now().getEpochSecond(), date);
        return id;
    }

    @Override
    public long repayments(long uid, LocalDate from, LocalDate until) {
        return principal(uid,from,until,false);
    }

    @Override
    public List<DebtPaymentTotal> payments(long uid, boolean receivable, LocalDate from, LocalDate until) {
        return repository.sumPaymentsByPerson(uid, receivable, from, until);
    }

    @Override
    public long principal(long uid,LocalDate from,LocalDate until,boolean receivable) {
        return repository.sumDebtEventByUserIdAndReceivableAndOccurredOn(from, from==null?new Object[]{uid,receivable}:new Object[]{uid,receivable,from,until});
    }

    @Override
    @Transactional
    public DebtEventView reverse(long uid,long eventId,long revision,UUID key) {
        policy.check(uid);
        repository.lockAppUserById(uid);
        var previous=events(uid,"and request_key=?",key.toString());
        if(!previous.isEmpty()) {
            var old=previous.getFirst();
            if(!DebtCodes.UNDO.equals(old.kind()) || !Long.valueOf(eventId).equals(old.reversalOf()))
                throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.MA_YEU_CAU_DA_DUNG);
            return old;
        }
        var rows=events(uid,"and id=?",eventId);
        if(rows.isEmpty()) throw ApiException.notFound(DebtLedgerMessages.KHONG_CO_GIAO_DICH_NAY);
        var event=rows.getFirst();
        if(!event.kind().equals(DebtCodes.PAY) || history(uid,event.debtId()).getFirst().id()!=eventId)
            throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.CHI_HOAN_TAC_KHOAN_TRA);
        return change(uid,event.debtId(),revision,DebtCodes.UNDO,0,event.day(),key);
    }

    @Override
    @Transactional
    public DebtEventView change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request) {
        return change(uid,id,revision,kind,value,date,request,null);
    }

    @Override
    @Transactional
    public DebtEventView change(long uid,long id,long revision,String kind,long value,LocalDate date,UUID request,Long wallet) {
        return Decision.firstOf(new DebtChange(uid, id, revision, kind, value, date, request, wallet), null,
                this::alreadyDone, this::checkVersion, this::calculate, this::store);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DebtChange {
        private final long uid;
        private final long id;
        private final long revision;
        private final String kind;
        private final long value;
        private LocalDate date;
        private final UUID request;
        private Long wallet;
        private long before;
        private long after;
        private long paid;
        private Long reversal;

        private DebtChange(long uid, long id, long revision, String kind, long value, LocalDate date, UUID request, Long wallet) {
            this.uid = uid;
            this.id = id;
            this.revision = revision;
            this.kind = kind;
            this.value = value;
            this.date = date;
            this.request = request;
            this.wallet = wallet;
        }
    }

    /** Yêu cầu gửi lại lần hai: trả về đúng lần đầu. */
    private Decision<DebtEventView> alreadyDone(DebtChange turn) {
        policy.check(turn.uid);
        repository.lockAppUserById(turn.uid);
        if(turn.request!=null) {
            var previous=events(turn.uid,"and request_key=?",turn.request.toString());
            if(!previous.isEmpty()) {
                DebtEventView e=previous.getFirst();
                if(e.debtId()!=turn.id || !e.kind().equals(turn.kind) || e.paid()!=turn.value || turn.wallet!=null && !turn.wallet.equals(e.walletId()))
                    throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.MA_YEU_CAU_DA_DUNG_2);
                return Decision.of(e);
            }
        }
        return Decision.next();
    }

    /** Khoản nợ còn đúng số dư đang xem không. */
    private Decision<DebtEventView> checkVersion(DebtChange turn) {
        var row=all(turn.uid).stream().filter(d->d.id()==turn.id).findFirst().orElseThrow(()->ApiException.notFound(DebtLedgerMessages.KHONG_CO_KHOAN_NO_NAY));
        if(row.revision()!=turn.revision) throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.SO_DU_DA_THAY_DOI);
        turn.before=row.amount();
        turn.after=0;
        turn.paid=0;
        turn.reversal=null;
        if(turn.value<0 || turn.value>MoneyLimits.MAX_AMOUNT) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.SO_TIEN_KHONG_HOP_LE);
        return Decision.next();
    }

    /** Tính số dư mới theo từng loại thay đổi. */
    private Decision<DebtEventView> calculate(DebtChange turn) {
        switch(turn.kind) {
            case DebtCodes.PAY -> {
                if(turn.value==0 || turn.value>turn.before) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.KIEM_TRA_SO_TIEN);
                if(turn.wallet==null) turn.wallet=wallets.primary(turn.uid);
                if(turn.wallet!=null) {
                    try { wallets.require(turn.uid,turn.wallet); }
                    catch(IllegalArgumentException e) { throw ApiException.notFound(DebtLedgerMessages.KHONG_CO_VI_NAY); }
                }
                turn.paid=turn.value;
                turn.after=turn.before-turn.paid;
            }
            case DebtCodes.SET -> turn.after=turn.value;
            case DebtCodes.BORROW -> turn.after=turn.before+turn.value;
            case DebtCodes.UNDO,DebtCodes.CORRECT -> {
                var last=history(turn.uid,turn.id).getFirst();
                if(!last.kind().equals(DebtCodes.PAY) || turn.value>last.beforeVnd())
                    throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.CHI_SUA_HOAC_HOAN_TAC);
                turn.wallet=last.walletId();
                turn.reversal=last.id();
                turn.paid=turn.value-last.paid();
                turn.after=last.beforeVnd()-turn.value;
                turn.date=last.day();
            }
            default -> throw new IllegalArgumentException(DebtLedgerMessages.KHONG_RO_LOAI_THAY_DOI);
        }
        return Decision.next();
    }

    /** Lưu số dư và ghi lịch sử. */
    private Decision<DebtEventView> store(DebtChange turn) {
        if(turn.after>MoneyLimits.MAX_AMOUNT) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.SO_DU_VUOT_GIOI_HAN);
        // V10 requires a positive amount. A closed debt keeps its last positive value internally.
        repository.updatePersonalDebtClosedAmountByUserIdAndId(turn.after==0, turn.after==0?turn.before:turn.after, turn.uid, turn.id);
        if(turn.after==0) repository.updateReminderStatusByUserIdAndDebtIdAndStatus(turn.uid, turn.id);
        repository.insertDebtEvent2(turn.uid, turn.id, turn.kind, turn.before, turn.after, turn.paid, turn.date, time.now()
                .getEpochSecond(), turn.reversal, turn.request==null?null:turn.request.toString(), turn.wallet);
        return Decision.of(history(turn.uid,turn.id).getFirst());
    }
}
