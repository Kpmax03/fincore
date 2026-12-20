package com.user_service.service;

import com.user_service.dto.requestdto.LoginRequest;
import com.user_service.dto.responsedto.LoginResponse;

public interface AuthenticationService {
    public LoginResponse login(LoginRequest request);
}
