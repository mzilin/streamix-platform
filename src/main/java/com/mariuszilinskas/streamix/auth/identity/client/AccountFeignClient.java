package com.mariuszilinskas.streamix.auth.identity.client;

import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.AccountRegistrationResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * Feign client for registering a new user account in the users-account service.
 */
@FeignClient(name = "users-account", contextId = "accountClient")
public interface AccountFeignClient {

    @PostMapping(value = "/internal/register", consumes = "application/json")
    AccountRegistrationResponse registerUser(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestBody AccountRegistrationRequest request
    );

}
