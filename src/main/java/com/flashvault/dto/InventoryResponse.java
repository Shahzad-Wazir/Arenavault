package com.flashvault.dto;

import java.util.UUID;

public record InventoryResponse(
    UUID id,
    String skuCode,
    String name,
    int totalStock,
    int availableStock,
    int liveRedisStock,
    long priceCents
) {}