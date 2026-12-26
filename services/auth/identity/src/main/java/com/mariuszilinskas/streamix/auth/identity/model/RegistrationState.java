package com.mariuszilinskas.streamix.auth.identity.model;

/**
 * Represents the lifecycle states of a registration operation.
 */
public enum RegistrationState {
    INITIATED,
    ACCOUNT_CREATED,
    VERIFICATION_PENDING,
    VERIFIED,
    DUPLICATE_IGNORED,
    FAILED_REQUIRES_RECONCILIATION
}
