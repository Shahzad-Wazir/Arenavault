package com.flashvault.dto;

import java.time.Instant;
import java.util.UUID;

public record ReserveResponse(
    UUID holdId,
    UUID itemId,
    int quantity,
    Instant expiresAt
) {}