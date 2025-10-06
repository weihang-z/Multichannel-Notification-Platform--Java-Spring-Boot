package org.example.notifyplatform.repositories;

import org.example.notifyplatform.entities.DeliveryAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeliveryAttemptRepo extends JpaRepository<DeliveryAttempt, Long> {
  List<DeliveryAttempt> findTop50ByNotificationIdOrderByCreatedAtDesc(String notificationId);
}
