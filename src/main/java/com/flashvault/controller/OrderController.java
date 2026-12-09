package com.flashvault.controller;

import com.flashvault.dto.ConfirmOrderRequest;
import com.flashvault.dto.OrderResponse;
import com.flashvault.service.CheckoutService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final CheckoutService checkoutService;

    public OrderController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> listMyOrders(Principal principal) {
        return ResponseEntity.ok(checkoutService.getOrdersByUser(principal.getName()));
    }

    @PostMapping("/confirm")
    public ResponseEntity<OrderResponse> confirm(
            @RequestHeader("Idempotency-Key") @NotBlank String idempotencyKey,
            @Valid @RequestBody ConfirmOrderRequest req,
            Principal principal) {
        return ResponseEntity.ok(checkoutService.confirmOrder(idempotencyKey, req, principal.getName()));
    }
}