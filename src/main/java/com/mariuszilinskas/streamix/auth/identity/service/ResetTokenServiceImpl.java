package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.model.ResetToken;
import com.mariuszilinskas.streamix.auth.identity.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
import com.mariuszilinskas.streamix.auth.identity.exception.ResetTokenValidationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils.RESET_TOKEN_TTL;

@Slf4j
@Service
@RequiredArgsConstructor
public class ResetTokenServiceImpl implements ResetTokenService {

    private final ResetTokenRepository resetTokenRepository;
    private final TokenGenerationService tokenGenerationService;
    private final Clock clock;

    @Override
    @Transactional
    public String createResetToken(UUID userId) {
        log.info("Creating Reset Token for User [userId: '{}']", userId);

        String rawToken = tokenGenerationService.generateToken();
        String tokenHash = IdentityUtils.sha256Hex(rawToken);

        Instant expiryDate = Instant.now(clock).plus(RESET_TOKEN_TTL);

        ResetToken resetToken = resetTokenRepository.findByUserId(userId)
                .orElseGet(() -> new ResetToken(userId, tokenHash, expiryDate));

        if (resetToken.getId() != null) {
            resetToken.rotate(tokenHash, expiryDate);
        }

        resetTokenRepository.save(resetToken);
        return rawToken;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID consumeResetToken(String rawToken) {
        String tokenHash = IdentityUtils.sha256Hex(rawToken);
        var token = resetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(ResetTokenValidationException::new);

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
