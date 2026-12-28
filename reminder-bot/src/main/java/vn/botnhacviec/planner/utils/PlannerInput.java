package vn.botnhacviec.planner.utils;

import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.domain.PlannerRejectedException;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;
import java.util.stream.Collectors;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.TurnText.*;

/** Kiểm tra và đọc các giá trị trong lệnh /plan. Sai thì dừng lệnh kèm câu báo cho người dùng. */
public final class PlannerInput {

    private PlannerInput() {
    }

    public static void check(boolean ok,String why) {
        if(!ok) throw new PlannerRejectedException(why);
    }

    public static <T> T need(T value) {
        check(value!=null,KHONG_TIM_THAY_MUC_NAY_HOAC_BAN);
        return value;
    }

    public static int positive(String s) {
        int n=Integer.parseInt(s.strip());
        check(n>0 && n<=PlannerLimits.MAX_NUMBER,CAN_SO_DUONG_HOP_LE);
        return n;
    }

    public static long money(String s) {
        var m=Commands.COST.matcher(fold(s));
        check(m.matches(),SO_TIEN_CAN_DANG_50000_50K_HOAC);
        long factor="tr".equals(m.group(2))?PlannerLimits.MILLION:"k".equals(m.group(2))?PlannerLimits.THOUSAND:1;
        long n=new BigDecimal(m.group(1).replace(',','.')).multiply(BigDecimal.valueOf(factor)).longValueExact();
        check(n>0 && n<=PlannerLimits.MAX_MONEY,SO_TIEN_NGOAI_GIOI_HAN);
        return n;
    }

    public static String code() { return UUID.randomUUID().toString().substring(0,PlannerLimits.CODE_LENGTH); }

    public static String lines(Collection<?> values) {
        return values.isEmpty()?CHUA_CO_DU_LIEU:values.stream().map(Object::toString).collect(Collectors.joining("\n"));
    }
}
