package vn.botnhacviec.expense.service.impl;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.common.constants.MoneyLimits;
import vn.botnhacviec.expense.constants.ExpenseCodes;
import vn.botnhacviec.expense.constants.ExpenseLimits;
import vn.botnhacviec.expense.constants.ExpenseWords;
import vn.botnhacviec.expense.constants.TransactionInterpreterMessages;
import vn.botnhacviec.expense.constants.TransactionInterpreterPatterns;
import vn.botnhacviec.expense.dto.InterpretedLine;
import vn.botnhacviec.expense.dto.InterpretedTransactions;
import vn.botnhacviec.expense.service.TransactionInterpreterService;
import vn.botnhacviec.language.utils.ChatLanguage;
import vn.botnhacviec.language.utils.TextNormalizer;
import vn.botnhacviec.ledger.utils.MoneyIntent;
import vn.botnhacviec.note.client.ClaudeClient;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.language.constants.SpendingTextPatterns.*;
import static vn.botnhacviec.language.utils.SpendingText.*;

@Service
public class TransactionInterpreterServiceImpl implements TransactionInterpreterService {
    private final ObjectProvider<ClaudeClient> provider;
    private final ObjectMapper json;
    public TransactionInterpreterServiceImpl(ObjectProvider<ClaudeClient> provider,ObjectMapper json) {
        this.provider=provider;
        this.json=json;
    }

    @Override
    public boolean enabled() {
        var client=provider.getIfAvailable();
        return client!=null && client.available();
    }

    @Override
    public boolean requested(String text) { return TransactionInterpreterPatterns.REQUEST.matcher(text).matches(); }

    @Override
    public InterpretedTransactions prepare(String raw) {
        var request=TransactionInterpreterPatterns.REQUEST.matcher(raw);
        if(!request.matches()) return null;
        String text=normalizeMoney(TextNormalizer.nfc(request.group(1).strip())).replaceAll("\\s+"," ");
        String f=ChatLanguage.fold(text);
        if(text.length()>ExpenseLimits.MAX_AI_TEXT || ChatLanguage.sensitive(text) || ChatLanguage.negative(text)
                || TransactionInterpreterPatterns.PREPARE_PATTERN.matcher(text).matches()
                || TransactionInterpreterPatterns.NHAC_MAI_SAP_SE.matcher(f).matches())
            return fail(TransactionInterpreterMessages.CHI_GUI_CAC_KHOAN_THU);
        var amounts=new ArrayList<Long>();
        StringBuilder masked=new StringBuilder();
        var match=MONEY.matcher(f);
        int pos=0;
        while(match.find()) {
            if(match.group(2)==null || amounts.size()>=ExpenseLimits.MAX_AI_ENTRIES) return fail(TransactionInterpreterMessages.GUI_TOI_DA_12_KHOAN);
            long value;
            try { value=parseAmount(match.group(1),match.group(2)); }
            catch(ArithmeticException|IllegalArgumentException ex) { return fail(TransactionInterpreterMessages.SO_TIEN_KHONG_HOP_LE); }
            if(value<=0 || value>MoneyLimits.MAX_AMOUNT) return fail(TransactionInterpreterMessages.SO_TIEN_NGOAI_GIOI_HAN);
            amounts.add(value);
            masked.append(text,pos,match.start()).append("<M").append(amounts.size()).append(">");
            pos=match.end();
        }
        masked.append(text.substring(pos));
        if(amounts.isEmpty() || TransactionInterpreterPatterns.PREPARE_PATTERN_2.matcher(TransactionInterpreterPatterns.PREPARE_PATTERN_3.matcher(masked.toString()).replaceAll("")).matches())
            return fail(TransactionInterpreterMessages.CAN_GHI_RO_SO_TIEN);
        if(enabled()) {
            try {
                String response=provider.getObject() .answer(TransactionInterpreterPatterns.SYSTEM,TransactionInterpreterMessages.CHI_PHAN_LOAI_CAC_MOC,"",masked.toString()).orElse("");
                if(response.length()>ExpenseLimits.MAX_AI_REPLY) return fail(TransactionInterpreterMessages.PHAN_HOI_AI_QUA_DAI);
                var items=json.readTree(response).get("items");
                if(items==null || !items.isArray() || items.size()!=amounts.size()) return fail(TransactionInterpreterMessages.AI_CHUA_XAC_DINH_DU);
                var lines=new ArrayList<InterpretedLine>();
                int i=0;
                for(var item:items) {
                    if(!item.isObject() || item.size()!=3 || !item.path("index").isIntegralNumber()
                            || !item.path("index").toString().equals(Integer.toString(++i))
                            || !item.path("kind").isString() || !item.path("label").isString()) return fail(TransactionInterpreterMessages.PHAN_HOI_AI_KHONG_KHOP);
                    String kind=item.get("kind").asString(),label=item.get("label").asString().strip();
                    if(!TransactionInterpreterPatterns.THU_CHI.matcher(kind).matches() || !TransactionInterpreterPatterns.PREPARE_PATTERN_0_79.matcher(label).matches() ||
                            !TextNormalizer.lower(text).contains(TextNormalizer.lower(label))) return fail(TransactionInterpreterMessages.AI_DUA_RA_NOI_DUNG);
                    lines.add(new InterpretedLine(label,amounts.get(i-1),kind.equals(ExpenseCodes.THU)));
                }
                return new InterpretedTransactions(lines,"Claude",null);
            } catch(RuntimeException ignored) {
                return fail(TransactionInterpreterMessages.AI_KHONG_PHAN_HOI_DUNG);
            }
        }
        // Local parser is deliberately conservative and never calls an external API.
        var parts=TransactionInterpreterPatterns.VA_ROI.split(text);
        List<InterpretedLine> lines=new ArrayList<>();
        if(parts.length!=amounts.size()) return fail(TransactionInterpreterMessages.AI_DANG_TAT_TACH_TUNG);
        for(var part:parts) {
            var found=MONEY.matcher(ChatLanguage.fold(part));
            if(!found.find()) return fail(TransactionInterpreterMessages.TACH_MOI_KHOAN_KEM_MOT);
            String label=(part.substring(0,found.start())+" "+part.substring(found.end())).strip();
            var intent=MoneyIntent.detect(part,LocalDate.of(2000,1,1),LocalTime.MAX,false);
            if(ChatLanguage.fold(part).startsWith(ExpenseWords.THU_) && intent==MoneyIntent.AMBIGUOUS) intent=MoneyIntent.INCOME;
            if(label.isBlank() || label.length()>ExpenseLimits.MAX_AI_LABEL || intent!=MoneyIntent.INCOME && intent!=MoneyIntent.EXPENSE)
                return fail(TransactionInterpreterMessages.AI_DANG_TAT_GHI_RO);
            lines.add(new InterpretedLine(label,amounts.get(lines.size()),intent==MoneyIntent.INCOME));
        }
        return new InterpretedTransactions(lines,TransactionInterpreterMessages.QUY_TAC_CUC_BO_AI,null);
    }

    private InterpretedTransactions fail(String reason) { return new InterpretedTransactions(List.of(),"",TransactionInterpreterMessages.CHUA_GHI.formatted(reason)); }
}
