package com.flashvault.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CreateInventoryRequest(
    @NotBlank String skuCode,
    @NotBlank String name,
    @Min(1) int totalStock,
    @Min(1) long priceCents
) {}