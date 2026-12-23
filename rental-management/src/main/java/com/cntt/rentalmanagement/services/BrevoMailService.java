package com.cntt.rentalmanagement.services;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.HtmlUtils;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

@Service
@Slf4j
public class BrevoMailService {
    private static final String ENDPOINT = "https://api.brevo.com/v3/smtp/email";
    private final RestTemplate client;
    private final String apiKey;
    private final String sender;
    private final String senderName;
    private final String contactTo;
    private final String frontendUrl;

    public BrevoMailService(RestTemplateBuilder builder,
                            @Value("${brevo.api-key}") String apiKey,
                            @Value("${brevo.sender}") String sender,
                            @Value("${brevo.sender-name}") String senderName,
                            @Value("${brevo.contact-to}") String contactTo,
                            @Value("${app.frontendUrl}") String frontendUrl) {
        this.client = builder.setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10)).build();
        this.apiKey = apiKey.trim();
        this.sender = sender.trim();
        this.senderName = senderName;
        this.contactTo = StringUtils.hasText(contactTo) ? contactTo.trim() : this.sender;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public void sendConfirmation(String email, String name, String token) {
        String html = template("confirm-email.html")
                .replace("FRONTEND_URL", frontendUrl)
                .replace("ACTION_TOKEN", token)
                .replace("NAME", HtmlUtils.htmlEscape(name, "UTF-8"));
        send(email, "Xác thực tài khoản", html, null);
    }

    public void sendPasswordReset(String email, String token) {
        String html = template("forgot-password.html")
                .replace("FRONTEND_URL", frontendUrl)
                .replace("ACTION_TOKEN", token);
        send(email, "Yêu cầu cấp lại mật khẩu", html, null);
    }

    public void sendContact(String name, String subject, String message, String replyTo) {
        sendMessage(contactTo, name, subject, message, replyTo);
    }

    public void sendMessage(String to, String name, String subject, String message, String replyTo) {
        String body = HtmlUtils.htmlEscape(message, "UTF-8").replace("\n", "<br>");
        if (StringUtils.hasText(replyTo)) {
            body += "<br>Email: " + HtmlUtils.htmlEscape(replyTo, "UTF-8");
        }
        String html = template("send-email.html")
                .replace("NAM NGHIEM", HtmlUtils.htmlEscape(name, "UTF-8"))
                .replace("DESCRIPTION", body);
        send(to, subject, html, replyTo);
    }

    private String template(String file) {
        try (InputStream in = new ClassPathResource(file).getInputStream()) {
            return StreamUtils.copyToString(in, UTF_8);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Không đọc được mẫu email.");
        }
    }

    private void send(String to, String subject, String html, String replyTo) {
        if (!StringUtils.hasText(apiKey) || !StringUtils.hasText(sender)) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Chưa cấu hình dịch vụ gửi email.");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", apiKey);
        Map<String, Object> payload = new HashMap<>();
        payload.put("sender", Map.of("name", senderName, "email", sender));
        payload.put("to", List.of(Map.of("email", to)));
        payload.put("subject", subject);
        payload.put("htmlContent", html);
        if (StringUtils.hasText(replyTo)) {
            payload.put("replyTo", Map.of("email", replyTo));
        }

        try {
            ResponseEntity<JsonNode> response = client.postForEntity(ENDPOINT, new HttpEntity<>(payload, headers), JsonNode.class);
            if (response.getStatusCode() == HttpStatus.CREATED && response.getBody() != null
                    && StringUtils.hasText(response.getBody().path("messageId").asText(null))) {
                return;
            }
            log.warn("Unexpected Brevo response (HTTP {})", response.getStatusCodeValue());
        } catch (RestClientResponseException e) {
            log.warn("Brevo rejected email (HTTP {})", e.getRawStatusCode());
        } catch (RestClientException e) {
            log.warn("Brevo request failed ({})", e.getClass().getSimpleName());
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Gửi email thất bại. Vui lòng thử lại sau.");
    }
}
