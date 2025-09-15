package com.PaymentService.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;


@Data
public class PaymentRequest {
    @NotNull
    private String orderId;
    @NotNull
    private Long amount;
    private String currency = "INR";
    private String paymentMethod;
}
