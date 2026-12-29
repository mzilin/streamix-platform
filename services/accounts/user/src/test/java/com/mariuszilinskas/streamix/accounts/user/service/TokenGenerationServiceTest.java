package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TokenGenerationServiceTest {

    private TokenGenerationService tokens;

    @BeforeEach
    void setUp() {
        tokens = new TokenGenerationService();
    }

    @Test
    void generatesDistinctHexTokens() {
        // Act
        String first = tokens.generateToken();
        String second = tokens.generateToken();

        // Assert
        assertThat(first).matches("[0-9a-f]{64}");
        assertThat(second).matches("[0-9a-f]{64}").isNotEqualTo(first);
    }

    @Test
    void hashesTheEncodedTokenUsingSha256() {
        // Act & Assert
        assertThat(TokenHasher.hash("abc")).isEqualTo(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

}
