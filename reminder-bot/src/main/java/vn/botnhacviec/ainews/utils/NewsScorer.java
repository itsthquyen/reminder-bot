package vn.botnhacviec.ainews.utils;

import vn.botnhacviec.ainews.constants.AiNewsMessages;
import vn.botnhacviec.ainews.constants.NewsSource;
import vn.botnhacviec.ainews.constants.NewsSource.Tier;
import vn.botnhacviec.ainews.constants.NewsTag;
import vn.botnhacviec.ainews.dto.NewsItem;
import vn.botnhacviec.ainews.dto.Score;
import vn.botnhacviec.language.utils.ChatLanguage;

import java.util.ArrayList;
import java.util.List;

import static vn.botnhacviec.ainews.constants.AiNewsConstants.*;
import static vn.botnhacviec.ainews.constants.NewsWordPatterns.*;

/** Chấm điểm bằng quy tắc rõ ràng, để trả lời được vì sao một tin được báo ngay. */
public final class NewsScorer {

    private NewsScorer() {
    }

    public static Score score(NewsSource source, NewsItem item) {
        if (source.tier() == Tier.STATUS) return new Score(INCIDENT_POINTS, NewsTag.INCIDENT, AiNewsMessages.WHY_INCIDENT);
        if (source.tier() == Tier.MODELS) {
            String path = item.link().substring(item.link().indexOf("/", "https://".length()) + 1);
            boolean big = BIG_VENDORS.contains(path.split("/")[0]);
            return new Score(big ? BIG_MODEL_POINTS : SMALL_MODEL_POINTS, NewsTag.MODEL, big ? AiNewsMessages.WHY_BIG_MODEL : AiNewsMessages.WHY_MODEL);
        }
        String title = ChatLanguage.fold(item.title());
        int points = 0;
        List<String> why = new ArrayList<>();
        NewsTag tag = NewsTag.OTHER;
        if (source.tier() == Tier.OFFICIAL) {
            points += OFFICIAL_POINTS;
            why.add(AiNewsMessages.WHY_OFFICIAL);
        }
        if (NAMES.matcher(title).find() || source.tier() == Tier.OFFICIAL) {
            points += NAME_POINTS;
            why.add(AiNewsMessages.WHY_NAME);
        }
        if (source.tier() == Tier.BLOG) points += BLOG_POINTS;
        boolean deal = DEAL.matcher(title).find();
        if (deal || POLICY.matcher(title).find()) {
            points += SERIOUS_POINTS;
            tag = deal ? NewsTag.DEAL : NewsTag.POLICY;
            why.add(tag.shown());
        }
        if (RELEASE.matcher(title).find() || source.tier() == Tier.OFFICIAL && STARTS_WITH_MODEL.matcher(title).find()) {
            points += RELEASE_POINTS;
            tag = NewsTag.RELEASE;
            why.add(tag.shown());
        }
        if (GUIDE.matcher(title).find()) {
            points += GUIDE_POINTS;
            tag = NewsTag.GUIDE;
            why.add(tag.shown());
        }
        return new Score(points, tag, String.join(", ", why));
    }

    /** Nguồn tổng hợp có cả tin ngoài lề. */
    public static boolean aboutAi(NewsSource source, String title) {
        boolean mixed = source.tier() == Tier.LOCAL && source != NewsSource.GENK || source == NewsSource.HACKER_NEWS;
        return !mixed || ABOUT_AI.matcher(ChatLanguage.fold(title)).find();
    }
}
