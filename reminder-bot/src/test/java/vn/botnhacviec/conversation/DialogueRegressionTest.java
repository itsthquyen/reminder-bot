package vn.botnhacviec.conversation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

class DialogueRegressionTest extends FlowTestBase {
    record Expected(Long out, Long owe, Long due, Integer hour,String content) {}
    record Turn(String text, Expected expect,String reply) {}
    record Story(String id,List<Turn> turns) {}
    @Autowired ConversationService bot;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate db;

    @Test void dialogues() throws Exception { check("dialogues",2400); }
    @Test void contrast() throws Exception { check("contrast",600); }

    private void check(String file,int size) throws Exception {
        clock.set(Instant.parse("2026-12-16T03:00:00Z"));
        Map<String,String> failures=new TreeMap<>();
        Map<String,Integer> counts=new TreeMap<>();
        var unique=new HashSet<String>();
        try(var lines=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                getClass().getResourceAsStream("/corpus/"+file+".jsonl")),StandardCharsets.UTF_8))) {
            for(String line:lines.lines().toList()) {
                Story story=json.readValue(line,Story.class);
                assertThat(unique.add(story.id())).isTrue();
                String key=story.id().substring(0,story.id().lastIndexOf('-'));
                try { run(story); }
                catch(AssertionError e) {
                    failures.putIfAbsent(key,story.id()+" "+e.getMessage().replaceAll("\\s+"," ").strip());
                    counts.merge(key,1,Integer::sum);
                }
            }
        }
        assertThat(unique).hasSize(size);
        int failed=counts.values().stream().mapToInt(Integer::intValue).sum();
        System.out.println("DIALOGUES "+file+" "+(size-failed)+"/"+size);
        failures.forEach((k,v)->System.out.println("MISS "+k+" x"+counts.get(k)+" "+v.substring(0,Math.min(200,v.length()))));
        assertThat(failed).isZero();
    }

    private void run(Story story) {
        String chat=UUID.randomUUID().toString();
        long out=0,owe=0,due=0;
        Integer hour=null;
        String content=null;
        Long uid=null;
        int step=0;
        for(var turn:story.turns()) {
            step++;
            bot.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"An",turn.text()));
            if(uid==null) uid=db.queryForObject("select user_id from channel_account where external_user_id=?",Long.class,chat);
            var e=turn.expect();
            if(e.out()!=null)out=e.out();
            if(e.owe()!=null)owe=e.owe();
            if(e.due()!=null)due=e.due();
            if(e.hour()!=null)hour=e.hour();
            if(e.content()!=null)content=e.content();
            long[] actual=db.queryForObject("""
                select (select coalesce(sum(amount),0) from spending_entry where user_id=? and is_income=false),
                       (select coalesce(sum(amount),0) from personal_debt where user_id=? and closed=false and receivable=false),
                       (select coalesce(sum(amount),0) from personal_debt where user_id=? and closed=false and receivable=true),
                       (select count(*) from spending_entry where user_id=? and is_income=true),
                       (select count(*) from reminder where user_id=?),
                       (select count(*) from note where user_id=?)
                """,(r,i)->new long[]{r.getLong(1),r.getLong(2),r.getLong(3),r.getLong(4),r.getLong(5),r.getLong(6)},uid,uid,uid,uid,uid,uid);
            assertThat(actual).as("turn "+step+" "+turn.text()).containsExactly(out,owe,due,0,hour==null?0:1,0);
            if(hour!=null){
                var row=db.queryForObject("select event_at,content from reminder where user_id=?",
                        (r,i)->Map.entry(r.getTimestamp(1).toInstant(),r.getString(2)),uid);
                Instant at=row.getKey();
                assertThat(at).as(turn.text()).isEqualTo(LocalDate.of(2026,12,17).atTime(hour,0).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
                assertThat(row.getValue()).isEqualToIgnoringCase(content);
            }
            if(turn.reply()!=null) assertThat(tg.last(chat).text()).as(turn.text()).containsIgnoringCase(turn.reply());
        }
    }
}
