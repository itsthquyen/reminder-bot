package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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
import vn.botnhacviec.expense.service.FinancePolicyService;
import vn.botnhacviec.language.utils.ChatLanguage;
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
                !DebtLedgerPatterns.CREATE_PATTERN.matcher(name).matches()) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.KIEM_TRA_TEN_VA_SO);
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
        policy.check(uid);
        repository.lockAppUserById(uid);
        if(request!=null) {
            var previous=events(uid,"and request_key=?",request.toString());
            if(!previous.isEmpty()) {
                DebtEventView e=previous.getFirst();
                if(e.debtId()!=id || !e.kind().equals(kind) || e.paid()!=value || wallet!=null && !wallet.equals(e.walletId()))
                    throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.MA_YEU_CAU_DA_DUNG_2);
                return e;
            }
        }
        var row=all(uid).stream().filter(d->d.id()==id).findFirst().orElseThrow(()->ApiException.notFound(DebtLedgerMessages.KHONG_CO_KHOAN_NO_NAY));
        if(row.revision()!=revision) throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.SO_DU_DA_THAY_DOI);
        long before=row.amount(), after, paid=0;
        Long reversal=null;
        if(value<0 || value>MoneyLimits.MAX_AMOUNT) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.SO_TIEN_KHONG_HOP_LE);
        switch(kind) {
            case DebtCodes.PAY -> {
                if(value==0 || value>before) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.KIEM_TRA_SO_TIEN);
                if(wallet==null) wallet=wallets.primary(uid);
                if(wallet!=null) {
                    try { wallets.require(uid,wallet); }
                    catch(IllegalArgumentException e) { throw ApiException.notFound(DebtLedgerMessages.KHONG_CO_VI_NAY); }
                }
                paid=value;
                after=before-paid;
            }
            case DebtCodes.SET -> after=value;
            case DebtCodes.BORROW -> after=before+value;
            case DebtCodes.UNDO,DebtCodes.CORRECT -> {
                var last=history(uid,id).getFirst();
                if(!last.kind().equals(DebtCodes.PAY) || value>last.beforeVnd())
                    throw new ApiException(HttpCodes.CONFLICT,DebtLedgerMessages.CHI_SUA_HOAC_HOAN_TAC);
                wallet=last.walletId();
                reversal=last.id();
                paid=value-last.paid();
                after=last.beforeVnd()-value;
                date=last.day();
            }
            default -> throw new IllegalArgumentException(DebtLedgerMessages.KHONG_RO_LOAI_THAY_DOI);
        }
        if(after>MoneyLimits.MAX_AMOUNT) throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,DebtLedgerMessages.SO_DU_VUOT_GIOI_HAN);
        // V10 requires a positive amount. A closed debt keeps its last positive value internally.
        repository.updatePersonalDebtClosedAmountByUserIdAndId(after==0, after==0?before:after, uid, id);
        if(after==0) repository.updateReminderStatusByUserIdAndDebtIdAndStatus(uid, id);
        repository.insertDebtEvent2(uid, id, kind, before, after, paid, date, time.now().getEpochSecond(), reversal, request==null?null:request.toString(), wallet);
        return history(uid,id).getFirst();
    }
}
