package vn.botnhacviec.account.constants;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Các bảng của tính năng mới có dữ liệu riêng của người dùng. Thêm bảng có cột trỏ tới app_user thì phải khai ở đây,
 * nếu không xóa tài khoản sẽ lỗi hoặc sót dữ liệu; PersonalDataCoverageTest kiểm việc này.
 */
public final class PersonalTables {

    /**
     * Bảng của riêng một người, có cột user_id.
     *
     * @param keys các cột mà cùng một người không được có hai dòng trùng; rỗng khi mỗi người chỉ có một dòng
     * @param many false khi mỗi người chỉ có một dòng
     */
    public record Owned(String table, boolean many, List<String> keys) {
    }

    private static Owned one(String table) {
        return new Owned(table, false, List.of());
    }

    private static Owned many(String table, String... keys) {
        return new Owned(table, true, List.of(keys));
    }

    /** Các bảng có từ trước, xóa theo user_id; phần xuất và gộp của chúng nằm ở chỗ khác. */
    public static final List<String> CORE = List.of(
            "web_password", "web_session", "web_login", "link_code", "payment", "reminder", "conversation_feedback", "finance_budget", "finance_rule",
            "finance_session", "finance_receipt", "debt_event", "spending_part", "spending_entry", "personal_context", "personal_item", "finance_proposal", "shared_bill",
            "wallet_transfer", "finance_wallet", "spending_trip", "personal_debt", "chat_lesson", "shared_phrase", "note", "channel_account", "workspace_member");

    /** Bảng con đứng trước bảng cha. */
    public static final List<Owned> OWNED = List.of(
            many("planner_closed_month","first_day"), many("planner_cash"), many("planner_break","starts_at"), many("planner_device","device_hash"),
            many("reminder_nag"), one("reminder_nag_setting"), one("auto_ledger_setting"), many("auto_entry"), many("fixed_cost"), many("auto_notice", "topic"), one("autopilot_invite"), one("usual_keyboard"), many("owner_note"), one("money_habit"), many("news_sent", "story_id"), many("news_less", "topic", "tag"), many("news_reader", "topic"), many("reminder_care"), many("web_push_device"), many("snooze_use", "choice"), one("budget_alert_setting"), many("unusual_alert_log", "month_start", "category"), many("budget_alert_state", "month_start", "category"),
            many("budget_excluded_entry"), many("medicine"), one("bank_profile"), many("timetable_exception"), many("timetable_slot"), many("weather_rule"), one("rain_alert_setting"), many("rain_alert_time"),
            many("vehicle"), many("focus_session"), many("focus_round"), one("focus_goal"), many("kept_item"), one("calendar_feed"), many("price_watch"), one("price_watch_setting"),
            many("health_metric"), one("health_setting"), many("journal_entry", "entry_date"), one("journal_setting"), many("flashcard_review"), many("flashcard"), many("flashcard_deck"), one("flashcard_setting"),
            many("rent_room"), many("statement_import"), many("statement_rule"), one("statement_layout"), many("message_draft"), many("bank_feed_connection"), one("voice_setting"), one("ai_setting"), many("ai_request"),
            many("shared_list_watch", "household_id"), many("shopping_list"));

    /** Cột ghi ai làm trong dữ liệu dùng chung: giữ dòng cho người khác, chỉ bỏ tên người đã xóa tài khoản. */
    public static final Map<String, List<String>> SHARED = new LinkedHashMap<>();
    /** Mục trong tệp xuất → câu truy vấn. Mã nối lịch và khóa ngân hàng không xuất ra vì ai có tệp cũng dùng được. */
    public static final Map<String, String> EXPORT = new LinkedHashMap<>();

    static {
        SHARED.put("team_poll", List.of("created_by"));
        SHARED.put("team_poll_vote", List.of("user_id"));
        SHARED.put("team_fund", List.of("treasurer_id"));
        SHARED.put("team_fund_member", List.of("user_id"));
        SHARED.put("team_fund_entry", List.of("created_by"));
        SHARED.put("household", List.of("owner_id"));
        SHARED.put("household_member", List.of("user_id"));
        SHARED.put("household_entry", List.of("created_by"));
        SHARED.put("shopping_item", List.of("added_by", "assigned_to", "checked_by"));

        for (Owned t : OWNED) EXPORT.put(t.table(), "select * from " + t.table() + " where user_id=?");
        EXPORT.put("planner_device", "select device_hash as device_id from planner_device where user_id=?");
        EXPORT.put("planner_board", "select p.payload as board_enc from planner_board p join workspace w on w.id=p.workspace_id where w.type='PERSONAL' and w.owner_id=?");
        EXPORT.put("calendar_feed", "select show_titles,with_timetable,with_medicine,created_at,last_read_at from calendar_feed where user_id=?");
        EXPORT.put("bank_feed_connection", "select id,bank,channel,active,min_amount,direction,quiet,last_event_at,created_at from bank_feed_connection where user_id=?");
        EXPORT.put("web_push_device", "select id,created_at from web_push_device where user_id=?");
        child("shopping_item", "list_id", "shopping_list");
        child("medicine_dose_log", "medicine_id", "medicine");
        child("vehicle_plan", "vehicle_id", "vehicle");
        child("vehicle_service_log", "vehicle_id", "vehicle");
        child("rent_person", "room_id", "rent_room");
        child("rent_month", "room_id", "rent_room");
        child("statement_row", "import_id", "statement_import");
        child("bank_feed_event", "connection_id", "bank_feed_connection");
        EXPORT.put("rent_share", "select s.* from rent_share s join rent_month m on m.id=s.month_id join rent_room r on r.id=m.room_id where r.user_id=?");
        EXPORT.put("households", "select h.name_enc,m.role,m.used_at from household_member m join household h on h.id=m.household_id where m.user_id=?");
        EXPORT.put("household_entry", "select kind,amount,label_enc,category,booked_on,payer_enc from household_entry where created_by=?");
        EXPORT.put("team_poll_vote", "select v.poll_id,o.title_enc from team_poll_vote v left join team_poll_option o on o.id=v.option_id where v.user_id=?");
        EXPORT.put("team_fund_payment", "select f.name_enc,e.kind,e.status,e.amount,e.booked_on from team_fund_entry e join team_fund_member m on m.id=e.member_id join team_fund f on f.id=e.fund_id where m.user_id=?");
    }

    private static void child(String table, String key, String parent) {
        EXPORT.put(table, "select c.* from " + table + " c join " + parent + " p on p.id=c." + key + " where p.user_id=?");
    }

    private PersonalTables() {
    }
}
