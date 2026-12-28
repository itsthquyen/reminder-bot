package vn.botnhacviec.expense.dto;

import java.util.*;

public record MoneyPlanDecision(MoneyPlan plan,String answer) {

    /** Chỉ trả lời, không có gì để ghi. */
    public static MoneyPlanDecision say(String text) {
        return new MoneyPlanDecision(null, text);
    }
}
