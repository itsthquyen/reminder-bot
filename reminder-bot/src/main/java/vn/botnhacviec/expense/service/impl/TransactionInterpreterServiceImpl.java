package vn.botnhacviec.expense.service.impl;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.common.dto.Decision;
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
        return Decision.firstOf(new BatchText(raw), null,
                this::readRequest, this::maskAmounts, this::askAi, this::splitLocally);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class BatchText {
        private final String raw;
        private String text;
        private String f;
        private List<Long> amounts;
        private StringBuilder masked;

        private BatchText(String raw) {
            this.raw = raw;
        }
    }

    /** Đoạn dài gồm nhiều khoản, không có thông tin nhạy cảm. */
    private Decision<InterpretedTransactions> readRequest(BatchText turn) {
        var request=TransactionInterpreterPatterns.REQUEST.matcher(turn.raw);
        if(!request.matches()) return Decision.of(null);
        turn.text=normalizeMoney(TextNormalizer.nfc(request.group(1).strip())).replaceAll("\\s+"," ");
        turn.f=ChatLanguage.fold(turn.text);
        if(turn.text.length()>ExpenseLimits.MAX_AI_TEXT || ChatLanguage.sensitive(turn.text) || ChatLanguage.negative(turn.text)
                || TransactionInterpreterPatterns.PREPARE_PATTERN.matcher(turn.text).matches()
                || TransactionInterpreterPatterns.NHAC_MAI_SAP_SE.matcher(turn.f).matches())
            return Decision.of(fail(TransactionInterpreterMessages.CHI_GUI_CAC_KHOAN_THU));
        return Decision.next();
    }

    /** Che số tiền trước khi gửi ra ngoài. */
    private Decision<InterpretedTransactions> maskAmounts(BatchText turn) {
        turn.amounts=new ArrayList<Long>();
        turn.masked=new StringBuilder();
        var match=MONEY.matcher(turn.f);
        int pos=0;
        while(match.find()) {
            if(match.group(2)==null
                    || turn.amounts.size()>=ExpenseLimits.MAX_AI_ENTRIES) return Decision.of(fail(TransactionInterpreterMessages.GUI_TOI_DA_12_KHOAN));
            long value;
            try { value=parseAmount(match.group(1),match.group(2)); }
            catch(ArithmeticException|IllegalArgumentException ex) { return Decision.of(fail(TransactionInterpreterMessages.SO_TIEN_KHONG_HOP_LE)); }
            if(value<=0 || value>MoneyLimits.MAX_AMOUNT) return Decision.of(fail(TransactionInterpreterMessages.SO_TIEN_NGOAI_GIOI_HAN));
            turn.amounts.add(value);
            turn.masked.append(turn.text,pos,match.start()).append("<M").append(turn.amounts.size()).append(">");
            pos=match.end();
        }
        turn.masked.append(turn.text.substring(pos));
        if(turn.amounts.isEmpty()
                || TransactionInterpreterPatterns.PREPARE_PATTERN_2.matcher(
                        TransactionInterpreterPatterns.PREPARE_PATTERN_3.matcher(turn.masked.toString()).replaceAll("")).matches())
            return Decision.of(fail(TransactionInterpreterMessages.CAN_GHI_RO_SO_TIEN));
        return Decision.next();
    }

    /** AI chỉ phân loại, số tiền vẫn lấy từ câu gốc. */
    private Decision<InterpretedTransactions> askAi(BatchText turn) {
        if(enabled()) {
            try {
                String response=provider.getObject() .answer(TransactionInterpreterPatterns.SYSTEM,
                        TransactionInterpreterMessages.CHI_PHAN_LOAI_CAC_MOC,"",turn.masked.toString()).orElse("");
                if(response.length()>ExpenseLimits.MAX_AI_REPLY) return Decision.of(fail(TransactionInterpreterMessages.PHAN_HOI_AI_QUA_DAI));
                var items=json.readTree(response).get("items");
                if(items==null || !items.isArray()
                        || items.size()!=turn.amounts.size()) return Decision.of(fail(TransactionInterpreterMessages.AI_CHUA_XAC_DINH_DU));
                var lines=new ArrayList<InterpretedLine>();
                int i=0;
                for(var item:items) {
                    if(!item.isObject() || item.size()!=3 || !item.path("index").isIntegralNumber()
                            || !item.path("index").toString().equals(Integer.toString(++i))
                            || !item.path("kind").isString() || !item.path("label")
                                    .isString()) return Decision.of(fail(TransactionInterpreterMessages.PHAN_HOI_AI_KHONG_KHOP));
                    String kind=item.get("kind").asString();
                    String label=item.get("label").asString().strip();
                    if(!TransactionInterpreterPatterns.THU_CHI.matcher(kind).matches()
                            || !TransactionInterpreterPatterns.PREPARE_PATTERN_0_79.matcher(label).matches() ||
                            !TextNormalizer.lower(turn.text)
                                    .contains(TextNormalizer.lower(label))) return Decision.of(fail(TransactionInterpreterMessages.AI_DUA_RA_NOI_DUNG));
                    lines.add(new InterpretedLine(label,turn.amounts.get(i-1),kind.equals(ExpenseCodes.THU)));
                }
                return Decision.of(new InterpretedTransactions(lines,"Claude",null));
            } catch(RuntimeException ignored) {
                return Decision.of(fail(TransactionInterpreterMessages.AI_KHONG_PHAN_HOI_DUNG));
            }
        }
        return Decision.next();
    }

    /** Không có AI: chỉ tách khi mỗi vế có đúng một khoản. */
    private Decision<InterpretedTransactions> splitLocally(BatchText turn) {
        // Local parser is deliberately conservative and never calls an external API.
        var parts=TransactionInterpreterPatterns.VA_ROI.split(turn.text);
        List<InterpretedLine> lines=new ArrayList<>();
        if(parts.length!=turn.amounts.size()) return Decision.of(fail(TransactionInterpreterMessages.AI_DANG_TAT_TACH_TUNG));
        for(var part:parts) {
            var found=MONEY.matcher(ChatLanguage.fold(part));
            if(!found.find()) return Decision.of(fail(TransactionInterpreterMessages.TACH_MOI_KHOAN_KEM_MOT));
            String label=(part.substring(0,found.start())+" "+part.substring(found.end())).strip();
            var intent=MoneyIntent.detect(part,LocalDate.of(2000,1,1),LocalTime.MAX,false);
            if(ChatLanguage.fold(part).startsWith(ExpenseWords.THU_) && intent==MoneyIntent.AMBIGUOUS) intent=MoneyIntent.INCOME;
            if(label.isBlank() || label.length()>ExpenseLimits.MAX_AI_LABEL || intent!=MoneyIntent.INCOME && intent!=MoneyIntent.EXPENSE)
                return Decision.of(fail(TransactionInterpreterMessages.AI_DANG_TAT_GHI_RO));
            lines.add(new InterpretedLine(label,turn.amounts.get(lines.size()),intent==MoneyIntent.INCOME));
        }
        return Decision.of(new InterpretedTransactions(lines,TransactionInterpreterMessages.QUY_TAC_CUC_BO_AI,null));
    }

    private InterpretedTransactions fail(String reason) {
        return new InterpretedTransactions(List.of(),"",TransactionInterpreterMessages.CHUA_GHI.formatted(reason));
    }
}
