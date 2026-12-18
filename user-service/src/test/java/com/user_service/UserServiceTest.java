package com.user_service;

import com.user_service.dto.requestdto.UserRegistrationRequest;
import com.user_service.repository.UserRepository;
import com.user_service.service.UserService;
import com.user_service.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserRegistrationRequest userRegistrationRequest;
    private UserService userService;

    @BeforeEach
    public void setup(){
        userRegistrationRequest = UserRegistrationRequest.builder()
                .firstName("kishan")
                .lastName("prajapati")
                .email("kp11111@gmail.com")
                .phoneNumber("987654321")
                .password("kp")
                .build();
    }

    @Test
    public void testRegisterUserWithValidDetail(){
        when(userRepository.existsByEmail("kp11111@gmail.com")).thenReturn(false);

        userService.registerUser(userRegistrationRequest);
    }
}
