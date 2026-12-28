package vn.botnhacviec.budget.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.budget.constants.BudgetCodes;
import vn.botnhacviec.budget.constants.BudgetConstants;
import vn.botnhacviec.budget.constants.BudgetLimits;
import vn.botnhacviec.budget.constants.BudgetMessages;
import vn.botnhacviec.budget.constants.BudgetPatterns;
import vn.botnhacviec.budget.constants.BudgetWords;
import vn.botnhacviec.budget.dto.BudgetLimit;
import vn.botnhacviec.budget.dto.CategoryRule;
import vn.botnhacviec.budget.repository.BudgetRepository;
import vn.botnhacviec.budget.service.BudgetAlertPolicy;
import vn.botnhacviec.budget.service.BudgetService;
import vn.botnhacviec.common.constants.HttpCodes;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.ledger.constants.ExpenseCategory;
import vn.botnhacviec.ledger.dto.FinanceContext;
import vn.botnhacviec.ledger.dto.PendingFinanceAction;
import vn.botnhacviec.ledger.repository.EntryPartRepository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class BudgetServiceImpl implements BudgetService {
    private static final List<String> CATEGORIES=ExpenseCategory.GROUPS;
    private final BudgetRepository repository;
    private final CryptoService crypto;
    private final EntryPartRepository entryParts;
    private final BudgetAlertPolicy alerts;

    public BudgetServiceImpl(BudgetRepository repository,CryptoService crypto,EntryPartRepository entryParts,BudgetAlertPolicy alerts) {
        this.repository = repository;
        this.crypto=crypto;
        this.entryParts=entryParts;
        this.alerts=alerts;
    }

    private List<CategoryRule> rules(long uid) {
        return repository.findFinanceRuleByUserId(uid);
    }

    @Override
    public String category(long uid,String label) {
        String normalized=" "+BudgetPatterns.CATEGORY_PATTERN.matcher(ChatLanguage.fold(label)).replaceAll(" ").strip()+" ";
        return rules(uid).stream().filter(r->normalized.contains(" "+ChatLanguage.fold(r.phrase())+" "))
                .max(Comparator.comparingInt(r->r.phrase().length())).map(CategoryRule::category).orElse(null);
    }

    @Override
    public void setLimit(long uid,LocalDate today,String category,long value,long expectedId) {
        var month=today.withDayOfMonth(1);
        if(!BudgetPatterns.ALL.equals(category) && !ExpenseCategory.known(category) || value<0 || value>MoneyLimits.MAX_AMOUNT)
            throw new ApiException(HttpCodes.UNPROCESSABLE_CONTENT,BudgetMessages.DANH_MUC_HOAC_SO_TIEN);
        long last=limits(uid,today).stream().filter(l->l.category().equals(category)).mapToLong(BudgetLimit::id).findFirst().orElse(0);
        if(expectedId!=last) throw new ApiException(HttpCodes.CONFLICT,BudgetPatterns.STALE);
        if(value==0) {
            repository.deleteFinanceBudgetByUserIdAndMonthStartAndCategory(uid, month, category);
            return;
        }
        repository.insertFinanceBudget(uid, month, category, value);
    }

    private String categoryName(String raw) {
        if(raw.isBlank() || BudgetPatterns.TAT_CA_TONG_CHI.matcher(raw).matches()) return BudgetPatterns.ALL;
        var group=CATEGORIES.stream().filter(c->ChatLanguage.fold(c).equals(raw)).findFirst();
        if(group.isPresent()) return group.get();
        // “cà phê”, “quần áo” là nhóm nhỏ, vẫn đặt hạn mức riêng được
        var named=raw.split(" ").length<=BudgetConstants.MAX_NAME_WORDS?ExpenseCategory.find(raw):null;
        return named==null?null:named.name();
    }

    private Map<String,Long> spending(long uid,LocalDate first) {
        var sums=new HashMap<String,Long>();
        var parts=entryParts.partsOf(uid);
        repository.findSpendingEntryByUserIdAndIsIncomeAndSpentOn(sums, parts, uid, first, first.plusMonths(1));
        return sums;
    }

    @Override
    public List<BudgetLimit> limits(long uid,LocalDate date) {
        LocalDate first=date.withDayOfMonth(1);
        var limits=repository.findFinanceBudgetByUserIdAndMonthStart(uid, first);
        if(limits.isEmpty()) return List.of();
        var spent=spending(uid,first);
        Map<String,BudgetLimit> active=new LinkedHashMap<>();
        for(var l:limits) active.putIfAbsent(l.category(),new BudgetLimit(l.id(),l.category(),l.amount(),spent.getOrDefault(l.category(),0L),l.revision()));
        return List.copyOf(active.values());
    }

    private static String describe(BudgetLimit l,long projected) {
        long left=l.amount()-l.spent()-projected;
        return BudgetMessages.DA_CHI.formatted(l.category(), money(l.spent()), money(l.amount()), (projected>0?BudgetMessages.NEU_CHI_THEM.formatted(money(projected)):""), (left<0?BudgetMessages.VUOT:BudgetMessages.CON), money(Math.abs(left)));
    }

    @Override
    public String outlook(long uid, LocalDate date, boolean alertsOnly) {
        var rows = new ArrayList<String>();
        for (var limit : limits(uid,date)) {
            long used = limit.spent();
            long cap = limit.amount();
            long estimate = Math.round((double)used / date.getDayOfMonth() * date.lengthOfMonth());
            String status = used > cap ? BudgetMessages.VUOT_2.formatted(money(used-cap))
                    : used == cap ? BudgetMessages.DA_HET_HAN_MUC
                    : used >= alerts.threshold(uid,cap) ? BudgetMessages.DA_DUNG.formatted(Math.round(100.0*used/cap))
                    : estimate > cap ? BudgetMessages.CO_THE_VUOT_CUOI_THANG : "";
            if (alertsOnly && status.isEmpty()) continue;
            StringBuilder line = new StringBuilder(limit.category()).append(" · ").append(money(used))
                    .append(" / ").append(money(cap));
            if (!status.isEmpty()) line.append(" · ").append(status);
            if (!alertsOnly || estimate > cap && used < cap)
                line.append(BudgetMessages.DU_BAO).append(money(estimate));
            if (used < cap) line.append(BudgetMessages.CON).append(money((cap-used)/(date.lengthOfMonth()-date.getDayOfMonth()+1)))
                    .append(BudgetMessages.NGAY_TU_HOM_NAY);
            rows.add(line.toString());
        }
        if (rows.isEmpty()) return alertsOnly ? "" : BudgetMessages.CHUA_DAT_HAN_MUC_THU;
        return BudgetMessages.NGAN_SACH.formatted(MONTH.format(date), String.join("\n",rows));
    }

    @Override
    public String warning(long uid,LocalDate date,String category,String detail) {
        StringBuilder result=new StringBuilder();
        for(var l:limits(uid,date)) {
            if((l.category().equals(BudgetPatterns.ALL) || l.category().equals(category) || l.category().equals(detail)) && alerts.shouldWarn(uid,date,l.category(),l.amount(),l.spent()))
                result.append(BudgetMessages.HAN_MUC).append(MONTH.format(date)).append(" · ").append(describe(l,0));
        }
        return result.toString();
    }

    private static long amount(String text) {
        var match=MONEY.matcher(text);
        if(!match.matches()) return 0;
        try {
            long value=parseAmount(match.group(1),match.group(2));
            return value>0 && value<=MoneyLimits.MAX_AMOUNT?value:0;
        } catch(ArithmeticException|IllegalArgumentException ex) { return 0; }
    }

    @Override
    public String handle(long uid,String text,LocalDate today,FinanceContext s,PendingFinanceAction p,long now) {
        String f=BudgetPatterns.HANDLE_PATTERN.matcher(ChatLanguage.fold(text)).replaceFirst("").strip();
        boolean confirm=p!=null && BudgetPatterns.XAC_NHAN_DONG_OK.matcher(f).matches() && !text.contains("?");
        if(confirm && p.action().equals(BudgetCodes.BUDGET)) {
            if(today.withDayOfMonth(1).toEpochDay()!=p.revision()) return BudgetMessages.DA_DOI_THANG_CHUA_LUU;
            long last=limits(uid,today).stream().filter(l->l.category().equals(p.text())).mapToLong(BudgetLimit::id).findFirst().orElse(0);
            if(last!=p.target()) return BudgetPatterns.STALE;
            setLimit(uid,today,p.text(),p.amount(),p.target());
            s.debt(0);
            s.budget=p.text();
            if(p.amount()==0) return BudgetMessages.DA_BO_HAN_MUC_THANG.formatted(p.text(), MONTH.format(today));
            return BudgetMessages.DA_LUU_HAN_MUC_THANG.formatted(MONTH.format(today), p.text(), money(p.amount()));
        }
        if(confirm && p.action().equals(BudgetCodes.CATEGORY)) {
            String[] fields=p.text().split("\\|",2);
            var existing=rule(uid,fields[0]);
            if(existing==null && p.target()==0)
                repository.insertFinanceRule(uid, crypto.encryptText(fields[0]), fields[1]);
            else if(existing==null || existing.id()!=p.target() || existing.revision()!=p.revision()) return BudgetPatterns.STALE;
            else repository.updateFinanceRuleCategoryByIdAndUserId(fields[1], p.target(), uid);
            return BudgetMessages.DA_LUU_QUY_TAC_CHI.formatted(fields[0], fields[1]);
        }
        if(confirm && p.action().equals(BudgetCodes.REMOVE_RULE)) {
            return repository.deleteFinanceRuleByIdAndUserIdAndRevision(p.target(), uid, p.revision())==1?
                    BudgetMessages.DA_BO_QUY_TAC_CAC:BudgetPatterns.STALE;
        }
        if(f.equals(BudgetWords.QUY_TAC_CHI_TIEU)) {
            var out=new StringBuilder(BudgetMessages.QUY_TAC_CHI_TIEU);
            for(var r:rules(uid)) out.append("\n#").append(r.id()).append(" · ").append(r.phrase()).append(" → ").append(r.category());
            return out.toString();
        }
        if(BudgetPatterns.BO_QUY_TAC_1.matcher(f).matches() && !text.contains("?")) {
            long id=Long.parseLong(f.replaceAll("\\D",""));
            var selected=rules(uid).stream().filter(r->r.id()==id).findFirst();
            if(selected.isEmpty()) return BudgetMessages.KHONG_TIM_THAY_QUY_TAC;
            s.ask(BudgetCodes.REMOVE_RULE,id,selected.get().revision(),0,"",now);
            return BudgetMessages.BO_QUY_TAC_NHAN_DONG.formatted(selected.get().phrase());
        }
        var rule=BudgetPatterns.RULE.matcher(f);
        if(rule.matches() && !text.contains("?")) {
            String phrase=text.substring(rule.start(1),rule.end(1));
            String category=categoryName(rule.group(2));
            if(category==null || !CATEGORIES.contains(category) || !BudgetPatterns.HANDLE_PATTERN_1_39.matcher(phrase).matches() ||
                    BudgetPatterns.TRA_NO_THU_CHI.matcher(ChatLanguage.fold(phrase)).matches())
                return BudgetMessages.VI_DU_LAN_NAO_GRAB;
            var existing=rule(uid,phrase);
            if(existing==null && rules(uid).size()>=BudgetLimits.MAX_RULES) return BudgetMessages.DA_DU_50_QUY_TAC;
            s.ask(BudgetCodes.CATEGORY,existing==null?0:existing.id(),existing==null?0:existing.revision(),0,phrase+"|"+category,now);
            return BudgetMessages.KHOAN_CHI_MOI_CO_CUM.formatted(phrase, category);
        }

        long projected=0;
        String category=null;
        boolean previous=f.contains(BudgetWords.THANG_TRUOC);
        LocalDate date=previous?today.minusMonths(1):today;
        if(BudgetPatterns.BO_NGAN_SACH_HAN.matcher(f).matches() && !text.contains("?")) {
            String key=categoryName(BudgetPatterns.THANG_NAY.matcher(BudgetPatterns.BO_NGAN_SACH_HAN_2.matcher(f).replaceFirst("")).replaceFirst(""));
            var chosen=limits(uid,today).stream().filter(l->l.category().equals(key)).findFirst();
            if(chosen.isEmpty()) return BudgetMessages.KHONG_THAY_HAN_MUC_CAN;
            s.ask(BudgetCodes.BUDGET,chosen.get().id(),today.withDayOfMonth(1).toEpochDay(),0,key,now);
            return BudgetMessages.BO_HAN_MUC_THANG_NHAN.formatted(key, MONTH.format(today));
        }
        var limit=BudgetPatterns.LIMIT.matcher(f);
        if(limit.matches()) {
            String rest=BudgetPatterns.THANG_NAY_TRUOC.matcher(Objects.toString(limit.group(1),"")).replaceAll("").strip();
            var value=MONEY.matcher(rest);
            if(value.find()) {
                long n=amount(value.group());
                category=categoryName(BudgetPatterns.LA_THANH.matcher((rest.substring(0,value.start())+" "+rest.substring(value.end())).strip()).replaceFirst(""));
                if(category==null || n==0 || previous || text.contains("?") || value.find())
                    return BudgetMessages.CHUA_LUU_VI_DU_DAT;
                String key=category;
                long last=limits(uid,today).stream().filter(l->l.category().equals(key)).mapToLong(BudgetLimit::id).findFirst().orElse(0);
                s.ask(BudgetCodes.BUDGET,last,today.withDayOfMonth(1).toEpochDay(),n,category,now);
                return BudgetMessages.DAT_HAN_MUC_THANG_LA.formatted(category, MONTH.format(today), money(n));
            }
            String query=BudgetPatterns.CON_BAO_NHIEU_BN.matcher(rest).replaceFirst("").strip();
            if(!query.isEmpty()) {
                category=categoryName(query);
                if(category==null) return BudgetMessages.DANH_MUC_HO_TRO_GOM.formatted(String.join(", ",CATEGORIES));
            }
        } else if(s.budget!=null && BudgetPatterns.THE_CON_THANG_TRUOC.matcher(f).matches()) {
            category=s.budget;
        } else if(s.budget!=null && BudgetPatterns.NEU_MUA_CHI_TIEU.matcher(f).matches()) {
            var price=MONEY.matcher(f);
            if(!price.find() || (projected=amount(price.group()))==0 || price.find()) return BudgetMessages.GUI_MOT_SO_TIEN_MUON;
            category=s.budget;
        } else return null;
        var limits=limits(uid,date);
        String filter=category;
        var selected=limits.stream().filter(l->filter==null || l.category().equals(filter)).toList();
        s.debt(0);
        s.budget=selected.size()==1?selected.getFirst().category():filter;
        if(selected.isEmpty()) return BudgetMessages.CHUA_DAT_HAN_MUC_PHU.formatted(MONTH.format(date));
        StringBuilder out=new StringBuilder(BudgetMessages.NGAN_SACH_MOI_CHUYEN_VA.formatted(MONTH.format(date)));
        for(var l:selected) out.append("\n").append(describe(l,projected));
        if(projected>0) out.append(BudgetMessages.CHI_MO_PHONG_CHUA_GHI);
        return out.toString();
    }

    private CategoryRule rule(long uid,String phrase) {
        return rules(uid).stream().filter(r->ChatLanguage.fold(r.phrase()).equals(ChatLanguage.fold(phrase))).findFirst().orElse(null);
    }
}
