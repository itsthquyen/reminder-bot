package vn.botnhacviec.weatheralert.job;

import org.springframework.stereotype.Component;
import vn.botnhacviec.feature.service.FeatureJob;
import vn.botnhacviec.weatheralert.service.RainAlertService;
import vn.botnhacviec.weatheralert.service.WeatherRuleService;

/** Xem dự báo cho lời nhắc theo thời tiết và báo sắp mưa. */
@Component
public class WeatherAlertJob implements FeatureJob {

    private final WeatherRuleService rules;
    private final RainAlertService alerts;

    public WeatherAlertJob(WeatherRuleService rules, RainAlertService alerts) {
        this.rules = rules;
        this.alerts = alerts;
    }

    @Override
    public void runDue() {
        rules.sendDue();
        alerts.sendDue();
    }
}
