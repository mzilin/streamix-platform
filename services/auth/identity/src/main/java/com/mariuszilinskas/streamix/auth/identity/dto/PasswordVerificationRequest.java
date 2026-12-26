package com.mariuszilinskas.streamix.auth.identity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;

public record PasswordVerificationRequest(

        @NotNull(message = "userId " + CANNOT_BE_NULL) UUID userId,

        @NotBlank(message = "password " + CANNOT_BE_BLANK) String password

) {}
