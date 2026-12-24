package com.cntt.rentalmanagement;

import com.cntt.rentalmanagement.config.AppProperties;
import com.cntt.rentalmanagement.utils.CookieUtils;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import jakarta.servlet.http.Cookie;
import java.io.File;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class OAuthCookieTest {
    @Test
    void onlyAuthorizationRequestsAreDeserialized() {
        OAuth2AuthorizationRequest request = OAuth2AuthorizationRequest.authorizationCode()
                .authorizationUri("https://accounts.google.com/auth").clientId("id").redirectUri("https://api.example/cb")
                .scope("email", "profile").state("state").attributes(Map.of("registration_id", "google")).build();
        OAuth2AuthorizationRequest restored = read(CookieUtils.serialize(request), OAuth2AuthorizationRequest.class);
        assertEquals("state", restored.getState());
        assertEquals("google", restored.getAttribute("registration_id"));

        assertNull(read(CookieUtils.serialize(new File("x")), Object.class));
        assertNull(read("not a cookie", Object.class));
    }

    @Test
    void redirectsMustMatchSchemeHostAndPort() {
        AppProperties.OAuth2 oauth = new AppProperties.OAuth2()
                .authorizedRedirectUris(List.of("https://app.example/oauth2/redirect", "myandroidapp://oauth2/redirect"));
        assertTrue(oauth.isAuthorizedRedirectUri("https://app.example/other"));
        assertTrue(oauth.isAuthorizedRedirectUri("myandroidapp://oauth2/redirect"));
        for (String uri : List.of("http://app.example/", "https://evil.example/", "https://app.example:444/",
                "https://app.example@evil.example/", "//app.example/", "/", "not a uri")) {
            assertFalse(oauth.isAuthorizedRedirectUri(uri), uri);
        }
    }

    private static <T> T read(String value, Class<T> type) {
        return CookieUtils.deserialize(new Cookie("c", value), type);
    }
}
