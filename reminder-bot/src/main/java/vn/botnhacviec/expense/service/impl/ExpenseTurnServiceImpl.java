package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.common.dto.Decision;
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
        return Decision.firstOf(new ExpenseTurn(user, account, raw, state), null,
                this::confirmDelete, this::askDelete, this::repeatOrShow, this::stopPending, this::moneyTurn);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class ExpenseTurn {
        private final AppUser user;
        private final Long account;
        private final String raw;
        private final FinanceContext state;
        private long uid;
        private long now;
        private PendingFinanceAction p;
        private PendingEntryChange old;
        private String intent;
        private String text;
        private String f;
        private LocalDate day;

        private ExpenseTurn(AppUser user, Long account, String raw, FinanceContext state) {
            this.user = user;
            this.account = account;
            this.raw = raw;
            this.state = state;
        }
    }

    /** Dừng sửa, xác nhận xóa, sửa khoản vừa ghi. */
    private Decision<Optional<OutgoingMessage>> confirmDelete(ExpenseTurn turn) {
        turn.uid=turn.user.getId();
        turn.now=memory.now();
        turn.p=turn.state.pending;
        turn.state.pending=null;
        turn.old=pending.get(turn.account, FocusSlot.EXPENSE_CONFIRMATION,PendingEntryChange.class);
        turn.intent = ExpenseConversationPatterns.WITH_WALLET_PATTERN_2.matcher(ChatLanguage.fold(turn.raw).strip()).replaceFirst("");
        if (turn.p != null && ExpenseConversationPatterns.THOI_DUNG_SUA_KHOAN.matcher(turn.intent).matches())
            return Decision.of(reply(ExpenseConversationMessages.DA_HUY_CHUA_GHI_THAY));
        if (turn.intent.equals(ExpenseWords.XAC_NHAN_XOA_KHOAN)) {
            if (turn.old == null) return Decision.of(reply(ExpenseConversationMessages.KHONG_CO_YEU_CAU_XOA));
            return Decision.of(reply(confirm(turn.uid, turn.account, "spend:y:" + turn.old.token())));
        }
        if(turn.old!=null) pending.clear(turn.account, FocusSlot.EXPENSE_CONFIRMATION);
        var correction = ExpenseConversationPatterns.RECENT_CORRECTION.matcher(turn.intent);
        if (correction.matches()) {
            if (turn.state.entry == 0 || turn.p != null || !turn.state.shown.isEmpty())
                return Decision.of(reply(ExpenseConversationMessages.CHUA_RO_GIAO_DICH_HAY));
            return Decision.of(route(turn.user,turn.account,ExpenseConversationMessages.SUA_THANH.formatted(correction.group(1)),turn.state));
        }
        return Decision.next();
    }

    /** "thôi đừng xóa", "xóa khoản thứ 2". */
    private Decision<Optional<OutgoingMessage>> askDelete(ExpenseTurn turn) {
        if (turn.old != null && ExpenseConversationPatterns.THOI_DUNG_XOA_KHOAN.matcher(turn.intent).matches())
            return Decision.of(reply(ExpenseConversationMessages.DA_GIU_GIAO_DICH));
        var ordinalDelete = ExpenseConversationPatterns.XOA_KHOAN_GIAO_DICH.matcher(turn.intent);
        if (ordinalDelete.matches()) return Decision.of(deleteShown(turn.user, turn.account, ordinalDelete.group(1), turn.p != null, turn.state));
        if (ExpenseConversationPatterns.XOA_BO_HUY_KHOAN.matcher(turn.intent).matches()) {
            if (turn.state.entry == 0 || turn.p != null || !turn.state.shown.isEmpty())
                return Decision.of(reply(ExpenseConversationMessages.CHUA_RO_KHOAN_CAN_XOA));
            return Decision.of(normal(turn.user,turn.account,ExpenseConversationMessages.XOA_KHOAN.formatted(turn.state.entry),null,turn.state));
        }
        return Decision.next();
    }

    /** Đồng ý ghi lặp lại, xem khoản đang nói. */
    private Decision<Optional<OutgoingMessage>> repeatOrShow(ExpenseTurn turn) {
        turn.text=normalizeMoney(ExpenseConversationPatterns.WITH_WALLET_PATTERN.matcher(TextNormalizer.nfc(turn.raw.strip())).replaceAll(" "));
        if(ExpenseConversationPatterns.NAY_AN_CHI_THU.matcher(ChatLanguage.fold(turn.text)).matches()) turn.text=ExpenseConversationMessages.HOM.formatted(turn.text);
        turn.f=ExpenseConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(turn.text)).replaceFirst("").strip();
        if(turn.p!=null && turn.p.action().equals(ExpenseCodes.REPEAT) && turn.p.expires()>turn.now && ExpenseConversationPatterns.DONG_XAC_NHAN.matcher(turn.f).matches() && !turn.raw.contains("?")) {
            var trips=repository.findSpendingTripByUserIdAndActive(turn.uid);
            if(turn.p.target()!=(trips.isEmpty()?0:trips.getFirst()) || turn.p.revision()!=time.nowIn(turn.user.zone()).toLocalDate().toEpochDay())
                return Decision.of(reply(ExpenseConversationMessages.NGAY_HOAC_CHUYEN_DA_DOI));
            turn.state.recentUntil=0;
            return Decision.of(normal(turn.user,turn.account,turn.p.text(),turn.old,turn.state));
        }
        if(ExpenseConversationPatterns.CAI_KHOAN_GIAO_DICH.matcher(turn.f).matches()) return Decision.of(showEntry(turn.uid, turn.state));
        if(turn.f.contains(ExpenseWords.THU_CHI) && ExpenseConversationPatterns.NO.matcher(turn.f).matches())
            return Decision.of(reply(ExpenseConversationMessages.BAN_MUON_XEM_SO_NO));
        return Decision.next();
    }

    /** Hủy hoặc hết hạn việc đang chờ xác nhận. */
    private Decision<Optional<OutgoingMessage>> stopPending(ExpenseTurn turn) {
        if(turn.text.contains("?") && ExpenseConversationPatterns.DONG_XAC_NHAN_OK_2.matcher(turn.f).matches())
            return Decision.of(reply(ExpenseConversationMessages.MINH_CHUA_THAY_DOI_GI));
        if(turn.p!=null && ExpenseConversationPatterns.HUY_THOI_BO_QUA.matcher(turn.f).matches()) return Decision.of(reply(ExpenseConversationMessages.DA_HUY_CHUA_GHI_THAY));
        if(turn.p!=null && turn.now>=turn.p.expires()) {
            turn.p=null;
            if(ExpenseConversationPatterns.DONG_XAC_NHAN_OK.matcher(turn.f).matches()) return Decision.of(reply(ExpenseConversationMessages.YEU_CAU_DA_HET_HAN));
        }
        return Decision.next();
    }

    /** Câu về tiền, không phải ghi chú hay mật khẩu. */
    private Decision<Optional<OutgoingMessage>> moneyTurn(ExpenseTurn turn) {
        if(!ExpenseConversationPatterns.GHI_CHU_NOTE_LUU.matcher(turn.f).matches() && !ChatLanguage.password(turn.text)) {
            var moneyTalkDone = moneyTalk(turn);
            if (moneyTalkDone.decided()) return moneyTalkDone;
        }
        return Decision.of(normal(turn.user,turn.account,turn.text,turn.old,turn.state));
    }

    /** Các cách nói về tiền, xét theo thứ tự. */
    private Decision<Optional<OutgoingMessage>> moneyTalk(ExpenseTurn turn) {
        return Decision.tryEach(turn, this::unitAndSlang, this::budgetAndGuess, this::netAndShare, this::debtOrTransfer, this::directionAndBonus);
    }

    /** Câu phủ định, trả lời đơn vị tiền, tiếng lóng "lít", "xị". */
    private Decision<Optional<OutgoingMessage>> unitAndSlang(ExpenseTurn turn) {
        turn.day=time.nowIn(turn.user.zone()).toLocalDate();
        if(ChatLanguage.negative(IncomeSource.intentText(turn.text)) && !turn.f.contains(ExpenseWords.NHAC) &&
                (MoneyIntent.money(turn.f) || ExpenseConversationPatterns.TRA_VAY_NO.matcher(turn.f).matches()))
            return Decision.of(reply(ExpenseConversationMessages.DAY_LA_CAU_PHU_DINH));
        if(turn.p!=null && turn.p.action().equals(ExpenseCodes.UNIT) && !turn.text.contains("?")) {
            String answer=ExpenseConversationPatterns.NGHIN_NGAN_TR_TRIEU.matcher(turn.f).matches() && turn.p.amount()>0?turn.p.amount()+turn.f:turn.f;
            var money=MONEY.matcher(answer);
            if(money.matches() && money.group(2)!=null) {
                String completed=(turn.p.text()+" "+answer).strip();
                return Decision.of(route(turn.user,turn.account,completed,turn.state));
            }
        }
        if(!turn.f.contains(ExpenseWords.NHAC) && ExpenseConversationPatterns.LIT_XI_CHAI_THOI.matcher(turn.f).matches()) return Decision.of(askSlangUnit(turn.text, turn.f, turn.state, turn.now));
        if(ExpenseConversationPatterns.MUA_CHI_TIEU_DO.matcher(turn.f).matches()
                && !turn.f.contains(ExpenseWords.NHAC) && !turn.f.contains(ExpenseWords.THANG_) && !turn.f.contains(ExpenseWords.NGAY_) && !MoneyIntent.money(turn.f)) {
            if(!turn.text.contains("?")) turn.state.ask(ExpenseCodes.UNIT,0,0,Long.parseLong(turn.f.substring(turn.f.lastIndexOf(' ')+1)),
                    turn.text.substring(0,turn.text.lastIndexOf(' ')),turn.now);
            return Decision.of(reply(ExpenseConversationMessages.SO_TIEN_CHUA_CO_DON));
        }
        return Decision.next();
    }

    /** Ngân sách, giả sử, và câu nói đã chi mà chưa rõ. */
    private Decision<Optional<OutgoingMessage>> budgetAndGuess(ExpenseTurn turn) {
        String budget=budgets.handle(turn.uid,turn.text,turn.day,turn.state,turn.p,turn.now);
        if(budget!=null) return Decision.of(reply(budget));
        if(ExpenseConversationPatterns.NEU_GIA_SU_TOI.matcher(turn.f).matches()) return Decision.of(whatIf(turn.uid, turn.f, turn.day));
        if(ExpenseConversationPatterns.TOI_MINH_DA_VUA.matcher(turn.f).matches() && !turn.text.contains("?")
                && !ExpenseConversationPatterns.CHUA_NHAC_MAI_KHONG.matcher(turn.f).matches()) return Decision.of(withdrawalFee(turn.f, turn.state, turn.now));
        if(ExpenseConversationPatterns.CHI_TIEU.matcher(turn.f).matches() && turn.f.startsWith(ExpenseWords.THANG_NAY_CHI_TIEU_) && MoneyIntent.money(turn.f))
            return Decision.of(reply(ExpenseConversationMessages.BAN_DAT_HAN_MUC_HAY));
        return Decision.next();
    }

    /** Thu nhập trừ chi phí, sửa bản nháp, chia đều. */
    private Decision<Optional<OutgoingMessage>> netAndShare(ExpenseTurn turn) {
        if(ExpenseConversationPatterns.LUONG_THU_NHAP_CHAY.matcher(turn.f).matches() && MoneyIntent.money(turn.f)) return Decision.of(netIncome(turn.text, turn.f, turn.state, turn.now));
        if(turn.p!=null && turn.p.action().equals(ExpenseCodes.NET) && ExpenseConversationPatterns.DONG_XAC_NHAN.matcher(turn.f).matches())
            return Decision.of(normal(turn.user,turn.account,turn.p.text(),turn.old,turn.state));
        var changedBatch=batch.editDraft(turn.uid,turn.account,turn.text);
        if(changedBatch.isPresent()) return Decision.of(changedBatch);
        if(turn.f.contains(ExpenseWords.CHIA_DEU) && MoneyIntent.money(turn.f) && !turn.f.contains(ExpenseWords.NHAC)) return Decision.of(shareEvenly(turn.text, turn.f, turn.state, turn.now));
        return Decision.next();
    }

    /** Sổ nợ, dự định trả, chuyển tiền giữa các khoản của mình. */
    private Decision<Optional<OutgoingMessage>> debtOrTransfer(ExpenseTurn turn) {
        String debt=debts.handle(turn.uid,turn.text,turn.day,turn.state,turn.p,turn.now);
        if(debt!=null) {
            batch.clear(turn.account);
            return Decision.of(reply(debt));
        }
        if(ExpenseConversationPatterns.DU_DINH_SAP_TRA.matcher(ChatLanguage.fold(IncomeSource.intentText(turn.text))).matches()
                && MoneyIntent.money(turn.f) && !turn.f.contains(ExpenseWords.NHAC)) return Decision.of(reply(ExpenseConversationMessages.MINH_CHUA_GHI_GIAO_DICH));
        if(ExpenseConversationPatterns.CHUYEN_KHOAN_NOI_BO.matcher(turn.f).matches()
                && MoneyIntent.money(turn.f) && !turn.f.contains(ExpenseWords.NHAC))
            return Decision.of(reply(ExpenseConversationMessages.CHUA_GHI_THU_CHI_NEU));
        try {
            String action=actions.handle(turn.uid,turn.text,turn.day,turn.state,turn.p,turn.now);
            if(action!=null) {
                batch.clear(turn.account);
                return Decision.of(reply(action));
            }
        } catch(IllegalArgumentException | ArithmeticException | DateTimeException ex) {
            return Decision.of(reply(ExpenseConversationMessages.KIEM_TRA_LAI_NGAY_NOI));
        }
        return Decision.next();
    }

    /** Trả lời thu hay chi, tiền thưởng thêm. */
    private Decision<Optional<OutgoingMessage>> directionAndBonus(ExpenseTurn turn) {
        if(turn.p!=null && turn.p.action().equals(ExpenseCodes.DIRECTION) && ExpenseConversationPatterns.CHI_THU_TIEN_VAO.matcher(turn.f).matches() && !MoneyIntent.money(turn.f)
                && !turn.text.contains("?") && !ExpenseConversationPatterns.THU_CHI_THANG_TUAN.matcher(turn.f).matches()) {
            boolean income=ExpenseConversationPatterns.THU_TIEN_VAO.matcher(turn.f).matches();
            turn.text=(income?"+":"-")+turn.p.amount()+"đ "+ExpenseConversationPatterns.THU_CHI_TIEN_VAO.matcher(turn.text).replaceFirst("");
        }
        if(turn.p!=null && turn.p.action().equals(ExpenseCodes.BONUS) && ExpenseConversationPatterns.CUNG_HOM_QUA_NAY.matcher(turn.f).matches())
            turn.text=turn.p.text()+(turn.f.endsWith(SpendingTextWords.QUA)?ExpenseConversationMessages.HOM_QUA:ExpenseConversationMessages.HOM_NAY);
        if(ExpenseConversationPatterns.CON_THUONG_THEM.matcher(turn.f).matches() && MoneyIntent.money(turn.f) && !turn.text.contains("?")) {
            turn.state.ask(ExpenseCodes.BONUS,0,0,0,turn.text.substring(4),turn.now);
            return Decision.of(reply(ExpenseConversationMessages.KHOAN_THUONG_NHAN_HOM_QUA));
        }
        return Decision.next();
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
