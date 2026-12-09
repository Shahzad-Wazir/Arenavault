package com.flashvault.controller;

import com.flashvault.dto.ReserveRequest;
import com.flashvault.dto.ReserveResponse;
import com.flashvault.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    public ResponseEntity<ReserveResponse> reserve(@Valid @RequestBody ReserveRequest req, Principal principal) {
        ReserveRequest authedReq = new ReserveRequest(principal.getName(), req.itemId(), req.quantity());
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.reserve(authedReq));
    }
}