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

/**
 * This class provides REST APIs for handling CRUD operations related to user addresses.
 *
 * @author Marius Zilinskas
 */
@RestController
@RequestMapping("/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @PostMapping("/{userId}")
    public ResponseEntity<AddressResponse> createAddress(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        AddressResponse response = addressService.createAddress(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<AddressResponse>> getAllAddresses(@PathVariable UUID userId) {
        List<AddressResponse> response = addressService.getAllAddresses(userId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{userId}/{addressId}")
    public ResponseEntity<AddressResponse> getAddress(
            @PathVariable UUID userId,
            @PathVariable UUID addressId
    ) {
        AddressResponse response = addressService.getAddress(userId, addressId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{userId}/{addressId}")
    public ResponseEntity<AddressResponse> updateAddress(
            @PathVariable UUID userId,
            @PathVariable UUID addressId,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        AddressResponse response = addressService.updateAddress(userId, addressId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{userId}/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            @PathVariable UUID userId,
            @PathVariable UUID addressId
    ) {
        addressService.deleteAddress(userId, addressId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUserAddresses(@PathVariable UUID userId) {
        addressService.deleteUserAddresses(userId);
        return ResponseEntity.noContent().build();
    }

}
