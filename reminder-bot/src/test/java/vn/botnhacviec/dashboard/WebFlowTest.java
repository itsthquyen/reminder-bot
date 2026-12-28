package vn.botnhacviec.dashboard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.conversation.service.ConversationService;
import vn.botnhacviec.support.FakeChannelAdapter;
import vn.botnhacviec.support.FlowTestBase;
import vn.botnhacviec.support.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web dashboard: đăng nhập qua link từ bot, API nhắc việc / lịch / ghi chú / nhóm / cài đặt, phân quyền. */
@AutoConfigureMockMvc
class WebFlowTest extends FlowTestBase {

    private static final Pattern LOGIN = Pattern.compile("#/login\\?t=([A-Za-z0-9_-]+)");
    private static final Pattern TOKEN = Pattern.compile("\"token\":\"([^\"]+)\"");

    @Autowired MockMvc mvc;
    @Autowired ConversationService conversation;
    @Autowired FakeChannelAdapter tg;
    @Autowired MutableClock clock;

    private String chat;

    @BeforeEach
    void setUp() {
        clock.set(Instant.parse("2026-12-15T03:00:00Z")); // 10:00 Thứ Ba 15/12 giờ VN
        chat = String.valueOf(ThreadLocalRandom.current().nextLong(1_000_000, 1_000_000_000));
    }

    private void say(String userId, String text) {
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, userId, userId, true, "Minh", text));
    }

    /** Nhắn /dangnhap cho bot → mở link → nhận token phiên. */
    private String login(String userId) throws Exception {
        say(userId, "/dangnhap");
        Matcher m = LOGIN.matcher(tg.last(userId).text());
        assertThat(m.find()).isTrue();
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + m.group(1) + "\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Matcher t = TOKEN.matcher(body);
        assertThat(t.find()).isTrue();
        return t.group(1);
    }

    private ResultActions call(String token, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req)
            throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON));
    }

    // ------------------------------------------------------------------ đăng nhập

    @Test
    void loginAliasReplacesUnusedLink() throws Exception {
        say(chat, "/dangnhap");
        String old = tg.last(chat).dashboardLink().split("t=")[1];
        say(chat, "/login");
        String fresh = tg.last(chat).dashboardLink().split("t=")[1];
        assertThat(fresh).isNotEqualTo(old);
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + old + "\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + fresh + "\"}")).andExpect(status().isOk());
    }

    @Test
    void debtApiMatchesChatAndChecksVersion() throws Exception {
        String t=login(chat),other=login(chat+"8");
        say(chat,"Tôi nợ Séc 2tr060k");
        String url="/api/app/debts";
        String json=call(t,get(url)).andExpect(jsonPath("$[0].amount").value(2060000))
                .andReturn().getResponse().getContentAsString();
        long id=new tools.jackson.databind.ObjectMapper().readTree(json).get(0).get("id").asLong();
        String payment=url+"/"+id+"/repayments", key=java.util.UUID.randomUUID().toString();
        String body="{\"amountVnd\":500000,\"expectedVersion\":0}";
        call(other,get(url+"/"+id+"/events")).andExpect(status().isNotFound());
        for(int i=0;i<2;i++) call(t,post(payment).header("Idempotency-Key",key).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.afterVnd").value(1560000));
        call(t,post(payment).header("Idempotency-Key",java.util.UUID.randomUUID()).content(body))
                .andExpect(status().isConflict());
        call(t,get("/api/app/finance")).andExpect(jsonPath("$.repayments").value(500000))
                .andExpect(jsonPath("$.expense").value(0));
        say(chat,"tôi nợ ai?");
        assertThat(tg.last(chat).text()).contains("1.560.000 đ");
        call(t,post("/api/app/ask").content("{\"text\":\"Tôi nợ ai?\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("1.560.000")));
        String history=call(t,get(url+"/"+id+"/events")).andReturn().getResponse().getContentAsString();
        long eventId=new tools.jackson.databind.ObjectMapper().readTree(history).get(0).get("id").asLong();
        String undo="/api/app/debt-events/"+eventId+"/reverse";
        String undoKey=java.util.UUID.randomUUID().toString();
        for(int i=0;i<2;i++) call(t,post(undo).header("Idempotency-Key",undoKey).content("{\"expectedVersion\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.afterVnd").value(2060000));
        call(t,get("/api/app/finance")).andExpect(jsonPath("$.repayments").value(0));
    }

    @Test
    void forgetOnlyTemporaryContext() throws Exception {
        String t=login(chat);
        say(chat,"tôi nợ Nam 2tr");
        say(chat,"đã trả hết nợ Nam");
        call(t,delete("/api/app/account/context")).andExpect(status().isNoContent());
        say(chat,"đồng ý");
        say(chat,"tôi nợ ai?");
        assertThat(tg.last(chat).text()).contains("2.000.000 đ");
    }

    @Test
    void debtReportsAreReadOnlyAndKeepBothDirections() throws Exception {
        String token=login(chat);
        say(chat,"vay Nam 1tr");
        say(chat,"Nam mượn tôi 500k");
        say(chat,"Nam trả tôi 100k");
        call(token,post("/api/app/ask").content("{\"text\":\"tôi vay của ai?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Tổng nợ 1.000.000 đ")));
        call(token,post("/api/app/ask").content("{\"text\":\"tháng này đã thu hồi nợ bao nhiêu?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Nam · 100.000 đ")));
        call(token,post("/api/app/ask").content("{\"text\":\"Nam trả tôi 200k\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("chỉ tra cứu")));
        call(token,post("/api/app/ask").content("{\"text\":\"Nam còn thiếu tôi bn?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("400.000 đ")));
    }

    @Test
    void expenseDetailsAndCategoryFollowUp() throws Exception {
        String token=login(chat);
        say(chat,"đổ xăng 90k");
        say(chat,"gửi xe 10k");
        call(token,get("/api/app/finance"))
                .andExpect(jsonPath("$.expenseCategories").isArray())
                .andExpect(jsonPath("$.entries[0].category").value("Đi lại"))
                .andExpect(jsonPath("$.entries[0].subcategory").value("Gửi xe"));
        call(token,post("/api/app/ask").content("{\"text\":\"tiền xăng tháng này\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Tổng chi 90.000 đ")));
        call(token,post("/api/app/ask").content("{\"text\":\"còn gửi xe?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Tổng chi 10.000 đ")));
    }

    @Test
    void askFollowsIncomeSource() throws Exception {
        String token=login(chat);
        say(chat,"chạy Grab 220k");
        say(chat,"chạy Shopee 510k");
        say(chat,"hôm qua chạy Grab 100k");
        call(token,post("/api/app/ask").content("{\"text\":\"thu shoppe hôm nay\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Tổng thu 510.000 đ")));
        call(token,post("/api/app/ask").content("{\"text\":\"còn Grab thì sao?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Tổng thu 220.000 đ")));
        call(token,post("/api/app/ask").content("{\"text\":\"còn hôm qua?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("Tổng thu 100.000 đ")));
    }

    @Test
    void askFollowsReadOnlyReport() throws Exception {
        String t=login(chat);
        say(chat,"ăn sáng 50k");
        say(chat,"taxi 70k");
        say(chat,"hôm qua ăn phở 65k");
        String ask="/api/app/ask";
        call(t,post(ask).content("{\"text\":\"tiền ăn hôm nay bao nhiêu?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("50.000 đ")));
        call(t,post(ask).content("{\"text\":\"còn hôm qua?\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("65.000 đ")));
        call(t,post(ask).content("{\"text\":\"đã trả Séc 500k\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("chỉ tra cứu")));
        call(t,get("/api/app/finance")).andExpect(jsonPath("$.expense").value(185000));
    }

    @Test
    void budgetAndCollectionsAreNotSalary() throws Exception {
        String t=login(chat);
        say(chat,"đặt ngân sách tháng này 2tr");
        say(chat,"đồng ý");
        say(chat,"mua áo 200k");
        say(chat,"Nam nợ tôi 1tr");
        say(chat,"Nam trả tôi 300k");
        call(t,get("/api/app/finance")).andExpect(jsonPath("$.income").value(0))
            .andExpect(jsonPath("$.collections").value(300000)).andExpect(jsonPath("$.repayments").value(0))
            .andExpect(jsonPath("$.budgets[0].amount").value(2000000)).andExpect(jsonPath("$.budgets[0].spent").value(200000));
        call(t,get("/api/app/debts")).andExpect(jsonPath("$[0].receivable").value(true));
    }

    private String preview(String token,String command) throws Exception {
        var data=call(token,post("/api/app/wallets/preview").content("{\"text\":\""+command+"\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "/api/app/wallets/"+new tools.jackson.databind.ObjectMapper().readTree(data).get("token").asString()+"/confirm";
    }

    @Test
    void walletConfirmationIsScopedAndAtomic() throws Exception {
        String t=login(chat),other=login(chat+"2");
        String path=preview(t,"tạo ví Tiền mặt 3tr");
        call(other,post(path)).andExpect(status().isConflict());
        for(int i=0;i<2;i++) call(t,post(path)).andExpect(status().isOk());
        call(t,post(preview(t,"tạo ví Bank 1tr"))).andExpect(status().isOk());
        call(t,post(preview(t,"chuyển 500k từ ví Tiền mặt sang ví Bank phí 5k"))).andExpect(status().isOk());
        var share=preview(t,"tôi trả 900k ăn tối chia đều tôi, Nam, Lan");
        say(chat,"Nam nợ tôi 200k");
        call(t,post(share)).andExpect(status().isConflict());
        call(t,get("/api/app/finance")).andExpect(jsonPath("$.advanced").value(0));
        share=preview(t,"tôi trả 900k ăn tối chia đều tôi, Nam, Lan");
        for(int i=0;i<2;i++) call(t,post(share)).andExpect(status().isOk());
        call(t,get("/api/app/finance")).andExpect(jsonPath("$.advanced").value(600000))
                .andExpect(jsonPath("$.expense").value(305000)).andExpect(jsonPath("$.wallets[0].balance").value(1595000))
                .andExpect(jsonPath("$.wallets[1].balance").value(1500000));
        call(other,get("/api/app/wallets")).andExpect(jsonPath("$.wallets.length()").value(0));
        var old=preview(t,"ứng hộ Mai 50k");
        clock.advance(java.time.Duration.ofMinutes(6));
        call(t,post(old)).andExpect(status().isConflict());
    }

    @Test
    void financeSharesChatRecordsAndEnforcesOwner() throws Exception {
        String t=login(chat), other=login(chat+"9");
        say(chat,"ăn trưa 50k");
        say(chat,"mẹ cho 200k");
        say(chat,"bắt đầu chuyến Huế");
        say(chat,"taxi 30k");
        String path="/api/app/finance";
        var data=call(t,get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.income").value(200000))
                .andExpect(jsonPath("$.expense").value(80000)).andExpect(jsonPath("$.entries.length()").value(3))
                .andReturn().getResponse().getContentAsString();
        var root=new tools.jackson.databind.ObjectMapper().readTree(data);
        long trip=root.get("trips").get(0).get("id").asLong();
        long id=root.get("entries").get(0).get("id").asLong();
        call(t,get(path+"?trip="+trip)).andExpect(jsonPath("$.expense").value(30000));
        call(t,get(path+"?trip=0")).andExpect(jsonPath("$.expense").value(50000));
        call(other,get(path)).andExpect(jsonPath("$.entries.length()").value(0));
        call(other,get(path+"?trip="+trip)).andExpect(status().isNotFound());
        String body="{\"label\":\"Lunch\",\"amount\":85000,\"day\":\"2026-12-15\",\"income\":false}";
        call(other,put(path+"/"+id).content(body)).andExpect(status().isNotFound());
        call(other,delete(path+"/"+id)).andExpect(status().isNotFound());
        call(t,post(path).content(body.replace("85000","1.2"))).andExpect(status().isBadRequest());
        call(t,post(path).content(body)).andExpect(status().isNoContent());
        call(t,put(path+"/"+id).content(body)).andExpect(status().isNoContent());
        call(t,get(path+"?from=2026-12-15&to=2026-12-15")).andExpect(jsonPath("$.expense").value(220000));
        call(t,delete(path+"/"+id)).andExpect(status().isNoContent());
        say(chat,"tổng chi tất cả hôm nay");
        assertThat(tg.last(chat).text()).contains("135.000 đ");
    }

    private static String sheetOf(byte[] zipped) throws Exception {
        try (var zip = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zipped))) {
            for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry())
                if (e.getName().equals("xl/worksheets/sheet1.xml")) return new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        throw new AssertionError("Không có sheet1");
    }

    @Test
    void financeExportAndTrendOnlyShowOwnData() throws Exception {
        String t=login(chat), other=login(chat+"9");
        say(chat,"ăn trưa 50k");
        say(chat,"mẹ cho 200k");
        var xlsx=call(t,get("/api/app/finance/export.xlsx")).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Type","application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Content-Disposition",org.hamcrest.Matchers.containsString("thu-chi-2026-12-01_2026-12-15.xlsx")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(xlsx[0]).isEqualTo((byte)'P');
        String sheet=sheetOf(xlsx);
        assertThat(sheet).contains("<v>50000</v>").contains("<v>200000</v>").contains(">Thu<").contains(">Chi<");
        var empty=call(other,get("/api/app/finance/export.xlsx")).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(sheetOf(empty)).doesNotContain("<v>50000</v>").doesNotContain("<v>200000</v>");
        call(t,get("/api/app/finance/export.xlsx?from=2026-12-15&to=2026-12-01")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/app/finance/export.xlsx")).andExpect(status().isUnauthorized());

        call(t,get("/api/app/finance/trend?months=3")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[2].month").value("2026-12")).andExpect(jsonPath("$[2].income").value(200000))
                .andExpect(jsonPath("$[2].expense").value(50000)).andExpect(jsonPath("$[0].income").value(0));
        call(other,get("/api/app/finance/trend")).andExpect(jsonPath("$.length()").value(6)).andExpect(jsonPath("$[5].income").value(0));
        call(t,get("/api/app/finance/trend?months=0")).andExpect(status().isBadRequest());
        call(t,get("/api/app/finance/trend?months=13")).andExpect(status().isBadRequest());
    }

    private String credentials(String endpoint,String body) throws Exception {
        String result=mvc.perform(post("/api/auth/"+endpoint).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return TOKEN.matcher(result).results().findFirst().orElseThrow().group(1);
    }

    @Test
    void webRegistrationAndPasswordLoginStaySeparate() throws Exception {
        String body="{\"username\":\"user"+chat+"\",\"password\":\"ExampleForTests123!\"}";
        String t=credentials("register",body);
        call(t,get("/api/app/me")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("user"+chat));
        call(t,get("/api/app/overview")).andExpect(status().isOk());
        call(t,get("/api/app/account/admin")).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/password").contentType(MediaType.APPLICATION_JSON).content(body.replace("Tests123","Tests321"))).andExpect(status().isUnauthorized());
        String t2=credentials("password",body);
        call(t2,get("/api/app/account")).andExpect(jsonPath("$.username").value("user"+chat));
        clock.advance(Duration.ofDays(31));
        call(t2,get("/api/app/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void rememberUnlockAndPasswordRotationOnOriginalAccount() throws Exception {
        String old=login(chat);
        say(chat,"ghi: original-note");
        String root="/api/app/account";
        call(old,post(root+"/pin").content("{\"next\":\"864245\"}")).andExpect(status().isNoContent());
        clock.advance(Duration.ofMinutes(16));
        String body="{\"username\":\"admin"+chat+"\",\"password\":\"OriginalTests123!\",\"remember\":true,\"pin\":\"864245\"}";
        call(old,post(root+"/password").content(body.replace("864245","111111"))).andExpect(status().isForbidden());
        call(old,post(root+"/password").content(body)).andExpect(status().isNoContent());
        String fresh=credentials("password",body);
        call(fresh,get("/api/app/finance")).andExpect(status().isLocked());
        call(fresh,post(root+"/unlock").content(body)).andExpect(status().isNoContent());
        clock.advance(Duration.ofHours(3));
        call(fresh,get("/api/app/notes")).andExpect(status().isOk()).andExpect(jsonPath("$[0].content").value("original-note"));
        call(fresh,post(root+"/password").content(body.replace("Original","Updated").replace("{","{\"currentPassword\":\"OriginalTests123!\","))).andExpect(status().isNoContent());
        call(old,get("/api/app/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/password").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        call(fresh,post(root+"/lock").content("{}")).andExpect(status().isNoContent());
        call(fresh,get("/api/app/me")).andExpect(status().isLocked());
    }

    @Test
    void directLoginOpensReactLoginWithoutBypassingAuth() throws Exception {
        for (String path : List.of("/app/login", "/app/login/")) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/app/#/login"));
        }
        mvc.perform(get("/api/app/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void requiresLoginAndLoginLinkWorksOnce() throws Exception {
        mvc.perform(get("/api/app/me")).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.error").exists());

        say(chat, "/dangnhap");
        String link = tg.last(chat).text();
        assertThat(link).contains("https://bot.example.com/app/#/login?t=").contains("10 phút");
        Matcher m = LOGIN.matcher(link);
        assertThat(m.find()).isTrue();
        String body = "{\"token\":\"" + m.group(1) + "\"}";
        String token = TOKEN.matcher(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).results()
                .findFirst().orElseThrow().group(1);
        // link chỉ dùng được 1 lần
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());

        call(token, get("/api/app/me")).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Minh"));
        call(token, post("/api/auth/logout")).andExpect(status().isNoContent());
        call(token, get("/api/app/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void loginLinkExpiresAfterTenMinutes() throws Exception {
        say(chat, "/dangnhap");
        Matcher m = LOGIN.matcher(tg.last(chat).text());
        assertThat(m.find()).isTrue();
        clock.advance(Duration.ofMinutes(11));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"token\":\"" + m.group(1) + "\"}")).andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ nhắc việc + lịch

    @Test
    void calendarIncludesEveryIntervalAndSlot() throws Exception {
        String t=login(chat);
        call(t,post("/api/app/reminders").content("{\"text\":\"cứ 2 tiếng đứng dậy\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.recurrence").value("mỗi 2 giờ"));
        call(t,post("/api/app/reminders").content("{\"text\":\"mỗi ngày 7h và 21h đọc sách\"}"))
                .andExpect(status().isOk());
        call(t,get("/api/app/calendar?from=2026-12-15&to=2026-12-15"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(7));
        call(t,get("/api/app/calendar?from=2026-12-16&to=2026-12-22"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(98));
    }

    @Test
    void remindersAndCalendar() throws Exception {
        String t = login(chat);
        String created = call(t, post("/api/app/reminders").content("{\"text\":\"mai 8h nộp bài\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Nộp bài"))
                .andExpect(jsonPath("$.when").value("08:00 · Thứ Tư 16/12 (ngày mai)"))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));

        call(t, post("/api/app/reminders").content("{\"text\":\"xin chào\"}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("thời gian")));
        call(t, post("/api/app/reminders").content("{\"text\":\"mỗi ngày 7h uống thuốc\"}")).andExpect(status().isOk());

        call(t, put("/api/app/reminders/" + id).content("{\"text\":\"mai 9h30\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.when").value("09:30 · Thứ Tư 16/12 (ngày mai)"));
        call(t, get("/api/app/reminders")).andExpect(jsonPath("$.length()").value(2));

        // Lịch 15–21/12: 1 nhắc một lần + nhắc lặp mỗi ngày từ 16/12 → 6 lần
        call(t, get("/api/app/calendar?from=2026-12-15&to=2026-12-21"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[0].start").value("2026-12-16T07:00"));

        call(t, delete("/api/app/reminders/" + id)).andExpect(status().isNoContent());
        call(t, get("/api/app/reminders")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void cannotTouchOtherUsersData() throws Exception {
        String mine = login(chat);
        String other = login(chat + "1");
        String created = call(mine, post("/api/app/reminders").content("{\"text\":\"mai 8h nộp bài\"}"))
                .andReturn().getResponse().getContentAsString();
        long id = Long.parseLong(created.replaceAll(".*\"id\":(\\d+).*", "$1"));
        call(other, delete("/api/app/reminders/" + id)).andExpect(status().isNotFound());
        call(other, put("/api/app/reminders/" + id).content("{\"text\":\"mai 9h\"}")).andExpect(status().isNotFound());

        tg.photoStore.put("ph-" + chat, new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2, 3});
        conversation.handle(IncomingMessage.text(Channel.TELEGRAM, chat, chat, true, "Minh", "cccd").withPhoto("ph-" + chat));
        long photoId = Long.parseLong(tg.last(chat).text().replaceAll("(?s).*#(\\d+).*", "$1"));
        call(mine, get("/api/app/notes/" + photoId + "/photo")).andExpect(status().isOk())
                .andExpect(content().bytes(new byte[]{(byte) 0xFF, (byte) 0xD8, 1, 2, 3}));
        call(other, get("/api/app/notes/" + photoId + "/photo")).andExpect(status().isNotFound());
        call(other, delete("/api/app/notes/" + photoId)).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ ghi chú + trợ lý

    @Test
    void noteLookupOnWebUsesTheSameAliasesAndAvoidsFinancialReports() throws Exception {
        String token=login(chat);
        say(chat,"ghi nhanh mã đơn hàng Shopee SP-987");
        say(chat,"ghi: tiền điện tháng này dự kiến 450k");
        call(token,get("/api/app/notes").param("q","mã ĐH Shopee"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].content").value("mã đơn hàng Shopee SP-987"));
        call(token,post("/api/app/ask").content("{\"text\":\"tìm ghi chú tiền điện tháng này\"}"))
                .andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("450k")));
    }

    @Test
    void notesSearchAndAskWithoutAi() throws Exception {
        String t = login(chat);
        call(t, post("/api/app/notes").content("{\"text\":\"mật khẩu wifi nhà Nam là 12345678\"}")).andExpect(status().isOk());
        call(t, post("/api/app/notes").content("{\"text\":\"biển số xe 29A-12345\"}")).andExpect(status().isOk());
        call(t, get("/api/app/notes")).andExpect(jsonPath("$.length()").value(2));
        call(t, get("/api/app/notes?q=wifi nha nam")).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].content").value("mật khẩu wifi nhà Nam là 12345678"));
        call(t, post("/api/app/ask").content("{\"text\":\"wifi nhà Nam\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.texts[0]").value(org.hamcrest.Matchers.containsString("12345678")));
        call(t, get("/api/app/overview")).andExpect(status().isOk()).andExpect(jsonPath("$.noteCount").value(2));
    }

    // ------------------------------------------------------------------ nhóm

    @Test
    void groupDashboardAndPermissions() throws Exception {
        String group = "-100" + chat;
        String member = chat + "2";
        conversation.handle(new IncomingMessage(Channel.TELEGRAM, chat, group, false, "Minh", "minh", "Nhóm Web",
                null, List.of(), null, null, null, null, IncomingMessage.Event.BOT_ADDED));
        conversation.handle(new IncomingMessage(Channel.TELEGRAM, member, group, false, "Nam", "nam", "Nhóm Web",
                "/tiendo", List.of(), null, null, null, null, IncomingMessage.Event.MESSAGE));
        String owner = login(chat);
        String nam = login(member);
        String outsider = login(chat + "3");

        String groups = call(owner, get("/api/app/groups")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Nhóm Web")).andReturn().getResponse().getContentAsString();
        long gid = Long.parseLong(groups.replaceAll("(?s).*?\"id\":(\\d+).*", "$1"));

        String detail = call(owner, get("/api/app/groups/" + gid)).andExpect(status().isOk())
                .andExpect(jsonPath("$.members.length()").value(2)).andReturn().getResponse().getContentAsString();
        long namId = Long.parseLong(detail.replaceAll("(?s).*\"userId\":(\\d+),\"name\":\"@nam\".*", "$1"));
        call(outsider, get("/api/app/groups/" + gid)).andExpect(status().isForbidden());

        String task = call(owner, post("/api/app/groups/" + gid + "/tasks")
                .content("{\"text\":\"làm slide thứ 5 20h\",\"assigneeId\":" + namId + "}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Làm slide"))
                .andExpect(jsonPath("$.assignee").value("@nam")).andReturn().getResponse().getContentAsString();
        long taskId = Long.parseLong(task.replaceAll(".*?\"id\":(\\d+).*", "$1"));
        assertThat(tg.last(group).text()).contains("cho @nam: Làm slide"); // đã báo vào nhóm

        call(nam, get("/api/app/tasks")).andExpect(jsonPath("$[0].id").value(taskId));
        call(outsider, post("/api/app/tasks/" + taskId + "/done")).andExpect(status().isForbidden());
        call(nam, post("/api/app/tasks/" + taskId + "/done")).andExpect(status().isNoContent());
        assertThat(tg.last(group).text()).contains("✅ @nam đã xong #" + taskId);
        call(nam, post("/api/app/tasks/" + taskId + "/done")).andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ cài đặt

    @Test
    void settings() throws Exception {
        String t = login(chat);
        call(t, get("/api/app/settings")).andExpect(jsonPath("$.digestTime").value("07:00"))
                .andExpect(jsonPath("$.accounts[0].channel").value("TELEGRAM"));
        call(t, put("/api/app/settings").content("{\"digestTime\":\"06:30\",\"quietFrom\":\"23:00\",\"quietTo\":\"06:00\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.digestTime").value("06:30"))
                .andExpect(jsonPath("$.quietFrom").value("23:00"));
        call(t, put("/api/app/settings").content("{\"digestTime\":null,\"quietFrom\":\"23:00\",\"quietTo\":null}"))
                .andExpect(status().isBadRequest());
        call(t, put("/api/app/settings").content("{\"digestTime\":\"25:00\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void dashboardPageIsServed() throws Exception {
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
    }
}
