package com.cntt.rentalmanagement.config;


import com.cntt.rentalmanagement.secruity.CustomUserDetailsService;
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
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.BeanIds;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;


@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(
        securedEnabled = true,
        jsr250Enabled = true,
        prePostEnabled = true
)
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Autowired
    private CustomUserDetailsService customUserDetailsService;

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

    @Override
    public void configure(AuthenticationManagerBuilder authenticationManagerBuilder) throws Exception {
        authenticationManagerBuilder
                .userDetailsService(customUserDetailsService)
                .passwordEncoder(passwordEncoder());
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }


    @Bean(BeanIds.AUTHENTICATION_MANAGER)
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
                .cors()
                .and()
                .sessionManagement()
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                .and()
                .csrf()
                .disable()
                .formLogin()
                .disable()
                .httpBasic()
                .disable()
                .exceptionHandling()
                .authenticationEntryPoint(new RestAuthenticationEntryPoint())
                .and()
                .authorizeRequests()
                .antMatchers("/error", "/ws/**", "/oauth2/**").permitAll()
                .antMatchers(HttpMethod.POST, "/auth/login", "/auth/signup", "/auth/forgot-password",
                        "/auth/reset-password", "/auth/confirmed", "/account/send-mail/contact").permitAll()
                .antMatchers("/auth/*/locked", "/account/*/authorization", "/account/send-email/*",
                        "/account", "/room/all", "/room/*/approve", "/statistical/admin").hasRole("ADMIN")
                .antMatchers(HttpMethod.DELETE, "/room/*").hasRole("ADMIN")
                .antMatchers(HttpMethod.POST, "/room/*/comments").authenticated()
                .antMatchers("/room/rent-home", "/room", "/maintenance/**", "/document/**", "/statistical/**")
                        .hasRole("RENTALER")
                .antMatchers(HttpMethod.GET, "/", "/health", "/image/*", "/room/*", "/room/*/comments",
                        "/room/*/rentaler", "/customer/room", "/account/customer", "/account/*").permitAll()
                .antMatchers("/room/**").hasRole("RENTALER")
                .antMatchers(HttpMethod.GET, "/contract/customer", "/contract/*", "/request/customer").authenticated()
                .antMatchers(HttpMethod.POST, "/request").authenticated()
                .antMatchers("/contract/**", "/request/**").hasRole("RENTALER")
                .anyRequest()
                .authenticated()
                .and()
                .oauth2Login()
                .authorizationEndpoint()
                .baseUri("/oauth2/authorize")
                .authorizationRequestRepository(cookieAuthorizationRequestRepository())
                .and()
                .redirectionEndpoint()
                .baseUri("/oauth2/callback/*")
                .and()
                .userInfoEndpoint()
                .userService(customOAuth2UserService)
                .and()
                .successHandler(oAuth2AuthenticationSuccessHandler)
                .failureHandler(oAuth2AuthenticationFailureHandler);

        // Add our custom Token based authentication filter
        http.addFilterBefore(tokenAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
    }
}
