package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.channel.OutgoingMessage;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.debt.service.DebtConversationService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseConversationMessages;
import vn.botnhacviec.expense.constants.ExpenseConversationPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.PendingEntryChange;
import vn.botnhacviec.expense.repository.ExpenseConversationRepository;
import vn.botnhacviec.expense.service.ExpenseBatchService;
import vn.botnhacviec.expense.service.ExpenseEntryDialogueService;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.ExpenseTurnService;
import vn.botnhacviec.expense.service.FinanceContextService;
import vn.botnhacviec.focus.constants.FocusSlot;
import vn.botnhacviec.focus.service.ConversationFocusService;
import vn.botnhacviec.language.constants.SpendingTextWords;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.constants.FinancePolicyConstants;
import vn.botnhacviec.ledger.constants.IncomeSource;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.service.FinancePolicyService;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.user.domain.AppUser;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseTurnServiceImpl implements ExpenseTurnService {

    private final ExpenseEntryDialogueService entryDialogue;
    private final ExpenseConversationRepository repository;
    private final ExpenseBatchService batch;
    private final DebtConversationService debts;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final FinanceContextService memory;
    private final ExpenseEntryEditService actions;
    private final FinancePolicyService policy;
    private final BudgetService budgets;
    private final ConversationFocusService pending;

    public ExpenseTurnServiceImpl(ExpenseEntryDialogueService entryDialogue, ExpenseConversationRepository repository, ExpenseBatchService batch, DebtConversationService debts,
            CryptoService crypto, TimeProvider time, FinanceContextService memory, ExpenseEntryEditService actions,
            FinancePolicyService policy, BudgetService budgets, ConversationFocusService pending) {
        this.entryDialogue = entryDialogue;
        this.repository = repository;
        this.batch = batch;
        this.debts = debts;
        this.crypto = crypto;
        this.time = time;
        this.memory = memory;
        this.actions = actions;
        this.policy = policy;
        this.budgets = budgets;
        this.pending = pending;
    }

    @Override
    public Optional<OutgoingMessage> route(AppUser user,Long account,String raw,FinanceContext state) {
        long uid=user.getId();
        long now=memory.now();
        var p=state.pending;
        state.pending=null;
        var old=pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        String intent = ExpenseConversationPatterns.WITH_WALLET_PATTERN_2.matcher(ChatLanguage.fold(raw).strip()).replaceFirst("");
        if (p != null && ExpenseConversationPatterns.THOI_DUNG_SUA_KHOAN.matcher(intent).matches())
            return reply(ExpenseConversationMessages.DA_HUY_CHUA_GHI_THAY);
        if (intent.equals(ExpenseWords.XAC_NHAN_XOA_KHOAN)) {
            if (old == null) return reply(ExpenseConversationMessages.KHONG_CO_YEU_CAU_XOA);
            return reply(confirm(uid, account, "spend:y:" + old.token()));
        }
        if(old!=null) pending.clear(account, FocusSlot.EXPENSE_CONFIRMATION);
        var correction = ExpenseConversationPatterns.RECENT_CORRECTION.matcher(intent);
        if (correction.matches()) {
            if (state.entry == 0 || p != null || !state.shown.isEmpty())
                return reply(ExpenseConversationMessages.CHUA_RO_GIAO_DICH_HAY);
            return route(user,account,ExpenseConversationMessages.SUA_THANH.formatted(correction.group(1)),state);
        }
        if (old != null && ExpenseConversationPatterns.THOI_DUNG_XOA_KHOAN.matcher(intent).matches())
            return reply(ExpenseConversationMessages.DA_GIU_GIAO_DICH);
        var ordinalDelete = ExpenseConversationPatterns.XOA_KHOAN_GIAO_DICH.matcher(intent);
        if (ordinalDelete.matches()) return deleteShown(user, account, ordinalDelete.group(1), p != null, state);
        if (ExpenseConversationPatterns.XOA_BO_HUY_KHOAN.matcher(intent).matches()) {
            if (state.entry == 0 || p != null || !state.shown.isEmpty())
                return reply(ExpenseConversationMessages.CHUA_RO_KHOAN_CAN_XOA);
            return normal(user,account,ExpenseConversationMessages.XOA_KHOAN.formatted(state.entry),null,state);
        }
        String text=normalizeMoney(ExpenseConversationPatterns.WITH_WALLET_PATTERN.matcher(TextNormalizer.nfc(raw.strip())).replaceAll(" "));
        if(ExpenseConversationPatterns.NAY_AN_CHI_THU.matcher(ChatLanguage.fold(text)).matches()) text=ExpenseConversationMessages.HOM.formatted(text);
        String f=ExpenseConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        if(p!=null && p.action().equals(ExpenseCodes.REPEAT) && p.expires()>now && ExpenseConversationPatterns.DONG_XAC_NHAN.matcher(f).matches() && !raw.contains("?")) {
            var trips=repository.findSpendingTripByUserIdAndActive(uid);
            if(p.target()!=(trips.isEmpty()?0:trips.getFirst()) || p.revision()!=time.nowIn(user.zone()).toLocalDate().toEpochDay())
                return reply(ExpenseConversationMessages.NGAY_HOAC_CHUYEN_DA_DOI);
            state.recentUntil=0;
            return normal(user,account,p.text(),old,state);
        }
        if(ExpenseConversationPatterns.CAI_KHOAN_GIAO_DICH.matcher(f).matches()) return showEntry(uid, state);
        if(f.contains(ExpenseWords.THU_CHI) && ExpenseConversationPatterns.NO.matcher(f).matches())
            return reply(ExpenseConversationMessages.BAN_MUON_XEM_SO_NO);
        if(text.contains("?") && ExpenseConversationPatterns.DONG_XAC_NHAN_OK_2.matcher(f).matches())
            return reply(ExpenseConversationMessages.MINH_CHUA_THAY_DOI_GI);
        if(p!=null && ExpenseConversationPatterns.HUY_THOI_BO_QUA.matcher(f).matches()) return reply(ExpenseConversationMessages.DA_HUY_CHUA_GHI_THAY);
        if(p!=null && now>=p.expires()) {
            p=null;
            if(ExpenseConversationPatterns.DONG_XAC_NHAN_OK.matcher(f).matches()) return reply(ExpenseConversationMessages.YEU_CAU_DA_HET_HAN);
        }
        if(!ExpenseConversationPatterns.GHI_CHU_NOTE_LUU.matcher(f).matches() && !ChatLanguage.password(text)) {
            LocalDate day=time.nowIn(user.zone()).toLocalDate();
            if(ChatLanguage.negative(IncomeSource.intentText(text)) && !f.contains(ExpenseWords.NHAC) &&
                    (MoneyIntent.money(f) || ExpenseConversationPatterns.TRA_VAY_NO.matcher(f).matches()))
                return reply(ExpenseConversationMessages.DAY_LA_CAU_PHU_DINH);
            if(p!=null && p.action().equals(ExpenseCodes.UNIT) && !text.contains("?")) {
                String answer=ExpenseConversationPatterns.NGHIN_NGAN_TR_TRIEU.matcher(f).matches() && p.amount()>0?p.amount()+f:f;
                var money=MONEY.matcher(answer);
                if(money.matches() && money.group(2)!=null) {
                    String completed=(p.text()+" "+answer).strip();
                    return route(user,account,completed,state);
                }
            }
            if(!f.contains(ExpenseWords.NHAC) && ExpenseConversationPatterns.LIT_XI_CHAI_THOI.matcher(f).matches()) return askSlangUnit(text, f, state, now);
            if(ExpenseConversationPatterns.MUA_CHI_TIEU_DO.matcher(f).matches()
                    && !f.contains(ExpenseWords.NHAC) && !f.contains(ExpenseWords.THANG_) && !f.contains(ExpenseWords.NGAY_) && !MoneyIntent.money(f)) {
                if(!text.contains("?")) state.ask(ExpenseCodes.UNIT,0,0,Long.parseLong(f.substring(f.lastIndexOf(' ')+1)),
                        text.substring(0,text.lastIndexOf(' ')),now);
                return reply(ExpenseConversationMessages.SO_TIEN_CHUA_CO_DON);
            }
            String budget=budgets.handle(uid,text,day,state,p,now);
            if(budget!=null) return reply(budget);
            if(ExpenseConversationPatterns.NEU_GIA_SU_TOI.matcher(f).matches()) return whatIf(uid, f, day);
            if(ExpenseConversationPatterns.TOI_MINH_DA_VUA.matcher(f).matches() && !text.contains("?")
                    && !ExpenseConversationPatterns.CHUA_NHAC_MAI_KHONG.matcher(f).matches()) return withdrawalFee(f, state, now);
            if(ExpenseConversationPatterns.CHI_TIEU.matcher(f).matches() && f.startsWith(ExpenseWords.THANG_NAY_CHI_TIEU_) && MoneyIntent.money(f))
                return reply(ExpenseConversationMessages.BAN_DAT_HAN_MUC_HAY);
            if(ExpenseConversationPatterns.LUONG_THU_NHAP_CHAY.matcher(f).matches() && MoneyIntent.money(f)) return netIncome(text, f, state, now);
            if(p!=null && p.action().equals(ExpenseCodes.NET) && ExpenseConversationPatterns.DONG_XAC_NHAN.matcher(f).matches())
                return normal(user,account,p.text(),old,state);
            var changedBatch=batch.editDraft(uid,account,text);
            if(changedBatch.isPresent()) return changedBatch;
            if(f.contains(ExpenseWords.CHIA_DEU) && MoneyIntent.money(f) && !f.contains(ExpenseWords.NHAC)) return shareEvenly(text, f, state, now);
            String debt=debts.handle(uid,text,day,state,p,now);
            if(debt!=null) {
                batch.clear(account);
                return reply(debt);
            }
            if(ExpenseConversationPatterns.DU_DINH_SAP_TRA.matcher(ChatLanguage.fold(IncomeSource.intentText(text))).matches()
                    && MoneyIntent.money(f) && !f.contains(ExpenseWords.NHAC)) return reply(ExpenseConversationMessages.MINH_CHUA_GHI_GIAO_DICH);
            if(ExpenseConversationPatterns.CHUYEN_KHOAN_NOI_BO.matcher(f).matches()
                    && MoneyIntent.money(f) && !f.contains(ExpenseWords.NHAC))
                return reply(ExpenseConversationMessages.CHUA_GHI_THU_CHI_NEU);
            try {
                String action=actions.handle(uid,text,day,state,p,now);
                if(action!=null) {
                    batch.clear(account);
                    return reply(action);
                }
            } catch(IllegalArgumentException | ArithmeticException | DateTimeException ex) {
                return reply(ExpenseConversationMessages.KIEM_TRA_LAI_NGAY_NOI);
            }
            if(p!=null && p.action().equals(ExpenseCodes.DIRECTION) && ExpenseConversationPatterns.CHI_THU_TIEN_VAO.matcher(f).matches() && !MoneyIntent.money(f)
                    && !text.contains("?") && !ExpenseConversationPatterns.THU_CHI_THANG_TUAN.matcher(f).matches()) {
                boolean income=ExpenseConversationPatterns.THU_TIEN_VAO.matcher(f).matches();
                text=(income?"+":"-")+p.amount()+"đ "+ExpenseConversationPatterns.THU_CHI_TIEN_VAO.matcher(text).replaceFirst("");
            }
            if(p!=null && p.action().equals(ExpenseCodes.BONUS) && ExpenseConversationPatterns.CUNG_HOM_QUA_NAY.matcher(f).matches())
                text=p.text()+(f.endsWith(SpendingTextWords.QUA)?ExpenseConversationMessages.HOM_QUA:ExpenseConversationMessages.HOM_NAY);
            if(ExpenseConversationPatterns.CON_THUONG_THEM.matcher(f).matches() && MoneyIntent.money(f) && !text.contains("?")) {
                state.ask(ExpenseCodes.BONUS,0,0,0,text.substring(4),now);
                return reply(ExpenseConversationMessages.KHOAN_THUONG_NHAN_HOM_QUA);
            }
        }
        return normal(user,account,text,old,state);
    }

    private static Optional<OutgoingMessage> reply(String message) {
        return Optional.of(OutgoingMessage.of(message));
    }

    private Optional<OutgoingMessage> normal(AppUser user,Long account,String raw,PendingEntryChange old,FinanceContext state) {
        var preview = batch.preview(user, account, raw,state.wallet);
        if (preview.isPresent()) {
            state.debt(0);
            return preview;
        }
        String f = ChatLanguage.fold(raw);
        if (old != null && ExpenseConversationPatterns.HUY_THOI_GIU_NGUYEN.matcher(f).matches()) return Optional.of(OutgoingMessage.of(ExpenseConversationMessages.DA_GIU_GIAO_DICH));
        var delete = ExpenseConversationPatterns.XOA_KHOAN_CHI.matcher(f);
        if (delete.matches()) {
            long id = Long.parseLong(delete.group(1));
            var rows = repository.findSpendingEntryByUserIdAndId2(user.getId(), id);
            if (rows.isEmpty()) return reply(ExpenseConversationMessages.KHONG_TIM_THAY_KHOAN_NAY);
            long amount = ((Number) rows.getFirst().get("amount")).longValue();
            long revision = ((Number) rows.getFirst().get("revision")).longValue();
            if (state.entry == id && state.revision != revision) return reply(ExpenseConversationMessages.KHOAN_DA_THAY_DOI_HAY);
            var token = UUID.randomUUID().toString();
            pending.put(account, FocusSlot.EXPENSE_CONFIRMATION,new PendingEntryChange(user.getId(), id, amount,revision, token, time.now().plusSeconds(TalkTimeouts.CONFIRMATION_SECONDS)),memory.now()+TalkTimeouts.CONFIRMATION_SECONDS);
            return Optional.of(new OutgoingMessage(ExpenseConversationMessages.XOA_KHOAN_NHAN_XAC_TRONG.formatted(id, money(amount)),
                    List.of(List.of(new Button(ExpenseConversationMessages.XAC_NHAN_XOA, "spend:y:" + token), new Button(ExpenseConversationMessages.HUY, "spend:n:" + token)))));
        }
        return entryDialogue.respond(user, account, raw,state).map(OutgoingMessage::of);
    }

    @Transactional
    @Override
    public String confirm(Long uid, Long account, String data) {
        repository.lockAppUserById2(uid);
        if(!policy.writable(uid)) return FinancePolicyConstants.PAUSED;
        if (data.startsWith("batch:")) return batch.confirm(uid, account, data);
        var p = pending.get(account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        if (p == null || p.user() != uid.longValue() || !time.now().isBefore(p.until())
                || !(data.equals("spend:y:" + p.token()) || data.equals("spend:n:" + p.token()))
                || !pending.consume(account, FocusSlot.EXPENSE_CONFIRMATION,p)) return ExpenseConversationMessages.YEU_CAU_KHONG_CON_HIEU;
        if (data.startsWith("spend:n:")) return ExpenseConversationMessages.DA_GIU_GIAO_DICH;
        if(actions.linked(uid,p.id())) return ExpenseConversationMessages.KHONG_THE_XOA_TRUC_TIEP;
        int removed = repository.deleteSpendingEntryByIdAndUserIdAndAmount(p.id(), uid, p.amount(), p.revision());
        return removed == 1 ? ExpenseConversationMessages.DA_XOA_KHOAN.formatted(p.id()) : ExpenseConversationMessages.KHOAN_NAY_DA_THAY_DOI_2;
    }

    /** Xóa khoản thứ mấy trong danh sách vừa hiện. */
    private Optional<OutgoingMessage> deleteShown(AppUser user, Long account, String ordinal, boolean waiting, FinanceContext state) {
        int index = switch (ordinal) {
            case ExpenseWords.DAU_TIEN, ExpenseWords.THU_NHAT -> 1;
            case ExpenseWords.THU_HAI -> 2;
            case ExpenseWords.THU_BA -> 3;
            case ExpenseWords.CUOI, ExpenseWords.CUOI_CUNG -> state.shown.size();
            default -> Integer.parseInt(ordinal.substring(4));
        };
        if (index < 1 || index > state.shown.size() || waiting)
            return reply(ExpenseConversationMessages.KHONG_THAY_VI_TRI_NAY);
        var ref = state.shown.get(index - 1);
        state.entry(ref.id(),ref.revision());
        return normal(user,account,ExpenseConversationMessages.XOA_KHOAN.formatted(ref.id()),null,state);
    }

    /** Xem lại khoản đang nói tới. */
    private Optional<OutgoingMessage> showEntry(long uid, FinanceContext state) {
        if(state.entry==0) return reply(ExpenseConversationMessages.BAN_MUON_XEM_KHOAN_NAO);
        var labels=repository.findSpendingEntryByUserIdAndId(uid, state.entry);
        if(labels.isEmpty()) return reply(ExpenseConversationMessages.KHOAN_VUA_XEM_DA_BI);
        var row=labels.getFirst();
        return reply(ExpenseConversationMessages.CO_THE_NHAN_SUA_THANH.formatted(state.entry, crypto.decryptText((String)row.get("label_enc")), ((boolean)row.get("is_income")?"+":"−"), money(((Number)row.get("amount")).longValue())));
    }

    /** “2 lít”, “3 xị”: hỏi lại là bao nhiêu đồng. */
    private Optional<OutgoingMessage> askSlangUnit(String text, String f, FinanceContext state, long now) {
        if(!text.contains("?")) state.ask(ExpenseCodes.UNIT,0,0,0,ExpenseConversationPatterns.LIT_XI_CHAI.matcher(text).replaceFirst("").strip(),now);
        return reply(ExpenseConversationMessages.LA_BAO_NHIEU_DONG_GUI.formatted(ExpenseConversationPatterns.LIT_XI_CHAI_2.matcher(f).replaceFirst("$1").replace("xi",ExpenseConversationMessages.XI).replace("lit",ExpenseConversationMessages.LIT)));
    }

    /** Thử mua một món thì tháng này còn bao nhiêu. */
    private Optional<OutgoingMessage> whatIf(long uid, String f, LocalDate day) {
        var price=MONEY.matcher(f);
        if(!price.find() || price.group(2)==null) return reply(ExpenseConversationMessages.BAN_MUON_THU_KHOAN_CHI);
        try {
            long cost=parseAmount(price.group(1),price.group(2));
            if(cost<=0 || cost>MoneyLimits.MAX_AMOUNT || price.find() || f.contains(ExpenseWords.THANG_TRUOC) || f.contains(ExpenseWords.THANG_SAU))
                return reply(ExpenseConversationMessages.GUI_MOT_KHOAN_CAN_THU);
            long net=repository.sumSpendingEntryByUserIdAndSpentOn(uid, day.withDayOfMonth(1), day);
            return reply(ExpenseConversationMessages.MO_PHONG_THANG_NAY_CA.formatted(money(net), money(cost), money(Math.subtractExact(net,cost))));
        } catch(ArithmeticException|IllegalArgumentException ex) { return reply(ExpenseConversationMessages.SO_TIEN_KHONG_HOP_LE); }
    }

    /** Rút tiền không phải khoản chi, chỉ ghi phí. */
    private Optional<OutgoingMessage> withdrawalFee(String f, FinanceContext state, long now) {
        String fee=f.substring(f.lastIndexOf("phi ")+4);
        if(!MONEY.matcher(fee).matches() || !MoneyIntent.money(fee)) return reply(ExpenseConversationMessages.HAY_GUI_RIENG_PHI_RUT);
        state.ask(ExpenseCodes.NET,0,0,0,ExpenseConversationMessages.CHI_PHI_ATM.formatted(fee),now);
        return reply(ExpenseConversationMessages.RUT_TIEN_LA_CHUYEN_NOI.formatted(fee));
    }

    /** Lương có trừ thuế, phí: chỉ ghi số thực nhận. */
    private Optional<OutgoingMessage> netIncome(String text, String f, FinanceContext state, long now) {
        var net=MONEY.matcher(f.substring(f.lastIndexOf("nhan ")+5));
        if(!text.contains("?") && net.matches() && MoneyIntent.money(net.group())
                && !ExpenseConversationPatterns.MAI_CHUA_SE_NEU.matcher(f).matches()) {
            var source = IncomeSource.find(f);
            String title = source == null ? ExpenseConversationMessages.THU_KHAC : source.title;
            state.ask(ExpenseCodes.NET,0,0,0,ExpenseConversationMessages.THU_THUC_NHAN.formatted(title, net.group()),now);
            return reply(ExpenseConversationMessages.CHI_GHI_THUC_NHAN_HOM.formatted(title, net.group()));
        }
        return reply(ExpenseConversationMessages.GUI_RIENG_SO_TIEN_THUC);
    }

    /** Chia đều một hóa đơn, chưa ghi khoản nào. */
    private Optional<OutgoingMessage> shareEvenly(String text, String f, FinanceContext state, long now) {
        var share=ExpenseConversationPatterns.TR_CHIA_DEU_NGUOI.matcher(f);
        if(!share.matches() || share.group(1).length()>6) return reply(ExpenseConversationMessages.CHUA_GHI_HAY_NEU_TONG);
        long total=parseAmount(share.group(1),share.group(2));
        int count=Integer.parseInt(share.group(3));
        long mine=total/count+total%count;
        if(count>=2 && count<=ExpenseLimits.MAX_SHARED_PEOPLE && !text.contains("?") && !ChatLanguage.negative(text) && ExpenseConversationPatterns.TOI_MINH_TUI_DA.matcher(f).matches())
            state.ask(ExpenseCodes.PEOPLE,count,0,total,"",now);
        return reply(ExpenseConversationMessages.DU_TINH_TIEN_RA_PHAN.formatted(money(total), money(mine), money(total-mine), (state.pending!=null?ExpenseConversationMessages.GUI_TEN_KHAC_CACH_NHAU.formatted((count-1)):"")));
    }
}
