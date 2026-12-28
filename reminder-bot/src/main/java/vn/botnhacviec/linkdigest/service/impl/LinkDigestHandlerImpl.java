package vn.botnhacviec.linkdigest.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.channel.OutgoingMessage.Button;
import vn.botnhacviec.common.utils.VnFormat;
import vn.botnhacviec.feature.constants.FeatureKind;
import vn.botnhacviec.feature.constants.ResultFields;
import vn.botnhacviec.feature.dto.FeatureContext;
import vn.botnhacviec.feature.dto.FeatureMessage;
import vn.botnhacviec.feature.dto.FeatureResult;
import vn.botnhacviec.feature.service.FeatureContextService;
import vn.botnhacviec.feature.service.FeatureHandler;
import vn.botnhacviec.feature.service.FeatureRouterService;
import vn.botnhacviec.feature.service.WhenReader;
import vn.botnhacviec.language.dto.ParseResult;
import vn.botnhacviec.linkdigest.constants.LinkCodes;
import vn.botnhacviec.linkdigest.constants.LinkConstants;
import vn.botnhacviec.linkdigest.constants.LinkMessages;
import vn.botnhacviec.linkdigest.constants.LinkProblem;
import vn.botnhacviec.linkdigest.dto.PageContent;
import vn.botnhacviec.linkdigest.dto.PageResult;
import vn.botnhacviec.linkdigest.service.PageFetcher;
import vn.botnhacviec.linkdigest.service.PageMemory;
import vn.botnhacviec.linkdigest.utils.PageReader;
import vn.botnhacviec.linkdigest.utils.PageSummarizer;
import vn.botnhacviec.reminder.service.ReminderService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static vn.botnhacviec.linkdigest.constants.LinkPatterns.*;

/** “Tóm tắt giúp mình https://…”. Chữ đọc từ trang chỉ được đưa ra màn hình, không bao giờ thành lệnh. */
@Service
public class LinkDigestHandlerImpl implements FeatureHandler {

    private static final String BUTTON = FeatureRouterService.BUTTON_PREFIX + FeatureKind.LINK_DIGEST.key() + ":";
    private static final String READ_BUTTON = "read";
    private static final String SAVE_BUTTON = "save";

    private final PageFetcher pages;
    private final PageMemory memory;
    private final ReminderService reminders;
    private final FeatureContextService contexts;
    private final WhenReader when;

    public LinkDigestHandlerImpl(PageFetcher pages, PageMemory memory, ReminderService reminders, FeatureContextService contexts, WhenReader when) {
        this.pages = pages;
        this.memory = memory;
        this.reminders = reminders;
        this.contexts = contexts;
        this.when = when;
    }

    @Override
    public FeatureKind kind() {
        return FeatureKind.LINK_DIGEST;
    }

    /** Trạng thái trong ngữ cảnh: số ý đang hiện và đường dẫn. */
    private record Talk(int points, String url) {
        static Talk of(String value) {
            int at = value.indexOf(LinkConstants.SEPARATOR);
            return at < 0 ? new Talk(LinkConstants.NORMAL_POINTS, value) : new Talk(Integer.parseInt(value.substring(0, at)), value.substring(at + 1));
        }

        String pack() {
            return points + LinkConstants.SEPARATOR + url;
        }
    }

    private void open(FeatureMessage message, String step, Talk talk) {
        contexts.open(message.accountId(), kind(), step, talk.pack());
    }

    private static Optional<String> url(FeatureMessage message) {
        Matcher found = URL.matcher(message.raw());
        return found.find() ? Optional.of(found.group().replaceAll("[.,;:!?)\\]]+$", "")) : Optional.empty();
    }

    /** Câu với chỗ link được thay bằng một ký hiệu, để mẫu câu không phải đọc link. */
    private static String around(FeatureMessage message) {
        return FeatureMessage.of(message.context(), URL.matcher(message.raw()).replaceFirst(PLACE), message.now()).folded();
    }

    // ------------------------------------------------------------------ gửi link

    @Override
    public Optional<FeatureResult> handle(FeatureMessage message) {
        var url = url(message);
        if (url.isEmpty()) return Optional.empty();
        String said = around(message);
        if (READ.matcher(said).matches()) return Optional.of(digest(message, url.get(), LinkConstants.NORMAL_POINTS, LinkCodes.LINK_DIGEST));
        if (!ALONE.matcher(said).matches()) return Optional.empty();
        open(message, LinkConstants.OFFER_STEP, new Talk(LinkConstants.NORMAL_POINTS, url.get()));
        return Optional.of(FeatureResult.of(LinkCodes.ASK)
                .say(LinkMessages.OFFER, List.of(List.of(new Button(LinkMessages.OFFER_READ, BUTTON + READ_BUTTON),
                new Button(LinkMessages.OFFER_SAVE, BUTTON + SAVE_BUTTON)))));
    }

    @Override
    public Optional<FeatureResult> press(FeatureMessage message, String data) {
        return contexts.current(message.accountId()).filter(c -> c.kind() == kind()).map(c -> Talk.of(c.value()))
                .map(t -> data.equals(READ_BUTTON) ? digest(message, t.url(), LinkConstants.NORMAL_POINTS, LinkCodes.LINK_DIGEST) : saveLink(message, t));
    }

    private FeatureResult digest(FeatureMessage message, String url, int points, String action) {
        PageResult result = pages.read(url);
        var out = FeatureResult.of(action).with(ResultFields.URL, url);
        if (!result.ok()) {
            open(message, LinkConstants.BLOCKED_STEP, new Talk(points, url));
            return out.say(LinkMessages.PROBLEM.formatted(url, result.problem().text()));
        }
        // Giữ đường dẫn người dùng gửi, vì địa chỉ sau chuyển hướng có thể rất dài
        var page = result.page();
        memory.remember(message.accountId(), new PageContent(url, page.title(), page.description(), page.author(), page.published(), page.paragraphs()));
        open(message, LinkConstants.READ_STEP, new Talk(points, url));
        return out.say(show(page, url, points));
    }

    private static String show(PageContent page, String url, int points) {
        String byline = Stream.of(page.author(), page.published()).filter(s -> !s.isEmpty()).collect(Collectors.joining(" · "));
        String description = page.description().isEmpty() || points == LinkConstants.SHORT_POINTS ? "" : LinkMessages.DESCRIPTION.formatted(page.description());
        return LinkMessages.DIGEST.formatted(page.title().isEmpty() ? LinkMessages.NO_TITLE : page.title(), byline.isEmpty() ? ""
                : LinkMessages.BYLINE.formatted(byline), description, bullets(PageSummarizer.points(page, points)).strip())
                + LinkMessages.HOW + "\n" + url;
    }

    private static String bullets(List<String> points) {
        return points.stream().map(LinkMessages.POINT::formatted).collect(Collectors.joining());
    }

    // ------------------------------------------------------------------ nói tiếp

    @Override
    public Optional<FeatureResult> followUp(FeatureMessage message, FeatureContext context) {
        var talk = Talk.of(context.value());
        var url = url(message);
        if (url.isPresent()) {
            String said = around(message);
            if (COMPARE.matcher(said).matches()) return Optional.of(compare(message, talk, url.get()));
            if (OTHER.matcher(said).matches() || READ.matcher(said)
                    .matches()) return Optional.of(digest(message, url.get(), LinkConstants.NORMAL_POINTS, LinkCodes.LINK_DIGEST));
            return Optional.empty();
        }
        if (context.at(LinkConstants.PASTE_STEP) && message.raw().length() >= LinkConstants.MIN_PASTED) return Optional.of(pasted(message, talk));
        var answer = blocked(message, talk).or(() -> common(message, talk));
        if (answer.isPresent()) return answer;
        // Tắt máy giữa chừng thì trang đã đọc không còn trong bộ nhớ, mở lại từ đường dẫn
        var page = memory.recall(message.accountId(), talk.url());
        if (page.isEmpty() && context.at(LinkConstants.READ_STEP)) page = Optional.ofNullable(pages.read(talk.url()).page());
        return page.isEmpty() ? withoutPage(message) : about(message, talk, page.get());
    }

    private Optional<FeatureResult> common(FeatureMessage message, Talk talk) {
        String said = message.folded();
        if (DROP.matcher(said).matches()) {
            contexts.close(message.accountId());
            return Optional.of(FeatureResult.of(LinkCodes.NONE).say(LinkMessages.DROPPED));
        }
        if (OBEY.matcher(said).matches()) return Optional.of(FeatureResult.ask(LinkMessages.NOT_A_COMMAND));
        if (DANGER.matcher(said).matches()) return Optional.of(FeatureResult.of(LinkCodes.LINK_HELP).with(ResultFields.TOPIC, "safety")
                .say(LinkMessages.HELP_SAFETY));
        if (NOTES_SAFE.matcher(said).matches()) return Optional.of(FeatureResult.of(LinkCodes.NOTE_LIST).run(LinkMessages.LIST_NOTES));
        if (TRUST.matcher(said).matches()) return Optional.of(FeatureResult.ask(LinkMessages.CANNOT_VERIFY));
        Matcher send = SEND.matcher(said);
        if (send.matches()) return Optional.of(FeatureResult.ask(LinkMessages.CANNOT_SEND.formatted(message.original(send, 1))));
        return remind(message, talk);
    }

    private Optional<FeatureResult> remind(FeatureMessage message, Talk talk) {
        Matcher remind = REMIND.matcher(message.folded());
        if (!remind.matches()) return Optional.empty();
        String at = message.original(remind, remind.group(1) != null ? 1 : 2);
        if (at == null) return Optional.empty();
        return when.time(at, message.now()).flatMap(t -> {
            LocalDateTime fire = when.date(at, message.now()).orElse(message.today()).atTime(t);
            if (!fire.isAfter(message.now())) fire = fire.plusDays(1);
            String title = memory.recall(message.accountId(), talk.url()).map(PageContent::title).filter(s -> !s.isBlank()).orElse("");
            String text = LinkMessages.REMIND.formatted(title, talk.url()).replaceAll("\\s+", " ");
            var outcome = reminders.create(message.context(), new ParseResult(fire, null, null, text, false, null), text);
            if (!(outcome instanceof ReminderService.CreateOutcome.Created)) return Optional.empty();
            return Optional.of(FeatureResult.of(LinkCodes.REMINDER_ADD).with(ResultFields.TIME, t).with(ResultFields.LINK, true)
                    .say(LinkMessages.REMINDED.formatted(VnFormat.when(fire, message.today()), title.isEmpty() ? talk.url() : title)));
        });
    }

    private Optional<FeatureResult> blocked(FeatureMessage message, Talk talk) {
        String said = message.folded();
        var help = FeatureResult.of(LinkCodes.LINK_HELP).with(ResultFields.TOPIC, "blocked");
        if (WHY.matcher(said).matches() || FORCE.matcher(said).matches()) return Optional.of(help.say(LinkMessages.HELP_BLOCKED));
        if (RETRY.matcher(said).matches()) return Optional.of(digest(message, talk.url(), talk.points(), LinkCodes.LINK_DIGEST_RETRY));
        if (PASSWORD.matcher(said).matches()) return Optional.of(FeatureResult.ask(LinkMessages.NEVER_PASSWORD));
        if (LATER.matcher(said).matches()) return Optional.of(FeatureResult.of(LinkCodes.NONE).say(LinkMessages.PASTE));
        if (SAVE_WITH_LINK.matcher(said).matches() && memory.recall(message.accountId(), talk.url()).isEmpty()) return Optional.of(saveLink(message, talk));
        if (!PASTE.matcher(said).matches()) return Optional.empty();
        open(message, LinkConstants.PASTE_STEP, talk);
        return Optional.of(FeatureResult.of(LinkCodes.LINK_DIGEST_PASTE).say(LinkMessages.PASTE));
    }

    private Optional<FeatureResult> withoutPage(FeatureMessage message) {
        boolean asking = SHORTER.matcher(message.folded()).matches() || LONGER.matcher(message.folded()).matches() || SAID.matcher(message.folded()).matches();
        return asking ? Optional.of(FeatureResult.ask(LinkMessages.NOTHING_READ)) : Optional.empty();
    }

    /** Hỏi về trang vừa đọc. */
    private Optional<FeatureResult> about(FeatureMessage message, Talk talk, PageContent page) {
        String said = message.folded();
        var set = FeatureResult.of(LinkCodes.LINK_DIGEST_SET);
        if (SHORTER.matcher(said).matches()) return Optional.of(again(message, talk, page, LinkConstants.SHORT_POINTS, set.with(ResultFields.LENGTH, "short")));
        if (LONGER.matcher(said).matches()) return Optional.of(again(message, talk, page, LinkConstants.LONG_POINTS, set.with(ResultFields.LENGTH, "long")));
        if (NORMAL.matcher(said).matches()) return Optional.of(again(message, talk, page, LinkConstants.NORMAL_POINTS,
                set.with(ResultFields.LENGTH, "normal")));
        Matcher points = POINTS.matcher(said);
        if (points.matches()) return Optional.of(again(message, talk, page,
                Math.clamp(Integer.parseInt(points.group(1)), 1, LinkConstants.MAX_POINTS),
                set.with(ResultFields.POINTS, points.group(1))));
        if (TRANSLATE.matcher(said).matches()) return Optional.of(set.with(ResultFields.TRANSLATE, "vi").say(LinkMessages.NO_TRANSLATE));
        var query = FeatureResult.of(LinkCodes.LINK_QUERY);
        if (WHO.matcher(said).matches()) return Optional.of(query.with(ResultFields.TOPIC, "author")
                .say(page.author().isEmpty() ? LinkMessages.AUTHOR_NONE : LinkMessages.AUTHOR.formatted(page.author())));
        if (WHEN.matcher(said).matches()) return Optional.of(query.with(ResultFields.TOPIC, "date")
                .say(page.published().isEmpty() ? LinkMessages.DATE_NONE : LinkMessages.DATE.formatted(page.published())));
        if (SAID.matcher(said).matches()) return Optional.of(query.say(show(page, page.url(), talk.points()) + "\n\n" + LinkMessages.HELP_SAFETY));
        Matcher focus = FOCUS.matcher(said);
        if (focus.matches()) return Optional.of(set.with(ResultFields.FOCUS, message.original(focus, 1)).say(topic(page, message.original(focus, 1))));
        Matcher topic = TOPIC.matcher(said);
        if (topic.matches()) {
            String asked = message.original(topic, topic.group(1) != null ? 1 : 2);
            return Optional.of(query.with(ResultFields.TOPIC, asked).say(topic(page, asked)));
        }
        return save(message, talk, page);
    }

    private FeatureResult again(FeatureMessage message, Talk talk, PageContent page, int points, FeatureResult result) {
        open(message, LinkConstants.READ_STEP, new Talk(points, talk.url()));
        return result.say(show(page, talk.url(), points));
    }

    private static String topic(PageContent page, String topic) {
        var found = PageSummarizer.about(page, topic, LinkConstants.NORMAL_POINTS);
        return found.isEmpty() ? LinkMessages.NOT_FOUND.formatted(topic) : LinkMessages.FOUND.formatted(topic, bullets(found));
    }

    // ------------------------------------------------------------------ lưu, so, dán

    private Optional<FeatureResult> save(FeatureMessage message, Talk talk, PageContent page) {
        boolean link = SAVE_WITH_LINK.matcher(message.folded()).matches();
        if (!link && !SAVE.matcher(message.folded()).matches()) return Optional.empty();
        String text = LinkMessages.SAVE_DIGEST.formatted(page.title(), String.join(" ", PageSummarizer.points(page, talk.points())));
        return Optional.of(FeatureResult.of(LinkCodes.NOTE_ADD).with(ResultFields.FROM, "digest")
                .with(ResultFields.LINK, link ? true : null).run((link ? text + " " + talk.url() : text).replaceAll("\\s+", " ")));
    }

    private FeatureResult saveLink(FeatureMessage message, Talk talk) {
        open(message, LinkConstants.OFFER_STEP, talk);
        return FeatureResult.of(LinkCodes.NOTE_ADD).with(ResultFields.LINK, true).run(LinkMessages.SAVE_LINK.formatted("link", talk.url()));
    }

    private FeatureResult compare(FeatureMessage message, Talk talk, String url) {
        var first = memory.recall(message.accountId(), talk.url()).or(() -> Optional.ofNullable(pages.read(talk.url()).page()));
        PageResult second = pages.read(url);
        var out = FeatureResult.of(LinkCodes.LINK_COMPARE).with(ResultFields.URL, url);
        if (first.isEmpty() || !second.ok()) return out.say(LinkMessages.PROBLEM.formatted(first.isEmpty() ? talk.url()
                : url, (second.ok() ? LinkProblem.UNREACHABLE : second.problem()).text()));
        return out.say(LinkMessages.COMPARE.formatted(first.get().title(),
                bullets(PageSummarizer.points(first.get(), LinkConstants.SHORT_POINTS)), second.page().title(),
                bullets(PageSummarizer.points(second.page(), LinkConstants.SHORT_POINTS))));
    }

    private FeatureResult pasted(FeatureMessage message, Talk talk) {
        var page = PageReader.plain(talk.url(), LinkMessages.PASTED, message.raw());
        memory.remember(message.accountId(), page);
        open(message, LinkConstants.READ_STEP, talk);
        return FeatureResult.of(LinkCodes.LINK_DIGEST).say(show(page, talk.url(), talk.points()));
    }
}
