package com.mariuszilinskas.streamix.accounts.user.mapper;

import com.mariuszilinskas.streamix.accounts.user.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maps User entities to Admin response DTOs, decrypting encrypted fields in the process.
 */
@Component
@RequiredArgsConstructor
public class UserAdminMapper {

    private final FieldEncryptionService encryptionService;

    public UserAdminResponse toUserAdminResponse(User user) {
        return new UserAdminResponse(
                user.getId(),
                decrypt(user.getEncryptedFirstName()),
                decrypt(user.getEncryptedLastName()),
                decrypt(user.getEncryptedEmail()),
                user.getCountry(),
                user.isEmailVerified(),
                user.getStatus().name(),
                user.getRoles(),
                user.getAuthorities(),
                user.getCreatedAt()
        );
    }

    private String decrypt(String value) {
        return value == null ? null : encryptionService.decrypt(value);
    }

}
