package com.flashvault.dto;

import java.time.Instant;
import java.util.UUID;

public record OrderResponse(
    UUID orderId,
    String userId,
    UUID itemId,
    String itemName,
    int quantity,
    String status,
    String idempotencyKey,
    Instant createdAt
) {}