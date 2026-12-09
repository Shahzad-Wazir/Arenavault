package com.flashvault.dto;

import org.springframework.http.HttpStatus;
import java.time.Instant;

public record ApiError(String timestamp, int status, String error, String message) {
    public static ApiError of(HttpStatus httpStatus, String message) {
        return new ApiError(Instant.now().toString(), httpStatus.value(), httpStatus.getReasonPhrase(), message);
    }
}