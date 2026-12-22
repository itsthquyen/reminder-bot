package vn.botnhacviec.expense.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.constants.ExpenseEntryEditMessages;
import vn.botnhacviec.expense.constants.ExpenseEntryEditPatterns;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.FinanceContextService.Pending;
import vn.botnhacviec.expense.service.FinanceContextService.State;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.LocalDate;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class ExpenseEntryEditServiceImpl implements ExpenseEntryEditService {
    private final JdbcTemplate db;
    private final CryptoService crypto;

    public ExpenseEntryEditServiceImpl(JdbcTemplate db,CryptoService crypto) {
        this.db=db;
        this.crypto=crypto;
    }

    @Override
    public Map<Long,List<Part>> parts(long uid) {
        Map<Long,List<Part>> result=new HashMap<>();
        db.query("select entry_id,label_enc,amount,remainder from spending_part where user_id=? order by id",rs->{
            result.computeIfAbsent(rs.getLong(1),k->new ArrayList<>()).add(
                    new Part(crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getBoolean(4)));
        },uid);
        return result;
    }

    @Override
    public boolean linked(long uid,long id) {
        return db.queryForObject("select count(*) from spending_entry where user_id=? and (refund_of=? or (id=? and (recurring_id is not null or transfer_id is not null or bill_id is not null or refund_of is not null or exists(select 1 from spending_part where entry_id=?))))",
                Long.class,uid,id,id,id)>0;
    }

    private List<Item> candidates(long uid,long id) {
        return db.query("select id,label_enc,amount,revision,is_income,trip_id from spending_entry where user_id=? and refund_of is null and transfer_id is null and bill_id is null and recurring_id is null "
                        +(id==0?"":"and id=? ")+"order by id desc limit 100",
                (rs,i)->new Item(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getLong(4),
                        rs.getBoolean(5),rs.getObject(6,Long.class)),id==0?new Object[]{uid}:new Object[]{uid,id});
    }

    private String combined(long uid,String text,LocalDate date,State s,Pending pending,long now) {
        String f=ChatLanguage.fold(text);
        boolean confirm=pending!=null && pending.action().equals("COMBINED") && ExpenseEntryEditPatterns.DONG_XAC_NHAN.matcher(f).matches();
        if(confirm) {
            text=pending.text();
            f=ChatLanguage.fold(text);
        }
        var pattern=ExpenseEntryEditPatterns.TONG_CONG_CHI_BAO.matcher(f);
        if(!pattern.matches()) return null;
        var total=MONEY.matcher(pattern.group(1));
        if(f.contains("?") || !total.matches()) return ExpenseEntryEditMessages.CHUA_GHI_VI_DU_TONG;
        long amount=parseAmount(total.group(1),total.group(2));
        if(amount<=0 || amount>999999999999L) return ExpenseEntryEditMessages.TONG_KHONG_HOP_LE;
        var items=new ArrayList<Part>();
        long remainder=amount;
        for(String piece:ExpenseEntryEditPatterns.VA.split(text.substring(pattern.start(2)))) {
            Entry entry=parse(piece.strip(),date);
            if(entry==null || entry.label().isBlank() || items.size()>=20 || !entry.day().equals(date))
                return ExpenseEntryEditMessages.CHUA_GHI_GUI_TUNG_PHAN;
            remainder-=entry.amount();
            items.add(new Part(entry.label(),entry.amount(),false));
        }
        if(remainder<0) return ExpenseEntryEditMessages.VUOT_TONG_GOC_CHUA_GHI.formatted(money(-remainder));
        if(remainder>0) items.add(new Part(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,remainder,true));
        var trips=db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
        Long trip=trips.isEmpty()?null:trips.getFirst();
        long scope=trip==null?0:trip;
        if(!confirm) {
            var out=new StringBuilder(ExpenseEntryEditMessages.MOT_HOA_DON.formatted(money(amount), (trip==null?ExpenseEntryEditMessages.CA_NHAN:ExpenseEntryEditMessages.CHUYEN.formatted(trip))));
            for(var part:items) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            if(out.length()>3200) return ExpenseEntryEditMessages.DANH_SACH_QUA_DAI_CHUA;
            s.ask("COMBINED",scope,date.toEpochDay(),amount,text,now);
            return ExpenseEntryEditMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(out);
        }
        if(scope!=pending.target() || date.toEpochDay()!=pending.revision()) return ExpenseEntryEditMessages.NGAY_HOAC_CHUYEN_DA_DOI;
        db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,wallet_id) values(?,?,?,?,?,false,?)",
                uid,trip,date,amount,crypto.encryptText(ExpenseEntryEditMessages.HOA_DON_NHIEU_PHAN),s.wallet);
        long id=db.queryForObject("select max(id) from spending_entry where user_id=?",Long.class,uid);
        saveParts(uid,id,items);
        s.entry(id,0);
        return ExpenseEntryEditMessages.DA_GHI_MOT_HOA_DON.formatted(id, money(amount));
    }

    private void saveParts(long uid,long id,List<Part> items) {
        db.update("delete from spending_part where user_id=? and entry_id=?",uid,id);
        for(Part part:items) db.update("insert into spending_part(user_id,entry_id,label_enc,amount,remainder) values(?,?,?,?,?)",
                uid,id,crypto.encryptText(part.label()),part.amount(),part.remainder());
    }

    private String changePart(long uid,String text,State s,Pending p,long now) {
        String f=ChatLanguage.fold(text);
        boolean choose=p!=null && p.action().equals("PART") && ExpenseEntryEditPatterns.GIU_TONG_DOI.matcher(f).matches();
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
        if(value<=0 || value>999999999999L) return ExpenseEntryEditMessages.SO_TIEN_KHONG_HOP_LE;
        var current=candidates(uid,id);
        if(current.isEmpty() || current.getFirst().revision()!=version) return ExpenseEntryEditPatterns.STALE;
        long total=current.getFirst().amount();
        var target=matches.getFirst();
        long revised=total-target.amount()+value;
        if(!choose && !commit) {
            s.ask("PART",id,version,value,command,now);
            return ExpenseEntryEditMessages.DOI_THANH_NHAN_GIU_TONG.formatted(target.label(), money(value), money(total), money(revised));
        }
        boolean keep=choose?f.equals("giu tong"):p.action().equals("PART_KEEP");
        long next=keep?total:revised;
        var updated=new ArrayList<Part>();
        for(var part:original) {
            if(part==target) updated.add(new Part(part.label(),value,false));
            else if(!part.remainder()) updated.add(part);
        }
        long left=next-updated.stream().mapToLong(Part::amount).sum();
        if(left<0 || next>999999999999L) return ExpenseEntryEditMessages.KHONG_DU_PHAN_CHUA_LOAI;
        if(left>0) updated.add(new Part(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,left,true));
        if(!commit) {
            s.ask(keep?"PART_KEEP":"PART_TOTAL",id,version,value,command,now);
            return ExpenseEntryEditMessages.XAC_NHAN_SUA_THANH_TONG.formatted(target.label(), money(value), money(next), money(left));
        }
        if(db.update("update spending_entry set amount=?,revision=revision+1 where user_id=? and id=? and revision=?",
                next,uid,id,version)!=1) return ExpenseEntryEditPatterns.STALE;
        saveParts(uid,id,updated);
        s.entry(id,version+1);
        return ExpenseEntryEditMessages.DA_SUA_HOA_DON_TONG.formatted(id, money(next));
    }

    private String metadata(long uid,String raw,LocalDate today,State state,Pending p,long now) {
        boolean commit=p!=null && p.action().equals("META") && ExpenseEntryEditPatterns.DONG_XAC_NHAN_OK.matcher(ChatLanguage.fold(raw)).matches();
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
        } else if(value.equals("ca nhan") || value.startsWith("chuyen ")) {
            if(value.equals("ca nhan")) {
                expected=0;
                description=ExpenseEntryEditMessages.SO_CA_NHAN;
            } else {
                tripName=text.substring(command.start(1)+7).strip();
                if(tripName.isBlank() || tripName.length()>100 || tripName.startsWith("#")) return ExpenseEntryEditMessages.HAY_GHI_TEN_CHUYEN_CU;
                String key=ChatLanguage.fold(tripName);
                var trips=db.query("select id,title_enc from spending_trip where user_id=?",(rs,i)->
                        new AbstractMap.SimpleEntry<>(rs.getLong(1),crypto.decryptText(rs.getString(2))),uid)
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
            state.ask("META",id,version,expected,text,now);
            return ExpenseEntryEditMessages.NHAN_DONG_HOAC_HUY_TRONG.formatted(message);
        }
        if(p.amount()!=expected) return ExpenseEntryEditPatterns.STALE;
        if(description.startsWith(ExpenseEntryEditMessages.NGAY_2)) {
            db.update("update spending_entry set spent_on=?,revision=revision+1 where user_id=? and id=?",LocalDate.ofEpochDay(expected),uid,id);
        } else if(description.startsWith(ExpenseEntryEditMessages.DANH_MUC_2)) {
            db.update("update spending_entry set category_override=?,revision=revision+1 where user_id=? and id=?",description.substring(ExpenseEntryEditMessages.DANH_MUC_2.length()),uid,id);
        } else {
            if(expected<0) {
                db.update("insert into spending_trip(user_id,title_enc,active) values(?,?,false)",uid,crypto.encryptText(tripName));
                expected=db.queryForObject("select max(id) from spending_trip where user_id=?",Long.class,uid);
            }
            db.update("update spending_entry set trip_id=?,revision=revision+1 where user_id=? and id=?",expected==0?null:expected,uid,id);
        }
        state.entry(id,version+1);
        return ExpenseEntryEditMessages.DA_SUA.formatted(message);
    }

    @Override
    public String handle(long uid,String text,LocalDate date,State s,Pending p,long now) {
        String shortForm=ChatLanguage.fold(text);
        if(s.entry!=0 && !text.contains("?") && !text.contains("\n") &&
                ExpenseEntryEditPatterns.CON_LAI_LA_VE.matcher(shortForm).matches()) {
            boolean remaining=parts(uid).getOrDefault(s.entry,List.of()).stream().anyMatch(Part::remainder);
            if(remaining) {
                if(shortForm.startsWith("con lai ")) text=ExpenseEntryEditMessages.CON_LAI_LA.formatted(text.substring("con lai ".length()));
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
        boolean split=f.startsWith("trong do ") || f.startsWith("bao gom ") || f.startsWith("con lai la ");
        boolean refund=ExpenseEntryEditPatterns.TOI_SHOP_DUOC_VUA.matcher(f).matches() && MoneyIntent.money(f);
        if ((ExpenseCategory.repair(f) || ExpenseEntryEditPatterns.SUA.matcher(text).matches()) && !f.contains("thanh ")) return null;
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
            if(m.find() || value<=0 || value>999999999999L) return ExpenseEntryEditMessages.CHI_GUI_MOT_SO_TIEN;
            String name=refund?ExpenseEntryEditPatterns.TIEN.matcher((ExpenseEntryEditPatterns.TOI_SHOP_DUOC_VUA_2.matcher(head).replaceFirst("")+" "+tail).strip()).replaceFirst(""):
                    ExpenseEntryEditPatterns.EDIT.matcher(head+" ").replaceFirst("$1").strip();
            if(!refund && !ExpenseEntryEditPatterns.THOI_CO_VAO_HOA.matcher(tail).matches()) return ExpenseEntryEditMessages.BAN_MUON_SUA_KHOAN_NAO;
            if(ExpenseEntryEditPatterns.LAI_THANH_KHOAN_NAY.matcher(name).matches()) name="";
            if(!confirmed && ExpenseEntryEditPatterns.KHOAN_THU_NHAT_HAI.matcher(name).matches()) {
                String n=name.substring(10);
                int index=switch(n){case "nhat"->1;case "hai"->2;case "ba"->3;default->Integer.parseInt(n);};
                if(index>s.shown.size()) return ExpenseEntryEditPatterns.STALE;
                var ref=s.shown.get(index-1);
                id=ref.id();
                version=ref.revision();
            } else if(!confirmed && !name.isEmpty()) {
                String key=" "+name+" ";
                var matches=candidates(uid,0).stream().filter(i->(!refund || !i.income()) &&
                        (" "+ChatLanguage.fold(i.label())+" ").contains(key)).toList();
                if(matches.size()!=1) return ExpenseEntryEditMessages.CHUA_XAC_DINH_DUOC_MOT;
                Item found=matches.getFirst();
                if(id!=found.id()) version=found.revision();
                id=found.id();
            }
        }
        if(id==0) return ExpenseEntryEditMessages.MINH_CHUA_BIET_BAN_MUON;
        var rows=candidates(uid,id);
        if(rows.isEmpty() || rows.getFirst().revision()!=version) return ExpenseEntryEditPatterns.STALE;
        Item item=rows.getFirst();
        if((split || refund) && item.income()) return ExpenseEntryEditMessages.CHON_KHOAN_CHI_CAN_TACH;
        String message;
        List<Part> allocation=new ArrayList<>();
        if(split) {
            var old=parts(uid).getOrDefault(id,List.of());
            if(f.startsWith("con lai la ")) {
                String name=text.substring(11).strip();
                if(name.isBlank() || name.length()>100 || MoneyIntent.money(f)) return ExpenseEntryEditMessages.CHI_GUI_TEN_CHO_PHAN;
                if(old.stream().noneMatch(Part::remainder)) return ExpenseEntryEditMessages.KHOAN_NAY_KHONG_CO_PHAN;
                for(Part part:old) allocation.add(part.remainder()?new Part(name,part.amount(),false):part);
            } else {
                if(old.isEmpty() && linked(uid,id)) return ExpenseEntryEditMessages.KHOAN_DA_HOAN_TIEN_KHONG;
                for(Part part:old) if(!part.remainder()) allocation.add(part);
                long remaining=item.amount()-allocation.stream().mapToLong(Part::amount).sum();
                for(String piece:ExpenseEntryEditPatterns.VA.split(text.substring(f.startsWith("bao gom ")?8:9))) {
                    Entry entry=parse(piece.strip(),date);
                    if(entry==null || entry.label().isBlank() || allocation.size()>=20)
                        return ExpenseEntryEditMessages.VI_DU_TRONG_DO_KHACH;
                    remaining-=entry.amount();
                    allocation.add(new Part(entry.label(),entry.amount(),false));
                }
                if(remaining<0) return ExpenseEntryEditMessages.VUOT_TONG_GOC_CHUA_TACH.formatted(money(-remaining));
                if(remaining>0) allocation.add(new Part(ExpenseEntryEditMessages.CHUA_PHAN_LOAI,remaining,true));
            }
            var out=new StringBuilder(ExpenseEntryEditMessages.TACH.formatted(id, money(item.amount())));
            for(var part:allocation) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            message=out.toString();
            if(message.length()>3200) return ExpenseEntryEditMessages.DANH_SACH_QUA_DAI_HAY;
        } else if(refund) {
            if(parts(uid).containsKey(id)) return ExpenseEntryEditMessages.KHOAN_NAY_DA_TACH_CHUA;
            long returned=db.queryForObject("select coalesce(sum(amount),0) from spending_entry where user_id=? and refund_of=?",Long.class,uid,id);
            if(value>item.amount()-returned) return ExpenseEntryEditMessages.TIEN_HOAN_VUOT_GIA_TRI.formatted(money(item.amount()-returned));
            message=ExpenseEntryEditMessages.HOAN_CHO_CHI_RONG_CON.formatted(money(value), id, item.label(), money(item.amount()-returned-value));
        } else {
            if(linked(uid,id)) return ExpenseEntryEditMessages.KHONG_THE_SUA_TRUC_TIEP;
            if(f.startsWith("cong ")) value+=item.amount();
            if(value>999999999999L) return ExpenseEntryEditMessages.SO_TIEN_QUA_LON;
            message=ExpenseEntryEditMessages.DOI_TU_THANH.formatted(id, item.label(), money(item.amount()), money(value));
        }
        if(!confirmed) {
            s.ask("ENTRY_CHANGE",id,version,value,text,now);
            return ExpenseEntryEditMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(message);
        }
        if(value!=p.amount()) return ExpenseEntryEditPatterns.STALE;
        if(db.update("update spending_entry set revision=revision+1,amount=? where user_id=? and id=? and revision=?",
                split||refund?item.amount():value,uid,id,version)!=1) return ExpenseEntryEditPatterns.STALE;
        if(split) {
            saveParts(uid,id,allocation);
        } else if(refund) {
            db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,refund_of,category_override,wallet_id) "
                    +"select user_id,trip_id,?,?,label_enc,false,id,category_override,wallet_id from spending_entry where user_id=? and id=?",
                    date,value,uid,id);
        }
        s.entry(id,version+1);
        return ExpenseEntryEditMessages.DA_GHI.formatted(message);
    }
}
