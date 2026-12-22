package com.user_service.dto.responsedto;

import com.user_service.enums.UserStatus;

public record UserStatusResponse(
        UserStatus status
) {}