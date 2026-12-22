package vn.botnhacviec.budget.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.expense.constants.ExpenseCategory;
import vn.botnhacviec.expense.service.ExpenseEntryEditService;
import vn.botnhacviec.expense.service.FinanceContextService.Pending;
import vn.botnhacviec.expense.service.FinanceContextService.State;
import vn.botnhacviec.expense.utils.MoneyIntent;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

import static vn.botnhacviec.expense.utils.SpendingText.*;

@Service
public class BudgetServiceImpl implements BudgetService {
    private static final String ALL="Tất cả";
    private static final List<String> CATEGORIES=ExpenseCategory.GROUPS;
    private static final Pattern RULE=Pattern.compile("^(?:lan nao |tu nay )?(.+?) (?:cung xep|xep vao|thuoc nhom|luon la) (.+)$");
    private static final Pattern LIMIT=Pattern.compile("^(?:dat |doi |cap nhat )?(?:ngan sach|han muc)(?: (.*))?$");
    private static final String STALE="Hạn mức hoặc quy tắc đã thay đổi. Hãy kiểm tra lại.";
    private final JdbcTemplate db;
    private final CryptoService crypto;
    private final ExpenseEntryEditService actions;

    public BudgetServiceImpl(JdbcTemplate db,CryptoService crypto,ExpenseEntryEditService actions) {
        this.db=db;
        this.crypto=crypto;
        this.actions=actions;
    }

    private List<Rule> rules(long uid) {
        return db.query("select id,phrase_enc,category,revision from finance_rule where user_id=? order by id desc",
                (rs,i)->new Rule(rs.getLong(1),crypto.decryptText(rs.getString(2)),rs.getString(3),rs.getLong(4)),uid);
    }

    @Override
    public String category(long uid,String label) {
        String normalized=" "+ChatLanguage.fold(label).replaceAll("[^a-z0-9]+"," ").strip()+" ";
        return rules(uid).stream().filter(r->normalized.contains(" "+ChatLanguage.fold(r.phrase())+" "))
                .max(Comparator.comparingInt(r->r.phrase().length())).map(Rule::category).orElse(null);
    }

    @Override
    public void setLimit(long uid,LocalDate today,String category,long value,long expectedId) {
        var month=today.withDayOfMonth(1);
        if(!ALL.equals(category) && !CATEGORIES.contains(category) || value<0 || value>999999999999L)
            throw new ApiException(422,"Danh mục hoặc số tiền không hợp lệ.");
        long last=limits(uid,today).stream().filter(l->l.category().equals(category)).mapToLong(Limit::id).findFirst().orElse(0);
        if(expectedId!=last) throw new ApiException(409,STALE);
        if(value==0) {
            db.update("delete from finance_budget where user_id=? and month_start=? and category=?",uid,month,category);
            return;
        }
        db.update("insert into finance_budget(user_id,month_start,category,amount) values(?,?,?,?)",uid,month,category,value);
    }

    private String categoryName(String raw) {
        if(raw.isBlank() || raw.matches("tat ca|tong|chi tieu|chung")) return ALL;
        return CATEGORIES.stream().filter(c->ChatLanguage.fold(c).equals(raw)).findFirst().orElse(null);
    }

    private Map<String,Long> spending(long uid,LocalDate first) {
        var sums=new HashMap<String,Long>();
        var parts=actions.parts(uid);
        db.query("select id,label_enc,amount,category_override,refund_of from spending_entry where user_id=? and is_income=false and spent_on>=? and spent_on<?",
                rs->{
                    long amount=rs.getLong(3)*(rs.getObject(5)==null?1:-1);
                    sums.merge(ALL,amount,Math::addExact);
                    var items=parts.get(rs.getLong(1));
                    if(items==null) {
                        String category=rs.getString(4);
                        if(category==null) category=MoneyIntent.category(crypto.decryptText(rs.getString(2)),false);
                        sums.merge(category,amount,Math::addExact);
                    } else for(var part:items) sums.merge(part.category(),part.amount(),Math::addExact);
                },uid,first,first.plusMonths(1));
        return sums;
    }

    @Override
    public List<Limit> limits(long uid,LocalDate date) {
        LocalDate first=date.withDayOfMonth(1);
        var limits=db.query("select id,category,amount,revision from finance_budget where user_id=? and month_start=? order by id desc",
                (rs,i)->new Limit(rs.getLong(1),rs.getString(2),rs.getLong(3),0,rs.getLong(4)),uid,first);
        if(limits.isEmpty()) return List.of();
        var spent=spending(uid,first);
        Map<String,Limit> active=new LinkedHashMap<>();
        for(var l:limits) active.putIfAbsent(l.category(),new Limit(l.id(),l.category(),l.amount(),spent.getOrDefault(l.category(),0L),l.revision()));
        return List.copyOf(active.values());
    }

    private static String describe(Limit l,long projected) {
        long left=l.amount()-l.spent()-projected;
        return l.category()+" · Đã chi "+money(l.spent())+" / "+money(l.amount())
                +(projected>0?" · Nếu chi thêm "+money(projected):"")+(left<0?" · Vượt ":" · Còn ")+money(Math.abs(left));
    }

    @Override
    public String outlook(long uid, LocalDate date, boolean alertsOnly) {
        var rows = new ArrayList<String>();
        for (var limit : limits(uid,date)) {
            long used = limit.spent();
            long cap = limit.amount();
            long estimate = Math.round((double)used / date.getDayOfMonth() * date.lengthOfMonth());
            String status = used > cap ? "🔴 Vượt " + money(used-cap)
                    : used == cap ? "🔴 Đã hết hạn mức"
                    : used >= cap-cap/5 ? "🟠 Đã dùng " + Math.round(100.0*used/cap) + "%"
                    : estimate > cap ? "🟡 Có thể vượt cuối tháng" : "";
            if (alertsOnly && status.isEmpty()) continue;
            StringBuilder line = new StringBuilder(limit.category()).append(" · ").append(money(used))
                    .append(" / ").append(money(cap));
            if (!status.isEmpty()) line.append(" · ").append(status);
            if (!alertsOnly || estimate > cap && used < cap)
                line.append(" · Dự báo ").append(money(estimate));
            if (used < cap) line.append(" · Còn ").append(money((cap-used)/(date.lengthOfMonth()-date.getDayOfMonth()+1)))
                    .append("/ngày từ hôm nay");
            rows.add(line.toString());
        }
        if (rows.isEmpty()) return alertsOnly ? "" : "Chưa đặt hạn mức. Thử “đặt ngân sách ăn uống 3tr tháng này”.";
        return "Ngân sách " + MONTH.format(date) + "\n" + String.join("\n",rows);
    }

    @Override
    public String warning(long uid,LocalDate date,String category) {
        StringBuilder result=new StringBuilder();
        for(var l:limits(uid,date)) {
            if((l.category().equals(ALL) || l.category().equals(category)) && l.spent()>=l.amount()-l.amount()/5)
                result.append("\nHạn mức ").append(MONTH.format(date)).append(" · ").append(describe(l,0));
        }
        return result.toString();
    }

    private static long amount(String text) {
        var match=MONEY.matcher(text);
        if(!match.matches()) return 0;
        try {
            long value=parseAmount(match.group(1),match.group(2));
            return value>0 && value<=999999999999L?value:0;
        } catch(ArithmeticException|IllegalArgumentException ex) { return 0; }
    }

    @Override
    public String handle(long uid,String text,LocalDate today,State s,Pending p,long now) {
        String f=ChatLanguage.fold(text).replaceFirst("[.!?]+$","").strip();
        boolean confirm=p!=null && f.matches("xac nhan|dong y|ok") && !text.contains("?");
        if(confirm && p.action().equals("BUDGET")) {
            if(today.withDayOfMonth(1).toEpochDay()!=p.revision()) return "Đã đổi tháng. Chưa lưu hạn mức.";
            long last=limits(uid,today).stream().filter(l->l.category().equals(p.text())).mapToLong(Limit::id).findFirst().orElse(0);
            if(last!=p.target()) return STALE;
            setLimit(uid,today,p.text(),p.amount(),p.target());
            s.debt(0);
            s.budget=p.text();
            if(p.amount()==0) return "Đã bỏ hạn mức "+p.text()+" tháng "+MONTH.format(today)+".";
            return "Đã lưu hạn mức tháng "+MONTH.format(today)+" · "+p.text()+" "+money(p.amount())+".";
        }
        if(confirm && p.action().equals("CATEGORY")) {
            String[] fields=p.text().split("\\|",2);
            var existing=rule(uid,fields[0]);
            if(existing==null && p.target()==0)
                db.update("insert into finance_rule(user_id,phrase_enc,category) values(?,?,?)",uid,crypto.encryptText(fields[0]),fields[1]);
            else if(existing==null || existing.id()!=p.target() || existing.revision()!=p.revision()) return STALE;
            else db.update("update finance_rule set category=?,revision=revision+1 where id=? and user_id=?",fields[1],p.target(),uid);
            return "Đã lưu quy tắc "+fields[0]+" → "+fields[1]+". Chỉ áp dụng cho khoản chi mới.";
        }
        if(confirm && p.action().equals("REMOVE_RULE")) {
            return db.update("delete from finance_rule where id=? and user_id=? and revision=?",p.target(),uid,p.revision())==1?
                    "Đã bỏ quy tắc. Các khoản cũ vẫn giữ danh mục.":STALE;
        }
        if(f.equals("quy tac chi tieu")) {
            var out=new StringBuilder("Quy tắc chi tiêu");
            for(var r:rules(uid)) out.append("\n#").append(r.id()).append(" · ").append(r.phrase()).append(" → ").append(r.category());
            return out.toString();
        }
        if(f.matches("bo quy tac #?[0-9]{1,18}") && !text.contains("?")) {
            long id=Long.parseLong(f.replaceAll("\\D",""));
            var selected=rules(uid).stream().filter(r->r.id()==id).findFirst();
            if(selected.isEmpty()) return "Không tìm thấy quy tắc của bạn.";
            s.ask("REMOVE_RULE",id,selected.get().revision(),0,"",now);
            return "Bỏ quy tắc "+selected.get().phrase()+"? Nhắn “đồng ý” hoặc “hủy”.";
        }
        var rule=RULE.matcher(f);
        if(rule.matches() && !text.contains("?")) {
            String phrase=text.substring(rule.start(1),rule.end(1));
            String category=categoryName(rule.group(2));
            if(category==null || ALL.equals(category) || !phrase.matches("[\\p{L}][\\p{L} ]{1,39}") ||
                    ChatLanguage.fold(phrase).matches(".*\\b(tra|no|thu|chi|huy|nhac|luong|xoa|sua|xac nhan|dong y)\\b.*"))
                return "Ví dụ “lần nào Grab cũng xếp Đi lại”. Không dùng từ khóa lệnh làm mẫu.";
            var existing=rule(uid,phrase);
            if(existing==null && rules(uid).size()>=50) return "Đã đủ 50 quy tắc. Nhắn “quy tắc chi tiêu” để kiểm tra.";
            s.ask("CATEGORY",existing==null?0:existing.id(),existing==null?0:existing.revision(),0,phrase+"|"+category,now);
            return "Khoản chi mới có cụm “"+phrase+"” sẽ vào "+category+". Nhắn “đồng ý” hoặc “hủy” trong 5 phút.";
        }

        long projected=0;
        String category=null;
        boolean previous=f.contains("thang truoc");
        LocalDate date=previous?today.minusMonths(1):today;
        if(f.matches("bo (?:ngan sach|han muc)(?: .*)?") && !text.contains("?")) {
            String key=categoryName(f.replaceFirst("^bo (?:ngan sach|han muc) *","").replaceFirst(" thang nay$",""));
            var chosen=limits(uid,today).stream().filter(l->l.category().equals(key)).findFirst();
            if(chosen.isEmpty()) return "Không thấy hạn mức cần bỏ trong tháng này.";
            s.ask("BUDGET",chosen.get().id(),today.withDayOfMonth(1).toEpochDay(),0,key,now);
            return "Bỏ hạn mức "+key+" tháng "+MONTH.format(today)+"? Nhắn “đồng ý” hoặc “hủy”.";
        }
        var limit=LIMIT.matcher(f);
        if(limit.matches()) {
            String rest=Objects.toString(limit.group(1),"").replaceAll("\\bthang (nay|truoc)\\b","").strip();
            var value=MONEY.matcher(rest);
            if(value.find()) {
                long n=amount(value.group());
                category=categoryName((rest.substring(0,value.start())+" "+rest.substring(value.end())).strip().replaceFirst(" (la|thanh)$",""));
                if(category==null || n==0 || previous || text.contains("?") || value.find())
                    return "Chưa lưu. Ví dụ “đặt ngân sách ăn uống 3tr tháng này”.";
                String key=category;
                long last=limits(uid,today).stream().filter(l->l.category().equals(key)).mapToLong(Limit::id).findFirst().orElse(0);
                s.ask("BUDGET",last,today.withDayOfMonth(1).toEpochDay(),n,category,now);
                return "Đặt hạn mức "+category+" tháng "+MONTH.format(today)+" là "+money(n)+" cho cá nhân và mọi chuyến? Nhắn “đồng ý” hoặc “hủy”.";
            }
            String query=rest.replaceFirst("(?:con )?(?:bao nhieu|bn)(?: tien)?$","").strip();
            if(!query.isEmpty()) {
                category=categoryName(query);
                if(category==null) return "Danh mục hỗ trợ gồm "+String.join(", ",CATEGORIES)+".";
            }
        } else if(s.budget!=null && f.matches("(?:the |con )?thang (truoc|nay)|con bao nhieu(?: tien)?")) {
            category=s.budget;
        } else if(s.budget!=null && f.matches("neu (?:mua|chi|tieu) .*")) {
            var price=MONEY.matcher(f);
            if(!price.find() || (projected=amount(price.group()))==0 || price.find()) return "Gửi một số tiền muốn thử. Chưa ghi chi.";
            category=s.budget;
        } else return null;
        var limits=limits(uid,date);
        String filter=category;
        var selected=limits.stream().filter(l->filter==null || l.category().equals(filter)).toList();
        s.debt(0);
        s.budget=selected.size()==1?selected.getFirst().category():filter;
        if(selected.isEmpty()) return "Chưa đặt hạn mức phù hợp tháng "+MONTH.format(date)+".";
        StringBuilder out=new StringBuilder("Ngân sách "+MONTH.format(date)+" · mọi chuyến và cá nhân");
        for(var l:selected) out.append("\n").append(describe(l,projected));
        if(projected>0) out.append("\nChỉ mô phỏng, chưa ghi chi.");
        return out.toString();
    }

    private Rule rule(long uid,String phrase) {
        return rules(uid).stream().filter(r->ChatLanguage.fold(r.phrase()).equals(ChatLanguage.fold(phrase))).findFirst().orElse(null);
    }
}
