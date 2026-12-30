package com.mariuszilinskas.streamix.accounts.user.dto.request;

public record CreateUserRequest(
    String firstName,
    String lastName,
    String email,
    String country
) {}
