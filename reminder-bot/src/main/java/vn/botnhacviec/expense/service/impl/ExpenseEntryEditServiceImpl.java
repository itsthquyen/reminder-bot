package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.expense.service.BillPartService;
import vn.botnhacviec.expense.service.EditableEntryService;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseEntryEditMessages;
import vn.botnhacviec.expense.constants.ExpenseEntryEditPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.expense.repository.ExpenseEntryEditRepository;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.dto.EntryPart;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.ledger.repository.EntryPartRepository;
import vn.botnhacviec.ledger.utils.MoneyIntent;

import java.util.regex.Matcher;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class ExpenseEntryEditServiceImpl implements ExpenseEntryEditService {
    private final ExpenseEntryEditRepository repository;
    private final CryptoService crypto;
    private final EntryPartRepository parts;
    private final EditableEntryService editable;
    private final BillPartService billParts;

    public ExpenseEntryEditServiceImpl(ExpenseEntryEditRepository repository,CryptoService crypto, EntryPartRepository parts,
            EditableEntryService editable, BillPartService billParts) {
        this.billParts = billParts;
        this.editable = editable;
        this.repository = repository;
        this.crypto=crypto;
        this.parts = parts;
    }

    @Override
    public boolean linked(long uid,long id) {
        return editable.linked(uid, id);
    }

    private String metadata(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction p,long now) {
        return Decision.firstOf(new MetadataEdit(uid, raw, today, state, p, now), null,
                this::readTarget, this::readChange, this::saveMetadata);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class MetadataEdit {
        private final long uid;
        private final String raw;
        private final LocalDate today;
        private final FinanceContext state;
        private final PendingFinanceAction p;
        private final long now;
        private boolean commit;
        private String text;
        private Matcher command;
        private long id;
        private long version;
        private EditableEntry item;
        private String description;
        private long expected;
        private String tripName;

        private MetadataEdit(long uid, String raw, LocalDate today, FinanceContext state, PendingFinanceAction p, long now) {
            this.uid = uid;
            this.raw = raw;
            this.today = today;
            this.state = state;
            this.p = p;
            this.now = now;
        }
    }

    /** Khoản nào, còn sửa được không. */
    private Decision<String> readTarget(MetadataEdit turn) {
        turn.commit=turn.p!=null && turn.p.action().equals(ExpenseCodes.META)
                && ExpenseEntryEditPatterns.DONG_XAC_NHAN_OK.matcher(ChatLanguage.fold(turn.raw)).matches();
        turn.text=turn.commit?turn.p.text():turn.raw.strip();
        String f=ChatLanguage.fold(turn.text);
        turn.command=ExpenseEntryEditPatterns.CHUYEN_GAN_DOI_SUA.matcher(f);
        if(!turn.command.matches()) return Decision.of(null);
        if(f.contains("?")) return Decision.of(ExpenseEntryEditMessages.MINH_CHUA_THAY_DOI_GI);
        turn.id=turn.commit?turn.p.target():turn.state.entry;
        turn.version=turn.commit?turn.p.revision():turn.state.revision;
        if(turn.id==0) return Decision.of(ExpenseEntryEditMessages.CHUA_RO_GIAO_DICH_TRA);
        var rows=editable.candidates(turn.uid,turn.id);
        if(rows.isEmpty() || rows.getFirst().revision()!=turn.version) return Decision.of(ExpenseEntryEditPatterns.STALE);
        turn.item=rows.getFirst();
        if(linked(turn.uid,turn.id)) return Decision.of(ExpenseEntryEditMessages.KHOAN_DA_TACH_HOAC_HOAN);
        return Decision.next();
    }

    /** Đổi ngày, chuyến đi hay danh mục. */
    private Decision<String> readChange(MetadataEdit turn) {
        String value=turn.command.group(1);
        turn.tripName=null;
        if(ExpenseEntryEditPatterns.NGAY_HOM_QUA_NAY.matcher(value).matches()) {
            var date=day(value,turn.today);
            if(date==null || date.isAfter(turn.today)) return Decision.of(ExpenseEntryEditMessages.KHONG_GHI_GIAO_DICH_TUONG);
            turn.expected=date.toEpochDay();
            turn.description=ExpenseEntryEditMessages.NGAY.formatted(DAY.format(date));
        } else if(value.equals(ExpenseWords.CA_NHAN) || value.startsWith(ExpenseWords.CHUYEN_)) {
            if(value.equals(ExpenseWords.CA_NHAN)) {
                turn.expected=0;
                turn.description=ExpenseEntryEditMessages.SO_CA_NHAN;
            } else {
                turn.tripName=turn.text.substring(turn.command.start(1)+7).strip();
                if(turn.tripName.isBlank() || turn.tripName.length()>ExpenseLimits.MAX_TRIP_NAME
                        || turn.tripName.startsWith("#")) return Decision.of(ExpenseEntryEditMessages.HAY_GHI_TEN_CHUYEN_CU);
                String key=ChatLanguage.fold(turn.tripName);
                var trips=repository.findSpendingTripByUserId(turn.uid)
                        .stream().filter(t->ChatLanguage.fold(t.getValue()).equals(key)).toList();
                if(trips.size()>1) return Decision.of(ExpenseEntryEditMessages.CO_NHIEU_CHUYEN_TRUNG_TEN);
                turn.expected=trips.isEmpty()?-1:trips.getFirst().getKey();
                turn.description=ExpenseEntryEditMessages.GIU_NGUYEN_CHUYEN_DANG_MO.formatted(
                        (turn.expected<0?ExpenseEntryEditMessages.CHUYEN_MOI:ExpenseEntryEditMessages.CHUYEN_2)+turn.tripName);
            }
        } else {
            var category=ExpenseCategory.GROUPS.stream()
                    .filter(c->ChatLanguage.fold(c).equals(value)).findFirst();
            if(turn.item.income() || category.isEmpty()) return Decision.of(ExpenseEntryEditMessages.VI_DU_KHOAN_NAY_LA);
            turn.description=ExpenseEntryEditMessages.DANH_MUC.formatted(category.get());
            turn.expected=0;
        }
        return Decision.next();
    }

    /** Hỏi lại, đồng ý rồi mới ghi. */
    private Decision<String> saveMetadata(MetadataEdit turn) {
        String message="#"+turn.id+" · "+turn.item.label()+" · "+money(turn.item.amount())+" → "+turn.description;
        if(!turn.commit) {
            turn.state.ask(ExpenseCodes.META,turn.id,turn.version,turn.expected,turn.text,turn.now);
            return Decision.of(ExpenseEntryEditMessages.NHAN_DONG_HOAC_HUY_TRONG.formatted(message));
        }
        if(turn.p.amount()!=turn.expected) return Decision.of(ExpenseEntryEditPatterns.STALE);
        if(turn.description.startsWith(ExpenseEntryEditMessages.NGAY_2)) {
            repository.updateSpendingEntrySpentOnByUserIdAndId(LocalDate.ofEpochDay(turn.expected), turn.uid, turn.id);
        } else if(turn.description.startsWith(ExpenseEntryEditMessages.DANH_MUC_2)) {
            repository.updateSpendingEntryCategoryOverrideByUserIdAndId(
                    turn.description.substring(ExpenseEntryEditMessages.DANH_MUC_2.length()), turn.uid, turn.id);
        } else {
            if(turn.expected<0) {
                repository.insertSpendingTrip(turn.uid, crypto.encryptText(turn.tripName));
                turn.expected=repository.findSpendingTripByUserId2(turn.uid);
            }
            repository.updateSpendingEntryTripIdByUserIdAndId(turn.expected==0?null:turn.expected, turn.uid, turn.id);
        }
        turn.state.entry(turn.id,turn.version+1);
        return Decision.of(ExpenseEntryEditMessages.DA_SUA.formatted(message));
    }

    @Override
    public String handle(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction p,long now) {
        return Decision.firstOf(new EntryEdit(uid, text, date, s, p, now), null,
                this::otherEdits, this::readKind, this::notAnEdit, this::readValue, this::findEntry, this::describe, this::save);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class EntryEdit {
        private final long uid;
        private String text;
        private final LocalDate date;
        private final FinanceContext s;
        private final PendingFinanceAction p;
        private final long now;
        private String f;
        private boolean confirmed;
        private boolean split;
        private boolean refund;
        private boolean edit;
        private long id;
        private long version;
        private long value;
        private EditableEntry item;
        private String message;
        private List<EntryPart> allocation;

        private EntryEdit(long uid, String text, LocalDate date, FinanceContext s, PendingFinanceAction p, long now) {
            this.uid = uid;
            this.text = text;
            this.date = date;
            this.s = s;
            this.p = p;
            this.now = now;
        }
    }

    /** Sửa ngày, danh mục, một phần của hóa đơn, hoặc hóa đơn nhiều phần. */
    private Decision<String> otherEdits(EntryEdit turn) {
        String shortForm=ChatLanguage.fold(turn.text);
        if(turn.s.entry!=0 && !turn.text.contains("?") && !turn.text.contains("\n") &&
                ExpenseEntryEditPatterns.CON_LAI_LA_VE.matcher(shortForm).matches()) {
            boolean remaining=parts.partsOf(turn.uid).getOrDefault(turn.s.entry,List.of()).stream().anyMatch(EntryPart::remainder);
            if(remaining) {
                if(shortForm.startsWith(ExpenseWords.CON_LAI_)) turn.text=ExpenseEntryEditMessages.CON_LAI_LA.formatted(
                        turn.text.substring("con lai ".length()));
                else turn.text=ExpenseEntryEditMessages.TRONG_DO.formatted(turn.text);
            }
        }
        turn.f=ExpenseEntryEditPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(turn.text)).replaceFirst("").strip();
        String meta=metadata(turn.uid,turn.text,turn.date,turn.s,turn.p,turn.now);
        if(meta!=null) return Decision.of(meta);
        String change=billParts.changePart(turn.uid,turn.text,turn.s,turn.p,turn.now);
        if(change!=null) return Decision.of(change);
        String combined=billParts.combined(turn.uid,turn.text,turn.date,turn.s,turn.p,turn.now);
        if(combined!=null) return Decision.of(combined);
        return Decision.next();
    }

    /** Tách khoản, hoàn tiền hay sửa số tiền. */
    private Decision<String> readKind(EntryEdit turn) {
        turn.confirmed=turn.p!=null && turn.p.action().startsWith("ENTRY_") && ExpenseEntryEditPatterns.DONG_XAC_NHAN_OK_2.matcher(turn.f).matches();
        if(turn.confirmed) {
            turn.text=turn.p.text();
            turn.f=ChatLanguage.fold(turn.text);
        }
        turn.split=turn.f.startsWith(ExpenseWords.TRONG_DO_) || turn.f.startsWith(ExpenseWords.BAO_GOM_) || turn.f.startsWith(ExpenseWords.CON_LAI_LA_);
        turn.refund=ExpenseEntryEditPatterns.TOI_SHOP_DUOC_VUA.matcher(turn.f).matches() && MoneyIntent.money(turn.f);
        if ((ExpenseCategory.repair(turn.f) || ExpenseEntryEditPatterns.SUA.matcher(turn.text).matches())
                && !turn.f.contains(ExpenseWords.THANH_)) return Decision.of(null);
        turn.edit=ExpenseEntryEditPatterns.NHAM_SUA_DOI_CONG.matcher(turn.f).matches()
                || ExpenseEntryEditPatterns.CO_THOI.matcher(turn.f).matches();
        return Decision.next();
    }

    /** Không phải câu sửa thì nhường. */
    private Decision<String> notAnEdit(EntryEdit turn) {
        if(!turn.split && !turn.refund && !turn.edit || turn.f.contains("#")
                || ExpenseEntryEditPatterns.SUA_DOI_KHOAN_THU.matcher(turn.f).matches()) return Decision.of(null);
        if(turn.f.contains("?") || ExpenseEntryEditPatterns.KHONG_CHUA_NEU_MAI.matcher(turn.f).matches())
            return Decision.of(ExpenseEntryEditMessages.CHUA_THAY_DOI_GIAO_DICH);
        turn.id=turn.confirmed?turn.p.target():turn.s.entry;
        turn.version=turn.confirmed?turn.p.revision():turn.s.revision;
        turn.value=0;
        return Decision.next();
    }

    /** Đọc số tiền mới và tên khoản. */
    private Decision<String> readValue(EntryEdit turn) {
        if(!turn.split) {
            var m=MONEY.matcher(turn.f);
            if(!m.find()) return Decision.of(null);
            turn.value=parseAmount(m.group(1),m.group(2));
            String head=turn.f.substring(0,m.start()).strip();
            String tail=turn.f.substring(m.end()).strip();
            if(m.find() || turn.value<=0 || turn.value>MoneyLimits.MAX_AMOUNT) return Decision.of(ExpenseEntryEditMessages.CHI_GUI_MOT_SO_TIEN);
            String name=turn.refund?ExpenseEntryEditPatterns.TIEN.matcher((ExpenseEntryEditPatterns.TOI_SHOP_DUOC_VUA_2.matcher(head)
                    .replaceFirst("")+" "+tail).strip()).replaceFirst(""):
                    ExpenseEntryEditPatterns.EDIT.matcher(head+" ").replaceFirst("$1").strip();
            if(!turn.refund && !ExpenseEntryEditPatterns.THOI_CO_VAO_HOA.matcher(tail)
                    .matches()) return Decision.of(ExpenseEntryEditMessages.BAN_MUON_SUA_KHOAN_NAO);
            if(ExpenseEntryEditPatterns.LAI_THANH_KHOAN_NAY.matcher(name).matches()) name="";
            if(!turn.confirmed && ExpenseEntryEditPatterns.KHOAN_THU_NHAT_HAI.matcher(name).matches()) {
                String n=name.substring(10);
                int index=switch(n){case ExpenseWords.NHAT ->1;case ExpenseWords.HAI ->2;case ExpenseWords.BA ->3;default->Integer.parseInt(n);};
                if(index>turn.s.shown.size()) return Decision.of(ExpenseEntryEditPatterns.STALE);
                var ref=turn.s.shown.get(index-1);
                turn.id=ref.id();
                turn.version=ref.revision();
            } else if(!turn.confirmed && !name.isEmpty()) {
                String key=" "+name+" ";
                var matches=editable.candidates(turn.uid,0).stream().filter(i->(!turn.refund || !i.income()) &&
                        (" "+ChatLanguage.fold(i.label())+" ").contains(key)).toList();
                if(matches.size()!=1) return Decision.of(ExpenseEntryEditMessages.CHUA_XAC_DINH_DUOC_MOT);
                EditableEntry found=matches.getFirst();
                if(turn.id!=found.id()) turn.version=found.revision();
                turn.id=found.id();
            }
        }
        return Decision.next();
    }

    /** Tìm đúng khoản, còn đúng phiên bản đang xem. */
    private Decision<String> findEntry(EntryEdit turn) {
        if(turn.id==0) return Decision.of(ExpenseEntryEditMessages.MINH_CHUA_BIET_BAN_MUON);
        var rows=editable.candidates(turn.uid,turn.id);
        if(rows.isEmpty() || rows.getFirst().revision()!=turn.version) return Decision.of(ExpenseEntryEditPatterns.STALE);
        turn.item=rows.getFirst();
        if((turn.split || turn.refund) && turn.item.income()) return Decision.of(ExpenseEntryEditMessages.CHON_KHOAN_CHI_CAN_TACH);
        return Decision.next();
    }

    /** Viết ra sẽ đổi gì, và kiểm số tiền có hợp lý không. */
    private Decision<String> describe(EntryEdit turn) {
        turn.allocation=new ArrayList<>();
        if(turn.split) {
            var old=parts.partsOf(turn.uid).getOrDefault(turn.id,List.of());
            if(turn.f.startsWith(ExpenseWords.CON_LAI_LA_)) {
                String name=turn.text.substring(11).strip();
                if(name.isBlank() || name.length()>ExpenseLimits.MAX_TRIP_NAME
                        || MoneyIntent.money(turn.f)) return Decision.of(ExpenseEntryEditMessages.CHI_GUI_TEN_CHO_PHAN);
                if(old.stream().noneMatch(EntryPart::remainder)) return Decision.of(ExpenseEntryEditMessages.KHOAN_NAY_KHONG_CO_PHAN);
                for(EntryPart part:old) turn.allocation.add(part.remainder()?new EntryPart(name,part.amount(),false):part);
            } else {
                if(old.isEmpty() && linked(turn.uid,turn.id)) return Decision.of(ExpenseEntryEditMessages.KHOAN_DA_HOAN_TIEN_KHONG);
                for(EntryPart part:old) if(!part.remainder()) turn.allocation.add(part);
                long remaining=turn.item.amount()-turn.allocation.stream().mapToLong(EntryPart::amount).sum();
                for(String piece:ExpenseEntryEditPatterns.VA.split(turn.text.substring(turn.f.startsWith(ExpenseWords.BAO_GOM_)?8:9))) {
                    Entry entry=parse(piece.strip(),turn.date);
                    if(entry==null || entry.label().isBlank() || turn.allocation.size()>=ExpenseLimits.MAX_BATCH)
                        return Decision.of(ExpenseEntryEditMessages.VI_DU_TRONG_DO_KHACH);
                    remaining-=entry.amount();
                    turn.allocation.add(new EntryPart(entry.label(),entry.amount(),false));
                }
                if(remaining<0) return Decision.of(ExpenseEntryEditMessages.VUOT_TONG_GOC_CHUA_TACH.formatted(money(-remaining)));
                if(remaining>0) turn.allocation.add(new EntryPart(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,remaining,true));
            }
            var out=new StringBuilder(ExpenseEntryEditMessages.TACH.formatted(turn.id, money(turn.item.amount())));
            for(var part:turn.allocation) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            turn.message=out.toString();
            if(turn.message.length()>ExpenseLimits.MAX_REPLY) return Decision.of(ExpenseEntryEditMessages.DANH_SACH_QUA_DAI_HAY);
        } else if(turn.refund) {
            if(parts.partsOf(turn.uid).containsKey(turn.id)) return Decision.of(ExpenseEntryEditMessages.KHOAN_NAY_DA_TACH_CHUA);
            long returned=repository.sumSpendingEntryByUserIdAndRefundOf(turn.uid, turn.id);
            if(turn.value>turn.item.amount()-returned)
                return Decision.of(ExpenseEntryEditMessages.TIEN_HOAN_VUOT_GIA_TRI.formatted(money(turn.item.amount()-returned)));
            turn.message=ExpenseEntryEditMessages.HOAN_CHO_CHI_RONG_CON.formatted(money(turn.value), turn.id, turn.item.label(),
                    money(turn.item.amount()-returned-turn.value));
        } else {
            if(linked(turn.uid,turn.id)) return Decision.of(ExpenseEntryEditMessages.KHONG_THE_SUA_TRUC_TIEP);
            if(turn.f.startsWith(ExpenseWords.CONG_)) turn.value+=turn.item.amount();
            if(turn.value>MoneyLimits.MAX_AMOUNT) return Decision.of(ExpenseEntryEditMessages.SO_TIEN_QUA_LON);
            turn.message=ExpenseEntryEditMessages.DOI_TU_THANH.formatted(turn.id, turn.item.label(), money(turn.item.amount()), money(turn.value));
        }
        return Decision.next();
    }

    /** Hỏi lại trước khi ghi, đồng ý rồi mới ghi. */
    private Decision<String> save(EntryEdit turn) {
        if(!turn.confirmed) {
            turn.s.ask(ExpenseCodes.ENTRY_CHANGE,turn.id,turn.version,turn.value,turn.text,turn.now);
            return Decision.of(ExpenseEntryEditMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(turn.message));
        }
        if(turn.value!=turn.p.amount()) return Decision.of(ExpenseEntryEditPatterns.STALE);
        if(repository.updateSpendingEntryRevisionAmountByUserIdAndIdAndRevision(turn.split||turn.refund?turn.item.amount():turn.value,
                turn.uid, turn.id, turn.version)!=1) return Decision.of(ExpenseEntryEditPatterns.STALE);
        if(turn.split) {
            editable.saveParts(turn.uid,turn.id,turn.allocation);
        } else if(turn.refund) {
            repository.insertSpendingEntry2(turn.date, turn.value, turn.uid, turn.id);
        }
        turn.s.entry(turn.id,turn.version+1);
        return Decision.of(ExpenseEntryEditMessages.DA_GHI.formatted(turn.message));
    }
}
