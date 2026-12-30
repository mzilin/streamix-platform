package com.mariuszilinskas.streamix.auth.identity.service;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Generates cryptographically secure tokens for identity verification flows.
 */
@Service
public class TokenGenerationService {

    private static final int TOKEN_BYTE_LENGTH = 32;

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static final HexFormat HEX_FORMAT = HexFormat.of();

    public String generateToken() {
        byte[] bytes = new byte[TOKEN_BYTE_LENGTH];
        SECURE_RANDOM.nextBytes(bytes);
        return HEX_FORMAT.formatHex(bytes);
    }

}
