package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.users.account.dto.*;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;

import java.util.List;
import java.util.UUID;

/**
 * Defines business operations for managing user addresses.
 */
public interface AddressService {

    AddressResponse createAddress(UUID userId, UpdateAddressRequest request);

    List<AddressResponse> getAllAddresses(UUID userId);

    AddressResponse getAddress(UUID userId, UUID addressId);

    AddressResponse updateAddress(UUID userId, UUID addressId, UpdateAddressRequest request);

    void deleteAddress(UUID userId, UUID addressId);

    void deleteUserAddresses(UUID userId);

}
