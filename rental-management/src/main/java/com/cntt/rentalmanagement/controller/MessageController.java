package com.cntt.rentalmanagement.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.cntt.rentalmanagement.domain.models.Message;
import com.cntt.rentalmanagement.domain.models.MessageChat;
import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.domain.models.DTO.MessageDTO;
import com.cntt.rentalmanagement.secruity.CurrentUser;
import com.cntt.rentalmanagement.secruity.UserPrincipal;
import com.cntt.rentalmanagement.services.impl.UserServiceImpl;

@RestController
public class MessageController {
    @Autowired
    private UserServiceImpl userServiceImpl;

	@GetMapping("/user/message")
	@PreAuthorize("hasRole('USER') or hasRole('RENTALER')")
    public List<MessageDTO> getMessageUser() {
        return userServiceImpl.getMessageUser();
    }
	
	@GetMapping("/user/message/{userName}")
//	@PreAuthorize("hasRole('USER') or hasRole('RENTALER')")
    public List<User> findMessageUser(@CurrentUser UserPrincipal userPrincipal, @PathVariable String userName) {
        return userServiceImpl.findMessageUser(userName);
    }
	
	@GetMapping("/user/message-chat/{userId}")
//	@PreAuthorize("hasRole('USER') or hasRole('RENTALER')")
    public Message getMessageChatUser(@CurrentUser UserPrincipal userPrincipal, @PathVariable Long userId) {
		return userServiceImpl.getMessageChatUser(userPrincipal.getId(), userId);
    }
	
	
	@MessageMapping("/user/message-chat/{user}/{userId}")
	@SendTo("/topic/messages")
    public String addChatUser(@DestinationVariable Long user, @DestinationVariable Long userId,
                              @Payload MessageChat messageChat, java.security.Principal principal) {
        if (!(principal instanceof org.springframework.security.core.Authentication)) return null;
        UserPrincipal sender = (UserPrincipal) ((org.springframework.security.core.Authentication) principal).getPrincipal();
        if (!sender.getId().equals(user)) throw new org.springframework.security.access.AccessDeniedException("Invalid sender");
        String result = userServiceImpl.addChatUser(sender.getId(), userId, messageChat);
        return "Gửi tin nhắn thành công!!!".equals(result) ? user + " " + userId : null;
    }
}
