package com.payment_service.exception;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter@Builder
public class ErrorResponse {

    private int status;
    private String message;
    private String path;
    private Instant timestamp;

}

