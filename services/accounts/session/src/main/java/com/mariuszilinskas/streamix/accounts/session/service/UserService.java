package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.dto.AuthDetails;

import java.util.UUID;

/**
 * Retrieves user authentication details from the account service.
 */
public interface UserService {

    AuthDetails getUserAuthDetailsWithEmail(String email);

    AuthDetails getUserAuthDetailsWithId(UUID userId);

}
