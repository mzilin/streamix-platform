package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.client.UserServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserServiceGrpcClient userServiceGrpcClient;

    @Override
    public AuthDetails getUserAuthDetailsWithEmail(String email) {
        log.info("Getting user authentication details by email");
        return userServiceGrpcClient.getAuthDetailsByEmail(email);
    }

}
