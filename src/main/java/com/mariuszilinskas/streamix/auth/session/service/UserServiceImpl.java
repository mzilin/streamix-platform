package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.client.UserServiceGrpcClient;
import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserServiceGrpcClient userServiceGrpcClient;

    @Override
    public AuthDetails getUserAuthDetailsWithEmail(String email) {
        log.info("Getting User Auth Details by email");
        return userServiceGrpcClient.getAuthDetailsByEmail(email);
    }

    @Override
    public AuthDetails getUserAuthDetailsWithId(UUID userId) {
        log.info("Getting User Auth Details [userId: '{}']", userId);
        return userServiceGrpcClient.getAuthDetailsByUserId(userId);
    }

}
