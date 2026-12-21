package vn.botnhacviec.spending;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import vn.botnhacviec.assistant.CryptoService;
import vn.botnhacviec.parser.ChatLanguage;
import vn.botnhacviec.spending.FinanceMemory.Pending;
import vn.botnhacviec.spending.FinanceMemory.State;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;
import static vn.botnhacviec.spending.SpendingText.*;

@Component
class EntryActions {
    record Part(String label,long amount,boolean remainder,String category) {
        public String getSubcategory() { return ExpenseCategory.classify(label,category).detail(); }
        Part(String label,long amount,boolean remainder) { this(label,amount,remainder,MoneyIntent.category(label,false)); }
    }
    record Item(long id,String label,long amount,long revision,boolean income,Long trip) {}
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private static final String STALE="Giao dịch đã đổi hoặc hết hạn. Hãy xem lại trước khi sửa.";
    private static final Pattern EDIT=Pattern.compile("^(?:(?:a )?nham,? |a |sua |doi |cong |)(.*?)(?:thanh |co |thuc nhan |la )?$");

    EntryActions(JdbcTemplate db,CryptoService crypto) {
        this.db=db;
        this.crypto=crypto;
    }

    Map<Long,List<Part>> parts(long uid) {
        Map<Long,List<Part>> result=new HashMap<>();
        db.query("select entry_id,label_enc,amount,remainder from spending_part where user_id=? order by id",rs->{
            result.computeIfAbsent(rs.getLong(1),k->new ArrayList<>()).add(
                    new Part(crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getBoolean(4)));
        },uid);
        return result;
    }

    boolean linked(long uid,long id) {
        return db.queryForObject("select count(*) from spending_entry where user_id=? and (refund_of=? or (id=? and (recurring_id is not null or transfer_id is not null or bill_id is not null or refund_of is not null or exists(select 1 from spending_part where entry_id=?))))",
                Long.class,uid,id,id,id)>0;
    }

    private List<Item> candidates(long uid,long id) {
        return db.query("select id,label_enc,amount,revision,is_income,trip_id from spending_entry where user_id=? and refund_of is null and transfer_id is null and bill_id is null and recurring_id is null "
                        +(id==0?"":"and id=? ")+"order by id desc limit 100",
                (rs,i)->new Item(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getLong(3),rs.getLong(4),
                        rs.getBoolean(5),rs.getObject(6,Long.class)),id==0?new Object[]{uid}:new Object[]{uid,id});
    }

    String combined(long uid,String text,LocalDate date,State s,Pending pending,long now) {
        String f=ChatLanguage.fold(text);
        boolean confirm=pending!=null && pending.action().equals("COMBINED") && f.matches("dong y|xac nhan");
        if(confirm) {
            text=pending.text();
            f=ChatLanguage.fold(text);
        }
        var pattern=Pattern.compile("^(?:tong|tong cong|chi) (.+?) (?:bao gom|gom|trong do) (.+)$").matcher(f);
        if(!pattern.matches()) return null;
        var total=MONEY.matcher(pattern.group(1));
        if(f.contains("?") || !total.matches()) return "Chưa ghi. Ví dụ “tổng 200k gồm bánh 80k và sữa 120k”.";
        long amount=parseAmount(total.group(1),total.group(2));
        if(amount<=0 || amount>999999999999L) return "Tổng không hợp lệ.";
        var items=new ArrayList<Part>();
        long remainder=amount;
        for(String piece:text.substring(pattern.start(2)).split("(?iuU),\\s+|;\\s*|\\s+(?:và|va)\\s+")) {
            Entry entry=parse(piece.strip(),date);
            if(entry==null || entry.label().isBlank() || items.size()>=20 || !entry.day().equals(date))
                return "Chưa ghi. Gửi từng phần kèm tên và số tiền.";
            remainder-=entry.amount();
            items.add(new Part(entry.label(),entry.amount(),false));
        }
        if(remainder<0) return "Vượt tổng gốc "+money(-remainder)+". Chưa ghi.";
        if(remainder>0) items.add(new Part("Chưa phân loại",remainder,true));
        var trips=db.queryForList("select id from spending_trip where user_id=? and active=true",Long.class,uid);
        Long trip=trips.isEmpty()?null:trips.getFirst();
        long scope=trip==null?0:trip;
        if(!confirm) {
            var out=new StringBuilder("Một hóa đơn · "+money(amount)+(trip==null?" · Cá nhân":" · Chuyến #"+trip));
            for(var part:items) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            if(out.length()>3200) return "Danh sách quá dài. Chưa ghi.";
            s.ask("COMBINED",scope,date.toEpochDay(),amount,text,now);
            return out+"\nChưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
        }
        if(scope!=pending.target() || date.toEpochDay()!=pending.revision()) return "Ngày hoặc chuyến đã đổi. Chưa ghi.";
        db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,wallet_id) values(?,?,?,?,?,false,?)",
                uid,trip,date,amount,crypto.encryptText("Hóa đơn nhiều phần"),s.wallet);
        long id=db.queryForObject("select max(id) from spending_entry where user_id=?",Long.class,uid);
        saveParts(uid,id,items);
        s.entry(id,0);
        return "Đã ghi một hóa đơn #"+id+" · "+money(amount);
    }

    private void saveParts(long uid,long id,List<Part> items) {
        db.update("delete from spending_part where user_id=? and entry_id=?",uid,id);
        for(Part part:items) db.update("insert into spending_part(user_id,entry_id,label_enc,amount,remainder) values(?,?,?,?,?)",
                uid,id,crypto.encryptText(part.label()),part.amount(),part.remainder());
    }

    private String changePart(long uid,String text,State s,Pending p,long now) {
        String f=ChatLanguage.fold(text);
        boolean choose=p!=null && p.action().equals("PART") && f.matches("giu tong|doi tong");
        boolean commit=p!=null && p.action().startsWith("PART_") && f.matches("dong y|xac nhan");
        if(!choose && !commit && (!f.matches("sua .+ thanh .+") || s.entry==0 || f.contains("?"))) return null;
        long id=choose||commit?p.target():s.entry;
        long version=choose||commit?p.revision():s.revision;
        var original=parts(uid).getOrDefault(id,List.of());
        if(original.isEmpty()) return choose||commit?STALE:null;
        String command=choose||commit?p.text():f;
        int pos=command.lastIndexOf(" thanh ");
        String key=command.substring(4,pos);
        var matches=original.stream().filter(part->ChatLanguage.fold(part.label()).equals(key)).toList();
        if(matches.size()!=1) return "Chọn đúng tên một phần trong hóa đơn. Chưa ghi.";
        var m=MONEY.matcher(command.substring(pos+7));
        if(!m.matches()) return "Số tiền chưa rõ. Chưa ghi.";
        long value=parseAmount(m.group(1),m.group(2));
        if(value<=0 || value>999999999999L) return "Số tiền không hợp lệ.";
        var current=candidates(uid,id);
        if(current.isEmpty() || current.getFirst().revision()!=version) return STALE;
        long total=current.getFirst().amount();
        var target=matches.getFirst();
        long revised=total-target.amount()+value;
        if(!choose && !commit) {
            s.ask("PART",id,version,value,command,now);
            return "Đổi "+target.label()+" thành "+money(value)+"? Nhắn “giữ tổng” "+money(total)+" hoặc “đổi tổng” thành "+money(revised)+".";
        }
        boolean keep=choose?f.equals("giu tong"):p.action().equals("PART_KEEP");
        long next=keep?total:revised;
        var updated=new ArrayList<Part>();
        for(var part:original) {
            if(part==target) updated.add(new Part(part.label(),value,false));
            else if(!part.remainder()) updated.add(part);
        }
        long left=next-updated.stream().mapToLong(Part::amount).sum();
        if(left<0 || next>999999999999L) return "Không đủ phần chưa phân loại để giữ tổng hoặc vượt giới hạn. Chưa ghi.";
        if(left>0) updated.add(new Part("Chưa phân loại",left,true));
        if(!commit) {
            s.ask(keep?"PART_KEEP":"PART_TOTAL",id,version,value,command,now);
            return "Xác nhận sửa "+target.label()+" thành "+money(value)+", tổng "+money(next)+", chưa phân loại "+money(left)+"? Nhắn “đồng ý” hoặc “hủy”.";
        }
        if(db.update("update spending_entry set amount=?,revision=revision+1 where user_id=? and id=? and revision=?",
                next,uid,id,version)!=1) return STALE;
        saveParts(uid,id,updated);
        s.entry(id,version+1);
        return "Đã sửa hóa đơn #"+id+" · Tổng "+money(next);
    }

    private String metadata(long uid,String raw,LocalDate today,State state,Pending p,long now) {
        boolean commit=p!=null && p.action().equals("META") && ChatLanguage.fold(raw).matches("dong y|xac nhan|ok");
        String text=commit?p.text():raw.strip();
        String f=ChatLanguage.fold(text);
        var command=Pattern.compile("^(?:(?:chuyen|gan|doi|sua) )?(?:khoan|hoa don|giao dich) (?:nay|do|vua roi) (?:la |sang |vao |ve |thuoc |thanh |cho )?(.+)$").matcher(f);
        if(!command.matches()) return null;
        if(f.contains("?")) return "Mình chưa thay đổi gì. Hãy ghi rõ ngày, chuyến hoặc danh mục.";
        long id=commit?p.target():state.entry;
        long version=commit?p.revision():state.revision;
        if(id==0) return "Chưa rõ giao dịch. Trả lời tin gốc hoặc mở lại khoản bạn muốn sửa.";
        var rows=candidates(uid,id);
        if(rows.isEmpty() || rows.getFirst().revision()!=version) return STALE;
        var item=rows.getFirst();
        if(linked(uid,id)) return "Khoản đã tách hoặc hoàn phải giữ liên kết với giao dịch gốc. Chưa sửa.";
        String value=command.group(1);
        String description;
        long expected;
        String tripName=null;
        if(value.matches("(?:ngay )?\\d{1,2}/\\d{1,2}(?:/\\d{4})?|hom (?:qua|nay|kia)")) {
            var date=day(value,today);
            if(date==null || date.isAfter(today)) return "Không ghi giao dịch tương lai.";
            expected=date.toEpochDay();
            description="ngày "+DAY.format(date);
        } else if(value.equals("ca nhan") || value.startsWith("chuyen ")) {
            if(value.equals("ca nhan")) {
                expected=0;
                description="sổ cá nhân";
            } else {
                tripName=text.substring(command.start(1)+7).strip();
                if(tripName.isBlank() || tripName.length()>100 || tripName.startsWith("#")) return "Hãy ghi tên chuyến cụ thể.";
                String key=ChatLanguage.fold(tripName);
                var trips=db.query("select id,title_enc from spending_trip where user_id=?",(rs,i)->
                        new AbstractMap.SimpleEntry<>(rs.getLong(1),crypto.decryptText(rs.getString(2))),uid)
                        .stream().filter(t->ChatLanguage.fold(t.getValue()).equals(key)).toList();
                if(trips.size()>1) return "Có nhiều chuyến trùng tên. Mở web để chọn theo mã.";
                expected=trips.isEmpty()?-1:trips.getFirst().getKey();
                description=(expected<0?"chuyến mới ":"chuyến ")+tripName+" (giữ nguyên chuyến đang mở)";
            }
        } else {
            var category=ExpenseCategory.GROUPS.stream()
                    .filter(c->ChatLanguage.fold(c).equals(value)).findFirst();
            if(item.income() || category.isEmpty()) return "Ví dụ “khoản này là hôm qua”, “khoản này là ăn uống” hoặc “gắn khoản này vào chuyến Đà Nẵng”.";
            description="danh mục "+category.get();
            expected=0;
        }
        String message="#"+id+" · "+item.label()+" · "+money(item.amount())+" → "+description;
        if(!commit) {
            state.ask("META",id,version,expected,text,now);
            return message+"\nNhắn “đồng ý” hoặc “hủy” trong 5 phút. Chưa ghi.";
        }
        if(p.amount()!=expected) return STALE;
        if(description.startsWith("ngày ")) {
            db.update("update spending_entry set spent_on=?,revision=revision+1 where user_id=? and id=?",LocalDate.ofEpochDay(expected),uid,id);
        } else if(description.startsWith("danh mục ")) {
            db.update("update spending_entry set category_override=?,revision=revision+1 where user_id=? and id=?",description.substring("danh mục ".length()),uid,id);
        } else {
            if(expected<0) {
                db.update("insert into spending_trip(user_id,title_enc,active) values(?,?,false)",uid,crypto.encryptText(tripName));
                expected=db.queryForObject("select max(id) from spending_trip where user_id=?",Long.class,uid);
            }
            db.update("update spending_entry set trip_id=?,revision=revision+1 where user_id=? and id=?",expected==0?null:expected,uid,id);
        }
        state.entry(id,version+1);
        return "Đã sửa "+message;
    }

    String handle(long uid,String text,LocalDate date,State s,Pending p,long now) {
        String shortForm=ChatLanguage.fold(text);
        if(s.entry!=0 && !text.contains("?") && !text.contains("\n") &&
                shortForm.matches("(?:con lai (?!la ).+|(?:ve xe|ve tau|khach san|may bay|an uong|taxi|an sang|an trua|an toi) \\d.*)")) {
            boolean remaining=parts(uid).getOrDefault(s.entry,List.of()).stream().anyMatch(Part::remainder);
            if(remaining) {
                if(shortForm.startsWith("con lai ")) text="còn lại là "+text.substring("con lai ".length());
                else text="trong đó "+text;
            }
        }
        String f=ChatLanguage.fold(text).replaceFirst("[.!]+$","").strip();
        String meta=metadata(uid,text,date,s,p,now);
        if(meta!=null) return meta;
        String change=changePart(uid,text,s,p,now);
        if(change!=null) return change;
        String combined=combined(uid,text,date,s,p,now);
        if(combined!=null) return combined;
        boolean confirmed=p!=null && p.action().startsWith("ENTRY_") && f.matches("dong y|xac nhan|ok|co");
        if(confirmed) {
            text=p.text();
            f=ChatLanguage.fold(text);
        }
        boolean split=f.startsWith("trong do ") || f.startsWith("bao gom ") || f.startsWith("con lai la ");
        boolean refund=f.matches("^(?:toi |shop |duoc |vua |da )*(?:hoan|hoan tien) .*") && MoneyIntent.money(f);
        if ((ExpenseCategory.repair(f) || text.matches("(?iuU)^sữa .*")) && !f.contains("thanh ")) return null;
        boolean edit=f.matches("^(?:a |nham,? |sua |doi |cong |luong thuc nhan ).*\\d.*")
                || f.matches(".+ co \\d.* thoi");
        if(!split && !refund && !edit || f.contains("#") || f.matches("^(sua|doi) (khoan (?!thu (?:nhat|hai|ba|[1-9]) )|lich |ghi chu ).*")) return null;
        if(f.contains("?") || f.matches(".*\\b(khong|chua|neu|mai|se|nhac|bao nhieu|du tinh)\\b.*"))
            return "Chưa thay đổi giao dịch.";
        long id=confirmed?p.target():s.entry;
        long version=confirmed?p.revision():s.revision;
        long value=0;
        if(!split) {
            var m=MONEY.matcher(f);
            if(!m.find()) return null;
            value=parseAmount(m.group(1),m.group(2));
            String head=f.substring(0,m.start()).strip();
            String tail=f.substring(m.end()).strip();
            if(m.find() || value<=0 || value>999999999999L) return "Chỉ gửi một số tiền hợp lệ. Chưa ghi.";
            String name=refund?(head.replaceFirst("^(?:toi |shop |duoc |vua |da )*hoan(?: tien)?","")+" "+tail).strip().replaceFirst("^tien ",""):
                    EDIT.matcher(head+" ").replaceFirst("$1").strip();
            if(!refund && !tail.matches("|thoi|co|vao hoa don do|vao khoan do")) return "Bạn muốn sửa khoản nào? Chưa ghi.";
            if(name.matches("lai|lai thanh|khoan nay|khoan do|cai do|hoa don do|thanh|la|co|sua|doi|cong|a|nham")) name="";
            if(!confirmed && name.matches("khoan thu (?:nhat|hai|ba|[1-9])")) {
                String n=name.substring(10);
                int index=switch(n){case "nhat"->1;case "hai"->2;case "ba"->3;default->Integer.parseInt(n);};
                if(index>s.shown.size()) return STALE;
                var ref=s.shown.get(index-1);
                id=ref.id();
                version=ref.revision();
            } else if(!confirmed && !name.isEmpty()) {
                String key=" "+name+" ";
                var matches=candidates(uid,0).stream().filter(i->(!refund || !i.income()) &&
                        (" "+ChatLanguage.fold(i.label())+" ").contains(key)).toList();
                if(matches.size()!=1) return "Chưa xác định được một giao dịch phù hợp. Xem chi tiết rồi chọn mã khoản.";
                Item found=matches.getFirst();
                if(id!=found.id()) version=found.revision();
                id=found.id();
            }
        }
        if(id==0) return "Mình chưa biết bạn muốn sửa mục nào. Hãy chọn một giao dịch trước, ví dụ “sửa khoản #12 45k”. Chưa ghi.";
        var rows=candidates(uid,id);
        if(rows.isEmpty() || rows.getFirst().revision()!=version) return STALE;
        Item item=rows.getFirst();
        if((split || refund) && item.income()) return "Chọn khoản chi cần tách hoặc hoàn.";
        String message;
        List<Part> allocation=new ArrayList<>();
        if(split) {
            var old=parts(uid).getOrDefault(id,List.of());
            if(f.startsWith("con lai la ")) {
                String name=text.substring(11).strip();
                if(name.isBlank() || name.length()>100 || MoneyIntent.money(f)) return "Chỉ gửi tên cho phần còn lại.";
                if(old.stream().noneMatch(Part::remainder)) return "Khoản này không có phần nào chưa phân loại.";
                for(Part part:old) allocation.add(part.remainder()?new Part(name,part.amount(),false):part);
            } else {
                if(old.isEmpty() && linked(uid,id)) return "Khoản đã hoàn tiền không thể tách.";
                for(Part part:old) if(!part.remainder()) allocation.add(part);
                long remaining=item.amount()-allocation.stream().mapToLong(Part::amount).sum();
                for(String piece:text.substring(f.startsWith("bao gom ")?8:9).split("(?iuU),\\s+|;\\s*|\\s+(?:và|va)\\s+")) {
                    Entry entry=parse(piece.strip(),date);
                    if(entry==null || entry.label().isBlank() || allocation.size()>=20)
                        return "Ví dụ “trong đó 800k khách sạn, 600k vé xe”. Chưa tách.";
                    remaining-=entry.amount();
                    allocation.add(new Part(entry.label(),entry.amount(),false));
                }
                if(remaining<0) return "Vượt tổng gốc "+money(-remaining)+". Chưa tách.";
                if(remaining>0) allocation.add(new Part("Chưa phân loại",remaining,true));
            }
            var out=new StringBuilder("Tách #"+id+" · "+money(item.amount()));
            for(var part:allocation) out.append("\n").append(part.label()).append(" · ").append(money(part.amount()));
            message=out.toString();
            if(message.length()>3200) return "Danh sách quá dài. Hãy rút ngắn tên các phần.";
        } else if(refund) {
            if(parts(uid).containsKey(id)) return "Khoản này đã tách. Chưa thể hoàn từng phần.";
            long returned=db.queryForObject("select coalesce(sum(amount),0) from spending_entry where user_id=? and refund_of=?",Long.class,uid,id);
            if(value>item.amount()-returned) return "Tiền hoàn vượt giá trị còn lại "+money(item.amount()-returned)+". Chưa ghi.";
            message="Hoàn "+money(value)+" cho #"+id+" "+item.label()+". Chi ròng còn "+money(item.amount()-returned-value);
        } else {
            if(linked(uid,id)) return "Không thể sửa trực tiếp khoản đã tách hoặc hoàn.";
            if(f.startsWith("cong ")) value+=item.amount();
            if(value>999999999999L) return "Số tiền quá lớn.";
            message="Đổi #"+id+" "+item.label()+" từ "+money(item.amount())+" thành "+money(value);
        }
        if(!confirmed) {
            s.ask("ENTRY_CHANGE",id,version,value,text,now);
            return message+"\nChưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
        }
        if(value!=p.amount()) return STALE;
        if(db.update("update spending_entry set revision=revision+1,amount=? where user_id=? and id=? and revision=?",
                split||refund?item.amount():value,uid,id,version)!=1) return STALE;
        if(split) {
            saveParts(uid,id,allocation);
        } else if(refund) {
            db.update("insert into spending_entry(user_id,trip_id,spent_on,amount,label_enc,is_income,refund_of,category_override,wallet_id) "
                    +"select user_id,trip_id,?,?,label_enc,false,id,category_override,wallet_id from spending_entry where user_id=? and id=?",
                    date,value,uid,id);
        }
        s.entry(id,version+1);
        return "Đã ghi · "+message;
    }
}
