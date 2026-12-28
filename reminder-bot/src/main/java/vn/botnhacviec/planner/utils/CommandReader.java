package vn.botnhacviec.planner.utils;

import vn.botnhacviec.common.constants.TimeUnits;
import vn.botnhacviec.common.dto.Decision;
import vn.botnhacviec.planner.constants.PlannerFeature;
import vn.botnhacviec.planner.constants.PlannerWords;

import java.util.regex.Matcher;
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
        return Decision.firstOf(new NaturalCommand(text), null,
                CommandReader::askLater, CommandReader::homeAndMoney, CommandReader::plansAndMonths, CommandReader::appointments);
    }

    /** Câu đang đọc và những gì các bước trước đã biết. */
    private static final class NaturalCommand {
        private final String text;
        private String normalized;
        private Matcher m;

        private NaturalCommand(String text) {
            this.text = text;
        }
    }

    /** Câu có lệnh, dời giờ: để bộ khác đọc. */
    private static Decision<String> askLater(NaturalCommand turn) {
        turn.normalized=fold(turn.text);
        if(turn.text.contains(SEPARATOR) || turn.text.contains("\n")) return Decision.of(null);
        if(CHANGE.matcher(turn.normalized).matches() || DURATION.matcher(turn.normalized).matches()
                || BUFFER.matcher(turn.normalized).matches() || turn.normalized.equals(DROP)) return Decision.of(ADJUST+turn.normalized);
        if(LEFTOVER.matcher(turn.normalized).matches()) return Decision.of(String.valueOf(PlannerFeature.OVERDUE));
        return Decision.next();
    }

    /** Mua sắm, kho đồ, đồng hồ điện nước. */
    private static Decision<String> homeAndMoney(NaturalCommand turn) {
        turn.m=PURCHASE.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.IF_BUY)+turn.m.group(1)+(turn.m.group(2).equals("k")?"k":"tr")+SEPARATOR+WITHIN_WEEK);
        turn.m=STOCK.matcher(turn.normalized);
        if(turn.m.matches())
            return Decision.of(command(PlannerFeature.STOCK)+turn.m.group(2)+SEPARATOR+turn.m.group(1)+SEPARATOR+turn.m.group(3).replace(" ",""));
        turn.m=MINIMUM.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.MINIMUM_STOCK)+turn.m.group(2)+SEPARATOR+turn.m.group(1).replace(" ",""));
        turn.m=METER.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.METER)+turn.m.group(1)+SEPARATOR+turn.m.group(2)+SEPARATOR+turn.m.group(3));
        return Decision.next();
    }

    /** Chia buổi, khóa tháng, so giá. */
    private static Decision<String> plansAndMonths(NaturalCommand turn) {
        turn.m=SESSIONS.matcher(turn.normalized);
        if(turn.m.matches())
            return Decision.of(command(PlannerFeature.SPLIT_SESSIONS)+turn.m.group(2)+SEPARATOR+Math.multiplyExact(
                    Integer.parseInt(turn.m.group(1)),TimeUnits.MINUTES_PER_HOUR)+SEPARATOR+turn.m.group(3)+SEPARATOR+WITHIN_WEEK);
        turn.m=UNLINK.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.DEVICE)+PlannerWords.NGAT+SEPARATOR+turn.m.group(1));
        turn.m=LOCK_MONTH.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.CLOSE_MONTH)+turn.m.group(2)+"-"+"%02d".formatted(Integer.parseInt(turn.m.group(1))));
        turn.m=HOME_PRICE.matcher(turn.normalized);
        if(turn.m.matches())
            return Decision.of(command(PlannerFeature.COMPARE_PRICES)+PlannerWords.GOI+SEPARATOR+turn.m.group(1)+":"+turn.m.group(
                    2)+","+turn.m.group(3)+":"+turn.m.group(4));
        return Decision.next();
    }

    /** Hẹn, giờ rảnh. */
    private static Decision<String> appointments(NaturalCommand turn) {
        turn.m=APPOINTMENT.matcher(turn.normalized);
        if(turn.m.matches() && !turn.normalized.contains("?") && !turn.normalized.contains(" neu ")) {
            long count="mot".equals(turn.m.group(5))?1:Integer.parseInt(turn.m.group(5));
            return Decision.of(command(PlannerFeature.APPOINTMENT)+turn.m.group(1)+" "+turn.m.group(2)+":"+Objects.requireNonNullElse(turn.m.group(3),"00")
                    +SEPARATOR+count*("phut".equals(turn.m.group(6))?1:TimeUnits.MINUTES_PER_HOUR)+SEPARATOR+turn.text.substring(
                            turn.m.start(4),turn.m.end(4)));
        }
        turn.m=FREE.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.FREE_TIME)+turn.m.group(1)+SEPARATOR+turn.m.group(2));
        turn.m=SPARE.matcher(turn.normalized);
        if(turn.m.matches()) return Decision.of(command(PlannerFeature.SPARE_TIME)+turn.m.group(1));
        return Decision.of(null);
    }
}
