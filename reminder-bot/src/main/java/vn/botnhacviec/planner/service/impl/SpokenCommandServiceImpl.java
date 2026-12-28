package vn.botnhacviec.planner.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.planner.constants.Commands;
import vn.botnhacviec.planner.constants.PlannerActions;
import vn.botnhacviec.planner.constants.PlannerLimits;
import vn.botnhacviec.planner.dto.PlannerAction;
import vn.botnhacviec.planner.dto.SpokenMatch;
import vn.botnhacviec.planner.service.SpokenCommandService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import static vn.botnhacviec.language.utils.ChatLanguage.fold;
import static vn.botnhacviec.planner.constants.SpokenPatterns.*;

/** Rank aligned slot sequences with the contextual classifier trained by scripts/planner-language. */
@Service
public class SpokenCommandServiceImpl implements SpokenCommandService {
    private static final String MODEL="/model/planner-vi.tsv";
    /** Dòng mẫu dùng được mà không cần việc vừa làm. */
    private static final String NO_CONTEXT="_";
    /** Mẫu bắt đầu bằng một ô trống nên câu nào cũng phải thử. */
    private static final String ANY_WORD="*";
    private record Frame(String context,PlannerAction action,Pattern pattern,List<Integer> slots,int literals) {}
    private final Map<String,Map<String,Integer>> weights=new HashMap<>();
    private final Map<String,List<Frame>> first=new HashMap<>();

    public SpokenCommandServiceImpl() throws IOException {
        var resource=getClass().getResourceAsStream(MODEL);
        try(var reader=new BufferedReader(new InputStreamReader(Objects.requireNonNull(resource),StandardCharsets.UTF_8))) {
            for(String line;(line=reader.readLine())!=null;) {
                var row=line.split("\t");
                if(row[0].equals("W")) weights.computeIfAbsent(row[1],k->new HashMap<>()).put(row[2],Integer.parseInt(row[3]));
                else add(row[1],row[2],row[3]);
            }
        }
    }

    private void add(String context,String label,String text) {
        var action=PlannerActions.find(label).orElseThrow();
        var pattern=new StringBuilder();
        var fields=new ArrayList<Integer>();
        var matcher=SLOT.matcher(text);
        int pos=0;
        while(matcher.find()) {
            pattern.append(Pattern.quote(text.substring(pos,matcher.start())));
            pattern.append(capture(matcher.group(1).charAt(0)));
            fields.add(Integer.valueOf(matcher.group(2)));
            pos=matcher.end();
        }
        pattern.append(Pattern.quote(text.substring(pos)));
        var key=text.startsWith("{")?ANY_WORD:text.split(" ",2)[0];
        first.computeIfAbsent(key,k->new ArrayList<>()).add(new Frame(context,action,Pattern.compile(pattern.toString()),
                fields,SLOT.matcher(text).replaceAll("").length()));
    }

    private Map<String,Integer> scores(String context,String text) {
        var features=new HashSet<String>();
        features.add("@"+context);
        var last="^";
        for(String word:NUMBER.matcher(text+" $").replaceAll("#").split(" ")) {
            features.add(word);
            features.add(last+"_"+word);
            if(!context.equals(NO_CONTEXT)) features.add(context+"/"+word);
            last=word;
        }
        var score=new HashMap<String,Integer>();
        for(String key:features) weights.getOrDefault(key,Map.of()).forEach((k,v)->score.merge(k,v,Integer::sum));
        return score;
    }

    @Override
    public SpokenMatch parse(String input,String previous) {
        if(input==null || input.length()>PlannerLimits.MAX_SPOKEN || input.contains("|") || input.contains("\n") || input.startsWith("/")) return null;
        String original=SPACE.matcher(PUNCT.matcher(Normalizer.normalize(input.strip(),Normalizer.Form.NFC)).replaceFirst("")).replaceAll(" ");
        String raw=fold(original);
        if(raw.length()!=original.length() || excluded(original,raw) || SPLIT_ADVANCE.matcher(raw).matches()) return null;
        var prefix=PREFIX.matcher(raw);
        int offset=prefix.find()?prefix.end():0;
        var rest=PUNCT.matcher(SUFFIX.matcher(raw.substring(offset)).replaceFirst("")).replaceFirst("").stripTrailing();
        var hit=match(original.substring(offset,offset+rest.length()),rest,previous);
        if(hit!=null) return hit;
        if(offset>0 || rest.length()<raw.length()) {
            var literal=match(original,raw,previous);
            if(literal!=null) return literal;
        }
        if(previous!=null) {
            var repair=REPAIR.matcher(rest);
            if(repair.find()) {
                var corrected=original.substring(offset+repair.end(),offset+rest.length());
                var revised=match(REVISED+corrected,fold(REVISED+corrected),previous);
                if(revised!=null && revised.continuation()) return revised;
            }
        }
        if(rest.contains(", ")) {
            String plain=original.substring(offset,offset+rest.length()).replace(", "," ");
            return match(plain,fold(plain),previous);
        }
        return null;
    }

    private SpokenMatch match(String original,String text,String previous) {
        var hits=new ArrayList<Frame>();
        for(String key:List.of(text.split(" ",2)[0],ANY_WORD)) for(var frame:first.getOrDefault(key,List.of())) {
            if(!frame.context.equals(NO_CONTEXT) && !frame.context.equals(previous)) continue;
            if(frame.pattern.matcher(text).matches()) hits.add(frame);
        }
        if(hits.isEmpty()) return null;
        var scores=scores(previous==null?NO_CONTEXT:previous,text);
        Frame best=hits.stream().max(Comparator.comparingInt(f->scores.getOrDefault(f.action.key(),0)+f.literals
                +(f.context.equals(NO_CONTEXT)?0:PlannerLimits.CONTINUATION_BONUS))).orElseThrow();
        var m=best.pattern.matcher(text);
        if(!m.matches()) return null;
        var values=new HashMap<Integer,String>();
        for(int i=0;i<best.slots.size();i++) {
            int index=best.slots.get(i);
            if(index<best.action.fields().size()) {
                String span=original.substring(m.start(i+1),m.end(i+1)).strip();
                if(span.endsWith(",")) span=span.substring(0,span.length()-1).strip();
                values.put(index,span);
            }
        }
        if(best.action.key().equals(PlannerActions.SPLIT_ORDER)) values.putIfAbsent(0,MARKET);
        if(best.action.key().equals(PlannerActions.OPEN_SHIFT) && text.contains("cho truc")) values.putIfAbsent(0,SHIFT);
        if(best.action.key().equals(PlannerActions.FOCUS_STEP)) values.put(0,text.startsWith("tam")?PHASE_PAUSE:
                text.startsWith("ket")?PHASE_END:text.startsWith("tiep")?PHASE_RESUME:PHASE_VIEW);
        if(best.action.key().equals(PlannerActions.IF_BUY) && !best.context.equals(PlannerActions.IF_BUY)) values.putIfAbsent(1,Commands.WITHIN_WEEK);
        return new SpokenMatch(best.action,values,!best.context.equals(NO_CONTEXT));
    }
}
