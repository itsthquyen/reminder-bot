package vn.botnhacviec.planner.domain;

import vn.botnhacviec.planner.constants.PlannerLimits;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One encrypted aggregate per workspace. Changes are serialized on the workspace row. */
public class Board {
    public Map<String,Job> jobs = new LinkedHashMap<>();
    public Map<String,List<Job>> templates = new LinkedHashMap<>();
    public Timer timer;
    public LocalTime from=PlannerLimits.WORK_START, until=PlannerLimits.WORK_END;
    public Map<String,Claim> claims=new LinkedHashMap<>();
    public Map<String,Flow> flows=new LinkedHashMap<>();
    public Map<String,Stock> stocks=new LinkedHashMap<>();
    public Map<String,Recipe> recipes=new LinkedHashMap<>();
    public Map<String,String> prices=new LinkedHashMap<>();
    public Map<String,Long> meters=new LinkedHashMap<>();
    public Map<String,String> boxes=new LinkedHashMap<>(), places=new LinkedHashMap<>();
    public Map<String,Set<String>> bags=new LinkedHashMap<>(), packed=new LinkedHashMap<>();
    public Map<String,String> packingTemplates=new LinkedHashMap<>();
    public Map<String,Shift> shifts=new LinkedHashMap<>();
    public Map<String,Swap> swaps=new LinkedHashMap<>();
    public Map<String,String> minutes=new LinkedHashMap<>();
    public Map<String,Payment> payouts=new LinkedHashMap<>();
    public Map<String,Share> lists=new LinkedHashMap<>();
    public Map<String,List<String>> history=new LinkedHashMap<>();
    public Map<String,Long> volunteers=new LinkedHashMap<>();
    public Set<Long> reviewers=new LinkedHashSet<>();
    public Set<String> links=new LinkedHashSet<>();
    public long threshold=PlannerLimits.DEFAULT_APPROVAL_THRESHOLD;

    public static class Job {
        public String name,project="",after="",waiting="";
        public int estimate,priority=2;
        public long seconds;
        public Long waitingReminder;
        public LocalDate due;
        public boolean done;
    }
    public record Timer(String job, Instant start, long elapsed, int minutes) {}
    public record Claim(long amount,long returned,boolean company,List<String> receipts) {}
    public record Flow(LocalDate day,long amount) {}
    public record Stock(long amount,String unit,long minimum) {}
    public record Recipe(int portions,Map<String,Stock> ingredients) {}
    public static class Shift {
        public LocalDateTime start,end;
        public int capacity;
        public Set<Long> assigned=new LinkedHashSet<>();
        public List<Long> queue=new ArrayList<>();
        public Instant offerUntil;
    }
    public record Swap(String first,String second,long actor,long other) {}
    public record Payment(long fund,long amount,long author,Set<Long> votes,boolean paid) {}
    public record Share(String content,Map<Long,LocalDate> readers) {}
    public record Draft(String code,String command,String preview,long revision,long user,String chat,LocalDate day) {}
}
