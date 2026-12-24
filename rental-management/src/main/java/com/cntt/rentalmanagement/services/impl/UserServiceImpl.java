package com.cntt.rentalmanagement.services.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.cntt.rentalmanagement.services.BaseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.cntt.rentalmanagement.domain.models.Message;
import com.cntt.rentalmanagement.domain.models.MessageChat;
import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.domain.models.DTO.MessageDTO;
import com.cntt.rentalmanagement.domain.payload.response.UserResponse;
import com.cntt.rentalmanagement.exception.ResourceNotFoundException;
import com.cntt.rentalmanagement.repository.MessageChatRepository;
import com.cntt.rentalmanagement.repository.MessageRepository;
import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.services.UserService;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class UserServiceImpl extends BaseService implements UserService{
	
	@Autowired
	UserRepository userRepository;

	
	@Autowired
	MessageRepository messageRepository;
	
	@Autowired
	MessageChatRepository messageChatRepository;
	
	@Override
	public MessageDTO toMessageDTO(User user, Message message) {
		String userName = "";
		String imageUrl = "";
		String last_message_text = ""; 
		if (message.getReceiver().getEmail().equals(user.getEmail())) {
			userName = message.getSender().getName();
			imageUrl = message.getSender().getImageUrl();
		}
		else {
			userName = message.getReceiver().getName();
			imageUrl = message.getReceiver().getImageUrl();
		}
		last_message_text = message.getContent().get(message.getContent().size()-1).getContent();
		return new MessageDTO(1L,userName, imageUrl, last_message_text);
	}
	@Override
	public String updateUser(User user) {
		try {
			User userCore = userRepository.findById(getUserId()).orElseThrow();
			if (user.getAddress() != null) userCore.setAddress(user.getAddress());
			if (user.getName() != null) userCore.setName(user.getName());
			if (user.getPhone() != null) userCore.setPhone(user.getPhone());
			userRepository.save(userCore);
			return "Cập nhật thông tin thành công!!!";
		} catch (Exception e) {
			return "Cập nhật thông tin thất bại!!!";
		}
	}
	
	@Override
	public List<MessageDTO> getMessageUser() {
		User user = userRepository.findById(getUserId()).orElseThrow();
		List<Message> messages = new ArrayList<>(messageRepository.findBySender(user));
		messages.addAll(messageRepository.findByReceiver(user));
		List<MessageDTO> result = new ArrayList<>();
		for (Message message : messages) {
			User sender = message.getSender();
			User receiver = message.getReceiver();
			List<MessageChat> content = message.getContent();
			// Opening a chat creates the conversation before anything is sent.
			if (sender.getId().equals(receiver.getId()) || content == null || content.isEmpty()) continue;
			MessageChat last = content.get(content.size() - 1);
			User author = last.getSendBy() ? receiver : sender;
			User other = user.getId().equals(sender.getId()) ? receiver : sender;
			String text = user.getId().equals(author.getId()) ? "Bạn: " + last.getContent() : last.getContent();
			result.add(new MessageDTO(other.getId(), other.getName(), other.getImageUrl(), text));
		}
		return result;
	}
	@Override
	public List<UserResponse> findMessageUser(String userName) {
		List<UserResponse> result = new ArrayList<>();
		for (User user : userRepository.findByNameIgnoreCase(userName)) {
			UserResponse response = new UserResponse();
			response.setId(user.getId());
			response.setName(user.getName());
			response.setImageUrl(user.getImageUrl());
			result.add(response);
		}
		return result;
	}
	@Override
	public Message getMessageChatUser(Long userId, Long guestId) {
		try {
			User user = userRepository.findById(Math.min(userId, guestId)).get();
			User guest = userRepository.findById(Math.max(userId, guestId)).get();
			Message message = messageRepository.findBySenderAndReceiver(user, guest);
			if (message != null) {
				return message;
			}
			else {
				message = new Message();
				message.setSender(user);
				message.setReceiver(guest);
				messageRepository.save(message);
			}
			return message;
		} catch (Exception e) {
			return null;
		}
		
	}
	@Override
	public String addChatUser(Long id, Long userId, MessageChat messageChat) {
		try {
			Message message = getMessageChatUser(id, userId);
			if (message == null) return "Gửi tin nhắn thất bại!!!";
			MessageChat messageChat2 = new MessageChat();
			messageChat2.setContent(messageChat.getContent());
			messageChat2.setMessage(message);
			messageChat2.setRead(false);
			messageChat2.setSendBy(id > userId ? true : false);
			messageChat2.setSentAt(new Date());
			messageChatRepository.save(messageChat2);
			return "Gửi tin nhắn thành công!!!";
		} catch (Exception e) {
			log.error("Could not save chat message", e);
			return "Gửi tin nhắn thất bại!!!";
		}
	}

}
