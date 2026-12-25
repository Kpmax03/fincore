package com.user_service.service;

import com.user_service.dto.requestdto.ChangePasswordRequest;
import com.user_service.dto.requestdto.UpdateProfileRequest;
import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.dto.responsedto.UserResponse;
import com.user_service.dto.responsedto.UserStatusResponse;

import java.util.UUID;

public interface UserService{

    public UserResponse registerUser(UserRegistrationRequest request);
    public UserResponse getCurrentUser(UUID userId);
    public UserResponse updateProfile(UUID userId,UpdateProfileRequest request);
    public void changePassword(UUID userId,ChangePasswordRequest request);
    public UserStatusResponse getAccountStatus(UUID userId);
    public void closeAccount(UUID userId);
    public UserResponse getUser(UUID id);
}
