package com.mariuszilinskas.streamix.auth.session.dto;

public record TokenIssueResponse(String accessToken, String refreshToken) {
}
