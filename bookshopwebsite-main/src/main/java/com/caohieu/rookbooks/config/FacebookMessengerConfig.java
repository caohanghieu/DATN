package com.caohieu.rookbooks.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Cấu hình Facebook Messenger Webhook.
 * Đọc các giá trị từ application.properties với prefix "facebook".
 */
@Configuration
@ConfigurationProperties(prefix = "facebook")
@Getter
@Setter
public class FacebookMessengerConfig {

    private Page page = new Page();
    private Webhook webhook = new Webhook();
    private Api api = new Api();

    @Getter
    @Setter
    public static class Page {
        private String accessToken;
        private String id;
    }

    @Getter
    @Setter
    public static class Webhook {
        private String verifyToken;
    }

    @Getter
    @Setter
    public static class Api {
        private String url;
    }

    /**
     * RestTemplate bean dùng để gọi Facebook Send API.
     */
    @Bean(name = "facebookRestTemplate")
    public RestTemplate facebookRestTemplate() {
        return new RestTemplate();
    }
}
