package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.*;
import com.mariuszilinskas.streamix.accounts.user.dto.response.AddressResponse;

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
