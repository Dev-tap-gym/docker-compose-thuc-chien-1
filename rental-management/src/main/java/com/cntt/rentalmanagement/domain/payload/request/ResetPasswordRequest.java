package com.cntt.rentalmanagement.domain.payload.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResetPasswordRequest {
    @javax.validation.constraints.NotBlank
    private String token;
    @javax.validation.constraints.NotBlank
    @javax.validation.constraints.Size(min = 8, max = 72, message = "Mật khẩu phải từ 8 đến 72 ký tự.")
    private String password;
    private String confirmedPassword;
}
