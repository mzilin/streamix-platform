package com.mariuszilinskas.streamix.accounts.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;

public record UserProfileRequest(

    @NotBlank(message = "profileName " + CANNOT_BE_BLANK)
    String profileName,

    @NotNull(message = "avatarId " + CANNOT_BE_NULL)
    UUID avatarId,

    @NotNull(message = "isKid " + CANNOT_BE_NULL)
    boolean isKid

) {}
