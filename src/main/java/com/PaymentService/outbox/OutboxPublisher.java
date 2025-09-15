package com.PaymentService.outbox;

import com.PaymentService.entity.OutboxEvent;
import com.PaymentService.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


import java.util.List;


@Component
@RequiredArgsConstructor
public class OutboxPublisher {


    private final OutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafkaTemplate;


    @Scheduled(fixedDelayString = "${outbox.poll-ms:5000}")
    public void publishPending() {
        List<OutboxEvent> pending = outboxRepo.findByProcessedFalse();
        for (OutboxEvent e : pending) {
// Basic publish; in prod add retries, poison queue handling
            kafkaTemplate.send("payment.events", e.getPayload().toString());
            e.setProcessed(true);
            outboxRepo.save(e);
        }
    }
}
