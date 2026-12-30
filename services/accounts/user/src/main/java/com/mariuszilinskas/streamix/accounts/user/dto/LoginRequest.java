package com.mariuszilinskas.streamix.accounts.user.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.CANNOT_BE_BLANK;

public record LoginRequest(
    @NotBlank(message = "email " + CANNOT_BE_BLANK)
    String email,

    @NotBlank(message = "password " + CANNOT_BE_BLANK)
    String password
) {
    public LoginRequest {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }
}
