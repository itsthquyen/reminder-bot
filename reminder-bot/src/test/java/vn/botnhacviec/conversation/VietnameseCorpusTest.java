package vn.botnhacviec.conversation;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

/** Hand-labelled synthetic text. No production input is copied into these files. */
class VietnameseCorpusTest extends FlowTestBase {
    record Slots(long amount,String person,Integer days,Integer hour,Integer minute,String answer) {}
    record Example(String id,List<String> turns,String intent,Slots slots,int writes) {}
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock time;
    @Autowired CryptoService crypto;
    private static final Instant NOW=Instant.parse("2026-12-16T03:00:00Z");

    @Test void practice() throws IOException { verify("practice",1440); }
    @Test void challenge() throws IOException { verify("challenge",360); }
    @Test void development() throws IOException { verify("development",480); }
    @Test void evaluation() throws IOException { verify("evaluation",120); }

    private void verify(String name,int count) throws IOException {
        var results=new TreeMap<String,int[]>();
        var failures=new ArrayList<String>();
        Set<String> seen=new HashSet<>();
        try(var file=new BufferedReader(new InputStreamReader(Objects.requireNonNull(
                getClass().getResourceAsStream("/corpus/"+name+".jsonl")),StandardCharsets.UTF_8))) {
            for(String line:file.lines().toList()) {
                var row=json.readValue(line,Example.class);
                assertThat(seen.add(row.id())).isTrue();
                int[] scores=results.computeIfAbsent(row.id().split("-")[0],k->new int[2]);
                scores[1]++;
                try {
                    check(row);
                    scores[0]++;
                } catch(AssertionError e) {
                    failures.add(row.id()+" "+e.getMessage().replaceAll("\\s+"," ").strip());
                }
            }
        }
        assertThat(seen).hasSize(count);
        results.forEach((k,v)->System.out.printf(Locale.ROOT,"CORPUS %s %s %d/%d %.1f%%%n",name,k,v[0],v[1],100.0*v[0]/v[1]));
        assertThat(failures).as("%s: %d incorrect, first examples %s",name,failures.size(),failures.stream().limit(12).toList()).isEmpty();
    }

    private void check(Example row) {
        time.set(NOW);
        String chat=UUID.randomUUID().toString();
        for(String text:row.turns())
            conversation.handle(IncomingMessage.text(Channel.TELEGRAM,chat,chat,true,"Tester",text));
        long uid=db.queryForObject("select user_id from channel_account where external_user_id=?",Long.class,chat);
        var totals=db.queryForMap("""
                select (select count(*) from spending_entry where user_id=?) as entries,
                       (select count(*) from debt_event where user_id=?) as debts,
                       (select count(*) from reminder where user_id=?) as reminders,
                       (select count(*) from note where user_id=?) as notes
                """,uid,uid,uid,uid);
        long writes=totals.values().stream().mapToLong(v->((Number)v).longValue()).sum();
        assertThat(writes).as("writes").isEqualTo(row.writes());
        var slots=row.slots();
        switch(row.intent()) {
            case "expense","income" -> {
                var values=db.queryForList("select amount from spending_entry where user_id=? and is_income=?",
                        Long.class,uid,row.intent().equals("income"));
                assertThat(values).containsExactly(slots.amount());
            }
            case "debt","collect" -> {
                var balances=db.queryForList("select amount,creditor_enc from personal_debt where user_id=? and receivable=? and closed=false",
                        uid,row.intent().equals("collect"));
                assertThat(balances).hasSize(1);
                assertThat(((Number)balances.getFirst().get("amount")).longValue()).isEqualTo(slots.amount());
                if(slots.person()!=null) assertThat(crypto.decryptText((String)balances.getFirst().get("creditor_enc"))).isEqualTo(slots.person());
            }
            case "schedule" -> {
                var expected=LocalDate.of(2026,12,16).plusDays(slots.days()).atTime(slots.hour(),slots.minute()).atZone(ZoneId.of("Asia/Ho_Chi_Minh"));
                var values=db.query("select event_at from reminder where user_id=?",(rs,n)->rs.getTimestamp(1).toInstant(),uid);
                assertThat(values).containsExactly(expected.toInstant());
            }
            case "note" -> assertThat(((Number)totals.get("notes")).longValue()).isOne();
            case "unchanged" -> assertThat(writes).isZero();
            default -> throw new AssertionError(row.intent());
        }
        if(slots.answer()!=null) assertThat(tg.last(chat).text()).contains(slots.answer());
    }
}
