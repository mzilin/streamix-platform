package com.mariuszilinskas.streamix.accounts.profile.dto;

import jakarta.validation.constraints.NotBlank;
import org.springframework.web.multipart.MultipartFile;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;

public record UpdateAvatarRequest(

        @NotBlank(message = "avatarName " + CANNOT_BE_BLANK) String avatarName,

        MultipartFile file

) {}
