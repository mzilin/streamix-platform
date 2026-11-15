
package com.mariuszilinskas.streamix.users.account.mapper;

import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.model.Address;

public final class AddressMapper {

    private AddressMapper() {
    }

    public static AddressResponse toResponse(
            Address address,
            String street1,
            String street2,
            String city,
            String postcode
    ) {
        return new AddressResponse(
                address.getId(),
                address.getUserId(),
                address.getAddressType(),
                street1,
                street2,
                city,
                address.getCounty(),
                address.getCountry(),
                postcode,
                address.getCreatedAt(),
                address.getUpdatedAt()
        );
    }

}
