package vn.botnhacviec.channel;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** Tra adapter theo nền tảng. Nền tảng nào chưa cấu hình (thiếu token) thì không có adapter. */
@Component
public class ChannelRegistry {

    private final Map<Channel, ChannelAdapter> adapters = new EnumMap<>(Channel.class);

    public ChannelRegistry(ObjectProvider<ChannelAdapter> provider) {
        provider.orderedStream().forEach(a -> adapters.put(a.channel(), a));
    }

    public Optional<ChannelAdapter> get(Channel channel) {
        return Optional.ofNullable(adapters.get(channel));
    }
}
