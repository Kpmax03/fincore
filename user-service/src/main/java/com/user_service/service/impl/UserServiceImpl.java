package com.user_service.service.impl;

import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.dto.responsedto.UserResponse;
import com.user_service.entity.User;
import com.user_service.entity.UserCredential;
import com.user_service.enums.UserStatus;
import com.user_service.exception.DuplicateEmailException;
import com.user_service.exception.UserNotFoundException;
import com.user_service.repository.UserCredentialRepository;
import com.user_service.repository.UserRepository;
import com.user_service.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private UserRepository userRepository;
    private UserCredentialRepository credentialRepository;
    private PasswordEncoder passwordEncoder;

    @Transactional
    public ResponseEntity<UserResponse> registerUser(UserRegistrationRequest request){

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
        user.setStatus(UserStatus.PENDING_VERIFICATION);

        User savedUser = userRepository.save(user);

        UserCredential credential = new UserCredential();

        credential.setUser(savedUser);
        credential.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );

        credentialRepository.save(credential);

        return ResponseEntity.ok(UserResponse.builder()
                .id(savedUser.getId())
                .firstName(savedUser.getFirstName())
                .lastName(savedUser.getLastName())
                .email(savedUser.getEmail())
                .phoneNumber(savedUser.getPhoneNumber())
                .status(savedUser.getStatus())
                .createdAt(savedUser.getCreatedAt())
                .build());
    }

    public ResponseEntity<UserResponse> getUser(UUID id){
        User user = userRepository.findById(id).orElseThrow(()-> new UserNotFoundException("user not found"));
        return ResponseEntity.ok(UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .status(user.getStatus())
                .createdAt(user.getCreatedAt())
                .build());
    }

}
