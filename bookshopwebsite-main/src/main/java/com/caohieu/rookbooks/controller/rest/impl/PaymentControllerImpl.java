package com.caohieu.rookbooks.controller.rest.impl;

import com.caohieu.rookbooks.config.VNPayConfig;
import com.caohieu.rookbooks.controller.common.BaseController;
import com.caohieu.rookbooks.dto.OrderPerson;
import com.caohieu.rookbooks.dto.PaymentResDTO;
import com.caohieu.rookbooks.dto.VNPayRequestDTO;
import com.caohieu.rookbooks.entity.Order;
import com.caohieu.rookbooks.entity.User;
import com.caohieu.rookbooks.service.CartService;
import com.caohieu.rookbooks.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.HttpEntity;
import com.caohieu.rookbooks.config.MoMoConfig;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Controller
@CrossOrigin(origins = "http://localhost:8080")
@RequestMapping("/api/v1/payment")
@RequiredArgsConstructor
public class PaymentControllerImpl extends BaseController {

    private final CartService cartService;

    private final HttpSession session;

    private final OrderService orderService;

    @Value("${momo.partnerCode}")
    private String momoPartnerCode;

    @Value("${momo.accessKey}")
    private String momoAccessKey;

    @Value("${momo.secretKey}")
    private String momoSecretKey;

    @Value("${momo.endpoint}")
    private String momoEndpoint;

    @Value("${momo.returnUrl}")
    private String momoReturnUrl;

    @Value("${momo.notifyUrl}")
    private String momoNotifyUrl;

    @ResponseBody
    @PostMapping("/create_payment")
    public ResponseEntity<?> createPayment(HttpServletRequest req, @RequestBody VNPayRequestDTO vnPayRequestDTO) throws UnsupportedEncodingException {

        long amount = (long) vnPayRequestDTO.getTotalAmount() * 100L;
//        String bankCode = req.getParameter("bankCode");

        String vnp_TxnRef = VNPayConfig.getRandomNumber(8);
        String vnp_IpAddr = VNPayConfig.getIpAddress(req);

        String vnp_TmnCode = VNPayConfig.vnp_TmnCode;

        Map<String, String> vnp_Params = new HashMap<>();
        vnp_Params.put("vnp_Version", VNPayConfig.vnp_Version);
        vnp_Params.put("vnp_Command", VNPayConfig.vnp_Command);
        vnp_Params.put("vnp_TmnCode", vnp_TmnCode);
        vnp_Params.put("vnp_Amount", String.valueOf(amount));
        vnp_Params.put("vnp_CurrCode", "VND");
        vnp_Params.put("vnp_BankCode", vnPayRequestDTO.getBankCode());

//        if (bankCode != null && !bankCode.isEmpty()) {
//            vnp_Params.put("vnp_BankCode", bankCode);
//        }
        vnp_Params.put("vnp_TxnRef", vnp_TxnRef);
        vnp_Params.put("vnp_OrderInfo", "Thanh toan don hang:" + vnp_TxnRef);
        vnp_Params.put("vnp_OrderType", VNPayConfig.orderType);
        vnp_Params.put("vnp_Locale", "vn");

//        String locate = req.getParameter("language");
//        if (locate != null && !locate.isEmpty()) {
//            vnp_Params.put("vnp_Locale", locate);
//        } else {
//            vnp_Params.put("vnp_Locale", "vn");
//        }
        vnp_Params.put("vnp_ReturnUrl", VNPayConfig.vnp_ReturnUrl);
        vnp_Params.put("vnp_IpAddr", vnp_IpAddr);

        Calendar cld = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        String vnp_CreateDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_CreateDate", vnp_CreateDate);

        cld.add(Calendar.MINUTE, 15);
        String vnp_ExpireDate = formatter.format(cld.getTime());
        vnp_Params.put("vnp_ExpireDate", vnp_ExpireDate);

        List fieldNames = new ArrayList(vnp_Params.keySet());
        Collections.sort(fieldNames);
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();
        Iterator itr = fieldNames.iterator();
        while (itr.hasNext()) {
            String fieldName = (String) itr.next();
            String fieldValue = (String) vnp_Params.get(fieldName);
            if ((fieldValue != null) && (!fieldValue.isEmpty())) {
                //Build hash data
                hashData.append(fieldName);
                hashData.append('=');
                hashData.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                //Build query
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII.toString()));
                query.append('=');
                query.append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII.toString()));
                if (itr.hasNext()) {
                    query.append('&');
                    hashData.append('&');
                }
            }
        }
        String queryUrl = query.toString();
        String vnp_SecureHash = VNPayConfig.hmacSHA512(VNPayConfig.secretKey, hashData.toString());
        queryUrl += "&vnp_SecureHash=" + vnp_SecureHash;
        String paymentUrl = VNPayConfig.vnp_PayUrl + "?" + queryUrl;
//        com.google.gson.JsonObject job = new JsonObject();
//        job.addProperty("code", "00");
//        job.addProperty("message", "success");
//        job.addProperty("data", paymentUrl);
//        Gson gson = new Gson();
//        resp.getWriter().write(gson.toJson(job));

        PaymentResDTO paymentResDTO = new PaymentResDTO();
        paymentResDTO.setStatus("Ok");
        paymentResDTO.setMessage("Payment handled successfully");
        paymentResDTO.setUrl(paymentUrl);

        OrderPerson orderPerson = new OrderPerson();
        orderPerson.setFullName(vnPayRequestDTO.getFullName());
        orderPerson.setAddress(vnPayRequestDTO.getAddress());
        orderPerson.setEmail(vnPayRequestDTO.getEmail());
        orderPerson.setPhoneNumber(vnPayRequestDTO.getPhoneNumber());

        User curUser = getCurrentUser();

        orderService.createVNPayOrder(cartService.getCart(session), curUser, orderPerson);

        cartService.clearCart(session);

        return ResponseEntity.ok().body(paymentResDTO);
    }

    @GetMapping("/vnpay-return")
    public String handleVnPayReturn(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        Map<String, String[]> parameterMap = request.getParameterMap();
        for (String key : parameterMap.keySet()) {
            params.put(key, parameterMap.get(key)[0]);
        }

        String vnp_TxnRef = params.get("vnp_TxnRef");
        boolean isPaymentSuccess = "00".equals(params.get("vnp_ResponseCode"));

        if (isPaymentSuccess) {

            Order order = orderService.getOrderByVnpTxnRef(vnp_TxnRef);
            if (order != null) {
                orderService.updateUnpaidToPending(order);
            }

        }
        return "redirect:/orders";
    }

    @ResponseBody
    @PostMapping("/create_momo_payment")
    public ResponseEntity<?> createMoMoPayment(@RequestBody VNPayRequestDTO requestDTO) {
        try {
            String requestId = String.valueOf(System.currentTimeMillis());
            String amountStr = String.valueOf(Math.round(requestDTO.getTotalAmount()));
            String extraData = "";

            User curUser = getCurrentUser();

            OrderPerson orderPerson = new OrderPerson();
            orderPerson.setFullName(requestDTO.getFullName());
            orderPerson.setPhoneNumber(requestDTO.getPhoneNumber());
            orderPerson.setEmail(requestDTO.getEmail());
            orderPerson.setAddress(requestDTO.getAddress());

            // ✅ Tạo order
            Order order = orderService.createMoMoOrder(
                    cartService.getCart(session),
                    curUser,
                    orderPerson
            );

            // Giữ nguyên mã order gốc để còn callback query db
            String orderId = order.getCode();

            // ❗ build SAU KHI có orderId cuối cùng
            String orderInfo = "Thanh toan don hang MoMo " + orderId;

            // ✅ RAW SIGNATURE
            String rawSignature =
                    "accessKey=" + momoAccessKey +
                            "&amount=" + amountStr +
                            "&extraData=" + extraData +
                            "&ipnUrl=" + momoNotifyUrl +
                            "&orderId=" + orderId +
                            "&orderInfo=" + orderInfo +
                            "&partnerCode=" + momoPartnerCode +
                            "&redirectUrl=" + momoReturnUrl +
                            "&requestId=" + requestId +
                            "&requestType=captureWallet";

            // 🔥 SIGN
            String signature = MoMoConfig.signHmacSHA256(rawSignature, momoSecretKey);

            // 🔍 DEBUG (nên giữ)
            System.out.println("RAW SIGNATURE: " + rawSignature);
            System.out.println("SIGNATURE: " + signature);

            // ✅ REQUEST BODY
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("partnerCode", momoPartnerCode);
            requestBody.put("partnerName", "Ann Book Shop");
            requestBody.put("storeId", "AnnBookShop");
            requestBody.put("requestId", requestId);
            requestBody.put("amount", Long.parseLong(amountStr));
            requestBody.put("orderId", orderId);
            requestBody.put("orderInfo", orderInfo);
            requestBody.put("redirectUrl", momoReturnUrl);
            requestBody.put("ipnUrl", momoNotifyUrl);
            requestBody.put("lang", "vi");
            requestBody.put("extraData", extraData);
            requestBody.put("requestType", "captureWallet");
            requestBody.put("signature", signature);

            RestTemplate restTemplate = new RestTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            Map<String, Object> response = restTemplate.postForObject(momoEndpoint, entity, Map.class);

            PaymentResDTO paymentResDTO = new PaymentResDTO();
            paymentResDTO.setStatus("OK");
            paymentResDTO.setMessage("Successfully created MoMo payment");

            if (response != null && response.containsKey("payUrl")) {
                paymentResDTO.setUrl((String) response.get("payUrl"));
                cartService.clearCart(session);
            }

            return ResponseEntity.ok(paymentResDTO);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body("Error creating MoMo payment");
        }
    }

    @GetMapping("/momo-return")
    public String momoReturn(
            @RequestParam("orderId") String orderId,
            @RequestParam("resultCode") String resultCode) {

        Order order = orderService.getOrderByVnpTxnRef(orderId); // get order by code
        if (order != null) {
            if ("0".equals(resultCode)) {
                orderService.updateUnpaidToPending(order);
                return "redirect:/orders";
            } else {
                orderService.cancelOrder(order);
                return "redirect:/cart/checkout-momo"; // Redirect back to checkout
            }
        }
        return "redirect:/";
    }

    public String signHmacSHA256(String data, String key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKey = new SecretKeySpec(
                    key.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );
            mac.init(secretKey);

            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder(2 * rawHmac.length);
            for (byte b : rawHmac) {
                String hexChar = Integer.toHexString(0xff & b);
                if (hexChar.length() == 1) {
                    hex.append('0');
                }
                hex.append(hexChar);
            }
            return hex.toString(); // lowercase hex
        } catch (Exception e) {
            throw new RuntimeException("Error while signing MoMo", e);
        }
    }
}
