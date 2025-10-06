package org.example.notifyplatform.services.worker;


import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.util.backoff.ExponentialBackOffWithMaxRetries;

/**
 * Configures the Kafka listener with retry/backoff and DLQ publishing.
 * Bean name MUST be 'kafkaListenerContainerFactory' to be picked up by @KafkaListener by default.
 */
@Configuration
public class WorkerKafkaConfig {

  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
          ConsumerFactory<String, String> consumerFactory,
          KafkaTemplate<String, String> kafkaTemplate,
          @Value("${app.topics.dlq}") String dlqTopic) {

    var factory = new ConcurrentKafkaListenerContainerFactory<String, String>();
    factory.setConsumerFactory(consumerFactory);
    factory.setConcurrency(3); // adjust as needed

    // Publish unhandled records to DLQ after retries
    var recoverer = new DeadLetterPublishingRecoverer(
            kafkaTemplate,
            (record, ex) -> new TopicPartition(dlqTopic, record.partition()));

    var backoff = new ExponentialBackOffWithMaxRetries(5);
    backoff.setInitialInterval(1000);  // 1s
    backoff.setMultiplier(2.0);        // 1s,2s,4s,8s,16s
    backoff.setMaxInterval(30000);     // cap 30s

    var errorHandler = new DefaultErrorHandler(recoverer, backoff);
    factory.setCommonErrorHandler(errorHandler);

    // (optional) if you want records processed as soon as possible
    // factory.getContainerProperties().setIdleBetweenPolls(0);

    return factory;
  }
}
