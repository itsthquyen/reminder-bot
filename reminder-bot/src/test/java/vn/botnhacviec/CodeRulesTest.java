package vn.botnhacviec;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Giữ cấu trúc mã: service chỉ là interface, code ở Impl, SQL ở repository, câu chữ và mẫu nhận dạng ở constants.
 * Hàm ít nhánh, dòng ngắn, lớp không cần quá nhiều thành phần, các gói không gọi vòng nhau dù là vòng dài.
 * Chỗ cũ chưa sửa kịp nằm trong code-debt.txt. Con số ở đó chỉ được giảm.
 * Ghi lại sau khi giảm: chạy test với -Dcode.debt.write=true
 */
class CodeRulesTest {

    private static final Path MAIN = Path.of("src/main/java/vn/botnhacviec");
    private static final Path DEBT = Path.of("src/test/resources/code-debt.txt");
    private static final int MAX_METHOD_LINES = 60;
    private static final int MAX_CLASS_LINES = 400;
    private static final int MAX_BRANCHES = 20;
    private static final int MAX_LINE_LENGTH = 160;
    private static final int MAX_NEEDED = 10;

    private static final Pattern COMMENT = Pattern.compile("(?s)/\\*.*?\\*/|(?m)^\\s*//[^\\n]*");
    private static final Pattern TEXT = Pattern.compile("\"((?:[^\"\\\\\\n]|\\\\.)*)\"");
    private static final Pattern VIETNAMESE = Pattern.compile("[à-ỹđÀ-ỸĐ]");
    private static final Pattern SQL = Pattern.compile("(?is)^\\s*(?:select\\s.+\\sfrom|insert into|update \\w+ set|delete from|merge into)\\b.*");
    /** Mẫu viết thẳng: có ký hiệu của biểu thức chính quy. Chữ dùng để thay vào thì không tính. */
    private static final Pattern INLINE_REGEX = Pattern.compile("\\.(?:matches|replaceAll|replaceFirst)\\(\"(?=[^\"]*[\\\\\\[(|+*?^])[^\"]*[a-zA-Z]{2,}[^\"]*\"|Pattern\\.compile\\(\"");
    private static final Pattern TIME_NUMBER = Pattern.compile("getEpochSecond\\(\\) ?\\+ ?\\d{2,}|plusSeconds\\(\\d{2,}|\\bnow\\(\\) ?\\+ ?\\d{3,}");
    private static final Pattern HTTP_CODE = Pattern.compile("(?:new ApiException|ResponseEntity\\.status|setStatus)\\(\\d{3}");
    /** Đầu một hàm, kể cả khi danh sách tham số xuống dòng. */
    private static final Pattern METHOD = Pattern.compile("(?m)^ {4}(?! )(?:@\\w+(?:\\([^)]*\\))?\\s+)*(?:(?:public|private|protected|static|final|synchronized|default)\\s+)*"
            + "(?!return|new|if|for|while|switch|record|class|enum|interface)[\\w<>\\[\\],.? ]+\\s+(\\w+)\\([^;{}]*\\)\\s*(?:throws [\\w, ]+)?\\{");
    private static final Pattern BRANCH = Pattern.compile("\\b(?:if|for|while|case|catch)\\b|&&|\\|\\||\\?(?!>)");
    private static final Pattern NEEDED = Pattern.compile("(?m)^ {4}(?:private )?(?:final )?[A-Z][\\w<>, .]* \\w+;$");
    private static final Pattern MODULE_NAME = Pattern.compile("\\bvn\\.botnhacviec\\.([a-z]\\w*)\\.");

    /** Sổ thu chi: chỉ expense và ledger được ghi, account được xuất và xóa dữ liệu cá nhân. */
    private static final Pattern LEDGER_WRITE = Pattern.compile("(?i)(?:insert into|update|delete from) spending_entry\\b");
    private static final Pattern LEDGER_OWNERS = Pattern.compile("(?:expense|ledger|account)/.*");

    /** Tên quy tắc | file → số chỗ vi phạm. */
    private final Map<String, Integer> found = new TreeMap<>();

    @Test
    void codeFollowsTheAgreedStructure() throws IOException {
        for (Path file : sources()) check(file);
        findPackageCycles();
        if (Boolean.getBoolean("code.debt.write")) writeDebt();
        Map<String, Integer> allowed = readDebt();
        List<String> worse = new ArrayList<>();
        found.forEach((key, count) -> {
            int limit = allowed.getOrDefault(key, 0);
            if (count > limit) worse.add(key + ": " + count + " chỗ, chỉ được " + limit);
        });
        assertThat(worse).as("Mã mới phạm quy tắc trong Documents/16-KE-HOACH-REFACTOR.md, mục 5").isEmpty();
    }

    private void check(Path file) throws IOException {
        String path = MAIN.relativize(file).toString().replace('\\', '/');
        String source = Files.readString(file);
        String code = COMMENT.matcher(source).replaceAll("");
        String name = file.getFileName().toString().replace(".java", "");
        boolean implementation = path.contains("/impl/");
        boolean constants = path.contains("/constants/");

        if (path.matches(".*/service/[^/]+\\.java") && !code.contains("public interface " + name)) add("service phải là interface", path, 1);
        if (code.contains("@Service") && !(path.contains("/service/impl/") && name.endsWith("Impl"))) add("@Service chỉ ở service/impl", path, 1);
        if (path.matches(".*/(?:service|repository)/impl/[^/]+\\.java") && !(name.endsWith("Impl") && code.contains(" implements "))) add("lớp xử lý phải có interface và tên ...Impl", path, 1);
        if (code.contains("@Component") && path.matches(".*/(?:service|utils)/.*")) add("lớp xử lý phải có interface và tên ...Impl", path, 1);
        if (!constants) add("mã HTTP phải có tên", path, count(HTTP_CODE, code));
        if (!path.contains("/repository/impl/") && code.contains("JdbcTemplate")) add("JdbcTemplate chỉ ở repository/impl", path, 1);
        if (!implementation && !path.startsWith("config/") && Pattern.compile("import .*\\.impl\\.").matcher(code).find()) add("không gọi thẳng lớp Impl", path, 1);

        if (!LEDGER_OWNERS.matcher(path).matches()) add("ghi vào sổ thu chi phải qua gói ledger", path, count(LEDGER_WRITE, code));

        int text = 0;
        int sql = 0;
        var strings = TEXT.matcher(code.replaceAll("log\\.\\w+\\([^;]*;", "").replaceAll("(?m)^\\s*@.*$", ""));
        while (strings.find()) {
            if (SQL.matcher(strings.group(1)).matches()) sql++;
            else if (VIETNAMESE.matcher(strings.group(1)).find() && strings.group(1).strip().length() > 1) text++;
        }
        if (!path.contains("/repository/") && !constants) add("SQL chỉ ở repository/impl", path, sql);
        if (!constants && !path.startsWith("config/") && !path.contains("/dto/")) add("câu chữ phải ở constants", path, text);
        if (!constants) add("mẫu nhận dạng phải ở constants", path, count(INLINE_REGEX, code));
        if (!constants) add("thời hạn phải có tên", path, count(TIME_NUMBER, code));

        List<String> lines = source.lines().toList();
        if (!constants && lines.size() > MAX_CLASS_LINES) add("lớp quá " + MAX_CLASS_LINES + " dòng", path, lines.size());
        if (!constants) {
            add("dòng quá " + MAX_LINE_LENGTH + " ký tự", path, (int) lines.stream().filter(l -> l.length() > MAX_LINE_LENGTH).count());
            add("tên gói viết thẳng trong mã", path, (int) lines.stream().filter(l -> !l.startsWith("import ") && !l.startsWith("package ") && MODULE_NAME.matcher(l).find()).count());
            checkMethods(path, code);
        }
        if (implementation || path.contains("/rest/") || path.contains("/job/")) {
            int needed = count(NEEDED, code);
            if (needed > MAX_NEEDED) add("lớp cần quá " + MAX_NEEDED + " thành phần", path, needed);
        }
    }

    private void checkMethods(String path, String code) {
        String plain = TEXT.matcher(code).replaceAll("\"\"").replaceAll("'(?:[^'\\\\]|\\\\.)'", "' '").replaceAll("//.*", "");
        int tooLong = 0;
        var method = METHOD.matcher(plain);
        while (method.find()) {
            int end = method.end();
            for (int depth = 1; depth > 0 && end < plain.length(); end++) {
                if (plain.charAt(end) == '{') depth++;
                else if (plain.charAt(end) == '}') depth--;
            }
            if (plain.substring(method.start(), end).lines().count() > MAX_METHOD_LINES) tooLong++;
            int branches = count(BRANCH, plain.substring(method.end(), end)) + 1;
            if (branches > MAX_BRANCHES) add("hàm quá " + MAX_BRANCHES + " nhánh", path + " " + method.group(1), branches);
        }
        add("hàm quá " + MAX_METHOD_LINES + " dòng", path, tooLong);
    }

    private void findPackageCycles() throws IOException {
        Map<String, TreeSet<String>> uses = new TreeMap<>();
        for (Path file : sources()) {
            Path relative = MAIN.relativize(file);
            if (relative.getNameCount() < 2) continue;
            String module = relative.getName(0).toString();
            var match = MODULE_NAME.matcher(COMMENT.matcher(Files.readString(file)).replaceAll(""));
            while (match.find()) if (!match.group(1).equals(module)) uses.computeIfAbsent(module, k -> new TreeSet<>()).add(match.group(1));
        }
        uses.forEach((module, others) -> others.forEach(other -> {
            if (module.compareTo(other) < 0 && uses.getOrDefault(other, new TreeSet<>()).contains(module)) add("hai gói gọi vòng", module + " ↔ " + other, 1);
        }));
        // Vòng dài A → B → C → A: hai gói tới được nhau thì chung một cụm
        Map<String, TreeSet<String>> reach = new TreeMap<>();
        for (String module : uses.keySet()) reach.put(module, reachable(module, uses));
        var tangled = new TreeSet<String>();
        reach.forEach((module, all) -> { if (all.contains(module)) tangled.add(module); });
        tangled.forEach(module -> add("gói nằm trong cụm gọi vòng", module, 1));
    }

    private static TreeSet<String> reachable(String from, Map<String, TreeSet<String>> uses) {
        var seen = new TreeSet<String>();
        var next = new ArrayList<>(uses.getOrDefault(from, new TreeSet<>()));
        while (!next.isEmpty()) {
            String module = next.removeLast();
            if (seen.add(module)) next.addAll(uses.getOrDefault(module, new TreeSet<>()));
        }
        return seen;
    }

    private static int count(Pattern pattern, String code) {
        int n = 0;
        var match = pattern.matcher(code);
        while (match.find()) n++;
        return n;
    }

    private void add(String rule, String where, int count) {
        if (count > 0) found.merge(rule + " | " + where, count, Integer::sum);
    }

    private static List<Path> sources() throws IOException {
        try (var files = Files.walk(MAIN)) {
            return files.filter(p -> p.toString().endsWith(".java")).sorted().toList();
        }
    }

    private static Map<String, Integer> readDebt() throws IOException {
        Map<String, Integer> out = new TreeMap<>();
        for (String line : Files.readAllLines(DEBT)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            int cut = line.lastIndexOf(" | ");
            out.put(line.substring(0, cut), Integer.parseInt(line.substring(cut + 3).strip()));
        }
        return out;
    }

    private void writeDebt() throws IOException {
        var text = new StringBuilder("# Chỗ chưa theo quy tắc. Chỉ được giảm. Dạng: quy tắc | file | số chỗ\n");
        found.forEach((key, count) -> text.append(key).append(" | ").append(count).append('\n'));
        Files.writeString(DEBT, text);
    }
}
