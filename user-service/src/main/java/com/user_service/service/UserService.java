package com.user_service.service;

import com.user_service.dto.requestdto.ChangePasswordRequest;
import com.user_service.dto.requestdto.UpdateProfileRequest;
import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.dto.responsedto.UserResponse;
import com.user_service.dto.responsedto.UserStatusResponse;

import java.util.UUID;

public interface UserService{

    public UserResponse registerUser(UserRegistrationRequest request);
    public UserResponse getCurrentUser(String email);
    public UserResponse updateProfile(String email,UpdateProfileRequest request);
    public void changePassword(String email,ChangePasswordRequest request);
    public UserStatusResponse getAccountStatus(String email);
    public void closeAccount(String email);
    public UserResponse getUser(UUID id);
}
