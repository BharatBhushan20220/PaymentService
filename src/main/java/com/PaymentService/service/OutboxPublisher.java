package com.PaymentService.service;

import com.PaymentService.entity.OutboxEvent;
import com.PaymentService.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;


@RequiredArgsConstructor
@Slf4j
@Service("outboxPublisherService")
public class OutboxPublisher {

    private final OutboxEventRepository outboxRepo;
    private final KafkaTemplate<String, String> kafkaTemplate; // value type must be String
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${kafka.topic.payments}")
    private String topicName;

    @Scheduled(fixedDelay = 5000)
    public void publishOutboxEvents() {
        List<OutboxEvent> events = outboxRepo.findAllByProcessedFalse();
        for (OutboxEvent e : events) {
            try {
                // Convert Map payload to JSON string
                String payloadJson = objectMapper.writeValueAsString(e.getPayload());

                // Send as String to Kafka
                kafkaTemplate.send(topicName, e.getAggregateId(), payloadJson);

                e.setProcessed(true);
                outboxRepo.save(e);
                log.info("Published event {} to Kafka topic {}", e.getId(), topicName);
            } catch (Exception ex) {
                log.error("Error publishing event {}: {}", e.getId(), ex.getMessage(), ex);
            }
        }
    }
}
