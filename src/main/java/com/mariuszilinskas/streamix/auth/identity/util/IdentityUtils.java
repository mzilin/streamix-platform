package com.mariuszilinskas.streamix.auth.identity.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

/**
 * Shared constants used across the identity service.
 */
public final class IdentityUtils {

    public static final String PRODUCTION_ENV = "prod";

    public static final String ACCESS_TOKEN_NAME = "vsp_access";

    public static final String REFRESH_TOKEN_NAME = "vsp_refresh";

    public static final long FIFTEEN_MINUTES_IN_MILLIS = 15 * 60 * 1000L; // 15 minutes

    public static final long ACCESS_TOKEN_EXPIRATION_MILLIS = FIFTEEN_MINUTES_IN_MILLIS;

    public static final long REFRESH_TOKEN_EXPIRATION_MILLIS = 7 * 24 * 60 * 60 * 1000L; // 7 days

    public static final int MAX_FAILED_ATTEMPTS = 5;

    public static final Duration LOCKOUT_DURATION = Duration.ofMinutes(15);

    public static final Duration OPERATION_TTL = Duration.ofDays(7);

    public static final Duration RESET_TOKEN_TTL = Duration.ofMinutes(15);

    private IdentityUtils() {}

}
