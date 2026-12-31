package vn.botnhacviec.support;

import vn.botnhacviec.channel.Channel;
import vn.botnhacviec.channel.ChannelAdapter;
import vn.botnhacviec.channel.ChannelException;
import vn.botnhacviec.channel.IncomingMessage;
import vn.botnhacviec.channel.OutgoingMessage;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Adapter giả cho Telegram: ghi lại mọi tin gửi đi, có thể giả lập lỗi theo từng chat. */
public class FakeChannelAdapter implements ChannelAdapter {

    public record Sent(String chatId, OutgoingMessage message) {
    }

    public record Ack(String chatId, String toast, String append) {
    }

    public record Photo(String chatId, String ref, byte[] backup, String caption) {
    }

    public record SentFile(String chatId, String name, byte[] data, String caption) {
    }

    public final List<SentFile> files = new CopyOnWriteArrayList<>();
    /** false là nền tảng không gửi được tệp. */
    public volatile boolean takesFiles = true;

    @Override
    public boolean sendFile(String chatId, String name, byte[] data, String caption) {
        if (takesFiles) files.add(new SentFile(chatId, name, data, caption));
        return takesFiles;
    }

    public List<SentFile> filesTo(String chatId) {
        return files.stream().filter(f -> f.chatId().equals(chatId)).toList();
    }

    public final List<Photo> photos = new CopyOnWriteArrayList<>();
    /** Ảnh "trên nền tảng" theo mã ảnh. */
    public final Map<String, byte[]> photoStore = new ConcurrentHashMap<>();

    @Override
    public java.util.Optional<byte[]> downloadPhoto(String photoRef) {
        return java.util.Optional.ofNullable(photoStore.get(photoRef));
    }

    @Override
    public void sendPhoto(String chatId, String photoRef, byte[] backup, String caption) {
        ReplySnapshot.photo(chatId, caption);
        photos.add(new Photo(chatId, photoRef, backup, caption));
    }

    public List<Photo> photosTo(String chatId) {
        return photos.stream().filter(p -> p.chatId().equals(chatId)).toList();
    }

    public final List<Sent> sent = new CopyOnWriteArrayList<>();
    public final List<Ack> acks = new CopyOnWriteArrayList<>();
    private final Map<String, ChannelException.Kind> failures = new ConcurrentHashMap<>();
    private final Channel channel;
    private final boolean buttons;

    public FakeChannelAdapter() {
        this(Channel.TELEGRAM, true);
    }

    public FakeChannelAdapter(Channel channel, boolean buttons) {
        this.channel = channel;
        this.buttons = buttons;
    }

    @Override
    public Channel channel() {
        return channel;
    }

    @Override
    public boolean supportsButtons() {
        return buttons;
    }

    @Override
    public void send(String chatId, OutgoingMessage message) {
        ChannelException.Kind k = failures.get(chatId);
        if (k != null) {
            throw new ChannelException(k, "giả lập lỗi " + k);
        }
        ReplySnapshot.sent(chatId, message);
        sent.add(new Sent(chatId, message));
    }

    @Override
    public void acknowledge(IncomingMessage callback, String toast, String appendText) {
        ReplySnapshot.acknowledged(callback.externalChatId(), toast, appendText);
        acks.add(new Ack(callback.externalChatId(), toast, appendText));
    }

    public void failFor(String chatId, ChannelException.Kind kind) {
        failures.put(chatId, kind);
    }

    public void clearFailures() {
        failures.clear();
    }

    public List<OutgoingMessage> to(String chatId) {
        return sent.stream().filter(s -> s.chatId().equals(chatId)).map(Sent::message).toList();
    }

    public OutgoingMessage last(String chatId) {
        List<OutgoingMessage> l = to(chatId);
        if (l.isEmpty()) {
            throw new AssertionError("Chưa có tin nào gửi tới chat " + chatId);
        }
        return l.getLast();
    }

    public List<Ack> acksTo(String chatId) {
        return acks.stream().filter(a -> a.chatId().equals(chatId)).toList();
    }
}
