package com.cntt.rentalmanagement.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.cntt.rentalmanagement.domain.models.Message;
import com.cntt.rentalmanagement.domain.models.MessageChat;
import com.cntt.rentalmanagement.domain.models.DTO.MessageDTO;
import com.cntt.rentalmanagement.domain.payload.response.UserResponse;
import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.secruity.CurrentUser;
import com.cntt.rentalmanagement.secruity.UserPrincipal;
import com.cntt.rentalmanagement.services.impl.UserServiceImpl;

@RestController
public class MessageController {
    @Autowired
    private UserServiceImpl userServiceImpl;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private SimpMessagingTemplate messaging;

	@GetMapping("/user/message")
	@PreAuthorize("hasRole('USER') or hasRole('RENTALER')")
    public List<MessageDTO> getMessageUser() {
        return userServiceImpl.getMessageUser();
    }
	
	@GetMapping("/user/message/{userName}")
//	@PreAuthorize("hasRole('USER') or hasRole('RENTALER')")
    public List<UserResponse> findMessageUser(@CurrentUser UserPrincipal userPrincipal, @PathVariable String userName) {
        return userServiceImpl.findMessageUser(userName);
    }
	
	@GetMapping("/user/message-chat/{userId}")
//	@PreAuthorize("hasRole('USER') or hasRole('RENTALER')")
    public Message getMessageChatUser(@CurrentUser UserPrincipal userPrincipal, @PathVariable Long userId) {
		return userServiceImpl.getMessageChatUser(userPrincipal.getId(), userId);
    }
	
	
	@MessageMapping("/user/message-chat/{user}/{userId}")
    public void addChatUser(@DestinationVariable Long user, @DestinationVariable Long userId,
                              @Payload MessageChat messageChat, java.security.Principal principal) {
        if (!(principal instanceof org.springframework.security.core.Authentication)) return;
        UserPrincipal sender = (UserPrincipal) ((org.springframework.security.core.Authentication) principal).getPrincipal();
        if (!sender.getId().equals(user)) throw new org.springframework.security.access.AccessDeniedException("Invalid sender");
        String result = userServiceImpl.addChatUser(sender.getId(), userId, messageChat);
        if (!"Gửi tin nhắn thành công!!!".equals(result)) return;
        // Only the two participants are told about the new message.
        String participants = user + " " + userId;
        messaging.convertAndSendToUser(sender.getUsername(), "/queue/messages", participants);
        if (!user.equals(userId)) {
            userRepository.findById(userId).ifPresent(receiver ->
                    messaging.convertAndSendToUser(receiver.getEmail(), "/queue/messages", participants));
        }
    }
}
