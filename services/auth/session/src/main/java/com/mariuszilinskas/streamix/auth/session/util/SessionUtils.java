package com.mariuszilinskas.streamix.auth.session.util;

/**
 * Shared constants for token names, expiry durations, and environment identifiers.
 */
public final class SessionUtils {

    private SessionUtils() {
    }

    public static final String PRODUCTION_ENV = "prod";

    public static final String ACCESS_TOKEN_NAME = "vsp_access";

    public static final String REFRESH_TOKEN_NAME = "vsp_refresh";

    public static final long FIFTEEN_MINUTES_IN_MILLIS = 15 * 60 * 1000L;

    public static final long ACCESS_TOKEN_EXPIRATION_MILLIS = FIFTEEN_MINUTES_IN_MILLIS;

    public static final long REFRESH_TOKEN_EXPIRATION_MILLIS = 7 * 24 * 60 * 60 * 1000L;

}
