
package com.mariuszilinskas.streamix.auth.identity.dto.request;

import jakarta.validation.constraints.NotBlank;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.CANNOT_BE_BLANK;

public record AccountDeletionRequest(

        @NotBlank(message = "password " + CANNOT_BE_BLANK)
        String password

) {}
