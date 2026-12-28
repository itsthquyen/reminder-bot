package vn.botnhacviec.debt.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.dto.Decision;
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
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.util.regex.Matcher;
import java.time.LocalDate;
import java.util.List;

import static vn.botnhacviec.debt.utils.DebtText.folded;
import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class DebtTurnServiceImpl implements DebtTurnService {

    private final DebtReplyService replies;
    private final DebtLedgerService ledger;

    public DebtTurnServiceImpl(DebtReplyService replies, DebtLedgerService ledger) {
        this.replies = replies;
        this.ledger = ledger;
    }

    private String incoming(long uid,String text,String f,boolean question,LocalDate today,FinanceContext s,long now) {
        return Decision.firstOf(new IncomingDebtTurn(uid, text, f, question, today, s, now), null,
                this::readIncoming, this::askOwed, this::openOwed, this::saveOwed);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class IncomingDebtTurn {
        private final long uid;
        private final String text;
        private final String f;
        private final boolean question;
        private final LocalDate today;
        private final FinanceContext s;
        private final long now;
        private Matcher loan;
        private boolean pay;
        private boolean lend;
        private String name;
        private String price;
        private DebtView d;
        private boolean full;
        private long amount;

        private IncomingDebtTurn(long uid, String text, String f, boolean question, LocalDate today, FinanceContext s, long now) {
            this.uid = uid;
            this.text = text;
            this.f = f;
            this.question = question;
            this.today = today;
            this.s = s;
            this.now = now;
        }
    }

    /** "ai đang nợ mình", "Nam nợ mình 200k", "Nam trả mình rồi". */
    private Decision<String> readIncoming(IncomingDebtTurn in) {
        boolean list=DebtConversationPatterns.NHUNG_AI_DANG_CON.matcher(in.f).matches();
        if(list) {
            var rows=ledger.side(in.uid,true).stream().filter(d->d.amount()>0).toList();
            in.s.debt(rows.size()==1?rows.getFirst().id():0);
            return Decision.of(replies.report(rows,true));
        }
        var owes=DebtConversationPatterns.OWES.matcher(in.f);
        var returned=DebtConversationPatterns.RETURNED.matcher(in.f);
        in.loan=DebtConversationPatterns.LEND.matcher(in.f);
        in.pay=returned.matches();
        in.lend=in.loan.matches();
        if(!in.pay && !in.lend && !owes.matches()) return Decision.of(null);
        var m=in.pay?returned:in.lend?in.loan:owes;
        in.name=in.text.substring(m.start(1),m.end(1)).strip();
        if(!in.name.equals(DebtConversationPatterns.NAME_LIKE_ME) && DebtConversationPatterns.TOI_MINH_TUI_EM.matcher(ChatLanguage.fold(in.name)).matches()) return Decision.of(DebtConversationPatterns.GUIDE);
        in.price=m.group(m.groupCount());
        return Decision.next();
    }

    /** Hỏi còn nợ bao nhiêu, hoặc câu chưa đủ ý. */
    private Decision<String> askOwed(IncomingDebtTurn in) {
        var matches=ledger.side(in.uid,true).stream().filter(d->d.name().equalsIgnoreCase(in.name)).toList();
        if(matches.size()>1) return Decision.of(DebtConversationMessages.TRUNG_TEN_TRONG_SO_PHAI);
        in.d=matches.isEmpty()?null:matches.getFirst();
        if(!in.pay && !in.lend && (in.price==null || DebtConversationPatterns.BAO_NHIEU_TIEN_BN.matcher(in.price).matches())) {
            in.s.debt(in.d==null?0:in.d.id());
            return Decision.of(in.d==null?DebtConversationMessages.CHUA_CO_KHOAN_PHAI_THU.formatted(in.name):replies.balance(in.d,in.d.amount()));
        }
        if(in.question || in.price==null || in.f.contains(DebtWords.SAU_CHUA_) || in.text.contains("\n")) return Decision.of(DebtConversationMessages.CHUA_GHI_DUNG_AI_NO);
        return Decision.next();
    }

    /** Người chưa có trong sổ thì mở khoản phải thu. */
    private Decision<String> openOwed(IncomingDebtTurn in) {
        in.full=in.pay && DebtConversationPatterns.HET_NO_NOT.matcher(in.price).matches();
        in.amount=in.full && in.d!=null?in.d.amount():replies.amount(in.price);
        if(in.amount<=0) return Decision.of(DebtConversationMessages.CHUA_GHI_VI_DU_NAM);
        if(in.d==null) {
            if(in.pay) return Decision.of(DebtConversationMessages.CHUA_THAY_TRONG_SO_PHAI.formatted(in.name));
            if(ledger.side(in.uid,true).stream().anyMatch(other->ChatLanguage.fold(other.name()).equals(ChatLanguage.fold(in.name))))
                return Decision.of(DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG);
            in.s.debt(ledger.open(in.uid,in.name,in.amount,in.today,true));
            return Decision.of(DebtConversationMessages.DA_GHI_KHOAN_PHAI_THU.formatted(in.name, money(in.amount)));
        }
        return Decision.next();
    }

    /** Ghi ngay, hoặc hỏi lại khi dễ nhầm. */
    private Decision<String> saveOwed(IncomingDebtTurn in) {
        if(in.pay && in.amount>in.d.amount()) return Decision.of(DebtConversationMessages.VUOT_KHOAN_PHAI_THU_CHUA.formatted(money(in.amount-in.d.amount())));
        boolean extra=in.lend && in.loan.group(2)!=null;
        if(extra && in.d.amount()>MoneyLimits.MAX_AMOUNT-in.amount) return Decision.of(DebtConversationPatterns.GUIDE);
        if(!in.pay && !extra && in.d.amount()==in.amount) { in.s.debt(in.d.id());return Decision.of(replies.balance(in.d,in.d.amount())); }
        var last=ledger.history(in.uid,in.d.id()).getFirst();
        if(!in.pay || in.full || in.amount==in.d.amount() || last.paid()==in.amount && in.now-last.createdAt()<120)
            return Decision.of(replies.preview(in.s,in.d,in.pay?DebtCodes.PAY:extra?DebtCodes.BORROW:DebtCodes.SET,in.amount,in.now));
        return Decision.of(replies.apply(in.uid,in.s,in.d,DebtCodes.PAY,in.amount,in.today));
    }

    @Override
    public String handleTurn(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction pending,long now) {
        return Decision.firstOf(new DebtTurn(uid, raw, today, state, pending, now), null,
                this::debtList, this::payAskedPerson, this::anotherPerson, this::moreDebt, this::askBalance, this::confirm, this::notMine,
                this::readAction, this::readAmount, this::findDebt, this::checkAmount, this::saveDebt);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class DebtTurn {
        private final long uid;
        private final String raw;
        private final LocalDate today;
        private final FinanceContext state;
        private final PendingFinanceAction pending;
        private final long now;
        private String text;
        private String f;
        private boolean follow;
        private Matcher a;
        private String rest;
        private String folded;
        private boolean set;
        private boolean borrow;
        private boolean paying;
        private boolean full;
        private long amount;
        private String name;
        private boolean uncertain;
        private DebtView d;

        private DebtTurn(long uid, String raw, LocalDate today, FinanceContext state, PendingFinanceAction pending, long now) {
            this.uid = uid;
            this.raw = raw;
            this.today = today;
            this.state = state;
            this.pending = pending;
            this.now = now;
        }
    }

    /** "sổ nợ", và câu người khác nợ mình. */
    private Decision<String> debtList(DebtTurn turn) {
        turn.text=DebtConversationPatterns.HANDLE_PATTERN.matcher(turn.raw.strip().replaceAll("\\s+"," ")).replaceFirst("").strip();
        turn.f=folded(turn.text);
        if(DebtConversationPatterns.SO_NO_DANH_SACH.matcher(turn.f).matches()) {
            turn.state.debt(0);
            return Decision.of(replies.report(ledger.side(turn.uid,false).stream().filter(d->d.amount()>0).toList(),false));
        }
        boolean opposite=DebtConversationPatterns.NO_TRA_LAI_TOI.matcher(turn.text).matches();
        if((!DebtConversationPatterns.ACTION.matcher(turn.f).find() || opposite && !turn.f.startsWith(DebtWords.TOI_) && !turn.f.startsWith(DebtWords.DA_TRA_)) && !turn.f.startsWith(DebtWords.LICH_SU_)) {
            String incoming=incoming(turn.uid,turn.text,turn.f,turn.raw.contains("?") || turn.raw.contains("\n"),turn.today,turn.state,turn.now);
            if(incoming!=null) return Decision.of(incoming);
        }
        return Decision.next();
    }

    /** "trả rồi", "tôi trả Lan rồi" mà chưa nói số tiền. */
    private Decision<String> payAskedPerson(DebtTurn turn) {
        turn.follow=turn.state.debt!=0;
        if(turn.pending!=null && turn.pending.action().equals(DebtCodes.PAY_AMOUNT) && MONEY.matcher(turn.f).matches() && !turn.raw.contains("?")) return Decision.of(payAsked(turn.uid, turn.f, turn.state, turn.pending, turn.now));
        if(!turn.raw.contains("?") && DebtConversationPatterns.TOI_MINH_TUI_DA_2.matcher(turn.f).matches()
                && !DebtConversationPatterns.NOT_HET_ROI_CHUA.matcher(turn.f).matches()) {
            var prefix=DebtConversationPatterns.TOI_MINH_TUI_DA_3.matcher(turn.f);
            if(prefix.find()){
                String who=turn.text.substring(prefix.end());
                var matched=ledger.side(turn.uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(who)).toList();
                if(matched.size()==1) {
                    DebtView d=matched.getFirst();
                    turn.state.debt(d.id());
                    turn.state.ask(DebtCodes.PAY_AMOUNT,d.id(),d.revision(),0,"",turn.now);
                    return Decision.of(DebtConversationMessages.BAN_VUA_TRA_BAO_NHIEU.formatted(d.name(), money(d.amount())));
                }
            }
        }
        return Decision.next();
    }

    /** "còn Lan thì sao". */
    private Decision<String> anotherPerson(DebtTurn turn) {
        if(turn.follow && DebtConversationPatterns.THE_VAY_CON_1.matcher(turn.f).matches() && !MoneyIntent.money(turn.f)) {
            DebtView current=replies.find(turn.uid,turn.state.debt);
            String who=DebtConversationPatterns.THI_SAO_NHIEU_VAY.matcher(DebtConversationPatterns.THE_VAY_CON_BEN.matcher(turn.f).replaceFirst("")).replaceFirst("");
            if(current!=null && !DebtConversationPatterns.BAO_NHIEU_AI_LAI.matcher(who).matches()) {
                var matches=ledger.side(turn.uid,current.receivable()).stream().filter(d->folded(d.name()).equals(who)).toList();
                if(matches.size()==1) {
                    DebtView d=matches.getFirst();
                    turn.state.debt(d.id());
                    return Decision.of(replies.balance(d,d.amount()));
                }
                if(matches.size()>1) return Decision.of(DebtConversationMessages.CO_NHIEU_TEN_GAN_GIONG);
            }
        }
        return Decision.next();
    }

    /** Tổng hợp, hỏi những người khác, "cộng thêm 50k nữa". */
    private Decision<String> moreDebt(DebtTurn turn) {
        if(DebtConversationPatterns.TONG_HOP_XEM_CONG.matcher(turn.f).matches()) return Decision.of(summary(turn.uid, turn.state));
        if(turn.follow && DebtConversationPatterns.THE_CON_AI_NUA.matcher(turn.f).matches()) return Decision.of(others(turn.uid, turn.f, turn.state));
        if(turn.pending!=null && turn.pending.action().equals(DebtCodes.MORE_DEBT) && !turn.raw.contains("?")
                && DebtConversationPatterns.TRA_THEM_DA_VAY.matcher(turn.f).matches()) return Decision.of(resolveExtra(turn.uid, turn.f, turn.state, turn.pending, turn.now));
        if(turn.follow && DebtConversationPatterns.CONG_THEM_NUA.matcher(turn.f).matches() && !turn.raw.contains("?")) {
            var d=replies.find(turn.uid,turn.state.debt);
            long value=replies.amount(turn.f.substring(turn.f.lastIndexOf(' ')+1));
            if(d!=null && value>0) {
                turn.state.ask(DebtCodes.MORE_DEBT,d.id(),d.revision(),value,"",turn.now);
                return Decision.of(DebtConversationMessages.VOI_LA_CHUA_GHI.formatted(d.name(), money(value), (d.receivable()?DebtConversationMessages.NHAN_LAI_HAY_CHO_VAY:DebtConversationMessages.TRA_THEM_HAY_VAY)));
            }
        }
        return Decision.next();
    }

    /** "nhầm, trả 50k", "còn bao nhiêu", lịch sử trả. */
    private Decision<String> askBalance(DebtTurn turn) {
        if(turn.follow && DebtConversationPatterns.NHAM_2.matcher(turn.f).matches()) turn.f=DebtConversationPatterns.NHAM_3.matcher(turn.f).replaceFirst(DebtConversationMessages.NHAM_TRA);
        if(turn.follow && DebtConversationPatterns.CON_BAO_NHIEU_TIEN.matcher(turn.f).matches()) {
            DebtView d=replies.find(turn.uid,turn.state.debt);
            return Decision.of(d==null?DebtConversationPatterns.GUIDE:replies.balance(d,d.amount()));
        }
        if(DebtConversationPatterns.LICH_SU_TRA_NO.matcher(turn.f).matches()) return Decision.of(history(turn.uid, turn.f, turn.state));
        return Decision.next();
    }

    /** Trả lời câu bot đang hỏi: ai, đúng chưa. */
    private Decision<String> confirm(DebtTurn turn) {
        if(turn.pending!=null && turn.pending.action().equals(DebtCodes.WHO)) {
            var choices=ledger.side(turn.uid,false).stream().filter(d->d.amount()>0 && d.name().equalsIgnoreCase(turn.text)).toList();
            if(choices.size()==1) return Decision.of(replies.preview(turn.state, choices.getFirst(),DebtCodes.PAY,turn.pending.amount(),turn.now));
        }
        if(turn.pending!=null && turn.pending.action().startsWith("DEBT_") && (DebtConversationPatterns.DONG_XAC_NHAN_CO_2.matcher(turn.f).matches() || turn.pending.action().equals(DebtCodes.DEBT_PAY) && DebtConversationPatterns.UH_VANG_DA_TRA.matcher(turn.f).matches()) && !turn.raw.contains("?")) {
            DebtView d=replies.find(turn.uid,turn.pending.target());
            if(d==null || d.revision()!=turn.pending.revision()) return Decision.of(DebtConversationMessages.SO_DU_DA_THAY_DOI_2);
            return Decision.of(replies.apply(turn.uid,turn.state,d,turn.pending.action().substring(5),turn.pending.amount(),turn.today));
        }
        return Decision.next();
    }

    /** Hoàn tác lần trả vừa ghi; tiền người khác trả mình thì không phải sổ nợ. */
    private Decision<String> notMine(DebtTurn turn) {
        if(turn.follow && !turn.raw.contains("?") && (DebtConversationPatterns.THOI_HOAN_TAC_HUY.matcher(turn.f).matches()
                || DebtConversationPatterns.NHAM_LUC_NAY_DA.matcher(turn.f).matches())) return Decision.of(fixLastPayment(turn.uid, turn.f, turn.state, turn.now));
        if(DebtConversationPatterns.TRA_LAI_TOI_MINH.matcher(turn.f).matches() && MoneyIntent.money(turn.f)
                && (!DebtConversationPatterns.ACTION.matcher(turn.f).find() || DebtConversationPatterns.TRA_LAI_TOI_MINH_2.matcher(turn.text).matches()))
            return Decision.of(DebtConversationMessages.DAY_LA_TIEN_NGUOI_KHAC);
        if(DebtConversationPatterns.TOI_MINH_TRA.matcher(turn.text).matches() || turn.f.startsWith(DebtWords.TRA_SUA_)) return Decision.of(null);
        return Decision.next();
    }

    /** Đọc việc: đặt số nợ, vay thêm hay trả. */
    private Decision<String> readAction(DebtTurn turn) {
        turn.a=DebtConversationPatterns.ACTION.matcher(turn.f);
        if(!turn.a.find()) return Decision.of(null);
        turn.rest=turn.text.substring(turn.a.end()).strip();
        turn.folded=folded(turn.rest);
        turn.set=turn.a.group(1)!=null;
        turn.borrow=turn.a.group(2)!=null;
        turn.paying=turn.a.group(3)!=null;
        if(turn.paying && (DebtConversationPatterns.TIEN_PHI_LUONG_HOA.matcher(turn.folded).matches() && !turn.a.group().contains(DebtWords.TRA_NO)
                || !MoneyIntent.money(turn.f) && !turn.f.contains(DebtWords.TRA_HET) && !turn.f.contains(DebtWords.TRA_NOT) && !turn.f.contains(DebtWords.TRA_NO))) return Decision.of(null);
        var query=DebtConversationPatterns.QUERY.matcher(turn.folded);
        if(turn.set && query.find()) {
            String name=turn.rest.substring(0,query.start());
            var rows=ledger.side(turn.uid,false).stream().filter(d->d.name().equalsIgnoreCase(name)).toList();
            turn.state.debt(rows.size()==1?rows.getFirst().id():0);
            return Decision.of(replies.report(rows,false));
        }
        if(turn.raw.contains("?") || turn.raw.contains("\n") || DebtConversationPatterns.CHUA_KHONG_SE_DU.matcher(turn.f).matches()) return Decision.of(DebtConversationPatterns.GUIDE);
        turn.full=turn.paying && DebtConversationPatterns.HET_NOT.matcher(turn.a.group(3)).matches();
        return Decision.next();
    }

    /** Đọc số tiền và tên người. */
    private Decision<String> readAmount(DebtTurn turn) {
        turn.amount=0;
        turn.name=turn.rest;
        if(!turn.full) {
            var m=MONEY.matcher(turn.folded);
            if(!m.find() || m.end()!=turn.folded.length() || m.start()>0 && turn.rest.charAt(m.start()-1)!=' ') return Decision.of(DebtConversationPatterns.GUIDE);
            turn.amount=replies.amount(m.group());
            if(turn.amount<0) return Decision.of(DebtConversationPatterns.GUIDE);
            turn.name=turn.rest.substring(0,m.start()).strip();
        }
        turn.uncertain=turn.paying && !DebtConversationPatterns.DA_VUA_MOI.matcher(turn.a.group(3)).matches();
        if(turn.name.isBlank() && turn.paying && !turn.follow && !turn.full) {
            turn.state.ask(DebtCodes.WHO,0,0,turn.amount,"",turn.now);
            return Decision.of(DebtConversationMessages.BAN_DA_TRA_CHO_AI.formatted(money(turn.amount)));
        }
        if(!turn.name.isBlank() && (turn.name.length()>DebtLimits.MAX_NAME || !DebtConversationPatterns.HANDLE_TURN_PATTERN.matcher(turn.name).matches()
                || DebtConversationPatterns.AI_VA_THEM_HAY.matcher(ChatLanguage.fold(turn.name)).matches())) return Decision.of(DebtConversationPatterns.GUIDE);
        return Decision.next();
    }

    /** Tìm khoản nợ của người đó, chưa có thì mở khoản mới. */
    private Decision<String> findDebt(DebtTurn turn) {
        String exact=turn.name;
        var matches=ledger.side(turn.uid,false).stream().filter(d->exact.isBlank()?d.id()==turn.state.debt:d.name().equalsIgnoreCase(exact)).toList();
        if(matches.size()>1) return Decision.of(DebtConversationMessages.CO_NHIEU_NGUOI_TRUNG_TEN);
        if(matches.isEmpty()) {
            if(turn.paying) return Decision.of(DebtConversationMessages.KHONG_TIM_THAY_KHOAN_NO);
            if(turn.name.isBlank()) return Decision.of(DebtConversationPatterns.GUIDE);
            if(ledger.side(turn.uid,false).stream().anyMatch(d->ChatLanguage.fold(d.name()).equals(ChatLanguage.fold(exact))))
                return Decision.of(DebtConversationMessages.TEN_GAN_GIONG_NGUOI_TRONG_2);
            turn.state.debt(ledger.open(turn.uid,turn.name,turn.amount,turn.today,false));
            return Decision.of(DebtConversationMessages.DA_CAP_NHAT_SO_NO.formatted(replies.owed(turn.name,turn.amount)));
        }
        turn.d=matches.getFirst();
        return Decision.next();
    }

    /** Số tiền có hợp lý với số còn nợ không. */
    private Decision<String> checkAmount(DebtTurn turn) {
        if(turn.full) turn.amount=turn.d.amount();
        if(turn.uncertain) {
            if(turn.amount<=0 || turn.amount>turn.d.amount()) return Decision.of(DebtConversationPatterns.GUIDE);
            turn.state.ask(DebtCodes.DEBT_PAY,turn.d.id(),turn.d.revision(),turn.amount,"",turn.now);
            return Decision.of(DebtConversationMessages.BAN_DA_TRA_HAY_MUON.formatted(turn.d.name(), money(turn.amount)));
        }
        if(turn.paying && (turn.amount==0 || turn.amount>turn.d.amount()))
            return Decision.of(DebtConversationMessages.CHUA_GHI_SO_TIEN_VUOT.formatted(replies.balance(turn.d,turn.d.amount()), money(turn.amount-turn.d.amount())));
        if(turn.set && turn.d.amount()==turn.amount) { turn.state.debt(turn.d.id()); return Decision.of(replies.owed(turn.d.name(),turn.amount)); }
        if(turn.borrow && turn.amount>MoneyLimits.MAX_AMOUNT-turn.d.amount()) return Decision.of(DebtConversationPatterns.GUIDE);
        return Decision.next();
    }

    /** Ghi ngay, hoặc hỏi lại khi dễ nhầm. */
    private Decision<String> saveDebt(DebtTurn turn) {
        String kind=turn.set?DebtCodes.SET:turn.borrow?DebtCodes.BORROW:DebtCodes.PAY;
        var last=ledger.history(turn.uid,turn.d.id()).getFirst();
        if(turn.set || turn.full || turn.paying && turn.amount==turn.d.amount() || (last.kind().equals(kind) || turn.borrow && last.kind().equals(DebtCodes.OPENING)) &&
                Math.abs(last.afterVnd()-last.beforeVnd())==turn.amount && turn.now-last.createdAt()<120)
            return Decision.of(replies.preview(turn.state,turn.d,kind,turn.amount,turn.now));
        return Decision.of(replies.apply(turn.uid,turn.state,turn.d,kind,turn.amount,turn.today));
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
