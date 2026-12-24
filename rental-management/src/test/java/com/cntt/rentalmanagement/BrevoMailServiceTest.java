package com.cntt.rentalmanagement;

import com.cntt.rentalmanagement.services.BrevoMailService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.restclient.test.MockServerRestTemplateCustomizer;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ResponseActions;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class BrevoMailServiceTest {
    private final MockServerRestTemplateCustomizer mock = new MockServerRestTemplateCustomizer();

    private BrevoMailService service(String key, String contact) {
        return new BrevoMailService(new RestTemplateBuilder(mock), key, "sender@example.com",
                "Nhà Trọ", contact, "https://nhatro.example.com/");
    }

    private ResponseActions expectMail(String recipient) {
        return mock.getServer().expect(requestTo("https://api.brevo.com/v3/smtp/email"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("api-key", "test-key"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().string(not(containsString("test-key"))))
                .andExpect(jsonPath("$.sender.name").value("Nhà Trọ"))
                .andExpect(jsonPath("$.sender.email").value("sender@example.com"))
                .andExpect(jsonPath("$.to[0].email").value(recipient));
    }

    @Test
    void rendersAccountLinksAndEscapesName() {
        BrevoMailService mail = service("test-key", "");
        String email = "user+1@example.com";
        expectMail(email)
                .andExpect(jsonPath("$.htmlContent").value(containsString("https://nhatro.example.com/confirm-email#confirm-token")))
                .andExpect(jsonPath("$.htmlContent").value(containsString("A &amp; B")))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"messageId\":\"id1\"}"));
        expectMail(email)
                .andExpect(jsonPath("$.htmlContent").value(containsString("https://nhatro.example.com/reset-password#reset-token")))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"messageId\":\"id2\"}"));
        mail.sendConfirmation(email, "A & B", "confirm-token");
        mail.sendPasswordReset(email, "reset-token");
        mock.getServer().verify();
    }

    @Test
    void routesContactAndOwnerMessagesAndKeepsSenderFixed() {
        BrevoMailService mail = service("test-key", "support@example.com");
        expectMail("support@example.com")
                .andExpect(jsonPath("$.replyTo.email").value("guest@example.com"))
                .andExpect(jsonPath("$.htmlContent").value(containsString("&lt;test&gt;")))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"messageId\":\"id1\"}"));
        expectMail("owner@example.com")
                .andExpect(jsonPath("$.subject").value("Tin thuê phòng"))
                .andExpect(jsonPath("$.replyTo.email").value("guest@example.com"))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"messageId\":\"id2\"}"));
        expectMail("owner@example.com")
                .andExpect(jsonPath("$.replyTo").doesNotExist())
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{\"messageId\":\"id3\"}"));
        mail.sendContact("Guest", "Cần hỗ trợ", "<test>", "guest@example.com");
        mail.sendMessage("owner@example.com", "Guest", "Tin thuê phòng", "Giá thuê", "guest@example.com");
        mail.sendMessage("owner@example.com", "Owner", "Thông báo", "Đã duyệt", null);
        mock.getServer().verify();
    }

    @Test
    void failsWithoutCredentialsBeforeMakingAnyRequest() {
        BrevoMailService mail = service("", "");
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> mail.sendPasswordReset("guest@example.com", "reset-token"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        mock.getServer().verify();
    }

    @Test
    void neverReportsSuccessForRejectedOrIncompleteResponses() {
        BrevoMailService mail = service("test-key", "");
        expectMail("sender@example.com").andRespond(withStatus(HttpStatus.UNAUTHORIZED).body("sensitive provider details"));
        expectMail("sender@example.com").andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("{}"));
        for (int i = 0; i < 2; i++) {
            ResponseStatusException error = assertThrows(ResponseStatusException.class,
                    () -> mail.sendContact("Guest", "Contact", "Hello", "guest@example.com"));
            assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
            assertFalse(error.getMessage().contains("sensitive"));
        }
        mock.getServer().verify();
    }
}
