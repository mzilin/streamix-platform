package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.UserFeignClient;
import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.exception.CredentialsValidationException;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserFeignClient userFeignClient;
    private final OutboundApiKeyService outboundApiKeyService;

    @Override
    public AuthDetails getUserAuthDetailsWithEmail(String email) {
        String apiKey = outboundApiKeyService.getApiKey("users-account");
        return getUserAuthDetails(() -> userFeignClient.getUserAuthDetailsByEmail(apiKey, email), email);
    }

    private AuthDetails getUserAuthDetails(Supplier<AuthDetails> supplier, String identifier) {
        logger.info("Getting User Auth Details for User [identifier: '{}']", identifier);
        try {
            return supplier.get();
        } catch (FeignException ex) {
            throw new CredentialsValidationException();
        }
    }

}
