package vn.botnhacviec.personalitem.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.common.TimeProvider;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.common.constants.TalkTimeouts;
import vn.botnhacviec.common.exception.ApiException;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.personalitem.constants.PersonalItemCodes;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationMessages;
import vn.botnhacviec.personalitem.constants.PersonalItemConversationPatterns;
import vn.botnhacviec.personalitem.constants.PersonalItemKind;
import vn.botnhacviec.personalitem.constants.PersonalItemLimits;
import vn.botnhacviec.personalitem.dto.PersonalItemFocus;
import vn.botnhacviec.personalitem.dto.PersonalItemInput;
import vn.botnhacviec.personalitem.dto.PersonalItemView;
import vn.botnhacviec.personalitem.repository.PersonalItemConversationRepository;
import vn.botnhacviec.personalitem.service.PersonalItemService;
import vn.botnhacviec.personalitem.service.PersonalItemTalkService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class PersonalItemTalkServiceImpl implements PersonalItemTalkService {

    private final PersonalItemService book;
    private final PersonalItemConversationRepository repository;
    private final TimeProvider time;

    public PersonalItemTalkServiceImpl(PersonalItemService book, PersonalItemConversationRepository repository, TimeProvider time) {
        this.book = book;
        this.repository = repository;
        this.time = time;
    }

    @Override
    public long now(){return time.now().getEpochSecond();}

    @Override
    public void clear(long account){repository.deletePersonalContextByAccountId(account);}

    @Override
    public void focus(long uid,long account,PersonalItemView item,String step) {
        clear(account);
        repository.insertPersonalContext(account, uid, item.id(), step, item.revision(),
                now()+(step.equals(PersonalItemCodes.OPEN)?TalkTimeouts.CONTEXT_SECONDS:TalkTimeouts.CONFIRMATION_SECONDS));
    }

    @Override
    public long amount(String text) {
        var m=MONEY.matcher(ChatLanguage.fold(normalizeMoney(text)));
        if(!m.matches() || m.group(2)==null && !PersonalItemConversationPatterns.AMOUNT_PATTERN.matcher(m.group(1))
                .matches()) throw new IllegalArgumentException();
        long n=parseAmount(m.group(1),m.group(2));
        if(n<=0 || n>MoneyLimits.MAX_AMOUNT) throw new IllegalArgumentException();
        return n;
    }

    @Override
    public PersonalItemView find(long uid,String kind,String title) {
        var list=book.view(uid).items().stream().filter(i->i.kind().equals(kind) &&
                (("#"+i.id()).equals(title) || ChatLanguage.fold(i.title()).equals(ChatLanguage.fold(title)))).toList();
        if(list.size()>1) throw ApiException.badRequest(PersonalItemConversationMessages.TRUNG_TEN_HAY_CHON_THEO);
        return list.isEmpty()?null:list.getFirst();
    }

    @Override
    public String describe(PersonalItemView i,LocalDate date) {
        String base="#"+i.id()+" · "+i.title();
        return base+switch(i.kind()) {
            case PersonalItemKind.HABIT -> PersonalItemConversationMessages.NGAY_THANG_NAY_CHUOI.formatted(i.days(), i.streak(),
                    (i.logged()?PersonalItemConversationMessages.HOM_NAY_DA_XONG:""));
            case PersonalItemKind.GOAL -> {
                long months=i.due()==null?1:Math.max(1,ChronoUnit.MONTHS.between(YearMonth.from(date),YearMonth.from(i.due())));
                long left=i.amount()-i.progress();
                yield PersonalItemConversationMessages.CON.formatted(money(i.progress()), money(i.amount()), money(left),
                        (i.due()==null?"":PersonalItemConversationMessages.HAN_THANG.formatted(DAY.format(i.due()),
                        money((left+months-1)/months))));
            }
            case PersonalItemKind.BILL ->
                    " · "+money(i.amount())+" · "+DAY.format(i.due())+(i.logged()?PersonalItemConversationMessages.DA_DONG:date.isAfter(
                            i.due())?PersonalItemConversationMessages.QUA_HAN:PersonalItemConversationMessages.CHUA_DONG);
            case PersonalItemKind.TASK ->
                    " · "+stage(i.stage())+
                    (i.due()==null?"":" · "+DAY.format(i.due()));
            case PersonalItemKind.CONTACT ->
                    " · "+i.detail()+(i.due()==null?"":PersonalItemConversationMessages.SINH_NHAT_CON_NGAY.formatted(DAY.format(i.due()),
                    ChronoUnit.DAYS.between(date,i.due())));
            case PersonalItemKind.DOCUMENT -> " · "+i.detail().substring(0,Math.min(i.detail().length(),PersonalItemLimits.DOCUMENT_PREVIEW));
            default -> i.detail().isBlank()?"":" · "+i.detail();
        };
    }

    @Override
    public String saved(long uid,long account,PersonalItemInput input,Long old) {
        PersonalItemView item=book.save(uid,old,input);
        focus(uid,account,item,PersonalItemCodes.OPEN);
        return PersonalItemConversationMessages.DA_LUU.formatted(describe(item,book.today(uid)));
    }

    @Override
    public String list(List<PersonalItemView> items,LocalDate date) {
        if(items.isEmpty()) return PersonalItemConversationMessages.CHUA_CO_MUC_PHU_HOP;
        return String.join("\n",items.stream().limit(PersonalItemLimits.ITEMS_SHOWN).map(i->describe(i,date)).toList());
    }

    @Override
    public String pending(long uid,long account,PersonalItemView item,String action,long value) {
        if(action.equals(PersonalItemCodes.PAY) && item.logged()) return PersonalItemConversationMessages.HOA_DON_NAY_DA_DONG;
        focus(uid,account,item,
                action.equals(PersonalItemCodes.ADD)||action.equals(PersonalItemCodes.WITHDRAW)?(action.equals(PersonalItemCodes.ADD)?"+":"-")+value:action);
        String detail=switch(action) {
            case PersonalItemCodes.PAY -> PersonalItemConversationMessages.GHI_CHI_TU_VI_MAC.formatted(MONTH.format(book.today(uid)), money(item.amount()));
            case PersonalItemCodes.ADD -> PersonalItemConversationMessages.GOP_CHI_THEO_DOI_MUC.formatted(money(value));
            case PersonalItemCodes.WITHDRAW -> PersonalItemConversationMessages.RUT_KHOI_TIEN_DO_MUC.formatted(money(value));
            case PersonalItemCodes.DONE -> PersonalItemConversationMessages.DANH_DAU_HOAN_THANH;
            default -> PersonalItemConversationMessages.XOA_MUC_VA_LICH_SU;
        };
        return PersonalItemConversationMessages.CHUA_GHI_NHAN_DONG_HOAC.formatted(detail, item.title());
    }

    @Override
    public String person(long uid, String key, PersonalItemFocus ctx) {
        key = PersonalItemConversationPatterns.TOI_MINH.matcher(PersonalItemConversationPatterns.CUA.matcher(ChatLanguage.fold(key))
                .replaceFirst("")).replaceFirst("");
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
            if (item.kind().equals(PersonalItemKind.MEMORY)
                    && PersonalItemConversationPatterns.PERSON_PATTERN.matcher(ChatLanguage.fold(item.title())).matches()
                    && ChatLanguage.fold(item.detail()).equals(key)) return item.detail();
        }
        return null;
    }

    @Override
    public List<PersonalItemView> tasks(long uid,long parent) {
        return book.view(uid).items().stream().filter(i->Objects.equals(i.parent(),parent)).sorted(Comparator.comparingLong(PersonalItemView::id)).toList();
    }

    private static String stage(String stage) {
        return switch (stage) {
            case PersonalItemCodes.DONE -> PersonalItemConversationMessages.DA_XONG;
            case PersonalItemCodes.DOING -> PersonalItemConversationMessages.DANG_LAM;
            default -> PersonalItemConversationMessages.CHO_LAM;
        };
    }
}
