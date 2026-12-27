package vn.botnhacviec.planner.service.impl;

import java.time.*;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Component;
import vn.botnhacviec.planner.domain.Board;
import vn.botnhacviec.planner.domain.Board.*;
import vn.botnhacviec.planner.repository.impl.*;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.reminder.domain.Reminder;
import vn.botnhacviec.reminder.repository.ReminderRepository;
import vn.botnhacviec.user.dto.UserContext;
import vn.botnhacviec.user.domain.Workspace;
import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.service.impl.Turn.*;
import static vn.botnhacviec.planner.constants.HomeText.*;

@Component
class Home {
    private final vn.botnhacviec.shopping.service.ShoppingListService shopping;
    Home(vn.botnhacviec.shopping.service.ShoppingListService shopping) { this.shopping=shopping; }

    String handle(Turn t) {
        return switch(t.id) {
            case 98,99 -> inventory(t);
            case 100 -> recipe(t);
            case 101 -> groceries(t);
            case 102 -> prices(t);
            case 103 -> {
                long current=Long.parseLong(t.arg(2));
                var old=t.board.meters.get(t.key(1));
                if(t.has(3)) {
                    check(old==null || t.key(3).equals("doi"),DA_CO_CHI_SO_DUNG_DOI_KHI);
                    old=t.key(3).equals("doi")?null:Long.valueOf(t.arg(3));
                }
                check(current>=0 && (old==null || old>=0 && current>=old),CHI_SO_GIAM_XAC_NHAN_DOI_CONG);
                t.board.meters.put(t.key(1),current);
                yield t.write(t.arg(1)+" "+current+(old==null?MOC_MOI:DA_DUNG+(current-old)));
            }
            case 104 -> boxes(t);
            case 105 -> bags(t);
            default -> throw new Rejected(SAI_THAO_TAC);
        };
    }

    private Stock quantity(String text) {
        var m=Commands.UNIT.matcher(fold(text));
        check(m.matches(),DUNG_KG_G_L_ML_CAI_HOP);
        var unit=m.group(2);
        long factor=Set.of("kg","l").contains(unit)?1000:1;
        long qty=new java.math.BigDecimal(m.group(1).replace(',','.')).multiply(java.math.BigDecimal.valueOf(factor)).longValueExact();
        check(qty>=0 && qty<=1000000000,LUONG_NGOAI_GIOI_HAN);
        return new Stock(qty,unit.equals("kg")?"g":unit.equals("l")?"ml":unit,0);
    }

    private long same(Stock a,Stock b) {
        check(a.unit().equals(b.unit()),CAN_CUNG_LOAI_DON_VI);
        return b.amount();
    }

    private String inventory(Turn t) {
        var stocks=t.board.stocks;
        if(!t.has(1)) return lines(stocks.entrySet().stream().map(e->e.getKey()+" "+e.getValue().amount()+e.getValue().unit()
                +NGUONG+e.getValue().minimum()).toList());
        String key=t.key(1);
        var old=stocks.get(key);
        Stock next;
        if(t.id==99) {
            need(old);
            next=new Stock(old.amount(),old.unit(),same(old,quantity(t.arg(2))));
        } else if(Set.of("dung","them").contains(t.key(2))) {
            need(old);
            long diff=same(old,quantity(t.arg(3)));
            long result=Math.addExact(old.amount(),t.key(2).equals("dung")?-diff:diff);
            check(result>=0,KHONG_DU_TRONG_KHO);
            next=new Stock(result,old.unit(),old.minimum());
        } else {
            var unit=quantity(t.arg(3));
            if(old!=null) same(old,unit);
            next=new Stock(Math.multiplyExact(t.num(2),unit.amount()),unit.unit(),old==null?0:old.minimum());
        }
        stocks.put(key,next);
        String added=next.amount()<next.minimum()?add(t,Map.of(key,"")):"";
        return t.write(t.arg(1)+" "+next.amount()+next.unit()+NGUONG+next.minimum()+added);
    }

    private String add(Turn t,Map<String,String> items) {
        Long scope=t.group?t.ws:null;
        var current=shopping.current(t.uid,scope);
        var names=new ArrayList<String>();
        items.forEach((k,v)->{
            if(current.isEmpty() || current.get().openItems().stream().noneMatch(i->fold(i.title()).equals(k)
                    || fold(i.title()).startsWith(k+" · "))) names.add(k+v);
        });
        if(names.isEmpty()) return KHONG_CAN_THEM;
        t.actions.add(()->shopping.add(t.uid,scope,names));
        return THEM_DI_CHO+names;
    }

    private String recipe(Turn t) {
        int n=t.num(2);
        if(!t.has(3)) {
            var recipe=need(t.board.recipes.get(t.key(1)));
            var result=new ArrayList<String>();
            recipe.ingredients().forEach((k,v)->result.add(k+" "+(v.amount()<0?"":scale(v,n,recipe.portions())+"")+v.unit()));
            return lines(result);
        }
        var ingredients=new LinkedHashMap<String,Stock>();
        for(String s:t.arg(3).split(",")) {
            var p=s.split(":");
            check(p.length==2 && !p[0].isBlank(),CAN_TEN_VA_DINH_LUONG);
            var qty=p[1].startsWith("*")?new Stock(-1,p[1].substring(1),0):quantity(p[1]);
            check(ingredients.put(fold(p[0]),qty)==null,TRUNG_NGUYEN_LIEU);
        }
        check(!ingredients.isEmpty(),CHUA_CO_NGUYEN_LIEU);
        t.board.recipes.put(t.key(1),new Recipe(n,ingredients));
        return t.write(t.arg(1)+" · "+n+PHAN+t.arg(3));
    }

    private long scale(Stock v,int n,int portions) {
        return Math.ceilDiv(Math.multiplyExact(v.amount(),n),portions);
    }

    private String groceries(Turn t) {
        var total=new LinkedHashMap<String,Stock>();
        var unspecified=new LinkedHashSet<String>();
        for(String item:t.arg(1).split(",")) {
            String[] p=item.split(":");
            check(p.length==2,CAN_TEN_MON_VA_SO_PHAN);
            var recipe=need(t.board.recipes.get(fold(p[0])));
            recipe.ingredients().forEach((k,v)->{
                if(v.amount()<0) unspecified.add(k+" "+v.unit());
                else total.merge(k,new Stock(scale(v,positive(p[1]),recipe.portions()),v.unit(),0),
                        (a,b)->new Stock(Math.addExact(a.amount(),same(a,b)),a.unit(),0));
            });
        }
        var missing=new LinkedHashMap<String,String>();
        total.forEach((k,v)->{
            long qty=v.amount()-(t.board.stocks.containsKey(k)?same(v,t.board.stocks.get(k)):0);
            if(qty>0) missing.put(k," · "+qty+v.unit());
        });
        var message=add(t,missing)+(unspecified.isEmpty()?"":" · "+unspecified);
        return t.actions.isEmpty()?message:t.write(t.arg(1)+message);
    }

    private String prices(Turn t) {
        if(!t.has(2)) return lines(t.board.prices.entrySet().stream().filter(e->e.getKey().startsWith(t.key(1)+" · ")).toList());
        var prices=new TreeMap<Double,List<String>>();
        String unit=null;
        for(String offer:t.arg(2).split(",")) {
            var parts=offer.split(":");
            check(parts.length==2,CAN_QUY_CACH_VA_GIA);
            var q=quantity(parts[0]);
            check(q.amount()>0 && (unit==null || unit.equals(q.unit())),KHAC_DON_VI_HOAC_LUONG_BANG_0);
            unit=q.unit();
            prices.computeIfAbsent((double)money(parts[1])/q.amount(),k->new ArrayList<>()).add(offer);
        }
        String msg=t.arg(1)+DONG+unit+RE_NHAT+prices.firstEntry()+" · "+prices;
        if(!t.has(3)) return msg;
        t.board.prices.put(t.key(1)+" · "+t.key(3),msg);
        return t.write(msg+" · "+t.arg(3));
    }

    private String boxes(Turn t) {
        var b=t.board;
        if(!t.has(2)) {
            String box=need(b.boxes.get(t.key(1)));
            return t.arg(1)+" · "+box+" · "+b.places.get(box);
        }
        if(t.has(3)) for(String item:t.arg(3).split(",")) b.boxes.put(fold(item),t.key(1));
        check(b.boxes.containsValue(t.key(1)),THUNG_CHUA_CO_DO);
        b.places.put(t.key(1),t.arg(2));
        return t.write(t.arg(1)+" → "+t.arg(2)+" "+b.boxes.entrySet().stream().filter(e->e.getValue().equals(t.key(1))).toList());
    }

    private String bags(Turn t) {
        var b=t.board;
        String name=t.key(1);
        if(t.has(2) && Commands.INDEX.matcher(t.key(2)).matches()) {
            var items=new LinkedHashSet<String>();
            var templates=new LinkedHashSet<String>();
            for(String part:t.arg(3).split(",")) {
                if(part.strip().startsWith("@")) templates.addAll(Arrays.asList(need(b.packingTemplates.get(fold(part.strip().substring(1)))).split(",")));
                else templates.add(part.strip());
            }
            for(String item:templates) items.add(item.replace("*","").strip()+(item.endsWith("*")?TEXT_+t.num(2):""));
            b.packingTemplates.put(name,String.join(",",templates));
            check(b.bags.putIfAbsent(name,items)==null,DA_CO_CHUYEN_NAY);
            return t.write(name+" "+items);
        }
        var items=need(b.bags.get(name));
        String side=t.has(2)?t.key(2):"di";
        check(Set.of("di","ve").contains(side),CHON_DI_HOAC_VE);
        var done=b.packed.computeIfAbsent(name+"|"+side,k->new LinkedHashSet<>());
        if(t.has(3)) {
            String item=items.stream().filter(s->fold(s).equals(t.key(3)) || fold(s).startsWith(t.key(3)+TEXT_))
                    .findFirst().orElseThrow(()->new Rejected(KHONG_THAY_MON_NAY));
            check(done.add(item),DA_DANH_DAU);
            t.changed=true;
        }
        return name+" "+side+" "+lines(items.stream().map(x->(done.contains(x)?"✓ ":"○ ")+x).toList());
    }
}
