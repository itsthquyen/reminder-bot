package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.constants.PlannerWords;
import vn.botnhacviec.planner.domain.Board.Claim;
import vn.botnhacviec.planner.domain.Board.Flow;
import vn.botnhacviec.planner.domain.Cash;
import vn.botnhacviec.planner.domain.PlannerRejectedException;
import vn.botnhacviec.planner.domain.Turn;
import vn.botnhacviec.planner.repository.PlannerLedgerRepository;
import vn.botnhacviec.planner.service.FinancePlannerService;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static vn.botnhacviec.planner.constants.FinancesText.*;
import static vn.botnhacviec.planner.utils.PlannerInput.*;

@Service
public class FinancePlannerServiceImpl implements FinancePlannerService {
    private final PlannerLedgerRepository db;
    public FinancePlannerServiceImpl(PlannerLedgerRepository db) { this.db=db; }

    @Override
    public String handle(Turn t) {
        db.lock(t.uid);
        var cash=db.cash(t.uid,t.today);
        t.proof+=cash;
        var result=switch(t.id) {
            case PlannerFeature.DEPOSIT, PlannerFeature.COMPANY_ADVANCE -> claim(t,cash);
            case PlannerFeature.REFUND -> refund(t);
            case PlannerFeature.SPLIT_ORDER -> split(t,cash.id());
            case PlannerFeature.RECONCILE -> match(t);
            case PlannerFeature.COUNT_CASH -> {
                long count=t.arg(1).equals("0")?0:money(t.arg(1));
                long delta=Math.subtractExact(count,cash.balance());
                String msg=VI_MAC_DINH+cash.balance()+" → "+count+CHENH+delta;
                if(delta==0 || !t.has(2)) yield msg+THEM_LY_DO_DE_DIEU_CHINH;
                yield t.write(msg+" · "+t.arg(2),()->db.adjust(t.uid,cash.id(),t.today,delta,t.arg(2)));
            }
            case PlannerFeature.TRIP_RECEIPTS -> receipts(t);
            case PlannerFeature.CASH_FLOW, PlannerFeature.IF_BUY -> forecast(t,cash.balance());
            case PlannerFeature.CLOSE_MONTH -> close(t);
            default -> throw new PlannerRejectedException(SAI_THAO_TAC);
        };
        if(t.changed && t.id!=PlannerFeature.CLOSE_MONTH && t.id!=PlannerFeature.CASH_FLOW && t.id!=PlannerFeature.TRIP_RECEIPTS
                && t.id!=PlannerFeature.RECONCILE)
            check(!db.closed(t.uid,t.today),THANG_NAY_DA_KHOA_SO);
        return result;
    }

    private String claim(Turn t,Cash cash) {
        var claims=t.board.claims;
        boolean company=t.id==PlannerFeature.COMPANY_ADVANCE;
        if(!t.has(1)) return lines(claims.entrySet().stream().filter(e->e.getValue().company()==company)
                .map(e->e.getKey()+CON+(e.getValue().amount()-e.getValue().returned())+" "+e.getValue().receipts()).toList());
        String key=(company?UNG_HO:DAT_COC)+t.key(1);
        var old=claims.get(key);
        long delta;
        if(old==null) {
            long amount=money(t.arg(2));
            claims.put(key,new Claim(amount,0,company,new ArrayList<>()));
            delta=-amount;
        } else {
            check(t.key(2).equals(PlannerWords.NHAN),DA_CO_KHOAN_NAY_DUNG_NHAN_SO);
            delta=money(t.arg(3));
            check(delta<=old.amount()-old.returned(),VUOT_KHOAN_PHAI_NHAN);
            old.receipts().add(t.today+" +"+delta);
            claims.put(key,new Claim(old.amount(),old.returned()+delta,company,old.receipts()));
        }
        var c=claims.get(key);
        return t.write(key+VI+delta+CON_PHAI_NHAN+(c.amount()-c.returned()),
                ()->db.adjust(t.uid,cash.id(),t.today,delta,key));
    }

    private String refund(Turn t) {
        long id=Long.parseLong(t.arg(1));
        var rows=db.entries(t.uid,null,id);
        check(!rows.isEmpty(),KHONG_CO_DON_NAY);
        var e=rows.getFirst();
        long amount=money(t.arg(2));
        long net=e.amount()-e.refunded()-amount;
        check(net>=0,HOAN_QUA_SO_CON_LAI);
        return t.write(HOAN+amount+" · #"+id+" "+e.title()+CHI_RONG+net,
                ()->db.refund(t.uid,id,amount,t.today));
    }

    private String split(Turn t,Long wallet) {
        long total=money(t.arg(2));
        Map<String,Long> parts=new LinkedHashMap<>();
        for(String item:t.arg(3).split(",")) {
            var pair=item.split(":");
            check(pair.length==2 && !pair[0].isBlank(),KIEM_TRA_TUNG_MUC);
            check(parts.putIfAbsent(pair[0].strip(),money(pair[1]))==null,TRUNG_MUC);
        }
        check(parts.size()>1 && parts.values().stream().mapToLong(Long::longValue).sum()==total,TONG_CAC_PHAN_KHONG_KHOP);
        return t.write(t.arg(1)+" · "+total+" "+parts,()->t.result=" #"+db.split(t.uid,wallet,t.today,t.arg(1),total,parts));
    }

    private String match(Turn t) {
        var day=t.date(t.arg(1));
        var entries=db.entries(t.uid,day,null);
        if(!t.has(2)) return lines(entries.stream().map(e->"#"+e.id()+" "+e.title()+" "+e.amount()+" "+e.source()
                +(entries.stream().anyMatch(x->x.id()!=e.id() && x.amount()==e.amount())?CO_THE_TRUNG:"")).toList());
        check(!db.closed(t.uid,day),THANG_DA_KHOA);
        var ids=Arrays.stream(t.arg(2).split(",")).map(String::strip).map(Long::valueOf).distinct().toList();
        check(ids.size()>=2 && ids.size()<=PlannerLimits.MAX_MERGED_ENTRIES,CHON_2_HOAC_3_MA_GIU_MA);
        var selected=ids.stream().map(id->need(entries.stream().filter(e->e.id()==id).findFirst().orElse(null))).toList();
        var first=selected.getFirst();
        for(var e:selected.subList(1,selected.size())) {
            check(!e.linked() && e.refunded()==0 && e.amount()==first.amount() && Objects.equals(e.wallet(),first.wallet()),
                    KHONG_GHEP_KHOAN_LIEN_KET_KHAC_VI);
            t.actions.add(()->db.merge(t.uid,first.id(),e.id()));
        }
        return t.write(GIU+first.id()+GHEP_VA_XOA_CAC_DONG_TRUNG_SAU+lines(selected));
    }

    private String receipts(Turn t) {
        var trip=db.trip(t.uid,t.arg(1));
        String prefix="file-"+t.key(1)+"-";
        if(t.has(2)) {
            check(trip.stream().anyMatch(s->s.startsWith(t.arg(2)+" | ")),KHONG_THUOC_CHUYEN_DI_NAY);
            check(db.photo(t.uid,Long.parseLong(t.arg(3))),THIEU_ANH);
            t.board.minutes.put(prefix+t.arg(2),t.arg(3));
            return t.write(CHUNG_TU+t.arg(2)+" "+t.arg(3));
        }
        return MA_NGAY_MUC_TIEN_CHUNG_TU_N+lines(trip.stream()
                .map(s->{
                    String ref=t.board.minutes.get(prefix+s.substring(0,s.indexOf(' ')));
                    return s+" | "+(ref!=null && db.photo(t.uid,Long.parseLong(ref))?"#"+ref:THIEU_ANH);
                }).toList());
    }

    private String forecast(Turn t,long balance) {
        var flows=t.board.flows;
        if(t.id==PlannerFeature.CASH_FLOW && Set.of(PlannerWords.THU,PlannerWords.CHI,PlannerWords.BO).contains(t.key(1))) {
            if(t.key(1).equals(PlannerWords.BO)) {
                need(flows.remove(t.key(2)));
                return t.write(BO_DU_KIEN+t.arg(2));
            }
            var flow=new Flow(t.date(t.arg(3)),money(t.arg(4))*(t.key(1).equals(PlannerWords.CHI)?-1:1));
            flows.put(t.key(2),flow);
            return t.write(DU_KIEN+t.arg(2)+" "+flow.day()+" "+flow.amount());
        }
        long cost=t.id==PlannerFeature.IF_BUY?money(t.arg(1)):0;
        var end=t.date(t.arg(t.id==PlannerFeature.IF_BUY?2:1));
        check(!end.isBefore(t.today) && !end.isAfter(t.today.plusDays(PlannerLimits.MAX_FORECAST_DAYS)),CHON_TOI_DA_31_NGAY_TOI);
        var out=new ArrayList<String>();
        out.add(VI_MAC_DINH+balance+CHI_TINH_DU_KIEN_DA_NHAP_THU+cost);
        for(var d=t.today;!d.isAfter(end);d=d.plusDays(1)) {
            List<String> labels=new ArrayList<>();
            for(var item:flows.entrySet()) if(item.getValue().day().equals(d)) {
                balance=Math.addExact(balance,item.getValue().amount());
                labels.add(item.getKey());
            }
            long after=Math.subtractExact(balance,cost);
            out.add(d+" "+labels+" "+balance+(cost>0?" → "+after:"")+(after<0?THIEU_TIEN:""));
        }
        return lines(out);
    }

    private String close(Turn t) {
        var day=YearMonth.parse(t.arg(1)).atDay(1);
        boolean close=!t.has(2);
        check(close!=db.closed(t.uid,day),TRANG_THAI_SO_KHONG_DOI);
        if(!close) check(t.key(2).equals(PlannerWords.MO) && t.has(3),MO_SO_CAN_LY_DO);
        return t.write((close?KHOA_SO:MO_SO+t.arg(3)+" ")+t.arg(1),()->db.close(t.uid,day,close));
    }
}
