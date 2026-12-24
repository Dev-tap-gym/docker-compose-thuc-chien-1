package com.cntt.rentalmanagement.config;

import org.springframework.beans.factory.annotation.Value;
import com.cntt.rentalmanagement.secruity.TokenAuthenticationFilter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final ObjectProvider<TokenAuthenticationFilter> authentication;

    public WebSocketConfig(ObjectProvider<TokenAuthenticationFilter> authentication) {
        this.authentication = authentication;
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (headers == null) return message;
                if (headers.getCommand() == StompCommand.CONNECT) {
                    String bearer = headers.getFirstNativeHeader("Authorization");
                    if (bearer == null || !bearer.startsWith("Bearer ")) throw new AccessDeniedException("Login required");
                    headers.setUser(authentication.getObject().authenticate(bearer.substring(7)));
                }
                if (headers.getCommand() == StompCommand.SEND || headers.getCommand() == StompCommand.SUBSCRIBE) {
                    String dest = headers.getDestination();
                    boolean allowed = headers.getCommand() == StompCommand.SEND
                            ? dest != null && dest.startsWith("/app/user/message-chat/")
                            : "/user/queue/messages".equals(dest);
                    if (!allowed || headers.getUser() == null) throw new AccessDeniedException("Invalid chat destination");
                }
                return message;
            }
        });
    }

    @Value("${app.cors.allowedOrigins}")
    private String[] allowedOrigins;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        config.enableSimpleBroker("/queue"); // Kênh riêng của từng người dùng (/user/queue/...)
        config.setApplicationDestinationPrefixes("/app"); // Địa chỉ prefix cho các kênh nhận message từ clients
        //config.setUserDestinationPrefix("/users");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
    	registry.addEndpoint("/ws")
        .setAllowedOrigins(allowedOrigins)
        .withSockJS();
    }
   
}
