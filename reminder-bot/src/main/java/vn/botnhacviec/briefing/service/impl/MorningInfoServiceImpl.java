package vn.botnhacviec.briefing.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.briefing.service.MorningInfoService;
import vn.botnhacviec.daily.service.DailyInfoService;
import vn.botnhacviec.marketprice.service.MarketNewsService;
import vn.botnhacviec.user.domain.AppUser;

import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class MorningInfoServiceImpl implements MorningInfoService {

    private final DailyInfoService daily;
    private final MarketNewsService market;

    public MorningInfoServiceImpl(DailyInfoService daily, MarketNewsService market) {
        this.daily = daily;
        this.market = market;
    }

    @Override
    public String text(AppUser user, boolean news) {
        return Stream.of(daily.morning(user.getId(), user.zone(), news), market.morning(user.zone())).filter(s -> !s.isEmpty())
                .collect(Collectors.joining("\n\n"));
    }
}
