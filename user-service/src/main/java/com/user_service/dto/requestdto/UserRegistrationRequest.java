package com.user_service.dto.requestdto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.springframework.data.convert.ReadingConverter;

@Getter
@Setter
@NoArgsConstructor
public class UserRegistrationRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 100, message = "First name cannot exceed 100 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 100, message = "Last name cannot exceed 100 characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    @Size(max = 254)
    private String email;

//    @Pattern(
//            regexp = "^\\+?[1-9]\\d{7,14}$",
//            message = "Please provide a valid phone number"
//    )
    private String phoneNumber;

    @NotBlank(message = "Password is required")
    @Size(min = 2, max = 72, message = "Password must contain between 2 and 72 characters")
    private String password;
}