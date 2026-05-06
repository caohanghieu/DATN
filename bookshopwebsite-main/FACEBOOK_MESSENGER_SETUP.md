# Hướng dẫn cài đặt Facebook Messenger Webhook

## Tổng quan

Tính năng Facebook Messenger Webhook cho phép chatbot tự động phản hồi tin nhắn từ khách hàng qua Facebook Messenger. Khi khách hàng gửi tin nhắn, chatbot sẽ:
- Chào hỏi và hướng dẫn sử dụng
- Hiển thị danh sách sách nổi bật dạng carousel
- Cung cấp link trực tiếp đến website cửa hàng

---

## Bước 1: Tạo Facebook App

1. Truy cập [Facebook Developers](https://developers.facebook.com/)
2. Đăng nhập bằng tài khoản Facebook quản lý Page
3. Nhấn **"My Apps"** → **"Create App"**
4. Chọn **"Business"** → Nhấn **"Next"**
5. Điền thông tin:
   - **App Display Name**: `Ann Books Chatbot`
   - **App Contact Email**: email của bạn
6. Nhấn **"Create App"**

---

## Bước 2: Thêm Messenger Product

1. Trong App Dashboard, tìm mục **"Add Products"**
2. Tìm **"Messenger"** → Nhấn **"Set Up"**
3. Trong phần **"Access Tokens"**:
   - Nhấn **"Add or Remove Pages"**
   - Chọn Facebook Page của bạn (ví dụ: page Ann Books có ID `61570661085472`)
   - Cấp quyền truy cập
4. Nhấn **"Generate Token"** cho Page đã chọn
5. **Sao chép Page Access Token** (chuỗi dài) - giữ bí mật!

---

## Bước 3: Cấu hình Webhook

### 3.1 Sử dụng ngrok (cho localhost)

Vì Facebook cần gọi đến server của bạn qua HTTPS, bạn cần dùng ngrok để expose localhost:

```bash
# Cài đặt ngrok: https://ngrok.com/download
# Chạy ngrok
ngrok http 8080
```

Bạn sẽ nhận được URL dạng: `https://xxxx-xxx-xxx.ngrok-free.app`

### 3.2 Cấu hình Webhook trong Facebook App

1. Trong Messenger Settings → **"Webhooks"**
2. Nhấn **"Add Callback URL"**
3. Điền thông tin:
   - **Callback URL**: `https://xxxx-xxx-xxx.ngrok-free.app/webhook/facebook`
   - **Verify Token**: Chuỗi bạn tự chọn (ví dụ: `annbooks_verify_2024`)
4. Nhấn **"Verify and Save"**
5. Trong phần **"Webhook Fields"**, đăng ký (subscribe) các field:
   - ✅ `messages`
   - ✅ `messaging_postbacks` (tùy chọn)

---

## Bước 4: Cập nhật application.properties

Mở file `src/main/resources/application.properties` và cập nhật:

```properties
# Facebook Messenger Configuration
facebook.page.access-token=EAAxxxxxxxxxxxxxx    # <-- Paste Page Access Token từ Bước 2
facebook.webhook.verify-token=annbooks_verify_2024  # <-- Cùng verify token từ Bước 3.2
facebook.api.url=https://graph.facebook.com/v18.0/me/messages
facebook.page.id=61570661085472
app.base-url=https://xxxx-xxx-xxx.ngrok-free.app    # <-- URL ngrok hoặc domain production
```

> ⚠️ **Lưu ý**: Khi deploy lên server thật, thay `app.base-url` bằng domain chính thức.

---

## Bước 5: Chạy ứng dụng và test

### 5.1 Khởi động ứng dụng

```bash
mvn spring-boot:run
```

### 5.2 Test Webhook Verification (thủ công)

```bash
curl "http://localhost:8080/webhook/facebook?hub.mode=subscribe&hub.verify_token=annbooks_verify_2024&hub.challenge=test_challenge_123"
```

Kết quả mong đợi: `test_challenge_123`

### 5.3 Test qua Facebook Messenger

1. Mở Facebook Page của bạn
2. Nhấn **"Gửi tin nhắn"** (hoặc mở Messenger)
3. Gửi các tin nhắn test:

| Tin nhắn | Phản hồi mong đợi |
|----------|-------------------|
| `xin chào` | Lời chào + hướng dẫn sử dụng |
| `sản phẩm` | Danh sách 5 sách dạng carousel |
| `sách` | Danh sách 5 sách dạng carousel |
| `product` | Danh sách 5 sách dạng carousel |
| `website` | Link đến cửa hàng online |
| `trợ giúp` | Hướng dẫn chi tiết |

---

## Cấu trúc mã nguồn

```
src/main/java/com/caohieu/rookbooks/
├── config/
│   └── FacebookMessengerConfig.java     # Cấu hình Facebook (token, URL, ...)
├── controller/rest/impl/
│   └── FacebookWebhookController.java   # Endpoint GET/POST /webhook/facebook
├── service/
│   ├── FacebookMessengerService.java    # Interface
│   └── impl/
│       └── FacebookMessengerServiceImpl.java  # Logic xử lý chatbot
```

---

## Xử lý sự cố

### Webhook verification thất bại
- Kiểm tra `facebook.webhook.verify-token` trong `application.properties` khớp với token trong Facebook App
- Kiểm tra ngrok đang chạy và URL chính xác

### Chatbot không phản hồi
- Kiểm tra `facebook.page.access-token` hợp lệ
- Kiểm tra logs: `tail -f logs/spring-boot.log` hoặc console
- Đảm bảo Page đã subscribe webhook field `messages`

### Lỗi 403 khi gọi Send API
- Page Access Token có thể đã hết hạn → Generate token mới
- Kiểm tra quyền `pages_messaging` đã được cấp

### Carousel không hiển thị
- Facebook yêu cầu `image_url` phải là URL HTTPS hợp lệ
- Kiểm tra URL hình ảnh trong mock data có truy cập được không

---

## Ghi chú quan trọng

1. **Page Access Token**: Token này có thời hạn. Để có permanent token, bạn cần:
   - Vào [Graph API Explorer](https://developers.facebook.com/tools/explorer/)
   - Chọn App → Page → Generate Long-Lived Token

2. **HTTPS bắt buộc**: Facebook chỉ gọi webhook qua HTTPS. Dùng ngrok cho development.

3. **Thời gian phản hồi**: Facebook yêu cầu webhook phản hồi trong 20 giây, nếu không sẽ retry.

4. **App Review**: Để chatbot hoạt động với người dùng ngoài (không phải admin/tester), bạn cần submit App Review trên Facebook.
