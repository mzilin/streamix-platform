package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.client.AccountFeignClient;
import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.exception.CredentialsValidationException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Implementation of UserService interface.
 *
 * @author Marius Zilinskas
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Logger logger = LoggerFactory.getLogger(UserServiceImpl.class);
    private final AccountFeignClient accountFeignClient;

    @Override
    public AuthDetails getUserAuthDetailsWithEmail(String email) {
        return getUserAuthDetails(() -> accountFeignClient.getUserAuthDetailsByEmail(email), email);
    }

    @Override
    public AuthDetails getUserAuthDetailsWithId(UUID userId) {
        return getUserAuthDetails(() -> accountFeignClient.getUserAuthDetailsByUserId(userId), userId.toString());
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
