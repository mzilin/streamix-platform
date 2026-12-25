package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;

/**
 * Retrieves user authentication details from the upstream account service.
 */
public interface UserService {

    AuthDetails getUserAuthDetailsWithEmail(String email);

}
