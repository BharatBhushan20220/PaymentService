package com.PaymentService.service;

import com.PaymentService.dto.PaymentRequest;
import com.PaymentService.dto.PaymentResponse;
import com.PaymentService.entity.OutboxEvent;
import com.PaymentService.entity.PaymentTransaction;
import com.PaymentService.repository.OutboxEventRepository;
import com.PaymentService.repository.PaymentTransactionRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentInterface {

    private final PaymentTransactionRepository txRepo;
    private final OutboxEventRepository outboxRepo;
    private final RazorpayClient razorpayClient;

    @Override
    @Transactional
    public PaymentResponse initiatePayment(PaymentRequest req, Optional<String> idempotencyKey) {
        // 1) idempotency check
        if (idempotencyKey.isPresent()) {
            Optional<PaymentTransaction> existing = txRepo.findByIdempotencyKey(idempotencyKey.get());
            if (existing.isPresent()) {
                PaymentTransaction tx = existing.get();
                return PaymentResponse.builder()
                        .transactionId(tx.getId())
                        .status(tx.getStatus())
                        .gatewayOrderId(tx.getExternalId())
                        .checkoutUrl("https://checkout.razorpay.com/v1/checkout.js?order_id=" + tx.getExternalId())
                        .build();
            }
        }

        // 2) create local pending transaction
        PaymentTransaction tx = PaymentTransaction.builder()
                .orderId(req.getOrderId())
                .amountBigint(req.getAmount())
                .currency(req.getCurrency())
                .status("PENDING")
                .paymentMethod(req.getPaymentMethod())
                .idempotencyKey(idempotencyKey.orElse(null))
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();
        tx = txRepo.save(tx);

        // 3) create Razorpay order (catch checked exception)
        try {
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", req.getAmount()); // in paise
            orderRequest.put("currency", req.getCurrency());
            orderRequest.put("receipt", req.getOrderId());
            orderRequest.put("payment_capture", 1);

            Order order = razorpayClient.orders.create(orderRequest);

            // 4) update tx with gateway id
            tx.setExternalId(order.get("id"));
            tx.setUpdatedAt(OffsetDateTime.now());
            tx = txRepo.save(tx);

        } catch (RazorpayException rex) {
            log.error("Razorpay order creation failed for order {}: {}", req.getOrderId(), rex.getMessage(), rex);

            tx.setStatus("FAILED");
            tx.setUpdatedAt(OffsetDateTime.now());
            tx = txRepo.save(tx);

            Map<String, Object> payloadFail = new HashMap<>();
            payloadFail.put("transactionId", tx.getId());
            payloadFail.put("orderId", tx.getOrderId());
            payloadFail.put("amount", tx.getAmountBigint());
            payloadFail.put("currency", tx.getCurrency());
            payloadFail.put("status", tx.getStatus());
            payloadFail.put("error", rex.getMessage());

            OutboxEvent failEvent = OutboxEvent.builder()
                    .aggregateId(String.valueOf(tx.getId()))
                    .aggregateType("payment_transaction")
                    .type("payment.failed")
                    .payload(payloadFail)
                    .processed(false)
                    .createdAt(OffsetDateTime.now())
                    .build();
            outboxRepo.save(failEvent);

            return PaymentResponse.builder()
                    .transactionId(tx.getId())
                    .status(tx.getStatus())
                    .build();
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("transactionId", tx.getId());
        payload.put("orderId", tx.getOrderId());
        payload.put("amount", tx.getAmountBigint());
        payload.put("currency", tx.getCurrency());
        payload.put("status", tx.getStatus());
        payload.put("paymentMethod", tx.getPaymentMethod());
        payload.put("externalId", tx.getExternalId());

        OutboxEvent e = OutboxEvent.builder()
                .aggregateId(String.valueOf(tx.getId()))
                .aggregateType("payment_transaction")
                .type("payment.initiated")
                .payload(payload)
                .processed(false)
                .createdAt(OffsetDateTime.now())
                .build();
        outboxRepo.save(e);

        return PaymentResponse.builder()
                .transactionId(tx.getId())
                .status(tx.getStatus())
                .gatewayOrderId(tx.getExternalId())
                .checkoutUrl("https://checkout.razorpay.com/v1/checkout.js?order_id=" + tx.getExternalId())
                .build();
    }
}
