package com.cntt.rentalmanagement.domain.payload.request;

import lombok.Getter;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;

@Getter
@Setter
public class ConfirmationRequest {
    @NotBlank
    private String token;
}
