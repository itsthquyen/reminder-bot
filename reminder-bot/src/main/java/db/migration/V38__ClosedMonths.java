package db.migration;

import java.sql.*;
import java.time.LocalDate;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.h2.api.Trigger;

/** All writers (including imports and the web API) must respect a closed ledger. */
public class V38__ClosedMonths extends BaseJavaMigration {
    @Override
    public void migrate(Context context) throws SQLException {
        Connection db = context.getConnection();
        try (Statement sql = db.createStatement()) {
            if ("H2".equals(db.getMetaData().getDatabaseProductName())) {
                sql.execute("CREATE TRIGGER protect_month BEFORE INSERT, UPDATE, DELETE ON spending_entry FOR EACH ROW CALL "
                        + "\"db.migration.V38__ClosedMonths$CheckMonth\"");
                return;
            }
            sql.execute("""
                CREATE FUNCTION planner_check_month(uid bigint, d date) RETURNS void AS $$
                BEGIN
                    PERFORM id FROM app_user WHERE id=uid FOR UPDATE;
                    IF EXISTS (SELECT 1 FROM planner_closed_month WHERE user_id=uid AND first_day=date_trunc('month',d)::date)
                    THEN RAISE EXCEPTION 'PLANNER_CLOSED_MONTH' USING ERRCODE='23514'; END IF;
                END; $$ LANGUAGE plpgsql
                """);
            sql.execute("""
                CREATE FUNCTION planner_guard() RETURNS trigger AS $$
                BEGIN
                    IF TG_OP <> 'INSERT' THEN PERFORM planner_check_month(OLD.user_id, OLD.spent_on); END IF;
                    IF TG_OP <> 'DELETE' THEN PERFORM planner_check_month(NEW.user_id, NEW.spent_on); RETURN NEW; END IF;
                    RETURN OLD;
                END; $$ LANGUAGE plpgsql
                """);
            sql.execute("CREATE TRIGGER protect_month BEFORE INSERT OR UPDATE OR DELETE ON spending_entry FOR EACH ROW EXECUTE FUNCTION planner_guard()");
        }
    }

    public static class CheckMonth implements Trigger {
        private int owner, day;

        public void init(Connection db,String schema,String name,String table,boolean before,int type) throws SQLException {
            try (var s=db.createStatement(); var rows=s.executeQuery("select * from spending_entry where 1=0")) {
                owner=rows.findColumn("user_id")-1;
                day=rows.findColumn("spent_on")-1;
            }
        }

        public void fire(Connection db,Object[] oldRow,Object[] newRow) throws SQLException {
            for (Object[] row : new Object[][]{oldRow,newRow}) {
                if (row==null) continue;
                try (var lock=db.prepareStatement("select id from app_user where id=? for update");
                     var check=db.prepareStatement("select 1 from planner_closed_month where user_id=? and first_day=?")) {
                    lock.setObject(1,row[owner]);
                    lock.executeQuery().close();
                    check.setObject(1,row[owner]);
                    check.setObject(2,LocalDate.parse(row[day].toString()).withDayOfMonth(1));
                    if (check.executeQuery().next()) throw new SQLException("PLANNER_CLOSED_MONTH","23514");
                }
            }
        }
    }
}
