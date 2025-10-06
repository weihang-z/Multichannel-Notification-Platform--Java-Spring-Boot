package org.example.notifyplatform.services.worker;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.example.notifyplatform.dtos.NotificationMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

/**
 * Consumes from the main notifications topic.
 * If send() throws, DefaultErrorHandler will retry with backoff and then publish to DLQ.
 */
@Service
public class NotificationWorker {

  private static final Logger log = LoggerFactory.getLogger(NotificationWorker.class);

  private final ObjectMapper mapper;
  private final ChannelRouter router;

  public NotificationWorker(ObjectMapper mapper, ChannelRouter router) {
    this.mapper = mapper;
    this.router = router;
  }

  @KafkaListener(
          topics = "${app.topics.notifications}",
          groupId = "notify-workers"  // stable consumer group
          // containerFactory omitted so it uses 'kafkaListenerContainerFactory'
  )
  public void handle(@Payload String payload) throws Exception {
    NotificationMessage msg = mapper.readValue(payload, NotificationMessage.class);
    log.debug("Worker received id={} tenant={} channel={} to={}",
            msg.id(), msg.tenantId(), msg.channel(), msg.to());
    router.send(msg); // may throw → triggers retry → DLQ if still failing
  }
}