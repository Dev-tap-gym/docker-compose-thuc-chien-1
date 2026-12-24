package com.cntt.rentalmanagement.services;

import com.cntt.rentalmanagement.config.RateLimitInterceptor;
import com.cntt.rentalmanagement.controller.AccountController;
import com.cntt.rentalmanagement.controller.AuthController;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.exception.MultipartUploadException;
import com.cntt.rentalmanagement.exception.RateLimitExceeded;
import io.github.bucket4j.TimeMeter;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.filter.ForwardedHeaderFilter;

import java.time.Duration;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RateLimitsTest {
    private final TimeMeter clock = mock(TimeMeter.class);
    private final RateLimits limits = new RateLimits(clock);
    private final AuthService auth = mock(AuthService.class);
    private final AccountService accounts = mock(AccountService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
                    new AuthController(auth, limits), new AccountController(accounts, limits))
            .addFilters(new ForwardedHeaderFilter())
            .addInterceptors(new RateLimitInterceptor(limits))
            .setControllerAdvice(new MultipartUploadException())
            .build();
    private static final String LOGIN = "{\"email\":\"User@example.org\",\"password\":\"test\"}";
    private static final String CONTACT = "{\"toEmail\":\"a@example.org\",\"title\":\"hi\","
            + "\"nameOfRentaler\":\"A\",\"description\":\"test\"}";

    @Test
    void successesOnlyConsumeIpQuotaAndRefillUsesElapsedTime() throws Exception {
        when(auth.login(any())).thenReturn("token");
        for (int i = 0; i < 6; i++) {
            mvc.perform(post("/auth/login").contentType(APPLICATION_JSON).content(LOGIN))
                    .andExpect(status().isOk());
        }
        mvc.perform(post("/auth/login").contentType(APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "6"))
                .andExpect(jsonPath("$.message").isNotEmpty());
        mvc.perform(post("/auth/login").header("X-Forwarded-For", "192.0.2.10")
                        .contentType(APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isOk());
        when(clock.currentTimeNanos()).thenReturn(Duration.ofSeconds(6).toNanos());
        mvc.perform(post("/auth/login").contentType(APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isOk());
        verify(auth, times(8)).login(any());
    }

    @Test
    void failedLoginQuotaFollowsNormalizedEmailAcrossIps() throws Exception {
        when(auth.login(any())).thenThrow(new BadRequestException("Invalid credentials"));
        for (int i = 1; i <= 5; i++) {
            mvc.perform(post("/auth/login").header("X-Forwarded-For", "192.0.2." + i)
                            .contentType(APPLICATION_JSON).content(LOGIN))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/auth/login").contentType(APPLICATION_JSON).content(LOGIN.replace("User", "user")))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "12"));
        verify(auth, times(5)).login(any());
    }

    @Test
    void signupAndRecoveryShareEmailQuotaBeforeSending() throws Exception {
        for (int i = 1; i <= 3; i++) {
            mvc.perform(post("/auth/forgot-password").header("X-Forwarded-For", "192.0.2." + i)
                            .contentType(APPLICATION_JSON).content("{\"email\":\"user@example.org\"}"))
                    .andExpect(status().isOk());
        }
        mvc.perform(post("/auth/signup").contentType(APPLICATION_JSON)
                        .content("{\"email\":\"USER@example.org\",\"name\":\"User\",\"password\":\"testtest\"}"))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "20"));
        verify(auth, never()).registerAccount(any());
    }

    @Test
    void allMailRoutesShareIpQuota() throws Exception {
        for (String route : new String[]{"/account/send-email/1", "/account/send-mail-rentaler",
                "/account/send-mail/contact", "/account/send-email/2"}) {
            mvc.perform(post(route).contentType(APPLICATION_JSON).content(CONTACT)).andExpect(status().isOk());
        }
        mvc.perform(post("/auth/forgot-password").contentType(APPLICATION_JSON).content(LOGIN))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "12"));
        verifyNoInteractions(auth);
    }

    @Test
    void multipartQuotaDoesNotBlockOtherPosts() throws Exception {
        for (int i = 0; i < 6; i++) {
            mvc.perform(multipart("/auth/upload-avatar").file("file", new byte[]{1}))
                    .andExpect(status().isOk());
        }
        mvc.perform(multipart("/auth/upload-profile").file("file", new byte[]{1}))
                .andExpect(status().isTooManyRequests()).andExpect(header().string("Retry-After", "3"));
        mvc.perform(post("/auth/change-password").contentType(APPLICATION_JSON).content("{\"oldPassword\":\"testtest\",\"newPassword\":\"testtest2\"}"))
                .andExpect(status().isOk());
        verify(auth, never()).uploadProfile(any(), any(), any(), any());
    }

    @Test
    void accountQuotasAreIndependentOfIpAndOfEachOther() {
        for (int i = 0; i < 20; i++) {
            limits.uploadFrom("192.0.2." + i, "user");
        }
        assertThrows(RateLimitExceeded.class, () -> limits.uploadFrom("192.0.2.21", "user"));
        limits.uploadFrom("192.0.2.21", "other");
        for (int i = 0; i < 5; i++) {
            limits.mailFrom("192.0.2." + i, "user");
        }
        assertThrows(RateLimitExceeded.class, () -> limits.mailFrom("192.0.2.21", "user"));
    }

    @Test
    void simultaneousRequestsCannotExceedBurst() {
        long accepted = IntStream.range(0, 40).parallel().filter(i -> {
            try {
                limits.loginFrom("192.0.2.1");
                return true;
            } catch (RateLimitExceeded e) {
                return false;
            }
        }).count();
        assertEquals(6, accepted);
    }
}
