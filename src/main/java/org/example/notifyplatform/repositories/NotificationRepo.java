package org.example.notifyplatform.repositories;

import org.example.notifyplatform.entities.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface NotificationRepo extends JpaRepository<Notification, String> {

  Page<Notification> findByTenantIdAndStatusOrderByCreatedAtDesc(
          String tenantId, Notification.Status status, Pageable pageable
  );

  List<Notification> findTop100ByTenantIdAndStatusAndCreatedAtAfterOrderByCreatedAtDesc(
          String tenantId, Notification.Status status, Instant since
  );
}