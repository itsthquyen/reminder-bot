package vn.botnhacviec.personalitem.service.impl;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationPatterns;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.dto.PersonalItemFocus;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemConversationRepository;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;

import static vn.botnhacviec.expense.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.expense.utils.SpendingText.*;
import static vn.botnhacviec.personalitem.service.PersonalItemService.*;

@Service
public class PersonalItemConversationServiceImpl implements PersonalItemConversationService {
    private final PersonalItemService book;
    private final PersonalItemConversationRepository repository;
    private final TransactionTemplate tx;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final AccountGuardService guard;
    private final VietnameseTimeParser parser;
    public PersonalItemConversationServiceImpl(PersonalItemService book,PersonalItemConversationRepository repository,TransactionTemplate tx,CryptoService crypto,TimeProvider time,
                  AccountGuardService guard,VietnameseTimeParser parser) {
        this.book=book;this.repository = repository;this.tx=tx;this.crypto=crypto;this.time=time;this.guard=guard;this.parser=parser;
    }

    @Override
    @Scheduled(fixedDelay=300000)
    public void expire() {
        repository.deletePersonalContextByExpires(now());
        repository.deletePersonalReceiptByExpires(now());
    }
    @Override
    public java.util.Optional<Long> lookup(long uid,String kind,String title) {
        String key=ChatLanguage.fold(title).strip();
        return book.view(uid).items().stream().filter(i->i.kind().equals(kind) && ChatLanguage.fold(i.title()).equals(key)).map(PersonalItemView::id).findFirst();
    }
    @Override
    public String focused(long uid,long account) {
        var ids=repository.findItemIdOfPersonalContextByAccountIdAndUserIdAndStep(account, uid, now());
        if(ids.isEmpty()) return "";
        var item=book.view(uid).items().stream().filter(i->i.id()==ids.getFirst()).findFirst().orElse(null);
        if(item==null) return "";
        if(!item.kind().equals(PersonalItemKind.TASK)) return item.kind()+"|"+item.title();
        return book.view(uid).items().stream().filter(i->java.util.Objects.equals(i.id(),item.parent())).findFirst().map(p->"PROJECT|"+p.title()).orElse("");
    }
    @Override
    public List<String> taskTitles(long uid,String project) {
        var root=find(uid,PersonalItemKind.PROJECT,project);
        return root==null?List.of():tasks(uid,root.id()).stream().map(PersonalItemView::title).toList();
    }
    private long now(){return time.now().getEpochSecond();}
    @Override
    public void clear(long account){repository.deletePersonalContextByAccountId(account);}
    private void focus(long uid,long account,PersonalItemView item,String step) {
        clear(account);
        repository.insertPersonalContext(account, uid, item.id(), step, item.revision(), now()+(step.equals("OPEN")?TalkTimeouts.CONTEXT_SECONDS:TalkTimeouts.CONFIRMATION_SECONDS));
    }

    @Override
    public String handle(long uid,long account,String source,String raw) {
        if(raw.isBlank() || raw.contains("\n")) {clear(account);return null;}
        String text=TextNormalizer.nfc(raw).strip().replaceAll("\\s+"," ");
        String f=PersonalItemConversationPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        if(PersonalItemConversationPatterns.TAO_MUC_TIEU_THEM.matcher(f).matches() &&
                (text.contains("?") || ChatLanguage.negative(text))) return PersonalItemConversationMessages.CHUA_LUU_HAY_GUI_MOT;
        if(!PersonalItemConversationPatterns.TOPIC.matcher(f).matches() && !PersonalItemConversationPatterns.TAICHINH_DU_BAO_NGAN.matcher(f).matches() && !f.contains(" cua ") && !f.contains(" quy ")
                && !f.contains(" thich ") && !f.contains(" tang ") && !PersonalItemConversationPatterns.COMPARE.matcher(f).matches()
                && !PersonalItemConversationPatterns.PERSONAL_EDIT.matcher(f).matches() && !PersonalItemConversationPatterns.PERSONAL_DELETE.matcher(f).matches()) {
            clear(account);
            return null;
        }
        try {
            return tx.execute(status->{
                guard.lockRow(uid);
                if(source!=null) {
                    var cache=repository.findAnswerEncOfPersonalReceiptByAccountIdAndSourceIdAndExpires(account, source, now());
                    if(!cache.isEmpty()) return crypto.decryptText(cache.getFirst());
                }
                var contexts=repository.findPersonalContextByAccountIdAndUserId(account, uid);
                PersonalItemFocus ctx=contexts.isEmpty()?null:contexts.getFirst();
                if(ctx!=null) clear(account);
                String result=route(uid,account,text,f,ctx);
                if(result==null) return null;
                if(result.length()>3700) result=PersonalItemConversationMessages.XEM_DAY_DU_TREN_WEB.formatted(result.substring(0,3650));
                if(source!=null) repository.insertPersonalReceipt(account, source, crypto.encryptText(result), now()+TalkTimeouts.REPLAY_SECONDS);
                return result;
            });
        } catch(ApiException ex) {clear(account);return ex.getMessage();}
        catch(IllegalArgumentException|DateTimeException|ArithmeticException ex) {clear(account);return PersonalItemConversationMessages.KIEM_TRA_LAI_NGAY_SO;}
    }

    private long amount(String text) {
        var m=MONEY.matcher(ChatLanguage.fold(normalizeMoney(text)));
        if(!m.matches() || m.group(2)==null && !PersonalItemConversationPatterns.AMOUNT_PATTERN.matcher(m.group(1)).matches()) throw new IllegalArgumentException();
        long n=parseAmount(m.group(1),m.group(2));
        if(n<=0 || n>MoneyLimits.MAX_AMOUNT) throw new IllegalArgumentException();
        return n;
    }
    private PersonalItemView find(long uid,String kind,String title) {
        var list=book.view(uid).items().stream().filter(i->i.kind().equals(kind) &&
                (("#"+i.id()).equals(title) || ChatLanguage.fold(i.title()).equals(ChatLanguage.fold(title)))).toList();
        if(list.size()>1) throw ApiException.badRequest(PersonalItemConversationMessages.TRUNG_TEN_HAY_CHON_THEO);
        return list.isEmpty()?null:list.getFirst();
    }
    private String describe(PersonalItemView i,LocalDate date) {
        String base="#"+i.id()+" · "+i.title();
        return base+switch(i.kind()) {
            case PersonalItemKind.HABIT -> PersonalItemConversationMessages.NGAY_THANG_NAY_CHUOI.formatted(i.days(), i.streak(), (i.logged()?PersonalItemConversationMessages.HOM_NAY_DA_XONG:""));
            case PersonalItemKind.GOAL -> {
                long months=i.due()==null?1:Math.max(1,ChronoUnit.MONTHS.between(YearMonth.from(date),YearMonth.from(i.due())));
                long left=i.amount()-i.progress();
                yield PersonalItemConversationMessages.CON.formatted(money(i.progress()), money(i.amount()), money(left), (i.due()==null?"":PersonalItemConversationMessages.HAN_THANG.formatted(DAY.format(i.due()), money((left+months-1)/months))));
            }
            case PersonalItemKind.BILL -> " · "+money(i.amount())+" · "+DAY.format(i.due())+(i.logged()?PersonalItemConversationMessages.DA_DONG:date.isAfter(i.due())?PersonalItemConversationMessages.QUA_HAN:PersonalItemConversationMessages.CHUA_DONG);
            case PersonalItemKind.TASK -> " · "+switch(i.stage()){case "DONE"->PersonalItemConversationMessages.DA_XONG;case "DOING"->PersonalItemConversationMessages.DANG_LAM;default->PersonalItemConversationMessages.CHO_LAM;}+
                    (i.due()==null?"":" · "+DAY.format(i.due()));
            case PersonalItemKind.CONTACT -> " · "+i.detail()+(i.due()==null?"":PersonalItemConversationMessages.SINH_NHAT_CON_NGAY.formatted(DAY.format(i.due()), ChronoUnit.DAYS.between(date,i.due())));
            case PersonalItemKind.DOCUMENT -> " · "+i.detail().substring(0,Math.min(i.detail().length(),400));
            default -> i.detail().isBlank()?"":" · "+i.detail();
        };
    }

    private String saved(long uid,long account,PersonalItemInput input,Long old) {
        PersonalItemView item=book.save(uid,old,input);
        focus(uid,account,item,"OPEN");
        return PersonalItemConversationMessages.DA_LUU.formatted(describe(item,book.today(uid)));
    }
    private String list(List<PersonalItemView> items,LocalDate date) {
        if(items.isEmpty()) return PersonalItemConversationMessages.CHUA_CO_MUC_PHU_HOP;
        return String.join("\n",items.stream().limit(40).map(i->describe(i,date)).toList());
    }
    private String pending(long uid,long account,PersonalItemView item,String action,long value) {
        if(action.equals("PAY") && item.logged()) return PersonalItemConversationMessages.HOA_DON_NAY_DA_DONG;
        focus(uid,account,item,action.equals("ADD")||action.equals("WITHDRAW")?(action.equals("ADD")?"+":"-")+value:action);
        String detail=switch(action) {
            case "PAY" -> PersonalItemConversationMessages.GHI_CHI_TU_VI_MAC.formatted(MONTH.format(book.today(uid)), money(item.amount()));
            case "ADD" -> PersonalItemConversationMessages.GOP_CHI_THEO_DOI_MUC.formatted(money(value));
            case "WITHDRAW" -> PersonalItemConversationMessages.RUT_KHOI_TIEN_DO_MUC.formatted(money(value));
            case "DONE" -> PersonalItemConversationMessages.DANH_DAU_HOAN_THANH;
            default -> PersonalItemConversationMessages.XOA_MUC_VA_LICH_SU;
        };
        return PersonalItemConversationMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(detail, item.title());
    }


    private String person(long uid, String key, PersonalItemFocus ctx) {
        key = PersonalItemConversationPatterns.TOI_MINH.matcher(PersonalItemConversationPatterns.CUA.matcher(ChatLanguage.fold(key)).replaceFirst("")).replaceFirst("");
        if (PersonalItemConversationPatterns.CO_AY_ANH_BAN.matcher(key).matches()) {
            if (ctx == null) return null;
            PersonalItemView item = book.get(uid, ctx.id());
            if (item.revision() != ctx.version()) return null;
            if (item.kind().equals(PersonalItemKind.CONTACT)) return item.title();
            if (!item.kind().equals(PersonalItemKind.MEMORY)) return null;
            if (item.title().startsWith(PersonalItemConversationPatterns.PREF)) return item.title().substring(PersonalItemConversationPatterns.PREF.length());
            return PersonalItemConversationPatterns.PERSON_PATTERN.matcher(ChatLanguage.fold(item.title())).matches() ? item.detail() : null;
        }
        if (PersonalItemConversationPatterns.PERSON_PATTERN.matcher(key).matches()) {
            PersonalItemView relation = find(uid,PersonalItemKind.MEMORY,key);
            return relation == null ? null : relation.detail();
        }
        PersonalItemView contact = find(uid,PersonalItemKind.CONTACT,key);
        if (contact != null) return contact.title();
        for (var item : book.view(uid).items()) {
            if (item.kind().equals(PersonalItemKind.MEMORY) && PersonalItemConversationPatterns.PERSON_PATTERN.matcher(ChatLanguage.fold(item.title())).matches()
                    && ChatLanguage.fold(item.detail()).equals(key)) return item.detail();
        }
        return null;
    }

    private String route(long uid,long account,String text,String f,PersonalItemFocus ctx) {
        boolean question=text.contains("?");
        if (PersonalItemConversationPatterns.TAICHINH_DU_BAO_NGAN.matcher(f).matches()) return book.analysis(uid);
        if (ctx != null && ctx.step().equals("DELETE") && f.equals("xac nhan xoa") && !question) {
            if (ctx.expires() <= now()) return PersonalItemConversationMessages.YEU_CAU_DA_HET_HAN;
            book.remove(uid,ctx.id(),ctx.version());
            return PersonalItemConversationMessages.DA_XOA_MUC.formatted(ctx.id());
        }
        if(ctx!=null && !ctx.step().equals("OPEN") && !question && PersonalItemConversationPatterns.DONG_XAC_NHAN_OK.matcher(f).matches()) {
            if(PersonalItemConversationPatterns.HUY_THOI_KHONG.matcher(f).matches()) return PersonalItemConversationMessages.DA_HUY_KHONG_THAY_DOI;
            if(ctx.expires()<=now()) return PersonalItemConversationMessages.YEU_CAU_DA_HET_HAN_2;
            if(ctx.step().equals("DELETE")) {book.remove(uid,ctx.id(),ctx.version());return PersonalItemConversationMessages.DA_XOA_MUC.formatted(ctx.id());}
            long value=PersonalItemConversationPatterns.ROUTE_PATTERN.matcher(ctx.step()).matches()?Long.parseLong(ctx.step()):0;
            PersonalItemView item=book.change(uid,ctx.id(),ctx.version(),value>0?"ADD":value<0?"WITHDRAW":ctx.step(),Math.abs(value));
            focus(uid,account,item,"OPEN");
            return PersonalItemConversationMessages.DA_CAP_NHAT.formatted(describe(item,book.today(uid)));
        }
        if(ctx!=null && (!ctx.step().equals("OPEN") || ctx.expires()<=now())) ctx=null;
        var edit = PersonalItemConversationPatterns.PERSONAL_EDIT.matcher(f);
        if (ctx != null && (PersonalItemConversationPatterns.PERSONAL_DELETE.matcher(f).matches() || edit.matches())) {
            if (question || ChatLanguage.sensitive(text)) return PersonalItemConversationMessages.CHUA_THAY_DOI_GI_HAY;
            PersonalItemView item = book.get(uid,ctx.id());
            if (item.revision() != ctx.version()) return PersonalItemConversationMessages.MUC_DA_THAY_DOI_HAY;
            if (!edit.matches()) return pending(uid,account,item,"DELETE",0);
            boolean rename = edit.group(1).equals("doi ten");
            if (rename ? !Set.of(PersonalItemKind.TASK,PersonalItemKind.PROJECT,PersonalItemKind.GOAL,PersonalItemKind.HABIT,PersonalItemKind.BILL).contains(item.kind())
                       : !item.kind().equals(PersonalItemKind.MEMORY))
                return PersonalItemConversationMessages.CHUA_SUA_DUNG_DOI_TEN;
            if (ChatLanguage.negative(text) || PersonalItemConversationPatterns.DUOC_KHONG_KO_HAY.matcher(f).matches())
                return PersonalItemConversationMessages.CHUA_SUA_HAY_GUI_LAI;
            String value = text.substring(edit.start(2),edit.end(2));
            return saved(uid,account,new PersonalItemInput(item.kind(),rename ? value : item.title(),rename ? item.detail() : value,
                    item.due(),item.parent(),item.blockedBy(),item.priority(),item.amount(),item.cycleDay(),item.revision()),item.id());
        }
        if(f.equals("/sotay") || f.equals("so tay ca nhan")) return PersonalItemConversationMessages.ANH_KEM_OCR_VOICE_TIENG.formatted(PersonalItemConversationPatterns.HELP);
        if(f.startsWith("/") || PersonalItemConversationPatterns.GHI_CHU_LUU_NOTE.matcher(f).matches()) return null;
        if(PersonalItemConversationPatterns.XEM_MUC_XOA_CA.matcher(f).matches()) {
            PersonalItemView item=book.get(uid,Long.parseLong(f.substring(f.indexOf('#')+1)));
            if(f.startsWith("xoa") && !question) return pending(uid,account,item,"DELETE",0);
            focus(uid,account,item,"OPEN");
            return describe(item,book.today(uid));
        }
        String kind=switch(f) {
            case "ban nho gi ve toi","ban dang nho nhung gi ve toi","bo nho cua toi","xem bo nho"->PersonalItemKind.MEMORY;
            case "danh ba","danh sach sinh nhat","lien he cua toi"->PersonalItemKind.CONTACT;
            case "du an cua toi","danh sach du an"->PersonalItemKind.PROJECT;
            case "hoa don thang nay","cac khoan co dinh","hoa don dinh ky"->PersonalItemKind.BILL;
            case "muc tieu cua toi","cac quy tiet kiem","tien do tiet kiem"->PersonalItemKind.GOAL;
            case "thong ke thoi quen","thoi quen cua toi","danh sach thoi quen"->PersonalItemKind.HABIT;
            case "tai lieu cua toi","danh sach tai lieu"->PersonalItemKind.DOCUMENT;
            default->null;
        };
        if(kind!=null) {
            var v=book.view(uid);
            return list(v.items().stream().filter(i->i.kind().equals(kind)).toList(),v.today());
        }
        if (PersonalItemConversationPatterns.COMPARE.matcher(f).matches()) {
            var stats = book.view(uid).stats();
            long diff = stats.expense() - stats.previousExpense();
            return PersonalItemConversationMessages.THANG_NAY_CHI_CUNG_KY.formatted(money(stats.expense()), (diff == 0 ? PersonalItemConversationMessages.BANG :
                    PersonalItemConversationMessages.SO_VOI.formatted((diff > 0 ? PersonalItemConversationMessages.NHIEU_HON : PersonalItemConversationMessages.IT_HON) + money(Math.abs(diff)))), money(stats.previousExpense()));
        }
        if(f.equals("bao cao tai chinh") || f.equals("phan tich tai chinh thang nay")) {
            var stats=book.view(uid).stats();
            return PersonalItemConversationMessages.THANG_NAY_THU_CHI_CUNG.formatted(money(stats.income()), money(stats.expense()), money(stats.previousExpense()), money(stats.forecast()), money(stats.fixed()), money(stats.unpaid()), money(stats.saved()), (stats.largest()>0?PersonalItemConversationMessages.KHOAN_CHI_GOC_LON_NHAT.formatted(stats.largestLabel(), money(stats.largest())):""));
        }
        if(f.startsWith("tim tai lieu ")) { 
            var v=book.view(uid);
            return list(v.items().stream().filter(i->i.kind().equals(PersonalItemKind.DOCUMENT))
                    .filter(i->ChatLanguage.fold(i.title()+" "+book.get(uid,i.id()).detail()).contains(f.substring(13))).toList(),v.today());
        }
        if(PersonalItemConversationPatterns.BAO_GIO_KHI_NAO.matcher(f).matches()) {
            boolean salary=f.contains("luong");
            PersonalItemView stored=find(uid,PersonalItemKind.MEMORY,salary?PersonalItemConversationMessages.NGAY_NHAN_LUONG:PersonalItemConversationMessages.GIO_LAM_VIEC);
            if(stored==null) return PersonalItemConversationMessages.CHUA_CO_THONG_TIN_NAY;
            if(salary && PersonalItemConversationPatterns.ROUTE_PATTERN_3.matcher(stored.detail()).matches()) {
                int day=Integer.parseInt(stored.detail());
                var date=book.today(uid);
                var month=YearMonth.from(date);
                var next=month.atDay(Math.min(day,month.lengthOfMonth()));
                if(next.isBefore(date)) {
                    month=month.plusMonths(1);
                    next=month.atDay(Math.min(day,month.lengthOfMonth()));
                }
                return PersonalItemConversationMessages.DU_KIEN_NHAN_LUONG_THEO.formatted(DAY.format(next));
            }
            return describe(stored,book.today(uid));
        }
        if(PersonalItemConversationPatterns.TOI_MINH_HAY_THUONG.matcher(f).matches()) {
            var item=find(uid,PersonalItemKind.MEMORY,PersonalItemConversationMessages.SO_THICH);
            if(item!=null) return describe(item,book.today(uid));
        }
        if(PersonalItemConversationPatterns.XEM_TIEN_DO_QUY.matcher(f).matches()) {
            var goal=find(uid,PersonalItemKind.GOAL,PersonalItemConversationPatterns.XEM_TIEN_DO_QUY_2.matcher(f).replaceFirst(""));
            if(goal==null) return PersonalItemConversationMessages.CHUA_CO_MUC_TIEU_NAY;
            focus(uid,account,goal,"OPEN");
            return describe(goal,book.today(uid));
        }
        if(ctx!=null && f.startsWith("gop them ") && !question) {
            PersonalItemView current=book.get(uid,ctx.id());
            if(current.kind().equals(PersonalItemKind.GOAL)) return pending(uid,account,current,"ADD",amount(f.substring(9)));
        }
        if(f.startsWith("tuan nay ") && PersonalItemConversationPatterns.MAY_HOM_NGAY_BAO.matcher(f).matches()) {
            LocalDate today=book.today(uid),monday=today.minusDays(today.getDayOfWeek().getValue()-1);
            var habits=book.view(uid).items().stream().filter(i->i.kind().equals(PersonalItemKind.HABIT) && (" "+f+" ").contains(" "+ChatLanguage.fold(i.title())+" ")).toList();
            if(habits.size()!=1) return PersonalItemConversationMessages.GHI_RO_TEN_THOI_QUEN;
            var h=habits.getFirst();
            LocalDate start=h.created().isAfter(monday)?h.created():monday;
            long completed=repository.countPersonalEventByItemIdAndEventDay(h.id(), start, today);
            return PersonalItemConversationMessages.TUAN_NAY_DA_THUC_HIEN.formatted(h.title(), completed, (ChronoUnit.DAYS.between(start,today)+1-completed));
        }
        var gift = PersonalItemConversationPatterns.GIFT.matcher(f);
        var like = PersonalItemConversationPatterns.LIKE.matcher(f);
        if (gift.matches() || like.matches() && !PersonalItemConversationPatterns.TOI_MINH_HAY_THUONG_2.matcher(like.group(1)).matches()
                && !f.contains(" thich cua ")
                && !PersonalItemConversationPatterns.NHO_GIUP_HAY_GHI.matcher(f).matches()) {
            String key = gift.matches() ? gift.group(1) : like.group(1);
            String name = person(uid,key,ctx);
            if (name == null) {
                if (gift.matches() || PersonalItemConversationPatterns.CO_AY_ANH_BAN_2.matcher(key).matches())
                    return PersonalItemConversationMessages.BAN_DANG_NOI_DEN_AI;
                return null;
            }
            PersonalItemView preference = find(uid,PersonalItemKind.MEMORY,PersonalItemConversationPatterns.PREF + name);
            if (gift.matches() || PersonalItemConversationPatterns.GI_NHUNG_CAI.matcher(like.group(2)).matches()) {
                PersonalItemView contact = find(uid,PersonalItemKind.CONTACT,name);
                if (preference == null) return PersonalItemConversationMessages.MINH_CHUA_BIET_SO_THICH.formatted(name);
                focus(uid,account,preference,"OPEN");
                String answer = PersonalItemConversationMessages.THICH.formatted(name, preference.detail());
                if (gift.matches()) answer += PersonalItemConversationMessages.BAN_CO_THE_CHON_QUA.formatted(preference.detail());
                if (contact != null && contact.due() != null) {
                    answer += PersonalItemConversationMessages.SINH_NHAT_NGAY.formatted(name, DAY.format(contact.due()));
                    if (gift.matches() && contact.due().isAfter(book.today(uid).plusDays(2))) {
                        var date = contact.due().minusDays(2);
                        answer += PersonalItemConversationMessages.DE_NHAC_TRUOC_2_NGAY.formatted(date.getDayOfMonth(), date.getMonthValue(), name);
                    }
                }
                return answer;
            }
            if (question || ChatLanguage.sensitive(text) || MoneyIntent.money(f) || ChatLanguage.negative(text)
                    || PersonalItemConversationPatterns.NEU_CHUA_KHONG_CO.matcher(f).matches()) return null;
            if (preference != null) return PersonalItemConversationMessages.DA_CO_SO_THICH_DE.formatted(PersonalItemConversationPatterns.PREF, name);
            return saved(uid,account,new PersonalItemInput(PersonalItemKind.MEMORY,PersonalItemConversationPatterns.PREF + name,text.substring(like.start(2),like.end(2)),
                    null,null,null,null,null,null,null),null);
        }
        var recall=PersonalItemConversationPatterns.CON_BAO_LAU_DEN.matcher(f);
        if(recall.matches() && !PersonalItemConversationPatterns.ROUTE_PATTERN_2.matcher(f).matches()) {
            String name = person(uid,recall.group(1),ctx);
            var item = name == null ? null : find(uid,PersonalItemKind.CONTACT,name);
            if (item != null) focus(uid,account,item,"OPEN");
            return item==null?PersonalItemConversationMessages.CHUA_CO_NGAY_SINH_NHAT:describe(item,book.today(uid));
        }
        if(PersonalItemConversationPatterns.TOI_MINH_HAY_THUONG_3.matcher(f).matches()) {
            String key=f.contains("thich")?PersonalItemConversationMessages.SO_THICH:PersonalItemConversationPatterns.TOI.split(f)[0];
            var item=find(uid,PersonalItemKind.MEMORY,key);
            if (item != null) focus(uid,account,item,"OPEN");
            return item==null?PersonalItemConversationMessages.MINH_CHUA_CO_THONG_TIN:describe(item,book.today(uid));
        }
        var lookup=PersonalItemConversationPatterns.CUA_TOI_MINH_LA.matcher(f);
        if(lookup.matches()) {
            var item=find(uid,PersonalItemKind.MEMORY,lookup.group(1));
            if(item!=null) return describe(item,book.today(uid));
        }
        var project=PersonalItemConversationPatterns.TIEN_DO_DU_AN.matcher(f);
        if(project.matches() || ctx!=null && PersonalItemConversationPatterns.TIEN_DO_SAO_ROI.matcher(f).matches()) {
            PersonalItemView root=project.matches() && !f.equals("du an duoc bao nhieu phan tram roi")?find(uid,PersonalItemKind.PROJECT,project.group(1)):ctx==null?null:book.get(uid,ctx.id());
            if(root!=null && root.kind().equals(PersonalItemKind.TASK)) root=book.get(uid,root.parent());
            if(root==null || !root.kind().equals(PersonalItemKind.PROJECT)) return PersonalItemConversationMessages.CHON_DU_AN_BANG_MO;
            var tasks=tasks(uid,root.id());
            long done=tasks.stream().filter(i->i.stage().equals("DONE")).count();
            focus(uid,account,root,"OPEN");
            return root.title()+" · "+done+"/"+tasks.size()+" · "+(tasks.isEmpty()?0:Math.round(done*100.0/tasks.size()))+"%\n"+list(tasks,book.today(uid));
        }
        if(question || PersonalItemConversationPatterns.KHONG_CHUA_DUNG_GHI.matcher(f).matches()) return null;
        var fact=PersonalItemConversationPatterns.NGUOI_YEU_BAN_THAN.matcher(f);
        if(fact.matches() && !ChatLanguage.sensitive(text) && !MoneyIntent.money(f) && !PersonalItemConversationPatterns.NAY_NO_DO.matcher(f).matches()) {
            String label=fact.group(1)!=null?text.substring(0,fact.end(1)):fact.group(2)!=null?PersonalItemConversationMessages.SO_THICH:fact.group(3)!=null?PersonalItemConversationMessages.GIO_LAM_VIEC:PersonalItemConversationMessages.NGAY_NHAN_LUONG;
            var existing=find(uid,PersonalItemKind.MEMORY,label);
            if(existing!=null) return PersonalItemConversationMessages.DA_CO_MUC_DE_SUA.formatted(label, label);
            return saved(uid,account,new PersonalItemInput(PersonalItemKind.MEMORY,label,text.substring(fact.start(5),fact.end(5)),null,null,null,null,null,null,null),null);
        }
        var changeMemory=PersonalItemConversationPatterns.CAP_NHAT_BO_NHO.matcher(f);
        if(changeMemory.matches()) {
            var old=find(uid,PersonalItemKind.MEMORY,changeMemory.group(1));
            if(old==null) return PersonalItemConversationMessages.KHONG_CO_THONG_TIN_NAY;
            if(ChatLanguage.sensitive(text)) return PersonalItemConversationMessages.KHONG_LUU_THONG_TIN_BAO;
            return saved(uid,account,new PersonalItemInput(PersonalItemKind.MEMORY,old.title(),text.substring(changeMemory.start(2)),null,null,null,null,null,null,old.revision()),old.id());
        }
        if(f.startsWith("quen thong tin ")) {
            PersonalItemView item=find(uid,PersonalItemKind.MEMORY,f.substring("quen thong tin ".length()));
            return item==null?PersonalItemConversationMessages.KHONG_THAY_THONG_TIN_NAY:pending(uid,account,item,"DELETE",0);
        }
        var info=PersonalItemConversationPatterns.NHO_GIUP_TOI_HAY.matcher(f);
        if(info.matches()) {
            if(ChatLanguage.sensitive(text)) return PersonalItemConversationMessages.KHONG_DUNG_BO_NHO_CA;
            String type=info.group(1).equals("them lien he")? PersonalItemKind.CONTACT:PersonalItemKind.MEMORY;
            String name=text.substring(info.start(2),info.end(2));
            var old=find(uid,type,name);
            if(old!=null) return PersonalItemConversationMessages.DA_CO_MUC_HAY_SUA.formatted(old.id());
            return saved(uid,account,new PersonalItemInput(type,name,text.substring(info.start(3)),null,null,null,null,null,null,null),null);
        }
        var birthday=PersonalItemConversationPatterns.SINH_NHAT_LA_NGAY.matcher(f);
        if(birthday.matches()) {
            String who=text.substring(birthday.start(1),birthday.end(1));
            String resolved = person(uid,who,ctx);
            if (resolved != null) who = resolved;
            else if (PersonalItemConversationPatterns.CUA_CO_AY_ANH.matcher(birthday.group(1)).matches())
                return PersonalItemConversationMessages.BAN_MUON_LUU_SINH_NHAT;
            var old=find(uid,PersonalItemKind.CONTACT,who);
            var day=LocalDate.of(2000,Integer.parseInt(birthday.group(3)),Integer.parseInt(birthday.group(2)));
            if(old!=null && old.due()!=null) return PersonalItemConversationMessages.DA_LUU_SUA_NGAY_TREN.formatted(describe(old,book.today(uid)));
            return saved(uid,account,new PersonalItemInput(PersonalItemKind.CONTACT,who,old==null?"":old.detail(),day,null,null,null,null,null,old==null?null:old.revision()),old==null?null:old.id());
        }
        var listed=PersonalItemConversationPatterns.TAO_DU_AN_GOM.matcher(f);
        if(listed.matches() && (text.equals(ChatLanguage.fold(text)) || PersonalItemConversationPatterns.GOM_CAC_VIEC.matcher(text).matches())) {
            String title=text.substring(listed.start(1),listed.end(1));
            var works=java.util.Arrays.stream(PersonalItemConversationPatterns.VA.split(text.substring(listed.start(2)))).map(String::strip).filter(w->!w.isEmpty()).toList();
            if(works.size()>20) return PersonalItemConversationMessages.MOI_LAN_TAO_TOI_DA;
            if(find(uid,PersonalItemKind.PROJECT,title)!=null) return PersonalItemConversationMessages.DA_CO_DU_AN_NHAN.formatted(title, title);
            String done=saved(uid,account,new PersonalItemInput(PersonalItemKind.PROJECT,title,"",null,null,null,null,null,null,null),null);
            var root=find(uid,PersonalItemKind.PROJECT,title);
            if(root==null) return done;
            for(String work:works) saved(uid,account,new PersonalItemInput(PersonalItemKind.TASK,work,"",null,root.id(),null,2,null,null,null),null);
            focus(uid,account,root,"OPEN");
            return PersonalItemConversationMessages.DA_TAO_DU_AN_VOI.formatted(title, works.size(), list(tasks(uid,root.id()),book.today(uid)));
        }
        if(f.startsWith("tao du an ")) return saved(uid,account,new PersonalItemInput(PersonalItemKind.PROJECT,text.substring("tao du an ".length()),"",null,null,null,null,null,null,null),null);
        if(f.startsWith("them viec ") || f.startsWith("them cong viec ")) {
            if(ctx==null) return PersonalItemConversationMessages.HAY_MO_DU_AN_TRUOC;
            var current=book.get(uid,ctx.id());
            Long parent=current.kind().equals(PersonalItemKind.PROJECT)?Long.valueOf(current.id()):current.parent();
            if(parent==null) return PersonalItemConversationMessages.HAY_MO_DU_AN_TRUOC_2;
            String title=text.substring(f.startsWith("them viec ")?10:15);
            LocalDate date=null;
            int at=ChatLanguage.fold(title).lastIndexOf(" han ");
            if(at>=0) {
                var parsed=parser.parse(PersonalItemConversationMessages.CONG_VIEC.formatted(title.substring(at+5)),book.localTime(uid));
                if(!parsed.ok()) return PersonalItemConversationMessages.CHUA_RO_HAN_VI_DU;
                date=parsed.eventAt().toLocalDate();
                title=title.substring(0,at);
            }
            return saved(uid,account,new PersonalItemInput(PersonalItemKind.TASK,title,"",date,parent,null,2,null,null,null),null);
        }
        var complete=PersonalItemConversationPatterns.VIEC_THU_DAU_TIEN.matcher(f);
        if(ctx!=null && complete.matches()) {
            var current=book.get(uid,ctx.id());
            Long parent=current.kind().equals(PersonalItemKind.PROJECT)?Long.valueOf(current.id()):current.parent();
            if(parent==null) return PersonalItemConversationMessages.MO_DU_AN_TRUOC_NHE;
            int index=switch(complete.group(1)){case "dau tien","nhat"->1;case "hai"->2;case "ba"->3;default->Integer.parseInt(complete.group(1));};
            var tasks=tasks(uid,parent);
            if(tasks.size()<index) return PersonalItemConversationMessages.DU_AN_KHONG_CO_VIEC;
            var task=tasks.get(index-1);
            return pending(uid,account,task,"DONE",0);
        }
        var monthly=PersonalItemConversationPatterns.MOI_THANG_NGAY_TOI.matcher(f);
        if(monthly.matches()) return saved(uid,account,new PersonalItemInput(PersonalItemKind.BILL,text.substring(monthly.start(2),monthly.end(2)),"",null,null,null,null,amount(monthly.group(3)),Integer.valueOf(monthly.group(1)),null),null);
        var bill=PersonalItemConversationPatterns.THEM_HOA_DON_MOI.matcher(f);
        if(bill.matches()) return saved(uid,account,new PersonalItemInput(PersonalItemKind.BILL,text.substring(bill.start(1),bill.end(1)),"",null,null,null,null,amount(bill.group(2)),Integer.valueOf(bill.group(3)),null),null);
        var pay=PersonalItemConversationPatterns.TOI_MINH_DA_DONG.matcher(f);
        if(pay.matches()) {
            var item=find(uid,PersonalItemKind.BILL,pay.group(1));
            if(item!=null) return pending(uid,account,item,"PAY",0);
        }
        if(PersonalItemConversationPatterns.THEM_HOA_DON_MOI_2.matcher(f).matches() && !f.contains(" trong ") && !f.contains("nhac"))
            return PersonalItemConversationMessages.CHUA_LUU_VI_DU_THEM;
        var goal=PersonalItemConversationPatterns.TAO_MUC_TIEU_TOI.matcher(f);
        if(goal.matches()) return saved(uid,account,new PersonalItemInput(PersonalItemKind.GOAL,text.substring(goal.start(1),goal.end(1)),"",
                book.today(uid).plusMonths(Integer.parseInt(goal.group(3))),null,null,null,amount(goal.group(2)),null,null),null);
        var contribution=PersonalItemConversationPatterns.TOI_MINH_VUA_GOP.matcher(f);
        if(contribution.matches()) {
            PersonalItemView goalItem=find(uid,PersonalItemKind.GOAL,contribution.group(3));
            if(goalItem==null) return PersonalItemConversationMessages.KHONG_THAY_QUY_NAY_CHUA;
            return pending(uid,account,goalItem,contribution.group(1).equals("rut")?"WITHDRAW":"ADD",amount(contribution.group(2)));
        }
        var habit=PersonalItemConversationPatterns.THEO_DOI_THOI_QUEN.matcher(f);
        if(habit.matches()) return saved(uid,account,new PersonalItemInput(PersonalItemKind.HABIT,text.substring(habit.start(1),habit.end(1)),"",null,null,null,null,null,habit.group(2)==null?null:Integer.valueOf(habit.group(2)),null),null);
        var log=PersonalItemConversationPatterns.HOM_NAY_TOI_DA.matcher(f);
        if(log.matches() && !MoneyIntent.money(f) || ctx!=null && f.equals("hom nay xong roi")) {
            PersonalItemView item=ctx!=null && f.equals("hom nay xong roi")?book.get(uid,ctx.id()):find(uid,PersonalItemKind.HABIT,log.group(1));
            if(item!=null && item.kind().equals(PersonalItemKind.HABIT)) {
                var done=book.change(uid,item.id(),item.revision(),"LOG",0);
                focus(uid,account,done,"OPEN");
                return describe(done,book.today(uid));
            }
        }
        return null;
    }

    private List<PersonalItemView> tasks(long uid,long parent) {
        return book.view(uid).items().stream().filter(i->Objects.equals(i.parent(),parent)).sorted(Comparator.comparingLong(PersonalItemView::id)).toList();
    }
}
