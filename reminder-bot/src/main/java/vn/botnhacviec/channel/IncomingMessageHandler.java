package vn.botnhacviec.channel;

/** Nơi nhận mọi tin từ các nền tảng chat. Gói channel chỉ biết interface này, không biết phần hội thoại. */
public interface IncomingMessageHandler {

    void handle(IncomingMessage msg);
}
