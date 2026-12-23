package com.cntt.rentalmanagement.services;

import com.cntt.rentalmanagement.domain.payload.request.*;
import com.cntt.rentalmanagement.domain.payload.response.MessageResponse;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;

public interface AuthService {
    URI registerAccount(SignUpRequest signUpRequest);

    String login(LoginRequest loginRequest);

    MessageResponse forgotPassword(EmailRequest emailRequest);

    MessageResponse resetPassword(ResetPasswordRequest resetPasswordRequest);

    MessageResponse confirmedAccount(String token);

    MessageResponse changePassword(ChangePasswordRequest changePasswordRequest);

    MessageResponse changeImage(MultipartFile file);

    MessageResponse lockAccount(Long id);

    MessageResponse uploadProfile(MultipartFile file, String zalo, String facebook, String address);
}
