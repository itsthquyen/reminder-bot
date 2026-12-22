package vn.botnhacviec.dashboard.dto;

import java.util.List;

public record SettingsDto(String name, String timezone, String digestTime, String quietFrom, String quietTo,
                       String plan, boolean aiEnabled, String aiModel, List<ChannelAccountDto> accounts) {
}
