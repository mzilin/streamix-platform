package com.mariuszilinskas.streamix.accounts.user.dto;

public record TokenIssueResponse(
    String accessToken,
    String refreshToken
) {}
