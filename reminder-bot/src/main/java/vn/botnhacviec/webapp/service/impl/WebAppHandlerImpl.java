package vn.botnhacviec.webapp.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.account.service.WebAuthService;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ItemWordPatterns;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.webapp.constants.WebAppMessages;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

import static vn.botnhacviec.webapp.constants.WebAppPatterns.*;

/** Hướng dẫn cài trang web như ứng dụng và lấy đường dẫn đăng nhập. */
@Service
public class WebAppHandlerImpl implements FeatureHandler {

    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("HH:mm dd/MM");
    private static final String LOGOUT_STEP = "LOGOUT";

    private final WebAuthService web;
    private final FeatureContextService contexts;

    public WebAppHandlerImpl(WebAuthService web, FeatureContextService contexts) {
        this.web = web;
        this.contexts = contexts;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.WEB_APP;
    }

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        String said = message.folded();
        Matcher install = INSTALL.matcher(said);
        if (install.matches()) return Optional.of(install(message, device(install)));
        if (INSTALLED.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("ACK").say(WebAppMessages.DONE)));
        Matcher page = OPEN_PAGE.matcher(said);
        return page.matches() && NEEDS_WEB_WORD.matcher(said).matches() ? Optional.of(page(message, message.original(page, 1))) : Optional.empty();
    }

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        if (context.at(LOGOUT_STEP)) {
            var answer = confirm(message);
            if (answer.isPresent()) return answer;
        }
        return handle(message).or(() -> topic(message)).or(() -> login(message)).or(() -> sessions(message));
    }

    private static String device(Matcher match) {
        for (int i = 1; i <= match.groupCount(); i++) if (match.group(i) != null) return match.group(i);
        return "";
    }

    private FeatureResult keep(FeatureMessage message, FeatureResult result) {
        contexts.open(message.accountId(), kind());
        return result;
    }

    // ------------------------------------------------------------------ cài

    private FeatureResult install(FeatureMessage message, String device) {
        String how = device.matches("iphone|ipad") ? WebAppMessages.INSTALL_IOS : device.matches("may tinh|laptop|mac") ? WebAppMessages.INSTALL_DESKTOP
                : device.isEmpty() || device.equals("dien thoai") ? WebAppMessages.INSTALL_IOS + "\n" + WebAppMessages.INSTALL_ANDROID : WebAppMessages.INSTALL_ANDROID;
        return keep(message, FeatureResult.of("APP_HELP").with("topic", "install").with("device", device.isEmpty() ? null : device).say(WebAppMessages.INSTALL.formatted(how)));
    }

    private Optional<FeatureResult> topic(FeatureMessage message) {
        String said = message.folded();
        Matcher browser = USE_BROWSER.matcher(said);
        if (browser.matches()) return Optional.of(keep(message, FeatureResult.of("APP_HELP").with("topic", "install").with("browser", message.original(browser, 1)).say(switch (browser.group(1)) {
            case "safari" -> WebAppMessages.INSTALL_SAFARI;
            case "firefox" -> WebAppMessages.INSTALL_FIREFOX;
            default -> WebAppMessages.INSTALL_ANDROID + "\n" + WebAppMessages.INSTALL_DESKTOP;
        })));
        Matcher device = OTHER_DEVICE.matcher(said);
        if (device.matches()) return Optional.of(install(message, device.group(1)));
        if (DONE.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("ACK").say(WebAppMessages.DONE)));
        for (var topic : TOPICS.entrySet()) if (topic.getKey().matcher(said).matches())
            return Optional.of(keep(message, FeatureResult.of("APP_HELP").with("topic", topic.getValue()).say(answer(topic.getValue()))));
        return Optional.empty();
    }

    private static String answer(String topic) {
        return switch (topic) {
            case "no_button" -> WebAppMessages.NO_BUTTON;
            case "store" -> WebAppMessages.STORE;
            case "price" -> WebAppMessages.PRICE;
            case "size" -> WebAppMessages.SIZE;
            case "uninstall" -> WebAppMessages.UNINSTALL;
            case "other_device" -> WebAppMessages.OTHER_DEVICE;
            case "telegram" -> WebAppMessages.TELEGRAM;
            case "account" -> WebAppMessages.ACCOUNT;
            case "requirement" -> WebAppMessages.REQUIREMENT;
            case "offline" -> WebAppMessages.OFFLINE;
            case "refresh" -> WebAppMessages.REFRESH;
            case "push" -> WebAppMessages.PUSH;
            case "lock" -> WebAppMessages.LOCK;
            case "font" -> WebAppMessages.FONT;
            case "dark" -> WebAppMessages.DARK;
            case "update" -> WebAppMessages.UPDATE;
            case "sync" -> WebAppMessages.SYNC;
            case "chat" -> WebAppMessages.CHAT;
            case "link" -> WebAppMessages.LINK_ONCE;
            default -> WebAppMessages.TROUBLESHOOT;
        };
    }

    // ------------------------------------------------------------------ mở trang, đăng nhập

    private FeatureResult page(FeatureMessage message, String page) {
        contexts.open(message.accountId(), kind());
        return FeatureResult.of("APP_OPEN").with("page", page).say(WebAppMessages.PAGE.formatted(page, page)).run(WebAppMessages.LOGIN_COMMAND);
    }

    private Optional<FeatureResult> login(FeatureMessage message) {
        String said = message.folded();
        if (LINK.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("APP_LINK").run(WebAppMessages.LOGIN_COMMAND)));
        if (LOGIN.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("LOGIN_LINK").run(WebAppMessages.LOGIN_COMMAND)));
        if (RESET.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("LOGIN_LINK").with("reason", "reset").run(WebAppMessages.LOGIN_COMMAND)));
        if (RENEW.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("LOGIN_LINK").with("renew", true).run(WebAppMessages.LOGIN_COMMAND)));
        Matcher another = ANOTHER_PAGE.matcher(said);
        if (another.matches()) return Optional.of(page(message, message.original(another, 1)));
        if (PREVIOUS_MONTH.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("APP_OPEN").with("month", "previous").say(WebAppMessages.MONTH).run(WebAppMessages.LOGIN_COMMAND)));
        boolean pdf = PRINT.matcher(said).matches();
        if (pdf || EXCEL.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.of("EXPORT").with("kind", pdf ? "pdf" : null).say(WebAppMessages.EXPORT).run(WebAppMessages.LOGIN_COMMAND)));
        if (SEND_TO.matcher(said).matches()) return Optional.of(keep(message, FeatureResult.ask(WebAppMessages.PRIVATE_LINK)));
        return LATER.matcher(said).matches() ? Optional.of(FeatureResult.of("NONE").say(WebAppMessages.KEPT)) : Optional.empty();
    }

    private Optional<FeatureResult> sessions(FeatureMessage message) {
        String said = message.folded();
        boolean lost = LOST.matcher(said).matches();
        if (lost || LOGOUT_ALL.matcher(said).matches()) {
            contexts.open(message.accountId(), kind(), LOGOUT_STEP, "");
            return Optional.of(FeatureResult.ask(lost ? WebAppMessages.LOST_PHONE : WebAppMessages.ASK_LOGOUT));
        }
        if (!SESSIONS.matcher(said).matches()) return Optional.empty();
        var open = web.sessions(message.userId());
        return Optional.of(keep(message, FeatureResult.of("SESSION_LIST").say(open.isEmpty() ? WebAppMessages.SESSIONS_NONE : WebAppMessages.SESSIONS.formatted(open.size(),
                open.stream().map(s -> WebAppMessages.SESSION_LINE.formatted(moment(message, s.getCreatedAt()), moment(message, s.getLastSeenAt()))).collect(Collectors.joining())))));
    }

    private static String moment(FeatureMessage message, Instant at) {
        return at == null ? "?" : MOMENT.format(LocalDateTime.ofInstant(at, message.context().user().zone()));
    }

    private Optional<FeatureResult> confirm(FeatureMessage message) {
        boolean yes = ItemWordPatterns.YES.matcher(message.folded()).matches();
        if (!yes && !ItemWordPatterns.NO.matcher(message.folded()).matches()) return Optional.empty();
        contexts.open(message.accountId(), kind());
        if (!yes) return Optional.of(FeatureResult.of("NONE").say(WebAppMessages.KEPT));
        web.logoutAll(message.userId());
        return Optional.of(FeatureResult.of("LOGOUT_ALL").say(WebAppMessages.LOGGED_OUT));
    }
}
