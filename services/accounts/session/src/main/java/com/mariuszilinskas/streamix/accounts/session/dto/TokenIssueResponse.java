package com.mariuszilinskas.streamix.accounts.session.dto;

public record TokenIssueResponse(
    String accessToken,
    String refreshToken
) {}
