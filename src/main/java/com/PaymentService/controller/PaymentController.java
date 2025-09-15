package com.PaymentService.controller;

import com.PaymentService.dto.PaymentRequest;
import com.PaymentService.dto.PaymentResponse;
import com.PaymentService.service.PaymentInterface;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentInterface paymentService;

    @PostMapping
    public ResponseEntity<PaymentResponse> create(
            @RequestHeader(value = "Idempotency-Key", required = false) String idemp,
            @Valid @RequestBody PaymentRequest req) {

        PaymentResponse resp = paymentService.initiatePayment(req, Optional.ofNullable(idemp));
        return ResponseEntity.accepted().body(resp);
    }

    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody String payload,
                                        @RequestHeader("X-Razorpay-Signature") String signature) {
        // verify signature and update PaymentTransaction status
        return ResponseEntity.ok().build();
    }
}
