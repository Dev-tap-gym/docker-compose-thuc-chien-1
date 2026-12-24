package com.cntt.rentalmanagement.config;

import com.cntt.rentalmanagement.services.RateLimits;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartHttpServletRequest;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.security.Principal;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {
    private static final Set<String> MAIL_ROUTES = Set.of(
            "/auth/signup", "/auth/forgot-password", "/account/send-email/{id}",
            "/account/send-mail/contact", "/account/send-mail-rentaler");
    private final RateLimits limits;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        boolean post = "POST".equals(request.getMethod());
        if (!post && !"PUT".equals(request.getMethod())) {
            return true;
        }

        // Nginx replaces the forwarding headers and Spring resolves the client address.
        String ip = request.getRemoteAddr();
        Principal principal = request.getUserPrincipal();
        String account = principal == null ? null : principal.getName();
        String route = (String) request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (post && "/auth/login".equals(route)) {
            limits.loginFrom(ip);
        } else if (post && route != null && MAIL_ROUTES.contains(route)) {
            limits.mailFrom(ip, account);
        }
        if (request instanceof MultipartHttpServletRequest) {
            limits.uploadFrom(ip, account);
        }
        return true;
    }
}
