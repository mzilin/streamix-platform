package com.mariuszilinskas.streamix.accounts.user.repository;

import com.mariuszilinskas.streamix.accounts.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    boolean existsByEmailHash(String emailHash);

    Optional<User> findByEmailHash(String emailHash);

    Optional<User> findByRegistrationId(UUID registrationId);

}
