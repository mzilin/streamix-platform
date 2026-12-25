
package com.mariuszilinskas.streamix.users.account.mapper;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.model.Address;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Maps Address entities to response DTOs, decrypting encrypted fields in the process.
 */
@Component
@RequiredArgsConstructor
public class AddressMapper {

    private final FieldEncryptionService encryptionService;

    public AddressResponse toResponse(Address address) {
        return new AddressResponse(
                address.getId(),
                address.getUserId(),
                address.getAddressType(),
                decrypt(address.getEncryptedStreet1()),
                decrypt(address.getEncryptedStreet2()),
                decrypt(address.getEncryptedCity()),
                address.getCounty(),
                address.getCountry(),
                decrypt(address.getEncryptedPostcode()),
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }

    private String decrypt(String value) {
        return value == null ? null : encryptionService.decrypt(value);
    }

}
