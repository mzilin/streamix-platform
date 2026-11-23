package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.model.ResetToken;
import com.mariuszilinskas.streamix.auth.identity.repository.ResetTokenRepository;
import com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import static com.mariuszilinskas.streamix.auth.identity.util.IdentityUtils.RESET_TOKEN_TTL;

@Service
@RequiredArgsConstructor
public class ResetTokenServiceImpl implements ResetTokenService {

    private static final Logger logger = LoggerFactory.getLogger(ResetTokenServiceImpl.class);

    private final ResetTokenRepository resetTokenRepository;
    private final TokenGenerationService tokenGenerationService;
    private final Clock clock;

    @Override
    @Transactional
    public String createResetToken(UUID userId) {
        logger.info("Creating Reset Token for User [userId: '{}']", userId);

        String rawToken = tokenGenerationService.generateResetToken();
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
    @Transactional(readOnly = true)
    public ResetToken findResetToken(String rawToken) {
        String tokenHash = IdentityUtils.sha256Hex(rawToken);

        return resetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResourceNotFoundException(ResetToken.class, "token", "invalid"));
    }

    @Override
    @Transactional
    public void deleteUserResetTokens(UUID userId) {
        logger.info("Deleting Reset Tokens for User [userId: '{}']", userId);
        resetTokenRepository.deleteByUserId(userId);
    }

}
