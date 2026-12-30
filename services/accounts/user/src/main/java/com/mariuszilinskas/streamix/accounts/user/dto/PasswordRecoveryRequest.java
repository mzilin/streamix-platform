package com.mariuszilinskas.streamix.accounts.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.CANNOT_BE_BLANK;
import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.INVALID_EMAIL;

public record PasswordRecoveryRequest(
    @NotBlank(message = "email " + CANNOT_BE_BLANK)
    @Email(message = INVALID_EMAIL)
    String email
) {
    public PasswordRecoveryRequest {
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
    }
}
