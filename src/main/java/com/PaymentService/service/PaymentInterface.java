package com.PaymentService.service;

import com.PaymentService.dto.PaymentRequest;
import com.PaymentService.dto.PaymentResponse;

import java.util.Optional;

public interface PaymentInterface {
    PaymentResponse initiatePayment(PaymentRequest req, Optional<String> idempotencyKey);
}
