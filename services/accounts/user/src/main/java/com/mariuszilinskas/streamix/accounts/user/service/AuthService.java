package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.LoginRequest;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {

    void authenticateUser(LoginRequest request, HttpServletResponse response);

}
