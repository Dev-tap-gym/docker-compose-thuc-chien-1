package com.cntt.rentalmanagement.domain.payload.request;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.Email;

@Getter
@Setter
public class EmailRequest {

    @javax.validation.constraints.NotBlank
    @Email
    private String email;
}
