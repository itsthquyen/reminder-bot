package vn.botnhacviec.support;

import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import vn.botnhacviec.common.service.CryptoService;

import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tự chèn một dòng hợp lệ vào bảng bất kỳ của một người, dựa vào cấu trúc bảng thật; bảng cha thiếu thì chèn trước. */
public class RowFiller {

    public record Reference(String table, String column, String parent, boolean cascades) {
    }

    private record Column(String name, int type, int size, boolean optional) {
    }

    private static final String USERS = "app_user";

    private final JdbcTemplate db;
    private final CryptoService crypto;
    private int sequence;

    public RowFiller(JdbcTemplate db, CryptoService crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    /** Mọi cột trỏ tới một bảng. */
    public List<Reference> pointingAt(String parent) {
        return meta(m -> references(m.getExportedKeys(null, null, parent)));
    }

    /** Chèn một dòng của người này rồi trả về các giá trị đã chèn. */
    public Map<String, Object> insert(String table, long uid) {
        var parents = new LinkedHashMap<String, Reference>();
        for (var r : meta(m -> references(m.getImportedKeys(null, null, table)))) parents.put(r.column(), r);
        var values = new LinkedHashMap<String, Object>();
        for (var c : columns(table)) {
            var parent = parents.get(c.name());
            if (parent != null && parent.parent().equals(USERS)) values.put(c.name(), uid);
            else if (c.optional()) continue;
            else if (parent != null) values.put(c.name(), parentRow(parent.parent(), uid));
            else values.put(c.name(), sample(c));
        }
        db.update("insert into " + table + "(" + String.join(",", values.keySet()) + ") values (" + "?,".repeat(values.size()).replaceAll(",$", "") + ")", values.values().toArray());
        return values;
    }

    private Object parentRow(String parent, long uid) {
        String key = parent.equals("reminder") || !hasUser(parent) ? "" : " where user_id=" + uid;
        if (hasUser(parent) || parent.equals("workspace")) {
            key = parent.equals("workspace") ? " where owner_id=" + uid : " where user_id=" + uid;
            var found = db.queryForList("select max(id) from " + parent + key, Long.class);
            if (found.getFirst() != null) return found.getFirst();
        }
        insert(parent, uid);
        return db.queryForObject("select max(id) from " + parent + key, Long.class);
    }

    private boolean hasUser(String table) {
        return columns(table).stream().anyMatch(c -> c.name().equals("user_id"));
    }

    private Object sample(Column c) {
        sequence++;
        if (c.name().endsWith("_enc")) return crypto.encryptText("mẫu " + c.name() + " " + sequence);
        return switch (c.type()) {
            case Types.BOOLEAN, Types.BIT -> false;
            case Types.DATE -> LocalDate.of(2026, 1, 1).plusDays(sequence);
            case Types.TIME -> LocalTime.of(8, 0);
            case Types.TIMESTAMP, Types.TIMESTAMP_WITH_TIMEZONE -> java.sql.Timestamp.from(java.time.Instant.parse("2026-12-01T00:00:00Z"));
            case Types.VARCHAR, Types.CHAR, Types.LONGVARCHAR -> c.name().endsWith("_hash") ? UUID.randomUUID().toString() : ("T" + sequence).substring(0, Math.min(c.size(), ("T" + sequence).length()));
            default -> 1;
        };
    }

    private List<Column> columns(String table) {
        return meta(m -> {
            var out = new ArrayList<Column>();
            try (var rows = m.getColumns(null, "public", table, null)) {
                while (rows.next())
                    out.add(new Column(rows.getString("COLUMN_NAME"), rows.getInt("DATA_TYPE"), rows.getInt("COLUMN_SIZE"),
                            rows.getInt("NULLABLE") == DatabaseMetaData.columnNullable || "YES".equals(rows.getString("IS_AUTOINCREMENT")) || rows.getString("COLUMN_DEF") != null));
            }
            return out;
        });
    }

    private static List<Reference> references(ResultSet rows) throws java.sql.SQLException {
        var out = new ArrayList<Reference>();
        try (rows) {
            while (rows.next())
                out.add(new Reference(rows.getString("FKTABLE_NAME"), rows.getString("FKCOLUMN_NAME"), rows.getString("PKTABLE_NAME"), rows.getInt("DELETE_RULE") == DatabaseMetaData.importedKeyCascade));
        }
        return out;
    }

    private interface Question<T> {
        T ask(DatabaseMetaData meta) throws java.sql.SQLException;
    }

    private <T> T meta(Question<T> question) {
        return db.execute((ConnectionCallback<T>) c -> question.ask(c.getMetaData()));
    }
}
