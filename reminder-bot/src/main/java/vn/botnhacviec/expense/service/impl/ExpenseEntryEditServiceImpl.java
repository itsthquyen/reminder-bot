package vn.botnhacviec.expense.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseEntryEditMessages;
import vn.botnhacviec.expense.constants.ExpenseEntryEditPatterns;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.dto.EditableEntry;
import vn.botnhacviec.expense.dto.EntryPart;
import vn.botnhacviec.expense.dto.FinanceContext;
import vn.botnhacviec.expense.dto.PendingFinanceAction;
import vn.botnhacviec.expense.repository.ExpenseEntryEditRepository;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseEntryEditServiceImpl implements ExpenseEntryEditService {
    private final ExpenseEntryEditRepository repository;
    private final CryptoService crypto;

    public ExpenseEntryEditServiceImpl(ExpenseEntryEditRepository repository,CryptoService crypto) {
        this.repository = repository;
        this.crypto=crypto;
    }

    @Override
    public Map<Long,List<EntryPart>> parts(long uid) {
        Map<Long,List<EntryPart>> result=new HashMap<>();
        repository.findSpendingPartByUserId(result, uid);
        return result;
    }

    @Override
    public boolean linked(long uid,long id) {
        return repository.countSpendingEntryByEntryId(uid, id)>0;
    }

    private List<EditableEntry> candidates(long uid,long id) {
        return repository.findSpendingEntryByUserIdAndRefundOfAndTransferId(id, id==0?new Object[]{uid}:new Object[]{uid,id});
    }

    private String combined(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction pending,long now) {
        String f=ChatLanguage.fold(text);
        boolean confirm=pending!=null && pending.action().equals(ExpenseCodes.COMBINED) && ExpenseEntryEditPatterns.DONG_XAC_NHAN.matcher(f).matches();
        if(confirm) {
            text=pending.text();
            f=ChatLanguage.fold(text);
        }
        var pattern=ExpenseEntryEditPatterns.TONG_CONG_CHI_BAO.matcher(f);
        if(!pattern.matches()) return null;
        var total=MONEY.matcher(pattern.group(1));
        if(f.contains("?") || !total.matches()) return ExpenseEntryEditMessages.CHUA_GHI_VI_DU_TONG;
        long amount=parseAmount(total.group(1),total.group(2));
        if(amount<=0 || amount>MoneyLimits.MAX_AMOUNT) return ExpenseEntryEditMessages.TONG_KHONG_HOP_LE;
        var items=new ArrayList<EntryPart>();
        long remainder=amount;
        for(String piece:ExpenseEntryEditPatterns.VA.split(text.substring(pattern.start(2)))) {
            Entry entry=parse(piece.strip(),date);
            if(entry==null || entry.label().isBlank() || items.size()>=ExpenseLimits.MAX_BATCH || !entry.day().equals(date))
                return ExpenseEntryEditMessages.CHUA_GHI_GUI_TUNG_PHAN;
            remainder-=entry.amount();
            items.add(new EntryPart(entry.label(),entry.amount(),false));
        }
        if(remainder<0) return ExpenseEntryEditMessages.VUOT_TONG_GOC_CHUA_GHI.formatted(money(-remainder));
        if(remainder>0) items.add(new EntryPart(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,remainder,true));
        var trips=repository.findSpendingTripByUserIdAndActive(uid);
        Long trip=trips.isEmpty()?null:trips.getFirst();
        long scope=trip==null?0:trip;
        if(!confirm) {
            var out=new StringBuilder(ExpenseEntryEditMessages.MOT_HOA_DON.formatted(money(amount), (trip==null?ExpenseEntryEditMessages.CA_NHAN:ExpenseEntryEditMessages.CHUYEN.formatted(trip))));
            for(var part:items) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            if(out.length()>ExpenseLimits.MAX_REPLY) return ExpenseEntryEditMessages.DANH_SACH_QUA_DAI_CHUA;
            s.ask(ExpenseCodes.COMBINED,scope,date.toEpochDay(),amount,text,now);
            return ExpenseEntryEditMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(out);
        }
        if(scope!=pending.target() || date.toEpochDay()!=pending.revision()) return ExpenseEntryEditMessages.NGAY_HOAC_CHUYEN_DA_DOI;
        repository.insertSpendingEntry(uid, trip, date, amount, crypto.encryptText(ExpenseEntryEditMessages.HOA_DON_NHIEU_PHAN), s.wallet);
        long id=repository.findSpendingEntryByUserId(uid);
        saveParts(uid,id,items);
        s.entry(id,0);
        return ExpenseEntryEditMessages.DA_GHI_MOT_HOA_DON.formatted(id, money(amount));
    }

    private void saveParts(long uid,long id,List<EntryPart> items) {
        repository.deleteSpendingPartByUserIdAndEntryId(uid, id);
        for(EntryPart part:items) repository.insertSpendingPart(uid, id, crypto.encryptText(part.label()), part.amount(), part.remainder());
    }

    private String changePart(long uid,String text,FinanceContext s,PendingFinanceAction p,long now) {
        String f=ChatLanguage.fold(text);
        boolean choose=p!=null && p.action().equals(ExpenseCodes.PART) && ExpenseEntryEditPatterns.GIU_TONG_DOI.matcher(f).matches();
        boolean commit=p!=null && p.action().startsWith("PART_") && ExpenseEntryEditPatterns.DONG_XAC_NHAN.matcher(f).matches();
        if(!choose && !commit && (!ExpenseEntryEditPatterns.SUA_THANH.matcher(f).matches() || s.entry==0 || f.contains("?"))) return null;
        long id=choose||commit?p.target():s.entry;
        long version=choose||commit?p.revision():s.revision;
        var original=parts(uid).getOrDefault(id,List.of());
        if(original.isEmpty()) return choose||commit?ExpenseEntryEditPatterns.STALE:null;
        String command=choose||commit?p.text():f;
        int pos=command.lastIndexOf(" thanh ");
        String key=command.substring(4,pos);
        var matches=original.stream().filter(part->ChatLanguage.fold(part.label()).equals(key)).toList();
        if(matches.size()!=1) return ExpenseEntryEditMessages.CHON_DUNG_TEN_MOT_PHAN;
        var m=MONEY.matcher(command.substring(pos+7));
        if(!m.matches()) return ExpenseEntryEditMessages.SO_TIEN_CHUA_RO_GHI;
        long value=parseAmount(m.group(1),m.group(2));
        if(value<=0 || value>MoneyLimits.MAX_AMOUNT) return ExpenseEntryEditMessages.SO_TIEN_KHONG_HOP_LE;
        var current=candidates(uid,id);
        if(current.isEmpty() || current.getFirst().revision()!=version) return ExpenseEntryEditPatterns.STALE;
        long total=current.getFirst().amount();
        var target=matches.getFirst();
        long revised=total-target.amount()+value;
        if(!choose && !commit) {
            s.ask(ExpenseCodes.PART,id,version,value,command,now);
            return ExpenseEntryEditMessages.DOI_THANH_NHAN_GIU_TONG.formatted(target.label(), money(value), money(total), money(revised));
        }
        boolean keep=choose?f.equals(ExpenseWords.GIU_TONG):p.action().equals(ExpenseCodes.PART_KEEP);
        long next=keep?total:revised;
        var updated=new ArrayList<EntryPart>();
        for(var part:original) {
            if(part==target) updated.add(new EntryPart(part.label(),value,false));
            else if(!part.remainder()) updated.add(part);
        }
        long left=next-updated.stream().mapToLong(EntryPart::amount).sum();
        if(left<0 || next>MoneyLimits.MAX_AMOUNT) return ExpenseEntryEditMessages.KHONG_DU_PHAN_CHUA_LOAI;
        if(left>0) updated.add(new EntryPart(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,left,true));
        if(!commit) {
            s.ask(keep?ExpenseCodes.PART_KEEP:ExpenseCodes.PART_TOTAL,id,version,value,command,now);
            return ExpenseEntryEditMessages.XAC_NHAN_SUA_THANH_TONG.formatted(target.label(), money(value), money(next), money(left));
        }
        if(repository.updateSpendingEntryAmountByUserIdAndIdAndRevision(next, uid, id, version)!=1) return ExpenseEntryEditPatterns.STALE;
        saveParts(uid,id,updated);
        s.entry(id,version+1);
        return ExpenseEntryEditMessages.DA_SUA_HOA_DON_TONG.formatted(id, money(next));
    }

    private String metadata(long uid,String raw,LocalDate today,FinanceContext state,PendingFinanceAction p,long now) {
        boolean commit=p!=null && p.action().equals(ExpenseCodes.META) && ExpenseEntryEditPatterns.DONG_XAC_NHAN_OK.matcher(ChatLanguage.fold(raw)).matches();
        String text=commit?p.text():raw.strip();
        String f=ChatLanguage.fold(text);
        var command=ExpenseEntryEditPatterns.CHUYEN_GAN_DOI_SUA.matcher(f);
        if(!command.matches()) return null;
        if(f.contains("?")) return ExpenseEntryEditMessages.MINH_CHUA_THAY_DOI_GI;
        long id=commit?p.target():state.entry;
        long version=commit?p.revision():state.revision;
        if(id==0) return ExpenseEntryEditMessages.CHUA_RO_GIAO_DICH_TRA;
        var rows=candidates(uid,id);
        if(rows.isEmpty() || rows.getFirst().revision()!=version) return ExpenseEntryEditPatterns.STALE;
        var item=rows.getFirst();
        if(linked(uid,id)) return ExpenseEntryEditMessages.KHOAN_DA_TACH_HOAC_HOAN;
        String value=command.group(1);
        String description;
        long expected;
        String tripName=null;
        if(ExpenseEntryEditPatterns.NGAY_HOM_QUA_NAY.matcher(value).matches()) {
            var date=day(value,today);
            if(date==null || date.isAfter(today)) return ExpenseEntryEditMessages.KHONG_GHI_GIAO_DICH_TUONG;
            expected=date.toEpochDay();
            description=ExpenseEntryEditMessages.NGAY.formatted(DAY.format(date));
        } else if(value.equals(ExpenseWords.CA_NHAN) || value.startsWith(ExpenseWords.CHUYEN_)) {
            if(value.equals(ExpenseWords.CA_NHAN)) {
                expected=0;
                description=ExpenseEntryEditMessages.SO_CA_NHAN;
            } else {
                tripName=text.substring(command.start(1)+7).strip();
                if(tripName.isBlank() || tripName.length()>ExpenseLimits.MAX_TRIP_NAME || tripName.startsWith("#")) return ExpenseEntryEditMessages.HAY_GHI_TEN_CHUYEN_CU;
                String key=ChatLanguage.fold(tripName);
                var trips=repository.findSpendingTripByUserId(uid)
                        .stream().filter(t->ChatLanguage.fold(t.getValue()).equals(key)).toList();
                if(trips.size()>1) return ExpenseEntryEditMessages.CO_NHIEU_CHUYEN_TRUNG_TEN;
                expected=trips.isEmpty()?-1:trips.getFirst().getKey();
                description=ExpenseEntryEditMessages.GIU_NGUYEN_CHUYEN_DANG_MO.formatted((expected<0?ExpenseEntryEditMessages.CHUYEN_MOI:ExpenseEntryEditMessages.CHUYEN_2)+tripName);
            }
        } else {
            var category=ExpenseCategory.GROUPS.stream()
                    .filter(c->ChatLanguage.fold(c).equals(value)).findFirst();
            if(item.income() || category.isEmpty()) return ExpenseEntryEditMessages.VI_DU_KHOAN_NAY_LA;
            description=ExpenseEntryEditMessages.DANH_MUC.formatted(category.get());
            expected=0;
        }
        String message="#"+id+" · "+item.label()+" · "+money(item.amount())+" → "+description;
        if(!commit) {
            state.ask(ExpenseCodes.META,id,version,expected,text,now);
            return ExpenseEntryEditMessages.NHAN_DONG_HOAC_HUY_TRONG.formatted(message);
        }
        if(p.amount()!=expected) return ExpenseEntryEditPatterns.STALE;
        if(description.startsWith(ExpenseEntryEditMessages.NGAY_2)) {
            repository.updateSpendingEntrySpentOnByUserIdAndId(LocalDate.ofEpochDay(expected), uid, id);
        } else if(description.startsWith(ExpenseEntryEditMessages.DANH_MUC_2)) {
            repository.updateSpendingEntryCategoryOverrideByUserIdAndId(description.substring(ExpenseEntryEditMessages.DANH_MUC_2.length()), uid, id);
        } else {
            if(expected<0) {
                repository.insertSpendingTrip(uid, crypto.encryptText(tripName));
                expected=repository.findSpendingTripByUserId2(uid);
            }
            repository.updateSpendingEntryTripIdByUserIdAndId(expected==0?null:expected, uid, id);
        }
        state.entry(id,version+1);
        return ExpenseEntryEditMessages.DA_SUA.formatted(message);
    }

    @Override
    public String handle(long uid,String text,LocalDate date,FinanceContext s,PendingFinanceAction p,long now) {
        String shortForm=ChatLanguage.fold(text);
        if(s.entry!=0 && !text.contains("?") && !text.contains("\n") &&
                ExpenseEntryEditPatterns.CON_LAI_LA_VE.matcher(shortForm).matches()) {
            boolean remaining=parts(uid).getOrDefault(s.entry,List.of()).stream().anyMatch(EntryPart::remainder);
            if(remaining) {
                if(shortForm.startsWith(ExpenseWords.CON_LAI_)) text=ExpenseEntryEditMessages.CON_LAI_LA.formatted(text.substring("con lai ".length()));
                else text=ExpenseEntryEditMessages.TRONG_DO.formatted(text);
            }
        }
        String f=ExpenseEntryEditPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        String meta=metadata(uid,text,date,s,p,now);
        if(meta!=null) return meta;
        String change=changePart(uid,text,s,p,now);
        if(change!=null) return change;
        String combined=combined(uid,text,date,s,p,now);
        if(combined!=null) return combined;
        boolean confirmed=p!=null && p.action().startsWith("ENTRY_") && ExpenseEntryEditPatterns.DONG_XAC_NHAN_OK_2.matcher(f).matches();
        if(confirmed) {
            text=p.text();
            f=ChatLanguage.fold(text);
        }
        boolean split=f.startsWith(ExpenseWords.TRONG_DO_) || f.startsWith(ExpenseWords.BAO_GOM_) || f.startsWith(ExpenseWords.CON_LAI_LA_);
        boolean refund=ExpenseEntryEditPatterns.TOI_SHOP_DUOC_VUA.matcher(f).matches() && MoneyIntent.money(f);
        if ((ExpenseCategory.repair(f) || ExpenseEntryEditPatterns.SUA.matcher(text).matches()) && !f.contains(ExpenseWords.THANH_)) return null;
        boolean edit=ExpenseEntryEditPatterns.NHAM_SUA_DOI_CONG.matcher(f).matches()
                || ExpenseEntryEditPatterns.CO_THOI.matcher(f).matches();
        if(!split && !refund && !edit || f.contains("#") || ExpenseEntryEditPatterns.SUA_DOI_KHOAN_THU.matcher(f).matches()) return null;
        if(f.contains("?") || ExpenseEntryEditPatterns.KHONG_CHUA_NEU_MAI.matcher(f).matches())
            return ExpenseEntryEditMessages.CHUA_THAY_DOI_GIAO_DICH;
        long id=confirmed?p.target():s.entry;
        long version=confirmed?p.revision():s.revision;
        long value=0;
        if(!split) {
            var m=MONEY.matcher(f);
            if(!m.find()) return null;
            value=parseAmount(m.group(1),m.group(2));
            String head=f.substring(0,m.start()).strip();
            String tail=f.substring(m.end()).strip();
            if(m.find() || value<=0 || value>MoneyLimits.MAX_AMOUNT) return ExpenseEntryEditMessages.CHI_GUI_MOT_SO_TIEN;
            String name=refund?ExpenseEntryEditPatterns.TIEN.matcher((ExpenseEntryEditPatterns.TOI_SHOP_DUOC_VUA_2.matcher(head).replaceFirst("")+" "+tail).strip()).replaceFirst(""):
                    ExpenseEntryEditPatterns.EDIT.matcher(head+" ").replaceFirst("$1").strip();
            if(!refund && !ExpenseEntryEditPatterns.THOI_CO_VAO_HOA.matcher(tail).matches()) return ExpenseEntryEditMessages.BAN_MUON_SUA_KHOAN_NAO;
            if(ExpenseEntryEditPatterns.LAI_THANH_KHOAN_NAY.matcher(name).matches()) name="";
            if(!confirmed && ExpenseEntryEditPatterns.KHOAN_THU_NHAT_HAI.matcher(name).matches()) {
                String n=name.substring(10);
                int index=switch(n){case ExpenseWords.NHAT ->1;case ExpenseWords.HAI ->2;case ExpenseWords.BA ->3;default->Integer.parseInt(n);};
                if(index>s.shown.size()) return ExpenseEntryEditPatterns.STALE;
                var ref=s.shown.get(index-1);
                id=ref.id();
                version=ref.revision();
            } else if(!confirmed && !name.isEmpty()) {
                String key=" "+name+" ";
                var matches=candidates(uid,0).stream().filter(i->(!refund || !i.income()) &&
                        (" "+ChatLanguage.fold(i.label())+" ").contains(key)).toList();
                if(matches.size()!=1) return ExpenseEntryEditMessages.CHUA_XAC_DINH_DUOC_MOT;
                EditableEntry found=matches.getFirst();
                if(id!=found.id()) version=found.revision();
                id=found.id();
            }
        }
        if(id==0) return ExpenseEntryEditMessages.MINH_CHUA_BIET_BAN_MUON;
        var rows=candidates(uid,id);
        if(rows.isEmpty() || rows.getFirst().revision()!=version) return ExpenseEntryEditPatterns.STALE;
        EditableEntry item=rows.getFirst();
        if((split || refund) && item.income()) return ExpenseEntryEditMessages.CHON_KHOAN_CHI_CAN_TACH;
        String message;
        List<EntryPart> allocation=new ArrayList<>();
        if(split) {
            var old=parts(uid).getOrDefault(id,List.of());
            if(f.startsWith(ExpenseWords.CON_LAI_LA_)) {
                String name=text.substring(11).strip();
                if(name.isBlank() || name.length()>ExpenseLimits.MAX_TRIP_NAME || MoneyIntent.money(f)) return ExpenseEntryEditMessages.CHI_GUI_TEN_CHO_PHAN;
                if(old.stream().noneMatch(EntryPart::remainder)) return ExpenseEntryEditMessages.KHOAN_NAY_KHONG_CO_PHAN;
                for(EntryPart part:old) allocation.add(part.remainder()?new EntryPart(name,part.amount(),false):part);
            } else {
                if(old.isEmpty() && linked(uid,id)) return ExpenseEntryEditMessages.KHOAN_DA_HOAN_TIEN_KHONG;
                for(EntryPart part:old) if(!part.remainder()) allocation.add(part);
                long remaining=item.amount()-allocation.stream().mapToLong(EntryPart::amount).sum();
                for(String piece:ExpenseEntryEditPatterns.VA.split(text.substring(f.startsWith(ExpenseWords.BAO_GOM_)?8:9))) {
                    Entry entry=parse(piece.strip(),date);
                    if(entry==null || entry.label().isBlank() || allocation.size()>=ExpenseLimits.MAX_BATCH)
                        return ExpenseEntryEditMessages.VI_DU_TRONG_DO_KHACH;
                    remaining-=entry.amount();
                    allocation.add(new EntryPart(entry.label(),entry.amount(),false));
                }
                if(remaining<0) return ExpenseEntryEditMessages.VUOT_TONG_GOC_CHUA_TACH.formatted(money(-remaining));
                if(remaining>0) allocation.add(new EntryPart(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,remaining,true));
            }
            var out=new StringBuilder(ExpenseEntryEditMessages.TACH.formatted(id, money(item.amount())));
            for(var part:allocation) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            message=out.toString();
            if(message.length()>ExpenseLimits.MAX_REPLY) return ExpenseEntryEditMessages.DANH_SACH_QUA_DAI_HAY;
        } else if(refund) {
            if(parts(uid).containsKey(id)) return ExpenseEntryEditMessages.KHOAN_NAY_DA_TACH_CHUA;
            long returned=repository.sumSpendingEntryByUserIdAndRefundOf(uid, id);
            if(value>item.amount()-returned) return ExpenseEntryEditMessages.TIEN_HOAN_VUOT_GIA_TRI.formatted(money(item.amount()-returned));
            message=ExpenseEntryEditMessages.HOAN_CHO_CHI_RONG_CON.formatted(money(value), id, item.label(), money(item.amount()-returned-value));
        } else {
            if(linked(uid,id)) return ExpenseEntryEditMessages.KHONG_THE_SUA_TRUC_TIEP;
            if(f.startsWith(ExpenseWords.CONG_)) value+=item.amount();
            if(value>MoneyLimits.MAX_AMOUNT) return ExpenseEntryEditMessages.SO_TIEN_QUA_LON;
            message=ExpenseEntryEditMessages.DOI_TU_THANH.formatted(id, item.label(), money(item.amount()), money(value));
        }
        if(!confirmed) {
            s.ask(ExpenseCodes.ENTRY_CHANGE,id,version,value,text,now);
            return ExpenseEntryEditMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(message);
        }
        if(value!=p.amount()) return ExpenseEntryEditPatterns.STALE;
        if(repository.updateSpendingEntryRevisionAmountByUserIdAndIdAndRevision(split||refund?item.amount():value, uid, id, version)!=1) return ExpenseEntryEditPatterns.STALE;
        if(split) {
            saveParts(uid,id,allocation);
        } else if(refund) {
            repository.insertSpendingEntry2(date, value, uid, id);
        }
        s.entry(id,version+1);
        return ExpenseEntryEditMessages.DA_GHI.formatted(message);
    }
}
