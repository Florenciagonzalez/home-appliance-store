package com.homeappliancestore.users_service.service;

import com.homeappliancestore.users_service.dto.AuthResponse;
import com.homeappliancestore.users_service.dto.LoginRequest;
import com.homeappliancestore.users_service.dto.RegisterRequest;

public interface IUserService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
}
