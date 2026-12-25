package com.mariuszilinskas.streamix.users.account.controller;

import com.mariuszilinskas.streamix.users.account.dto.*;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;

/**
 * REST API for managing user addresses.
 */
@RestController
@RequestMapping("/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @PostMapping
    public ResponseEntity<AddressResponse> createAddress(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        AddressResponse response = addressService.createAddress(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AddressResponse>> getAllAddresses(
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
        List<AddressResponse> response = addressService.getAllAddresses(userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{addressId}")
    public ResponseEntity<AddressResponse> getAddress(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @PathVariable UUID addressId
    ) {
        AddressResponse response = addressService.getAddress(userId, addressId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<AddressResponse> updateAddress(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @PathVariable UUID addressId,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        AddressResponse response = addressService.updateAddress(userId, addressId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @PathVariable UUID addressId
    ) {
        addressService.deleteAddress(userId, addressId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteUserAddresses(
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
        addressService.deleteUserAddresses(userId);
        return ResponseEntity.noContent().build();
    }

}
