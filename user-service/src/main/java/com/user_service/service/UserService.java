package com.user_service.service;

import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.dto.responsedto.UserResponse;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

public interface UserService{

    public UserResponse registerUser(UserRegistrationRequest request);
    public UserResponse getUser(UUID id);
}
