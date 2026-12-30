package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.exception.ResetTokenValidationException;
import com.mariuszilinskas.streamix.accounts.user.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.accounts.user.util.TokenHasher;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ResetTokenServiceImpl implements ResetTokenService {

    private static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(15);

    private final ResetTokenRepository resetTokenRepository;
    private final Clock clock;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void rotateResetToken(UUID userId, String rawToken) {
        String tokenHash = TokenHasher.hash(rawToken);
        Instant expiryDate = clock.instant().plus(RESET_TOKEN_TTL);
        resetTokenRepository.upsert(UUID.randomUUID(), userId, tokenHash, expiryDate);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID consumeResetToken(String rawToken) {
        String tokenHash = TokenHasher.hash(rawToken);
        var token = resetTokenRepository.findByTokenHash(tokenHash).orElseThrow(ResetTokenValidationException::new);

        if (!token.getExpiryDate().isAfter(clock.instant())) {
            throw new ResetTokenValidationException();
        }

        resetTokenRepository.delete(token);
        return token.getUserId();
    }

    @Override
    @Transactional
    public void deleteUserResetTokens(UUID userId) {
        log.info("Deleting Reset Tokens for User [userId: '{}']", userId);
        resetTokenRepository.deleteByUserId(userId);
    }

}
