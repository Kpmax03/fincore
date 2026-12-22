package com.user_service.service.impl;

import com.user_service.dto.requestdto.ChangePasswordRequest;
import com.user_service.dto.requestdto.UpdateProfileRequest;
import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.dto.responsedto.UserResponse;
import com.user_service.dto.responsedto.UserStatusResponse;
import com.user_service.entity.User;
import com.user_service.entity.UserCredential;
import com.user_service.enums.UserStatus;
import com.user_service.exception.AuthenticationException;
import com.user_service.exception.DuplicateEmailException;
import com.user_service.exception.UserNotFoundException;
import com.user_service.repository.UserCredentialRepository;
import com.user_service.repository.UserRepository;
import com.user_service.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserCredentialRepository credentialRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse registerUser(UserRegistrationRequest request){

        String normalizedEmail = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);
        if(userRepository.existsByEmail(normalizedEmail)){
            throw new DuplicateEmailException("An account with this email already exists");
        }
        User user = new User();

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setEmail(normalizedEmail);
        user.setPhoneNumber(request.getPhoneNumber());
//        user.setStatus(UserStatus.PENDING_VERIFICATION);
        user.setStatus(UserStatus.ACTIVE);

        User savedUser = userRepository.save(user);

        UserCredential credential = new UserCredential();

        credential.setUser(savedUser);
        credential.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );

        credentialRepository.save(credential);

        return UserResponse.builder()
                .id(savedUser.getId())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .email(savedUser.getEmail())
                .phoneNumber(savedUser.getPhoneNumber())
                .status(savedUser.getStatus())
                .createdAt(savedUser.getCreatedAt())
                .build();
    }

    @Transactional
    public UserResponse getCurrentUser(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException(
                                "User not found"
                        )
                );

        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Transactional
    public UserResponse updateProfile(
            String email,
            UpdateProfileRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName().trim());
        user.setPhoneNumber(request.getPhoneNumber());

        User updatedUser = userRepository.save(user);

        return UserResponse.builder()
                .id(updatedUser.getId())
                .firstName(updatedUser.getFirstName())
                .lastName(updatedUser.getLastName())
                .email(updatedUser.getEmail())
                .phoneNumber(updatedUser.getPhoneNumber())
                .status(updatedUser.getStatus())
                .createdAt(updatedUser.getCreatedAt())
                .build();
    }


    @Transactional
    public void changePassword(
            String email,
            ChangePasswordRequest request
    ) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        UserCredential credential = credentialRepository
                .findById(user.getId())
                .orElseThrow(() ->
                        new UserNotFoundException("User credentials not found"));

        if (!passwordEncoder.matches(
                request.currentPassword(),
                credential.getPasswordHash())) {

            throw new AuthenticationException("Current password is incorrect");
        }

        credential.setPasswordHash(
                passwordEncoder.encode(request.newPassword()));

        credentialRepository.save(credential);
    }


    @Transactional
    public UserStatusResponse getAccountStatus(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        return new UserStatusResponse(user.getStatus());
    }

    @Transactional
    public void closeAccount(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found"));

        if (user.getStatus() == UserStatus.CLOSED) {
            throw new IllegalStateException("Account is already closed");
        }

        user.setStatus(UserStatus.CLOSED);
        userRepository.save(user);
    }


    public UserResponse getUser(UUID id){
        User user = userRepository.findById(id).orElseThrow(()-> new UserNotFoundException("user not found"));
        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build();
    }

}
