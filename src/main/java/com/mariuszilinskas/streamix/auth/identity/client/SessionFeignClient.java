package com.mariuszilinskas.streamix.auth.identity.client;

import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.dto.TokenIssueResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

/**
 * Feign client for requesting JWT access and refresh token issuance from the auth-session service.
 */
@FeignClient(name = "auth-session", contextId = "sessionClient")
public interface SessionFeignClient {

    @PostMapping(value = "/token/issue", consumes = "application/json")
    TokenIssueResponse issueTokens(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestBody AuthDetails authDetails
    );

}
