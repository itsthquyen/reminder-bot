package vn.botnhacviec.personalitem.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.language.utils.VietnameseTimeParser;
import vn.botnhacviec.personalitem.service.PersonalItemConversationService;
import vn.botnhacviec.personalitem.service.PersonalItemService;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.utils.SpendingText.*;
import static vn.botnhacviec.personalitem.service.PersonalItemService.*;

@Service
public class PersonalItemConversationServiceImpl implements PersonalItemConversationService {
    private final PersonalItemService book;
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final CryptoService crypto;
    private final TimeProvider time;
    private final AccountGuardService guard;
    private final VietnameseTimeParser parser;
    private record Focus(long id,String step,long version,long expires) {}
    private static final String HELP="""
            Sổ cá nhân · dùng trong chat riêng
            • Nhớ giúp tôi màu yêu thích là xanh
            • Thêm liên hệ Lan là bạn thân
            • Người yêu tôi tên Linh → Linh thích hoa tulip → Sinh nhật cô ấy 25/12
            • Nên mua gì tặng người yêu? · Linh thích gì?
            • /bantin 07:00 21:00 · /bantin tat
            • /taichinh · Xếp lịch mai đọc sách · Tìm giờ trống mai
            • Ảnh hóa đơn kèm /ocr · Giao dịch kèm /ocr thu hoặc /ocr chi
            • Sinh nhật Lan 20/10 · Còn bao lâu đến sinh nhật Lan?
            • Tạo dự án Website → Thêm việc làm API hạn mai → Việc đầu tiên xong rồi
            • Thêm hóa đơn tiền mạng 250k ngày 15 → Đã đóng tiền mạng
            • Mục tiêu MacBook 30tr trong 6 tháng → Góp 2tr vào quỹ MacBook
            • Theo dõi thói quen đọc sách lúc 20h → Hôm nay đã đọc sách
            • Báo cáo tài chính · Thống kê thói quen · Tìm tài liệu hóa đơn
            • Xem mục #12 · Xóa mục cá nhân #12
            """;
    public PersonalItemConversationServiceImpl(PersonalItemService book,JdbcTemplate db,TransactionTemplate tx,CryptoService crypto,TimeProvider time,
                  AccountGuardService guard,VietnameseTimeParser parser) {
        this.book=book;this.db=db;this.tx=tx;this.crypto=crypto;this.time=time;this.guard=guard;this.parser=parser;
    }

    @Override
    @Scheduled(fixedDelay=300000)
    public void expire() {
        db.update("delete from personal_context where expires<=?",now());
        db.update("delete from personal_receipt where expires<=?",now());
    }
    @Override
    public java.util.Optional<Long> lookup(long uid,String kind,String title) {
        String key=ChatLanguage.fold(title).strip();
        return book.view(uid).items().stream().filter(i->i.kind().equals(kind) && ChatLanguage.fold(i.title()).equals(key)).map(Item::id).findFirst();
    }
    @Override
    public String focused(long uid,long account) {
        var ids=db.queryForList("select item_id from personal_context where account_id=? and user_id=? and step='OPEN' and expires>?",Long.class,account,uid,now());
        if(ids.isEmpty()) return "";
        var item=book.view(uid).items().stream().filter(i->i.id()==ids.getFirst()).findFirst().orElse(null);
        if(item==null) return "";
        if(!item.kind().equals("TASK")) return item.kind()+"|"+item.title();
        return book.view(uid).items().stream().filter(i->java.util.Objects.equals(i.id(),item.parent())).findFirst().map(p->"PROJECT|"+p.title()).orElse("");
    }
    @Override
    public List<String> taskTitles(long uid,String project) {
        var root=find(uid,"PROJECT",project);
        return root==null?List.of():tasks(uid,root.id()).stream().map(Item::title).toList();
    }
    private long now(){return time.now().getEpochSecond();}
    @Override
    public void clear(long account){db.update("delete from personal_context where account_id=?",account);}
    private void focus(long uid,long account,Item item,String step) {
        clear(account);
        db.update("insert into personal_context(account_id,user_id,item_id,step,revision,expires) values(?,?,?,?,?,?)",
                account,uid,item.id(),step,item.revision(),now()+(step.equals("OPEN")?900:300));
    }
    private static final Pattern TOPIC=Pattern.compile("^(?:nguoi yeu |ban than |vo toi |chong toi |toi hay |minh hay |minh thuong |toi thich |minh thich |bao gio toi |khi nao toi |gio lam viec |hom nay toi |tuan nay |thang nay toi |xem quy |tien do quy |gop them |da tap |toi da |toi lam viec |toi thuong |toi muon mua |sinh nhat |/sotay|so tay ca nhan|xem muc|xoa muc ca nhan|bo nho|ban nho|ban dang nho|danh ba|lien he|danh sach|du an|hoa don|cac khoan co dinh|muc tieu|cac quy|tien do|thong ke thoi quen|thoi quen|tai lieu|bao cao tai chinh|phan tich tai chinh|tim tai lieu|sinh nhat|con bao lau|bao gio den|may ngay nua|mo du an|nho giup|hay nho|ghi nho rang|them lien he|tao du an|them viec|them cong viec|viec |them hoa don|moi thang|da |toi da |minh da |dong xong|tao muc tieu|toi muon|theo doi thoi quen|them thoi quen|danh dau thoi quen|hom nay da |hom nay xong|con viec|dong y|ok|xac nhan|huy|thoi|khong|cap nhat bo nho|quen thong tin).*");

    @Override
    public String handle(long uid,long account,String source,String raw) {
        if(raw.isBlank() || raw.contains("\n")) {clear(account);return null;}
        String text=TextNormalizer.nfc(raw).strip().replaceAll("\\s+"," ");
        String f=ChatLanguage.fold(text).replaceFirst("[.!?]+$","").strip();
        if(f.matches("^(?:tao muc tieu|them hoa don|moi thang ngay|toi muon mua|muc tieu|them thoi quen|tao du an|them viec|theo doi thoi quen) .*") &&
                (text.contains("?") || ChatLanguage.negative(text))) return "Chưa lưu. Hãy gửi một yêu cầu rõ ràng để tạo mục.";
        if(!TOPIC.matcher(f).matches() && !f.matches("/taichinh|du bao ngan sach|canh bao ngan sach") && !f.contains(" cua ") && !f.contains(" quy ")
                && !f.contains(" thich ") && !f.contains(" tang ") && !COMPARE.matcher(f).matches()
                && !PERSONAL_EDIT.matcher(f).matches() && !PERSONAL_DELETE.matcher(f).matches()) {
            clear(account);
            return null;
        }
        try {
            return tx.execute(status->{
                guard.lockRow(uid);
                if(source!=null) {
                    var cache=db.queryForList("select answer_enc from personal_receipt where account_id=? and source_id=? and expires>?",
                            String.class,account,source,now());
                    if(!cache.isEmpty()) return crypto.decryptText(cache.getFirst());
                }
                var contexts=db.query("select item_id,step,revision,expires from personal_context where account_id=? and user_id=?",
                        (r,i)->new Focus(r.getLong(1),r.getString(2),r.getLong(3),r.getLong(4)),account,uid);
                Focus ctx=contexts.isEmpty()?null:contexts.getFirst();
                if(ctx!=null) clear(account);
                String result=route(uid,account,text,f,ctx);
                if(result==null) return null;
                if(result.length()>3700) result=result.substring(0,3650)+"\n… Xem đầy đủ trên web.";
                if(source!=null) db.update("insert into personal_receipt(account_id,source_id,answer_enc,expires) values(?,?,?,?)",
                        account,source,crypto.encryptText(result),now()+604800);
                return result;
            });
        } catch(ApiException ex) {clear(account);return ex.getMessage();}
        catch(IllegalArgumentException|DateTimeException|ArithmeticException ex) {clear(account);return "Kiểm tra lại ngày, số tiền hoặc mã mục. Chưa lưu.";}
    }

    private long amount(String text) {
        var m=MONEY.matcher(ChatLanguage.fold(normalizeMoney(text)));
        if(!m.matches() || m.group(2)==null && !m.group(1).matches("[1-9]\\d{3,7}")) throw new IllegalArgumentException();
        long n=parseAmount(m.group(1),m.group(2));
        if(n<=0 || n>999999999999L) throw new IllegalArgumentException();
        return n;
    }
    private Item find(long uid,String kind,String title) {
        var list=book.view(uid).items().stream().filter(i->i.kind().equals(kind) &&
                (("#"+i.id()).equals(title) || ChatLanguage.fold(i.title()).equals(ChatLanguage.fold(title)))).toList();
        if(list.size()>1) throw ApiException.badRequest("Trùng tên. Hãy chọn theo mã # trên web.");
        return list.isEmpty()?null:list.getFirst();
    }
    private String describe(Item i,LocalDate date) {
        String base="#"+i.id()+" · "+i.title();
        return base+switch(i.kind()) {
            case "HABIT" -> " · "+i.days()+" ngày tháng này · chuỗi "+i.streak()+" ngày"+(i.logged()?" · Hôm nay đã xong":"");
            case "GOAL" -> {
                long months=i.due()==null?1:Math.max(1,ChronoUnit.MONTHS.between(YearMonth.from(date),YearMonth.from(i.due())));
                long left=i.amount()-i.progress();
                yield " · "+money(i.progress())+" / "+money(i.amount())+" · Còn "+money(left)+
                        (i.due()==null?"":" · Hạn "+DAY.format(i.due())+" · "+money((left+months-1)/months)+"/tháng");
            }
            case "BILL" -> " · "+money(i.amount())+" · "+DAY.format(i.due())+(i.logged()?" · Đã đóng":date.isAfter(i.due())?" · Quá hạn":" · Chưa đóng");
            case "TASK" -> " · "+switch(i.stage()){case "DONE"->"Đã xong";case "DOING"->"Đang làm";default->"Chờ làm";}+
                    (i.due()==null?"":" · "+DAY.format(i.due()));
            case "CONTACT" -> " · "+i.detail()+(i.due()==null?"":" · Sinh nhật "+DAY.format(i.due())+" · Còn "+ChronoUnit.DAYS.between(date,i.due())+" ngày");
            case "DOCUMENT" -> " · "+i.detail().substring(0,Math.min(i.detail().length(),400));
            default -> i.detail().isBlank()?"":" · "+i.detail();
        };
    }

    private String saved(long uid,long account,Input input,Long old) {
        Item item=book.save(uid,old,input);
        focus(uid,account,item,"OPEN");
        return "Đã lưu "+describe(item,book.today(uid));
    }
    private String list(List<Item> items,LocalDate date) {
        if(items.isEmpty()) return "Chưa có mục phù hợp.";
        return String.join("\n",items.stream().limit(40).map(i->describe(i,date)).toList());
    }
    private String pending(long uid,long account,Item item,String action,long value) {
        if(action.equals("PAY") && item.logged()) return "Hóa đơn này đã đóng trong tháng.";
        focus(uid,account,item,action.equals("ADD")||action.equals("WITHDRAW")?(action.equals("ADD")?"+":"-")+value:action);
        String detail=switch(action) {
            case "PAY" -> "Ghi chi từ ví mặc định cho kỳ "+MONTH.format(book.today(uid))+" · "+money(item.amount());
            case "ADD" -> "Góp "+money(value)+" (chỉ theo dõi mục tiêu)";
            case "WITHDRAW" -> "Rút "+money(value)+" khỏi tiến độ mục tiêu";
            case "DONE" -> "Đánh dấu hoàn thành";
            default -> "Xóa mục và lịch sử của mục này";
        };
        return detail+" · "+item.title()+"? Chưa ghi. Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
    }

    private static final Pattern PERSONAL_DELETE = Pattern.compile(
            "(?:xoa (?:muc nay|muc vua tao|muc vua luu|cai vua roi|muc do|muc ca nhan nay)(?: di)?|cai vua roi huy di)");
    private static final Pattern PERSONAL_EDIT = Pattern.compile(
            "^(sua|doi ten|chinh sua) (?:lai )?(?:muc nay|muc vua tao|muc vua luu|muc do|bo nho nay|cai vua roi) (?:thanh|sang) (.+)$");
    private static final Pattern COMPARE = Pattern.compile(
            "thang nay (?:(?:toi|t|minh|tui) )?(?:tieu|chi|xai) (?:nhieu|it) hon thang truoc (?:bn|bnh|bao nhieu)");
    private static final Pattern GIFT = Pattern.compile(
            "^(?:sap toi )?(?:(?:toi|minh) )?(?:nen )?(?:mua gi tang|tang qua gi cho|mua qua gi cho|goi y qua tang) (.+)$");
    private static final Pattern LIKE = Pattern.compile("^([\\p{L} ]{1,60}?) (?:rat )?thich (.+)$");
    private static final String RELATION = "nguoi yeu|ban than|vo|chong";
    private static final String PREF = "Sở thích của ";

    private String person(long uid, String key, Focus ctx) {
        key = ChatLanguage.fold(key).replaceFirst("^cua ", "").replaceFirst(" (?:toi|minh)$","");
        if (key.matches("co ay|anh ay|ban ay|nguoi ay|em ay")) {
            if (ctx == null) return null;
            Item item = book.get(uid, ctx.id);
            if (item.revision() != ctx.version) return null;
            if (item.kind().equals("CONTACT")) return item.title();
            if (!item.kind().equals("MEMORY")) return null;
            if (item.title().startsWith(PREF)) return item.title().substring(PREF.length());
            return ChatLanguage.fold(item.title()).matches(RELATION) ? item.detail() : null;
        }
        if (key.matches(RELATION)) {
            Item relation = find(uid,"MEMORY",key);
            return relation == null ? null : relation.detail();
        }
        Item contact = find(uid,"CONTACT",key);
        if (contact != null) return contact.title();
        for (var item : book.view(uid).items()) {
            if (item.kind().equals("MEMORY") && ChatLanguage.fold(item.title()).matches(RELATION)
                    && ChatLanguage.fold(item.detail()).equals(key)) return item.detail();
        }
        return null;
    }

    private String route(long uid,long account,String text,String f,Focus ctx) {
        boolean question=text.contains("?");
        if (f.matches("/taichinh|du bao ngan sach|canh bao ngan sach")) return book.analysis(uid);
        if (ctx != null && ctx.step.equals("DELETE") && f.equals("xac nhan xoa") && !question) {
            if (ctx.expires <= now()) return "Yêu cầu đã hết hạn. Chưa xóa gì.";
            book.remove(uid,ctx.id,ctx.version);
            return "Đã xóa mục #" + ctx.id;
        }
        if(ctx!=null && !ctx.step.equals("OPEN") && !question && f.matches("dong y|xac nhan|ok|huy|thoi|khong")) {
            if(f.matches("huy|thoi|khong")) return "Đã hủy, không thay đổi dữ liệu.";
            if(ctx.expires<=now()) return "Yêu cầu đã hết hạn. Chưa ghi.";
            if(ctx.step.equals("DELETE")) {book.remove(uid,ctx.id,ctx.version);return "Đã xóa mục #"+ctx.id;}
            long value=ctx.step.matches("[+-]\\d+")?Long.parseLong(ctx.step):0;
            Item item=book.change(uid,ctx.id,ctx.version,value>0?"ADD":value<0?"WITHDRAW":ctx.step,Math.abs(value));
            focus(uid,account,item,"OPEN");
            return "Đã cập nhật "+describe(item,book.today(uid));
        }
        if(ctx!=null && (!ctx.step.equals("OPEN") || ctx.expires<=now())) ctx=null;
        var edit = PERSONAL_EDIT.matcher(f);
        if (ctx != null && (PERSONAL_DELETE.matcher(f).matches() || edit.matches())) {
            if (question || ChatLanguage.sensitive(text)) return "Chưa thay đổi gì. Hãy mở lại mục cần sửa.";
            Item item = book.get(uid,ctx.id);
            if (item.revision() != ctx.version) return "Mục đã thay đổi. Hãy xem lại trước khi tiếp tục.";
            if (!edit.matches()) return pending(uid,account,item,"DELETE",0);
            boolean rename = edit.group(1).equals("doi ten");
            if (rename ? !Set.of("TASK","PROJECT","GOAL","HABIT","BILL").contains(item.kind())
                       : !item.kind().equals("MEMORY"))
                return "Chưa sửa. Dùng “đổi tên mục này thành …” cho dự án, việc, quỹ, thói quen hoặc hóa đơn. Sửa chi tiết trên web.";
            if (ChatLanguage.negative(text) || f.matches(".*\\b(?:duoc khong|duoc ko|duoc k|hay khong|hay la)\\b.*"))
                return "Chưa sửa. Hãy gửi lại khi bạn chắc chắn.";
            String value = text.substring(edit.start(2),edit.end(2));
            return saved(uid,account,new Input(item.kind(),rename ? value : item.title(),rename ? item.detail() : value,
                    item.due(),item.parent(),item.blockedBy(),item.priority(),item.amount(),item.cycleDay(),item.revision()),item.id());
        }
        if(f.equals("/sotay") || f.equals("so tay ca nhan")) return HELP+"\n• Ảnh kèm /ocr · Voice tiếng Việt tối đa 30 giây · Tệp tối đa 1,8 MB";
        if(f.startsWith("/") || f.matches("^(ghi:|ghi chu |luu |note:|hoc:|nhac |dat lich |hen gio ).*")) return null;
        if(f.matches("xem muc #\\d{1,18}|xoa muc ca nhan #\\d{1,18}")) {
            Item item=book.get(uid,Long.parseLong(f.substring(f.indexOf('#')+1)));
            if(f.startsWith("xoa") && !question) return pending(uid,account,item,"DELETE",0);
            focus(uid,account,item,"OPEN");
            return describe(item,book.today(uid));
        }
        String kind=switch(f) {
            case "ban nho gi ve toi","ban dang nho nhung gi ve toi","bo nho cua toi","xem bo nho"->"MEMORY";
            case "danh ba","danh sach sinh nhat","lien he cua toi"->"CONTACT";
            case "du an cua toi","danh sach du an"->"PROJECT";
            case "hoa don thang nay","cac khoan co dinh","hoa don dinh ky"->"BILL";
            case "muc tieu cua toi","cac quy tiet kiem","tien do tiet kiem"->"GOAL";
            case "thong ke thoi quen","thoi quen cua toi","danh sach thoi quen"->"HABIT";
            case "tai lieu cua toi","danh sach tai lieu"->"DOCUMENT";
            default->null;
        };
        if(kind!=null) {
            var v=book.view(uid);
            return list(v.items().stream().filter(i->i.kind().equals(kind)).toList(),v.today());
        }
        if (COMPARE.matcher(f).matches()) {
            var stats = book.view(uid).stats();
            long diff = stats.expense() - stats.previousExpense();
            return "Tháng này chi " + money(stats.expense()) + (diff == 0 ? ", bằng" :
                    (diff > 0 ? ", nhiều hơn " : ", ít hơn ") + money(Math.abs(diff)) + " so với")
                    + " cùng kỳ tháng trước (" + money(stats.previousExpense()) + ").";
        }
        if(f.equals("bao cao tai chinh") || f.equals("phan tich tai chinh thang nay")) {
            var stats=book.view(uid).stats();
            return "Tháng này · Thu "+money(stats.income())+" · Chi "+money(stats.expense())+
                    "\nCùng kỳ tháng trước "+money(stats.previousExpense())+" · Dự báo chi cuối tháng theo bình quân ngày "+money(stats.forecast())+
                    "\nChi cố định "+money(stats.fixed())+" · Chưa đóng "+money(stats.unpaid())+
                    "\nĐã tích lũy trong các mục tiêu "+money(stats.saved())+
                    (stats.largest()>0?"\nKhoản chi gốc lớn nhất · "+stats.largestLabel()+" · "+money(stats.largest()):"");
        }
        if(f.startsWith("tim tai lieu ")) { 
            var v=book.view(uid);
            return list(v.items().stream().filter(i->i.kind().equals("DOCUMENT"))
                    .filter(i->ChatLanguage.fold(i.title()+" "+book.get(uid,i.id()).detail()).contains(f.substring(13))).toList(),v.today());
        }
        if(f.matches("(?:bao gio|khi nao) toi (?:duoc )?nhan luong|gio lam viec (?:cua toi )?(?:la gi|the nao)")) {
            boolean salary=f.contains("luong");
            Item stored=find(uid,"MEMORY",salary?"Ngày nhận lương":"Giờ làm việc");
            if(stored==null) return "Chưa có thông tin này trong bộ nhớ.";
            if(salary && stored.detail().matches("[1-9]|[12][0-9]|3[01]")) {
                int day=Integer.parseInt(stored.detail());
                var date=book.today(uid);
                var month=YearMonth.from(date);
                var next=month.atDay(Math.min(day,month.lengthOfMonth()));
                if(next.isBefore(date)) {
                    month=month.plusMonths(1);
                    next=month.atDay(Math.min(day,month.lengthOfMonth()));
                }
                return "Dự kiến nhận lương "+DAY.format(next)+" theo ngày bạn đã lưu.";
            }
            return describe(stored,book.today(uid));
        }
        if(f.matches("(?:toi|minh) (?:hay |thuong )(?:uong|an) gi")) {
            var item=find(uid,"MEMORY","Sở thích");
            if(item!=null) return describe(item,book.today(uid));
        }
        if(f.matches("(?:xem|tien do) quy .+")) {
            var goal=find(uid,"GOAL",f.replaceFirst("^(?:xem|tien do) quy ",""));
            if(goal==null) return "Chưa có mục tiêu này.";
            focus(uid,account,goal,"OPEN");
            return describe(goal,book.today(uid));
        }
        if(ctx!=null && f.startsWith("gop them ") && !question) {
            Item current=book.get(uid,ctx.id);
            if(current.kind().equals("GOAL")) return pending(uid,account,current,"ADD",amount(f.substring(9)));
        }
        if(f.startsWith("tuan nay ") && f.matches(".*(?:may hom|may ngay|bao nhieu ngay)$")) {
            LocalDate today=book.today(uid),monday=today.minusDays(today.getDayOfWeek().getValue()-1);
            var habits=book.view(uid).items().stream().filter(i->i.kind().equals("HABIT") && (" "+f+" ").contains(" "+ChatLanguage.fold(i.title())+" ")).toList();
            if(habits.size()!=1) return "Ghi rõ tên thói quen cần xem.";
            var h=habits.getFirst();
            LocalDate start=h.created().isAfter(monday)?h.created():monday;
            long completed=db.queryForObject("select count(*) from personal_event where item_id=? and event_day between ? and ?",Long.class,h.id(),start,today);
            return h.title()+" · Tuần này đã thực hiện "+completed+" ngày, chưa đánh dấu "+(ChronoUnit.DAYS.between(start,today)+1-completed)+" ngày (kể cả hôm nay).";
        }
        var gift = GIFT.matcher(f);
        var like = LIKE.matcher(f);
        if (gift.matches() || like.matches() && !like.group(1).matches("toi|minh|toi hay|minh hay|toi thuong|minh thuong")
                && !f.contains(" thich cua ")
                && !f.matches("^(?:nho giup|hay nho|ghi nho|them lien he|cap nhat bo nho|quen thong tin|tao|them) .*")) {
            String key = gift.matches() ? gift.group(1) : like.group(1);
            String name = person(uid,key,ctx);
            if (name == null) {
                if (gift.matches() || key.matches("co ay|anh ay|ban ay|em ay|nguoi ay"))
                    return "Bạn đang nói đến ai? Hãy ghi rõ tên hoặc thêm liên hệ trước.";
                return null;
            }
            Item preference = find(uid,"MEMORY",PREF + name);
            if (gift.matches() || like.group(2).matches("gi|nhung gi|cai gi")) {
                Item contact = find(uid,"CONTACT",name);
                if (preference == null) return "Mình chưa biết sở thích của " + name + ".";
                focus(uid,account,preference,"OPEN");
                String answer = name + " thích " + preference.detail() + ".";
                if (gift.matches()) answer += " Bạn có thể chọn quà liên quan đến " + preference.detail() + ".";
                if (contact != null && contact.due() != null) {
                    answer += " Sinh nhật " + name + " ngày " + DAY.format(contact.due()) + ".";
                    if (gift.matches() && contact.due().isAfter(book.today(uid).plusDays(2))) {
                        var date = contact.due().minusDays(2);
                        answer += "\nĐể nhắc trước 2 ngày, nhắn “nhắc 9h " + date.getDayOfMonth()
                                + "/" + date.getMonthValue() + " mua quà cho " + name + "”.";
                    }
                }
                return answer;
            }
            if (question || ChatLanguage.sensitive(text) || MoneyIntent.money(f) || ChatLanguage.negative(text)
                    || f.matches(".*\\b(?:neu|chua|khong|co le|hinh nhu|khum|ko)\\b.*")) return null;
            if (preference != null) return "Đã có sở thích. Để sửa, nhắn “cập nhật bộ nhớ " + PREF + name + " thành …”.";
            return saved(uid,account,new Input("MEMORY",PREF + name,text.substring(like.start(2),like.end(2)),
                    null,null,null,null,null,null,null),null);
        }
        var recall=Pattern.compile("^(?:(?:con bao lau den|bao gio den|may ngay nua den) )?sinh nhat (.+?)(?: la ngay nao| khi nao| ngay nao| con bao nhieu ngay)?$").matcher(f);
        if(recall.matches() && !f.matches(".*\\d/\\d.*")) {
            String name = person(uid,recall.group(1),ctx);
            var item = name == null ? null : find(uid,"CONTACT",name);
            if (item != null) focus(uid,account,item,"OPEN");
            return item==null?"Chưa có ngày sinh nhật này.":describe(item,book.today(uid));
        }
        if(f.matches("(?:toi|minh) (?:hay |thuong )?thich (?:gi|uong gi|an gi)|(?:nguoi yeu|ban than|vo|chong) toi (?:ten )?la ai|(?:nguoi yeu|ban than|vo|chong) toi ten gi")) {
            String key=f.contains("thich")?"Sở thích":f.split(" toi ")[0];
            var item=find(uid,"MEMORY",key);
            if (item != null) focus(uid,account,item,"OPEN");
            return item==null?"Mình chưa có thông tin này.":describe(item,book.today(uid));
        }
        var lookup=Pattern.compile("^(.+?) cua (?:toi|minh) (?:la gi|la ai|the nao)$").matcher(f);
        if(lookup.matches()) {
            var item=find(uid,"MEMORY",lookup.group(1));
            if(item!=null) return describe(item,book.today(uid));
        }
        var project=Pattern.compile("^(?:tien do du an|mo du an|du an) (.+?)(?: duoc bao nhieu phan tram roi| den dau roi)?$").matcher(f);
        if(project.matches() || ctx!=null && f.matches("tien do|tien do sao roi|du an duoc bao nhieu phan tram roi|con viec nao")) {
            Item root=project.matches() && !f.equals("du an duoc bao nhieu phan tram roi")?find(uid,"PROJECT",project.group(1)):ctx==null?null:book.get(uid,ctx.id);
            if(root!=null && root.kind().equals("TASK")) root=book.get(uid,root.parent());
            if(root==null || !root.kind().equals("PROJECT")) return "Chọn dự án bằng “mở dự án Website”.";
            var tasks=tasks(uid,root.id());
            long done=tasks.stream().filter(i->i.stage().equals("DONE")).count();
            focus(uid,account,root,"OPEN");
            return root.title()+" · "+done+"/"+tasks.size()+" · "+(tasks.isEmpty()?0:Math.round(done*100.0/tasks.size()))+"%\n"+list(tasks,book.today(uid));
        }
        if(question || f.matches(".*\\b(?:khong|chua|dung ghi|khum|neu|du dinh|du kien)\\b.*")) return null;
        var fact=Pattern.compile("^(?:(nguoi yeu|ban than|vo|chong) toi ten (?:la )?|(?:toi|minh) (thich) |toi (lam viec) tu |toi thuong (nhan luong) ngay )(.+)$").matcher(f);
        if(fact.matches() && !ChatLanguage.sensitive(text) && !MoneyIntent.money(f) && !f.matches(".*\\b(?:nay|no|do)(?: .*)?")) {
            String label=fact.group(1)!=null?text.substring(0,fact.end(1)):fact.group(2)!=null?"Sở thích":fact.group(3)!=null?"Giờ làm việc":"Ngày nhận lương";
            var existing=find(uid,"MEMORY",label);
            if(existing!=null) return "Đã có mục "+label+". Để sửa, nhắn “cập nhật bộ nhớ "+label+" thành …”.";
            return saved(uid,account,new Input("MEMORY",label,text.substring(fact.start(5),fact.end(5)),null,null,null,null,null,null,null),null);
        }
        var changeMemory=Pattern.compile("^cap nhat bo nho (.+?) thanh (.+)$").matcher(f);
        if(changeMemory.matches()) {
            var old=find(uid,"MEMORY",changeMemory.group(1));
            if(old==null) return "Không có thông tin này trong bộ nhớ.";
            if(ChatLanguage.sensitive(text)) return "Không lưu thông tin bảo mật ở đây.";
            return saved(uid,account,new Input("MEMORY",old.title(),text.substring(changeMemory.start(2)),null,null,null,null,null,null,old.revision()),old.id());
        }
        if(f.startsWith("quen thong tin ")) {
            Item item=find(uid,"MEMORY",f.substring("quen thong tin ".length()));
            return item==null?"Không thấy thông tin này.":pending(uid,account,item,"DELETE",0);
        }
        var info=Pattern.compile("^(nho giup toi|hay nho|ghi nho rang|them lien he) (.+?) la (.+)$").matcher(f);
        if(info.matches()) {
            if(ChatLanguage.sensitive(text)) return "Không dùng bộ nhớ cá nhân để lưu mã bảo mật.";
            String type=info.group(1).equals("them lien he")? "CONTACT":"MEMORY";
            String name=text.substring(info.start(2),info.end(2));
            var old=find(uid,type,name);
            if(old!=null) return "Đã có mục #"+old.id()+". Hãy sửa trên web để tránh ghi đè.";
            return saved(uid,account,new Input(type,name,text.substring(info.start(3)),null,null,null,null,null,null,null),null);
        }
        var birthday=Pattern.compile("^sinh nhat (.+?) (?:la |ngay )?(\\d{1,2})/(\\d{1,2})(?:/\\d{4})?$").matcher(f);
        if(birthday.matches()) {
            String who=text.substring(birthday.start(1),birthday.end(1));
            String resolved = person(uid,who,ctx);
            if (resolved != null) who = resolved;
            else if (birthday.group(1).matches("(?:cua )?(?:co ay|anh ay|ban ay|nguoi ay|em ay|(?:" + RELATION + ")(?: toi)?)"))
                return "Bạn muốn lưu sinh nhật của ai? Hãy ghi rõ tên.";
            var old=find(uid,"CONTACT",who);
            var day=LocalDate.of(2000,Integer.parseInt(birthday.group(3)),Integer.parseInt(birthday.group(2)));
            if(old!=null && old.due()!=null) return "Đã lưu "+describe(old,book.today(uid))+". Sửa ngày trên web nếu cần.";
            return saved(uid,account,new Input("CONTACT",who,old==null?"":old.detail(),day,null,null,null,null,null,old==null?null:old.revision()),old==null?null:old.id());
        }
        var listed=Pattern.compile("^tao du an (.+?) (?:gom|co cac viec|voi cac viec)(?: cac viec| viec)? (.+)$").matcher(f);
        if(listed.matches() && (text.equals(ChatLanguage.fold(text)) || text.matches("(?iuU).* (?:gồm|các việc) .*"))) {
            String title=text.substring(listed.start(1),listed.end(1));
            var works=java.util.Arrays.stream(text.substring(listed.start(2)).split("(?iuU),| và ")).map(String::strip).filter(w->!w.isEmpty()).toList();
            if(works.size()>20) return "Mỗi lần tạo tối đa 20 việc. Bạn chia nhỏ giúp mình. Chưa lưu.";
            if(find(uid,"PROJECT",title)!=null) return "Đã có dự án "+title+". Nhắn “mở dự án "+title+"” rồi “thêm việc …”. Chưa lưu.";
            String done=saved(uid,account,new Input("PROJECT",title,"",null,null,null,null,null,null,null),null);
            var root=find(uid,"PROJECT",title);
            if(root==null) return done;
            for(String work:works) saved(uid,account,new Input("TASK",work,"",null,root.id(),null,2,null,null,null),null);
            focus(uid,account,root,"OPEN");
            return "Đã tạo dự án "+title+" với "+works.size()+" việc\n"+list(tasks(uid,root.id()),book.today(uid));
        }
        if(f.startsWith("tao du an ")) return saved(uid,account,new Input("PROJECT",text.substring("tao du an ".length()),"",null,null,null,null,null,null,null),null);
        if(f.startsWith("them viec ") || f.startsWith("them cong viec ")) {
            if(ctx==null) return "Hãy mở dự án trước, ví dụ “mở dự án Website”.";
            var current=book.get(uid,ctx.id);
            Long parent=current.kind().equals("PROJECT")?Long.valueOf(current.id()):current.parent();
            if(parent==null) return "Hãy mở dự án trước khi thêm việc.";
            String title=text.substring(f.startsWith("them viec ")?10:15);
            LocalDate date=null;
            int at=ChatLanguage.fold(title).lastIndexOf(" han ");
            if(at>=0) {
                var parsed=parser.parse(title.substring(at+5)+" 9h công việc",book.localTime(uid));
                if(!parsed.ok()) return "Chưa rõ hạn. Ví dụ “thêm việc làm API hạn mai”.";
                date=parsed.eventAt().toLocalDate();
                title=title.substring(0,at);
            }
            return saved(uid,account,new Input("TASK",title,"",date,parent,null,2,null,null,null),null);
        }
        var complete=Pattern.compile("^viec (?:thu )?(dau tien|nhat|hai|ba|[1-9][0-9]?) (?:da )?xong(?: roi)?$").matcher(f);
        if(ctx!=null && complete.matches()) {
            var current=book.get(uid,ctx.id);
            Long parent=current.kind().equals("PROJECT")?Long.valueOf(current.id()):current.parent();
            if(parent==null) return "Mở dự án trước nhé.";
            int index=switch(complete.group(1)){case "dau tien","nhat"->1;case "hai"->2;case "ba"->3;default->Integer.parseInt(complete.group(1));};
            var tasks=tasks(uid,parent);
            if(tasks.size()<index) return "Dự án không có việc ở vị trí đó.";
            var task=tasks.get(index-1);
            return pending(uid,account,task,"DONE",0);
        }
        var monthly=Pattern.compile("^moi thang ngay (\\d{1,2}) (?:toi |minh )?(?:dong |tra )?(.+?) (\\d[\\d.,]* *(?:k|tr|trieu|d|dong|ngan|nghin))$").matcher(f);
        if(monthly.matches()) return saved(uid,account,new Input("BILL",text.substring(monthly.start(2),monthly.end(2)),"",null,null,null,null,amount(monthly.group(3)),Integer.valueOf(monthly.group(1)),null),null);
        var bill=Pattern.compile("^(?:them hoa don |moi thang )(.*?) (\\d[\\d.,]* *(?:k|tr|trieu|d|dong|ngan|nghin)) (?:vao )?ngay (\\d{1,2})$").matcher(f);
        if(bill.matches()) return saved(uid,account,new Input("BILL",text.substring(bill.start(1),bill.end(1)),"",null,null,null,null,amount(bill.group(2)),Integer.valueOf(bill.group(3)),null),null);
        var pay=Pattern.compile("^(?:toi |minh )?(?:da dong |da thanh toan |dong xong )(.+?)(?: roi)?$").matcher(f);
        if(pay.matches()) {
            var item=find(uid,"BILL",pay.group(1));
            if(item!=null) return pending(uid,account,item,"PAY",0);
        }
        if(f.matches("^(?:them hoa don|moi thang ngay|tao muc tieu|muc tieu) .*") && !f.contains(" trong ") && !f.contains("nhac"))
            return "Chưa lưu. Ví dụ “thêm hóa đơn tiền mạng 250k ngày 15” hoặc “mục tiêu xe máy 30tr trong 6 tháng”.";
        var goal=Pattern.compile("^(?:tao muc tieu |muc tieu |toi muon tiet kiem mua |toi muon mua )(.+?) (\\d[\\d.,]* *(?:k|tr|trieu|d|dong|ngan|nghin)) trong ([1-9]\\d?) thang$").matcher(f);
        if(goal.matches()) return saved(uid,account,new Input("GOAL",text.substring(goal.start(1),goal.end(1)),"",
                book.today(uid).plusMonths(Integer.parseInt(goal.group(3))),null,null,null,amount(goal.group(2)),null,null),null);
        var contribution=Pattern.compile("^(?:toi |minh )?(?:vua )?(gop|bo them|rut) (.+?) (?:vao|khoi|tu) quy (.+)$").matcher(f);
        if(contribution.matches()) {
            Item goalItem=find(uid,"GOAL",contribution.group(3));
            if(goalItem==null) return "Không thấy quỹ này. Chưa ghi tiền.";
            return pending(uid,account,goalItem,contribution.group(1).equals("rut")?"WITHDRAW":"ADD",amount(contribution.group(2)));
        }
        var habit=Pattern.compile("^(?:theo doi thoi quen|them thoi quen) (.+?)(?: luc (\\d{1,2})h)?$").matcher(f);
        if(habit.matches()) return saved(uid,account,new Input("HABIT",text.substring(habit.start(1),habit.end(1)),"",null,null,null,null,null,habit.group(2)==null?null:Integer.valueOf(habit.group(2)),null),null);
        var log=Pattern.compile("^(?:hom nay toi da |hom nay da |toi da |da |danh dau thoi quen )(.+?)(?: xong| roi)?$").matcher(f);
        if(log.matches() && !MoneyIntent.money(f) || ctx!=null && f.equals("hom nay xong roi")) {
            Item item=ctx!=null && f.equals("hom nay xong roi")?book.get(uid,ctx.id):find(uid,"HABIT",log.group(1));
            if(item!=null && item.kind().equals("HABIT")) {
                var done=book.change(uid,item.id(),item.revision(),"LOG",0);
                focus(uid,account,done,"OPEN");
                return describe(done,book.today(uid));
            }
        }
        return null;
    }

    private List<Item> tasks(long uid,long parent) {
        return book.view(uid).items().stream().filter(i->Objects.equals(i.parent(),parent)).sorted(Comparator.comparingLong(Item::id)).toList();
    }
}
