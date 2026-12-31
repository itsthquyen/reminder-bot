package vn.botnhacviec.channel.telegram;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;
import vn.botnhacviec.channel.constants.ChannelLimits;
import vn.botnhacviec.channel.telegram.TelegramDtos.TgResponse;
import vn.botnhacviec.channel.telegram.TelegramDtos.Update;
import vn.botnhacviec.channel.telegram.TelegramDtos.User;
import vn.botnhacviec.channel.telegram.constants.TelegramApiClientMessages;
import vn.botnhacviec.channel.telegram.constants.TelegramApiClientPatterns;
import vn.botnhacviec.common.constants.HttpCodes;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gọi Telegram Bot API trực tiếp bằng RestClient (không dùng thư viện ngoài → không lo tương thích
 * phiên bản Spring Boot). Mọi thông báo lỗi đều được che token.
 */
public class TelegramApiClient {

    /** Thời gian chờ tối đa của long polling (giây). */
    public static final int POLL_TIMEOUT = 50;
    public static final List<String> ALLOWED_UPDATES = List.of("message", "edited_message", "callback_query", "my_chat_member");

    private final RestClient rest;
    private final RestClient files;
    private final String token;

    public TelegramApiClient(RestClient.Builder builder, String apiUrl, String token) {
        this.token = token;
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(ChannelLimits.CONNECT_SECONDS))
                .followRedirects(HttpClient.Redirect.NORMAL).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(POLL_TIMEOUT + ChannelLimits.POLL_MARGIN_SECONDS));
        this.rest = builder.clone()
                .baseUrl(apiUrl + "/bot" + token)
                .requestFactory(factory)
                .build();
        this.files = builder.clone()
                .baseUrl(apiUrl + "/file/bot" + token)
                .requestFactory(factory)
                .build();
    }

    public User getMe() {
        return call("getMe", Map.of(), new ParameterizedTypeReference<TgResponse<User>>() {
        });
    }

    public List<Update> getUpdates(long offset, int timeoutSeconds) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("offset", offset);
        body.put("timeout", timeoutSeconds);
        body.put("allowed_updates", ALLOWED_UPDATES);
        return call("getUpdates", body, new ParameterizedTypeReference<TgResponse<List<Update>>>() {
        });
    }

    public void sendMessage(String chatId, String text, Map<String, Object> replyMarkup) {
        sendMessage(chatId, text, replyMarkup, List.of());
    }

    /** entities: các mốc giờ và liên kết trong tin, rỗng nếu không có. */
    public void sendMessage(String chatId, String text, Map<String, Object> replyMarkup, List<Map<String, Object>> entities) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("chat_id", chatId(chatId));
        body.put("text", text);
        body.put("link_preview_options", Map.of("is_disabled", true));
        if (!entities.isEmpty()) body.put("entities", entities);
        if (replyMarkup != null) {
            body.put("reply_markup", replyMarkup);
        }
        call("sendMessage", body, new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    /** Tin nhắn định dạng, dùng để hiện bảng. */
    public void sendRichMessage(String chatId, String html, Map<String, Object> replyMarkup) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("chat_id", chatId(chatId));
        body.put("rich_message", Map.of("html", html));
        if (replyMarkup != null) body.put("reply_markup", replyMarkup);
        call("sendRichMessage", body, new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    /** Tin chỉ người vừa bấm nút thấy. Phải gửi trong 15 giây kể từ lúc bấm. */
    public void sendPrivately(String callbackId, String text) {
        call("sendMessage", Map.of("text", text, "ephemeral_message_parameters", Map.of("callback_query_id", callbackId)),
                new ParameterizedTypeReference<TgResponse<Object>>() {
                });
    }

    /** Tải file người dùng gửi (bot tải được tối đa 20 MB). */
    public byte[] downloadFile(String fileId) {
        if (fileId.startsWith(TelegramApiClientPatterns.DOCUMENT)) fileId = fileId.substring(TelegramApiClientPatterns.DOCUMENT.length());
        TelegramDtos.TgFile f = call("getFile", Map.of("file_id", fileId),
                new ParameterizedTypeReference<TgResponse<TelegramDtos.TgFile>>() {
                });
        if (f != null && f.fileSize() != null && f.fileSize() > ChannelLimits.MAX_IMAGE_BYTES)
            throw new TelegramApiException(HttpCodes.CONTENT_TOO_LARGE,TelegramApiClientMessages.ANH_VUOT_10_MIB,null,false);
        if (f == null || f.filePath() == null) {
            throw new TelegramApiException(0, TelegramApiClientMessages.TELEGRAM_KHONG_TRA_DUONG_DAN, null, false);
        }
        try {
            byte[] data = files.get().uri("/" + f.filePath()).exchange((request,response) -> {
                if (!response.getStatusCode().is2xxSuccessful()) return null;
                byte[] body = response.getBody().readNBytes(ChannelLimits.MAX_IMAGE_BYTES + 1);
                return body.length > ChannelLimits.MAX_IMAGE_BYTES ? null : body;
            });
            if (data == null) {
                throw new TelegramApiException(0, TelegramApiClientMessages.FILE_RONG, null, true);
            }
            return data;
        } catch (RestClientException e) {
            throw new TelegramApiException(0, hideToken(String.valueOf(e.getMessage())), null, true);
        }
    }

    /** Gửi lại ảnh bằng file_id (không phải tải lên lại). */
    public void sendPhoto(String chatId, String fileId, String caption, Map<String, Object> keyboard) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (keyboard != null) body.put("reply_markup", keyboard);
        body.put("chat_id", chatId(chatId));
        boolean document = fileId.startsWith(TelegramApiClientPatterns.DOCUMENT);
        if (document) body.put("document", fileId.substring(TelegramApiClientPatterns.DOCUMENT.length()));
        else body.put("photo", fileId);
        if (caption != null) {
            body.put("caption", caption.length() > ChannelLimits.MAX_CAPTION ? caption.substring(0, ChannelLimits.MAX_CAPTION) : caption);
        }
        call(document ? "sendDocument" : "sendPhoto", body, new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    /** Tải ảnh lên từ bộ nhớ (dùng khi file_id không còn dùng được). */
    public void uploadPhoto(String chatId, byte[] image, String caption, Map<String, Object> keyboard) {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("chat_id", chatId);
        if (keyboard != null) form.add("reply_markup", JSON.writeValueAsString(keyboard));
        if (caption != null) {
            form.add("caption", caption.length() > ChannelLimits.MAX_CAPTION ? caption.substring(0, ChannelLimits.MAX_CAPTION) : caption);
        }
        form.add("photo", file(image, "photo.jpg"));
        upload("/sendPhoto", form);
    }

    /** Gửi một tệp từ bộ nhớ, giữ nguyên tên để điện thoại biết mở bằng ứng dụng nào. */
    public void uploadDocument(String chatId, String name, byte[] data, String caption) {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("chat_id", chatId);
        if (caption != null) form.add("caption", caption);
        form.add("disable_content_type_detection", "true");
        form.add("document", file(data, name));
        upload("/sendDocument", form);
    }

    /** Gửi tin thoại, dữ liệu là OGG mã hóa Opus. */
    public void uploadVoice(String chatId, byte[] ogg) {
        var form = new LinkedMultiValueMap<String, Object>();
        form.add("chat_id", chatId);
        form.add("voice", file(ogg, "voice.ogg"));
        upload("/sendVoice", form);
    }

    private static Resource file(byte[] data, String name) {
        return new ByteArrayResource(data) {
            @Override
            public String getFilename() {
                return name;
            }
        };
    }

    private void upload(String method, MultiValueMap<String, Object> form) {
        TgResponse<Object> r;
        try {
            r = rest.post().uri(method).contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                    .exchange((req, res) -> res.bodyTo(new ParameterizedTypeReference<TgResponse<Object>>() {
                    }));
        } catch (RestClientException e) {
            throw new TelegramApiException(0, hideToken(String.valueOf(e.getMessage())), null, true);
        }
        if (r == null || !r.ok()) {
            throw new TelegramApiException(r == null || r.errorCode() == null ? 0 : r.errorCode(),
                    r == null ? TelegramApiClientMessages.PHAN_HOI_RONG : hideToken(String.valueOf(r.description())), null, r == null);
        }
    }

    private static final ObjectMapper JSON = new ObjectMapper();

    public void answerCallbackQuery(String callbackId, String text) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("callback_query_id", callbackId);
        if (text != null) {
            body.put("text", text);
        }
        call("answerCallbackQuery", body, new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    /** Sửa nội dung tin; không gửi reply_markup nghĩa là gỡ hết nút. */
    /** Thay cả nội dung và hàng nút của một tin đã gửi. */
    public void editMessage(String chatId, String messageId, String text, Map<String, Object> keyboard, List<Map<String, Object>> entities) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("chat_id", chatId(chatId));
        body.put("message_id", Long.parseLong(messageId));
        body.put("text", text);
        body.put("link_preview_options", Map.of("is_disabled", true));
        if (!entities.isEmpty()) body.put("entities", entities);
        if (keyboard != null) body.put("reply_markup", keyboard);
        call("editMessageText", body, new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    public void editMessageText(String chatId, String messageId, String text) {
        call("editMessageText", Map.of("chat_id", chatId(chatId), "message_id", Long.parseLong(messageId), "text", text),
                new ParameterizedTypeReference<TgResponse<Object>>() {
                });
    }

    /** Gỡ nút khỏi tin nhắn. */
    public void removeKeyboard(String chatId, String messageId) {
        call("editMessageReplyMarkup", Map.of("chat_id", chatId(chatId), "message_id", Long.parseLong(messageId)),
                new ParameterizedTypeReference<TgResponse<Object>>() {
                });
    }

    public void setMyCommands(List<Map<String, String>> commands) {
        call("setMyCommands", Map.of("commands", commands), new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    /** Nút menu của bot mở dashboard dưới dạng Telegram Mini App (URL phải là https). */
    public void setMenuWebApp(String text, String url) {
        call("setChatMenuButton", Map.of("menu_button", Map.of("type", "web_app", "text", text,
                "web_app", Map.of("url", url))), new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    public void deleteWebhook() {
        call("deleteWebhook", Map.of("drop_pending_updates", false), new ParameterizedTypeReference<TgResponse<Object>>() {
        });
    }

    public void setWebhook(String url, String secret) {
        call("setWebhook", Map.of("url", url, "secret_token", secret, "allowed_updates", ALLOWED_UPDATES),
                new ParameterizedTypeReference<TgResponse<Object>>() {
                });
    }

    private <T> T call(String method, Map<String, Object> body, ParameterizedTypeReference<TgResponse<T>> type) {
        TgResponse<T> r;
        try {
            r = rest.post()
                    .uri("/" + method)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .exchange((req, res) -> res.bodyTo(type));
        } catch (RestClientException e) {
            throw new TelegramApiException(0, hideToken(String.valueOf(e.getMessage())), null, true);
        }
        if (r == null) {
            throw new TelegramApiException(0, TelegramApiClientMessages.PHAN_HOI_RONG_TU.formatted(method), null, true);
        }
        if (!r.ok()) {
            Integer retry = r.parameters() == null ? null : r.parameters().retryAfter();
            throw new TelegramApiException(r.errorCode() == null ? 0 : r.errorCode(),
                    hideToken(String.valueOf(r.description())), retry, false);
        }
        return r.result();
    }

    private String hideToken(String s) {
        return token == null || token.isEmpty() ? s : s.replace(token, "***");
    }

    private static Object chatId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            return id;
        }
    }
}
