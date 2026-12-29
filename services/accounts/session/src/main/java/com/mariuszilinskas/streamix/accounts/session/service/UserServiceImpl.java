package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.client.UserGrpcClient;
import com.mariuszilinskas.streamix.accounts.session.dto.AuthDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserGrpcClient userGrpcClient;

    @Override
    public AuthDetails getUserAuthDetailsWithEmail(String email) {
        log.info("Getting User Auth Details by email");
        return userGrpcClient.getAuthDetailsByEmail(email);
    }

    @Override
    public AuthDetails getUserAuthDetailsWithId(UUID userId) {
        log.info("Getting User Auth Details [userId: '{}']", userId);
        return userGrpcClient.getAuthDetailsByUserId(userId);
    }

}
