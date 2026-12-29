package com.mariuszilinskas.streamix.auth.identity.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TokenGenerationServiceTest {

    private final TokenGenerationService tokenGenerationService = new TokenGenerationService();

    @Test
    void generatesDistinctHexEncodedTokens() {
        String first = tokenGenerationService.generateToken();
        String second = tokenGenerationService.generateToken();
        assertTrue(first.matches("[0-9a-f]{64}"));
        assertTrue(second.matches("[0-9a-f]{64}"));
        assertNotEquals(first, second);
    }

}
