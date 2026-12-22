package com.user_service.service.impl;

import com.user_service.dto.requestdto.LoginRequest;
import com.user_service.dto.responsedto.LoginResponse;
import com.user_service.entity.User;
import com.user_service.entity.UserCredential;
import com.user_service.enums.UserStatus;
import com.user_service.exception.AuthenticationException;
import com.user_service.repository.UserCredentialRepository;
import com.user_service.repository.UserRepository;
import com.user_service.security.JwtService;
import com.user_service.service.AuthenticationService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {

    @Autowired
    private final UserRepository userRepository;
    @Autowired
    private final UserCredentialRepository credentialRepository;
    @Autowired
    private final PasswordEncoder passwordEncoder;
    @Autowired
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new AuthenticationException(
                                "Invalid email or password"
                        )
                );

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AuthenticationException(
                    "Invalid email or password"
            );
        }

        UserCredential credential = credentialRepository
                .findById(user.getId())
                .orElseThrow(() ->
                        new AuthenticationException(
                                "Invalid email or password"
                        )
                );

        if (!passwordEncoder.matches(
                request.getPassword(),
                credential.getPasswordHash())) {

            throw new AuthenticationException(
                    "Invalid email or password"
            );
        }

        String accessToken = jwtService.generateToken(user.getEmail());

        return LoginResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpiration() / 1000)
                .build();
    }
}
