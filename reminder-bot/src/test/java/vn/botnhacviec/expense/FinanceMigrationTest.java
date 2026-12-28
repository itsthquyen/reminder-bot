package vn.botnhacviec.expense;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import static org.assertj.core.api.Assertions.assertThat;

class FinanceMigrationTest {
    @Test
    void v10BalancesStaySeparateAndOpeningDoesNotCreateCashFlow() {
        var ds=new DriverManagerDataSource("jdbc:h2:mem:migrateDebts;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1","sa","");
        Flyway.configure().dataSource(ds).target("10").load().migrate();
        var db=new JdbcTemplate(ds);
        db.update("insert into app_user(id,created_at) values(1,current_timestamp),(2,current_timestamp)");
        db.update("insert into personal_debt(user_id,creditor_enc,amount) values(1,'opaque1',2060000),(2,'opaque2',800000)");
        var current=Flyway.configure().dataSource(ds).load();
        current.migrate();
        current.migrate();
        assertThat(db.queryForList("select after_vnd from debt_event order by user_id",Long.class)).containsExactly(2060000L,800000L);
        assertThat(db.queryForObject("select sum(paid) from debt_event",Long.class)).isZero();
        assertThat(db.queryForObject("select count(*) from spending_entry",Long.class)).isZero();
    }
}
