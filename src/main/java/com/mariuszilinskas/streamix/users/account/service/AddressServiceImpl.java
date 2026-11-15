package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.cryptography.service.FieldEncryptionService;
import com.mariuszilinskas.streamix.users.account.dto.UpdateAddressRequest;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.mapper.AddressMapper;
import com.mariuszilinskas.streamix.users.account.model.Address;
import com.mariuszilinskas.streamix.users.account.model.AddressType;
import com.mariuszilinskas.streamix.users.account.repository.AddressRepository;
import com.mariuszilinskas.streamix.web.exception.EntityExistsException;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private static final Logger logger = LoggerFactory.getLogger(AddressServiceImpl.class);

    private final AddressRepository addressRepository;
    private final FieldEncryptionService encryptionService;
    private final Clock clock;

    @Override
    @Transactional
    public AddressResponse createAddress(UUID userId, UpdateAddressRequest request) {
        logger.info("Creating address for user [userId: '{}']", userId);

        checkAddressTypeExists(userId, request.addressType());

        Instant now = clock.instant();

        Address address = new Address(
                UUID.randomUUID(),
                userId,
                request.addressType(),
                encrypt(request.street1()),
                encryptNullable(request.street2()),
                encrypt(request.city()),
                request.county(),
                request.country(),
                encrypt(request.postcode()),
                now
        );

        addressRepository.save(address);

        return toResponse(address);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressResponse> getAllAddresses(UUID userId) {
        logger.info("Getting addresses for user [userId: '{}']", userId);

        return addressRepository.findAllByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AddressResponse getAddress(UUID userId, UUID addressId) {
        logger.info("Getting address [addressId: '{}'] for user [userId: '{}']", addressId, userId);
        return toResponse(findAddress(addressId, userId));
    }

    @Override
    @Transactional
    public AddressResponse updateAddress(UUID userId, UUID addressId, UpdateAddressRequest request) {
        logger.info("Updating address [addressId: '{}'] for user [userId: '{}']", addressId, userId);

        Address address = findAddress(addressId, userId);

        checkAddressTypeExists(userId, request.addressType(), addressId);

        address.update(
                request.addressType(),
                encrypt(request.street1()),
                encryptNullable(request.street2()),
                encrypt(request.city()),
                request.county(),
                request.country(),
                encrypt(request.postcode()),
                clock.instant()
        );

        return toResponse(address);
    }

    @Override
    @Transactional
    public void deleteAddress(UUID userId, UUID addressId) {
        logger.info("Deleting address [addressId: '{}'] for user [userId: '{}']", addressId, userId);
        addressRepository.delete(findAddress(addressId, userId));
    }

    @Override
    @Transactional
    public void deleteUserAddresses(UUID userId) {
        logger.info("Deleting all addresses for user [userId: '{}']", userId);
        addressRepository.deleteAllByUserId(userId);
    }

    private void checkAddressTypeExists(UUID userId, AddressType addressType) {
        if (addressRepository.existsByUserIdAndAddressType(userId, addressType)) {
            throw new EntityExistsException(Address.class, "addressType", addressType);
        }
    }

    private void checkAddressTypeExists(UUID userId, AddressType addressType, UUID excludedAddressId) {
        if (addressRepository.existsByUserIdAndAddressTypeAndIdNot(
                userId,
                addressType,
                excludedAddressId
        )) {
            throw new EntityExistsException(Address.class, "addressType", addressType);
        }
    }

    private Address findAddress(UUID addressId, UUID userId) {
        return addressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ResourceNotFoundException(Address.class, "id", addressId));
    }

    private AddressResponse toResponse(Address address) {
        return AddressMapper.toResponse(
                address,
                encryptionService.decrypt(address.getEncryptedStreet1()),
                decryptNullable(address.getEncryptedStreet2()),
                encryptionService.decrypt(address.getEncryptedCity()),
                encryptionService.decrypt(address.getEncryptedPostcode())
        );
    }

    private String encrypt(String value) {
        return encryptionService.encrypt(value);
    }

    private String encryptNullable(String value) {
        return value == null ? null : encrypt(value);
    }

    private String decryptNullable(String value) {
        return value == null ? null : encryptionService.decrypt(value);
    }

}
