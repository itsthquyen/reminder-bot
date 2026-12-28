package vn.botnhacviec.planner.domain;

import vn.botnhacviec.planner.dto.PlannerOption;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Một việc trong menu /plan đang được hỏi từng bước.
 *
 * @param values  câu trả lời đã có; bước đang hỏi là {@code values.size()}
 * @param options các nút đang hiện ở bước này
 */
public record PlannerForm(String code, String action, long scope, long user, String chat, List<String> values,
                          List<PlannerOption> options, Map<Integer, String> seeds) {
    public PlannerForm(String code,String action,long scope,long user,String chat,List<String> values,List<PlannerOption> options) {
        this(code,action,scope,user,chat,values,options,null);
    }

    public PlannerForm answered(String value) {
        var all = new ArrayList<>(values);
        all.add(value);
        return new PlannerForm(code, action, scope, user, chat, all, List.of(),seeds);
    }

    public PlannerForm showing(List<PlannerOption> shown) {
        return new PlannerForm(code, action, scope, user, chat, values, List.copyOf(shown),seeds);
    }

    /** Các ô đã có câu trả lời, để câu nói tiếp theo sửa lại một phần. */
    public Map<Integer, String> reusable() {
        var raw = new HashMap<Integer, String>();
        for (int i = 0; i < values.size(); i++) if (!values.get(i).isEmpty()) raw.put(i, values.get(i));
        return raw;
    }
}
