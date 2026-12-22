package com.user_service.controller;

import com.user_service.dto.requestdto.ChangePasswordRequest;
import com.user_service.dto.requestdto.UpdateProfileRequest;
import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.dto.responsedto.UserResponse;
import com.user_service.dto.responsedto.UserStatusResponse;
import com.user_service.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> registerUser(@RequestBody @Valid UserRegistrationRequest request){
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.registerUser(request));
    }
    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUser(@PathVariable UUID id){
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(userService.getUser(id));
    }
    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUser(
            @AuthenticationPrincipal String email) {

        UserResponse response = userService.getCurrentUser(email);

        return ResponseEntity.ok(response);
    }
    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateProfile(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody UpdateProfileRequest request) {

        return ResponseEntity.ok(
                userService.updateProfile(email, request)
        );
    }
    @PutMapping("/me/password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal String email,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changePassword(email, request);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/status")
    public ResponseEntity<UserStatusResponse> getAccountStatus(
            @AuthenticationPrincipal String email
    ) {
        return ResponseEntity.ok(userService.getAccountStatus(email));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> closeAccount(
            @AuthenticationPrincipal String email
    ) {
        userService.closeAccount(email);
        return ResponseEntity.noContent().build();
    }

}
