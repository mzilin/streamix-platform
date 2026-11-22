package com.mariuszilinskas.streamix.auth.identity.client;

import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Feign client for retrieving user profile and authentication details from the users-account service.
 */
@FeignClient(name = "users-account", contextId = "userClient")
public interface UserFeignClient {

    @GetMapping(value = "/user/auth-details/by-email", consumes = "application/json")
    AuthDetails getUserAuthDetailsByEmail(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestParam String email
    );

    @GetMapping(value = "/user/auth-details/by-userid", consumes = "application/json")
    AuthDetails getUserAuthDetailsByUserId(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestParam UUID userId
    );

    @GetMapping(value = "/user/{userId}", consumes = "application/json")
    UserResponse getUser(
            @RequestHeader("X-API-Key") String apiKey,
            @PathVariable("userId") UUID userId
    );

}
