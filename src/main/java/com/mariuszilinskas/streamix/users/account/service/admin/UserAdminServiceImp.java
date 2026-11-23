package com.mariuszilinskas.streamix.users.account.service.admin;

import com.mariuszilinskas.streamix.users.account.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
import com.mariuszilinskas.streamix.users.account.mapper.UserAdminMapper;
import com.mariuszilinskas.streamix.users.account.model.User;
import com.mariuszilinskas.streamix.users.account.repository.UserRepository;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserAdminServiceImp implements UserAdminService {

    private static final Logger logger = LoggerFactory.getLogger(UserAdminServiceImp.class);
    
    private final UserRepository userRepository;
    private final UserAdminMapper userAdminMapper;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<UserAdminResponse> getUsers() {
        logger.info("Getting all platform Users");
        List<User> users = userRepository.findAll();
        return users.stream()
                .map(userAdminMapper::toUserAdminResponse)
                .toList();
    }

    @Override
    @Transactional
    public void grantUserRole(UUID userId, UserRole userRole) {
        logger.info("Granting '{}' Role for User [id: '{}']", userRole, userId);

        User user = findUserById(userId);
        if (user.grantRole(userRole, Instant.now(clock))) {
            logger.info("Granted '{}' role to user '{}'", userRole, userId);
        }
    }

    @Override
    @Transactional
    public void removeUserRole(UUID userId, UserRole userRole) {
        logger.info("Removing '{}' Role for User [id: '{}']", userRole, userId);

        User user = findUserById(userId);
        if (user.removeRole(userRole, Instant.now(clock))) {
            logger.info("Removed '{}' role from user '{}'", userRole, userId);
        }
    }

    @Override
    @Transactional
    public void activateUser(UUID userId) {
        logger.info("Activating user [id: '{}']", userId);
        User user = findUserById(userId);
        user.activateUser(Instant.now(clock));
    }

    @Override
    @Transactional
    public void suspendUser(UUID userId) {
        logger.info("Suspending user [id: '{}']", userId);
        User user = findUserById(userId);
        user.suspendUser(Instant.now(clock));
    }

    private User findUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(User.class, "id", userId));
    }

}
