package com.flashvault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ConfirmOrderRequest(
    @NotNull UUID holdId,
    @NotBlank String paymentToken
) {}