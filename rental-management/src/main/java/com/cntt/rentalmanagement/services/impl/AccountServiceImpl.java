package com.cntt.rentalmanagement.services.impl;

import com.cntt.rentalmanagement.domain.enums.RoleName;
import com.cntt.rentalmanagement.domain.models.Role;
import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.domain.payload.request.RoleRequest;
import com.cntt.rentalmanagement.domain.payload.request.SendEmailRequest;
import com.cntt.rentalmanagement.domain.payload.response.MessageResponse;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.RoleRepository;
import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.services.AccountService;
import com.cntt.rentalmanagement.services.BrevoMailService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {
    private final UserRepository userRepository;
    private final BrevoMailService mail;
    private final RoleRepository roleRepository;

    @Override
    public Page<User> getAllAccount(String keyword, Integer pageNo, Integer pageSize) {
        int page = pageNo == 0 ? pageNo : pageNo - 1;
        Pageable pageable = PageRequest.of(page, pageSize);
        return userRepository.searchingAccount(keyword,pageable);
    }

    @Override
    public Page<User> publicOwners(Integer pageNo, Integer pageSize) {
        return userRepository.publicOwners(PageRequest.of(Math.max(0, pageNo - 1), pageSize));
    }

    @Override
    public User getAccountById(Long id) {
        boolean admin = org.springframework.security.core.context.SecurityContextHolder.getContext()
                .getAuthentication().getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return userRepository.findById(id)
                .filter(u -> admin || (Boolean.TRUE.equals(u.getIsConfirmed()) && Boolean.FALSE.equals(u.getIsLocked())
                        && u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_RENTALER)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Override
    public MessageResponse sendEmailForRentaler(Long id, SendEmailRequest sendEmailRequest) {
        mail.sendMessage(sendEmailRequest.getToEmail(), sendEmailRequest.getNameOfRentaler(),
                sendEmailRequest.getTitle(), sendEmailRequest.getDescription(), null);
        return MessageResponse.builder().message("Gửi mail thành công").build();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public MessageResponse divideAuthorization(Long id, RoleRequest roleRequest) {
        User user = userRepository.findById(id).orElseThrow(() -> new BadRequestException("Tài khoản không tồn tại"));
        if (user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        user.revokeSessions();
        if (roleRequest.getRoleName().equals("RENTALER")) {
            Role userRole = roleRepository.findByName(RoleName.ROLE_RENTALER)
                    .orElseThrow(() -> new IllegalArgumentException("User Role not set."));
            Set<Role> roleSet = new HashSet<>();
            roleSet.add(userRole);
            user.setRoles(roleSet);
            userRepository.save(user);
        } else {
            Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                    .orElseThrow(() -> new IllegalArgumentException("User Role not set."));
            Set<Role> roleSet = new HashSet<>();
            roleSet.add(userRole);
            user.setRoles(roleSet);
            userRepository.save(user);
        }

        return MessageResponse.builder().message("Phân quyền thành công.").build();
    }

    @Override
    public MessageResponse sendEmailForRentaler(SendEmailRequest sendEmailRequest) {
        mail.sendContact(sendEmailRequest.getNameOfRentaler(), sendEmailRequest.getTitle(),
                sendEmailRequest.getDescription(), sendEmailRequest.getToEmail());
        return MessageResponse.builder().message("Liên hệ đã được gửi thành công").build();
    }

    @Override
    public MessageResponse sendEmailOfCustomer(SendEmailRequest sendEmailRequest) {
        User owner = userRepository.findByEmail(sendEmailRequest.getToEmail())
                .filter(user -> user.getRoles().stream().anyMatch(role -> role.getName() == RoleName.ROLE_RENTALER))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chủ trọ không hợp lệ."));
        mail.sendMessage(owner.getEmail(), sendEmailRequest.getNameOfRentaler(), "Tin thuê phòng",
                sendEmailRequest.getDescription(), sendEmailRequest.getTitle());
        return MessageResponse.builder().message("Liên hệ thành công.").build();
    }
}
