package org.example.notifyplatform.services.outbox;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Creates the notifications topic at startup (if missing).
 * Uses bootstrap servers from spring.kafka.bootstrap-servers.
 */
@Configuration
public class KafkaTopicsConfig {

  @Value("${app.topics.notifications}")
  private String notificationsTopic;

  @Bean
  public NewTopic notificationsTopic() {
    return TopicBuilder.name(notificationsTopic).partitions(6).replicas(1).build();
  }
}