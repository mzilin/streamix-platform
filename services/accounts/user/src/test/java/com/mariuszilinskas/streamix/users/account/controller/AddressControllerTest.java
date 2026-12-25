package com.mariuszilinskas.streamix.users.account.controller;

import com.mariuszilinskas.streamix.users.account.dto.UpdateAddressRequest;
import com.mariuszilinskas.streamix.users.account.dto.response.AddressResponse;
import com.mariuszilinskas.streamix.users.account.model.AddressType;
import com.mariuszilinskas.streamix.users.account.model.Address;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.service.AddressService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;
import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;

@WebMvcTest(AddressController.class)
public class AddressControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AddressService addressService;

    private JsonMapper objectMapper;

    private UUID userId;
    private UUID addressId;
    private UUID nonExistentId;
    private AddressResponse address;
    private UpdateAddressRequest request;

    @BeforeEach
    void setup() {
        objectMapper = new JsonMapper();
        userId = UUID.randomUUID();
        addressId = UUID.randomUUID();
        nonExistentId = UUID.randomUUID();

        address = new AddressResponse(
                addressId,
                userId,
                AddressType.BILLING,
                "Street 1",
                "Street 2",
                "City",
                "County",
                "Country",
                "AB12 3CD",
                Instant.EPOCH,
                Instant.EPOCH
        );

        request = new UpdateAddressRequest(
                AddressType.BILLING,
                "Street 1",
                "Street 2",
                "City",
                "County",
                "AB12 3CD",
                "Country"
        );
    }

    @Test
    void testCreateAddress_Success() throws Exception {
        // Arrange
        when(addressService.createAddress(userId, request)).thenReturn(address);

        // Act & Assert
        mockMvc.perform(post("/addresses")
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(addressId.toString()))
                .andExpect(jsonPath("$.userId").value(userId.toString()))
                .andExpect(jsonPath("$.addressType").value("BILLING"));
    }

    @Test
    void testCreateAddress_RequiredFieldsAreNull() throws Exception {
        // Arrange
        var invalidRequest = new UpdateAddressRequest(null, null, null, null, null, null, null);

        // Act & Assert
        mockMvc.perform(post("/addresses")
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.addressType").value("addressType " + CANNOT_BE_NULL))
                .andExpect(jsonPath("$.fieldErrors.street1").value("street1 " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.city").value("city " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.postcode").value("postcode " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.country").value("country " + CANNOT_BE_BLANK));
    }

    @Test
    void testCreateAddress_RequiredFieldsAreBlank() throws Exception {
        // Arrange
        var invalidRequest = new UpdateAddressRequest(null, " ", " ", " ", " ", " ", " ");

        // Act & Assert
        mockMvc.perform(post("/addresses")
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.addressType").value("addressType " + CANNOT_BE_NULL))
                .andExpect(jsonPath("$.fieldErrors.street1").value("street1 " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.city").value("city " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.postcode").value("postcode " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.country").value("country " + CANNOT_BE_BLANK));
    }

    @Test
    void testGetAllAddresses_Success() throws Exception {
        // Arrange
        when(addressService.getAllAddresses(userId)).thenReturn(List.of(address));

        // Act & Assert
        mockMvc.perform(get("/addresses")
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(addressId.toString()));
    }

    @Test
    void testGetAllAddresses_EmptyList() throws Exception {
        // Arrange
        when(addressService.getAllAddresses(userId)).thenReturn(List.of());

        // Act & Assert
        mockMvc.perform(get("/addresses")
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void testGetAddressById_Success() throws Exception {
        // Arrange
        when(addressService.getAddress(userId, addressId)).thenReturn(address);

        // Act & Assert
        mockMvc.perform(get("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(addressId.toString()));
    }

    @Test
    void testGetAddressById_UserNotFound() throws Exception {
        // Arrange
        when(addressService.getAddress(nonExistentId, addressId))
                .thenThrow(new ResourceNotFoundException(User.class, "id", nonExistentId));

        // Act & Assert
        mockMvc.perform(get("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, nonExistentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void testGetAddressById_AddressNotFound() throws Exception {
        // Arrange
        when(addressService.getAddress(userId, nonExistentId))
                .thenThrow(new ResourceNotFoundException(Address.class, "id", nonExistentId));

        // Act & Assert
        mockMvc.perform(get("/addresses/{addressId}", nonExistentId)
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }

    @Test
    void testUpdateAddress_Success() throws Exception {
        // Arrange
        when(addressService.updateAddress(userId, addressId, request)).thenReturn(address);

        // Act & Assert
        mockMvc.perform(put("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(addressId.toString()))
                .andExpect(jsonPath("$.street1").value("Street 1"))
                .andExpect(jsonPath("$.postcode").value("AB12 3CD"));
    }

    @Test
    void testUpdateAddress_UserNotFound() throws Exception {
        // Arrange
        when(addressService.updateAddress(nonExistentId, addressId, request))
                .thenThrow(new ResourceNotFoundException(User.class, "id", nonExistentId));

        // Act & Assert
        mockMvc.perform(put("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, nonExistentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void testUpdateAddress_AddressNotFound() throws Exception {
        // Arrange
        when(addressService.updateAddress(userId, nonExistentId, request))
                .thenThrow(new ResourceNotFoundException(Address.class, "id", nonExistentId));

        // Act & Assert
        mockMvc.perform(put("/addresses/{addressId}", nonExistentId)
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void testUpdateAddress_RequiredFieldsAreNull() throws Exception {
        // Arrange
        var invalidRequest = new UpdateAddressRequest(null, null, null, null, null, null, null);

        // Act & Assert
        mockMvc.perform(put("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.addressType").value("addressType " + CANNOT_BE_NULL))
                .andExpect(jsonPath("$.fieldErrors.street1").value("street1 " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.city").value("city " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.postcode").value("postcode " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.country").value("country " + CANNOT_BE_BLANK));
    }

    @Test
    void testUpdateAddress_RequiredFieldsAreBlank() throws Exception {
        // Arrange
        var invalidRequest = new UpdateAddressRequest(null, " ", " ", " ", " ", " ", " ");

        // Act & Assert
        mockMvc.perform(put("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.addressType").value("addressType " + CANNOT_BE_NULL))
                .andExpect(jsonPath("$.fieldErrors.street1").value("street1 " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.city").value("city " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.postcode").value("postcode " + CANNOT_BE_BLANK))
                .andExpect(jsonPath("$.fieldErrors.country").value("country " + CANNOT_BE_BLANK));
    }

    @Test
    void testDeleteAddress_Success() throws Exception {
        // Act & Assert
        mockMvc.perform(delete("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(addressService).deleteAddress(userId, addressId);
    }

    @Test
    void testDeleteAddress_UserNotFound() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException(User.class, "id", nonExistentId))
                .when(addressService).deleteAddress(nonExistentId, addressId);

        // Act & Assert
        mockMvc.perform(delete("/addresses/{addressId}", addressId)
                        .header(USER_ID_HEADER, nonExistentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void testDeleteAddress_AddressNotFound() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException(Address.class, "id", nonExistentId))
                .when(addressService).deleteAddress(userId, nonExistentId);

        // Act & Assert
        mockMvc.perform(delete("/addresses/{addressId}", nonExistentId)
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isNotFound());
    }

    @Test
    void testDeleteUserAddresses_Success() throws Exception {
        // Act & Assert
        mockMvc.perform(delete("/addresses")
                        .header(USER_ID_HEADER, userId))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(addressService).deleteUserAddresses(userId);
    }

    @Test
    void testDeleteUserAddresses_NotFound() throws Exception {
        // Arrange
        doThrow(new ResourceNotFoundException(User.class, "id", nonExistentId))
                .when(addressService).deleteUserAddresses(nonExistentId);

        // Act & Assert
        mockMvc.perform(delete("/addresses")
                        .header(USER_ID_HEADER, nonExistentId))
                .andExpect(status().isNotFound());
    }

}
