package org.example.notifyplatform.services.worker;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class DlqTopicConfig {

  @Value("${app.topics.dlq}")
  private String dlqTopic;

  @Bean
  public NewTopic notificationsDlqTopic() {
    // 6 partitions to mirror the main topic; replication=1 for local/dev
    return TopicBuilder.name(dlqTopic).partitions(6).replicas(1).build();
  }
}