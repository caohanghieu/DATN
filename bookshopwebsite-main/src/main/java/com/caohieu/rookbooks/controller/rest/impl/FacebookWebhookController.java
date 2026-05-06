package com.caohieu.rookbooks.controller.rest.impl;

import com.caohieu.rookbooks.config.FacebookMessengerConfig;
import com.caohieu.rookbooks.service.FacebookMessengerService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Controller xử lý Facebook Messenger Webhook.
 *
 * - GET  /webhook/facebook → Xác thực webhook (hub.challenge)
 * - POST /webhook/facebook → Nhận và xử lý tin nhắn từ người dùng
 */
@RestController
@RequestMapping("/webhook/facebook")
@RequiredArgsConstructor
@Slf4j
public class FacebookWebhookController {

    private final FacebookMessengerConfig config;
    private final FacebookMessengerService facebookMessengerService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Xác thực Webhook từ Facebook.
     * Facebook gửi GET request với các tham số:
     * - hub.mode: phải là "subscribe"
     * - hub.verify_token: phải khớp với token đã cấu hình
     * - hub.challenge: chuỗi cần trả về nếu xác thực thành công
     *
     * @return hub.challenge nếu hợp lệ, 403 Forbidden nếu không
     */
    @GetMapping
    public ResponseEntity<String> verifyWebhook(
            @RequestParam("hub.mode") String mode,
            @RequestParam("hub.verify_token") String verifyToken,
            @RequestParam("hub.challenge") String challenge) {

        log.info("Facebook Webhook verification: mode={}, token={}", mode, verifyToken);

        if ("subscribe".equals(mode) && config.getWebhook().getVerifyToken().equals(verifyToken)) {
            log.info("Webhook verification thành công!");
            return ResponseEntity.ok(challenge);
        }

        log.warn("Webhook verification thất bại: token không khớp hoặc mode không đúng");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Verification failed");
    }

    /**
     * Nhận tin nhắn từ Facebook Messenger.
     * Facebook gửi POST request với payload chứa thông tin tin nhắn.
     *
     * Cấu trúc payload:
     * {
     *   "object": "page",
     *   "entry": [{
     *     "messaging": [{
     *       "sender": { "id": "USER_PSID" },
     *       "message": { "text": "hello" }
     *     }]
     *   }]
     * }
     *
     * @param body JSON payload từ Facebook
     * @return 200 OK (Facebook yêu cầu phản hồi nhanh trong 20 giây)
     */
    @PostMapping
    public ResponseEntity<String> handleWebhook(@RequestBody String body) {
        log.info("Facebook Webhook nhận POST request");

        try {
            JsonNode jsonNode = objectMapper.readTree(body);

            // Kiểm tra object type
            String objectType = jsonNode.path("object").asText();
            if (!"page".equals(objectType)) {
                log.warn("Webhook nhận object type không phải 'page': {}", objectType);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Object type not supported");
            }

            // Duyệt qua các entry và messaging events
            JsonNode entries = jsonNode.path("entry");
            if (entries.isArray()) {
                for (JsonNode entry : entries) {
                    JsonNode messagingEvents = entry.path("messaging");
                    if (messagingEvents.isArray()) {
                        for (JsonNode event : messagingEvents) {
                            processMessagingEvent(event);
                        }
                    }
                }
            }

        } catch (Exception e) {
            log.error("Lỗi khi xử lý webhook payload: {}", e.getMessage(), e);
        }

        // Luôn trả về 200 OK để Facebook không retry
        return ResponseEntity.ok("EVENT_RECEIVED");
    }

    /**
     * Xử lý từng messaging event.
     * Trích xuất sender ID và message text, chuyển đến service xử lý.
     */
    private void processMessagingEvent(JsonNode event) {
        // Lấy sender ID
        String senderId = event.path("sender").path("id").asText();

        // Kiểm tra có phải message event (không phải postback, delivery, read, ...)
        JsonNode messageNode = event.path("message");
        if (!messageNode.isMissingNode() && messageNode.has("text")) {
            String messageText = messageNode.path("text").asText();

            log.info("Tin nhắn từ senderId={}: {}", senderId, messageText);

            // Bỏ qua echo messages (tin nhắn do chính page gửi)
            if (messageNode.has("is_echo") && messageNode.path("is_echo").asBoolean()) {
                log.info("Bỏ qua echo message từ page");
                return;
            }

            // Chuyển đến service xử lý
            facebookMessengerService.handleIncomingMessage(senderId, messageText);
        } else {
            log.info("Nhận event không phải text message từ senderId={}", senderId);
        }
    }
}
