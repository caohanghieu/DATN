package com.caohieu.rookbooks.service.impl;

import com.caohieu.rookbooks.config.FacebookMessengerConfig;
import com.caohieu.rookbooks.service.FacebookMessengerService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Triển khai service tích hợp Facebook Messenger.
 * Xử lý tin nhắn đến, phân tích keyword, và phản hồi qua Facebook Send API.
 */
@Service
@Slf4j
public class FacebookMessengerServiceImpl implements FacebookMessengerService {

    private final FacebookMessengerConfig config;
    private final RestTemplate restTemplate;
    private final String appBaseUrl;

    public FacebookMessengerServiceImpl(
            FacebookMessengerConfig config,
            @Qualifier("facebookRestTemplate") RestTemplate restTemplate,
            @Value("${app.base-url}") String appBaseUrl) {
        this.config = config;
        this.restTemplate = restTemplate;
        this.appBaseUrl = appBaseUrl;
    }

    /**
     * Xử lý tin nhắn đến từ người dùng Facebook.
     * Phân tích nội dung và phản hồi phù hợp.
     */
    @Override
    public void handleIncomingMessage(String senderId, String messageText) {
        if (messageText == null || messageText.trim().isEmpty()) {
            sendTextMessage(senderId, "Xin lỗi, tôi không hiểu tin nhắn của bạn. Hãy gửi \"sản phẩm\" để xem danh sách sách!");
            return;
        }

        String lowerMessage = messageText.trim().toLowerCase();

        // Kiểm tra keyword liên quan đến sản phẩm
        if (containsProductKeyword(lowerMessage)) {
            sendTextMessage(senderId, "📚 Đây là danh sách sách nổi bật từ cửa hàng Ann Books:");
            sendProductList(senderId);
            return;
        }

        // Kiểm tra lời chào
        if (containsGreetingKeyword(lowerMessage)) {
            sendTextMessage(senderId,
                    "Xin chào! 👋 Tôi là chatbot của Cửa hàng sách Ann Books.\n\n" +
                    "Bạn có thể:\n" +
                    "📚 Gửi \"sản phẩm\" hoặc \"sách\" để xem danh sách sách nổi bật\n" +
                    "🔗 Gửi \"website\" để nhận link cửa hàng\n" +
                    "❓ Gửi \"trợ giúp\" để xem hướng dẫn");
            return;
        }

        // Kiểm tra yêu cầu link website
        if (containsWebsiteKeyword(lowerMessage)) {
            sendTextMessage(senderId,
                    "🌐 Truy cập cửa hàng của chúng tôi tại:\n" +
                    appBaseUrl + "\n\n" +
                    "📖 Xem tất cả sách: " + appBaseUrl + "/shop\n" +
                    "💬 Chat với trợ lý sách: " + appBaseUrl + "/chat");
            return;
        }

        // Kiểm tra yêu cầu trợ giúp
        if (containsHelpKeyword(lowerMessage)) {
            sendTextMessage(senderId,
                    "📖 Hướng dẫn sử dụng chatbot Ann Books:\n\n" +
                    "1️⃣ Gửi \"sản phẩm\" hoặc \"sách\" → Xem danh sách sách nổi bật\n" +
                    "2️⃣ Gửi \"website\" → Nhận link cửa hàng online\n" +
                    "3️⃣ Gửi \"xin chào\" → Bắt đầu trò chuyện\n\n" +
                    "Cảm ơn bạn đã quan tâm đến Ann Books! 💝");
            return;
        }

        // Mặc định - hướng dẫn sử dụng
        sendTextMessage(senderId,
                "Cảm ơn bạn đã nhắn tin! 😊\n\n" +
                "Tôi có thể giúp bạn:\n" +
                "📚 Gửi \"sản phẩm\" → Xem sách nổi bật\n" +
                "🌐 Gửi \"website\" → Link cửa hàng\n" +
                "❓ Gửi \"trợ giúp\" → Hướng dẫn chi tiết");
    }

    /**
     * Gửi tin nhắn văn bản đến người dùng qua Facebook Send API.
     */
    @Override
    public void sendTextMessage(String recipientId, String text) {
        String url = config.getApi().getUrl() + "?access_token=" + config.getPage().getAccessToken();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("recipient", Map.of("id", recipientId));
        body.put("message", Map.of("text", text));

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            log.info("Facebook Send API response [text]: status={}", response.getStatusCode());
        } catch (Exception e) {
            log.error("Lỗi khi gửi tin nhắn text đến Facebook: recipientId={}, error={}", recipientId, e.getMessage());
        }
    }

    /**
     * Gửi danh sách sản phẩm dạng Generic Template (carousel) qua Facebook Send API.
     * Sử dụng mock data 5 sản phẩm sách nổi bật.
     */
    @Override
    public void sendProductList(String recipientId) {
        String url = config.getApi().getUrl() + "?access_token=" + config.getPage().getAccessToken();

        List<Map<String, Object>> elements = buildProductElements();

        Map<String, Object> payload = Map.of("template_type", "generic", "elements", elements);
        Map<String, Object> attachment = Map.of("type", "template", "payload", payload);
        Map<String, Object> message = Map.of("attachment", attachment);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("recipient", Map.of("id", recipientId));
        body.put("message", message);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            log.info("Facebook Send API response [product list]: status={}", response.getStatusCode());
        } catch (Exception e) {
            log.error("Lỗi khi gửi danh sách sản phẩm đến Facebook: recipientId={}, error={}", recipientId, e.getMessage());
        }
    }

    // ==================== Private Helper Methods ====================

    /**
     * Tạo danh sách sản phẩm mock data dạng Generic Template elements.
     * Mỗi element bao gồm: title, subtitle (giá), image_url, buttons (Xem chi tiết + Mua ngay).
     */
    private List<Map<String, Object>> buildProductElements() {
        List<Map<String, Object>> elements = new ArrayList<>();

        // Mock data - 5 sản phẩm sách nổi bật
        Object[][] products = {
            {1L, "Đắc Nhân Tâm", "Dale Carnegie", 68000, "https://salt.tikicdn.com/cache/280x280/ts/product/df/7d/da/d340edda2b0eacb7ddc47537cddb5e08.jpg"},
            {2L, "Nhà Giả Kim", "Paulo Coelho", 59000, "https://salt.tikicdn.com/cache/280x280/ts/product/66/5f/48/2efc3e55ef0cfbe1b1750c3b19ee9b32.jpg"},
            {3L, "Tuổi Trẻ Đáng Giá Bao Nhiêu", "Rosie Nguyễn", 72000, "https://salt.tikicdn.com/cache/280x280/ts/product/9e/13/00/3e8bfcbd2d8cd90a15d0e553ce41e169.jpg"},
            {4L, "Cà Phê Cùng Tony", "Tony Buổi Sáng", 52000, "https://salt.tikicdn.com/cache/280x280/ts/product/2a/a1/5a/9b68b1c0574e9a4d6a23a2ce1da4e0f9.jpg"},
            {5L, "Tôi Thấy Hoa Vàng Trên Cỏ Xanh", "Nguyễn Nhật Ánh", 89000, "https://salt.tikicdn.com/cache/280x280/ts/product/73/54/d5/d1caf7a543ab3f3a9462cbf3a8e50a90.jpg"}
        };

        for (Object[] product : products) {
            Long id = (Long) product[0];
            String title = (String) product[1];
            String author = (String) product[2];
            int price = (int) product[3];
            String imageUrl = (String) product[4];

            String productUrl = appBaseUrl + "/shop/product/" + id;
            String formattedPrice = formatPrice(price);

            Map<String, Object> element = new LinkedHashMap<>();
            element.put("title", title);
            element.put("subtitle", "✍️ " + author + "\n💰 " + formattedPrice + " VND");
            element.put("image_url", imageUrl);
            element.put("default_action", Map.of(
                "type", "web_url",
                "url", productUrl,
                "webview_height_ratio", "tall"
            ));
            element.put("buttons", List.of(
                Map.of(
                    "type", "web_url",
                    "url", productUrl,
                    "title", "📖 Xem chi tiết"
                ),
                Map.of(
                    "type", "web_url",
                    "url", productUrl,
                    "title", "🛒 Mua ngay"
                )
            ));

            elements.add(element);
        }

        return elements;
    }

    /**
     * Format giá tiền theo định dạng Việt Nam (dấu chấm phân cách hàng nghìn).
     */
    private String formatPrice(int price) {
        return String.format("%,d", price).replace(",", ".");
    }

    private boolean containsProductKeyword(String message) {
        String[] keywords = {"product", "sản phẩm", "san pham", "sách", "sach", "book", "books",
                             "mua sách", "mua sach", "xem sách", "xem sach", "danh sách", "danh sach"};
        return containsAny(message, keywords);
    }

    private boolean containsGreetingKeyword(String message) {
        String[] keywords = {"hello", "hi", "xin chào", "xin chao", "chào", "chao",
                             "hey", "good morning", "good evening"};
        return containsAny(message, keywords);
    }

    private boolean containsWebsiteKeyword(String message) {
        String[] keywords = {"website", "web", "trang web", "link", "cửa hàng", "cua hang", "shop"};
        return containsAny(message, keywords);
    }

    private boolean containsHelpKeyword(String message) {
        String[] keywords = {"help", "trợ giúp", "tro giup", "hướng dẫn", "huong dan", "hỗ trợ", "ho tro"};
        return containsAny(message, keywords);
    }

    private boolean containsAny(String message, String[] keywords) {
        for (String keyword : keywords) {
            if (message.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
