package com.cntt.rentalmanagement.config;


import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import com.cntt.rentalmanagement.secruity.RestAuthenticationEntryPoint;
import com.cntt.rentalmanagement.secruity.TokenAuthenticationFilter;
import com.cntt.rentalmanagement.secruity.oauth2.CustomOAuth2UserService;
import com.cntt.rentalmanagement.secruity.oauth2.HttpCookieOAuth2AuthorizationRequestRepository;
import com.cntt.rentalmanagement.secruity.oauth2.OAuth2AuthenticationFailureHandler;
import com.cntt.rentalmanagement.secruity.oauth2.OAuth2AuthenticationSuccessHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;


@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Autowired
    private CustomOAuth2UserService customOAuth2UserService;

    @Autowired
    private OAuth2AuthenticationSuccessHandler oAuth2AuthenticationSuccessHandler;

    @Autowired
    private OAuth2AuthenticationFailureHandler oAuth2AuthenticationFailureHandler;

    @Autowired
    private HttpCookieOAuth2AuthorizationRequestRepository httpCookieOAuth2AuthorizationRequestRepository;

    public SecurityConfig() {
    }

    @Bean
    public TokenAuthenticationFilter tokenAuthenticationFilter() {
        return new TokenAuthenticationFilter();
    }

    /*
      By default, Spring OAuth2 uses HttpSessionOAuth2AuthorizationRequestRepository to save
      the authorization request. But, since our service is stateless, we can't save it in
      the session. We'll save the request in a Base64 encoded cookie instead.
    */
    @Bean
    public HttpCookieOAuth2AuthorizationRequestRepository cookieAuthorizationRequestRepository() {
        return new HttpCookieOAuth2AuthorizationRequestRepository();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        http
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(new RestAuthenticationEntryPoint()))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/error", "/ws/**", "/oauth2/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/signup", "/auth/forgot-password",
                                "/auth/reset-password", "/auth/confirmed", "/account/send-mail/contact").permitAll()
                        .requestMatchers("/auth/*/locked", "/account/*/authorization", "/account/send-email/*",
                                "/account", "/room/all", "/room/*/approve", "/statistical/admin").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/room/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/room/*/comments").authenticated()
                        .requestMatchers("/room/rent-home", "/room", "/maintenance/**", "/document/**", "/statistical/**")
                        .hasRole("RENTALER")
                        .requestMatchers(HttpMethod.GET, "/", "/health", "/image/*", "/room/*", "/room/*/comments",
                                "/room/*/rentaler", "/customer/room", "/account/customer", "/account/*").permitAll()
                        .requestMatchers("/room/**").hasRole("RENTALER")
                        .requestMatchers(HttpMethod.GET, "/contract/customer", "/contract/*", "/request/customer").authenticated()
                        .requestMatchers(HttpMethod.POST, "/request").authenticated()
                        .requestMatchers("/contract/**", "/request/**").hasRole("RENTALER")
                        .anyRequest().authenticated())
                .oauth2Login(oauth -> oauth
                        .authorizationEndpoint(endpoint -> endpoint
                                .baseUri("/oauth2/authorize")
                                .authorizationRequestRepository(cookieAuthorizationRequestRepository()))
                        .redirectionEndpoint(endpoint -> endpoint.baseUri("/oauth2/callback/*"))
                        .userInfoEndpoint(endpoint -> endpoint.userService(customOAuth2UserService))
                        .successHandler(oAuth2AuthenticationSuccessHandler)
                        .failureHandler(oAuth2AuthenticationFailureHandler));

        // Add our custom Token based authentication filter
        http.addFilterBefore(tokenAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
