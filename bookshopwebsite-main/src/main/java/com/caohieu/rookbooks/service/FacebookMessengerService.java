package com.caohieu.rookbooks.service;

/**
 * Service xử lý tích hợp Facebook Messenger.
 * Nhận tin nhắn từ webhook, phân tích nội dung và phản hồi qua Send API.
 */
public interface FacebookMessengerService {

    /**
     * Xử lý tin nhắn đến từ người dùng Facebook.
     *
     * @param senderId   ID người gửi (Facebook PSID)
     * @param messageText Nội dung tin nhắn
     */
    void handleIncomingMessage(String senderId, String messageText);

    /**
     * Gửi tin nhắn văn bản đến người dùng.
     *
     * @param recipientId ID người nhận (Facebook PSID)
     * @param text        Nội dung tin nhắn
     */
    void sendTextMessage(String recipientId, String text);

    /**
     * Gửi danh sách sản phẩm dạng carousel đến người dùng.
     *
     * @param recipientId ID người nhận (Facebook PSID)
     */
    void sendProductList(String recipientId);
}
