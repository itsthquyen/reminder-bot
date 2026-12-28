package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseEntryEditMessages;
import vn.botnhacviec.expense.constants.ExpenseEntryEditPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.repository.ExpenseEntryEditRepository;
import vn.botnhacviec.expense.service.BillPartService;
import vn.botnhacviec.expense.service.EditableEntryService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.dto.EntryPart;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.ledger.repository.EntryPartRepository;
import java.util.regex.Matcher;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class BillPartServiceImpl implements BillPartService {

    private final ExpenseEntryEditRepository repository;
    private final CryptoService crypto;
    private final EntryPartRepository parts;
    private final EditableEntryService editable;

    public BillPartServiceImpl(ExpenseEntryEditRepository repository, CryptoService crypto, EntryPartRepository parts,
            EditableEntryService editable) {
        this.repository = repository;
        this.crypto = crypto;
        this.parts = parts;
        this.editable = editable;
    }

    @Override
    public String combined(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction pending,long now) {
        return Decision.firstOf(new CombinedBill(uid, text, date, s, pending, now), null,
                this::readTotal, this::readItems, this::saveBill);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class CombinedBill {
        private final long uid;
        private String text;
        private final LocalDate date;
        private final FinanceContext s;
        private final PendingFinanceAction pending;
        private final long now;
        private boolean confirm;
        private Matcher pattern;
        private long amount;
        private List<EntryPart> items;

        private CombinedBill(long uid, String text, LocalDate date, FinanceContext s, PendingFinanceAction pending, long now) {
            this.uid = uid;
            this.text = text;
            this.date = date;
            this.s = s;
            this.pending = pending;
            this.now = now;
        }
    }

    /** "tổng cộng 200k gồm thịt 100k và rau 20k". */
    private Decision<String> readTotal(CombinedBill turn) {
        String f=ChatLanguage.fold(turn.text);
        turn.confirm=turn.pending!=null && turn.pending.action().equals(ExpenseCodes.COMBINED) && ExpenseEntryEditPatterns.DONG_XAC_NHAN.matcher(f).matches();
        if(turn.confirm) {
            turn.text=turn.pending.text();
            f=ChatLanguage.fold(turn.text);
        }
        turn.pattern=ExpenseEntryEditPatterns.TONG_CONG_CHI_BAO.matcher(f);
        if(!turn.pattern.matches()) return Decision.of(null);
        var total=MONEY.matcher(turn.pattern.group(1));
        if(f.contains("?") || !total.matches()) return Decision.of(ExpenseEntryEditMessages.CHUA_GHI_VI_DU_TONG);
        turn.amount=parseAmount(total.group(1),total.group(2));
        if(turn.amount<=0 || turn.amount>MoneyLimits.MAX_AMOUNT) return Decision.of(ExpenseEntryEditMessages.TONG_KHONG_HOP_LE);
        return Decision.next();
    }

    /** Từng phần của hóa đơn. */
    private Decision<String> readItems(CombinedBill turn) {
        turn.items=new ArrayList<EntryPart>();
        long remainder=turn.amount;
        for(String piece:ExpenseEntryEditPatterns.VA.split(turn.text.substring(turn.pattern.start(2)))) {
            Entry entry=parse(piece.strip(),turn.date);
            if(entry==null || entry.label().isBlank() || turn.items.size()>=ExpenseLimits.MAX_BATCH || !entry.day().equals(turn.date))
                return Decision.of(ExpenseEntryEditMessages.CHUA_GHI_GUI_TUNG_PHAN);
            remainder-=entry.amount();
            turn.items.add(new EntryPart(entry.label(),entry.amount(),false));
        }
        if(remainder<0) return Decision.of(ExpenseEntryEditMessages.VUOT_TONG_GOC_CHUA_GHI.formatted(money(-remainder)));
        if(remainder>0) turn.items.add(new EntryPart(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,remainder,true));
        return Decision.next();
    }

    /** Hỏi lại, đồng ý rồi mới ghi. */
    private Decision<String> saveBill(CombinedBill turn) {
        var trips=repository.findSpendingTripByUserIdAndActive(turn.uid);
        Long trip=trips.isEmpty()?null:trips.getFirst();
        long scope=trip==null?0:trip;
        if(!turn.confirm) {
            var out=new StringBuilder(ExpenseEntryEditMessages.MOT_HOA_DON.formatted(money(turn.amount),
                    (trip==null?ExpenseEntryEditMessages.CA_NHAN:ExpenseEntryEditMessages.CHUYEN.formatted(trip))));
            for(var part:turn.items) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            if(out.length()>ExpenseLimits.MAX_REPLY) return Decision.of(ExpenseEntryEditMessages.DANH_SACH_QUA_DAI_CHUA);
            turn.s.ask(ExpenseCodes.COMBINED,scope,turn.date.toEpochDay(),turn.amount,turn.text,turn.now);
            return Decision.of(ExpenseEntryEditMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(out));
        }
        if(scope!=turn.pending.target()
                || turn.date.toEpochDay()!=turn.pending.revision()) return Decision.of(ExpenseEntryEditMessages.NGAY_HOAC_CHUYEN_DA_DOI);
        repository.insertSpendingEntry(turn.uid, trip, turn.date, turn.amount, crypto.encryptText(ExpenseEntryEditMessages.HOA_DON_NHIEU_PHAN), turn.s.wallet);
        long id=repository.findSpendingEntryByUserId(turn.uid);
        editable.saveParts(turn.uid,id,turn.items);
        turn.s.entry(id,0);
        return Decision.of(ExpenseEntryEditMessages.DA_GHI_MOT_HOA_DON.formatted(id, money(turn.amount)));
    }

    @Override
    public String changePart(long uid,String text,FinanceContext s,PendingFinanceAction p,long now) {
        return Decision.firstOf(new PartEdit(uid, text, s, p, now), null,
                this::readPart, this::readPartValue, this::savePart);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class PartEdit {
        private final long uid;
        private final String text;
        private final FinanceContext s;
        private final PendingFinanceAction p;
        private final long now;
        private String f;
        private boolean choose;
        private boolean commit;
        private long id;
        private long version;
        private List<EntryPart> original;
        private String command;
        private int pos;
        private List<EntryPart> matches;
        private long value;
        private long total;
        private EntryPart target;
        private long revised;

        private PartEdit(long uid, String text, FinanceContext s, PendingFinanceAction p, long now) {
            this.uid = uid;
            this.text = text;
            this.s = s;
            this.p = p;
            this.now = now;
        }
    }

    /** Sửa phần nào của hóa đơn. */
    private Decision<String> readPart(PartEdit turn) {
        turn.f=ChatLanguage.fold(turn.text);
        turn.choose=turn.p!=null && turn.p.action().equals(ExpenseCodes.PART) && ExpenseEntryEditPatterns.GIU_TONG_DOI.matcher(turn.f).matches();
        turn.commit=turn.p!=null && turn.p.action().startsWith("PART_") && ExpenseEntryEditPatterns.DONG_XAC_NHAN.matcher(turn.f).matches();
        if(!turn.choose && !turn.commit && (!ExpenseEntryEditPatterns.SUA_THANH.matcher(turn.f).matches() || turn.s.entry==0
                || turn.f.contains("?"))) return Decision.of(null);
        turn.id=turn.choose||turn.commit?turn.p.target():turn.s.entry;
        turn.version=turn.choose||turn.commit?turn.p.revision():turn.s.revision;
        turn.original=parts.partsOf(turn.uid).getOrDefault(turn.id,List.of());
        if(turn.original.isEmpty()) return Decision.of(turn.choose||turn.commit?ExpenseEntryEditPatterns.STALE:null);
        turn.command=turn.choose||turn.commit?turn.p.text():turn.f;
        turn.pos=turn.command.lastIndexOf(" thanh ");
        String key=turn.command.substring(4,turn.pos);
        turn.matches=turn.original.stream().filter(part->ChatLanguage.fold(part.label()).equals(key)).toList();
        if(turn.matches.size()!=1) return Decision.of(ExpenseEntryEditMessages.CHON_DUNG_TEN_MOT_PHAN);
        return Decision.next();
    }

    /** Số tiền mới và phiên bản của hóa đơn. */
    private Decision<String> readPartValue(PartEdit turn) {
        var m=MONEY.matcher(turn.command.substring(turn.pos+7));
        if(!m.matches()) return Decision.of(ExpenseEntryEditMessages.SO_TIEN_CHUA_RO_GHI);
        turn.value=parseAmount(m.group(1),m.group(2));
        if(turn.value<=0 || turn.value>MoneyLimits.MAX_AMOUNT) return Decision.of(ExpenseEntryEditMessages.SO_TIEN_KHONG_HOP_LE);
        var current=editable.candidates(turn.uid,turn.id);
        if(current.isEmpty() || current.getFirst().revision()!=turn.version) return Decision.of(ExpenseEntryEditPatterns.STALE);
        turn.total=current.getFirst().amount();
        turn.target=turn.matches.getFirst();
        turn.revised=turn.total-turn.target.amount()+turn.value;
        if(!turn.choose && !turn.commit) {
            turn.s.ask(ExpenseCodes.PART,turn.id,turn.version,turn.value,turn.command,turn.now);
            return Decision.of(ExpenseEntryEditMessages.DOI_THANH_NHAN_GIU_TONG.formatted(turn.target.label(), money(turn.value),
                    money(turn.total), money(turn.revised)));
        }
        return Decision.next();
    }

    /** Giữ nguyên tổng hay đổi cả tổng, rồi ghi. */
    private Decision<String> savePart(PartEdit turn) {
        boolean keep=turn.choose?turn.f.equals(ExpenseWords.GIU_TONG):turn.p.action().equals(ExpenseCodes.PART_KEEP);
        long next=keep?turn.total:turn.revised;
        var updated=new ArrayList<EntryPart>();
        for(var part:turn.original) {
            if(part==turn.target) updated.add(new EntryPart(part.label(),turn.value,false));
            else if(!part.remainder()) updated.add(part);
        }
        long left=next-updated.stream().mapToLong(EntryPart::amount).sum();
        if(left<0 || next>MoneyLimits.MAX_AMOUNT) return Decision.of(ExpenseEntryEditMessages.KHONG_DU_PHAN_CHUA_LOAI);
        if(left>0) updated.add(new EntryPart(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,left,true));
        if(!turn.commit) {
            turn.s.ask(keep?ExpenseCodes.PART_KEEP:ExpenseCodes.PART_TOTAL,turn.id,turn.version,turn.value,turn.command,turn.now);
            return Decision.of(ExpenseEntryEditMessages.XAC_NHAN_SUA_THANH_TONG.formatted(turn.target.label(), money(turn.value), money(next), money(left)));
        }
        if(repository.updateSpendingEntryAmountByUserIdAndIdAndRevision(next, turn.uid, turn.id,
                turn.version)!=1) return Decision.of(ExpenseEntryEditPatterns.STALE);
        editable.saveParts(turn.uid,turn.id,updated);
        turn.s.entry(turn.id,turn.version+1);
        return Decision.of(ExpenseEntryEditMessages.DA_SUA_HOA_DON_TONG.formatted(turn.id, money(next)));
    }
}
