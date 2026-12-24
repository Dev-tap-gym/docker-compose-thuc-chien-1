package com.cntt.rentalmanagement.domain.payload.request;

import lombok.Getter;
import lombok.Setter;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
public class SendEmailRequest {
    @Email
    @NotBlank
    private String toEmail;
    @NotBlank
    private String title;
    @NotBlank
    private String nameOfRentaler;
    @NotBlank
    private String description;
}
