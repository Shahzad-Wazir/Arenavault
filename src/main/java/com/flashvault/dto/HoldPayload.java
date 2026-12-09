package com.flashvault.dto;

import java.util.UUID;

public record HoldPayload(
    String userId,
    UUID itemId,
    int quantity
) {}