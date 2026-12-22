package vn.botnhacviec.account.service.impl;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.account.service.AccountGuardService;
import vn.botnhacviec.account.service.PersonalDataService;
import vn.botnhacviec.common.service.CryptoService;
import vn.botnhacviec.note.service.AssistantService;
import vn.botnhacviec.note.service.NoteService;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.sql.DataSource;

@Service
public class PersonalDataServiceImpl implements PersonalDataService {
    private final JdbcTemplate db;
    private final AccountGuardService guard;
    private final CryptoService crypto;
    private final NoteService notes;
    private final AssistantService assistant;
    private final ObjectMapper json;

    public PersonalDataServiceImpl(DataSource source, AccountGuardService guard, CryptoService crypto, NoteService notes,
                        AssistantService assistant, ObjectMapper json) {
        this.db = new JdbcTemplate(source);
        this.guard = guard;
        this.crypto = crypto;
        this.notes = notes;
        this.assistant = assistant;
        this.json = json;
    }

    private List<Map<String,Object>> rows(String sql, long uid) {
        var rows = db.queryForList(sql,uid);
        for(var row: rows) {
            for(String key:List.copyOf(row.keySet())) {
                Object value = row.get(key);
                if(key.endsWith("_enc")) {
                    row.remove(key);
                    row.put(key.substring(0,key.length()-4),crypto.decryptText((String)value));
                } else if (value != null && !(value instanceof String || value instanceof Number || value instanceof Boolean))
                    row.put(key,value.toString());
            }
        }
        return rows;
    }

    @Override
    @Transactional
    public void export(long uid, OutputStream output) throws IOException {
        guard.lockRow(uid);
        Map<String,Object> data = new LinkedHashMap<>();
        data.put("login",rows("select login_name from web_password where user_id=?",uid));
        data.put("profile",rows("select id,display_name,email,timezone,digest_time,quiet_from,quiet_to,created_at from app_user where id=?",uid));
        data.put("channels",rows("select channel,external_user_id,username,created_at,last_inbound_at from channel_account where user_id=?",uid));
        data.put("reminders",rows("select id,debt_id,content,source_text,event_at,fire_at,recurrence,status,created_at from reminder where user_id=?",uid));
        data.put("conversationFeedback",rows("select observed_on,reason,occurrences from conversation_feedback where user_id=?",uid));
        data.put("organizer",rows("select * from personal_item where user_id=?",uid));
        data.put("organizerEvents",rows("select e.* from personal_event e join personal_item p on e.item_id=p.id where p.user_id=?",uid));
        data.put("documents",rows("select d.item_id,d.file_size,d.media_type from personal_document d join personal_item p on d.item_id=p.id where p.user_id=?",uid));
        data.put("budgets",rows("select id,month_start,category,amount from finance_budget where user_id=?",uid));
        data.put("categoryRules",rows("select id,phrase_enc,category from finance_rule where user_id=?",uid));
        data.put("wallets",rows("select id,name_enc,opening,is_default,archived from finance_wallet where user_id=?",uid));
        data.put("transfers",rows("select id,source_id,destination_id,amount,booked_on from wallet_transfer where user_id=?",uid));
        data.put("sharedBills",rows("select id,wallet_id,trip_id,label_enc,booked_on,total,own_share,reversed_at from shared_bill where user_id=?",uid));
        data.put("debts",rows("select id,creditor_enc,receivable,case when closed then 0 else amount end as amount,closed from personal_debt where user_id=?",uid));
        data.put("debtEvents",rows("select id,debt_id,kind,before_vnd,after_vnd,paid,occurred_on,reversal_of,wallet_id,bill_id from debt_event where user_id=?",uid));
        data.put("allocations",rows("select entry_id,label_enc,amount,remainder from spending_part where user_id=?",uid));
        data.put("trips",rows("select id,title_enc,active from spending_trip where user_id=?",uid));
        data.put("transactions",rows("select id,trip_id,spent_on,amount,is_income,refund_of,category_override,label_enc,wallet_id,bill_id,transfer_id from spending_entry where user_id=?",uid));
        data.put("lessons",rows("select id,trigger_enc,meaning_enc from chat_lesson where user_id=?",uid));
        data.put("sharedPhrases",rows("select id,phrase_enc,created_at from shared_phrase where user_id=?",uid));
        data.put("memberships",rows("select workspace_id,role,joined_at from workspace_member where user_id=?",uid));
        data.put("workspaces",rows("select id,name,type,plan,created_at from workspace where owner_id=?",uid));
        data.put("tasks",rows("select id,title,status,deadline,created_at from task where ? in (created_by,assignee_id)",uid));
        data.put("payments",rows("select id,code,amount,status,created_at,paid_at from payment where user_id=?",uid));
        data.put("deliveries",rows("select reminder_id,sent_at,success from delivery_log where reminder_id in (select id from reminder where user_id=?)",uid));
        var entries = new ArrayList<Map<String,Object>>();
        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            for(var doc:db.queryForList("select d.item_id,d.data_enc,p.title_enc from personal_document d join personal_item p on p.id=d.item_id where p.user_id=?",uid)) {
                String name=crypto.decryptText((String)doc.get("title_enc")).replaceAll("[^\\p{L}0-9._ -]","_");
                zip.putNextEntry(new ZipEntry("documents/"+doc.get("item_id")+"-"+name));
                zip.write(crypto.decrypt(Base64.getDecoder().decode((String)doc.get("data_enc"))));
                zip.closeEntry();
            }
            for(var n:notes.all(uid)) {
                Map<String,Object> item = new LinkedHashMap<>();
                item.put("id",n.id());
                item.put("createdAt",n.createdAt().toString());
                item.put("text",n.content());
                item.put("aiText",n.aiText());
                if(n.isPhoto()) {
                    String ext = switch (Objects.toString(n.mediaType(),"")) {
                        case "image/png" -> ".png";
                        case "image/webp" -> ".webp";
                        case "image/gif" -> ".gif";
                        default -> ".jpg";
                    };
                    String name = "photos/"+n.id()+ext;
                    var bytes = notes.readBackup(n);
                    if(bytes.isPresent()) {
                        item.put("photo",name);
                        zip.putNextEntry(new ZipEntry(name));
                        zip.write(bytes.get());
                        zip.closeEntry();
                    } else item.put("photoUnavailable",true);
                }
                entries.add(item);
            }
            data.put("notes",entries);
            zip.putNextEntry(new ZipEntry("account.json"));
            zip.write(json.writeValueAsBytes(data));
            zip.closeEntry();
        }
    }

    @Override
    @Transactional
    public void erase(long uid) {
        guard.lockRow(uid);
        for(String path:db.queryForList("select media_path from note where user_id=? and media_path is not null",String.class,uid))
            guard.queueDeletion(path);
        db.update("delete from delivery_log where reminder_id in (select id from reminder where user_id=?) or account_id in (select id from channel_account where user_id=?)",uid,uid);
        db.update("delete from pending_choice where account_id in (select id from channel_account where user_id=?)",uid);
        db.update("delete from share_link where created_by=?",uid);
        for(String table:List.of("web_password","web_session","web_login","link_code","payment","reminder","conversation_feedback","finance_budget","finance_rule","finance_session","finance_receipt","debt_event","spending_part","spending_entry",
                "personal_context","personal_item","finance_proposal","shared_bill","wallet_transfer","finance_wallet","spending_trip","personal_debt","chat_lesson","shared_phrase","note","channel_account","workspace_member"))
            db.update("delete from "+table+" where user_id=?",uid);
        db.update("update task set assignee_id=null where assignee_id=?",uid);
        // Không xóa dữ liệu của thành viên khác, không gán tác giả cũ cho người mới.
        for(long ws:db.queryForList("select id from workspace where owner_id=?",Long.class,uid)) {
            var others = db.queryForList("select user_id from workspace_member where workspace_id=? order by joined_at,user_id",Long.class,ws);
            if (!others.isEmpty()) {
                long owner = others.getFirst();
                db.update("update workspace set owner_id=? where id=?",owner,ws);
                db.update("update workspace_member set role='OWNER' where workspace_id=? and user_id=?",ws,owner);
            } else {
                db.update("delete from share_link where workspace_id=?",ws);
                db.update("delete from workspace_chat where workspace_id=?",ws);
                db.update("delete from task where workspace_id=?",ws);
                db.update("delete from workspace where id=?",ws);
            }
        }
        if(db.queryForObject("select count(*) from task where created_by=?",Long.class,uid)>0)
            db.update("update app_user set display_name='Thành viên đã xóa',email=null,timezone='UTC',digest_time=null,quiet_from=null,quiet_to=null,last_digest_on=null,pin_hash=null,pin_failures=0,pin_retry_at=0,suspended=false,created_at=current_timestamp where id=?",uid);
        else db.update("delete from app_user where id=?",uid);
        assistant.clearMemory(uid);
    }
}
