package com.mariuszilinskas.streamix.auth.session.client;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.UserResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@FeignClient("users-account")
public interface AccountFeignClient {

    @GetMapping(value = "/user/auth-details/by-email", consumes = "application/json")
    AuthDetails getUserAuthDetailsByEmail(@RequestParam String email);

    @GetMapping(value = "/user/auth-details/by-userid", consumes = "application/json")
    AuthDetails getUserAuthDetailsByUserId(@RequestParam UUID userId);

    @GetMapping(value = "/user/{userId}", consumes = "application/json")
    UserResponse getUser(@PathVariable("userId") UUID userId);

}
