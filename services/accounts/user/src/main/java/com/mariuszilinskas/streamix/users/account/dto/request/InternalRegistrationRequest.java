package com.mariuszilinskas.streamix.users.account.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Locale;
import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;

public record InternalRegistrationRequest(

        @NotNull(message = "registrationId " + CANNOT_BE_NULL)
        UUID registrationId,

        @NotBlank(message = "firstName " + CANNOT_BE_BLANK)
        String firstName,

        @NotBlank(message = "lastName " + CANNOT_BE_BLANK)
        String lastName,

        @NotBlank(message = "email " + CANNOT_BE_BLANK)
        @Email(message = INVALID_EMAIL)
        String email,

        @NotBlank(message = "country " + CANNOT_BE_BLANK)
        String country

) {
    public InternalRegistrationRequest {
        if (firstName != null) {
            firstName = firstName.trim();
        }
        if (lastName != null) {
            lastName = lastName.trim();
        }
        if (email != null) {
            email = email.trim().toLowerCase(Locale.ROOT);
        }
        if (country != null) {
            country = country.trim();
        }
    }

}
