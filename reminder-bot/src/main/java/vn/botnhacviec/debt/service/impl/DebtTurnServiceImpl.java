package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.debt.constants.DebtCodes;
import vn.botnhacviec.debt.constants.DebtConversationMessages;
import vn.botnhacviec.debt.constants.DebtConversationPatterns;
import vn.botnhacviec.debt.constants.DebtLimits;
import vn.botnhacviec.debt.constants.DebtWords;
import vn.botnhacviec.debt.dto.DebtView;
import vn.botnhacviec.debt.service.DebtLedgerService;
import vn.botnhacviec.debt.service.DebtReplyService;
import vn.botnhacviec.debt.service.DebtTurnService;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.LocalDate;
import java.util.List;

import static vn.botnhacviec.debt.utils.DebtText.folded;
import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class DebtTurnServiceImpl implements DebtTurnService {

    private final DebtReplyService replies;
    private final DebtLedgerService ledger;

    public DebtTurnServiceImpl(DebtReplyService replies, DebtLedgerService ledger) {
        this.replies = replies;
        this.ledger = ledger;
    }

    private String incoming(long uid,String text,String f,boolean question,LocalDate today,FinanceContext s,long now) {
        boolean list=DebtConversationPatterns.NHUNG_AI_DANG_CON.matcher(f).matches();
        if(list) {
            var rows=ledger.side(uid,true).stream().filter(d->d.amount()>0).toList();
            s.debt(rows.size()==1?rows.getFirst().id():0);
            return replies.report(rows,true);
        }
        var owes=DebtConversationPatterns.OWES.matcher(f);
        var returned=DebtConversationPatterns.RETURNED.matcher(f);
        var loan=DebtConversationPatterns.LEND.matcher(f);
        boolean pay=returned.matches(), lend=loan.matches();
        if(!pay && !lend && !owes.matches()) return null;
        var m=pay?returned:lend?loan:owes;
        String name=text.substring(m.start(1),m.end(1)).strip();
        if(!name.equals(DebtConversationPatterns.NAME_LIKE_ME) && DebtConversationPatterns.TOI_MINH_TUI_EM.matcher(ChatLanguage.fold(name)).matches()) return DebtConversationPatterns.GUIDE;
        String price=m.group(m.groupCount());
        var matches=ledger.side(uid,true).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
        if(matches.size()>1) return DebtConversationMessages.TRUNG_TEN_TRONG_SO_PHAI;
        DebtView d=matches.isEmpty()?null:matches.getFirst();
        if(!pay && !lend && (price==null || DebtConversationPatterns.BAO_NHIEU_TIEN_BN.matcher(price).matches())) {
            s.debt(d==null?0:d.id());
            return d==null?DebtConversationMessages.CHUA_CO_KHOAN_PHAI_THU.formatted(name):replies.balance(d,d.amount());
        }
        if(question || price==null || f.contains(DebtWords.SAU_CHUA_) || text.contains("\n")) return DebtConversationMessages.CHUA_GHI_DUNG_AI_NO;
        boolean full=pay && DebtConversationPatterns.HET_NO_NOT.matcher(price).matches();
        long amount=full && d!=null?d.amount():replies.amount(price);
        if(amount<=0) return DebtConversationMessages.CHUA_GHI_VI_DU_NAM;
        if(d==null) {
            if(pay) return DebtConversationMessages.CHUA_THAY_TRONG_SO_PHAI.formatted(name);
            if(ledger.side(uid,true).stream().anyMatch(other->ChatLanguage.fold(other.name()).equals(ChatLanguage.fold(name))))
                return DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG;
            s.debt(ledger.open(uid,name,amount,today,true));
            return DebtConversationMessages.DA_GHI_KHOAN_PHAI_THU.formatted(name, money(amount));
        }
        if(pay && amount>d.amount()) return DebtConversationMessages.VUOT_KHOAN_PHAI_THU_CHUA.formatted(money(amount-d.amount()));
        boolean extra=lend && loan.group(2)!=null;
        if(extra && d.amount()>MoneyLimits.MAX_AMOUNT-amount) return DebtConversationPatterns.GUIDE;
        if(!pay && !extra && d.amount()==amount) { s.debt(d.id());return replies.balance(d,d.amount()); }
        var last=ledger.history(uid,d.id()).getFirst();
        if(!pay || full || amount==d.amount() || last.paid()==amount && now-last.createdAt()<120)
            return replies.preview(s,d,pay?DebtCodes.PAY:extra?DebtCodes.BORROW:DebtCodes.SET,amount,now);
        return replies.apply(uid,s,d,DebtCodes.PAY,amount,today);
    }

    @Override
    public String handleTurn(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction pending,long now) {
        String text=DebtConversationPatterns.HANDLE_PATTERN.matcher(raw.strip().replaceAll("\\s+"," ")).replaceFirst("").strip();
        String f=folded(text);
        if(DebtConversationPatterns.SO_NO_DANH_SACH.matcher(f).matches()) {
            state.debt(0);
            return replies.report(ledger.side(uid,false).stream().filter(d->d.amount()>0).toList(),false);
        }
        boolean opposite=DebtConversationPatterns.NO_TRA_LAI_TOI.matcher(text).matches();
        if((!DebtConversationPatterns.ACTION.matcher(f).find() || opposite && !f.startsWith(DebtWords.TOI_) && !f.startsWith(DebtWords.DA_TRA_)) && !f.startsWith(DebtWords.LICH_SU_)) {
            String incoming=incoming(uid,text,f,raw.contains("?") || raw.contains("\n"),today,state,now);
            if(incoming!=null) return incoming;
        }
        boolean follow=state.debt!=0;
        if(pending!=null && pending.action().equals(DebtCodes.PAY_AMOUNT) && MONEY.matcher(f).matches() && !raw.contains("?")) return payAsked(uid, f, state, pending, now);
        if(!raw.contains("?") && DebtConversationPatterns.TOI_MINH_TUI_DA_2.matcher(f).matches()
                && !DebtConversationPatterns.NOT_HET_ROI_CHUA.matcher(f).matches()) {
            var prefix=DebtConversationPatterns.TOI_MINH_TUI_DA_3.matcher(f);
            if(prefix.find()){
                String who=text.substring(prefix.end());
                var matched=ledger.side(uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(who)).toList();
                if(matched.size()==1) {
                    DebtView d=matched.getFirst();
                    state.debt(d.id());
                    state.ask(DebtCodes.PAY_AMOUNT,d.id(),d.revision(),0,"",now);
                    return DebtConversationMessages.BAN_VUA_TRA_BAO_NHIEU.formatted(d.name(), money(d.amount()));
                }
            }
        }
        if(follow && DebtConversationPatterns.THE_VAY_CON_1.matcher(f).matches() && !MoneyIntent.money(f)) {
            DebtView current=replies.find(uid,state.debt);
            String who=DebtConversationPatterns.THI_SAO_NHIEU_VAY.matcher(DebtConversationPatterns.THE_VAY_CON_BEN.matcher(f).replaceFirst("")).replaceFirst("");
            if(current!=null && !DebtConversationPatterns.BAO_NHIEU_AI_LAI.matcher(who).matches()) {
                var matches=ledger.side(uid,current.receivable()).stream().filter(d->folded(d.name()).equals(who)).toList();
                if(matches.size()==1) {
                    DebtView d=matches.getFirst();
                    state.debt(d.id());
                    return replies.balance(d,d.amount());
                }
                if(matches.size()>1) return DebtConversationMessages.CO_NHIEU_TEN_GAN_GIONG;
            }
        }
        if(DebtConversationPatterns.TONG_HOP_XEM_CONG.matcher(f).matches()) return summary(uid, state);
        if(follow && DebtConversationPatterns.THE_CON_AI_NUA.matcher(f).matches()) return others(uid, f, state);
        if(pending!=null && pending.action().equals(DebtCodes.MORE_DEBT) && !raw.contains("?")
                && DebtConversationPatterns.TRA_THEM_DA_VAY.matcher(f).matches()) return resolveExtra(uid, f, state, pending, now);
        if(follow && DebtConversationPatterns.CONG_THEM_NUA.matcher(f).matches() && !raw.contains("?")) {
            var d=replies.find(uid,state.debt);
            long value=replies.amount(f.substring(f.lastIndexOf(' ')+1));
            if(d!=null && value>0) {
                state.ask(DebtCodes.MORE_DEBT,d.id(),d.revision(),value,"",now);
                return DebtConversationMessages.VOI_LA_CHUA_GHI.formatted(d.name(), money(value), (d.receivable()?DebtConversationMessages.NHAN_LAI_HAY_CHO_VAY:DebtConversationMessages.TRA_THEM_HAY_VAY));
            }
        }
        if(follow && DebtConversationPatterns.NHAM_2.matcher(f).matches()) f=DebtConversationPatterns.NHAM_3.matcher(f).replaceFirst(DebtConversationMessages.NHAM_TRA);
        if(follow && DebtConversationPatterns.CON_BAO_NHIEU_TIEN.matcher(f).matches()) {
            DebtView d=replies.find(uid,state.debt);
            return d==null?DebtConversationPatterns.GUIDE:replies.balance(d,d.amount());
        }
        if(DebtConversationPatterns.LICH_SU_TRA_NO.matcher(f).matches()) return history(uid, f, state);
        if(pending!=null && pending.action().equals(DebtCodes.WHO)) {
            var choices=ledger.side(uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(text)).toList();
            if(choices.size()==1) return replies.preview(state, choices.getFirst(),DebtCodes.PAY,pending.amount(),now);
        }
        if(pending!=null && pending.action().startsWith("DEBT_") && (DebtConversationPatterns.DONG_XAC_NHAN_CO_2.matcher(f).matches() || pending.action().equals(DebtCodes.DEBT_PAY) && DebtConversationPatterns.UH_VANG_DA_TRA.matcher(f).matches()) && !raw.contains("?")) {
            DebtView d=replies.find(uid,pending.target());
            if(d==null || d.revision()!=pending.revision()) return DebtConversationMessages.SO_DU_DA_THAY_DOI_2;
            return replies.apply(uid,state,d,pending.action().substring(5),pending.amount(),today);
        }
        if(follow && !raw.contains("?") && (DebtConversationPatterns.THOI_HOAN_TAC_HUY.matcher(f).matches()
                || DebtConversationPatterns.NHAM_LUC_NAY_DA.matcher(f).matches())) return fixLastPayment(uid, f, state, now);
        if(DebtConversationPatterns.TRA_LAI_TOI_MINH.matcher(f).matches() && MoneyIntent.money(f)
                && (!DebtConversationPatterns.ACTION.matcher(f).find() || DebtConversationPatterns.TRA_LAI_TOI_MINH_2.matcher(text).matches()))
            return DebtConversationMessages.DAY_LA_TIEN_NGUOI_KHAC;
        if(DebtConversationPatterns.TOI_MINH_TRA.matcher(text).matches() || f.startsWith(DebtWords.TRA_SUA_)) return null;
        var a=DebtConversationPatterns.ACTION.matcher(f);
        if(!a.find()) return null;
        String rest=text.substring(a.end()).strip();
        String folded=folded(rest);
        boolean set=a.group(1)!=null, borrow=a.group(2)!=null, paying=a.group(3)!=null;
        if(paying && (DebtConversationPatterns.TIEN_PHI_LUONG_HOA.matcher(folded).matches() && !a.group().contains(DebtWords.TRA_NO)
                || !MoneyIntent.money(f) && !f.contains(DebtWords.TRA_HET) && !f.contains(DebtWords.TRA_NOT) && !f.contains(DebtWords.TRA_NO))) return null;
        var query=DebtConversationPatterns.QUERY.matcher(folded);
        if(set && query.find()) {
            String name=rest.substring(0,query.start());
            var rows=ledger.side(uid,false).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
            state.debt(rows.size()==1?rows.getFirst().id():0);
            return replies.report(rows,false);
        }
        if(raw.contains("?") || raw.contains("\n") || DebtConversationPatterns.CHUA_KHONG_SE_DU.matcher(f).matches()) return DebtConversationPatterns.GUIDE;
        boolean full=paying && DebtConversationPatterns.HET_NOT.matcher(a.group(3)).matches();
        long amount=0;
        String name=rest;
        if(!full) {
            var m=MONEY.matcher(folded);
            if(!m.find() || m.end()!=folded.length() || m.start()>0 && rest.charAt(m.start()-1)!=' ') return DebtConversationPatterns.GUIDE;
            amount=replies.amount(m.group());
            if(amount<0) return DebtConversationPatterns.GUIDE;
            name=rest.substring(0,m.start()).strip();
        }
        boolean uncertain=paying && !DebtConversationPatterns.DA_VUA_MOI.matcher(a.group(3)).matches();
        if(name.isBlank() && paying && !follow && !full) {
            state.ask(DebtCodes.WHO,0,0,amount,"",now);
            return DebtConversationMessages.BAN_DA_TRA_CHO_AI.formatted(money(amount));
        }
        if(!name.isBlank() && (name.length()>DebtLimits.MAX_NAME || !DebtConversationPatterns.HANDLE_TURN_PATTERN.matcher(name).matches()
                || DebtConversationPatterns.AI_VA_THEM_HAY.matcher(ChatLanguage.fold(name)).matches())) return DebtConversationPatterns.GUIDE;
        String exact=name;
        var matches=ledger.side(uid,false).stream().filter(d->exact.isBlank()?d.id()==state.debt:d.name().equalsIgnoreCase(exact)).toList();
        if(matches.size()>1) return DebtConversationMessages.CO_NHIEU_NGUOI_TRUNG_TEN;
        if(matches.isEmpty()) {
            if(paying) return DebtConversationMessages.KHONG_TIM_THAY_KHOAN_NO;
            if(name.isBlank()) return DebtConversationPatterns.GUIDE;
            if(ledger.side(uid,false).stream().anyMatch(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(exact))))
                return DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG_2;
            state.debt(ledger.open(uid,name,amount,today,false));
            return DebtConversationMessages.DA_CAP_NHAT_SO_NO.formatted(replies.owed(name,amount));
        }
        DebtView d=matches.getFirst();
        if(full) amount=d.amount();
        if(uncertain) {
            if(amount<=0 || amount>d.amount()) return DebtConversationPatterns.GUIDE;
            state.ask(DebtCodes.DEBT_PAY,d.id(),d.revision(),amount,"",now);
            return DebtConversationMessages.BAN_DA_TRA_HAY_MUON.formatted(d.name(), money(amount));
        }
        if(paying && (amount==0 || amount>d.amount()))
            return DebtConversationMessages.CHUA_GHI_SO_TIEN_VUOT.formatted(replies.balance(d,d.amount()), money(amount-d.amount()));
        if(set && d.amount()==amount) { state.debt(d.id()); return replies.owed(d.name(),amount); }
        if(borrow && amount>MoneyLimits.MAX_AMOUNT-d.amount()) return DebtConversationPatterns.GUIDE;
        String kind=set?DebtCodes.SET:borrow?DebtCodes.BORROW:DebtCodes.PAY;
        var last=ledger.history(uid,d.id()).getFirst();
        if(set || full || paying && amount==d.amount() || (last.kind().equals(kind) || borrow && last.kind().equals(DebtCodes.OPENING)) &&
                Math.abs(last.afterVnd()-last.beforeVnd())==amount && now-last.createdAt()<120)
            return replies.preview(state,d,kind,amount,now);
        return replies.apply(uid,state,d,kind,amount,today);
    }

    /** Tổng phải trả và phải thu, kèm từng người. */
    private String summary(long uid, FinanceContext state) {
        var all=ledger.all(uid);
        long owed=all.stream().filter(d->!d.receivable()).mapToLong(DebtView::amount).reduce(0,Math::addExact);
        long due=all.stream().filter(DebtView::receivable).mapToLong(DebtView::amount).reduce(0,Math::addExact);
        state.debt(0);
        var out=new StringBuilder(DebtConversationMessages.CONG_NO_PHAI_TRA).append(money(owed)).append(DebtConversationMessages.PHAI_THU).append(money(due));
        for(boolean receivable : List.of(false,true)) {
            if((receivable?due:owed)==0) continue;
            out.append(receivable?DebtConversationMessages.NGUOI_NO_BAN:DebtConversationMessages.BAN_DANG_NO);
            for(var d:all) {
                if(d.receivable()!=receivable || d.amount()==0) continue;
                if(out.length()>DebtLimits.MAX_REPLY) return DebtConversationMessages.TONG_DA_TINH_DU_MO.formatted(out);
                out.append("\n• ").append(d.name()).append(" · ").append(money(d.amount()));
            }
        }
        return DebtConversationMessages.HAI_CHIEU_DUOC_THEO_DOI.formatted(out);
    }

    /** Những người khác còn nợ, ngoài người đang nói tới. */
    private String others(long uid, String f, FinanceContext state) {
        var current=replies.find(uid,state.debt);
        if(current==null) return DebtConversationPatterns.GUIDE;
        boolean incoming=f.contains(DebtWords.NO_TOI) || !f.contains(DebtWords.NO_AI) && current.receivable();
        var other=ledger.side(uid,incoming).stream().filter(d->d.amount()>0 && d.id()!=current.id()).toList();
        if(other.isEmpty()) return DebtConversationMessages.KHONG_CON_KHOAN_NAO_KHAC;
        return DebtConversationMessages.CAC_KHOAN_KHAC.formatted(replies.report(other,incoming));
    }

    /** Trả lời “trả thêm hay vay thêm” cho số tiền vừa nêu. */
    private String resolveExtra(long uid, String f, FinanceContext state, PendingFinanceAction pending, long now) {
        var d=replies.find(uid,pending.target());
        if(d==null || d.revision()!=pending.revision()) return DebtConversationMessages.SO_DU_DA_THAY_DOI;
        boolean decrease=DebtConversationPatterns.TRA_THEM_DA_NHAN.matcher(f).matches();
        if(d.receivable()!=DebtConversationPatterns.NHAN_LAI_CHO_VAY.matcher(f).matches()) return DebtConversationPatterns.GUIDE;
        if(decrease && pending.amount()>d.amount() || !decrease && pending.amount()>MoneyLimits.MAX_AMOUNT-d.amount()) return DebtConversationPatterns.GUIDE;
        return replies.preview(state,d,decrease?DebtCodes.PAY:DebtCodes.BORROW,pending.amount(),now);
    }

    /** Lịch sử trả nợ của một người. */
    private String history(long uid, String f, FinanceContext state) {
        String name=DebtConversationPatterns.LICH_SU_TRA_NO_2.matcher(f).replaceFirst("");
        var rows=ledger.side(uid,f.startsWith(DebtWords.LICH_SU_PHAI_THU)).stream().filter(d->name.isBlank()?d.id()==state.debt:folded(d.name()).equals(name)).toList();
        if(rows.size()!=1) return DebtConversationMessages.GUI_TEN_CU_THE_VI;
        DebtView d=rows.getFirst();
        state.debt(d.id());
        StringBuilder out=new StringBuilder(replies.balance(d,d.amount()));
        for(var e:ledger.history(uid,d.id())) {
            if(out.length()>DebtLimits.MAX_REPLY) break;
            out.append("\n").append(e.day()==null?DebtConversationMessages.SO_DU_DAU:DAY.format(e.day())).append(" · ")
                    .append(switch(e.kind()) {
                        case DebtCodes.ADVANCE->DebtConversationMessages.UNG_HO;
                        case DebtCodes.VOID_ADVANCE->DebtConversationMessages.HOAN_TAC_UNG_HO;
                        case DebtCodes.PAY->d.receivable()?DebtConversationMessages.THU_HOI:DebtConversationMessages.TRA_NO;
                        case DebtCodes.BORROW->d.receivable()?DebtConversationMessages.CHO_VAY_THEM:DebtConversationMessages.VAY_THEM;
                        case DebtCodes.UNDO->DebtConversationMessages.HOAN_TAC;
                        case DebtCodes.CORRECT->DebtConversationMessages.SUA_LAN_TRA;
                        default->DebtConversationMessages.GHI_SO_DU;
                    }).append(" · ").append(money(e.beforeVnd())).append(" → ").append(money(e.afterVnd()));
        }
        return out.toString();
    }

    /** Hoàn tác hoặc sửa lần trả gần nhất. */
    private String fixLastPayment(long uid, String f, FinanceContext state, long now) {
        DebtView d=replies.find(uid,state.debt);
        if(d==null) return DebtConversationPatterns.GUIDE;
        var last=ledger.history(uid,d.id()).getFirst();
        if(!last.kind().equals(DebtCodes.PAY)) return DebtConversationMessages.KHONG_CO_LAN_TRA_GAN;
        boolean undo=!f.contains(DebtWords.NHAM);
        long amount=undo?0:replies.amount(DebtConversationPatterns.CO_THOI.matcher(DebtConversationPatterns.TRA.matcher(f).replaceFirst("")).replaceFirst(""));
        if(amount<0 || amount>last.beforeVnd()) return DebtConversationPatterns.GUIDE;
        return DebtConversationMessages.SAU_XAC_NHAN_CON.formatted(replies.preview(state,d,undo?DebtCodes.UNDO:DebtCodes.CORRECT,amount,now), money(last.beforeVnd()-amount));
    }

    /** Số tiền trả lời cho câu “đã trả bao nhiêu”. */
    private String payAsked(long uid, String f, FinanceContext state, PendingFinanceAction pending, long now) {
        DebtView d=replies.find(uid,pending.target());
        if(d==null || d.revision()!=pending.revision()) return DebtConversationMessages.SO_DU_DA_DOI_HAY;
        long n=replies.amount(f);
        if(n<=0 || n>d.amount()) return DebtConversationMessages.SO_TIEN_TRA_KHONG_PHU.formatted(replies.balance(d,d.amount()));
        return replies.preview(state,d,DebtCodes.PAY,n,now);
    }
}
