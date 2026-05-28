package com.projectpilot.service;

import com.projectpilot.dto.LoginRequest;
import com.projectpilot.dto.RegisterRequest;
import com.projectpilot.vo.LoginResponse;

public interface AuthService {
    LoginResponse login(LoginRequest request);
    void register(RegisterRequest request);
}
