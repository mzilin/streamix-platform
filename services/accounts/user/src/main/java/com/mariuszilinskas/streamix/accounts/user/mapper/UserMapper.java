
package com.mariuszilinskas.streamix.accounts.user.mapper;

import com.mariuszilinskas.streamix.accounts.user.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.model.User;
import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maps User entities to response DTOs, decrypting encrypted fields in the process.
 */
@Component
@RequiredArgsConstructor
public class UserMapper {

    private final FieldEncryptionService encryptionService;

    public UserResponse toUserResponse(User user) {
        return new UserResponse(
                user.getId(),
                decrypt(user.getEncryptedFirstName()),
                decrypt(user.getEncryptedLastName()),
                decrypt(user.getEncryptedEmail()),
                user.getCountry(),
                user.getStatus().name()
        );
    }

    public UpdateEmailResponse toUpdateEmailResponse(User user) {
        return new UpdateEmailResponse(user.getId(), decrypt(user.getEncryptedEmail()), user.isEmailVerified());
    }

    public AuthDetailsResponse toAuthDetailsResponse(User user) {
        return new AuthDetailsResponse(user.getId(), user.getRoles(), user.getAuthorities(), user.getStatus());
    }

    private String decrypt(String value) {
        return value == null ? null : encryptionService.decrypt(value);
    }

}
