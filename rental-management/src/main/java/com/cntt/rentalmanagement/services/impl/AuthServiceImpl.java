package com.cntt.rentalmanagement.services.impl;

import com.cntt.rentalmanagement.domain.enums.AuthProvider;
import com.cntt.rentalmanagement.domain.enums.RoleName;
import com.cntt.rentalmanagement.domain.models.Role;
import com.cntt.rentalmanagement.domain.models.User;
import com.cntt.rentalmanagement.domain.payload.request.*;
import com.cntt.rentalmanagement.domain.payload.response.MessageResponse;
import com.cntt.rentalmanagement.exception.BadRequestException;
import com.cntt.rentalmanagement.repository.RoleRepository;
import com.cntt.rentalmanagement.repository.UserRepository;
import com.cntt.rentalmanagement.secruity.TokenProvider;
import com.cntt.rentalmanagement.services.AuthService;
import com.cntt.rentalmanagement.services.BaseService;
import com.cntt.rentalmanagement.services.CloudinaryImageService;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.cntt.rentalmanagement.services.BrevoMailService;
import com.cntt.rentalmanagement.services.AccountLinks;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Collections;

@Service
public class AuthServiceImpl extends BaseService implements AuthService {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenProvider tokenProvider;

    @Autowired
    private BrevoMailService mail;

    @Autowired
    private AccountLinks links;

    @Autowired
    private CloudinaryImageService images;

    @Override
    @Transactional
    public URI registerAccount(SignUpRequest signUpRequest) {
        if(userRepository.existsByEmail(signUpRequest.getEmail())) {
            throw new BadRequestException("Email đã được sử dụng!!");
        }

        if (userRepository.findByPhone(signUpRequest.getPhone()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng.");
        }

        if (!signUpRequest.getPassword().equals(signUpRequest.getConfirmPassword())) {
            throw new BadRequestException("Mật khẩu không khớp. Vui lòng thử lại.");
        }
        
        if (!signUpRequest.getEmail().endsWith("@gmail.com")) {
        	throw new BadRequestException("Định dạng email không hợp lệ. Vui lòng thử lại.");
        }

        // Creating user's account
        User user = new User();
        User result = null;
        user.setName(signUpRequest.getName());
        user.setEmail(signUpRequest.getEmail());
        user.setPassword(signUpRequest.getPassword());
        user.setProvider(AuthProvider.local);
        user.setIsLocked(false);
        user.setIsConfirmed(false);
        user.setPassword(passwordEncoder.encode(user.getPassword()));

        if (RoleName.ROLE_USER.equals(signUpRequest.getRole())) {
            Role userRole = roleRepository.findByName(RoleName.ROLE_USER)
                    .orElseThrow(() -> new IllegalArgumentException("User Role not set."));
            user.setPhone(signUpRequest.getPhone());
            user.setRoles(Collections.singleton(userRole));
            result = userRepository.save(user);

        } else if(RoleName.ROLE_RENTALER.equals(signUpRequest.getRole())){
            Role userRole = roleRepository.findByName(RoleName.ROLE_RENTALER)
                    .orElseThrow(() -> new IllegalArgumentException("User Role not set."));
            user.setAddress(signUpRequest.getAddress());
            user.setPhone(signUpRequest.getPhone());
            user.setRoles(Collections.singleton(userRole));
            result = userRepository.save(user);
        } else {
            throw new IllegalArgumentException("Bạn không có quyền tạo tài khoản!!!!");
        }

        mail.sendConfirmation(user.getEmail(), user.getName(), links.issue(user, AccountLinks.Purpose.CONFIRM));
        URI location = ServletUriComponentsBuilder
                .fromCurrentContextPath().path("/user/me")
                .buildAndExpand(result.getId()).toUri();
        return location;
    }

    @Override
    public String login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getEmail(),
                        loginRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        return tokenProvider.createToken(authentication);
    }

    @Override
    @Transactional
    public MessageResponse forgotPassword(EmailRequest request) {
        userRepository.findByEmail(request.getEmail())
                .filter(user -> user.getProvider() == AuthProvider.local && !Boolean.TRUE.equals(user.getIsLocked()))
                .ifPresent(user -> {
                    if (Boolean.TRUE.equals(user.getIsConfirmed())) {
                        mail.sendPasswordReset(user.getEmail(), links.issue(user, AccountLinks.Purpose.RESET));
                    } else {
                        mail.sendConfirmation(user.getEmail(), user.getName(), links.issue(user, AccountLinks.Purpose.CONFIRM));
                    }
                });
        return MessageResponse.builder().message("Nếu tài khoản hợp lệ, bạn sẽ nhận được email hướng dẫn.").build();
    }

    @Override
    @Transactional
    public MessageResponse resetPassword(ResetPasswordRequest request) {
        if (!request.getPassword().equals(request.getConfirmedPassword())) {
            throw new BadRequestException("Mật khẩu không trùng khớp.");
        }
        User user = links.consume(request.getToken(), AccountLinks.Purpose.RESET);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.revokeSessions();
        return MessageResponse.builder().message("Thay đổi mật khẩu mới thành công").build();
    }

    @Override
    @Transactional
    public MessageResponse confirmedAccount(String token) {
        User user = links.consume(token, AccountLinks.Purpose.CONFIRM);
        user.setIsConfirmed(true);
        user.setEmailVerified(true);
        return MessageResponse.builder().message("Tài khoản đã được xác thực. Vui lòng đăng nhập").build();
    }

    @Override
    public MessageResponse changePassword(ChangePasswordRequest changePasswordRequest) {
        User user = userRepository.findById(getUserId()).orElseThrow(() -> new BadRequestException("Tài khoảng không tồn tại"));
        if (user.getPassword() == null) {
            throw new BadRequestException("Tài khoản đăng nhập bằng Google hoặc Facebook không có mật khẩu để đổi.");
        }
        boolean passwordMatch = BCrypt.checkpw(changePasswordRequest.getOldPassword(), user.getPassword());
        if (!passwordMatch) {
            throw new BadRequestException("Mật khẩu cũ không chính xác");
        }
        if (!changePasswordRequest.getNewPassword().equals(changePasswordRequest.getConfirmPassword())) {
            throw new BadRequestException("Mật khẩu không trùng khớp");
        }

        user.setPassword(passwordEncoder.encode(changePasswordRequest.getNewPassword()));
        user.revokeSessions();
        userRepository.save(user);
        return MessageResponse.builder().message("Cập nhật mật khẩu thành công").build();
    }

    @Override
    @Transactional
    public MessageResponse changeImage(MultipartFile file) {
        User user = userRepository.findById(getUserId()).orElseThrow(() -> new BadRequestException("Tài khoảng không tồn tại"));
        user.setImageUrl(images.uploadAvatar(file));
        userRepository.save(user);
        return MessageResponse.builder().message("Thay ảnh đại diện thành công.").build();
    }

    @Override
    public MessageResponse lockAccount(Long id) {
        User user = userRepository.findById(id).orElseThrow();
        if (user.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ROLE_ADMIN)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(user.getIsLocked())) {
            user.setIsLocked(false);
        } else {
            user.setIsLocked(true);
            user.revokeSessions();
        }
        userRepository.save(user);
        return MessageResponse.builder().message("Cập nhật trạng thái của tài khoản thành công").build();
    }

    @Override
    @Transactional
    public MessageResponse uploadProfile(MultipartFile file, String zalo, String facebook, String address) {
        User user = userRepository.findById(getUserId()).orElseThrow(() -> new BadRequestException("Tài khoảng không tồn tại"));
        user.setZaloUrl(zalo);
        user.setFacebookUrl(facebook);
        user.setAddress(address);
        if (file != null && !file.isEmpty()) {
            user.setImageUrl(images.uploadAvatar(file));
        }
        userRepository.save(user);
        return MessageResponse.builder().message("Thay thông tin cá nhân thành công.").build();
    }
}
