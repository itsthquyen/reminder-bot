package vn.botnhacviec.planner.utils;

import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.constants.PlannerWords;

import java.util.Arrays;
import java.util.Objects;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.Commands.*;

/** Đổi tên lệnh và các câu nói quen thuộc thành lệnh /plan có dấu ngăn. */
public final class CommandReader {

    private CommandReader() {
    }

    private static String command(int feature) {
        return feature+SEPARATOR;
    }

    /** Số hiệu tính năng theo số hoặc theo tên gõ vào, -1 nếu không có. */
    public static int number(String name) {
        if (INDEX.matcher(name).matches()) return Integer.parseInt(name);
        for(int i=0;i<EXAMPLES.size();i++) {
            String example=EXAMPLES.get(i);
            if(fold(example.split(SPLIT)[0]).equals(fold(name))) return i+PlannerFeature.FIRST;
        }
        return -1;
    }

    /** Sửa lệnh đặt hẹn vừa xem trước theo câu nói tiếp. Null nếu câu không sửa gì. */
    public static String follow(String previous,String said) {
        String[] parts=previous.split(SPLIT);
        if(number(parts[0])!=PlannerFeature.APPOINTMENT || parts.length<4) return null;
        var duration=DURATION.matcher(said);
        var buffer=BUFFER.matcher(said);
        var change=CHANGE.matcher(said);
        if(duration.matches()) parts[2]=duration.group(1);
        else if(buffer.matches()) {
            parts=Arrays.copyOf(parts,5);
            parts[4]=buffer.group(1);
        } else if(change.matches()) {
            var time=switch(change.group(1)) {
                case "sang" -> MORNING;
                case "chieu" -> AFTERNOON;
                case "toi" -> EVENING;
                default -> change.group(1);
            };
            parts[1]=parts[1].substring(0,parts[1].lastIndexOf(' ')+1)+time;
            if(change.group(2)!=null) {
                parts=Arrays.copyOf(parts,5);
                parts[4]=change.group(2);
            }
        } else return null;
        return String.join(SEPARATOR,parts);
    }

    /** Lệnh /plan ứng với một câu nói quen thuộc. Null nếu không nhận ra. */
    public static String natural(String text) {
        String normalized=fold(text);
        if(text.contains(SEPARATOR) || text.contains("\n")) return null;
        if(CHANGE.matcher(normalized).matches() || DURATION.matcher(normalized).matches()
                || BUFFER.matcher(normalized).matches() || normalized.equals(DROP)) return ADJUST+normalized;
        if(LEFTOVER.matcher(normalized).matches()) return String.valueOf(PlannerFeature.OVERDUE);
        var m=PURCHASE.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.IF_BUY)+m.group(1)+(m.group(2).equals("k")?"k":"tr")+SEPARATOR+WITHIN_WEEK;
        m=STOCK.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.STOCK)+m.group(2)+SEPARATOR+m.group(1)+SEPARATOR+m.group(3).replace(" ","");
        m=MINIMUM.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.MINIMUM_STOCK)+m.group(2)+SEPARATOR+m.group(1).replace(" ","");
        m=METER.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.METER)+m.group(1)+SEPARATOR+m.group(2)+SEPARATOR+m.group(3);
        m=SESSIONS.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.SPLIT_SESSIONS)+m.group(2)+SEPARATOR+Math.multiplyExact(Integer.parseInt(m.group(1)),TimeUnits.MINUTES_PER_HOUR)+SEPARATOR+m.group(3)+SEPARATOR+WITHIN_WEEK;
        m=UNLINK.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.DEVICE)+PlannerWords.NGAT+SEPARATOR+m.group(1);
        m=LOCK_MONTH.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.CLOSE_MONTH)+m.group(2)+"-"+"%02d".formatted(Integer.parseInt(m.group(1)));
        m=HOME_PRICE.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.COMPARE_PRICES)+PlannerWords.GOI+SEPARATOR+m.group(1)+":"+m.group(2)+","+m.group(3)+":"+m.group(4);
        m=APPOINTMENT.matcher(normalized);
        if(m.matches() && !normalized.contains("?") && !normalized.contains(" neu ")) {
            long count="mot".equals(m.group(5))?1:Integer.parseInt(m.group(5));
            return command(PlannerFeature.APPOINTMENT)+m.group(1)+" "+m.group(2)+":"+Objects.requireNonNullElse(m.group(3),"00")
                    +SEPARATOR+count*("phut".equals(m.group(6))?1:TimeUnits.MINUTES_PER_HOUR)+SEPARATOR+text.substring(m.start(4),m.end(4));
        }
        m=FREE.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.FREE_TIME)+m.group(1)+SEPARATOR+m.group(2);
        m=SPARE.matcher(normalized);
        if(m.matches()) return command(PlannerFeature.SPARE_TIME)+m.group(1);
        return null;
    }
}
