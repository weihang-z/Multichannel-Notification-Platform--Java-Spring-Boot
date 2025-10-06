package org.example.notifyplatform.services.outbox;

import org.example.notifyplatform.entities.OutboxEvent;
import org.example.notifyplatform.repositories.OutboxRepo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
public class OutboxPublisher {

  private final OutboxRepo outboxRepo;
  private final KafkaTemplate<String, String> kafkaTemplate;

  @Value("${app.topics.notifications}")
  private String topic;

  @Value("${app.outbox.batchSize:200}")
  private int batchSize;

  @Value("${app.outbox.syncTimeoutMs:15000}")
  private long sendTimeoutMs;

  public OutboxPublisher(OutboxRepo outboxRepo, KafkaTemplate<String, String> kafkaTemplate) {
    this.outboxRepo = outboxRepo;
    this.kafkaTemplate = kafkaTemplate;
  }

  @Scheduled(fixedDelayString = "${app.outbox.fixedDelay:PT5S}")
  @Transactional // one TX for the batch: locks acquired via SKIP LOCKED, updates committed together
  public void publishBatch() {
    Instant now = Instant.now();
    List<OutboxEvent> events = outboxRepo.lockNextBatch(now, batchSize);
    if (events.isEmpty()) {
      return;
    }

    for (OutboxEvent e : events) {
      try {
        String key = e.getAggregateId();
        kafkaTemplate.send(topic, key, e.getPayload())
                .get(sendTimeoutMs, TimeUnit.MILLISECONDS);

        e.markSent();
      } catch (Exception sendEx) {
        e.markFailedWithBackoff();
      }
    }
    kafkaTemplate.flush();

  }
}
