package com.PaymentService.dto;

import lombok.Builder;
import lombok.Data;


@Data
@Builder
public class PaymentResponse {
    private Long transactionId;
    private String status;
    private String gatewayOrderId;
    private String checkoutUrl;
}
